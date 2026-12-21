package com.tela.app

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.tela.app.data.Access
import com.tela.app.data.Permissions
import com.tela.app.data.store.Document
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.store.Filter
import com.tela.app.data.store.SyncStatus
import com.tela.app.data.store.Write
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * [DocumentStore] sur Cloud Firestore. Les données d'un atelier sont rangées sous
 * `workshops/{uid du patron}` ; le cache hors ligne de Firestore (actif par défaut sur Android)
 * rend les lectures et écritures disponibles sans réseau.
 *
 * Une personne de l'équipe se connecte avec son numéro : `staffIndex/{numéro}` donne l'atelier
 * de son patron, et `workshops/{atelier}/staff/{numéro}` ses droits, suivis en direct.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreDocumentStore(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : DocumentStore {

    private data class User(val uid: String, val phone: String?)

    /** L'utilisateur connecté ; les lectures repartent de zéro à chaque changement de compte. */
    private val user: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { a ->
            trySend(a.currentUser?.let { User(it.uid, it.phoneNumber?.takeIf(String::isNotEmpty)) })
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Lecture d'un document pour résoudre l'accès : trouvé, absent, ou refusé par les règles. */
    private sealed interface Snap {
        data class Found(val data: Map<String, Any?>) : Snap
        data object Missing : Snap
        data object Denied : Snap
    }

    private fun snapFlow(ref: DocumentReference): Flow<Snap> = callbackFlow {
        var missingJob: kotlinx.coroutines.Job? = null
        val registration = ref.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            missingJob?.cancel()
            when {
                error != null -> {
                    Log.w(TAG, "Lecture de ${ref.path} impossible", error)
                    trySend(Snap.Denied)
                }
                snapshot == null -> Unit
                snapshot.exists() -> trySend(Snap.Found(snapshot.data.orEmpty()))
                // Absent du cache : on attend un peu la réponse du serveur avant de conclure,
                // pour ne pas ouvrir le mauvais atelier au premier lancement.
                snapshot.metadata.isFromCache -> missingJob = launch {
                    delay(MISSING_GRACE_MS)
                    send(Snap.Missing)
                }
                else -> trySend(Snap.Missing)
            }
        }
        awaitClose { registration.remove() }
    }.distinctUntilChanged()

    override val access: StateFlow<Access> = user.flatMapLatest { u ->
        when {
            u == null -> flowOf(Access.Unknown)
            // Connexion Google : pas de numéro, donc forcément un patron.
            u.phone == null -> flowOf(Access.Owner(u.uid))
            else -> {
                // Atelier rejoint pendant cette connexion : si le patron retire l'accès (le lien
                // disparaît), on affiche « Accès retiré » au lieu d'ouvrir un atelier vide.
                var joined: String? = null
                snapFlow(db.collection(STAFF_INDEX).document(u.phone)).flatMapLatest { index ->
                val workshopId = (index as? Snap.Found)?.data?.get("workshopId") as? String
                val former = joined
                if (workshopId == null && former != null) {
                    flowOf(Access.Revoked(former))
                } else if (workshopId == null || workshopId == u.uid) {
                    flowOf(Access.Owner(u.uid))
                } else {
                    joined = workshopId
                    snapFlow(root(workshopId).collection(STAFF).document(u.phone)).map { staff ->
                        val data = (staff as? Snap.Found)?.data
                        if (data == null || data["active"] != true) {
                            Access.Revoked(workshopId)
                        } else {
                            Access.Staff(
                                workshopId = workshopId,
                                memberId = data["memberId"] as? String ?: "",
                                name = data["name"] as? String ?: "",
                                permissions = Permissions.fromMap(data),
                            )
                        }
                    }
                }
                }
            }
        }
    }.stateIn(scope, SharingStarted.Eagerly, Access.Unknown)

    /** L'atelier ouvert : celui du patron connecté, ou celui de son patron pour l'équipe. */
    private val uid: Flow<String?> = access.map { it.workshopId }.distinctUntilChanged()

    private fun root(uid: String): DocumentReference = db.collection(WORKSHOPS).document(uid)

    override suspend fun phoneAvailable(phoneNumber: String): Boolean {
        val me = auth.currentUser?.uid ?: return false
        return suspendCancellableCoroutine { continuation ->
            db.collection(STAFF_INDEX).document(phoneNumber).get(Source.SERVER).addOnCompleteListener { task ->
                if (!continuation.isActive) return@addOnCompleteListener
                val error = task.exception as? FirebaseFirestoreException
                continuation.resume(
                    when {
                        task.isSuccessful -> task.result?.let { !it.exists() || it.getString("workshopId") == me } ?: true
                        // Lecture refusée : le numéro appartient à un autre atelier.
                        error?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED -> false
                        // Hors connexion : on laisse faire, l'écriture sera vérifiée par les règles.
                        else -> true
                    }
                )
            }
        }
    }

    // ------------------------------------------------------------ Synchronisation

    /** Lots envoyés depuis l'ouverture de l'app et pas encore confirmés par le serveur. */
    private val pending = MutableStateFlow(0)

    /** Écritures restées en attente d'une session précédente (app fermée hors connexion). */
    private val olderPending = MutableStateFlow(false)

    private val lastSyncedAt = MutableStateFlow<Long?>(null)

    init {
        auth.addAuthStateListener { firebase ->
            if (firebase.currentUser == null) return@addAuthStateListener
            olderPending.value = true
            // Terminé tout de suite s'il n'y a rien en attente.
            db.waitForPendingWrites().addOnCompleteListener { task ->
                olderPending.value = false
                if (task.isSuccessful) markSynced()
            }
        }
    }

    private fun markSynced() {
        lastSyncedAt.value = System.currentTimeMillis()
    }

    /**
     * Le serveur répond-il ? Déduit du document de l'atelier : une lecture servie par le cache
     * pendant plus de quelques secondes signifie que le serveur est injoignable.
     */
    private val online: Flow<Boolean?> = uid.flatMapLatest { uid ->
        if (uid == null) flowOf(true) else callbackFlow<Boolean?> {
            trySend(null)
            var offlineJob: kotlinx.coroutines.Job? = null
            val registration = root(uid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                offlineJob?.cancel()
                if (snapshot.metadata.isFromCache) {
                    // La première lecture vient souvent du cache, juste avant celle du serveur.
                    offlineJob = launch {
                        delay(OFFLINE_GRACE_MS)
                        send(false)
                    }
                } else {
                    if (!snapshot.metadata.hasPendingWrites() && pending.value == 0 && !olderPending.value) markSynced()
                    trySend(true)
                }
            }
            awaitClose { registration.remove() }
        }
    }.distinctUntilChanged()

    override val syncStatus: Flow<SyncStatus> =
        combine(pending, olderPending, online, lastSyncedAt) { count, older, isOnline, last ->
            SyncStatus(pendingWrites = count + if (older) 1 else 0, online = isOnline, lastSyncedAt = last)
        }

    override suspend fun syncNow(): Boolean {
        if (auth.currentUser == null) return true
        db.enableNetwork()
        val done = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                db.waitForPendingWrites().addOnCompleteListener { task ->
                    if (continuation.isActive) continuation.resume(task.isSuccessful)
                }
            }
        } ?: false
        if (done) markSynced()
        return done
    }

    override fun observeRoot(): Flow<Map<String, Any?>?> = uid.flatMapLatest { uid ->
        if (uid == null) flowOf(null) else callbackFlow {
            val registration = root(uid).addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Lecture de l'atelier impossible", error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.takeIf { it.exists() }?.data)
            }
            awaitClose { registration.remove() }
        }
    }

    override suspend fun getRoot(): Map<String, Any?>? {
        val uid = access.value.workshopId ?: return null
        val ref = root(uid)
        // Le serveur d'abord, pour ne pas recréer un atelier existant sur un nouveau téléphone ;
        // le cache si l'appareil est hors connexion.
        return suspendCancellableCoroutine { continuation ->
            ref.get(Source.DEFAULT).addOnCompleteListener { task ->
                if (!continuation.isActive) return@addOnCompleteListener
                if (task.isSuccessful) {
                    continuation.resume(task.result?.takeIf { it.exists() }?.data)
                } else {
                    Log.w(TAG, "Lecture de l'atelier impossible", task.exception)
                    // Lecture impossible : on ne sait pas si l'atelier existe. On ne crée rien,
                    // pour ne pas écraser d'éventuelles données ; nouvel essai au prochain lancement.
                    continuation.resumeWithException(
                        task.exception ?: IllegalStateException("Lecture de l'atelier impossible")
                    )
                }
            }
        }
    }

    override fun observeCollection(collection: String, filter: Filter?): Flow<List<Document>> =
        uid.flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList()) else callbackFlow {
                var query: com.google.firebase.firestore.Query = root(uid).collection(collection)
                if (filter != null) query = query.whereEqualTo(filter.field, filter.value)
                val registration = query.addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Lecture de $collection impossible", error)
                        // Liste vide plutôt que rien : un écran qui combine plusieurs lectures
                        // ne doit pas rester bloqué parce que l'une d'elles échoue.
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snapshot?.documents.orEmpty().map { Document(it.id, it.data.orEmpty()) })
                }
                awaitClose { registration.remove() }
            }
        }

    override fun observeDocument(collection: String, id: String): Flow<Document?> =
        uid.flatMapLatest { uid ->
            if (uid == null) flowOf(null) else callbackFlow {
                val registration = root(uid).collection(collection).document(id)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.w(TAG, "Lecture de $collection/$id impossible", error)
                            // Document interdit (droit retiré, par exemple) : comme absent, pour
                            // qu'un écran qui combine plusieurs lectures ne reste pas bloqué.
                            trySend(null)
                            return@addSnapshotListener
                        }
                        trySend(snapshot?.takeIf { it.exists() }?.let { Document(it.id, it.data.orEmpty()) })
                    }
                awaitClose { registration.remove() }
            }
        }

    override fun write(writes: List<Write>) {
        val uid = access.value.workshopId
        if (uid == null) {
            Log.w(TAG, "Écriture ignorée : aucun utilisateur connecté")
            return
        }
        val batch = db.batch()
        writes.forEach { w ->
            when (w) {
                is Write.Set -> {
                    val collection = w.collection
                    val ref = if (collection == null) root(uid) else root(uid).collection(collection).document(
                        requireNotNull(w.id) { "Identifiant manquant pour $collection" }
                    )
                    batch.set(ref, w.data)
                }
                is Write.Delete -> batch.delete(root(uid).collection(w.collection).document(w.id))
                is Write.SetGlobal -> batch.set(db.collection(w.collection).document(w.id), w.data)
                is Write.DeleteGlobal -> batch.delete(db.collection(w.collection).document(w.id))
            }
        }
        // On n'attend pas la confirmation du serveur : hors connexion, elle n'arrive qu'au retour du
        // réseau. Le lot compte comme « en attente » jusque-là (réglages, synchronisation).
        pending.update { it + 1 }
        batch.commit().addOnCompleteListener { task ->
            pending.update { (it - 1).coerceAtLeast(0) }
            if (task.isSuccessful) markSynced() else Log.w(TAG, "Écriture refusée par Firestore", task.exception)
        }
    }

    private companion object {
        const val TAG = "TelaData"
        const val WORKSHOPS = "workshops"
        const val OFFLINE_GRACE_MS = 4_000L
        const val MISSING_GRACE_MS = 2_500L
        const val STAFF = "staff"
        const val STAFF_INDEX = "staffIndex"
        const val SYNC_TIMEOUT_MS = 15_000L
    }
}
