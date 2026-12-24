package com.kampuspazar.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.data.model.ItemCondition
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.ListingStatus
import com.kampuspazar.app.data.repository.FavoriteRepository
import com.kampuspazar.app.data.repository.ListingRepository
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.ui.favorites.FavoritesController
import com.kampuspazar.app.util.searchKey
import com.kampuspazar.app.util.toUserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

enum class SortOption(val label: String) {
    NEWEST("En yeni"),
    POPULAR("En çok beğenilen"),
    PRICE_ASC("En düşük fiyat"),
    PRICE_DESC("En yüksek fiyat"),
}

data class HomeFilters(
    val query: String = "",
    val category: Category? = null,
    val sort: SortOption = SortOption.NEWEST,
    val freeOnly: Boolean = false,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val condition: ItemCondition? = null,
    val meetupPoint: String? = null,
) {
    val advancedCount: Int
        get() = listOfNotNull(minPrice, maxPrice, condition, meetupPoint?.takeIf { it.isNotBlank() }).size
    val active: Boolean
        get() = query.isNotEmpty() || category != null || freeOnly || advancedCount > 0
}

data class HomeUiState(
    val campus: String,
    val me: String,
    val loading: Boolean = true,
    val listings: List<Listing> = emptyList(),
    val fromCache: Boolean = false,
    val error: String? = null,
    val filters: HomeFilters = HomeFilters(),
    val favorites: Set<String> = emptySet(),
)

private sealed interface Feed {
    data object Loading : Feed
    data class Data(val listings: List<Listing>, val fromCache: Boolean) : Feed
    data class Failed(val message: String) : Feed
}

/**
 * Ana sayfa: kampüsteki ilanların canlı akışı. Firestore'dan gelen her yeni anlık görüntü
 * arama, kategori, sıralama ve beğenilerle birleştirilip tek bir UI durumuna dönüştürülür (UDF).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: ListingRepository,
    favoriteRepository: FavoriteRepository,
    session: SessionManager,
) : ViewModel() {

    private val profile = session.requireProfile()
    private val filters = MutableStateFlow(HomeFilters())
    private val retry = MutableStateFlow(0)
    val favorites = FavoritesController(favoriteRepository, profile.uid, viewModelScope)

    private val feed = retry.flatMapLatest {
        repository.observeCampusFeed(profile.campus)
            .map<_, Feed> { Feed.Data(it.listings, it.fromCache) }
            .onStart { emit(Feed.Loading) }
            .catch { emit(Feed.Failed(it.toUserMessage())) }
    }

    private val initial = HomeUiState(campus = profile.campus, me = profile.uid)

    val state: StateFlow<HomeUiState> = combine(feed, filters, favorites.ids) { feed, f, favs ->
        val base = initial.copy(filters = f, favorites = favs)
        when (feed) {
            Feed.Loading -> base
            is Feed.Failed -> base.copy(loading = false, error = feed.message)
            is Feed.Data -> base.copy(loading = false, fromCache = feed.fromCache, listings = feed.listings.apply(f))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    private fun List<Listing>.apply(f: HomeFilters): List<Listing> {
        val key = f.query.searchKey()
        val filtered = filter { l ->
            l.status == ListingStatus.ACTIVE &&
                (f.category == null || l.category == f.category) &&
                (!f.freeOnly || l.price == 0L) &&
                (f.minPrice == null || l.price >= f.minPrice) &&
                (f.maxPrice == null || l.price <= f.maxPrice) &&
                (f.condition == null || l.condition == f.condition) &&
                (f.meetupPoint.isNullOrBlank() || l.meetupPoint.equals(f.meetupPoint, ignoreCase = true)) &&
                (key.isEmpty() || "${l.title} ${l.brand} ${l.description}".searchKey().contains(key))
        }
        return when (f.sort) {
            SortOption.NEWEST -> filtered
            SortOption.POPULAR -> filtered.sortedByDescending { it.likeCount }
            SortOption.PRICE_ASC -> filtered.sortedBy { it.price }
            SortOption.PRICE_DESC -> filtered.sortedByDescending { it.price }
        }
    }

    fun onQueryChange(value: String) { filters.value = filters.value.copy(query = value) }
    fun onCategorySelect(value: Category?) { filters.value = filters.value.copy(category = value) }
    fun onSortChange(value: SortOption) { filters.value = filters.value.copy(sort = value) }
    fun onFreeOnlyChange(value: Boolean) { filters.value = filters.value.copy(freeOnly = value) }
    fun applyAdvancedFilters(
        minPrice: Long?,
        maxPrice: Long?,
        condition: ItemCondition?,
        meetupPoint: String?,
    ) {
        filters.value = filters.value.copy(
            minPrice = minPrice,
            maxPrice = maxPrice,
            condition = condition,
            meetupPoint = meetupPoint?.takeIf { it.isNotBlank() },
        )
    }
    fun clearFilters() { filters.value = HomeFilters() }
    fun toggleFavorite(listing: Listing) = favorites.toggle(listing)
    fun retry() { retry.value++ }
}
