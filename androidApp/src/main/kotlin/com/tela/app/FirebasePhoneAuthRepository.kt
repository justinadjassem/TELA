package com.tela.app

import android.app.Activity
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.tela.app.auth.AuthRepository
import com.tela.app.auth.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * Connexion par SMS avec Firebase Phone Auth.
 *
 * [currentActivity] fournit l'activité au premier plan : Firebase en a besoin pour vérifier
 * que la demande vient bien de l'app (Play Integrity, ou reCAPTCHA en repli).
 */
class FirebasePhoneAuthRepository(
    private val currentActivity: () -> Activity?,
) : AuthRepository {
    private val auth = FirebaseAuth.getInstance()

    private val _signedIn = MutableStateFlow(auth.currentUser != null)
    override val signedIn: StateFlow<Boolean> = _signedIn

    override val currentPhoneNumber: String? get() = auth.currentUser?.phoneNumber

    private var verificationId: String? = null
    private var lastPhoneNumber: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    init {
        auth.useAppLanguage()
        auth.addAuthStateListener { _signedIn.value = it.currentUser != null }
    }

    override suspend fun requestCode(phoneNumber: String): AuthResult {
        val activity = currentActivity() ?: return AuthResult.UnknownError
        return suspendCancellableCoroutine { continuation ->
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                    verificationId = id
                    resendToken = token
                    lastPhoneNumber = phoneNumber
                    if (continuation.isActive) continuation.resume(AuthResult.Success)
                }

                // Le SMS a été lu automatiquement, ou le numéro validé sans SMS : on connecte
                // directement, et signedIn passe à vrai sans saisie de code.
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    auth.signInWithCredential(credential).addOnCompleteListener { task ->
                        if (continuation.isActive) continuation.resume(task.toAuthResult())
                    }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    if (continuation.isActive) continuation.resume(e.toAuthResult(duringCodeEntry = false))
                }
            }
            val options = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .apply { resendToken?.takeIf { lastPhoneNumber == phoneNumber }?.let(::setForceResendingToken) }
                .build()
            PhoneAuthProvider.verifyPhoneNumber(options)
        }
    }

    override suspend fun verifyCode(code: String): AuthResult {
        val id = verificationId ?: return AuthResult.UnknownError
        val credential = PhoneAuthProvider.getCredential(id, code)
        return auth.signInWithCredential(credential).awaitResult()
    }

    override suspend fun updateDisplayName(name: String) {
        val user = auth.currentUser ?: return
        if (user.displayName == name) return
        val request = UserProfileChangeRequest.Builder().setDisplayName(name).build()
        // Un échec (hors ligne, par exemple) ne doit pas bloquer la connexion.
        user.updateProfile(request).awaitResult()
    }

    override fun signOut() {
        verificationId = null
        resendToken = null
        lastPhoneNumber = null
        auth.signOut()
    }
}

private suspend fun Task<*>.awaitResult(): AuthResult = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (continuation.isActive) continuation.resume(task.toAuthResult())
    }
}

private fun Task<*>.toAuthResult(): AuthResult =
    if (isSuccessful) AuthResult.Success
    else exception?.toAuthResult(duringCodeEntry = true) ?: AuthResult.UnknownError

private const val TAG = "TelaAuth"

private fun Exception.toAuthResult(duringCodeEntry: Boolean): AuthResult {
    Log.w(TAG, "Échec Firebase Auth (${(this as? FirebaseAuthException)?.errorCode})", this)
    return toAuthResultSilently(duringCodeEntry)
}

private fun Exception.toAuthResultSilently(duringCodeEntry: Boolean): AuthResult = when (this) {
    is FirebaseAuthInvalidCredentialsException ->
        if (duringCodeEntry) AuthResult.InvalidCode else AuthResult.InvalidPhoneNumber
    is FirebaseTooManyRequestsException -> AuthResult.TooManyRequests
    is FirebaseNetworkException -> AuthResult.NetworkError
    else -> AuthResult.UnknownError
}
