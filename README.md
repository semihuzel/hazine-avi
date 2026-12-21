# Hazine Avı

Kampüse sanal hazine bırak, arkadaşların sıcak-soğuk radarıyla bulsun. Kotlin ile yazılmış bir Android uygulaması ve aynı oyunun tarayıcı sürümü.

**[Tarayıcıda oyna](https://semihuzel.github.io/hazine-avi/)** (telefon tarayıcısında açın, iPhone dahil)

<p>
<img src="ekran/1_Ana_Ekran.png" width="11%" alt="Ana ekran">
<img src="ekran/2_Hazine_Birakma.png" width="11%" alt="Hazine bırakma">
<img src="ekran/3_QR_Paylasma.png" width="11%" alt="QR ile paylaşma">
<img src="ekran/4_Radar.png" width="11%" alt="Sıcak-soğuk radarı">
<img src="ekran/5_Hazine_Bulundu.png" width="11%" alt="Hazine bulundu">
<img src="ekran/6_Istatistik_Rozetler.png" width="11%" alt="İstatistikler ve rozetler">
<img src="ekran/7_Harita.png" width="11%" alt="Harita">
<img src="ekran/8_Kamerada_Sandik.png" width="11%" alt="Kamerada sandık">
<img src="ekran/9_Hazine_Acilis_Animasyonu.png" width="11%" alt="Hazine açılış animasyonu">
</p>

## Nasıl oynanır?

1. **Bırak:** Kampüste bir yerde dur, ipucu ve gizli mesaj yaz, 15, 30 ya da 60 m açılma alanı seç. Sandık toprağa gömülür.
2. **Paylaş:** Uygulama bir QR kod üretir. QR, sitenin linkini taşır: telefon kamerasıyla okutulunca hazine tarayıcıda açılır, Hazine Avı uygulamasıyla okutulunca uygulamaya eklenir.
3. **Ara:** Ok hazinenin yönünü, sayı mesafeyi gösterir. Yaklaştıkça ekran maviden kırmızıya döner, telefon titrer ve Geiger sayacı gibi bip sesleri sıklaşır.
4. **Aç:** Hazine alanına girince "Hazineyi aç" çıkar; sandık düşer, kapağı açılır, altınlar saçılır ve gizli mesaj görünür.
   **Kamerada ara:** Kamera açılınca hazinenin yönünde bir sandık belirir, yaklaştıkça büyür ve parlar. Hazine alanında sandığa dokunarak da açılır.
5. **Rozet topla:** İstatistikler ekranında bulunan ve bırakılan hazineler, en hızlı bulma süresi ve 6 rozet (İlk hazine, Hazine avcısı, Cömert, Şimşek, Gece kuşu, Kaşif) görünür.
6. **Harita:** Bırakılan ve bulunan hazineler OpenStreetMap üzerinde gösterilir. Bulunmamış hazineler gösterilmez.

**Sunum modu:** Kapalı mekânda GPS zayıf olduğu için radardaki sunum modu, hazineye yürüyormuş gibi bir konum simüle eder. Ekranda açıkça belirtilir. "Kod ile ekle" menüsündeki örnek hazineyle tek telefonda da gösterilebilir.

Sunucu yoktur: hazine bilgisi QR kodun ve linkin içinde taşınır, veriler yalnızca cihazda saklanır.

## Klasörler

| Klasör | İçerik |
|---|---|
| `app/` | Android uygulaması: LocationManager, pusula algılayıcısı, SQLite, ZXing ile QR üretme ve okuma, ToneGenerator ile Geiger sesi, osmdroid harita, CameraX ile kamerada sandık, Canvas ile kodla çizilen sandık ve animasyonlar |
| `app/src/test/` | Konum hesapları, paylaşım kodu ve rozet kuralları için birim testleri |
| `docs/` | Tarayıcı sürümü (GitHub Pages), aynı kod biçimi ve aynı rozet kuralları; harita için Leaflet |
| `web-test/` | Web hesaplarının testleri, Android'in ürettiği bir kodun web'de çözülmesi dahil (`node --test web-test/`) |

## Android uygulamasını çalıştırma

Projeyi Android Studio ile açın, Gradle için Java 21 seçin ve çalıştırın. En düşük sürüm Android 8.0 (API 26).

## Sınırlar

Telefon GPS'i açık alanda genellikle 5-15 m doğruluk verir; binaların arasında daha kötüdür. Kod çözülebilir biçimdedir, bu bir oyundur.
