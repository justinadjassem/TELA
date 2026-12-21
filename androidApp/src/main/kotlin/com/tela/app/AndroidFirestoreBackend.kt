package com.tela.app

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.tela.app.data.remote.FirestoreBackend
import com.tela.app.data.remote.RemoteError
import com.tela.app.data.remote.RemoteListener
import com.tela.app.data.remote.RemoteSnapshot
import com.tela.app.data.remote.RemoteUser
import com.tela.app.data.remote.RemoteWrite

/** [FirestoreBackend] avec le SDK Firebase Android : une simple traduction des appels. */
class AndroidFirestoreBackend(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : FirestoreBackend {

    override fun listenUser(onChange: (RemoteUser?) -> Unit): RemoteListener {
        val listener = FirebaseAuth.AuthStateListener { a ->
            onChange(a.currentUser?.let { RemoteUser(it.uid, it.phoneNumber?.takeIf(String::isNotEmpty)) })
        }
        auth.addAuthStateListener(listener)
        return RemoteListener { auth.removeAuthStateListener(listener) }
    }

    override fun listenDocument(
        path: String,
        includeMetadata: Boolean,
        onSnapshot: (RemoteSnapshot) -> Unit,
        onError: (RemoteError) -> Unit,
    ): RemoteListener {
        val changes = if (includeMetadata) MetadataChanges.INCLUDE else MetadataChanges.EXCLUDE
        val registration = db.document(path).addSnapshotListener(changes) { snapshot, error ->
            when {
                error != null -> onError(error.toRemote())
                snapshot != null -> onSnapshot(snapshot.toRemote())
            }
        }
        return RemoteListener { registration.remove() }
    }

    override fun listenQuery(
        collectionPath: String,
        field: String?,
        value: Any?,
        onSnapshot: (List<RemoteSnapshot>) -> Unit,
        onError: (RemoteError) -> Unit,
    ): RemoteListener {
        var query: Query = db.collection(collectionPath)
        if (field != null) query = query.whereEqualTo(field, value)
        val registration = query.addSnapshotListener { snapshot, error ->
            when {
                error != null -> onError(error.toRemote())
                snapshot != null -> onSnapshot(snapshot.documents.map { it.toRemote() })
            }
        }
        return RemoteListener { registration.remove() }
    }

    override fun getDocument(path: String, serverOnly: Boolean, onSnapshot: (RemoteSnapshot) -> Unit, onError: (RemoteError) -> Unit) {
        db.document(path).get(if (serverOnly) Source.SERVER else Source.DEFAULT).addOnCompleteListener { task ->
            val result = task.result
            if (task.isSuccessful && result != null) onSnapshot(result.toRemote())
            else onError((task.exception as? FirebaseFirestoreException)?.toRemote() ?: RemoteError(false, task.exception?.message.orEmpty()))
        }
    }

    override fun commit(writes: List<RemoteWrite>, onComplete: (RemoteError?) -> Unit) {
        val batch = db.batch()
        writes.forEach { w ->
            when (w) {
                is RemoteWrite.Set -> batch.set(db.document(w.path), w.data)
                is RemoteWrite.Delete -> batch.delete(db.document(w.path))
            }
        }
        batch.commit().addOnCompleteListener { task ->
            onComplete(
                if (task.isSuccessful) null
                else (task.exception as? FirebaseFirestoreException)?.toRemote() ?: RemoteError(false, task.exception?.message.orEmpty())
            )
        }
    }

    override fun waitForPendingWrites(onComplete: (Boolean) -> Unit) {
        db.waitForPendingWrites().addOnCompleteListener { onComplete(it.isSuccessful) }
    }

    override fun enableNetwork() {
        db.enableNetwork()
    }

    override fun log(message: String) {
        Log.w("TelaData", message)
    }

    private fun DocumentSnapshot.toRemote() = RemoteSnapshot(
        id = id,
        exists = exists(),
        data = data.orEmpty(),
        fromCache = metadata.isFromCache,
        hasPendingWrites = metadata.hasPendingWrites(),
    )

    private fun FirebaseFirestoreException.toRemote() =
        RemoteError(permissionDenied = code == FirebaseFirestoreException.Code.PERMISSION_DENIED, message = message.orEmpty())
}
