package com.tela.app.ios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Abonnement à arrêter (fin de vie d'un écran SwiftUI). */
fun interface Closeable {
    fun close()
}

/**
 * Suit un flux Kotlin depuis Swift : [onEach] reçoit chaque valeur sur le fil principal.
 * Swift convertit la valeur reçue vers son type (état d'un ViewModel, par exemple).
 */
fun watch(flow: Flow<*>, onEach: (Any?) -> Unit): Closeable {
    val scope = MainScope()
    scope.launch { flow.collect { onEach(it) } }
    return Closeable { scope.cancel() }
}

/**
 * Un ViewModel Kotlin tenu par un écran SwiftUI : [clear] l'arrête quand l'écran disparaît
 * (ses lectures Firestore s'arrêtent avec lui).
 */
class ViewModelBox<VM : ViewModel>(val viewModel: VM) {
    private val store = ViewModelStore().also { it.put("vm", viewModel) }

    fun clear() = store.clear()
}
