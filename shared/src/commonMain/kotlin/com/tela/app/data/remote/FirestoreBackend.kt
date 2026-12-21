package com.tela.app.data.remote

/**
 * Accès minimal à Firebase (Firestore et utilisateur connecté), fourni par chaque plateforme :
 * en Kotlin avec le SDK Android, en Swift avec le SDK iOS. Tout le reste (atelier ouvert, droits
 * de l'équipe, synchronisation) est écrit une seule fois dans [RemoteDocumentStore].
 *
 * Les chemins sont ceux de Firestore (« workshops/abc/orders/xyz »). Les valeurs lues sont des
 * String, Long, Double, Boolean, List et Map ; les rappels arrivent sur le fil principal.
 */
interface FirestoreBackend {
    /** Utilisateur connecté, à chaque changement (null : personne). */
    fun listenUser(onChange: (RemoteUser?) -> Unit): RemoteListener

    /**
     * Suit un document. Avec [includeMetadata], un rappel arrive aussi quand seule la provenance
     * change (cache → serveur), ce qui sert à savoir si le serveur répond.
     */
    fun listenDocument(
        path: String,
        includeMetadata: Boolean,
        onSnapshot: (RemoteSnapshot) -> Unit,
        onError: (RemoteError) -> Unit,
    ): RemoteListener

    /** Suit une collection, filtrée par égalité sur un champ si [field] n'est pas null. */
    fun listenQuery(
        collectionPath: String,
        field: String?,
        value: Any?,
        onSnapshot: (List<RemoteSnapshot>) -> Unit,
        onError: (RemoteError) -> Unit,
    ): RemoteListener

    /** Lit un document une fois : depuis le serveur seulement si [serverOnly], sinon cache en repli. */
    fun getDocument(path: String, serverOnly: Boolean, onSnapshot: (RemoteSnapshot) -> Unit, onError: (RemoteError) -> Unit)

    /** Applique les écritures ensemble ; [onComplete] quand le serveur a répondu (null : accepté). */
    fun commit(writes: List<RemoteWrite>, onComplete: (RemoteError?) -> Unit)

    /** Rappelé quand toutes les écritures en attente ont atteint le serveur (faux : échec). */
    fun waitForPendingWrites(onComplete: (Boolean) -> Unit)

    fun enableNetwork()

    fun log(message: String)
}

data class RemoteUser(val uid: String, val phoneNumber: String?)

class RemoteSnapshot(
    val id: String,
    val exists: Boolean,
    val data: Map<String, Any?>,
    val fromCache: Boolean,
    val hasPendingWrites: Boolean,
)

class RemoteError(val permissionDenied: Boolean, val message: String)

sealed interface RemoteWrite {
    data class Set(val path: String, val data: Map<String, Any?>) : RemoteWrite

    data class Delete(val path: String) : RemoteWrite
}

fun interface RemoteListener {
    fun remove()
}
