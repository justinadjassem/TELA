package com.tela.app.data

import com.tela.app.data.remote.FirestoreBackend
import com.tela.app.data.remote.RemoteDocumentStore
import com.tela.app.data.remote.RemoteError
import com.tela.app.data.remote.RemoteListener
import com.tela.app.data.remote.RemoteSnapshot
import com.tela.app.data.remote.RemoteUser
import com.tela.app.data.remote.RemoteWrite
import com.tela.app.data.store.Write
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Faux Firebase : documents en mémoire, serveur toujours joignable, règles ignorées. */
private class FakeBackend : FirestoreBackend {
    val docs = mutableMapOf<String, Map<String, Any?>>()
    var user: RemoteUser? = null
    private val userListeners = mutableListOf<(RemoteUser?) -> Unit>()
    private val docListeners = mutableListOf<Pair<String, (RemoteSnapshot) -> Unit>>()
    val committed = mutableListOf<List<RemoteWrite>>()

    fun signIn(u: RemoteUser?) {
        user = u
        userListeners.toList().forEach { it(u) }
    }

    fun put(path: String, data: Map<String, Any?>?) {
        if (data == null) docs.remove(path) else docs[path] = data
        docListeners.filter { it.first == path }.forEach { it.second(snapshot(path)) }
    }

    private fun snapshot(path: String) =
        RemoteSnapshot(path.substringAfterLast('/'), docs.containsKey(path), docs[path].orEmpty(), fromCache = false, hasPendingWrites = false)

    override fun listenUser(onChange: (RemoteUser?) -> Unit): RemoteListener {
        userListeners += onChange
        onChange(user)
        return RemoteListener { userListeners -= onChange }
    }

    override fun listenDocument(path: String, includeMetadata: Boolean, onSnapshot: (RemoteSnapshot) -> Unit, onError: (RemoteError) -> Unit): RemoteListener {
        val entry = path to onSnapshot
        docListeners += entry
        onSnapshot(snapshot(path))
        return RemoteListener { docListeners -= entry }
    }

    override fun listenQuery(collectionPath: String, field: String?, value: Any?, onSnapshot: (List<RemoteSnapshot>) -> Unit, onError: (RemoteError) -> Unit): RemoteListener {
        onSnapshot(docs.keys.filter { it.substringBeforeLast('/') == collectionPath }.map(::snapshot))
        return RemoteListener {}
    }

    override fun getDocument(path: String, serverOnly: Boolean, onSnapshot: (RemoteSnapshot) -> Unit, onError: (RemoteError) -> Unit) = onSnapshot(snapshot(path))

    override fun commit(writes: List<RemoteWrite>, onComplete: (RemoteError?) -> Unit) {
        committed += writes
        onComplete(null)
    }

    override fun waitForPendingWrites(onComplete: (Boolean) -> Unit) = onComplete(true)
    override fun enableNetwork() = Unit
    override fun log(message: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteDocumentStoreTest {
    private val boss = RemoteUser("boss", "+22890000000")
    private val edem = RemoteUser("edem", "+22890000001")

    @Test
    fun ownerOpensOwnWorkshopAndWritesThere() = runTest {
        val backend = FakeBackend()
        val store = RemoteDocumentStore(backend, backgroundScope, now = { 0 })
        backend.signIn(boss)
        assertEquals(Access.Owner("boss"), store.access.first { it != Access.Unknown })

        store.write(listOf(Write.Set("orders", "o1", mapOf("title" to "Kaftan")), Write.SetGlobal("staffIndex", "+22890000001", mapOf("workshopId" to "boss"))))
        assertEquals(
            listOf(
                RemoteWrite.Set("workshops/boss/orders/o1", mapOf("title" to "Kaftan")),
                RemoteWrite.Set("staffIndex/+22890000001", mapOf("workshopId" to "boss")),
            ),
            backend.committed.single(),
        )
    }

    @Test
    fun staffJoinsBossWorkshopThenSeesRevocation() = runTest {
        val backend = FakeBackend()
        backend.docs["staffIndex/+22890000001"] = mapOf("workshopId" to "boss")
        backend.docs["workshops/boss/staff/+22890000001"] = mapOf(
            "memberId" to "m1", "name" to "Edem Kpodar", "active" to true,
            "permissions" to mapOf("clients" to true, "tasks" to true),
        )
        val store = RemoteDocumentStore(backend, backgroundScope, now = { 0 })
        backend.signIn(edem)
        val staff = assertIs<Access.Staff>(store.access.first { it != Access.Unknown })
        assertEquals("boss", staff.workshopId)
        assertEquals(Permissions(clients = true, tasks = true), staff.permissions)

        // Un droit coché par le patron arrive en direct.
        backend.put("workshops/boss/staff/+22890000001", backend.docs["workshops/boss/staff/+22890000001"]!! +
            ("permissions" to mapOf("clients" to true, "tasks" to true, "finances" to true)))
        assertEquals(true, store.access.first { it.permissions.finances }.permissions.finances)

        // Accès retiré pendant la connexion : « Accès retiré », pas un atelier vide.
        backend.put("workshops/boss/staff/+22890000001", null)
        backend.put("staffIndex/+22890000001", null)
        assertEquals(Access.Revoked("boss"), store.access.first { it !is Access.Staff })
        assertEquals(null, store.observeRoot().first())
    }
}
