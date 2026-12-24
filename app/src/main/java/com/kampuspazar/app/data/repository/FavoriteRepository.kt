package com.kampuspazar.app.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.kampuspazar.app.data.Collections
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Beğeniler (favoriler). Her beğeni users/{uid}/favorites/{ilanId} belgesidir; ilanın
 * likeCount sayacı aynı toplu yazımda (batch) ±1 değişir. Güvenlik kuralları ikisinin
 * birlikte değişmesini zorunlu tutar; böylece sayaç şişirilemez.
 */
class FavoriteRepository(private val db: FirebaseFirestore) {

    private fun favorites(uid: String) =
        db.collection(Collections.USERS).document(uid).collection(Collections.FAVORITES)

    /** Beğenilen ilanların id'leri, en son beğenilen önce (canlı). */
    fun observeIds(uid: String): Flow<List<String>> = callbackFlow {
        val registration = favorites(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.map { it.id }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    suspend fun setFavorite(uid: String, listingId: String, favorite: Boolean) {
        val fav = favorites(uid).document(listingId)
        val listing = db.collection(Collections.LISTINGS).document(listingId)
        db.batch().apply {
            if (favorite) set(fav, mapOf("createdAt" to FieldValue.serverTimestamp())) else delete(fav)
            update(listing, "likeCount", FieldValue.increment(if (favorite) 1 else -1))
        }.commit().await()
    }
}
