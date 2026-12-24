package com.kampuspazar.app.data.repository

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.kampuspazar.app.data.Collections
import com.kampuspazar.app.data.model.UserProfile
import com.kampuspazar.app.data.toUserProfile
import com.kampuspazar.app.util.CampusEmail
import kotlinx.coroutines.tasks.await

class UserRepository(private val db: FirebaseFirestore) {

    private val users get() = db.collection(Collections.USERS)

    suspend fun create(uid: String, name: String, email: String, department: String): UserProfile {
        val profile = UserProfile(
            uid = uid,
            name = name.trim(),
            email = email,
            campus = requireNotNull(CampusEmail.campusOf(email)) { "Geçersiz öğrenci e-postası." },
            department = department.trim(),
        )
        users.document(uid).set(
            mapOf(
                "name" to profile.name,
                "email" to profile.email,
                "campus" to profile.campus,
                "department" to profile.department,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        return profile
    }

    /**
     * Profil belgesini getirir; kayıt sırasında oluşturulamadıysa (ör. bağlantı koptuysa)
     * şimdi oluşturur. Ağ yoksa Auth bilgilerinden geçici bir profil döner.
     */
    suspend fun getOrCreate(user: FirebaseUser): UserProfile {
        val email = user.email.orEmpty()
        val fallbackName = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@')
        return runCatching {
            users.document(user.uid).get().await().toUserProfile()
                ?: create(user.uid, fallbackName, email, department = "")
        }.getOrElse {
            UserProfile(user.uid, fallbackName, email, CampusEmail.campusOf(email).orEmpty(), "")
        }
    }

    /** Başka bir öğrencinin profili (satıcı dolabı ekranı için). */
    suspend fun get(uid: String): UserProfile? = users.document(uid).get().await().toUserProfile()

    suspend fun update(uid: String, name: String, department: String) {
        users.document(uid).update(mapOf("name" to name.trim(), "department" to department.trim())).await()
    }
}
