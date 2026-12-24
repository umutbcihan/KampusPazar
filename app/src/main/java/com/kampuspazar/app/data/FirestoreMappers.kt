package com.kampuspazar.app.data

import com.google.firebase.firestore.DocumentSnapshot
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.data.model.Chat
import com.kampuspazar.app.data.model.ItemCondition
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.ListingStatus
import com.kampuspazar.app.data.model.Message
import com.kampuspazar.app.data.model.Review
import com.kampuspazar.app.data.model.UserProfile
import java.util.Date

/** Firestore koleksiyon adları. */
object Collections {
    const val USERS = "users"
    const val LISTINGS = "listings"
    const val CHATS = "chats"
    const val MESSAGES = "messages"
    const val REPORTS = "reports"
    const val FAVORITES = "favorites"
    const val REVIEWS = "reviews"
}

/**
 * serverTimestamp() ile yazılan alanlar, sunucu onayı gelene kadar yerelde null görünür.
 * ESTIMATE, bu sürede yerel saat tahminini döndürerek sıralamanın bozulmamasını sağlar.
 */
private fun DocumentSnapshot.estimatedDate(field: String): Date? =
    getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()

internal fun DocumentSnapshot.toListing(): Listing? = runCatching {
    if (!exists()) return null
    Listing(
        id = id,
        title = getString("title").orEmpty(),
        description = getString("description").orEmpty(),
        price = getLong("price") ?: 0L,
        previousPrice = getLong("previousPrice"),
        category = Category.from(getString("category")),
        condition = ItemCondition.from(getString("condition")),
        images = (get("imageUrls") as? List<*>)?.filterIsInstance<String>().orEmpty(),
        brand = getString("brand").orEmpty(),
        meetupPoint = getString("meetupPoint").orEmpty(),
        likeCount = (getLong("likeCount") ?: 0L).coerceAtLeast(0L),
        sellerId = getString("sellerId").orEmpty(),
        sellerName = getString("sellerName").orEmpty(),
        campus = getString("campus").orEmpty(),
        status = ListingStatus.from(getString("status")),
        createdAt = estimatedDate("createdAt"),
    )
}.getOrNull()

internal fun DocumentSnapshot.toUserProfile(): UserProfile? = runCatching {
    if (!exists()) return null
    UserProfile(
        uid = id,
        name = getString("name").orEmpty(),
        email = getString("email").orEmpty(),
        campus = getString("campus").orEmpty(),
        department = getString("department").orEmpty(),
    )
}.getOrNull()

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toChat(): Chat? = runCatching {
    if (!exists()) return null
    Chat(
        id = id,
        listingId = getString("listingId").orEmpty(),
        listingTitle = getString("listingTitle").orEmpty(),
        listingImage = getString("listingImage"),
        buyerId = getString("buyerId").orEmpty(),
        sellerId = getString("sellerId").orEmpty(),
        participants = (get("participants") as? List<String>).orEmpty(),
        names = (get("names") as? Map<String, String>).orEmpty(),
        lastMessage = getString("lastMessage").orEmpty(),
        lastSenderId = getString("lastSenderId"),
        updatedAt = estimatedDate("updatedAt"),
    )
}.getOrNull()

internal fun DocumentSnapshot.toMessage(): Message? = runCatching {
    if (!exists()) return null
    Message(
        id = id,
        senderId = getString("senderId").orEmpty(),
        text = getString("text").orEmpty(),
        offer = getLong("offer"),
        createdAt = estimatedDate("createdAt"),
        pending = metadata.hasPendingWrites(),
    )
}.getOrNull()

internal fun DocumentSnapshot.toReview(): Review? = runCatching {
    if (!exists()) return null
    Review(
        id = id,
        reviewerId = getString("reviewerId").orEmpty(),
        reviewerName = getString("reviewerName").orEmpty(),
        rating = (getLong("rating") ?: 5L).toInt().coerceIn(1, 5),
        comment = getString("comment").orEmpty(),
        createdAt = estimatedDate("createdAt"),
    )
}.getOrNull()
