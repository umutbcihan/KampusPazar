package com.kampuspazar.app.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.Review
import com.kampuspazar.app.data.model.UserProfile
import com.kampuspazar.app.data.repository.AuthRepository
import com.kampuspazar.app.data.repository.FavoriteRepository
import com.kampuspazar.app.data.repository.ListingRepository
import com.kampuspazar.app.data.repository.ReviewRepository
import com.kampuspazar.app.data.repository.UserRepository
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.data.session.SessionState
import com.kampuspazar.app.ui.favorites.FavoritesController
import com.kampuspazar.app.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ClosetFilter(val label: String) { ACTIVE("Satışta"), SOLD("Satıldı") }

/** Profilim: kullanıcının kendi "dolabı" (satıştaki ve satılan ürünleri) ve hesap işlemleri. */
class ProfileViewModel(
    listings: ListingRepository,
    private val users: UserRepository,
    private val auth: AuthRepository,
    reviewsRepo: ReviewRepository,
    private val session: SessionManager,
) : ViewModel() {

    val profile: StateFlow<UserProfile> = session.state
        .filterIsInstance<SessionState.SignedIn>()
        .map { it.profile }
        .stateIn(viewModelScope, SharingStarted.Eagerly, session.requireProfile())

    /** null = yükleniyor */
    val myListings: StateFlow<List<Listing>?> = listings.observeMyListings(session.requireProfile().uid)
        .catch { error = it.toUserMessage(); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val reviews: StateFlow<List<Review>> = reviewsRepo.observeReviews(session.requireProfile().uid)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var filter by mutableStateOf(ClosetFilter.ACTIVE)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    fun onFilterChange(value: ClosetFilter) { filter = value }

    fun updateProfile(name: String, department: String, onDone: () -> Unit) {
        if (name.trim().length < 3) { error = "Ad soyad en az 3 karakter olmalı."; return }
        saving = true
        viewModelScope.launch {
            runCatching { users.update(profile.value.uid, name, department) }
                .onSuccess {
                    session.onProfileChanged(profile.value.copy(name = name.trim(), department = department.trim()))
                    error = null
                    onDone()
                }
                .onFailure { error = it.toUserMessage() }
            saving = false
        }
    }

    fun logout() = auth.logout()
}

/** Başka bir öğrencinin dolabı. İlanlar kampüs akışından süzülür; kapalı devre kuralı korunur. */
class SellerViewModel(
    savedState: SavedStateHandle,
    listings: ListingRepository,
    private val users: UserRepository,
    favoriteRepository: FavoriteRepository,
    private val reviewsRepo: ReviewRepository,
    session: SessionManager,
) : ViewModel() {
    private val sellerId: String = checkNotNull(savedState["sellerId"])
    private val me = session.requireProfile()
    val myUid: String = me.uid
    val favorites = FavoritesController(favoriteRepository, me.uid, viewModelScope)

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    /** null = yükleniyor */
    val items: StateFlow<List<Listing>?> = listings.observeCampusFeed(me.campus)
        .map { feed -> feed.listings.filter { it.sellerId == sellerId } }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val reviews: StateFlow<List<Review>> = reviewsRepo.observeReviews(sellerId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var filter by mutableStateOf(ClosetFilter.ACTIVE)
        private set
    var reviewSaving by mutableStateOf(false)
        private set
    var reviewError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch { _profile.value = runCatching { users.get(sellerId) }.getOrNull() }
    }

    fun onFilterChange(value: ClosetFilter) { filter = value }
    fun toggleFavorite(listing: Listing) = favorites.toggle(listing)

    fun submitReview(rating: Int, comment: String, onDone: () -> Unit) {
        if (reviewSaving) return
        reviewSaving = true
        reviewError = null
        viewModelScope.launch {
            runCatching { reviewsRepo.submitReview(sellerId, me, rating, comment) }
                .onSuccess { onDone() }
                .onFailure { reviewError = it.toUserMessage() }
            reviewSaving = false
        }
    }
}
