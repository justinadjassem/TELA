package com.tela.app.auth

import kotlinx.coroutines.flow.StateFlow

/** Connexion par numéro de téléphone et code SMS. */
interface AuthRepository {
    /**
     * Vrai tant qu'un utilisateur est connecté. C'est la seule source de vérité : la connexion
     * peut aboutir sans saisie de code (validation automatique du SMS sur Android).
     */
    val signedIn: StateFlow<Boolean>

    /** Demande l'envoi d'un code SMS au numéro donné (format international, ex. +22890000000). */
    suspend fun requestCode(phoneNumber: String): AuthResult

    /** Vérifie le code saisi pour la dernière demande. */
    suspend fun verifyCode(code: String): AuthResult

    /** Numéro de l'utilisateur connecté, au format international ; null si personne n'est connecté. */
    val currentPhoneNumber: String?

    /** Nom de l'utilisateur connecté (fourni par Google, ou saisi à l'écran 02) ; null si inconnu. */
    val currentDisplayName: String?

    /** Vrai si la connexion Google est disponible sur cet appareil et configurée dans Firebase. */
    val googleSignInAvailable: Boolean

    /** Ouvre le choix du compte Google et connecte l'utilisateur. */
    suspend fun signInWithGoogle(): AuthResult

    /** Enregistre le nom de l'utilisateur connecté. */
    suspend fun updateDisplayName(name: String)

    fun signOut()
}

enum class AuthResult {
    Success,
    InvalidCode,
    InvalidPhoneNumber,
    TooManyRequests,
    NetworkError,
    /** Firebase refuse d'envoyer le SMS : facturation inactive, pays non autorisé, quota du projet atteint. */
    SmsUnavailable,
    /** Firebase n'a pas pu vérifier que la demande vient de l'app (Play Integrity, reCAPTCHA). */
    AppNotVerified,
    /** Aucun compte Google sur le téléphone. */
    NoGoogleAccount,
    /** L'utilisateur a fermé la fenêtre (choix du compte Google, par exemple) : rien à afficher. */
    Cancelled,
    UnknownError,
}

object PhoneRules {
    /** Togo uniquement pour l'instant. */
    const val COUNTRY_PREFIX = "+228"
    const val NATIONAL_LENGTH = 8

    /** Longueur des codes envoyés par Firebase Phone Auth. */
    const val CODE_LENGTH = 6

    /** 90000000 → « 90 00 00 00 » */
    fun formatNational(digits: String): String = digits.chunked(2).joinToString(" ")

    fun international(digits: String): String = COUNTRY_PREFIX + digits

    fun formatInternational(digits: String): String = "$COUNTRY_PREFIX ${formatNational(digits)}"
}
