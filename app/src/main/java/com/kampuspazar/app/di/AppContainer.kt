package com.kampuspazar.app.di

import android.content.Context
import com.kampuspazar.app.AppConfig
import com.kampuspazar.app.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.kampuspazar.app.data.repository.AuthRepository
import com.kampuspazar.app.data.repository.ChatRepository
import com.kampuspazar.app.data.repository.FavoriteRepository
import com.kampuspazar.app.data.repository.ImageRepository
import com.kampuspazar.app.data.repository.ListingRepository
import com.kampuspazar.app.data.repository.ReviewRepository
import com.kampuspazar.app.data.repository.UserRepository
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.util.ThemePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Elle bağımlılık enjeksiyonu (manual DI): tüm repository'ler uygulama boyunca tek örnek
 * olarak burada oluşturulur, ViewModel'ler bunları yapıcı parametresi olarak alır.
 */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val auth = FirebaseAuth.getInstance().apply {
        if (BuildConfig.USE_FIREBASE_EMULATOR) useEmulator(AppConfig.EMULATOR_HOST, AppConfig.EMULATOR_AUTH_PORT)
    }
    private val firestore = FirebaseFirestore.getInstance().apply {
        if (BuildConfig.USE_FIREBASE_EMULATOR) useEmulator(AppConfig.EMULATOR_HOST, AppConfig.EMULATOR_FIRESTORE_PORT)
    }
    private val storage = lazy { FirebaseStorage.getInstance() }

    val userRepository = UserRepository(firestore)
    val authRepository = AuthRepository(auth, userRepository)
    val sessionManager = SessionManager(auth, userRepository, appScope)
    val imageRepository = ImageRepository(context.applicationContext, storage)
    val listingRepository = ListingRepository(firestore, imageRepository)
    val chatRepository = ChatRepository(firestore)
    val favoriteRepository = FavoriteRepository(firestore)
    val reviewRepository = ReviewRepository(firestore)
    val themePreferences = ThemePreferences(context.applicationContext)
}
