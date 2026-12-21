package com.tela.app.data.store

import com.tela.app.data.Access
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Stockage en mémoire, perdu à la fermeture de l'app. Sert aux tests, et sur iOS tant que
 * Firebase n'y est pas branché.
 */
class InMemoryDocumentStore : DocumentStore {
    private data class State(
        val root: Map<String, Any?>? = null,
        val collections: Map<String, Map<String, Map<String, Any?>>> = emptyMap(),
    )

    private val state = MutableStateFlow(State())

    /** Accès simulé (tests) : le patron par défaut. */
    val accessState = MutableStateFlow<Access>(Access.Owner("local"))

    override val access: Flow<Access> get() = accessState

    override fun observeRoot(): Flow<Map<String, Any?>?> = state.map { it.root }

    override suspend fun getRoot(): Map<String, Any?>? = state.value.root

    override fun observeCollection(collection: String, filter: Filter?): Flow<List<Document>> =
        state.map { s ->
            s.collections[collection].orEmpty()
                .filter { (_, data) -> filter == null || data[filter.field] == filter.value }
                .map { (id, data) -> Document(id, data) }
        }

    override fun observeDocument(collection: String, id: String): Flow<Document?> =
        state.map { s -> s.collections[collection]?.get(id)?.let { Document(id, it) } }

    override fun write(writes: List<Write>) {
        state.update { s ->
            writes.fold(s) { acc, w ->
                when (w) {
                    is Write.Set -> if (w.collection == null) {
                        acc.copy(root = w.data)
                    } else {
                        val id = requireNotNull(w.id) { "Identifiant manquant pour ${w.collection}" }
                        val docs = acc.collections[w.collection].orEmpty() + (id to w.data)
                        acc.copy(collections = acc.collections + (w.collection to docs))
                    }
                    is Write.Delete -> {
                        val docs = acc.collections[w.collection].orEmpty() - w.id
                        acc.copy(collections = acc.collections + (w.collection to docs))
                    }
                    // Collections globales rangées à part, sous un nom préfixé.
                    is Write.SetGlobal -> {
                        val name = "@" + w.collection
                        acc.copy(collections = acc.collections + (name to (acc.collections[name].orEmpty() + (w.id to w.data))))
                    }
                    is Write.DeleteGlobal -> {
                        val name = "@" + w.collection
                        acc.copy(collections = acc.collections + (name to (acc.collections[name].orEmpty() - w.id)))
                    }
                }
            }
        }
    }
}
