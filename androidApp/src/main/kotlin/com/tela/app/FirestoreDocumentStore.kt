package com.tela.app

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.tela.app.data.store.Document
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.store.Filter
import com.tela.app.data.store.SyncStatus
import com.tela.app.data.store.Write
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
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
 * `workshops/{uid}` ; le cache hors ligne de Firestore (actif par défaut sur Android) rend
 * les lectures et écritures disponibles sans réseau.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreDocumentStore(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : DocumentStore {

    /** L'uid de l'utilisateur connecté ; les lectures repartent de zéro à chaque changement de compte. */
    private val uid: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    private fun root(uid: String): DocumentReference = db.collection(WORKSHOPS).document(uid)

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
        val uid = auth.currentUser?.uid ?: return null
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
                            return@addSnapshotListener
                        }
                        trySend(snapshot?.takeIf { it.exists() }?.let { Document(it.id, it.data.orEmpty()) })
                    }
                awaitClose { registration.remove() }
            }
        }

    override fun write(writes: List<Write>) {
        val uid = auth.currentUser?.uid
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
        const val SYNC_TIMEOUT_MS = 15_000L
    }
}
