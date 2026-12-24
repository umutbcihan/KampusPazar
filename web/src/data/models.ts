export type CategoryKey = 'BOOKS' | 'ELECTRONICS' | 'DORM' | 'CLOTHING' | 'HOBBY' | 'OTHER';
export type ConditionKey = 'NEW' | 'LIKE_NEW' | 'USED';
export type ListingStatus = 'active' | 'sold';

export const CATEGORIES: { key: CategoryKey; label: string; short: string; photo: string }[] = [
  { key: 'BOOKS', label: 'Ders Materyali', short: 'Ders', photo: '/img/cat_books.jpg' },
  { key: 'ELECTRONICS', label: 'Elektronik', short: 'Elektronik', photo: '/img/cat_electronics.jpg' },
  { key: 'DORM', label: 'Yurt Eşyası', short: 'Yurt', photo: '/img/cat_dorm.jpg' },
  { key: 'CLOTHING', label: 'Giyim', short: 'Giyim', photo: '/img/cat_clothing.jpg' },
  { key: 'HOBBY', label: 'Spor & Hobi', short: 'Hobi', photo: '/img/cat_hobby.jpg' },
  { key: 'OTHER', label: 'Diğer', short: 'Diğer', photo: '/img/cat_other.jpg' },
];

export const CONDITIONS: { key: ConditionKey; label: string }[] = [
  { key: 'NEW', label: 'Sıfır' },
  { key: 'LIKE_NEW', label: 'Az Kullanılmış' },
  { key: 'USED', label: 'Kullanılmış' },
];

export const categoryOf = (key: string | undefined) =>
  CATEGORIES.find((c) => c.key === key) ?? CATEGORIES[CATEGORIES.length - 1];
export const conditionOf = (key: string | undefined) =>
  CONDITIONS.find((c) => c.key === key) ?? CONDITIONS[2];

export interface Listing {
  id: string;
  title: string;
  description: string;
  price: number;
  category: CategoryKey;
  condition: ConditionKey;
  /** Fotoğraflar (en fazla 4); ilki kapak fotoğrafıdır. */
  images: string[];
  brand: string;
  likeCount: number;
  sellerId: string;
  sellerName: string;
  campus: string;
  status: ListingStatus;
  createdAt: Date | null;
}

export const coverOf = (l: Listing) => l.images[0] ?? null;

/** Yeni ilan formundan gelen, henüz kaydedilmemiş veri. */
export interface ListingDraft {
  title: string;
  description: string;
  price: number;
  category: CategoryKey;
  condition: ConditionKey;
  brand: string;
  photos: File[];
}

export interface UserProfile {
  uid: string;
  name: string;
  email: string;
  campus: string;
  department: string;
}

export interface Chat {
  id: string;
  listingId: string;
  listingTitle: string;
  listingImage: string | null;
  buyerId: string;
  sellerId: string;
  participants: string[];
  names: Record<string, string>;
  lastMessage: string;
  lastSenderId: string | null;
  updatedAt: Date | null;
}

export const otherIdOf = (chat: Chat, me: string) => chat.participants.find((p) => p !== me) ?? '';
export const otherNameOf = (chat: Chat, me: string) => chat.names[otherIdOf(chat, me)] ?? 'Öğrenci';

export interface Message {
  id: string;
  senderId: string;
  text: string;
  /** Alıcının fiyat teklifi (₺); düz mesajlarda null. */
  offer: number | null;
  createdAt: Date | null;
  /** Sunucuya henüz ulaşmamış (yerelde bekleyen) mesaj. */
  pending: boolean;
}
