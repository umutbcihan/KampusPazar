// Yerel Firebase Emulator'a örnek veri yükler (gerçek projeye DOKUNMAZ).
// Önce emülatörü başlatın:  npm run emulator
// Sonra başka bir terminalde: npm run seed
//
// İlan fotoğrafları Unsplash'tan (Unsplash Lisansı, ücretsiz kullanım) bağlantı olarak eklenir;
// uygulama bunları internetten yükleyip önbelleğe alır.
import { initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, setDoc, Timestamp } from 'firebase/firestore';

const PROJECT = 'demo-kampuspazar';
const AUTH = 'http://127.0.0.1:9099';
const PASSWORD = 'demo1234';

const USERS = [
  { key: 'demo', email: 'demo@ogr.ktu.edu.tr', name: 'Deniz Yılmaz', campus: 'ktu', department: 'Bilgisayar Mühendisliği' },
  { key: 'elif', email: 'elif@ogr.ktu.edu.tr', name: 'Elif Kaya', campus: 'ktu', department: 'Makine Mühendisliği' },
  { key: 'mert', email: 'mert@ogr.ktu.edu.tr', name: 'Mert Demir', campus: 'ktu', department: 'Mimarlık' },
  { key: 'zeynep', email: 'zeynep@ogr.ktu.edu.tr', name: 'Zeynep Arslan', campus: 'ktu', department: 'İşletme' },
  { key: 'burak', email: 'burak@ogr.ktu.edu.tr', name: 'Burak Şahin', campus: 'ktu', department: 'Elektrik-Elektronik Mühendisliği' },
  { key: 'can', email: 'can@std.yildiz.edu.tr', name: 'Can Öztürk', campus: 'yildiz', department: 'İnşaat Mühendisliği' },
  // OSTİM Teknik Üniversitesi örnek hesapları (hem @ostimteknik.edu.tr hem @ogr.ostimteknik.edu.tr -> "ostimteknik").
  { key: 'ostim_demo', email: 'umut@ostimteknik.edu.tr', name: 'Umut Bora Cihan', campus: 'ostimteknik', department: 'Yazılım Mühendisliği' },
  { key: 'ostim_batu', email: 'batu@ostimteknik.edu.tr', name: 'Mehmet Batu Vural', campus: 'ostimteknik', department: 'Bilgisayar Mühendisliği' },
  { key: 'ostim_ece', email: 'ece@ostimteknik.edu.tr', name: 'Ece Aydın', campus: 'ostimteknik', department: 'Endüstri Mühendisliği' },
  { key: 'ostim_kerem', email: 'kerem@ostimteknik.edu.tr', name: 'Kerem Yılmaz', campus: 'ostimteknik', department: 'Makine Mühendisliği' },
  { key: 'ostim_zeynep', email: 'zeynep@ostimteknik.edu.tr', name: 'Zeynep Arslan', campus: 'ostimteknik', department: 'Elektrik-Elektronik Mühendisliği' },
  { key: 'ostim_mert', email: 'mert@ostimteknik.edu.tr', name: 'Mert Demir', campus: 'ostimteknik', department: 'Havacılık ve Uzay Mühendisliği' },
];

async function api(path, body, admin = false) {
  const res = await fetch(`${AUTH}/identitytoolkit.googleapis.com/v1/${path}${admin ? '' : '?key=demo'}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...(admin ? { Authorization: 'Bearer owner' } : {}) },
    body: JSON.stringify(body),
  });
  return { ok: res.ok, json: await res.json() };
}

async function ensureUser(u) {
  let r = await api('accounts:signUp', { email: u.email, password: PASSWORD, displayName: u.name, returnSecureToken: true });
  if (!r.ok) r = await api('accounts:signInWithPassword', { email: u.email, password: PASSWORD, returnSecureToken: true });
  if (!r.ok) throw new Error(`${u.email}: ${JSON.stringify(r.json)}`);
  const uid = r.json.localId;
  const v = await api(`projects/${PROJECT}/accounts:update`, { localId: uid, emailVerified: true }, true);
  if (!v.ok) throw new Error(`doğrulama: ${JSON.stringify(v.json)}`);
  return { ...u, uid };
}

const ago = (minutes) => Timestamp.fromMillis(Date.now() - minutes * 60_000);
const H = 60;
const D = 24 * H;
const tl = (n) => `${new Intl.NumberFormat('tr-TR').format(n)} ₺`;

// Unsplash fotoğrafı, ilan kartındaki 4:5 oranına kırpılmış. zoom = [x, y, yakınlık] → detay çekimi.
const photo = (id, zoom) =>
  `https://images.unsplash.com/photo-${id}?w=900&h=1125&fit=crop&q=75&fm=jpg` +
  (zoom ? `&crop=focalpoint&fp-x=${zoom[0]}&fp-y=${zoom[1]}&fp-z=${zoom[2]}` : '');

const P = {
  airpods: '1600294037681-c80b4cb5b434',
  macbook: '1517336714731-489689fd1ca8',
  laptop: '1496181133206-80ce9b88a853',
  headphones: '1505740420928-5e560c06d30e',
  sneaker: '1542291026-7eec264c27ff',
  sneaker2: '1460353581641-37baddab0fa2',
  books: '1497633762265-9d179a990aa6',
  books2: '1512820790803-83ca734da794',
  poetry: '1544947950-fa07a98d237f',
  polaroid: '1526170375885-4d8ecf77b99f',
  ipad: '1544244015-0df4b3ffc6b0',
  lamp: '1507473885765-e6ed057f782c',
  kettle: '1594213114663-d94db9b17125',
  desk: '1518455027359-f3f8164ba6bd',
  mouse: '1527864550417-7fd91fc51a46',
  keyboard: '1587829741301-dc798b83add3',
  leather: '1551028719-00167b16eac5',
  jacket: '1591047139829-d91aecb6caea',
  sunglasses: '1572635196237-14b3f281503f',
  backpack: '1553062407-98eeb64c6a62',
  guitar: '1510915361894-db8b60106cb1',
  bike: '1485965120184-e220f721d03e',
  skate: '1547447134-cd3f5c716030',
  dumbbell: '1638536532686-d610adfc8e5c',
  football: '1579952363873-27f3bade9f55',
  plant: '1485955900006-10f4d324d411',
  stool: '1503602642458-232111445657',
  speaker: '1608043152269-423dbba4e7e1',
  camera: '1516035069371-29a1b244cc32',
  notebook: '1531346878377-a5be20888e57',
  pen: '1583485088034-697b5bc54ccd',
  printer: '1612815154858-60aa4c59eaa6',
  watch: '1546868871-7041f2a55e12',
  rug: '1600166898405-da9535204843',
  mug: '1514228742587-6b1558fcca3d',
  sofa: '1555041469-a586c61ea9bc',
  iphone: '1511707171634-5f897ff02aa9',
};

// [id, satıcı, başlık, marka, açıklama, fiyat, kategori, durum, fotoğraflar, kaç dk önce, beğeni, satıldı mı]
const LISTINGS = [
  ['airpods', 'elif', 'AirPods 2. Nesil', 'Apple',
    'Şarj kutusu ve kablosuyla birlikte. Pil sağlığı çok iyi, kulaklıklar temizlendi. Faturası var.',
    1800, 'ELECTRONICS', 'LIKE_NEW', [photo(P.airpods), photo(P.airpods, [0.3, 0.6, 2])], 25, 14],
  ['macbook', 'burak', 'MacBook Pro 13" (8 GB / 256 GB)', 'Apple',
    '4 yıl boyunca hiç dert açmadı. Pil döngüsü 312, kasada çizik yok. Kutusu ve orijinal şarj aleti var.',
    24500, 'ELECTRONICS', 'USED', [photo(P.macbook), photo(P.laptop), photo(P.macbook, [0.6, 0.4, 1.8])], 55, 37],
  ['kulaklik', 'mert', 'Kablosuz Kulak Üstü Kulaklık', 'Sony',
    'Garantisi 8 ay daha var. 30 saat pil ömrü, katlanabilir. Çantası hediye.',
    1450, 'ELECTRONICS', 'LIKE_NEW', [photo(P.headphones), photo(P.headphones, [0.45, 0.6, 2])], 80, 21],
  ['sneaker', 'zeynep', 'Free Flyknit Koşu Ayakkabısı (42)', 'Nike',
    'Sadece iki kez giyildi, numarası küçük geldi. Kutusu duruyor.',
    1900, 'CLOTHING', 'LIKE_NEW', [photo(P.sneaker), photo(P.sneaker, [0.5, 0.45, 1.8])], 110, 42],
  ['kitaplar', 'elif', 'Mühendislik Ders Kitapları (5\'li set)', 'Pearson',
    'Calculus, Fizik I-II, Statik ve Dinamik. Kenar notu yok, kapakları sağlam. Tek tek de satarım.',
    900, 'BOOKS', 'USED', [photo(P.books), photo(P.books, [0.3, 0.5, 2])], 150, 9],
  ['polaroid', 'zeynep', 'OneStep 2 Anlık Fotoğraf Makinesi', 'Polaroid',
    'Bir filmle birlikte veriyorum. Doğum günü hediyesiydi, az kullandım.',
    2200, 'ELECTRONICS', 'LIKE_NEW', [photo(P.polaroid), photo(P.polaroid, [0.45, 0.45, 2])], 3 * H, 28],
  ['ipad', 'burak', 'iPad Air + Apple Pencil', 'Apple',
    'Ders notu almak için birebir. Ekran koruyucu ilk günden beri takılı, çizik yok.',
    9500, 'ELECTRONICS', 'USED', [photo(P.ipad), photo(P.ipad, [0.6, 0.4, 1.8])], 5 * H, 19],
  ['lamba', 'elif', 'Okuma Lambası', 'IKEA',
    'Mezun oluyorum, ücretsiz veriyorum. Yurt odası için çok iyi.',
    0, 'DORM', 'USED', [photo(P.lamp)], 6 * H, 6],
  ['deri-ceket', 'zeynep', 'Siyah Deri Ceket (M)', 'Zara',
    'Bir sezon giyildi, yıpranma yok. Fermuarları sağlam.',
    1200, 'CLOTHING', 'LIKE_NEW', [photo(P.leather), photo(P.leather, [0.5, 0.35, 1.8])], 8 * H, 17],
  ['gitar', 'mert', 'Akustik Gitar + Kılıf', 'Yamaha',
    'Telleri yeni değişti. Yeni başlayanlar için ideal, metod kitabı hediye.',
    2800, 'HOBBY', 'USED', [photo(P.guitar)], 10 * H, 24],
  ['hoparlor', 'burak', 'Flip 5 Bluetooth Hoparlör', 'JBL',
    'Suya dayanıklı, ses çok güçlü. Kutusu ve şarj kablosu mevcut.',
    1700, 'ELECTRONICS', 'LIKE_NEW', [photo(P.speaker), photo(P.speaker, [0.45, 0.5, 2])], 14 * H, 15],
  ['gozluk', 'zeynep', 'Wayfarer Güneş Gözlüğü', 'Ray-Ban',
    'Orijinal, kutusu ve faturasıyla. Camlarda çizik yok.',
    1600, 'CLOTHING', 'LIKE_NEW', [photo(P.sunglasses), photo(P.sunglasses, [0.5, 0.55, 2])], 20 * H, 11],
  ['bisiklet', 'burak', 'Fixed Gear Şehir Bisikleti', '',
    'Kampüs içi ulaşım için harika. Lastikler yeni, kilidiyle birlikte.',
    4500, 'HOBBY', 'USED', [photo(P.bike), photo(P.bike, [0.35, 0.6, 2])], 1 * D, 31],
  ['saat', 'mert', 'Apple Watch Series 5 (44 mm)', 'Apple',
    'Pil sağlığı %86. Yedek kordon hediye.',
    4200, 'ELECTRONICS', 'USED', [photo(P.watch), photo(P.watch, [0.5, 0.45, 1.8])], 1 * D + 3 * H, 13],
  ['kamera', 'zeynep', 'Aynasız Fotoğraf Makinesi + 2 Lens', 'Sony',
    'Kit lens ve 50 mm lens. Deklanşör sayısı 8.000. Çanta ve 2 batarya dahil.',
    14500, 'ELECTRONICS', 'USED', [photo(P.camera), photo(P.camera, [0.4, 0.4, 1.8])], 1 * D + 8 * H, 22],
  ['kaykay', 'zeynep', 'Komple Kaykay', '',
    'Tekerlekler ve rulmanlar yeni. Desenli tabla.',
    700, 'HOBBY', 'USED', [photo(P.skate)], 2 * D, 7],
  ['caydanlik', 'mert', 'Çelik Çaydanlık', 'Karaca',
    'Yurtta bir dönem kullanıldı, kireci temizlendi.',
    250, 'DORM', 'USED', [photo(P.kettle)], 2 * D + 4 * H, 4],
  ['canta', 'burak', 'Laptop Sırt Çantası (15.6")', '',
    'Su geçirmez kumaş, laptop bölmesi dolgulu.',
    400, 'OTHER', 'LIKE_NEW', [photo(P.backpack)], 2 * D + 9 * H, 5],
  ['dambil', 'mert', 'Dambıl Seti 2 × 5 kg', '',
    'Odada spor yapmak için. Kaymaz altıgen başlıklı.',
    400, 'HOBBY', 'USED', [photo(P.dumbbell)], 3 * D, 8],
  ['top', 'burak', 'Futbol Topu (5 numara)', 'Adidas',
    'Halı saha için, birkaç maç oynandı.',
    200, 'HOBBY', 'USED', [photo(P.football)], 3 * D + 5 * H, 3],
  ['sukulent', 'elif', 'Sukulent + Seramik Saksı', '',
    'Bakımı çok kolay, haftada bir sulamak yeter.',
    80, 'DORM', 'NEW', [photo(P.plant)], 3 * D + 10 * H, 12],
  ['tabure', 'mert', 'Ahşap Bar Taburesi', 'IKEA',
    'Sağlam, sallanmıyor. Ev değiştirdiğim için satıyorum.',
    350, 'DORM', 'LIKE_NEW', [photo(P.stool)], 4 * D, 2],
  ['siir', 'elif', 'Milk and Honey (İngilizce)', 'Andrews McMeel',
    'Temiz, altı çizili yer yok.',
    120, 'BOOKS', 'LIKE_NEW', [photo(P.poetry)], 4 * D + 6 * H, 6],
  ['kitaplar2', 'mert', 'Girişimcilik Kitapları (6\'lı set)', '',
    'Zero to One, The Lean Startup ve diğerleri. Hepsi İngilizce.',
    450, 'BOOKS', 'USED', [photo(P.books2), photo(P.books2, [0.5, 0.35, 1.8])], 5 * D, 10],
  ['defter', 'elif', 'Kareli Defter + Kalem Seti', '',
    'Kullanılmamış 3 defter ve kalemler. Ücretsiz, ihtiyacı olan alsın.',
    0, 'BOOKS', 'NEW', [photo(P.notebook), photo(P.pen)], 5 * D + 4 * H, 4],
  ['kupa', 'elif', 'Seramik Kupa (4 adet)', 'Paşabahçe',
    'Hiç kullanılmadı, hediye geldi.',
    150, 'DORM', 'NEW', [photo(P.mug)], 6 * D, 3],
  ['hali', 'zeynep', 'Yurt Odası Halısı (120 × 180)', '',
    'Yıkandı, lekesiz.',
    300, 'DORM', 'USED', [photo(P.rug)], 6 * D + 5 * H, 2],
  ['ayakkabi2', 'mert', 'SB Kaykay Ayakkabısı (43)', 'Nike',
    'Rahat ve hafif. Tabanda aşınma yok.',
    950, 'CLOTHING', 'USED', [photo(P.sneaker2)], 6 * D + 9 * H, 9],
  ['yazici', 'burak', 'Renkli Lazer Yazıcı', 'HP',
    'Toner yarı dolu. Proje çıktıları için ideal.',
    3200, 'ELECTRONICS', 'USED', [photo(P.printer)], 7 * D, 5, true],
  ['bomber', 'mert', 'Bomber Ceket (L)', 'Mavi',
    'Bir sezon giyildi.',
    650, 'CLOTHING', 'USED', [photo(P.jacket)], 7 * D + 2 * H, 6, true],
  // Demo kullanıcının (Deniz) kendi ilanları: Profil ekranındaki "dolabı" doldurur.
  ['masa', 'demo', 'Çalışma Masası + Ofis Sandalyesi', 'IKEA',
    'Masa 120 × 60 cm, sandalyenin yüksekliği ayarlanabiliyor. Birlikte veriyorum.',
    2500, 'DORM', 'USED', [photo(P.desk), photo(P.desk, [0.4, 0.55, 1.8])], 2 * D + 1 * H, 11],
  ['klavye', 'demo', 'Magic Keyboard (Türkçe Q)', 'Apple',
    'Şarjlı, Bluetooth. Tuşlarda parlama yok.',
    1500, 'ELECTRONICS', 'LIKE_NEW', [photo(P.keyboard)], 4 * D + 2 * H, 8],
  ['mouse', 'demo', 'Kablosuz Mouse', 'Logitech',
    'Pili uzun gidiyor, alıcısıyla birlikte.',
    300, 'ELECTRONICS', 'USED', [photo(P.mouse)], 8 * D, 4, true],
  // Yeni kategoriler için örnek ilanlar (Not & Kırtasiye, Bisiklet & Ulaşım, Müzik & Sanat, Diğer).
  ['not-calculus', 'elif', 'Calculus I-II El Yazısı Özet Notlar', '',
    'Sınavlarda çıkan tüm sorular ve çözümleriyle 90 sayfa tertemiz özet defteri.',
    150, 'NOTES', 'LIKE_NEW', [photo(P.notebook), photo(P.pen)], 20, 16, false, 'Kütüphane önü'],
  ['not-hesap-mak', 'burak', 'Bilimsel Hesap Makinesi fx-991EX', 'Casio',
    'Mühendislik sınavlarında onaylı model, pili yeni değişti.',
    650, 'NOTES', 'LIKE_NEW', [photo(P.pen)], 48, 12, false, 'Mühendislik kantini'],
  ['not-kirtasiye', 'zeynep', 'Çizim Kalemi + Spiralli Defter Seti', 'Faber-Castell',
    'Bölüm değiştirdiğim için ücretsiz veriyorum, neredeyse sıfır.',
    0, 'NOTES', 'NEW', [photo(P.notebook)], 95, 9, false, 'Yemekhane girişi'],
  ['ulasim-bisiklet', 'mert', '26 Jant Şehir Bisikleti', 'Kron',
    'Kampüste gidip gelmek için aldım, vites ve frenler sorunsuz. Bakımı yeni yapıldı.',
    4200, 'BIKE', 'USED', [photo(P.bike), photo(P.bike, [0.35, 0.6, 2])], 35, 22, false, 'Merkez meydan'],
  ['ulasim-kaykay', 'burak', 'Cruiser Kaykay + Kask', 'Decathlon',
    'Tekerlekleri sessiz, kampüs içi ulaşım için çok rahat. Kaskı hediye.',
    850, 'BIKE', 'USED', [photo(P.skate)], 72, 11, false, 'KYK yurt girişi'],
  ['ulasim-kilit', 'elif', 'Çelik Bisiklet Kilidi + LED Işık', 'Abus',
    '2 anahtarı ve şarjlı arka stop lambası birlikte.',
    320, 'BIKE', 'LIKE_NEW', [photo(P.bike, [0.6, 0.5, 1.8])], 130, 7, false, 'Kütüphane önü'],
  ['muzik-gitar', 'burak', 'Klasik Gitar + Taşıma Çantası', 'Valencia',
    'Başlangıç için ideal, yeni teller takıldı. Kılıf ve pena dahil.',
    2900, 'MUSIC', 'USED', [photo(P.guitar)], 40, 19, false, 'Merkez meydan'],
  ['muzik-ukulele', 'zeynep', 'Soprano Ukulele + Akort Cihazı', 'Kala',
    'Yurt odasında çalmak için süper, çiziksiz. Akort cihazıyla veriyorum.',
    750, 'MUSIC', 'LIKE_NEW', [photo(P.guitar, [0.5, 0.4, 2])], 105, 14, false, 'Mühendislik kantini'],
  ['muzik-resim', 'elif', 'Akrilik Boya ve Fırça Seti (12\'li)', 'Artdeco',
    '2 renk çok az kullanıldı, diğerleri kapalı kutu.',
    280, 'MUSIC', 'LIKE_NEW', [photo(P.notebook, [0.4, 0.6, 1.8])], 160, 8, false, 'Kütüphane önü'],
  ['diger-termos', 'mert', 'Çelik Termos 750 ml', 'Stanley',
    'Kışın çayı 12 saat sıcak tutuyor, sızdırma yapmaz.',
    450, 'OTHER', 'LIKE_NEW', [photo(P.mug)], 62, 15, false, 'Yemekhane girişi'],
  ['diger-semsiye', 'zeynep', 'Rüzgâra Dayanıklı Katlanır Şemsiye', '',
    'Kampüs rüzgârına dayanıklı, çantada yer kaplamaz.',
    120, 'OTHER', 'NEW', [photo(P.backpack)], 145, 5, false, 'Merkez meydan'],
];

// Kapalı devre gösterimi: bu Yıldız ilanları KTÜ öğrencilerine görünmez.
const OTHER_CAMPUS = [
  ['yildiz-kanepe', 'can', '3\'lü Kanepe', '', 'Yıldız kampüsünde teslim.', 3000, 'DORM', 'USED', [photo(P.sofa)], 30, 5],
  ['yildiz-telefon', 'can', 'iPhone X 64 GB', 'Apple', 'Pil sağlığı %81.', 6500, 'ELECTRONICS', 'USED', [photo(P.iphone)], 90, 9],
];

const DEMO_FAVORITES = ['macbook', 'sneaker', 'polaroid', 'gitar'];

const users = {};
for (const u of USERS) users[u.key] = await ensureUser(u);

const env = await initializeTestEnvironment({ projectId: PROJECT, firestore: { host: '127.0.0.1', port: 8080 } });
await env.clearFirestore();
await env.withSecurityRulesDisabled(async (ctx) => {
  const db = ctx.firestore();
  for (const u of Object.values(users)) {
    await setDoc(doc(db, 'users', u.uid), {
      name: u.name, email: u.email, campus: u.campus, department: u.department, createdAt: ago(30 * D),
    });
  }

  const listingTitles = {};
  const OSTIM_OTHER_SELLERS = ['ostim_batu', 'ostim_ece', 'ostim_kerem', 'ostim_zeynep', 'ostim_mert'];
  const OSTIM_LISTINGS = LISTINGS.map(([id, seller, ...rest], idx) => [
    `ostim-${id}`,
    seller === 'demo' ? 'ostim_demo' : OSTIM_OTHER_SELLERS[idx % OSTIM_OTHER_SELLERS.length],
    ...rest,
  ]);
  for (const [id, seller, title, brand, description, price, category, condition, imageUrls, minutes, likes, sold, meetupPoint] of [...LISTINGS, ...OSTIM_LISTINGS, ...OTHER_CAMPUS]) {
    const s = users[seller];
    listingTitles[id] = { title, image: imageUrls[0], seller: s };
    await setDoc(doc(db, 'listings', id), {
      title, brand, description, price, category, condition, imageUrls, likeCount: likes,
      meetupPoint: meetupPoint || '',
      sellerId: s.uid, sellerName: s.name, campus: s.campus, status: sold ? 'sold' : 'active', createdAt: ago(minutes),
    });
  }

  // OSTİM Teknik için örnek satıcı değerlendirmeleri.
  await setDoc(doc(db, 'users', users.ostim_demo.uid, 'reviews', users.ostim_batu.uid), {
    reviewerId: users.ostim_batu.uid, reviewerName: users.ostim_batu.name, rating: 5,
    comment: 'Kampüs içinde çok hızlı teslim aldık, teşekkürler!', createdAt: ago(1 * D),
  });
  await setDoc(doc(db, 'users', users.ostim_batu.uid, 'reviews', users.ostim_ece.uid), {
    reviewerId: users.ostim_ece.uid, reviewerName: users.ostim_ece.name, rating: 5,
    comment: 'Ürün tertemizdi, güvenilir satıcı.', createdAt: ago(2 * D),
  });

  // Örnek satıcı değerlendirmeleri (Profil ve satıcı dolabında yıldız puanını göstermek için).
  await setDoc(doc(db, 'users', users.demo.uid, 'reviews', users.burak.uid), {
    reviewerId: users.burak.uid, reviewerName: users.burak.name, rating: 5,
    comment: 'Çok hızlı dönüş yaptı, kütüphane önünde sorunsuz teslim aldık.', createdAt: ago(2 * D),
  });
  await setDoc(doc(db, 'users', users.demo.uid, 'reviews', users.elif.uid), {
    reviewerId: users.elif.uid, reviewerName: users.elif.name, rating: 5,
    comment: 'Ürün tam anlatıldığı gibiydi, teşekkürler!', createdAt: ago(5 * D),
  });
  await setDoc(doc(db, 'users', users.burak.uid, 'reviews', users.demo.uid), {
    reviewerId: users.demo.uid, reviewerName: users.demo.name, rating: 5,
    comment: 'Güvenilir satıcı, tavsiye ederim.', createdAt: ago(3 * D),
  });

  for (const [i, id] of DEMO_FAVORITES.entries()) {
    await setDoc(doc(db, 'users', users.demo.uid, 'favorites', id), { createdAt: ago(10 + i * 60) });
  }

  // Sohbetler: [ilan, alıcı, mesajlar ([gönderen, metin, kaç dk önce, teklif?])]
  const CHATS = [
    // Deniz alıcı: AirPods için pazarlık
    ['airpods', users.demo, [
      [users.demo, 'Merhaba, AirPods hâlâ satılık mı?', 50],
      [users.elif, 'Merhaba, evet duruyor 🙂', 48],
      [users.demo, `${tl(1600)} teklif ediyorum.`, 45, 1600],
      [users.elif, '1.700 olursa anlaşalım, yarın kütüphane önünde teslim ederim.', 40],
    ]],
    // Deniz satıcı: Burak'ın teklifi yanıt bekliyor (Kabul et / Reddet butonları görünür)
    ['masa', users.burak, [
      [users.burak, 'Selam, masa ile sandalye ayrı satılır mı?', 200],
      [users.demo, 'Selam, birlikte vermeyi tercih ederim.', 190],
      [users.burak, `${tl(2000)} teklif ediyorum.`, 12, 2000],
    ]],
  ];
  for (const [listingId, buyer, msgs] of CHATS) {
    const l = listingTitles[listingId];
    const chatId = `${listingId}_${buyer.uid}`;
    const [lastFrom, lastText, lastMin] = msgs.at(-1);
    await setDoc(doc(db, 'chats', chatId), {
      listingId, listingTitle: l.title, listingImage: l.image,
      buyerId: buyer.uid, sellerId: l.seller.uid, participants: [buyer.uid, l.seller.uid],
      names: { [buyer.uid]: buyer.name, [l.seller.uid]: l.seller.name },
      lastMessage: lastText, lastSenderId: lastFrom.uid, updatedAt: ago(lastMin),
    });
    for (const [i, [from, text, m, offer]] of msgs.entries()) {
      await setDoc(doc(db, 'chats', chatId, 'messages', `m${i}`), {
        senderId: from.uid, text, createdAt: ago(m), ...(offer ? { offer } : {}),
      });
    }
  }
});
await env.cleanup();

console.log(`${LISTINGS.length * 2 + OTHER_CAMPUS.length} ilan, ${USERS.length} öğrenci yüklendi.`);
console.log(`OSTİM Teknik giriş: umut@ostimteknik.edu.tr / ${PASSWORD}`);
console.log(`Giriş: ${users.demo.email} / ${PASSWORD}`);
console.log(`Diğer hesaplar (şifre aynı): ${USERS.slice(1).map((u) => u.email).join(', ')}`);
