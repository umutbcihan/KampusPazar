package com.kampuspazar.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.kampuspazar.app.AppConfig
import com.kampuspazar.app.util.CampusEmail
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository(
    private val auth: FirebaseAuth,
    private val users: UserRepository,
) {
    val currentEmail: String? get() = auth.currentUser?.email

    /**
     * Yeni öğrenci hesabı açar ve doğrulama e-postası gönderir.
     * Hesap oluşturulduğu anda oturum durumu değişip ekran kapanacağı için kalan adımlar
     * iptal edilemez (NonCancellable) bağlamda tamamlanır.
     */
    suspend fun register(name: String, department: String, email: String, password: String) {
        val normalized = CampusEmail.normalize(email)
        require(CampusEmail.isValid(normalized)) {
            "Sadece ${AppConfig.ALLOWED_EMAIL_SUFFIX} uzantılı öğrenci e-postası ile kayıt olunabilir."
        }
        val user = auth.createUserWithEmailAndPassword(normalized, password).await().user
            ?: error("Hesap oluşturulamadı.")
        withContext(NonCancellable) {
            runCatching {
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await()
            }
            runCatching { users.create(user.uid, name, normalized, department) }
            user.sendEmailVerification().await()
        }
    }

    suspend fun login(email: String, password: String) {
        val normalized = CampusEmail.normalize(email)
        require(CampusEmail.isValid(normalized)) {
            "Lütfen ${AppConfig.ALLOWED_EMAIL_SUFFIX} uzantılı öğrenci e-postanızı girin."
        }
        auth.signInWithEmailAndPassword(normalized, password).await()
    }

    /**
     * Kullanıcı bilgisini sunucudan yeniler. Doğrulanmışsa kimlik belirteci (ID token) de
     * yenilenir; aksi halde güvenlik kurallarındaki email_verified alanı eski kalır.
     */
    suspend fun reloadAndCheckVerified(): Boolean {
        val user = auth.currentUser ?: return false
        user.reload().await()
        val verified = auth.currentUser?.isEmailVerified == true
        if (verified) auth.currentUser?.getIdToken(true)?.await()
        return verified
    }

    suspend fun resendVerification() {
        auth.currentUser?.sendEmailVerification()?.await()
    }

    suspend fun sendPasswordReset(email: String) {
        val normalized = CampusEmail.normalize(email)
        require(CampusEmail.isValid(normalized)) { "Önce geçerli bir öğrenci e-postası girin." }
        auth.sendPasswordResetEmail(normalized).await()
    }

    fun logout() = auth.signOut()
}
