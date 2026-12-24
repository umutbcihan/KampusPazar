import { collection, doc, increment, onSnapshot, orderBy, query, serverTimestamp, writeBatch } from 'firebase/firestore';
import { db } from '../firebase';
import { Collections } from './mappers';

/**
 * Beğeniler: users/{uid}/favorites/{ilanId} belgeleri ve ilanın likeCount sayacı.
 * Güvenlik kuralları ikisinin aynı toplu yazımda birlikte değişmesini zorunlu tutar.
 */
const favorites = (uid: string) => collection(db, Collections.USERS, uid, Collections.FAVORITES);

/** Beğenilen ilanların id'leri, en son beğenilen önce (canlı). */
export function observeFavoriteIds(uid: string, onData: (ids: string[]) => void, onError: (e: Error) => void) {
  return onSnapshot(
    query(favorites(uid), orderBy('createdAt', 'desc')),
    (s) => onData(s.docs.map((d) => d.id)),
    onError,
  );
}

export async function setFavorite(uid: string, listingId: string, favorite: boolean) {
  const batch = writeBatch(db);
  const fav = doc(favorites(uid), listingId);
  if (favorite) batch.set(fav, { createdAt: serverTimestamp() });
  else batch.delete(fav);
  batch.update(doc(db, Collections.LISTINGS, listingId), { likeCount: increment(favorite ? 1 : -1) });
  await batch.commit();
}
