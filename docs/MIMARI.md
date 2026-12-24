# KampüsPazar: Mimari ve Tasarım Raporu

**Konu:** Kampüs içi 2. el eşya alım-satım platformu
**Platform:** Android (Kotlin, Jetpack Compose) + Firebase

---

## 1. Amaç ve kapsam

Öğrencilerin kullanmadıkları ders materyallerini, elektronik ve yurt eşyalarını üniversitelerindeki diğer öğrencilere güvenle satabildiği **kapalı devre** bir mobil pazar yeri geliştirmek. Proje üç temel mimari hedefe odaklanır:

1. **Kullanıcı doğrulama:** Yalnızca `.edu.tr` uzantılı, e-postası doğrulanmış öğrenciler sisteme girebilir.
2. **İlan listeleme:** İlan oluşturma, arama, filtreleme, satıldı olarak işaretleme ve silme.
3. **Canlı veri akışı:** İlanlar ve mesajlar, sayfa yenilemeye gerek kalmadan, veritabanı değiştiği anda ekrana yansır.

"Kapalı devre" şu şekilde gerçekleştirilir: Her öğrencinin kampüsü e-posta alan adından otomatik çıkarılır ve öğrenci yalnızca kendi kampüsünün ilanlarını görebilir. Bu kural sadece arayüzde değil, **sunucu tarafındaki güvenlik kurallarında** uygulanır.

## 2. Genel mimari

Uygulama Google'ın önerdiği katmanlı mimariyi izler: **MVVM + Repository**, durum **tek yönlü veri akışı (Unidirectional Data Flow)** ile yönetilir.

```mermaid
flowchart TB
    subgraph UI["UI katmanı (Jetpack Compose)"]
        S[Screen / Composable]
    end
    subgraph VM["ViewModel katmanı"]
        V[ViewModel<br/>StateFlow&lt;UiState&gt;]
    end
    subgraph DATA["Veri katmanı"]
        R[Repository'ler<br/>Auth · User · Listing · Chat · Image]
        SM[SessionManager]
    end
    subgraph FB["Firebase"]
        A[(Authentication)]
        F[(Cloud Firestore<br/>+ çevrimdışı önbellek)]
        ST[(Cloud Storage<br/>isteğe bağlı)]
    end

    S -- "olaylar (tıklama, yazma)" --> V
    V -- "UiState (StateFlow)" --> S
    V --> R
    R -- "Flow&lt;T&gt;" --> V
    R --> A & F & ST
    F -- "snapshot listener" --> R
    A -- "AuthStateListener" --> SM
    SM -- "SessionState" --> S
```

| Katman | Sorumluluk | Örnek sınıflar |
|---|---|---|
| **UI** | Durumu çizer, kullanıcı olaylarını ViewModel'e iletir. İş mantığı içermez. | `HomeScreen`, `ListingDetailScreen`, `ChatScreen` |
| **ViewModel** | Repository'lerden gelen akışları birleştirip tek bir `UiState` üretir; ekran döndürmede veriyi korur. | `HomeViewModel`, `ChatViewModel` |
| **Repository** | Veri kaynağını soyutlar; Firebase çağrılarını `suspend` fonksiyonlara ve `Flow`'lara çevirir. | `ListingRepository`, `ChatRepository` |
| **Session** | Uygulamanın tek doğruluk kaynağı: kullanıcı giriş yapmış mı, doğrulanmış mı, profili ne? | `SessionManager` |
| **DI** | Tüm bağımlılıkları uygulama başlarken bir kez oluşturur. | `AppContainer`, `AppViewModelProvider` |

**Bağımlılık enjeksiyonu:** Projenin boyutu için Hilt/Dagger yerine *manual DI* tercih edildi. `AppContainer` tüm repository'leri tekil olarak oluşturur; `AppViewModelProvider.Factory` ViewModel'lere bunları yapıcı parametresi olarak verir. Bu sayede ViewModel'ler Firebase'e doğrudan bağımlı değildir ve test edilebilir kalır.

## 3. Kullanıcı doğrulama

### 3.1 Akış

```mermaid
stateDiagram-v2
    [*] --> Loading
    Loading --> SignedOut: oturum yok
    Loading --> Unverified: e-posta doğrulanmamış
    Loading --> SignedIn: doğrulanmış öğrenci
    SignedOut --> Unverified: Kayıt ol (.edu.tr)
    SignedOut --> SignedIn: Giriş yap
    Unverified --> SignedIn: bağlantıya tıklandı<br/>(reload + token yenile)
    Unverified --> SignedOut: farklı hesap
    SignedIn --> SignedOut: çıkış
```

`SessionManager`, Firebase'in `AuthStateListener`'ını dinleyerek bu dört durumdan birini yayınlar. Kök composable (`KampusPazarRoot`) duruma göre **tamamen ayrı üç gezinme grafiğinden** birini gösterir. Doğrulanmamış bir kullanıcı için ilan ekranları gezinme grafiğinde hiç bulunmaz.

### 3.2 Öğrenci maili kontrolü: üç katman

| Katman | Nerede | Ne yapar |
|---|---|---|
| 1. Arayüz | `RegisterViewModel` | Kullanıcı yazarken uyarı gösterir, tespit edilen kampüsü (ör. "Kampüs: KTU") gösterir. |
| 2. Repository | `AuthRepository.register/login` | `CampusEmail.isValid()` başarısızsa Firebase'e hiç istek gönderilmez. |
| 3. **Sunucu** | `firestore.rules` | `request.auth.token.email` `.edu.tr` ile bitmiyorsa ve `email_verified == true` değilse hiçbir veri okunamaz/yazılamaz. |

İlk iki katman kullanıcı deneyimi içindir; **asıl güvenlik üçüncü katmandadır**. Biri uygulamayı değiştirse ya da Firebase REST API'sini doğrudan çağırsa bile gmail adresiyle açtığı hesap tek bir ilan bile okuyamaz.

### 3.3 Dikkat edilen ayrıntılar

- **Token yenileme:** Kullanıcı e-postadaki bağlantıya tıkladığında Firebase'deki kayıt güncellenir, ancak cihazdaki kimlik belirtecinde (ID token) `email_verified` hâlâ `false` kalır. `AuthRepository.reloadAndCheckVerified()` önce `user.reload()`, ardından `getIdToken(true)` çağırarak belirteci yeniler. Aksi hâlde güvenlik kuralları kullanıcıyı reddetmeye devam ederdi.
- **Otomatik kontrol:** Doğrulama ekranı 5 saniyede bir durumu kontrol eder; kullanıcı bağlantıya tıkladığında uygulama kendiliğinden açılır.
- **Türkçe karakter sorunu:** `"ALI@KTU.EDU.TR"` Türkçe yerel ayarda küçültülürse `"alı@ktu.edu.tr"` olur ve doğrulama bozulur. `CampusEmail.normalize()` dil bağımsız `lowercase()` kullanır; bu durum birim testiyle güvence altındadır.
- **İptal edilemeyen kayıt adımları:** Hesap oluşturulduğu anda oturum durumu değişip kayıt ekranı kapanır. Profil belgesi ve doğrulama e-postası `NonCancellable` bağlamda gönderilir, böylece ekran kapansa da yarıda kalmaz.

## 4. Kapalı devre kampüs modeli

Tüm `.edu.tr` adresleri kabul edilir, ancak kampüsler birbirinden yalıtılmıştır. Kampüs kodu, alan adında `edu.tr`'den önceki etikettir:

| E-posta | Kampüs |
|---|---|
| `ali@ogr.ktu.edu.tr` | `ktu` |
| `hoca@ktu.edu.tr` | `ktu` (aynı kampüs) |
| `ayse@std.yildiz.edu.tr` | `yildiz` |
| `x@gmail.com`, `x@edu.tr`, `x@ktu.edu.tr.evil.com` | reddedilir |

Aynı kural Kotlin'de (`CampusEmail.campusOf`) ve güvenlik kurallarında (`myCampus()`) birebir uygulanır. İlan oluşturulurken `campus` alanı istemcinin beyanına bırakılmaz: kural, yazılan değerin kullanıcının e-postasından hesaplanan kampüsle aynı olmasını şart koşar.

## 5. Veri modeli (Cloud Firestore)

```mermaid
erDiagram
    USERS ||--o{ LISTINGS : "satar"
    LISTINGS ||--o{ CHATS : "hakkında"
    USERS ||--o{ CHATS : "katılır (2 kişi)"
    CHATS ||--o{ MESSAGES : "içerir"
    LISTINGS ||--o{ REPORTS : "şikâyet edilir"
    USERS ||--o{ FAVORITES : "beğenir"
    LISTINGS ||--o{ FAVORITES : "beğenilir"

    USERS {
        string uid PK "Auth UID"
        string name
        string email
        string campus
        string department
        timestamp createdAt
    }
    LISTINGS {
        string id PK
        string title "3-80 karakter"
        string description "≤1000"
        int price "0 = ücretsiz"
        string category "BOOKS, ELECTRONICS, DORM..."
        string condition "NEW, LIKE_NEW, USED"
        array imageUrls "en fazla 4; URL veya data: URI"
        string brand "isteğe bağlı, ≤40"
        int likeCount "beğeni sayacı"
        string sellerId FK
        string sellerName "denormalize"
        string campus "sorgu anahtarı"
        string status "active | sold"
        timestamp createdAt
    }
    CHATS {
        string id PK "{listingId}_{buyerId}"
        string listingId FK
        string listingTitle "denormalize"
        string buyerId
        string sellerId
        array participants "array-contains sorgusu"
        map names
        string lastMessage
        timestamp updatedAt
    }
    MESSAGES {
        string id PK
        string senderId
        string text
        int offer "isteğe bağlı: fiyat teklifi"
        timestamp createdAt
    }
    FAVORITES {
        string id PK "users/{uid}/favorites/{ilanId}"
        timestamp createdAt
    }
    REPORTS {
        string listingId
        string reporterId
        string reason
    }
```

**Tasarım kararları:**

- **Denormalizasyon:** `sellerName`, `listingTitle` gibi alanlar kopyalanır. Böylece ilan listesi ve sohbet listesi tek sorguyla, ek okuma yapmadan çizilir. NoSQL'de okuma sayısı maliyeti ve hızı belirlediği için bu bilinçli bir tercihtir.
- **Deterministik sohbet kimliği:** `chatId = "{ilanId}_{alıcıId}"`. Aynı alıcı aynı ilan için butona kaç kez basarsa bassın tek bir sohbet oluşur; sorgu yapmadan doğrudan belgeye erişilir.
- **Atomik mesaj gönderme:** Mesaj ekleme ve sohbetin `lastMessage` alanını güncelleme tek bir `WriteBatch` ile yapılır; ikisi birlikte başarılı olur ya da birlikte başarısız olur.
- **Beğeni sayacı:** Her beğeni `users/{uid}/favorites/{ilanId}` belgesidir ve ilanın `likeCount` alanı aynı `WriteBatch` içinde `increment(±1)` ile değişir. Böylece kart ve detay ekranları beğeni sayısını ek sorgu yapmadan gösterir; sayaç da canlı akışla anında güncellenir.
- **Teklif = özel mesaj:** Fiyat teklifi ayrı bir koleksiyon değil, `offer` alanı olan bir mesajdır. Sohbet geçmişinde doğal sırasıyla görünür, ek dinleyici gerekmez.
- **Favoriler ve satıcı dolabı ek sorgu kullanmaz:** Favoriler ekranı beğeni id'lerini, satıcı dolabı ise `sellerId`'yi zaten açık olan kampüs akışıyla istemcide eşleştirir.
- **İndeks:** Ana akış sorgusu (`campus == X` + `createdAt` azalan) için tek bir bileşik indeks gerekir (`firestore.indexes.json`). Kategori ve arama filtreleri ek indeks gerektirmemesi için istemcide uygulanır.

## 6. Canlı veri akışı

### 6.1 Firebase'den ekrana

```mermaid
sequenceDiagram
    participant B as Başka öğrenci
    participant FS as Cloud Firestore
    participant R as ListingRepository
    participant VM as HomeViewModel
    participant UI as HomeScreen

    UI->>VM: collectAsStateWithLifecycle()
    VM->>R: observeCampusFeed("ktu")
    R->>FS: addSnapshotListener(query)
    FS-->>R: ilk anlık görüntü (önbellek → sunucu)
    R-->>VM: Flow emit(FeedSnapshot)
    VM-->>UI: StateFlow<HomeUiState>
    B->>FS: yeni ilan ekler
    FS-->>R: değişiklik bildirimi (push)
    R-->>VM: emit(güncel liste)
    VM-->>UI: yeni durum → yeniden çizim (animateItem)
```

Firestore'un geri çağırmalı (callback) dinleyici API'si `callbackFlow` ile Kotlin `Flow`'una dönüştürülür:

```kotlin
fun observeCampusFeed(campus: String): Flow<FeedSnapshot> = callbackFlow {
    val registration = listings
        .whereEqualTo("campus", campus)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) { close(error); return@addSnapshotListener }
            trySend(FeedSnapshot(snapshot!!.documents.mapNotNull { it.toListing() },
                                 snapshot.metadata.isFromCache))
        }
    awaitClose { registration.remove() }   // kimse dinlemiyorsa bağlantı kapanır
}
```

ViewModel bu akışı arama metni ve kategori filtresiyle `combine` eder ve `stateIn(WhileSubscribed(5_000))` ile `StateFlow`'a çevirir. Bunun iki faydası var:

- **Yaşam döngüsü farkındalığı:** Uygulama arka plana alındıktan 5 saniye sonra dinleyici kapanır (pil ve kota tasarrufu); geri gelindiğinde yeniden açılır. Ekran döndürme gibi kısa kesintilerde bağlantı korunur.
- **Tek doğruluk kaynağı:** Ekran tek bir `HomeUiState` nesnesini çizer. Yükleniyor, hata, boş ve dolu durumları bu nesneden türetilir.

### 6.2 Canlı akışın kullanıldığı yerler

| Ekran | Dinlenen veri | Kullanıcının gördüğü |
|---|---|---|
| Ana sayfa | Kampüsteki ilanlar | Yeni ilan anında belirir; satılan ilan anında kaybolur. "Canlı / Çevrimdışı" rozeti. |
| İlan detayı | Tek ilan belgesi | Satıcı "satıldı" işaretlediğinde alıcının ekranında rozet ve buton anında değişir. |
| Mesajlar | Kullanıcının sohbetleri | Son mesaj ve sıralama anında güncellenir. |
| Sohbet | Mesajlar alt koleksiyonu | Gerçek zamanlı yazışma; gönderilmeyi bekleyen mesajlarda saat simgesi. |
| Profil (dolabım) | Kullanıcının ilanları | Satışta/Satılan/Beğeni sayaçları ve ızgara anında güncellenir. |
| Favoriler | Kullanıcının beğenileri + kampüs akışı | Beğenilen ürün satılırsa "Satıldı" olarak görünür; beğeni geri alınınca listeden çıkar. |
| Kartlar ve detay | İlanın `likeCount` alanı | Başka bir öğrenci beğendiğinde kalp sayısı ekranda anında artar. |

### 6.3 Çevrimdışı çalışma ve iyimser güncelleme

Firestore'un yerel önbelleği varsayılan olarak açıktır. Yazma işlemleri önce önbelleğe uygulanır ve dinleyiciler hemen tetiklenir (*optimistic update*). Bu yüzden gönderilen mesaj, sunucuya ulaşmadan ekranda görünür; `metadata.hasPendingWrites()` ile "gönderiliyor" durumu gösterilir. Sunucu zaman damgası (`serverTimestamp()`) onay gelene kadar boş olduğu için `ServerTimestampBehavior.ESTIMATE` kullanılarak sıralamanın bozulması önlenir.

## 7. Güvenlik modeli

Tüm kurallar `firebase/firestore.rules` dosyasındadır. Özet:

| Koleksiyon | Okuma | Oluşturma | Güncelleme | Silme |
|---|---|---|---|---|
| `users` | Doğrulanmış öğrenci | Yalnızca kendi belgesi; kampüs e-postadan hesaplanmalı | Yalnızca `name`, `department` | ✗ |
| `users/*/favorites` | Yalnızca sahibi | Sahibi; ilanın `likeCount`'u aynı yazımda +1 olmalı | ✗ | Sahibi; sayaç aynı yazımda −1 olmalı |
| `listings` | Aynı kampüs **veya** kendi ilanı | Kendi adına, kendi kampüsüne, alan doğrulamalı, `likeCount = 0` | Sahibi: yalnızca `status`. Aynı kampüstekiler: yalnızca `likeCount`, beğeni belgesiyle birlikte ±1 | Yalnızca sahibi |
| `chats` | Yalnızca 2 katılımcı | Yalnızca alıcı; ilan aynı kampüste ve aktif olmalı; satıcı ilanınkiyle eşleşmeli | Yalnızca son mesaj alanları | ✗ |
| `chats/*/messages` | Yalnızca 2 katılımcı | Katılımcı, kendi adına, 1–1000 karakter; `offer` varsa yalnızca alıcı, 1–1.000.000 ₺ tam sayı | ✗ | ✗ |
| `reports` | ✗ (Console'dan incelenir) | Doğrulanmış öğrenci, kendi adına | ✗ | ✗ |

Diğer önlemler:

- **Alan doğrulama:** Fiyat `0–1.000.000` aralığında tam sayı, kategori ve durum sabit listeden, başlık 3–80 karakter olmalı. İzin verilmeyen ek alan yazılamaz (`keys().hasOnly`).
- **Zaman damgası sahteciliği:** `createdAt == request.time` şartı, istemcinin geçmiş/gelecek tarihli ilan yazmasını engeller.
- **Beğeni şişirme:** Sayaç tek başına değiştirilemez. Kurallar `exists()`/`existsAfter()` ile beğeni belgesinin bu yazımda oluştuğunu (veya silindiğini), `get()`/`getAfter()` ile de sayacın tam olarak 1 değiştiğini kontrol eder. Aynı ilanı iki kez beğenmek ya da sayacı +5 yapmak reddedilir.
- **Fotoğraf sınırı:** `imageUrls` en fazla 4 öğeli bir liste olmalıdır; Firestore'un 1 MiB belge sınırı da toplam boyutu sınırlar.
- **Satıcı sahteciliği:** Sohbet oluşturulurken `get()` ile ilan okunur; sohbetteki `sellerId` ilanın gerçek sahibiyle aynı olmalıdır. Böylece kimse rastgele bir kullanıcıya istenmeyen mesaj gönderemez.
- **Kişisel veri:** Alıcı ve satıcı telefon numarası paylaşmadan uygulama içinden anlaşır. Arayüzde güvenli buluşma ipuçları gösterilir.

## 8. Ekran akışı

```mermaid
flowchart LR
    L[Giriş] <--> K[Kayıt]
    K --> D[E-posta doğrulama]
    L --> D
    D --> H

    subgraph Ana uygulama
        H[Ana Sayfa<br/>canlı akış] --> I[İlan detayı<br/>fotoğraf galerisi]
        F[Favoriler] --> I
        S[＋ Sat] --> Y[Yeni ilan<br/>4 fotoğraf] --> I
        I -->|Mesaj gönder| C[Sohbet]
        I -->|Teklif ver| C
        I -->|Dolabı gör| SD[Satıcı dolabı]
        SD --> I
        M[Mesajlar] --> C
        C -->|İlana git| I
        P[Profil<br/>kendi dolabım] --> I
    end
```

Alt gezinme çubuğu: **Ana Sayfa**, **Favoriler**, ortada **＋ Sat**, **Mesajlar**, **Profil**. İlan detayı, yeni ilan, satıcı dolabı ve sohbet ekranlarında çubuk gizlenir.

Arayüz, ikinci el alışveriş uygulamalarında yaygın olan kalıpları izler:

- **Fotoğraf odaklı akış:** İki sütunlu ızgarada 4:5 oranında büyük fotoğraflar; altında fiyat, marka, başlık ve durum. Kartın üstünde satıcının adı, fotoğrafın üzerinde beğeni (kalp) butonu ve beğeni sayısı.
- **Keşif:** Yatay kayan kampanya kartları ("Ücretsiz köşe", "Sınav dönemi"), fotoğraflı yuvarlak kategori seçici, "Ücretsiz" filtresi ve sıralama menüsü (en yeni, en çok beğenilen, fiyat artan/azalan).
- **İlan detayı:** Kaydırılabilir fotoğraf galerisi (sayfa noktaları ve "1/3" sayacı), satıcı satırı ve "Dolabı gör", ürün bilgileri tablosu, satıcının diğer ürünleri, paylaş/beğen/şikâyet butonları.
- **Pazarlık:** "Teklif ver" alt sayfası hazır indirim seçenekleri (%10, %15, %20) sunar. Teklif sohbette özel bir kart olarak görünür; satıcı tek dokunuşla **Kabul et** veya **Reddet** diyebilir.
- **Dolap:** Profil ve satıcı sayfası aynı yerleşimi kullanır: avatar, kampüs/bölüm, Satışta/Satılan/Beğeni istatistikleri ve "Satışta / Satıldı" sekmeli ürün ızgarası.

### 8.1 Görsel tasarım

| Öğe | Karar |
|---|---|
| Yazı tipi | **Plus Jakarta Sans** (değişken font, `res/font`; SIL Open Font License, `docs/licenses`). Başlıklar ExtraBold ve negatif harf aralığıyla. |
| Renk paleti | Zümrüt yeşili ana renk (`#059669`), lacivert-siyah metin (`#0F172A`), fotoğrafları öne çıkaran beyaz zemin, beğeniler için kırmızı, uyarılar için kehribar. `ui/theme/Theme.kt` içindeki `Palette` nesnesinde toplanır; koyu tema da tanımlıdır. |
| İlan görselleri | Fotoğrafı olmayan ilanlarda her kategoriye özel **degrade kart** ve simge gösterilir (`CategoryArtwork`), böylece akış boş görünmez. Uzak fotoğraflar Coil ile yumuşak geçişle (crossfade) yüklenir ve önbelleğe alınır. |
| Kategori ve örnek fotoğraflar | Kategori seçicideki 6 fotoğraf uygulamaya gömülüdür (`res/drawable-nodpi`). Örnek ilanların fotoğrafları Unsplash'tan bağlantı olarak eklenir. Tümü Unsplash Lisansı ile ücretsiz kullanılabilir. |
| Kişi avatarları | Ad baş harfleri, isimden türetilen sabit bir degrade üzerinde; aynı kişi her ekranda aynı renkte görünür. |
| Kenardan kenara çizim | Uygulama durum çubuğunun altına kadar uzanır. Kayan içerik durum çubuğunun altında kalmasın diye `StatusBarScrim`; renkli başlıklı ekranlarda (giriş, kayıt) durum çubuğu simgeleri beyaza çevrilir (`LightStatusBarIcons`). |
| Ortak bileşenler | `ui/components/Components.kt`: `ListingCard`, `FavoriteButton` (zıplama animasyonlu kalp), `listingItems` (ortak ızgara), `AppTextField`, `PrimaryButton`, `Pill`, `LiveDot`, `EmptyState` vb. Tüm ekranlar aynı parçalardan kurulur. |

## 9. Fotoğraf saklama

| | Gömülü (varsayılan) | Firebase Storage |
|---|---|---|
| Ayar | `USE_FIREBASE_STORAGE = false` | `true` |
| Firebase planı | Spark (ücretsiz, kartsız) | Blaze (kullandıkça öde) |
| Boyut | En fazla 720 px; 4 fotoğrafa toplam ~600 KB JPEG (fotoğraf başına 600 KB ÷ adet), Base64 olarak belgede | En fazla 1280 px, fotoğraf başına ~900 KB |
| Artı / eksi | Kurulum gerektirmez; ilan belgeleri büyür | Ölçeklenebilir; ek kurulum gerekir |

Her iki durumda da fotoğraf telefonda küçültülür ve sıkıştırılır (`ImageRepository`). Android 9 ve üzerinde `ImageDecoder` kullanıldığından dikey çekilmiş fotoğrafların yönü de korunur. Fotoğraf seçimi için Android'in sistem fotoğraf seçicisi (`PickMultipleVisualMedia`, en fazla 4) kullanılır; bu yüzden **depolama izni istenmez**. İlk fotoğraf kapaktır; başka bir fotoğrafa dokunmak onu kapak yapar.

## 10. Test

| Tür | Kapsam | Sonuç |
|---|---|---|
| Birim testleri (`app/src/test`) | E-posta doğrulama (geçerli/geçersiz/sahte alan adları), kampüs çıkarma, Türkçe büyük/küçük harf, fiyat ve zaman biçimlendirme | 8 test, tamamı başarılı |
| Güvenlik kuralı testleri (`firebase/rules-tests`) | 41 senaryo: doğrulanmamış/gmail kullanıcı, başka kampüs, sahte satıcı, üçüncü kişinin sohbet okuması, alan doğrulama, beğeni sayacını şişirme, satıcının teklif vermesi, 4'ten fazla fotoğraf vb. | Firebase Emulator'da 41 test, tamamı başarılı |

## 11. Web sitesi

Web sitesi (`web/`) ayrı bir arka uç kullanmaz: Android uygulamasıyla aynı Firebase projesine bağlanan ikinci bir istemcidir. Güvenlik kuralları istemciden bağımsız olduğu için sitede de aynı kurallar geçerlidir: `.edu.tr` ve doğrulanmış e-posta şartı, kapalı devre kampüs, beğeni sayacı ve teklif kısıtları sunucuda denetlenir.

Katmanlar uygulamadakiyle birebir eşleşir:

| Android | Web | Görev |
|---|---|---|
| `AppConfig.kt` | `src/config.ts` | E-posta uzantısı, fotoğraf sınırı, saklama modu |
| `util/CampusEmail.kt`, `Format.kt`, `Errors.kt` | `src/util/` | Aynı kampüs kuralı, Türkçe biçimlendirme ve hata mesajları |
| `FirestoreMappers.kt`, `model/Models.kt` | `src/data/mappers.ts`, `models.ts` | Aynı alan adları ve tipler |
| Repository'ler (`callbackFlow`) | `src/data/*.ts` (`onSnapshot` + abonelikten çıkma fonksiyonu) | Firebase okuma/yazma |
| `SessionManager` | `session/Session.tsx` (React Context) | Giriş, doğrulama ve profil durumu |
| `FavoritesController` + kampüs akışı | `session/AppData.tsx` | Tüm sayfaların paylaştığı tek canlı akış ve beğeni listesi |
| ViewModel + Composable | Sayfa bileşenleri (`ui/screens`) | Durumu birleştirip çizer |
| `ImageRepository` (Bitmap) | `data/images.ts` (Canvas) | Aynı 720 px ve 600 KB ÷ adet sınırıyla sıkıştırma |

Teknik tercihler: React 19 + TypeScript (sıkı tip denetimi), Vite, React Router (sayfa adresleri: `/ilan/:id`, `/mesajlar/:id`, `/satici/:id`), simgeler için lucide-react. Ek bir CSS kütüphanesi kullanılmadı; renkler ve yazı tipi (Plus Jakarta Sans) uygulamanın `Palette` nesnesiyle aynıdır. Düzen duyarlıdır: 760 px altında uygulamadaki alt menü ve iki sütunlu akış, geniş ekranda üst menü, 5 sütunlu ızgara ve iki bölmeli mesajlaşma kullanılır.

`.env.local` içinde proje ayarları yoksa site, uygulama gibi yerel Firebase Emulator'a bağlanır (`firebase.ts`).

**Doğrulama:** Site emülatöre karşı tarayıcıda uçtan uca denendi. Denenenler:
- kayıt ve e-posta doğrulama;
- beğeni sayacının artıp azalması;
- iki ayrı oturum arasında anlık beğeni güncellemesi;
- teklif gönderme ve satıcıda kabul/ret butonları;
- 2 fotoğraflı ilan oluşturma, kapak seçme ve silme;
- başka kampüsten ilan açma girişiminin kurallarca reddedilmesi.

Hiçbirinde tarayıcı konsolunda hata oluşmadı.

## 12. Geliştirme önerileri

- **Bildirimler:** Firebase Cloud Messaging + Cloud Functions ile yeni mesajda push bildirimi.
- **Fiyat düşüşü bildirimi:** Favorideki ürünün fiyatı düştüğünde Cloud Functions ile bildirim.
- **Okunmamış mesaj sayacı:** Sohbet belgesinde kullanıcı başına `lastReadAt` alanı.
- **Sayfalama:** 200'den fazla ilan için `startAfter` ile sonsuz kaydırma.
- **Sunucu tarafı arama:** Algolia/Typesense entegrasyonu ile tam metin arama.
- **Moderasyon paneli:** Şikâyetleri inceleyen yöneticiler için custom claim tabanlı rol.
- **Hilt'e geçiş:** Proje büyüdükçe manual DI yerine Hilt.
- **Web için otomatik testler:** Elle yapılan tarayıcı denemelerinin Playwright testlerine dönüştürülmesi.
