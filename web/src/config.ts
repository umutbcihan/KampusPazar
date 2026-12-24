/** Uygulama genelindeki ayarlar (Android'deki AppConfig ile aynı değerler). */
export const AppConfig = {
  /** Yalnızca bu uzantıyla biten e-posta adresleri kayıt olabilir. */
  ALLOWED_EMAIL_SUFFIX: '.edu.tr',
  /** Şifre için istenen en kısa uzunluk (Firebase'in alt sınırı 6). */
  MIN_PASSWORD_LENGTH: 8,
  /**
   * true  -> İlan fotoğrafları Firebase Storage'a yüklenir (Blaze planı gerektirir).
   * false -> Fotoğraf küçültülüp sıkıştırılarak ilan belgesinin içine (Base64) gömülür.
   */
  USE_FIREBASE_STORAGE: false,
  /** Bir ilandaki en fazla fotoğraf sayısı (güvenlik kurallarıyla aynı). */
  MAX_PHOTOS: 4,
  /** Ana akışta tek seferde dinlenen en fazla ilan sayısı. */
  FEED_LIMIT: 200,
  EMULATOR_HOST: '127.0.0.1',
  EMULATOR_PROJECT_ID: 'demo-kampuspazar',
  EMULATOR_AUTH_PORT: 9099,
  EMULATOR_FIRESTORE_PORT: 8080,
  EMULATOR_STORAGE_PORT: 9199,
} as const;
