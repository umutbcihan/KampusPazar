package com.kampuspazar.app

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.kampuspazar.app.di.AppContainer

class KampusPazarApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.USE_FIREBASE_EMULATOR && FirebaseApp.getApps(this).isEmpty()) {
            // google-services.json yok: yerel emülatör için "demo-" projesi (gerçek bir projeye bağlanmaz).
            FirebaseApp.initializeApp(
                this,
                FirebaseOptions.Builder()
                    .setProjectId(AppConfig.EMULATOR_PROJECT_ID)
                    .setApplicationId("1:000000000000:android:0000000000000000")
                    .setApiKey("AIzaSyDemoKeyForLocalEmulatorOnly000000")
                    .build(),
            )
        }
        container = AppContainer(this)
    }
}
