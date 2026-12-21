package com.tela.app.feature.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.auth.AuthRepository
import com.tela.app.auth.AuthResult
import com.tela.app.auth.PhoneRules
import com.tela.app.data.repository.KnownName
import com.tela.app.data.repository.WorkshopRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInState(
    val name: String = "",
    val phoneDigits: String = "",
    val code: String = "",
    val busy: Boolean = false,
    val error: AuthResult? = null,
    val resendInSeconds: Int = 0,
    /** Passe à vrai une fois le code envoyé : l'écran de saisie du code peut s'ouvrir. */
    val codeSent: Boolean = false,
    val signedIn: Boolean = false,
    val googleAvailable: Boolean = false,
    /**
     * Code validé, mais l'atelier ne connaît pas encore le nom de la personne (première
     * connexion) : l'écran « Comment vous appelez-vous ? » s'affiche avant l'accueil.
     */
    val needsName: Boolean = false,
) {
    /** Le numéro suffit : le nom n'est demandé qu'à la première connexion, après le code. */
    val canRequestCode: Boolean
        get() = !busy && phoneDigits.length == PhoneRules.NATIONAL_LENGTH

    val canSubmitName: Boolean get() = !busy && name.isNotBlank()
}

class SignInViewModel(
    private val auth: AuthRepository,
    private val workshops: WorkshopRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(
        SignInState(signedIn = auth.signedIn.value, googleAvailable = auth.googleSignInAvailable)
    )
    val state: StateFlow<SignInState> = _state.asStateFlow()

    private var countdown: Job? = null

    init {
        viewModelScope.launch {
            auth.signedIn.collect { signedIn ->
                if (signedIn) {
                    countdown?.cancel()
                    _state.update { it.copy(busy = true) }
                    when (workshops.knownName()) {
                        // Atelier ou fiche d'équipe connus : directement l'accueil.
                        is KnownName.Yes -> finish(null)
                        // Première connexion : le nom de Google s'il y en a un, sinon on le demande.
                        KnownName.No -> {
                            val google = auth.currentDisplayName.orEmpty()
                            if (google.isNotBlank()) finish(google)
                            else _state.update { it.copy(busy = false, needsName = true, signedIn = false) }
                        }
                        // Atelier illisible (hors connexion sur un nouveau téléphone) : on entre
                        // quand même ; l'atelier sera créé au prochain lancement.
                        KnownName.Unknown -> _state.update { it.copy(signedIn = true, busy = false) }
                    }
                } else {
                    _state.update { it.copy(signedIn = false, needsName = false) }
                }
            }
        }
    }

    /** Première connexion : le nom saisi crée l'atelier, puis l'accueil s'ouvre. */
    fun submitName() {
        val name = _state.value.name.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty() || _state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch { finish(name) }
    }

    /** Crée l'atelier si besoin (sans effet s'il existe), puis ouvre l'accueil. */
    private suspend fun finish(name: String?) {
        if (name != null) auth.updateDisplayName(name)
        try {
            workshops.ensureWorkshop(name.orEmpty(), auth.currentPhoneNumber.orEmpty())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Atelier illisible : nouvel essai au prochain lancement.
        }
        _state.update { it.copy(signedIn = true, busy = false, needsName = false) }
    }

    fun signOut() {
        countdown?.cancel()
        _state.value = SignInState(googleAvailable = auth.googleSignInAvailable)
        auth.signOut()
    }

    fun signInWithGoogle() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val result = auth.signInWithGoogle()
            // En cas de succès, c'est auth.signedIn qui fait passer l'état à « connecté ».
            _state.update { it.copy(busy = result == AuthResult.Success, error = result.takeIf { r -> r != AuthResult.Success }) }
        }
    }

    /** Efface l'erreur affichée quand on change d'écran. */
    fun clearError() = _state.update { it.copy(error = null) }

    fun onNameChange(value: String) = _state.update { it.copy(name = value.take(60)) }

    fun onPhoneChange(value: String) = _state.update {
        it.copy(phoneDigits = value.filter(Char::isDigit).take(PhoneRules.NATIONAL_LENGTH), error = null)
    }

    fun requestCode() {
        val current = _state.value
        if (!current.canRequestCode) return
        sendCode()
    }

    fun resendCode() {
        val current = _state.value
        if (current.busy || current.resendInSeconds > 0) return
        sendCode()
    }

    /** Le code se valide tout seul dès que le dernier chiffre est saisi. */
    fun onCodeChange(value: String) {
        if (_state.value.busy) return
        val code = value.filter(Char::isDigit).take(PhoneRules.CODE_LENGTH)
        _state.update { it.copy(code = code, error = null) }
        if (code.length == PhoneRules.CODE_LENGTH) verify(code)
    }

    /** À appeler quand la navigation vers l'écran du code a été faite. */
    fun onCodeScreenShown() = _state.update { it.copy(codeSent = false) }

    private fun sendCode() {
        _state.update { it.copy(busy = true, error = null, code = "") }
        viewModelScope.launch {
            val result = auth.requestCode(PhoneRules.international(_state.value.phoneDigits))
            if (result == AuthResult.Success) {
                _state.update { it.copy(busy = false, codeSent = true) }
                startCountdown()
            } else {
                _state.update { it.copy(busy = false, error = result) }
            }
        }
    }

    private fun verify(code: String) {
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = auth.verifyCode(code)
            // En cas de succès, c'est auth.signedIn qui fait passer l'état à « connecté ».
            _state.update {
                if (result == AuthResult.Success) it.copy(busy = false)
                else it.copy(busy = false, code = "", error = result)
            }
        }
    }

    private fun startCountdown() {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (remaining in RESEND_DELAY_SECONDS downTo 0) {
                _state.update { it.copy(resendInSeconds = remaining) }
                if (remaining > 0) delay(1_000)
            }
        }
    }

    private companion object {
        const val RESEND_DELAY_SECONDS = 60
    }
}
