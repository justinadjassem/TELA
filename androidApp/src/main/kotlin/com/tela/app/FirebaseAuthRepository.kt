package com.tela.app

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.GoogleAuthProvider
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
 * Connexion avec Firebase Authentication : par SMS (Phone Auth) ou avec un compte Google
 * (Credential Manager).
 *
 * [currentActivity] fournit l'activité au premier plan : Firebase en a besoin pour vérifier
 * que la demande vient bien de l'app (Play Integrity, ou reCAPTCHA en repli), et le choix du
 * compte Google s'affiche par-dessus.
 */
class FirebaseAuthRepository(
    private val context: Context,
    private val currentActivity: () -> Activity?,
) : AuthRepository {
    private val auth = FirebaseAuth.getInstance()

    private val _signedIn = MutableStateFlow(auth.currentUser != null)
    override val signedIn: StateFlow<Boolean> = _signedIn

    override val currentPhoneNumber: String? get() = auth.currentUser?.phoneNumber

    override val currentDisplayName: String? get() = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }

    /**
     * Identifiant OAuth « Web » du projet, ajouté à google-services.json quand la connexion Google
     * est activée dans la console Firebase. Lu à l'exécution pour que l'app compile sans lui.
     */
    private val webClientId: String? by lazy {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (id == 0) null else context.getString(id)
    }

    override val googleSignInAvailable: Boolean get() = webClientId != null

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
                        if (continuation.isActive) continuation.resume(task.toAuthResult(duringCodeEntry = false))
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
        return auth.signInWithCredential(credential).awaitResult(duringCodeEntry = true)
    }

    override suspend fun signInWithGoogle(): AuthResult {
        val clientId = webClientId ?: return AuthResult.UnknownError
        val activity = currentActivity() ?: return AuthResult.UnknownError
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        val credential = try {
            CredentialManager.create(activity).getCredential(activity, request).credential
        } catch (e: GetCredentialCancellationException) {
            // Aussi renvoyé quand le projet est mal configuré (empreinte SHA-1 absente, par exemple).
            Log.i(TAG, "Choix du compte Google annulé : ${e.message}")
            return AuthResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.i(TAG, "Aucun compte Google : ${e.message}")
            return AuthResult.NoGoogleAccount
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Choix du compte Google impossible (${e.type})", e)
            return AuthResult.UnknownError
        }
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            Log.w(TAG, "Identifiant inattendu : ${credential.type}")
            return AuthResult.UnknownError
        }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
            .awaitResult(duringCodeEntry = false)
        // Les messages propres au SMS n'ont pas de sens ici.
        return if (result == AuthResult.InvalidPhoneNumber) AuthResult.UnknownError else result
    }

    override suspend fun updateDisplayName(name: String) {
        val user = auth.currentUser ?: return
        if (user.displayName == name) return
        val request = UserProfileChangeRequest.Builder().setDisplayName(name).build()
        // Un échec (hors ligne, par exemple) ne doit pas bloquer la connexion.
        user.updateProfile(request).awaitResult(duringCodeEntry = false)
    }

    override fun signOut() {
        verificationId = null
        resendToken = null
        lastPhoneNumber = null
        auth.signOut()
    }
}

private suspend fun Task<*>.awaitResult(duringCodeEntry: Boolean): AuthResult =
    suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (continuation.isActive) continuation.resume(task.toAuthResult(duringCodeEntry))
        }
    }

private fun Task<*>.toAuthResult(duringCodeEntry: Boolean): AuthResult =
    if (isSuccessful) AuthResult.Success
    else exception?.toAuthResult(duringCodeEntry) ?: AuthResult.UnknownError

private const val TAG = "TelaAuth"

private fun Exception.toAuthResult(duringCodeEntry: Boolean): AuthResult {
    Log.w(TAG, "Échec Firebase Auth (${(this as? FirebaseAuthException)?.errorCode})", this)
    return toAuthResultSilently(duringCodeEntry)
}

/**
 * Codes et messages renvoyés par Firebase quand c'est le projet, et non l'utilisateur, qui est
 * en cause. Certains n'arrivent que dans le message (BILLING_NOT_ENABLED, par exemple).
 */
private val SMS_UNAVAILABLE_MARKERS = listOf(
    "BILLING_NOT_ENABLED",
    "ERROR_OPERATION_NOT_ALLOWED",
    "OPERATION_NOT_ALLOWED",
    "QUOTA_EXCEEDED",
    "region enabled",
)
private val APP_NOT_VERIFIED_MARKERS = listOf(
    "ERROR_APP_NOT_AUTHORIZED",
    "ERROR_MISSING_CLIENT_IDENTIFIER",
    "ERROR_INVALID_APP_CREDENTIAL",
    "ERROR_MISSING_APP_CREDENTIAL",
    "PLAY_INTEGRITY",
    "Play Integrity",
    "reCAPTCHA",
)

private fun Exception.toAuthResultSilently(duringCodeEntry: Boolean): AuthResult {
    val text = listOfNotNull((this as? FirebaseAuthException)?.errorCode, message).joinToString(" ")
    return when {
        this is FirebaseNetworkException -> AuthResult.NetworkError
        SMS_UNAVAILABLE_MARKERS.any { it in text } -> AuthResult.SmsUnavailable
        this is FirebaseAuthMissingActivityForRecaptchaException ||
            APP_NOT_VERIFIED_MARKERS.any { it in text } -> AuthResult.AppNotVerified
        this is FirebaseTooManyRequestsException -> AuthResult.TooManyRequests
        this is FirebaseAuthInvalidCredentialsException ->
            if (duringCodeEntry) AuthResult.InvalidCode else AuthResult.InvalidPhoneNumber
        else -> AuthResult.UnknownError
    }
}
