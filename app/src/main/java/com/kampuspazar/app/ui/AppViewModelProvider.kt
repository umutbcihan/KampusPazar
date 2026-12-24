package com.kampuspazar.app.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kampuspazar.app.KampusPazarApp
import com.kampuspazar.app.ui.auth.LoginViewModel
import com.kampuspazar.app.ui.auth.RegisterViewModel
import com.kampuspazar.app.ui.auth.VerifyEmailViewModel
import com.kampuspazar.app.ui.chat.ChatListViewModel
import com.kampuspazar.app.ui.chat.ChatViewModel
import com.kampuspazar.app.ui.favorites.FavoritesViewModel
import com.kampuspazar.app.ui.home.HomeViewModel
import com.kampuspazar.app.ui.listing.CreateListingViewModel
import com.kampuspazar.app.ui.listing.ListingDetailViewModel
import com.kampuspazar.app.ui.profile.SellerViewModel
import com.kampuspazar.app.ui.profile.ProfileViewModel

/** Tüm ViewModel'leri AppContainer'daki bağımlılıklarla oluşturan fabrika. */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { LoginViewModel(container().authRepository) }
        initializer { RegisterViewModel(container().authRepository) }
        initializer { VerifyEmailViewModel(container().authRepository, container().sessionManager) }
        initializer { HomeViewModel(container().listingRepository, container().favoriteRepository, container().sessionManager) }
        initializer {
            FavoritesViewModel(container().listingRepository, container().favoriteRepository, container().sessionManager)
        }
        initializer {
            ListingDetailViewModel(
                createSavedStateHandle(),
                container().listingRepository,
                container().chatRepository,
                container().favoriteRepository,
                container().sessionManager,
            )
        }
        initializer {
            SellerViewModel(
                createSavedStateHandle(),
                container().listingRepository,
                container().userRepository,
                container().favoriteRepository,
                container().reviewRepository,
                container().sessionManager,
            )
        }
        initializer { CreateListingViewModel(container().listingRepository, container().sessionManager) }
        initializer { ChatListViewModel(container().chatRepository, container().sessionManager) }
        initializer { ChatViewModel(createSavedStateHandle(), container().chatRepository, container().sessionManager) }
        initializer {
            ProfileViewModel(
                container().listingRepository,
                container().userRepository,
                container().authRepository,
                container().reviewRepository,
                container().sessionManager,
            )
        }
    }
}

private fun CreationExtras.container() = (this[APPLICATION_KEY] as KampusPazarApp).container
