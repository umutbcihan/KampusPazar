import {
  createUserWithEmailAndPassword,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut,
  updateProfile,
} from 'firebase/auth';
import { AppConfig } from '../config';
import { auth } from '../firebase';
import { isStudentEmail, normalizeEmail } from '../util/campusEmail';
import { createUser } from './users';

/** Yeni öğrenci hesabı açar, profil belgesini oluşturur ve doğrulama e-postası gönderir. */
export async function register(name: string, department: string, email: string, password: string) {
  const normalized = normalizeEmail(email);
  if (!isStudentEmail(normalized))
    throw new Error(`Sadece ${AppConfig.ALLOWED_EMAIL_SUFFIX} uzantılı öğrenci e-postası ile kayıt olunabilir.`);
  const { user } = await createUserWithEmailAndPassword(auth, normalized, password);
  await updateProfile(user, { displayName: name.trim() }).catch(() => {});
  await createUser(user.uid, name, normalized, department).catch(() => {});
  await sendEmailVerification(user);
}

export async function login(email: string, password: string) {
  const normalized = normalizeEmail(email);
  if (!isStudentEmail(normalized))
    throw new Error(`Lütfen ${AppConfig.ALLOWED_EMAIL_SUFFIX} uzantılı öğrenci e-postanızı girin.`);
  await signInWithEmailAndPassword(auth, normalized, password);
}

/**
 * Kullanıcı bilgisini sunucudan yeniler. Doğrulanmışsa kimlik belirteci de yenilenir;
 * aksi halde güvenlik kurallarındaki email_verified alanı eski kalır.
 */
export async function reloadAndCheckVerified(): Promise<boolean> {
  const user = auth.currentUser;
  if (!user) return false;
  await user.reload();
  const verified = auth.currentUser?.emailVerified === true;
  if (verified) await auth.currentUser!.getIdToken(true);
  return verified;
}

export async function resendVerification() {
  if (auth.currentUser) await sendEmailVerification(auth.currentUser);
}

export async function sendPasswordReset(email: string) {
  const normalized = normalizeEmail(email);
  if (!isStudentEmail(normalized)) throw new Error('Önce geçerli bir öğrenci e-postası girin.');
  await sendPasswordResetEmail(auth, normalized);
}

export const logout = () => signOut(auth);
