# Hazine Avı

Kampüse sanal hazine bırak, arkadaşların sıcak-soğuk radarıyla bulsun. Kotlin ile yazılmış bir Android uygulaması ve aynı oyunun tarayıcı sürümü.

**[Tarayıcıda oyna](https://semihuzel.github.io/hazine-avi/)** (telefon tarayıcısında açın, iPhone dahil)

<p>
<img src="ekran/1_Ana_Ekran.png" width="19%" alt="Ana ekran">
<img src="ekran/2_Hazine_Birakma.png" width="19%" alt="Hazine bırakma">
<img src="ekran/3_QR_Paylasma.png" width="19%" alt="QR ile paylaşma">
<img src="ekran/4_Radar.png" width="19%" alt="Sıcak-soğuk radarı">
<img src="ekran/5_Hazine_Bulundu.png" width="19%" alt="Hazine bulundu">
</p>

## Nasıl oynanır?

1. **Bırak:** Kampüste bir yerde dur, ipucu ve gizli mesaj yaz, 15, 30 ya da 60 m açılma alanı seç.
2. **Paylaş:** Uygulama bir QR kod üretir. QR, sitenin linkini taşır: telefon kamerasıyla okutulunca hazine tarayıcıda açılır, Hazine Avı uygulamasıyla okutulunca uygulamaya eklenir.
3. **Ara:** Ok hazinenin yönünü, sayı mesafeyi gösterir. Yaklaştıkça ekran maviden kırmızıya döner ve telefon titrer.
4. **Aç:** Hazine alanına girince "Hazineyi aç" çıkar ve gizli mesaj görünür.

**Sunum modu:** Kapalı mekânda GPS zayıf olduğu için radardaki sunum modu, hazineye yürüyormuş gibi bir konum simüle eder. Ekranda açıkça belirtilir. "Kod ile ekle" menüsündeki örnek hazineyle tek telefonda da gösterilebilir.

Sunucu yoktur: hazine bilgisi QR kodun ve linkin içinde taşınır, veriler yalnızca cihazda saklanır.

## Klasörler

| Klasör | İçerik |
|---|---|
| `app/` | Android uygulaması: LocationManager, pusula algılayıcısı, SQLite, ZXing ile QR üretme ve okuma |
| `app/src/test/` | Konum hesapları ve paylaşım kodu için birim testleri |
| `docs/` | Tarayıcı sürümü (GitHub Pages), aynı kod biçimi |
| `web-test/` | Web hesaplarının testleri, Android'in ürettiği bir kodun web'de çözülmesi dahil (`node --test web-test/`) |

## Android uygulamasını çalıştırma

Projeyi Android Studio ile açın, Gradle için Java 21 seçin ve çalıştırın. En düşük sürüm Android 8.0 (API 26).

## Sınırlar

Telefon GPS'i açık alanda genellikle 5-15 m doğruluk verir; binaların arasında daha kötüdür. Kod çözülebilir biçimdedir, bu bir oyundur.
