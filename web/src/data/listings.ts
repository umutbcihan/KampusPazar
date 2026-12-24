import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  limit,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
} from 'firebase/firestore';
import { AppConfig } from '../config';
import { db } from '../firebase';
import { deleteIfStored, uploadAll } from './images';
import { Collections, toListing } from './mappers';
import type { Listing, ListingDraft, ListingStatus, UserProfile } from './models';

const listings = () => collection(db, Collections.LISTINGS);
type Unsub = () => void;

/** Kullanıcının kampüsündeki ilanların canlı akışı (en yeni önce). */
export function observeCampusFeed(
  campus: string,
  onData: (items: Listing[], fromCache: boolean) => void,
  onError: (e: Error) => void,
): Unsub {
  const q = query(listings(), where('campus', '==', campus), orderBy('createdAt', 'desc'), limit(AppConfig.FEED_LIMIT));
  // Önbellekten sunucuya geçişi de bildirsin ki "çevrimdışı" rozeti güncellensin.
  return onSnapshot(
    q,
    { includeMetadataChanges: true },
    (s) => onData(s.docs.map(toListing).filter((l): l is Listing => l !== null), s.metadata.fromCache),
    onError,
  );
}

export function observeListing(id: string, onData: (l: Listing | null) => void, onError: (e: Error) => void): Unsub {
  return onSnapshot(doc(db, Collections.LISTINGS, id), (s) => onData(toListing(s)), onError);
}

/** Kullanıcının kendi ilanları (satılanlar dahil). İndeks gerektirmemesi için istemcide sıralanır. */
export function observeMyListings(uid: string, onData: (items: Listing[]) => void, onError: (e: Error) => void): Unsub {
  return onSnapshot(
    query(listings(), where('sellerId', '==', uid)),
    (s) => {
      const items = s.docs.map(toListing).filter((l): l is Listing => l !== null);
      items.sort((a, b) => (b.createdAt?.getTime() ?? Infinity) - (a.createdAt?.getTime() ?? Infinity));
      onData(items);
    },
    onError,
  );
}

export async function createListing(draft: ListingDraft, seller: UserProfile): Promise<string> {
  const ref = doc(listings());
  const imageUrls = await uploadAll(draft.photos, seller.uid);
  await setDoc(ref, {
    title: draft.title.trim(),
    description: draft.description.trim(),
    price: draft.price,
    category: draft.category,
    condition: draft.condition,
    imageUrls,
    brand: draft.brand.trim(),
    likeCount: 0,
    sellerId: seller.uid,
    sellerName: seller.name,
    campus: seller.campus,
    status: 'active',
    createdAt: serverTimestamp(),
  });
  return ref.id;
}

export const setStatus = (id: string, status: ListingStatus) =>
  updateDoc(doc(db, Collections.LISTINGS, id), { status, updatedAt: serverTimestamp() });

export async function deleteListing(listing: Listing) {
  await deleteDoc(doc(db, Collections.LISTINGS, listing.id));
  await Promise.all(listing.images.map(deleteIfStored));
}

export const reportListing = (listingId: string, reporterId: string, reason: string) =>
  addDoc(collection(db, Collections.REPORTS), { listingId, reporterId, reason, createdAt: serverTimestamp() });
