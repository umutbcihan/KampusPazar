package com.kampuspazar.app.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.kampuspazar.app.AppConfig
import com.kampuspazar.app.data.Collections
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.data.model.FeedSnapshot
import com.kampuspazar.app.data.model.ItemCondition
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.ListingDraft
import com.kampuspazar.app.data.model.ListingStatus
import com.kampuspazar.app.data.model.UserProfile
import com.kampuspazar.app.data.toListing
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * İlanlarla ilgili tüm işlemler. Okumalar Firestore anlık görüntü dinleyicileri (snapshot listener)
 * ile Flow'a çevrilir: veritabanındaki her değişiklik ekrana kendiliğinden yansır.
 */
class ListingRepository(
    private val db: FirebaseFirestore,
    private val images: ImageRepository,
) {
    private val listings get() = db.collection(Collections.LISTINGS)

    /** Kullanıcının kampüsündeki ilanların canlı akışı (en yeni önce; indeks gerektirmemesi için istemcide sıralanır). */
    fun observeCampusFeed(campus: String): Flow<FeedSnapshot> = callbackFlow {
        val registration = listings
            .whereEqualTo("campus", campus)
            .limit(AppConfig.FEED_LIMIT)
            // Önbellekten sunucuya geçişi de bildirsin ki "çevrimdışı" rozeti güncellensin.
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    trySend(
                        FeedSnapshot(
                            listings = snapshot.documents.mapNotNull { it.toListing() }
                                .sortedByDescending { it.createdAt },
                            fromCache = snapshot.metadata.isFromCache,
                        )
                    )
                }
            }
        awaitClose { registration.remove() }
    }

    fun observeListing(id: String): Flow<Listing?> = callbackFlow {
        val registration = listings.document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.toListing())
        }
        awaitClose { registration.remove() }
    }

    /** Kullanıcının kendi ilanları (satılanlar dahil). İndeks gerektirmemesi için istemcide sıralanır. */
    fun observeMyListings(uid: String): Flow<List<Listing>> = callbackFlow {
        val registration = listings.whereEqualTo("sellerId", uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { it.toListing() }.orEmpty()
            trySend(items.sortedByDescending { it.createdAt })
        }
        awaitClose { registration.remove() }
    }

    suspend fun create(draft: ListingDraft, seller: UserProfile): String {
        val doc = listings.document()
        val imageUrls = images.uploadAll(draft.imageUris, seller.uid)
        doc.set(
            mapOf(
                "title" to draft.title.trim(),
                "description" to draft.description.trim(),
                "price" to draft.price,
                "category" to draft.category.name,
                "condition" to draft.condition.name,
                "imageUrls" to imageUrls,
                "brand" to draft.brand.trim(),
                "meetupPoint" to draft.meetupPoint.trim(),
                "likeCount" to 0L,
                "sellerId" to seller.uid,
                "sellerName" to seller.name,
                "campus" to seller.campus,
                "status" to ListingStatus.ACTIVE.value,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        return doc.id
    }

    suspend fun setStatus(id: String, status: ListingStatus) {
        listings.document(id)
            .update(mapOf("status" to status.value, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    /** İlan sahibi mevcut ilanın başlık, fiyat, kategori, durum, marka, buluşma noktası ve açıklamasını düzenler. */
    suspend fun update(
        id: String,
        title: String,
        description: String,
        price: Long,
        previousPrice: Long?,
        category: Category,
        condition: ItemCondition,
        brand: String,
        meetupPoint: String,
    ) {
        listings.document(id).update(
            mapOf(
                "title" to title.trim(),
                "description" to description.trim(),
                "price" to price,
                "previousPrice" to previousPrice,
                "category" to category.name,
                "condition" to condition.name,
                "brand" to brand.trim(),
                "meetupPoint" to meetupPoint.trim(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun delete(listing: Listing) {
        listings.document(listing.id).delete().await()
        listing.images.forEach { images.deleteIfStored(it) }
    }

    suspend fun report(listingId: String, reporterId: String, reason: String) {
        db.collection(Collections.REPORTS).add(
            mapOf(
                "listingId" to listingId,
                "reporterId" to reporterId,
                "reason" to reason,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }
}
