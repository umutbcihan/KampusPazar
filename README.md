# KampüsPazar

Üniversite öğrencilerinin kullanmadıkları ders materyallerini, elektronik ve yurt eşyalarını **yalnızca kendi kampüslerindeki doğrulanmış öğrencilerle** alıp satabildiği, kapalı devre bir pazar yeri: **Android uygulaması** ve aynı verileri, aynı güvenlik kurallarını kullanan **web sitesi**.

| | |
|---|---|
| Platform | Android (minSdk 24, targetSdk 36) |
| Dil / UI | Kotlin, Jetpack Compose, Material 3 (özel tema: Plus Jakarta Sans, zümrüt paleti) |
| Mimari | MVVM + Repository, tek yönlü veri akışı (UDF), Kotlin Flow |
| Web sitesi | React 19, TypeScript, Vite, Firebase JS SDK (`web/` klasörü) |
| Backend | Firebase Authentication, Cloud Firestore, (isteğe bağlı) Cloud Storage |

Mimari, veri modeli ve güvenlik tasarımının ayrıntılı anlatımı: **[docs/MIMARI.md](docs/MIMARI.md)**

## Özellikler

- **Sadece öğrenci maili ile giriş:** Kayıt yalnızca `.edu.tr` uzantılı adreslerle yapılır. E-posta doğrulanmadan uygulamaya girilemez. Kontrol hem uygulamada hem Firestore güvenlik kurallarında yapılır.
- **Kapalı devre kampüs:** Kampüs e-posta adresinden otomatik çıkarılır (`ali@ogr.ktu.edu.tr` → `ktu`). Her öğrenci yalnızca kendi kampüsünün ilanlarını görür.
- **Canlı ilan akışı:** Firestore anlık görüntü dinleyicileri sayesinde yeni ilanlar, satılan ürünler ve silinen ilanlar ekrana yenilemeye gerek kalmadan yansır. Üst bardaki "Canlı / Çevrimdışı" rozeti verinin kaynağını gösterir.
- **İlan yönetimi:** 4 fotoğrafa kadar ilan verme (ilki kapak), marka, kategori ve durum seçimi, "satıldı" işaretleme, silme.
- **Keşfet ve filtrele:** Ürün/marka araması, fotoğraflı kategori seçici, "Ücretsiz" filtresi, sıralama (en yeni, en çok beğenilen, fiyata göre).
- **Beğeniler (favoriler):** Kalbe dokunarak ürünü favorilere ekleme; beğeni sayısı tüm kullanıcılarda canlı güncellenir.
- **Pazarlık:** "Teklif ver" ile fiyat teklifi; satıcı sohbette tek dokunuşla kabul eder veya reddeder.
- **Dolap:** Her öğrencinin profili, satıştaki ve satılan ürünlerinin bulunduğu bir vitrindir ("Dolabı gör").
- **Uygulama içi mesajlaşma:** Alıcı ile satıcı telefon numarası paylaşmadan, gerçek zamanlı yazışır. Gönderilmeyi bekleyen mesajlar saat simgesiyle gösterilir.
- **Güvenlik:** İlan şikâyet etme, güvenli alışveriş ipuçları, sunucu tarafında doğrulanan tüm yazma işlemleri.
- **Modern arayüz:** Fotoğraf odaklı iki sütunlu akış, kampanya kartları, fotoğraf galerili ilan detayı, ortasında "Sat" butonu olan alt menü.
- **Çevrimdışı destek:** Firestore önbelleği sayesinde bağlantı yokken son görülen ilanlar gezilebilir.

## Firebase hesabı olmadan hızlı deneme (yerel emülatör)

`app/google-services.json` **yoksa** uygulama kendiliğinden bilgisayarda çalışan Firebase Local Emulator Suite'e (Auth + Firestore) bağlanır. Bu modda hesap, proje veya internet gerekmez; e-posta doğrulaması da örnek hesaplarda önceden yapılmıştır.

```bash
cd firebase/rules-tests && npm install
npm run emulator          # 1. terminal: Auth + Firestore emülatörü (JDK 21+ gerekir)
npm run seed              # 2. terminal: 6 öğrenci, fotoğraflı 35 ilan, beğeniler ve teklifli 2 sohbet
npm run photos            # isteğe bağlı: Android emülatörünün galerisine 20 örnek ürün fotoğrafı ekler
```

Ardından uygulamayı Android emülatöründe çalıştırın ve şu hesapla giriş yapın: **`demo@ogr.ktu.edu.tr` / `demo1234`**
Diğer örnek hesaplar (şifre aynı): `elif@`, `mert@`, `zeynep@`, `burak@ogr.ktu.edu.tr` (KTÜ) ve `can@std.yildiz.edu.tr` (Yıldız). Yıldız hesabıyla girildiğinde KTÜ ilanlarının görünmemesi kapalı devreyi gösterir.
Demo hesabında Burak'ın masa için verdiği **yanıt bekleyen bir teklif** vardır (Mesajlar → Kabul et / Reddet).
Örnek ilan fotoğrafları Unsplash'tan (Unsplash Lisansı) bağlantı olarak eklendiği için emülatörün internete erişimi olmalıdır. `npm run seed` her çalıştırıldığında emülatördeki veriyi sıfırlayıp yeniden yükler. `npm run photos` ile galeriye eklenen fotoğraflar (`Pictures/KampusPazar`) **Sat** ekranında ilan oluşturmayı denemek içindir.
Emülatördeki veriler ve doğrulama bağlantıları http://127.0.0.1:4000 adresindeki Emulator UI'dan izlenebilir.

> Apple Silicon (M1–M4) Mac'lerde Android emülatörü için **arm64-v8a** sistem imajı gerekir; x86_64 imajlar açılmaz.

## Web sitesi

`web/` klasöründeki site, Android uygulamasıyla **aynı Firebase projesini, aynı veri modelini ve aynı güvenlik kurallarını** kullanır. Bir öğrenci telefondan ilan verdiğinde ilan sitede anında görünür; sitede gönderilen mesaj uygulamaya anında düşer.

```bash
# Emülatör ve örnek veriler çalışırken (yukarıdaki adımlar):
cd web && npm install
npm run dev               # http://127.0.0.1:5173
```

Emülatör modunda demo hesabıyla giriş yapılır (**`demo@ogr.ktu.edu.tr` / `demo1234`**). Yeni hesap açıldığında doğrulama e-postası gönderilmez; bağlantı http://127.0.0.1:4000/auth adresindeki Emulator UI'da ve emülatör terminalinde görünür.

Sitede uygulamadaki her özellik vardır: kayıt ve e-posta doğrulama, kampüs akışı, arama ve filtreler, beğeniler, fotoğraf galerili ilan detayı, teklif verme, mesajlaşma, dolap ve ilan verme. Web'e özgü olanlar:

- Geniş ekranda 5 sütunlu ızgara, üst menüde arama; telefonda uygulamadaki gibi iki sütun ve ortasında **Sat** butonu olan alt menü.
- Mesajlar masaüstünde iki bölmeli: solda sohbet listesi, sağda açık sohbet.
- İlan verirken fotoğraflar sürükleyip bırakılabilir.
- Arama ve filtreler adres çubuğunda tutulur (`/?kategori=BOOKS&ucretsiz=1`); bağlantı paylaşılabilir.

**Gerçek Firebase projesiyle:** Firebase Console → Proje ayarları → *Uygulama ekle → Web* ile bir web uygulaması oluşturun, `web/.env.example` dosyasını `web/.env.local` olarak kopyalayıp değerleri yazın. Siteyi yayımlayacağınız alan adını Authentication → Settings → *Authorized domains* listesine ekleyin. `npm run build` komutu yayına hazır dosyaları `web/dist/` klasörüne üretir (ör. Firebase Hosting ile yayımlanabilir).

## Kurulum

### 1. Firebase projesi

1. [Firebase Console](https://console.firebase.google.com)'da yeni bir proje oluşturun.
2. **Android uygulaması ekleyin**, paket adı: `com.kampuspazar.app`.
3. İndirilen `google-services.json` dosyasını **`app/`** klasörüne koyun. (Bu dosya `.gitignore`'dadır, depoya eklenmez.)
4. **Authentication → Sign-in method → E-posta/Şifre**'yi etkinleştirin.
5. **Firestore Database** oluşturun (production modunda, `europe-west` bölgesi önerilir).
6. Güvenlik kurallarını ve indeksi yükleyin. İki yol var:
   - **Konsoldan:** `firebase/firestore.rules` içeriğini *Firestore → Rules* sekmesine yapıştırıp yayınlayın. İndeks için *Firestore → Indexes → Composite*'te `listings` koleksiyonuna `campus (Ascending)` + `createdAt (Descending)` indeksini ekleyin. (Uygulamayı indeks olmadan açarsanız Logcat'teki hata mesajında indeksi tek tıkla oluşturan bir bağlantı da çıkar.)
   - **CLI ile:** `npm i -g firebase-tools && firebase login && firebase deploy --only firestore --project <proje-id>`

### 2. Fotoğraf saklama (isteğe bağlı)

Varsayılan olarak fotoğraflar küçültülüp ilan belgesine gömülür; **ücretsiz Spark planında, kredi kartı olmadan çalışır.**
Firebase Storage kullanmak isterseniz (Blaze planı gerekir):

1. Konsolda Storage'ı etkinleştirin, `firebase/storage.rules` kurallarını yükleyin.
2. `app/src/main/java/com/kampuspazar/app/AppConfig.kt` içinde `USE_FIREBASE_STORAGE = true` yapın.

### 3. Çalıştırma

**Android Studio** ile proje klasörünü açın, Gradle senkronizasyonu bittikten sonra bir emülatör veya telefonda ▶ Run'a basın.

Komut satırından (JDK 17 veya üstü gerekir):

```bash
./gradlew assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # birim testleri
```

> **Test için öğrenci maili:** Doğrulama e-postası gerçekten gönderildiği için geçerli bir `.edu.tr` adresine erişiminiz olmalı. İki farklı hesapla (ör. iki emülatör) giriş yaparak canlı akışı ve mesajlaşmayı birlikte deneyebilirsiniz.

## Testler

| Test | Konum | Çalıştırma |
|---|---|---|
| Birim testleri (e-posta doğrulama, kampüs çıkarma, biçimlendirme) | `app/src/test` | `./gradlew testDebugUnitTest` |
| Firestore güvenlik kuralı testleri (Firebase Emulator) | `firebase/rules-tests` | `cd firebase/rules-tests && npm install && npm test` (JDK 21+ gerekir) |

## Proje yapısı

```
app/src/main/java/com/kampuspazar/app/
├── AppConfig.kt              ← izinli e-posta uzantısı, fotoğraf saklama modu
├── KampusPazarApp.kt         ← Application; AppContainer'ı oluşturur
├── MainActivity.kt
├── di/AppContainer.kt        ← elle bağımlılık enjeksiyonu
├── util/                     ← CampusEmail, biçimlendirme, hata mesajları
├── data/
│   ├── model/Models.kt       ← Listing, Chat, Message, UserProfile, enum'lar
│   ├── FirestoreMappers.kt   ← DocumentSnapshot → model dönüşümleri
│   ├── session/SessionManager.kt
│   └── repository/           ← Auth, User, Listing, Chat, Favorite, Image
└── ui/
    ├── navigation/           ← oturum durumuna göre kök gezinme
    ├── auth/  home/  favorites/  listing/  chat/  profile/
    ├── components/  theme/
    └── AppViewModelProvider.kt
app/src/main/res/font/        ← Plus Jakarta Sans (lisans: docs/licenses)
app/src/main/res/drawable-nodpi/  ← kategori fotoğrafları (Unsplash Lisansı)
firebase/
├── firestore.rules  firestore.indexes.json  storage.rules
└── rules-tests/              ← kuralların emülatör testleri
web/                          ← web sitesi (React + TypeScript + Vite)
├── src/config.ts  firebase.ts   ← AppConfig karşılığı, emülatör/gerçek proje seçimi
├── src/data/                 ← modeller, Firestore dönüşümleri ve repository'ler (Android ile aynı)
├── src/session/              ← oturum durumu, paylaşılan canlı akış ve beğeniler
└── src/ui/                   ← sayfalar (screens/) ve ortak bileşenler (components/)
```
