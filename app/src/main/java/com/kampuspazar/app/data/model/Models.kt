package com.kampuspazar.app.data.model

import android.net.Uri
import java.util.Date

enum class Category(val label: String, val shortLabel: String) {
    BOOKS("Ders Materyali", "Ders"),
    NOTES("Not & Kırtasiye", "Notlar"),
    ELECTRONICS("Elektronik", "Elektronik"),
    DORM("Yurt Eşyası", "Yurt"),
    CLOTHING("Giyim", "Giyim"),
    BIKE("Bisiklet & Ulaşım", "Ulaşım"),
    MUSIC("Müzik & Sanat", "Müzik"),
    HOBBY("Spor & Hobi", "Hobi"),
    OTHER("Diğer", "Diğer");

    companion object {
        fun from(value: String?): Category = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

enum class ItemCondition(val label: String) {
    NEW("Sıfır"),
    LIKE_NEW("Az Kullanılmış"),
    USED("Kullanılmış");

    companion object {
        fun from(value: String?): ItemCondition = entries.firstOrNull { it.name == value } ?: USED
    }
}

enum class ListingStatus(val value: String) {
    ACTIVE("active"),
    SOLD("sold");

    companion object {
        fun from(value: String?): ListingStatus = if (value == SOLD.value) SOLD else ACTIVE
    }
}

data class Listing(
    val id: String,
    val title: String,
    val description: String,
    val price: Long,
    val previousPrice: Long? = null,
    val category: Category,
    val condition: ItemCondition,
    /** Fotoğraflar (en fazla 4); ilki kapak fotoğrafıdır. */
    val images: List<String>,
    val brand: String,
    val meetupPoint: String = "",
    val likeCount: Long,
    val sellerId: String,
    val sellerName: String,
    val campus: String,
    val status: ListingStatus,
    val createdAt: Date?,
) {
    val cover: String? get() = images.firstOrNull()
}

/** Yeni ilan formundan gelen, henüz kaydedilmemiş veri. */
data class ListingDraft(
    val title: String,
    val description: String,
    val price: Long,
    val previousPrice: Long? = null,
    val category: Category,
    val condition: ItemCondition,
    val brand: String,
    val meetupPoint: String = "",
    val imageUris: List<Uri>,
)

/** Kampüs içi güvenli buluşma noktası önerileri. */
val MEETUP_SUGGESTIONS = listOf(
    "Kütüphane önü",
    "Mühendislik kantini",
    "Yemekhane girişi",
    "KYK yurt girişi",
    "Merkez meydan",
)

data class Review(
    val id: String,
    val reviewerId: String,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val createdAt: Date?,
)

data class UserProfile(
    val uid: String,
    val name: String,
    val email: String,
    val campus: String,
    val department: String,
)

data class Chat(
    val id: String,
    val listingId: String,
    val listingTitle: String,
    val listingImage: String?,
    val buyerId: String,
    val sellerId: String,
    val participants: List<String>,
    val names: Map<String, String>,
    val lastMessage: String,
    val lastSenderId: String?,
    val updatedAt: Date?,
) {
    fun otherId(me: String): String = participants.firstOrNull { it != me }.orEmpty()
    fun otherName(me: String): String = names[otherId(me)] ?: "Öğrenci"
}

data class Message(
    val id: String,
    val senderId: String,
    val text: String,
    /** Alıcının fiyat teklifi (₺); düz mesajlarda null. */
    val offer: Long?,
    val createdAt: Date?,
    /** Sunucuya henüz ulaşmamış (yerelde bekleyen) mesaj. */
    val pending: Boolean,
)

/** Canlı akıştan gelen ilan listesi ve verinin önbellekten mi geldiği bilgisi. */
data class FeedSnapshot(
    val listings: List<Listing>,
    val fromCache: Boolean,
)
