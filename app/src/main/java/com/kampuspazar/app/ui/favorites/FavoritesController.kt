package com.kampuspazar.app.ui.favorites

import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.repository.FavoriteRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * İlan kartı gösteren her ViewModel'in paylaştığı beğeni mantığı. Beğeni listesi canlı
 * dinlenir; kalbe dokunulduğunda yazım önce yerel önbelleğe uygulandığı için kalp anında dolar.
 */
class FavoritesController(
    private val repository: FavoriteRepository,
    private val uid: String,
    private val scope: CoroutineScope,
) {
    /** Beğenilen ilan id'leri, en son beğenilen önce. */
    val ordered: StateFlow<List<String>> = repository.observeIds(uid)
        .catch { emit(emptyList()) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ids: StateFlow<Set<String>> = ordered
        .map { it.toSet() }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggle(listing: Listing) {
        if (listing.sellerId == uid) return
        val favorite = listing.id !in ids.value
        scope.launch {
            // Kurallar reddederse (ör. ilan silinmiş) yerel değişiklik geri alınır; kalp eski hâline döner.
            runCatching { repository.setFavorite(uid, listing.id, favorite) }
        }
    }
}
