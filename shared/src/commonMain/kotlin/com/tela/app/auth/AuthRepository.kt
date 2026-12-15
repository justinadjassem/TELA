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

    /**
     * Ramène un numéro saisi n'importe comment (« 90 00 00 00 », « +228 90-00-00-00 »,
     * « 0022890000000 ») au format international +228XXXXXXXX ; null si ce n'est pas un
     * numéro togolais.
     */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim()
        var digits = trimmed.filter(Char::isDigit)
        if (trimmed.startsWith("00") || (!trimmed.startsWith("+") && digits.startsWith("00"))) digits = digits.drop(2)
        val country = COUNTRY_PREFIX.drop(1)
        return when {
            digits.length == NATIONAL_LENGTH && !trimmed.startsWith("+") -> COUNTRY_PREFIX + digits
            digits.length == country.length + NATIONAL_LENGTH && digits.startsWith(country) -> "+$digits"
            else -> null
        }
    }

    /** +22890000000 → 90000000 ; vide si le numéro n'est pas togolais. */
    fun nationalDigits(international: String): String =
        international.takeIf { it.startsWith(COUNTRY_PREFIX) }?.drop(COUNTRY_PREFIX.length).orEmpty()

    /** Affichage d'un numéro enregistré : « +228 90 00 00 00 », ou tel quel s'il est étranger. */
    fun display(international: String): String {
        val national = nationalDigits(international)
        return if (national.length == NATIONAL_LENGTH) formatInternational(national) else international
    }
}
