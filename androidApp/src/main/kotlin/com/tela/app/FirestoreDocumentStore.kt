package com.tela.app

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.tela.app.data.store.Document
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.store.Filter
import com.tela.app.data.store.Write
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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
        // On n'attend pas la confirmation du serveur : hors connexion, elle n'arrive qu'au retour du réseau.
        batch.commit().addOnFailureListener { Log.w(TAG, "Écriture refusée par Firestore", it) }
    }

    private companion object {
        const val TAG = "TelaData"
        const val WORKSHOPS = "workshops"
    }
}
