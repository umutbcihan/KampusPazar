import {
  collection,
  doc,
  getDoc,
  limitToLast,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  where,
  writeBatch,
} from 'firebase/firestore';
import { db } from '../firebase';
import { Collections, toChat, toMessage } from './mappers';
import type { Chat, Listing, Message, UserProfile } from './models';
import { coverOf } from './models';

/**
 * Alıcı ile satıcı arasındaki mesajlaşma. Her (ilan, alıcı) çifti için tek sohbet vardır:
 * id = "{ilanId}_{alıcıId}".
 */
const chats = () => collection(db, Collections.CHATS);

/** Sohbet yoksa oluşturur, varsa olanı kullanır. Sohbet id'sini döner. */
export async function openChat(listing: Listing, buyer: UserProfile): Promise<string> {
  if (listing.sellerId === buyer.uid) throw new Error('Kendi ilanınıza mesaj gönderemezsiniz.');
  const chatId = `${listing.id}_${buyer.uid}`;
  const ref = doc(chats(), chatId);
  if (!(await getDoc(ref)).exists()) {
    const cover = coverOf(listing);
    await setDoc(ref, {
      listingId: listing.id,
      listingTitle: listing.title,
      // Gömülü (Base64) fotoğraflar sohbet listesini şişirmesin diye kopyalanmaz.
      listingImage: cover?.startsWith('http') ? cover : null,
      buyerId: buyer.uid,
      sellerId: listing.sellerId,
      participants: [buyer.uid, listing.sellerId],
      names: { [buyer.uid]: buyer.name, [listing.sellerId]: listing.sellerName },
      lastMessage: '',
      lastSenderId: null,
      updatedAt: serverTimestamp(),
    });
  }
  return chatId;
}

export function observeMyChats(uid: string, onData: (c: Chat[]) => void, onError: (e: Error) => void) {
  return onSnapshot(
    query(chats(), where('participants', 'array-contains', uid)),
    (s) => {
      const items = s.docs.map(toChat).filter((c): c is Chat => c !== null);
      items.sort((a, b) => (b.updatedAt?.getTime() ?? 0) - (a.updatedAt?.getTime() ?? 0));
      onData(items);
    },
    onError,
  );
}

export function observeChat(chatId: string, onData: (c: Chat | null) => void, onError: (e: Error) => void) {
  return onSnapshot(doc(chats(), chatId), (s) => onData(toChat(s)), onError);
}

export function observeMessages(chatId: string, onData: (m: Message[]) => void, onError: (e: Error) => void) {
  return onSnapshot(
    query(collection(db, Collections.CHATS, chatId, Collections.MESSAGES), orderBy('createdAt', 'asc'), limitToLast(300)),
    { includeMetadataChanges: true },
    (s) => onData(s.docs.map(toMessage).filter((m): m is Message => m !== null)),
    onError,
  );
}

/**
 * Mesajı ekler ve sohbetin son mesaj bilgisini aynı atomik işlemde günceller.
 * offer verilirse mesaj bir fiyat teklifidir (kurallar gereği yalnızca alıcı gönderebilir).
 */
export async function sendMessage(chatId: string, senderId: string, text: string, offer?: number) {
  const chatRef = doc(chats(), chatId);
  const messageRef = doc(collection(chatRef, Collections.MESSAGES));
  const batch = writeBatch(db);
  batch.set(messageRef, {
    senderId,
    text,
    createdAt: serverTimestamp(),
    ...(offer != null ? { offer } : {}),
  });
  batch.update(chatRef, { lastMessage: text.slice(0, 120), lastSenderId: senderId, updatedAt: serverTimestamp() });
  await batch.commit();
}
