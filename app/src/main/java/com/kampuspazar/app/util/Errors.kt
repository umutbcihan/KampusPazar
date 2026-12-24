package com.kampuspazar.app.util

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/** Kullanıcıya gösterilecek kısa, Türkçe hata mesajı üretir. */
fun Throwable.toUserMessage(): String = when (this) {
    is FirebaseAuthWeakPasswordException -> "Şifre çok zayıf. Daha uzun bir şifre seçin."
    is FirebaseAuthUserCollisionException -> "Bu e-posta ile zaten bir hesap var. Giriş yapmayı deneyin."
    is FirebaseAuthInvalidUserException -> "Bu e-posta ile kayıtlı bir hesap bulunamadı."
    is FirebaseAuthInvalidCredentialsException -> "E-posta veya şifre hatalı."
    is FirebaseTooManyRequestsException -> "Çok fazla deneme yapıldı. Biraz sonra tekrar deneyin."
    is FirebaseNetworkException -> "İnternet bağlantısı yok."
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Bu işlem için yetkiniz yok."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Sunucuya ulaşılamıyor. Bağlantınızı kontrol edin."
        FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            "Veritabanı indeksi eksik. firebase/firestore.indexes.json dosyasını yükleyin."
        else -> message ?: "Beklenmeyen bir veritabanı hatası oluştu."
    }
    is IllegalArgumentException, is IllegalStateException -> message ?: "Geçersiz işlem."
    else -> message ?: "Beklenmeyen bir hata oluştu."
}
