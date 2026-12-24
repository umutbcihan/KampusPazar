package com.kampuspazar.app.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.kampuspazar.app.data.Collections
import com.kampuspazar.app.data.model.Review
import com.kampuspazar.app.data.model.UserProfile
import com.kampuspazar.app.data.toReview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Satıcı puanlama ve yorum işlemleri.
 * Her öğrenci başka bir öğrenciye tek bir değerlendirme bırakabilir veya güncelleyebilir.
 */
class ReviewRepository(private val db: FirebaseFirestore) {

    private fun reviewsOf(sellerId: String) =
        db.collection(Collections.USERS).document(sellerId).collection(Collections.REVIEWS)

    fun observeReviews(sellerId: String): Flow<List<Review>> = callbackFlow {
        val registration = reviewsOf(sellerId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { it.toReview() }.orEmpty()
            trySend(items.sortedByDescending { it.createdAt })
        }
        awaitClose { registration.remove() }
    }

    suspend fun submitReview(sellerId: String, reviewer: UserProfile, rating: Int, comment: String) {
        require(sellerId != reviewer.uid) { "Kendinizi değerlendiremezsiniz." }
        require(rating in 1..5) { "Puan 1 ile 5 arasında olmalı." }
        reviewsOf(sellerId).document(reviewer.uid).set(
            mapOf(
                "reviewerId" to reviewer.uid,
                "reviewerName" to reviewer.name,
                "rating" to rating,
                "comment" to comment.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }
}

