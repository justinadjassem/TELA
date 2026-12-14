package com.tela.app.auth

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Implémentation sans réseau : aucun SMS n'est envoyé et seul le code [ACCEPTED_CODE] est
 * accepté. Sert sur iOS tant que Firebase n'y est pas branché, et pour les tests.
 */
class FakeAuthRepository : AuthRepository {
    private val _signedIn = MutableStateFlow(false)
    override val signedIn: StateFlow<Boolean> = _signedIn

    private var phoneNumber: String? = null
    override val currentPhoneNumber: String? get() = phoneNumber.takeIf { _signedIn.value }

    override suspend fun requestCode(phoneNumber: String): AuthResult {
        this.phoneNumber = phoneNumber
        delay(600)
        return AuthResult.Success
    }

    override suspend fun verifyCode(code: String): AuthResult {
        delay(600)
        if (code != ACCEPTED_CODE) return AuthResult.InvalidCode
        _signedIn.value = true
        return AuthResult.Success
    }

    override val currentDisplayName: String? get() = null

    override val googleSignInAvailable: Boolean get() = false

    override suspend fun signInWithGoogle(): AuthResult = AuthResult.UnknownError

    override suspend fun updateDisplayName(name: String) = Unit

    override fun signOut() {
        _signedIn.value = false
    }

    companion object {
        const val ACCEPTED_CODE = "123456"
    }
}
