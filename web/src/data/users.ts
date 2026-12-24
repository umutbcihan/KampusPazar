import type { User } from 'firebase/auth';
import { doc, getDoc, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import { db } from '../firebase';
import { campusOf } from '../util/campusEmail';
import { Collections, toUserProfile } from './mappers';
import type { UserProfile } from './models';

const userDoc = (uid: string) => doc(db, Collections.USERS, uid);

export async function createUser(uid: string, name: string, email: string, department: string): Promise<UserProfile> {
  const campus = campusOf(email);
  if (!campus) throw new Error('Geçersiz öğrenci e-postası.');
  const profile = { uid, name: name.trim(), email, campus, department: department.trim() };
  await setDoc(userDoc(uid), {
    name: profile.name,
    email: profile.email,
    campus: profile.campus,
    department: profile.department,
    createdAt: serverTimestamp(),
  });
  return profile;
}

/**
 * Profil belgesini getirir; kayıt sırasında oluşturulamadıysa şimdi oluşturur.
 * Ağ yoksa Auth bilgilerinden geçici bir profil döner.
 */
export async function getOrCreateUser(user: User): Promise<UserProfile> {
  const email = user.email ?? '';
  const fallbackName = user.displayName?.trim() || email.split('@')[0];
  try {
    return toUserProfile(await getDoc(userDoc(user.uid))) ?? (await createUser(user.uid, fallbackName, email, ''));
  } catch {
    return { uid: user.uid, name: fallbackName, email, campus: campusOf(email) ?? '', department: '' };
  }
}

/** Başka bir öğrencinin profili (satıcı dolabı sayfası için). */
export const getUser = async (uid: string) => toUserProfile(await getDoc(userDoc(uid)));

export const updateUser = (uid: string, name: string, department: string) =>
  updateDoc(userDoc(uid), { name: name.trim(), department: department.trim() });
