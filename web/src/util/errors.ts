import { FirebaseError } from 'firebase/app';

/** Kullanıcıya gösterilecek kısa, Türkçe hata mesajı üretir. */
export function toUserMessage(e: unknown): string {
  if (e instanceof FirebaseError) {
    switch (e.code) {
      case 'auth/weak-password':
        return 'Şifre çok zayıf. Daha uzun bir şifre seçin.';
      case 'auth/email-already-in-use':
        return 'Bu e-posta ile zaten bir hesap var. Giriş yapmayı deneyin.';
      case 'auth/user-not-found':
        return 'Bu e-posta ile kayıtlı bir hesap bulunamadı.';
      case 'auth/invalid-credential':
      case 'auth/wrong-password':
      case 'auth/invalid-email':
        return 'E-posta veya şifre hatalı.';
      case 'auth/too-many-requests':
        return 'Çok fazla deneme yapıldı. Biraz sonra tekrar deneyin.';
      case 'auth/network-request-failed':
        return 'İnternet bağlantısı yok.';
      case 'permission-denied':
        return 'Bu işlem için yetkiniz yok.';
      case 'unavailable':
        return 'Sunucuya ulaşılamıyor. Bağlantınızı kontrol edin.';
      case 'failed-precondition':
        return 'Veritabanı indeksi eksik. firebase/firestore.indexes.json dosyasını yükleyin.';
      default:
        return e.message || 'Beklenmeyen bir hata oluştu.';
    }
  }
  if (e instanceof Error) return e.message || 'Beklenmeyen bir hata oluştu.';
  return 'Beklenmeyen bir hata oluştu.';
}
