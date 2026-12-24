import type { DocumentSnapshot, Timestamp } from 'firebase/firestore';
import type { Chat, Listing, Message, UserProfile } from './models';
import { categoryOf, conditionOf } from './models';

export const Collections = {
  USERS: 'users',
  LISTINGS: 'listings',
  CHATS: 'chats',
  MESSAGES: 'messages',
  REPORTS: 'reports',
  FAVORITES: 'favorites',
} as const;

/**
 * serverTimestamp() ile yazılan alanlar, sunucu onayı gelene kadar yerelde null görünür.
 * "estimate", bu sürede yerel saat tahminini döndürerek sıralamanın bozulmamasını sağlar.
 */
const est = { serverTimestamps: 'estimate' } as const;
const dateOf = (v: unknown) => ((v as Timestamp | null)?.toDate?.() ?? null);
const str = (v: unknown) => (typeof v === 'string' ? v : '');
const num = (v: unknown) => (typeof v === 'number' ? v : 0);

export function toListing(s: DocumentSnapshot): Listing | null {
  if (!s.exists()) return null;
  const d = s.data(est);
  return {
    id: s.id,
    title: str(d.title),
    description: str(d.description),
    price: num(d.price),
    category: categoryOf(d.category).key,
    condition: conditionOf(d.condition).key,
    images: Array.isArray(d.imageUrls) ? d.imageUrls.filter((u: unknown) => typeof u === 'string') : [],
    brand: str(d.brand),
    likeCount: Math.max(0, num(d.likeCount)),
    sellerId: str(d.sellerId),
    sellerName: str(d.sellerName),
    campus: str(d.campus),
    status: d.status === 'sold' ? 'sold' : 'active',
    createdAt: dateOf(d.createdAt),
  };
}

export function toUserProfile(s: DocumentSnapshot): UserProfile | null {
  if (!s.exists()) return null;
  const d = s.data();
  return { uid: s.id, name: str(d.name), email: str(d.email), campus: str(d.campus), department: str(d.department) };
}

export function toChat(s: DocumentSnapshot): Chat | null {
  if (!s.exists()) return null;
  const d = s.data(est);
  return {
    id: s.id,
    listingId: str(d.listingId),
    listingTitle: str(d.listingTitle),
    listingImage: typeof d.listingImage === 'string' ? d.listingImage : null,
    buyerId: str(d.buyerId),
    sellerId: str(d.sellerId),
    participants: Array.isArray(d.participants) ? d.participants : [],
    names: d.names && typeof d.names === 'object' ? d.names : {},
    lastMessage: str(d.lastMessage),
    lastSenderId: typeof d.lastSenderId === 'string' ? d.lastSenderId : null,
    updatedAt: dateOf(d.updatedAt),
  };
}

export function toMessage(s: DocumentSnapshot): Message | null {
  if (!s.exists()) return null;
  const d = s.data(est);
  return {
    id: s.id,
    senderId: str(d.senderId),
    text: str(d.text),
    offer: typeof d.offer === 'number' ? d.offer : null,
    createdAt: dateOf(d.createdAt),
    pending: s.metadata.hasPendingWrites,
  };
}
