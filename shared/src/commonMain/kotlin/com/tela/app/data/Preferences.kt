package com.tela.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Petits réglages gardés sur le téléphone seulement (pas dans Firestore) : étapes de « Bien
 * démarrer » déjà vues, notifications déjà lues. [version] change à chaque écriture, pour que les
 * écrans se mettent à jour.
 */
abstract class Preferences {
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version

    protected abstract fun read(key: String): String?
    protected abstract fun write(key: String, value: String)

    fun getStrings(key: String): Set<String> = read(key)?.split('\n')?.filter(String::isNotEmpty)?.toSet().orEmpty()

    fun putStrings(key: String, values: Set<String>) {
        write(key, values.joinToString("\n"))
        _version.value++
    }

    fun getBoolean(key: String): Boolean = read(key) == "true"

    fun putBoolean(key: String, value: Boolean) {
        write(key, value.toString())
        _version.value++
    }

    companion object {
        const val TEMPLATES_CHECKED = "onboarding.templatesChecked"
        const val SEEN_ALERTS = "home.seenAlerts"
    }
}

/** En mémoire : tests, et plateformes sans stockage branché. */
class MemoryPreferences : Preferences() {
    private val values = mutableMapOf<String, String>()
    override fun read(key: String): String? = values[key]
    override fun write(key: String, value: String) {
        values[key] = value
    }
}
