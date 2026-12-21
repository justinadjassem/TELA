package com.tela.app.ios

import com.tela.app.auth.AuthRepository
import com.tela.app.auth.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Connexion par SMS sur iPhone, fournie en Swift avec Firebase Auth (SDK iOS). Les rappels
 * arrivent sur le fil principal.
 */
interface PhoneAuthBackend {
    fun isSignedIn(): Boolean
    fun listenSignedIn(onChange: (Boolean) -> Unit)
    fun currentPhoneNumber(): String?
    fun currentDisplayName(): String?
    fun requestCode(phoneNumber: String, onResult: (AuthResult) -> Unit)
    fun verifyCode(code: String, onResult: (AuthResult) -> Unit)
    fun updateDisplayName(name: String, onDone: () -> Unit)
    fun signOut()
}

/** [AuthRepository] adossé à l'adaptateur Swift. La connexion Google viendra plus tard sur iPhone. */
class IosAuthRepository(private val backend: PhoneAuthBackend) : AuthRepository {
    private val _signedIn = MutableStateFlow(backend.isSignedIn())
    override val signedIn: StateFlow<Boolean> = _signedIn

    init {
        backend.listenSignedIn { _signedIn.value = it }
    }

    override val currentPhoneNumber: String? get() = backend.currentPhoneNumber()
    override val currentDisplayName: String? get() = backend.currentDisplayName()?.takeIf { it.isNotBlank() }
    override val googleSignInAvailable: Boolean get() = false

    override suspend fun requestCode(phoneNumber: String): AuthResult =
        suspendCancellableCoroutine { c -> backend.requestCode(phoneNumber) { if (c.isActive) c.resume(it) } }

    override suspend fun verifyCode(code: String): AuthResult =
        suspendCancellableCoroutine { c -> backend.verifyCode(code) { if (c.isActive) c.resume(it) } }

    override suspend fun signInWithGoogle(): AuthResult = AuthResult.UnknownError

    override suspend fun updateDisplayName(name: String) =
        suspendCancellableCoroutine { c -> backend.updateDisplayName(name) { if (c.isActive) c.resume(Unit) } }

    override fun signOut() = backend.signOut()
}
