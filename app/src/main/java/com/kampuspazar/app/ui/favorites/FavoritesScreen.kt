package com.kampuspazar.app.ui.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.repository.FavoriteRepository
import com.kampuspazar.app.data.repository.ListingRepository
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.ui.AppViewModelProvider
import com.kampuspazar.app.ui.components.EmptyState
import com.kampuspazar.app.ui.components.LoadingBox
import com.kampuspazar.app.ui.components.PrimaryButton
import com.kampuspazar.app.ui.components.StatusBarScrim
import com.kampuspazar.app.ui.components.fullWidth
import com.kampuspazar.app.ui.components.listingItems
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Favoriler: beğeni listesi ile kampüs akışı birleştirilir. Böylece favori bir ilan
 * satıldığında veya fiyatı değiştiğinde bu ekran da kendiliğinden güncellenir.
 */
class FavoritesViewModel(
    listings: ListingRepository,
    favoriteRepository: FavoriteRepository,
    session: SessionManager,
) : ViewModel() {
    private val profile = session.requireProfile()
    val me: String = profile.uid
    val favorites = FavoritesController(favoriteRepository, profile.uid, viewModelScope)

    /** null = yükleniyor */
    val items: StateFlow<List<Listing>?> = combine(
        listings.observeCampusFeed(profile.campus).map { it.listings },
        favorites.ordered,
    ) { feed, ids ->
        val byId = feed.associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleFavorite(listing: Listing) = favorites.toggle(listing)
}

@Composable
fun FavoritesScreen(
    onListingClick: (String) -> Unit,
    onExplore: () -> Unit,
    vm: FavoritesViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val ids by vm.favorites.ids.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            fullWidth("header") {
                Column(Modifier.statusBarsPadding().padding(top = 16.dp)) {
                    Text("Favorilerim", style = MaterialTheme.typography.headlineMedium)
                    items?.let {
                        Text(
                            "${it.size} ürün",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            val list = items
            when {
                list == null -> fullWidth { LoadingBox(Modifier.height(240.dp)) }
                list.isEmpty() -> fullWidth {
                    EmptyState(
                        Icons.Outlined.FavoriteBorder,
                        "Henüz favorin yok",
                        "Beğendiğin ürünlerdeki kalbe dokun; fiyatı düşerse ya da satılırsa buradan takip et.",
                    ) { PrimaryButton("Ürünleri keşfet", onExplore) }
                }
                else -> listingItems(list, vm.me, ids, onListingClick, vm::toggleFavorite, showSeller = true)
            }
        }
        StatusBarScrim()
    }
}
