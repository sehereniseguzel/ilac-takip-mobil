# İlaç Takip (Mobil)

Evdeki ilaçların son kullanma tarihini (SKT) takip eden bir Android uygulaması. İlacın kutusundaki karekodu (DataMatrix) okutunca ilaç adı, SKT ve parti numarası otomatik dolar. Uygulama tarihi yaklaşan ilaçları renkle ve bildirimle uyarır.

Mobil Programlama ve Görüntü İşleme derslerinin ortak dönem projesidir. Bu depo **mobil uygulamayı** içerir. Fotoğraftan okuma yapan Python sunucusu ayrı bir depodadır: **ilac-takip-goruntu-isleme**.

## Ekran görüntüleri

| Ana sayfa | İlaçlarım | İlaç ekle |
|---|---|---|
| ![Ana sayfa](ekran-goruntuleri/1-ana-sayfa.jpg) | ![İlaçlarım](ekran-goruntuleri/2-ilaclarim.jpg) | ![İlaç ekle](ekran-goruntuleri/3-ilac-ekle.jpg) |

| İlaç detayı | Ayarlar | Canlı tarama |
|---|---|---|
| ![İlaç detayı](ekran-goruntuleri/4-ilac-detayi.jpg) | ![Ayarlar](ekran-goruntuleri/5-ayarlar.jpg) | ![Canlı tarama](ekran-goruntuleri/6-canli-tara.jpg) |

## Özellikler

- **Karekod ile ilaç ekleme:** Fotoğraf çekerek, galeriden seçerek ya da kamerayı karekoda tutarak (canlı tarama) eklenir. İlaç adı, SKT ve parti no formda otomatik dolar, kullanıcı kontrol edip kaydeder.
- **SKT yazısı ile ekleme:** Karekod okunamazsa kutudaki SKT yazısı fotoğraflanır, sunucu okur.
- **Renkli durum:** Kırmızı (SKT'ye 3 aydan az), sarı (3-6 ay), yeşil (6 aydan fazla). Ana sayfada halka grafik ve yaklaşan ilaçlar listelenir.
- **Liste:** Arama, renge göre filtre, SKT'ye göre sıralama, uzun basarak seçip silme ve listeyi paylaşma.
- **İlaç detayı:** Ad, SKT, parti no, kim için, günde kaç kez, kutu adedi ve not düzenlenir. "İnternette ara" ve silme düğmeleri vardır.
- **Bildirim:** Her gün SKT kontrolü yapılır, 30 gün ve altı kalan ilaçlar için bildirim gelir.
- **Çevrimdışı saklama:** Tüm kayıtlar telefondaki SQLite veritabanında tutulur.

## Nasıl çalışır?

1. **Canlı tarama:** CameraX kamera görüntüsünü verir, ML Kit karekodu telefonda okur. İnternet ya da sunucu gerekmez. Okunan metin GS1 biçiminde ayrıştırılır: GTIN (ürün numarası), SKT, parti no.
2. **Fotoğraftan okuma:** Fotoğraf Python sunucusuna gönderilir (`/karekod`). Karekod okunamazsa SKT yazısı için `/skt` kullanılır.
3. **İlaç adı:** Karekodda ilaç adı yoktur, sadece ürün numarası vardır. Uygulama adı sunucudaki listeden `/ilac-adi/{gtin}` ile sorar. Liste de yoksa ad elle yazılır ve sunucu bunu öğrenir.
4. **Kayıt:** Bilgiler SQLite'a yazılır, günlük kontrol WorkManager ile çalışır.

## Kullanılan teknolojiler

- Kotlin, XML arayüz, Material 3, minSdk 26
- SQLite (`SQLiteOpenHelper`)
- OkHttp (sunucu iletişimi)
- WorkManager ve bildirimler
- CameraX ve ML Kit Barcode Scanning

## Görüntü işleme bölümü

Fotoğraftan okuma işi Python sunucusunda yapılır (**ilac-takip-goruntu-isleme** deposu):

- **zxing-cpp:** DataMatrix karekodu okur.
- **OpenCV:** Fotoğrafı ön işler, SKT bölgesini bulur.
- **EasyOCR:** SKT yazısını okur. En az iki yöntem aynı tarihi vermezse sonuç reddedilir, yanlış tarih gösterilmez.

Gerçek ilaç kutularıyla ölçülen sonuçlar:

| Test | Sonuç |
|---|---|
| Karekod okuma | 7 / 7 |
| SKT yazısı okuma | 4 / 6 doğru, 2 reddedildi, 0 yanlış |

## Kurulum

1. Bu depoyu Android Studio ile açın ve Gradle senkronizasyonunu bekleyin.
2. Görüntü işleme deposunda `sunucu_baslat.bat` ile sunucuyu başlatın.
3. Uygulamada **Ayarlar** sayfasından sunucu adresini yazıp **Bağlantıyı test et** düğmesine basın:
    - **Emülatör:** Terminalde `adb reverse tcp:8000 tcp:8000` çalıştırın, adres `http://127.0.0.1:8000` olsun.
    - **Gerçek telefon:** Telefon ve bilgisayar aynı ağda (ya da bilgisayar telefonun hotspot'una bağlı) olsun. Adres `http://bilgisayarın-IP-adresi:8000` biçimindedir, IP sunucu başlatılırken ekrana yazılır.

Canlı tarama sunucu olmadan da çalışır, sunucu fotoğraf okuma ve ilaç adı için gereklidir.