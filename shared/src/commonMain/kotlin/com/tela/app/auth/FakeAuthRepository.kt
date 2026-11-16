package com.tela.app.auth

import kotlinx.coroutines.delay

/**
 * Implémentation provisoire, sans réseau : aucun SMS n'est envoyé et seul le code
 * [ACCEPTED_CODE] est accepté. À remplacer par Firebase Phone Auth.
 */
class FakeAuthRepository : AuthRepository {
    override suspend fun requestCode(phoneNumber: String): AuthResult {
        delay(600)
        return AuthResult.Success
    }

    override suspend fun verifyCode(code: String): AuthResult {
        delay(600)
        return if (code == ACCEPTED_CODE) AuthResult.Success else AuthResult.InvalidCode
    }

    companion object {
        const val ACCEPTED_CODE = "123456"
    }
}
