package com.tela.app.auth

/** Connexion par numéro de téléphone et code SMS. */
interface AuthRepository {
    /** Demande l'envoi d'un code SMS au numéro donné (format international, ex. +22890000000). */
    suspend fun requestCode(phoneNumber: String): AuthResult

    /** Vérifie le code saisi pour la dernière demande. */
    suspend fun verifyCode(code: String): AuthResult
}

enum class AuthResult { Success, InvalidCode, NetworkError, UnknownError }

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
