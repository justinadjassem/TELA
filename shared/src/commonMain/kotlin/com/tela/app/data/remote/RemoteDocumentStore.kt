@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.tela.app.data.remote

import com.tela.app.data.Access
import com.tela.app.data.Permissions
import com.tela.app.data.store.Document
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.store.Filter
import com.tela.app.data.store.SyncStatus
import com.tela.app.data.store.Write
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Clock

/**
 * [DocumentStore] sur Firebase, commun à Android et iOS. Les données d'un atelier sont rangées
 * sous `workshops/{uid du patron}` ; le cache hors ligne de Firestore rend lectures et écritures
 * disponibles sans réseau.
 *
 * Une personne de l'équipe se connecte avec son numéro : `staffIndex/{numéro}` donne l'atelier
 * de son patron, et `workshops/{atelier}/staff/{numéro}` ses droits, suivis en direct.
 */
class RemoteDocumentStore(
    private val backend: FirestoreBackend,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : DocumentStore {

    /** L'utilisateur connecté ; les lectures repartent de zéro à chaque changement de compte. */
    private val user: Flow<RemoteUser?> = callbackFlow {
        val listener = backend.listenUser { trySend(it) }
        awaitClose { listener.remove() }
    }.distinctUntilChanged()

    /** Lecture d'un document pour résoudre l'accès : trouvé, absent, ou refusé par les règles. */
    private sealed interface Snap {
        data class Found(val data: Map<String, Any?>) : Snap
        data object Missing : Snap
        data object Denied : Snap
    }

    private fun snapFlow(path: String): Flow<Snap> = callbackFlow {
        var missingJob: Job? = null
        val listener = backend.listenDocument(
            path,
            includeMetadata = true,
            onSnapshot = { snapshot ->
                missingJob?.cancel()
                when {
                    snapshot.exists -> trySend(Snap.Found(snapshot.data))
                    // Absent du cache : on attend un peu la réponse du serveur avant de conclure,
                    // pour ne pas ouvrir le mauvais atelier au premier lancement.
                    snapshot.fromCache -> missingJob = launch {
                        delay(MISSING_GRACE_MS)
                        send(Snap.Missing)
                    }
                    else -> trySend(Snap.Missing)
                }
            },
            onError = { error ->
                missingJob?.cancel()
                backend.log("Lecture de $path impossible : ${error.message}")
                trySend(Snap.Denied)
            },
        )
        awaitClose { listener.remove() }
    }.distinctUntilChanged()

    override val access: StateFlow<Access> = user.flatMapLatest { u ->
        val phone = u?.phoneNumber
        when {
            u == null -> flowOf(Access.Unknown)
            // Connexion Google : pas de numéro, donc forcément un patron.
            phone == null -> flowOf(Access.Owner(u.uid))
            else -> {
                // Atelier rejoint pendant cette connexion : si le patron retire l'accès (le lien
                // disparaît), on affiche « Accès retiré » au lieu d'ouvrir un atelier vide.
                var joined: String? = null
                snapFlow("$STAFF_INDEX/$phone").flatMapLatest { index ->
                    val workshopId = (index as? Snap.Found)?.data?.get("workshopId") as? String
                    val former = joined
                    when {
                        workshopId == null && former != null -> flowOf(Access.Revoked(former))
                        workshopId == null || workshopId == u.uid -> flowOf(Access.Owner(u.uid))
                        else -> {
                            joined = workshopId
                            snapFlow("$WORKSHOPS/$workshopId/$STAFF/$phone").map { staff ->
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
        }
    }.stateIn(scope, SharingStarted.Eagerly, Access.Unknown)

    /** L'atelier ouvert : celui du patron connecté, ou celui de son patron pour l'équipe. */
    private val workshopId: Flow<String?> = access.map { it.workshopId }.distinctUntilChanged()

    private fun root(id: String) = "$WORKSHOPS/$id"

    override suspend fun phoneAvailable(phoneNumber: String): Boolean {
        val me = (access.value as? Access.Owner)?.workshopId ?: return false
        return suspendCancellableCoroutine { continuation ->
            backend.getDocument(
                "$STAFF_INDEX/$phoneNumber",
                serverOnly = true,
                onSnapshot = { snapshot ->
                    if (continuation.isActive) continuation.resume(!snapshot.exists || snapshot.data["workshopId"] == me)
                },
                // Lecture refusée : le numéro appartient à un autre atelier. Hors connexion, on
                // laisse faire : l'écriture sera vérifiée par les règles.
                onError = { error -> if (continuation.isActive) continuation.resume(!error.permissionDenied) },
            )
        }
    }

    // ------------------------------------------------------------ Synchronisation

    /** Lots envoyés depuis l'ouverture de l'app et pas encore confirmés par le serveur. */
    private val pending = MutableStateFlow(0)

    /** Écritures restées en attente d'une session précédente (app fermée hors connexion). */
    private val olderPending = MutableStateFlow(false)

    private val lastSyncedAt = MutableStateFlow<Long?>(null)

    init {
        backend.listenUser { u ->
            if (u == null) return@listenUser
            olderPending.value = true
            // Terminé tout de suite s'il n'y a rien en attente.
            backend.waitForPendingWrites { ok ->
                olderPending.value = false
                if (ok) markSynced()
            }
        }
    }

    private fun markSynced() {
        lastSyncedAt.value = now()
    }

    /**
     * Le serveur répond-il ? Déduit du document de l'atelier : une lecture servie par le cache
     * pendant plus de quelques secondes signifie que le serveur est injoignable.
     */
    private val online: Flow<Boolean?> = workshopId.flatMapLatest { id ->
        if (id == null) flowOf(true) else callbackFlow<Boolean?> {
            trySend(null)
            var offlineJob: Job? = null
            val listener = backend.listenDocument(
                root(id),
                includeMetadata = true,
                onSnapshot = { snapshot ->
                    offlineJob?.cancel()
                    if (snapshot.fromCache) {
                        // La première lecture vient souvent du cache, juste avant celle du serveur.
                        offlineJob = launch {
                            delay(OFFLINE_GRACE_MS)
                            send(false)
                        }
                    } else {
                        if (!snapshot.hasPendingWrites && pending.value == 0 && !olderPending.value) markSynced()
                        trySend(true)
                    }
                },
                onError = {},
            )
            awaitClose { listener.remove() }
        }
    }.distinctUntilChanged()

    override val syncStatus: Flow<SyncStatus> =
        combine(pending, olderPending, online, lastSyncedAt) { count, older, isOnline, last ->
            SyncStatus(pendingWrites = count + if (older) 1 else 0, online = isOnline, lastSyncedAt = last)
        }

    override suspend fun syncNow(): Boolean {
        if (access.value.workshopId == null) return true
        backend.enableNetwork()
        val done = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                backend.waitForPendingWrites { ok -> if (continuation.isActive) continuation.resume(ok) }
            }
        } ?: false
        if (done) markSynced()
        return done
    }

    // ------------------------------------------------------------ Lectures et écritures

    override fun observeRoot(): Flow<Map<String, Any?>?> = workshopId.flatMapLatest { id ->
        if (id == null) flowOf(null) else callbackFlow {
            val listener = backend.listenDocument(
                root(id),
                includeMetadata = false,
                onSnapshot = { trySend(it.data.takeIf { _ -> it.exists }) },
                onError = { backend.log("Lecture de l'atelier impossible : ${it.message}") },
            )
            awaitClose { listener.remove() }
        }
    }

    override suspend fun getRoot(): Map<String, Any?>? {
        val id = access.value.workshopId ?: return null
        // Le serveur d'abord, pour ne pas recréer un atelier existant sur un nouveau téléphone ;
        // le cache si l'appareil est hors connexion.
        return suspendCancellableCoroutine { continuation ->
            backend.getDocument(
                root(id),
                serverOnly = false,
                onSnapshot = { if (continuation.isActive) continuation.resume(it.data.takeIf { _ -> it.exists }) },
                // Lecture impossible : on ne sait pas si l'atelier existe. On ne crée rien, pour ne
                // pas écraser d'éventuelles données ; nouvel essai au prochain lancement.
                onError = { if (continuation.isActive) continuation.resumeWithException(IllegalStateException(it.message)) },
            )
        }
    }

    override fun observeCollection(collection: String, filter: Filter?): Flow<List<Document>> =
        workshopId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else callbackFlow {
                val listener = backend.listenQuery(
                    "${root(id)}/$collection",
                    filter?.field,
                    filter?.value,
                    onSnapshot = { docs -> trySend(docs.map { Document(it.id, it.data) }) },
                    onError = { error ->
                        backend.log("Lecture de $collection impossible : ${error.message}")
                        // Liste vide plutôt que rien : un écran qui combine plusieurs lectures ne
                        // doit pas rester bloqué parce que l'une d'elles échoue.
                        trySend(emptyList())
                    },
                )
                awaitClose { listener.remove() }
            }
        }

    override fun observeDocument(collection: String, id: String): Flow<Document?> =
        workshopId.flatMapLatest { workshop ->
            if (workshop == null) flowOf(null) else callbackFlow {
                val listener = backend.listenDocument(
                    "${root(workshop)}/$collection/$id",
                    includeMetadata = false,
                    onSnapshot = { trySend(if (it.exists) Document(it.id, it.data) else null) },
                    onError = { error ->
                        backend.log("Lecture de $collection/$id impossible : ${error.message}")
                        // Document interdit (droit retiré, par exemple) : comme absent.
                        trySend(null)
                    },
                )
                awaitClose { listener.remove() }
            }
        }

    override fun write(writes: List<Write>) {
        val id = access.value.workshopId
        if (id == null) {
            backend.log("Écriture ignorée : aucun atelier ouvert")
            return
        }
        val remote = writes.map { w ->
            when (w) {
                is Write.Set -> {
                    val collection = w.collection
                    val path = if (collection == null) root(id)
                    else "${root(id)}/$collection/${requireNotNull(w.id) { "Identifiant manquant pour $collection" }}"
                    RemoteWrite.Set(path, w.data)
                }
                is Write.Delete -> RemoteWrite.Delete("${root(id)}/${w.collection}/${w.id}")
                is Write.SetGlobal -> RemoteWrite.Set("${w.collection}/${w.id}", w.data)
                is Write.DeleteGlobal -> RemoteWrite.Delete("${w.collection}/${w.id}")
            }
        }
        // On n'attend pas la confirmation du serveur : hors connexion, elle n'arrive qu'au retour du
        // réseau. Le lot compte comme « en attente » jusque-là (réglages, synchronisation).
        pending.update { it + 1 }
        backend.commit(remote) { error ->
            pending.update { (it - 1).coerceAtLeast(0) }
            if (error == null) markSynced() else backend.log("Écriture refusée par Firestore : ${error.message}")
        }
    }

    private companion object {
        const val WORKSHOPS = "workshops"
        const val STAFF = "staff"
        const val STAFF_INDEX = "staffIndex"
        const val OFFLINE_GRACE_MS = 4_000L
        const val MISSING_GRACE_MS = 2_500L
        const val SYNC_TIMEOUT_MS = 15_000L
    }
}
