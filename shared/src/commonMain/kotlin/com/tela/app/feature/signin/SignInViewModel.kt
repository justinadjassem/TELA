package com.tela.app.feature.signin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.auth.AuthRepository
import com.tela.app.auth.AuthResult
import com.tela.app.auth.PhoneRules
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
) {
    val canRequestCode: Boolean
        get() = !busy && name.isNotBlank() && phoneDigits.length == PhoneRules.NATIONAL_LENGTH
}

class SignInViewModel(
    private val auth: AuthRepository,
    private val workshops: WorkshopRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SignInState(signedIn = auth.signedIn.value))
    val state: StateFlow<SignInState> = _state.asStateFlow()

    private var countdown: Job? = null

    init {
        viewModelScope.launch {
            auth.signedIn.collect { signedIn ->
                if (signedIn) {
                    countdown?.cancel()
                    val name = _state.value.name.trim()
                    if (name.isNotEmpty()) auth.updateDisplayName(name)
                    // Crée l'atelier et son catalogue à la première connexion ; sans effet ensuite.
                    try {
                        workshops.ensureWorkshop(name, auth.currentPhoneNumber.orEmpty())
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Atelier illisible (hors connexion sur un nouveau téléphone, par exemple) :
                        // nouvel essai au prochain lancement.
                    }
                    _state.update { it.copy(signedIn = true, busy = false) }
                } else {
                    _state.update { it.copy(signedIn = false) }
                }
            }
        }
    }

    fun signOut() {
        countdown?.cancel()
        _state.value = SignInState()
        auth.signOut()
    }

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
