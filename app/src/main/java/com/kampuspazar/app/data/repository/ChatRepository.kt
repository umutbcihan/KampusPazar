package com.kampuspazar.app.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.kampuspazar.app.data.Collections
import com.kampuspazar.app.data.model.Chat
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.Message
import com.kampuspazar.app.data.model.UserProfile
import com.kampuspazar.app.data.toChat
import com.kampuspazar.app.data.toMessage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Alıcı ile satıcı arasındaki uygulama içi mesajlaşma. Öğrenciler telefon numarası paylaşmadan
 * anlaşabilir. Her (ilan, alıcı) çifti için tek bir sohbet vardır: id = "{ilanId}_{alıcıId}".
 */
class ChatRepository(private val db: FirebaseFirestore) {

    private val chats get() = db.collection(Collections.CHATS)

    /** Sohbet yoksa oluşturur, varsa olanı kullanır. Sohbet id'sini döner. */
    suspend fun openChat(listing: Listing, buyer: UserProfile): String {
        require(listing.sellerId != buyer.uid) { "Kendi ilanınıza mesaj gönderemezsiniz." }
        val chatId = "${listing.id}_${buyer.uid}"
        val ref = chats.document(chatId)
        if (!ref.get().await().exists()) {
            ref.set(
                mapOf(
                    "listingId" to listing.id,
                    "listingTitle" to listing.title,
                    // Gömülü (Base64) fotoğraflar sohbet listesini şişirmesin diye kopyalanmaz.
                    "listingImage" to listing.cover?.takeIf { it.startsWith("http") },
                    "buyerId" to buyer.uid,
                    "sellerId" to listing.sellerId,
                    "participants" to listOf(buyer.uid, listing.sellerId),
                    "names" to mapOf(buyer.uid to buyer.name, listing.sellerId to listing.sellerName),
                    "lastMessage" to "",
                    "lastSenderId" to null,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
        return chatId
    }

    fun observeMyChats(uid: String): Flow<List<Chat>> = callbackFlow {
        val registration = chats.whereArrayContains("participants", uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { it.toChat() }.orEmpty()
            trySend(items.sortedByDescending { it.updatedAt })
        }
        awaitClose { registration.remove() }
    }

    fun observeChat(chatId: String): Flow<Chat?> = callbackFlow {
        val registration = chats.document(chatId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.toChat())
        }
        awaitClose { registration.remove() }
    }

    fun observeMessages(chatId: String): Flow<List<Message>> = callbackFlow {
        val registration = chats.document(chatId).collection(Collections.MESSAGES)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(300)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.mapNotNull { it.toMessage() }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    /**
     * Mesajı ekler ve sohbetin son mesaj bilgisini aynı atomik işlemde günceller.
     * [offer] verilirse mesaj bir fiyat teklifidir (kurallar gereği yalnızca alıcı gönderebilir).
     */
    suspend fun sendMessage(chatId: String, senderId: String, text: String, offer: Long? = null) {
        val chatRef = chats.document(chatId)
        val messageRef = chatRef.collection(Collections.MESSAGES).document()
        val message = buildMap {
            put("senderId", senderId)
            put("text", text)
            put("createdAt", FieldValue.serverTimestamp())
            if (offer != null) put("offer", offer)
        }
        db.batch()
            .set(messageRef, message)
            .update(
                chatRef,
                mapOf(
                    "lastMessage" to text.take(120),
                    "lastSenderId" to senderId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            .commit()
            .await()
    }
}
