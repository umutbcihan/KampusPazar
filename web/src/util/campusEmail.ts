import { AppConfig } from '../config';

/**
 * Öğrenci e-postası doğrulama ve kampüs belirleme. Kampüs, alan adında ".edu.tr" öncesindeki
 * etikettir: ali@ogr.ktu.edu.tr -> "ktu". Aynı kural firestore.rules içindeki myCampus()'tadır.
 */
const EMAIL_REGEX = /^[a-z0-9._%+-]+@([a-z0-9-]+\.)+[a-z]{2,}$/;

/** Boşlukları atar ve küçük harfe çevirir (dil bağımsız: "I" -> "i"). */
export const normalizeEmail = (email: string) => email.trim().toLowerCase();

export function campusOf(email: string | null | undefined): string | null {
  if (!email) return null;
  const at = normalizeEmail(email).indexOf('@');
  if (at < 0) return null;
  const labels = normalizeEmail(email).slice(at + 1).split('.');
  if (labels.length < 3) return null;
  if (labels[labels.length - 2] !== 'edu' || labels[labels.length - 1] !== 'tr') return null;
  return labels[labels.length - 3] || null;
}

export function isStudentEmail(email: string | null | undefined): boolean {
  if (!email) return false;
  const e = normalizeEmail(email);
  return EMAIL_REGEX.test(e) && e.endsWith(AppConfig.ALLOWED_EMAIL_SUFFIX) && campusOf(e) !== null;
}
