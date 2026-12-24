package com.kampuspazar.app

/**
 * Uygulama genelindeki ayarlar. Değiştirmeniz gerekebilecek her şey burada.
 */
object AppConfig {
    /** Yalnızca bu uzantıyla biten e-posta adresleri kayıt olabilir. */
    const val ALLOWED_EMAIL_SUFFIX = ".edu.tr"

    /** Şifre için uygulamanın istediği en kısa uzunluk (Firebase'in alt sınırı 6). */
    const val MIN_PASSWORD_LENGTH = 8

    /**
     * true  -> İlan fotoğrafları Firebase Storage'a yüklenir (Blaze planı gerektirir).
     * false -> Fotoğraf küçültülüp sıkıştırılarak ilan belgesinin içine (Base64) gömülür;
     *          ücretsiz Spark planında, kredi kartı olmadan çalışır.
     */
    const val USE_FIREBASE_STORAGE = false

    /**
     * app/google-services.json yoksa (BuildConfig.USE_FIREBASE_EMULATOR) uygulama bilgisayarda
     * çalışan Firebase Emulator Suite'e bağlanır. 10.0.2.2, Android emülatöründen bilgisayara erişim adresidir.
     */
    const val EMULATOR_HOST = "10.0.2.2"
    const val EMULATOR_PROJECT_ID = "demo-kampuspazar"
    const val EMULATOR_AUTH_PORT = 9099
    const val EMULATOR_FIRESTORE_PORT = 8080

    /** Ana akışta tek seferde dinlenen en fazla ilan sayısı. */
    /** Bir ilandaki en fazla fotoğraf sayısı (güvenlik kurallarıyla aynı). */
    const val MAX_PHOTOS = 4

    const val FEED_LIMIT = 200L
}
