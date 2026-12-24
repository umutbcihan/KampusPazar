package com.kampuspazar.app.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kampuspazar.app.AppConfig
import com.kampuspazar.app.data.repository.AuthRepository
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.data.session.SessionState
import com.kampuspazar.app.util.CampusEmail
import com.kampuspazar.app.util.toUserMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** firestore.rules ile uyumlu üst sınırlar (kural: ad ≤ 60, bölüm ≤ 80). */
const val NAME_MAX = 50
const val DEPARTMENT_MAX = 60

private val EMAIL_HINT = "Yalnızca ${AppConfig.ALLOWED_EMAIL_SUFFIX} uzantılı öğrenci e-postaları kabul edilir."

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
)

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    var state by mutableStateOf(LoginUiState())
        private set

    fun onEmailChange(value: String) { state = state.copy(email = value, error = null) }
    fun onPasswordChange(value: String) { state = state.copy(password = value, error = null) }

    fun login() {
        if (state.loading) return
        if (!CampusEmail.isValid(state.email)) { state = state.copy(error = EMAIL_HINT); return }
        if (state.password.isEmpty()) { state = state.copy(error = "Şifrenizi girin."); return }
        state = state.copy(loading = true, error = null, info = null)
        viewModelScope.launch {
            // Başarılı girişte SessionManager durumu değiştirir ve ekran kendiliğinden geçer.
            runCatching { auth.login(state.email, state.password) }
                .onFailure { state = state.copy(error = it.toUserMessage()) }
            state = state.copy(loading = false)
        }
    }

    fun forgotPassword() {
        if (state.loading) return
        state = state.copy(loading = true, error = null, info = null)
        viewModelScope.launch {
            state = runCatching { auth.sendPasswordReset(state.email) }.fold(
                onSuccess = { state.copy(info = "Şifre sıfırlama bağlantısı ${state.email.trim()} adresine gönderildi.") },
                onFailure = { state.copy(error = it.toUserMessage()) },
            ).copy(loading = false)
        }
    }
}

data class RegisterUiState(
    val name: String = "",
    val department: String = "",
    val email: String = "",
    val password: String = "",
    val confirm: String = "",
    val loading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val error: String? = null,
) {
    /** Kullanıcı yazarken e-postanın hangi kampüse ait olduğunu gösterir. */
    val detectedCampus: String? get() = CampusEmail.campusOf(email)?.takeIf { CampusEmail.isValid(email) }
}

class RegisterViewModel(private val auth: AuthRepository) : ViewModel() {
    var state by mutableStateOf(RegisterUiState())
        private set

    fun onNameChange(v: String) { if (v.length <= NAME_MAX) state = state.copy(name = v, nameError = null, error = null) }
    fun onDepartmentChange(v: String) { if (v.length <= DEPARTMENT_MAX) state = state.copy(department = v, error = null) }
    fun onEmailChange(v: String) { state = state.copy(email = v, emailError = null, error = null) }
    fun onPasswordChange(v: String) { state = state.copy(password = v, passwordError = null, error = null) }
    fun onConfirmChange(v: String) { state = state.copy(confirm = v, confirmError = null, error = null) }

    fun register() {
        if (state.loading) return
        val s = state
        val checked = s.copy(
            nameError = if (s.name.trim().length < 3) "Ad soyad en az 3 karakter olmalı." else null,
            emailError = if (!CampusEmail.isValid(s.email)) EMAIL_HINT else null,
            passwordError = if (s.password.length < AppConfig.MIN_PASSWORD_LENGTH)
                "Şifre en az ${AppConfig.MIN_PASSWORD_LENGTH} karakter olmalı." else null,
            confirmError = if (s.confirm != s.password) "Şifreler eşleşmiyor." else null,
        )
        if (listOf(checked.nameError, checked.emailError, checked.passwordError, checked.confirmError).any { it != null }) {
            state = checked
            return
        }
        state = checked.copy(loading = true, error = null)
        viewModelScope.launch {
            runCatching { auth.register(s.name, s.department, s.email, s.password) }
                .onFailure { state = state.copy(error = it.toUserMessage()) }
            state = state.copy(loading = false)
        }
    }
}

class VerifyEmailViewModel(
    private val auth: AuthRepository,
    private val session: SessionManager,
) : ViewModel() {
    val email: String = (session.state.value as? SessionState.Unverified)?.email ?: auth.currentEmail.orEmpty()

    var checking by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var resendCooldown by mutableIntStateOf(0)
        private set

    init {
        // Kullanıcı e-postadaki bağlantıya tıkladığında, butona basmasına gerek kalmadan geçiş yapılsın.
        viewModelScope.launch {
            while (isActive) {
                delay(5_000)
                runCatching { if (auth.reloadAndCheckVerified()) session.refresh() }
            }
        }
    }

    fun check() {
        if (checking) return
        checking = true
        message = null
        viewModelScope.launch {
            runCatching { auth.reloadAndCheckVerified() }
                .onSuccess { verified ->
                    if (verified) session.refresh()
                    else message = "E-postanız henüz doğrulanmamış. Gelen kutunuzu (ve gereksiz klasörünü) kontrol edin."
                }
                .onFailure { message = it.toUserMessage() }
            checking = false
        }
    }

    fun resend() {
        if (resendCooldown > 0) return
        viewModelScope.launch {
            runCatching { auth.resendVerification() }
                .onSuccess {
                    message = "Doğrulama e-postası tekrar gönderildi."
                    resendCooldown = 60
                    while (resendCooldown > 0) { delay(1_000); resendCooldown-- }
                }
                .onFailure { message = it.toUserMessage() }
        }
    }

    fun logout() = auth.logout()
}
