package com.kampuspazar.app.data.session

import com.google.firebase.auth.FirebaseAuth
import com.kampuspazar.app.data.model.UserProfile
import com.kampuspazar.app.data.repository.UserRepository
import com.kampuspazar.app.util.CampusEmail
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class Unverified(val email: String) : SessionState
    data class SignedIn(val profile: UserProfile) : SessionState
}

/**
 * Uygulamanın tek doğruluk kaynağı olan oturum durumu. Hangi ekranların gösterileceğine
 * (giriş, e-posta doğrulama, ana uygulama) bu durum karar verir.
 */
class SessionManager(
    private val auth: FirebaseAuth,
    private val users: UserRepository,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        auth.addAuthStateListener { scope.launch { refresh() } }
    }

    suspend fun refresh() = mutex.withLock {
        val user = auth.currentUser
        _state.value = when {
            user == null -> SessionState.SignedOut
            // Kurallar zaten engeller; yine de öğrenci olmayan bir hesap oturumda tutulmaz.
            !CampusEmail.isValid(user.email) -> {
                auth.signOut()
                SessionState.SignedOut
            }
            !user.isEmailVerified -> SessionState.Unverified(user.email.orEmpty())
            else -> SessionState.SignedIn(users.getOrCreate(user))
        }
    }

    /** Ana uygulama ekranlarında çağrılır; o noktada kullanıcı mutlaka giriş yapmıştır. */
    fun requireProfile(): UserProfile =
        (state.value as? SessionState.SignedIn)?.profile ?: error("Oturum açık değil.")

    fun onProfileChanged(profile: UserProfile) {
        _state.update { if (it is SessionState.SignedIn) SessionState.SignedIn(profile) else it }
    }
}
