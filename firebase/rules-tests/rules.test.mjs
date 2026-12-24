// KampüsPazar Firestore güvenlik kuralı testleri (Firebase Emulator üzerinde çalışır).
// Çalıştırmak için: cd firebase/rules-tests && npm install && npm test
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  collection, deleteDoc, doc, getDoc, getDocs, limit, orderBy, query,
  serverTimestamp, setDoc, updateDoc, where, writeBatch, addDoc, increment,
} from 'firebase/firestore';

let env;

const ALI = { uid: 'ali', email: 'ali@ogr.ktu.edu.tr' };       // KTÜ, doğrulanmış
const AYSE = { uid: 'ayse', email: 'ayse@ktu.edu.tr' };        // KTÜ, doğrulanmış
const CAN = { uid: 'can', email: 'can@std.yildiz.edu.tr' };     // Yıldız, doğrulanmış

const as = (u, verified = true) =>
  env.authenticatedContext(u.uid, { email: u.email, email_verified: verified }).firestore();

const listing = (seller, campus, extra = {}) => ({
  title: 'Calculus kitabı',
  description: 'Temiz, notsuz.',
  price: 250,
  category: 'BOOKS',
  condition: 'LIKE_NEW',
  imageUrls: [],
  brand: 'Pearson',
  likeCount: 0,
  sellerId: seller.uid,
  sellerName: 'Satıcı',
  campus,
  status: 'active',
  createdAt: serverTimestamp(),
  ...extra,
});

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-kampuspazar',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

after(async () => env?.cleanup());

beforeEach(async () => {
  await env.clearFirestore();
  // Kurallar devre dışıyken başlangıç verisi: Ali'nin KTÜ'de, Can'ın Yıldız'da birer ilanı var.
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'listings/ktu1'), { ...listing(ALI, 'ktu'), createdAt: new Date() });
    await setDoc(doc(db, 'listings/yildiz1'), { ...listing(CAN, 'yildiz'), createdAt: new Date() });
  });
});

describe('Kimlik doğrulama', () => {
  test('giriş yapmamış kullanıcı ilan okuyamaz', async () => {
    await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), 'listings/ktu1')));
  });

  test('e-postası doğrulanmamış öğrenci ilan okuyamaz', async () => {
    await assertFails(getDoc(doc(as(AYSE, false), 'listings/ktu1')));
  });

  test('.edu.tr olmayan (doğrulanmış) hesap ilan okuyamaz', async () => {
    await assertFails(getDoc(doc(as({ uid: 'x', email: 'x@gmail.com' }), 'listings/ktu1')));
  });

  test('sahte alan adı (edu.tr.evil.com) reddedilir', async () => {
    await assertFails(getDoc(doc(as({ uid: 'x', email: 'x@ktu.edu.tr.evil.com' }), 'listings/ktu1')));
  });
});

describe('Kullanıcı profili', () => {
  test('doğrulamadan önce kendi profilini kendi kampüsüyle oluşturabilir', async () => {
    const db = as(AYSE, false);
    await assertSucceeds(setDoc(doc(db, 'users/ayse'), {
      name: 'Ayşe', email: AYSE.email, campus: 'ktu', department: 'Bilgisayar Müh.', createdAt: serverTimestamp(),
    }));
  });

  test('başka kampüs yazarak profil oluşturamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE, false), 'users/ayse'), {
      name: 'Ayşe', email: AYSE.email, campus: 'yildiz', department: '', createdAt: serverTimestamp(),
    }));
  });

  test('başkasının profilini oluşturamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE), 'users/ali'), {
      name: 'Ali', email: AYSE.email, campus: 'ktu', department: '', createdAt: serverTimestamp(),
    }));
  });
});

describe('İlanlar (kapalı devre kampüs)', () => {
  test('aynı kampüsteki öğrenci ilanı görür', async () => {
    await assertSucceeds(getDoc(doc(as(AYSE), 'listings/ktu1')));
  });

  test('başka kampüsteki öğrenci ilanı göremez', async () => {
    await assertFails(getDoc(doc(as(CAN), 'listings/ktu1')));
  });

  test('uygulamanın akış sorgusu kendi kampüsü için çalışır', async () => {
    const q = query(collection(as(AYSE), 'listings'), where('campus', '==', 'ktu'), orderBy('createdAt', 'desc'), limit(200));
    const snap = await assertSucceeds(getDocs(q));
    if (snap.size !== 1) throw new Error(`1 ilan bekleniyordu, ${snap.size} geldi`);
  });

  test('başka kampüsün akışını sorgulayamaz', async () => {
    await assertFails(getDocs(query(collection(as(AYSE), 'listings'), where('campus', '==', 'yildiz'))));
  });

  test('filtresiz sorgu reddedilir', async () => {
    await assertFails(getDocs(collection(as(AYSE), 'listings')));
  });

  test('"İlanlarım" sorgusu çalışır', async () => {
    await assertSucceeds(getDocs(query(collection(as(ALI), 'listings'), where('sellerId', '==', 'ali'))));
  });

  test('geçerli ilan oluşturulabilir', async () => {
    await assertSucceeds(setDoc(doc(as(AYSE), 'listings/new'), listing(AYSE, 'ktu')));
  });

  test('başka kampüse ilan açılamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE), 'listings/new'), listing(AYSE, 'yildiz')));
  });

  test('başkası adına ilan açılamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE), 'listings/new'), listing(ALI, 'ktu')));
  });

  test('negatif fiyat / bilinmeyen kategori / fazla alan reddedilir', async () => {
    const db = as(AYSE);
    await assertFails(setDoc(doc(db, 'listings/a'), listing(AYSE, 'ktu', { price: -5 })));
    await assertFails(setDoc(doc(db, 'listings/b'), listing(AYSE, 'ktu', { category: 'WEAPONS' })));
    await assertFails(setDoc(doc(db, 'listings/c'), listing(AYSE, 'ktu', { featured: true })));
  });

  test('en fazla 4 fotoğraf eklenebilir', async () => {
    const db = as(AYSE);
    const photo = 'data:image/jpeg;base64,AAAA';
    await assertSucceeds(setDoc(doc(db, 'listings/p4'), listing(AYSE, 'ktu', { imageUrls: Array(4).fill(photo) })));
    await assertFails(setDoc(doc(db, 'listings/p5'), listing(AYSE, 'ktu', { imageUrls: Array(5).fill(photo) })));
  });

  test('yeni ilan beğeni sayısıyla başlatılamaz, marka en fazla 40 karakter', async () => {
    const db = as(AYSE);
    await assertFails(setDoc(doc(db, 'listings/a'), listing(AYSE, 'ktu', { likeCount: 50 })));
    await assertFails(setDoc(doc(db, 'listings/b'), listing(AYSE, 'ktu', { brand: 'x'.repeat(41) })));
  });

  test('doğrulanmamış öğrenci ilan açamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE, false), 'listings/new'), listing(AYSE, 'ktu')));
  });

  test('sahibi "satıldı" işaretleyebilir', async () => {
    await assertSucceeds(updateDoc(doc(as(ALI), 'listings/ktu1'), { status: 'sold', updatedAt: serverTimestamp() }));
  });

  test('sahibi ilan detaylarını ve fiyatı düzenleyebilir; geçersiz değerler reddedilir', async () => {
    const ref = doc(as(ALI), 'listings/ktu1');
    await assertSucceeds(updateDoc(ref, {
      title: 'Güncel Calculus Kitabı',
      price: 200,
      meetupPoint: 'Kütüphane önü',
      updatedAt: serverTimestamp(),
    }));
    await assertFails(updateDoc(ref, { price: -1 }));
    await assertFails(updateDoc(ref, { title: 'ab' }));
    await assertFails(updateDoc(ref, { meetupPoint: 'x'.repeat(61) }));
    await assertFails(updateDoc(doc(as(AYSE), 'listings/ktu1'), { price: 1 }));
  });

  test('başkası durumu değiştiremez veya silemez', async () => {
    await assertFails(updateDoc(doc(as(AYSE), 'listings/ktu1'), { status: 'sold' }));
    await assertFails(deleteDoc(doc(as(AYSE), 'listings/ktu1')));
  });

  test('sahibi silebilir', async () => {
    await assertSucceeds(deleteDoc(doc(as(ALI), 'listings/ktu1')));
  });
});

describe('Mesajlaşma', () => {
  const chatData = (buyer, seller, listingId) => ({
    listingId,
    listingTitle: 'Calculus kitabı',
    listingImage: null,
    buyerId: buyer.uid,
    sellerId: seller.uid,
    participants: [buyer.uid, seller.uid],
    names: { [buyer.uid]: 'Alıcı', [seller.uid]: 'Satıcı' },
    lastMessage: '',
    lastSenderId: null,
    updatedAt: serverTimestamp(),
  });

  const openChat = () => setDoc(doc(as(AYSE), 'chats/ktu1_ayse'), chatData(AYSE, ALI, 'ktu1'));

  const send = (user, text, extra = {}) => {
    const db = as(user);
    const batch = writeBatch(db);
    batch.set(doc(collection(db, 'chats/ktu1_ayse/messages')), { senderId: user.uid, text, createdAt: serverTimestamp(), ...extra });
    batch.update(doc(db, 'chats/ktu1_ayse'), { lastMessage: text, lastSenderId: user.uid, updatedAt: serverTimestamp() });
    return batch.commit();
  };

  test('olmayan sohbet sorgulanabilir (uygulama önce varlığını kontrol eder)', async () => {
    await assertSucceeds(getDoc(doc(as(AYSE), 'chats/ktu1_ayse')));
  });

  test('alıcı aynı kampüsteki ilan için sohbet başlatabilir', async () => {
    await assertSucceeds(openChat());
  });

  test('başka kampüsteki ilan için sohbet başlatılamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE), 'chats/yildiz1_ayse'), chatData(AYSE, CAN, 'yildiz1')));
  });

  test('satıcı yanlış gösterilerek sohbet açılamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE), 'chats/ktu1_ayse'), chatData(AYSE, CAN, 'ktu1')));
  });

  test('satılmış ilan için yeni sohbet açılamaz', async () => {
    await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'listings/ktu1'), { status: 'sold' }));
    await assertFails(openChat());
  });

  test('iki taraf da mesaj gönderip okuyabilir', async () => {
    await openChat();
    await assertSucceeds(send(AYSE, 'Merhaba, kitap duruyor mu?'));
    await assertSucceeds(send(ALI, 'Evet, yarın kütüphane önünde?'));
    const q = query(collection(as(ALI), 'chats/ktu1_ayse/messages'), orderBy('createdAt'));
    const snap = await assertSucceeds(getDocs(q));
    if (snap.size !== 2) throw new Error(`2 mesaj bekleniyordu, ${snap.size} geldi`);
  });

  test('sohbet listesi sorgusu (array-contains) çalışır', async () => {
    await openChat();
    await assertSucceeds(getDocs(query(collection(as(ALI), 'chats'), where('participants', 'array-contains', 'ali'))));
  });

  test('üçüncü kişi sohbeti ve mesajları okuyamaz, mesaj gönderemez', async () => {
    await openChat();
    const intruder = { uid: 'mehmet', email: 'mehmet@ogr.ktu.edu.tr' };
    await assertFails(getDoc(doc(as(intruder), 'chats/ktu1_ayse')));
    await assertFails(getDocs(collection(as(intruder), 'chats/ktu1_ayse/messages')));
    await assertFails(send(intruder, 'selam'));
  });

  test('alıcı fiyat teklifi verebilir; satıcı veremez, geçersiz tutar reddedilir', async () => {
    await openChat();
    await assertSucceeds(send(AYSE, 'Teklif: 200 ₺', { offer: 200 }));
    await assertFails(send(ALI, 'Teklif: 200 ₺', { offer: 200 }));
    await assertFails(send(AYSE, 'Teklif', { offer: 0 }));
    await assertFails(send(AYSE, 'Teklif', { offer: 12.5 }));
  });

  test('başkası adına mesaj gönderilemez', async () => {
    await openChat();
    await assertFails(addDoc(collection(as(AYSE), 'chats/ktu1_ayse/messages'), {
      senderId: 'ali', text: 'sahte', createdAt: serverTimestamp(),
    }));
  });
});

describe('Beğeniler (favoriler)', () => {
  // Uygulamadaki FavoriteRepository.setFavorite ile aynı toplu yazım.
  const like = (user, listingId, on = true, step = on ? 1 : -1) => {
    const db = as(user);
    const batch = writeBatch(db);
    const fav = doc(db, `users/${user.uid}/favorites/${listingId}`);
    if (on) batch.set(fav, { createdAt: serverTimestamp() }); else batch.delete(fav);
    batch.update(doc(db, `listings/${listingId}`), { likeCount: increment(step) });
    return batch.commit();
  };
  const likeCount = async () => {
    let count;
    await env.withSecurityRulesDisabled(async (ctx) => {
      count = (await getDoc(doc(ctx.firestore(), 'listings/ktu1'))).data().likeCount;
    });
    return count;
  };

  test('aynı kampüsteki ilanı beğenip beğeniyi geri alabilir; sayaç tutarlı kalır', async () => {
    await assertSucceeds(like(AYSE, 'ktu1'));
    if ((await likeCount()) !== 1) throw new Error('likeCount 1 olmalıydı');
    await assertSucceeds(like(AYSE, 'ktu1', false));
    if ((await likeCount()) !== 0) throw new Error('likeCount 0 olmalıydı');
  });

  test('aynı ilan iki kez beğenilerek sayaç şişirilemez', async () => {
    await like(AYSE, 'ktu1');
    await assertFails(like(AYSE, 'ktu1'));
  });

  test('beğeni belgesi olmadan sayaç artırılamaz, sayaç ±1 dışında değişemez', async () => {
    await assertFails(updateDoc(doc(as(AYSE), 'listings/ktu1'), { likeCount: increment(1) }));
    await assertFails(like(AYSE, 'ktu1', true, 5));
  });

  test('sayaç artırılmadan beğeni belgesi oluşturulamaz', async () => {
    await assertFails(setDoc(doc(as(AYSE), 'users/ayse/favorites/ktu1'), { createdAt: serverTimestamp() }));
  });

  test('başka kampüsteki ilan beğenilemez', async () => {
    await assertFails(like(AYSE, 'yildiz1'));
  });

  test('beğeniler gizlidir: başkasının listesi okunamaz', async () => {
    await like(AYSE, 'ktu1');
    await assertSucceeds(getDocs(collection(as(AYSE), 'users/ayse/favorites')));
    await assertFails(getDocs(collection(as(ALI), 'users/ayse/favorites')));
  });
});

describe('Şikayetler', () => {
  test('öğrenci şikayet bırakabilir ama okuyamaz', async () => {
    const db = as(AYSE);
    const ref = await assertSucceeds(addDoc(collection(db, 'reports'), {
      listingId: 'ktu1', reporterId: 'ayse', reason: 'Dolandırıcılık şüphesi', createdAt: serverTimestamp(),
    }));
    await assertFails(getDoc(ref));
  });
});

describe('Satıcı değerlendirmeleri', () => {
  test('doğrulanmış öğrenci başka bir satıcıyı puanlayıp okuyabilir', async () => {
    const ref = doc(as(AYSE), 'users/ali/reviews/ayse');
    await assertSucceeds(setDoc(ref, {
      reviewerId: 'ayse',
      reviewerName: 'Ayşe Yılmaz',
      rating: 5,
      comment: 'Hızlı teslimat, teşekkürler!',
      createdAt: serverTimestamp(),
    }));
    await assertSucceeds(getDoc(ref));
  });

  test('kendini puanlama ve geçersiz puan (0 / 6) reddedilir', async () => {
    await assertFails(setDoc(doc(as(ALI), 'users/ali/reviews/ali'), {
      reviewerId: 'ali',
      reviewerName: 'Ali',
      rating: 5,
      comment: '',
      createdAt: serverTimestamp(),
    }));
    await assertFails(setDoc(doc(as(AYSE), 'users/ali/reviews/ayse'), {
      reviewerId: 'ayse',
      reviewerName: 'Ayşe',
      rating: 6,
      comment: '',
      createdAt: serverTimestamp(),
    }));
    await assertFails(setDoc(doc(as(AYSE), 'users/ali/reviews/ayse'), {
      reviewerId: 'ayse',
      reviewerName: 'Ayşe',
      rating: 0,
      comment: '',
      createdAt: serverTimestamp(),
    }));
  });
});
