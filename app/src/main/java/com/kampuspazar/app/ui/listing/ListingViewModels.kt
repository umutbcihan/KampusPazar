package com.kampuspazar.app.ui.listing

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.data.model.ItemCondition
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.ListingDraft
import com.kampuspazar.app.data.model.ListingStatus
import com.kampuspazar.app.AppConfig
import com.kampuspazar.app.data.repository.ChatRepository
import com.kampuspazar.app.data.repository.FavoriteRepository
import com.kampuspazar.app.data.repository.ListingRepository
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.ui.favorites.FavoritesController
import com.kampuspazar.app.util.formatPrice
import com.kampuspazar.app.util.toUserMessage
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailState {
    data object Loading : DetailState
    data object NotFound : DetailState
    data class Error(val message: String) : DetailState
    data class Loaded(
        val listing: Listing,
        val isOwner: Boolean,
        val isFavorite: Boolean,
        /** Satıcının bu kampüsteki diğer satıştaki ürünleri. */
        val sellerItems: List<Listing>,
    ) : DetailState
}

class ListingDetailViewModel(
    savedState: SavedStateHandle,
    private val listings: ListingRepository,
    private val chats: ChatRepository,
    favoriteRepository: FavoriteRepository,
    session: SessionManager,
) : ViewModel() {
    private val listingId: String = checkNotNull(savedState["listingId"])
    private val me = session.requireProfile()
    private val favorites = FavoritesController(favoriteRepository, me.uid, viewModelScope)

    /**
     * İlan canlı dinlenir: satıcı "satıldı" işaretlerse veya biri beğenirse alıcının ekranı
     * anında güncellenir. Satıcının diğer ürünleri kampüs akışından süzülür (ek sorgu gerekmez).
     */
    val state: StateFlow<DetailState> = combine(
        listings.observeListing(listingId),
        favorites.ids,
        listings.observeCampusFeed(me.campus).map { it.listings }.onStart { emit(emptyList()) }.catch { emit(emptyList()) },
    ) { listing, favs, feed ->
        if (listing == null) DetailState.NotFound
        else DetailState.Loaded(
            listing = listing,
            isOwner = listing.sellerId == me.uid,
            isFavorite = listing.id in favs,
            sellerItems = feed.filter {
                it.sellerId == listing.sellerId && it.id != listing.id && it.status == ListingStatus.ACTIVE
            },
        )
    }
        .catch { emit(DetailState.Error(it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailState.Loading)

    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    fun messageShown() { message = null }

    private fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            runCatching { block() }.onFailure { message = it.toUserMessage() }
            busy = false
        }
    }

    private val loaded get() = (state.value as? DetailState.Loaded)?.listing

    fun toggleFavorite() { loaded?.let(favorites::toggle) }

    fun contactSeller(onOpened: (String) -> Unit) = run {
        val listing = loaded ?: return@run
        onOpened(chats.openChat(listing, me))
    }

    /** Teklif, sohbete özel bir mesaj olarak gönderilir; satıcı mesajlarda kabul/ret edebilir. */
    fun sendOffer(amount: Long, onOpened: (String) -> Unit) = run {
        val listing = loaded ?: return@run
        require(amount in 1 until listing.price) { "Teklif, ilan fiyatından düşük olmalı." }
        val chatId = chats.openChat(listing, me)
        chats.sendMessage(chatId, me.uid, "${formatPrice(amount)} teklif ediyorum.", offer = amount)
        onOpened(chatId)
    }

    fun toggleSold() = run {
        val listing = loaded ?: return@run
        val next = if (listing.status == ListingStatus.SOLD) ListingStatus.ACTIVE else ListingStatus.SOLD
        listings.setStatus(listing.id, next)
        message = if (next == ListingStatus.SOLD) "İlan satıldı olarak işaretlendi." else "İlan tekrar satışta."
    }

    fun editListing(
        title: String,
        description: String,
        price: Long,
        category: Category,
        condition: ItemCondition,
        brand: String,
        meetupPoint: String,
        onDone: () -> Unit,
    ) = run {
        val listing = loaded ?: return@run
        val previousPrice = when {
            price < listing.price -> listing.price
            listing.previousPrice != null && price < listing.previousPrice -> listing.previousPrice
            else -> null
        }
        listings.update(listing.id, title, description, price, previousPrice, category, condition, brand, meetupPoint)
        message = "İlan güncellendi."
        onDone()
    }

    fun delete(onDeleted: () -> Unit) = run {
        val listing = loaded ?: return@run
        listings.delete(listing)
        onDeleted()
    }

    fun report(reason: String) = run {
        listings.report(listingId, me.uid, reason)
        message = "Şikayetiniz alındı. Teşekkürler!"
    }
}

data class CreateListingUiState(
    val title: String = "",
    val description: String = "",
    val price: String = "",
    val category: Category? = null,
    val condition: ItemCondition = ItemCondition.USED,
    val brand: String = "",
    val meetupPoint: String = "",
    val imageUris: List<Uri> = emptyList(),
    val submitting: Boolean = false,
    val titleError: String? = null,
    val priceError: String? = null,
    val categoryError: String? = null,
    val error: String? = null,
)

class CreateListingViewModel(
    private val listings: ListingRepository,
    private val session: SessionManager,
) : ViewModel() {
    var state by mutableStateOf(CreateListingUiState())
        private set

    fun onTitleChange(v: String) { if (v.length <= TITLE_MAX) state = state.copy(title = v, titleError = null) }
    fun onDescriptionChange(v: String) { if (v.length <= DESCRIPTION_MAX) state = state.copy(description = v) }
    fun onPriceChange(v: String) {
        val digits = v.filter(Char::isDigit).take(7)
        state = state.copy(price = digits, priceError = null)
    }
    fun onCategoryChange(v: Category) { state = state.copy(category = v, categoryError = null) }
    fun onConditionChange(v: ItemCondition) { state = state.copy(condition = v) }
    fun onBrandChange(v: String) { if (v.length <= BRAND_MAX) state = state.copy(brand = v) }
    fun onMeetupPointChange(v: String) { if (v.length <= MEETUP_MAX) state = state.copy(meetupPoint = v) }
    fun onPhotosAdded(uris: List<Uri>) {
        state = state.copy(imageUris = (state.imageUris + uris).distinct().take(AppConfig.MAX_PHOTOS))
    }
    fun onPhotoRemoved(uri: Uri) { state = state.copy(imageUris = state.imageUris - uri) }
    /** Seçilen fotoğrafı başa alır; ilk fotoğraf kapak olarak kullanılır. */
    fun onMakeCover(uri: Uri) { state = state.copy(imageUris = listOf(uri) + (state.imageUris - uri)) }

    fun submit(onCreated: (String) -> Unit) {
        if (state.submitting) return
        val price = state.price.toLongOrNull()
        val checked = state.copy(
            titleError = if (state.title.trim().length < 3) "Başlık en az 3 karakter olmalı." else null,
            priceError = when {
                price == null -> "Fiyat girin (ücretsiz için 0)."
                price > PRICE_MAX -> "Fiyat en fazla 1.000.000 ₺ olabilir."
                else -> null
            },
            categoryError = if (state.category == null) "Bir kategori seçin." else null,
            error = null,
        )
        if (checked.titleError != null || checked.priceError != null || checked.categoryError != null) {
            state = checked
            return
        }
        state = checked.copy(submitting = true)
        viewModelScope.launch {
            runCatching {
                listings.create(
                    ListingDraft(
                        title = state.title,
                        description = state.description,
                        price = price!!,
                        category = state.category!!,
                        condition = state.condition,
                        brand = state.brand,
                        meetupPoint = state.meetupPoint,
                        imageUris = state.imageUris,
                    ),
                    session.requireProfile(),
                )
            }.onSuccess(onCreated)
                .onFailure { state = state.copy(error = it.toUserMessage()) }
            state = state.copy(submitting = false)
        }
    }

    companion object {
        const val TITLE_MAX = 80
        const val DESCRIPTION_MAX = 1000
        const val PRICE_MAX = 1_000_000L
        const val BRAND_MAX = 40
        const val MEETUP_MAX = 60
    }
}
