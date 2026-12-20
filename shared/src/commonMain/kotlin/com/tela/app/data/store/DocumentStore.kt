package com.tela.app.data.store

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Stockage de documents de l'atelier connecté, indépendant de la plateforme.
 *
 * Toutes les opérations portent sur l'atelier de l'utilisateur connecté : le document racine
 * (l'atelier) et ses collections (clients, commandes…). Sans utilisateur connecté, les lectures
 * renvoient du vide et les écritures sont ignorées.
 *
 * Les écritures n'attendent pas le serveur : elles sont visibles tout de suite dans les lectures
 * en cours, même hors connexion, et partent quand le réseau revient.
 */
interface DocumentStore {
    fun observeRoot(): Flow<Map<String, Any?>?>

    /** Lit le document racine (depuis le cache si l'appareil est hors connexion). */
    suspend fun getRoot(): Map<String, Any?>?

    fun observeCollection(collection: String, filter: Filter? = null): Flow<List<Document>>

    fun observeDocument(collection: String, id: String): Flow<Document?>

    /** Applique toutes les écritures ensemble, ou aucune. */
    fun write(writes: List<Write>)

    /** État de l'envoi des écritures vers le serveur (réglages, écran 25). */
    val syncStatus: Flow<SyncStatus> get() = flowOf(SyncStatus())

    /**
     * Relance le réseau et attend que les écritures en attente soient reçues par le serveur.
     * Vrai si tout est parti ; faux si le serveur reste injoignable.
     */
    suspend fun syncNow(): Boolean = true
}

data class SyncStatus(
    /** Lots d'écritures pas encore confirmés par le serveur. */
    val pendingWrites: Int = 0,
    /** null tant qu'on ne sait pas encore si le serveur répond. */
    val online: Boolean? = true,
    /** Dernière confirmation du serveur (millisecondes), depuis l'ouverture de l'app. */
    val lastSyncedAt: Long? = null,
)

data class Document(val id: String, val data: Map<String, Any?>)

/** Filtre d'égalité simple sur un champ. */
data class Filter(val field: String, val value: Any)

sealed interface Write {
    /** Remplace le document. [collection] null désigne le document racine de l'atelier. */
    data class Set(val collection: String?, val id: String?, val data: Map<String, Any?>) : Write

    data class Delete(val collection: String, val id: String) : Write
}

object Collections {
    const val MEASUREMENTS = "measurements"
    const val TEMPLATES = "templates"
    const val CLIENTS = "clients"
    const val ORDERS = "orders"
    const val GROUPS = "groups"
    const val MEASUREMENT_VERSIONS = "measurementVersions"
    const val TEAM = "team"
    const val TASKS = "tasks"
    const val APPRENTICESHIPS = "apprenticeships"
    const val SALARIES = "salaryPayments"
    const val ROLES = "roles"
}
