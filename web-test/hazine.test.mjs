import test from "node:test";
import assert from "node:assert/strict";
import * as H from "../docs/hazine.js";

// Android uygulamasının (Kotlin) ürettiği gerçek bir kod
const ANDROID_KODU = "HAZINE1.AQANZGVuZW1lMDAwMDAwMUBCtkwYL1lGwF6FT8HWG-gAHgAgS8O8dMO8cGhhbmUgZ2lyacWfaW5kZWtpIMOnxLFuYXIAJVRlYnJpa2xlciEgw4dheWxhciBiZW5kZW4uIOKAkyBGdXJrYW6z1RbS";

test("Android'in ürettiği kod web'de aynen çözülür", () => {
  const h = H.kodCoz("Link: https://x/#" + ANDROID_KODU + " bol şans", 5);
  assert.equal(h.kod, "deneme0000001");
  assert.equal(h.ipucu, "Kütüphane girişindeki çınar");
  assert.equal(h.mesaj, "Tebrikler! Çaylar benden. – Furkan");
  assert.equal(h.yaricap, 30);
  assert.ok(Math.abs(H.mesafe(37.422, -122.084, h.enlem, h.boylam) - 260) < 0.01);
});

test("web kodu geri çözülür, bozuğu reddedilir", () => {
  const h = { kod: "abc123def456", ipucu: "Çınarın altı 🌳", mesaj: "ğüşiöç İ", enlem: 41.63661, boylam: 32.33754, yaricap: 15 };
  const kod = H.kodOlustur(h);
  const c = H.kodCoz(kod, 0);
  for (const k of Object.keys(h)) assert.equal(c[k], h[k]);
  assert.equal(H.kodCoz(kod.slice(0, -3)), null);
  assert.equal(H.kodCoz(kod.slice(0, 20) + (kod[20] === "A" ? "B" : "A") + kod.slice(21)), null);
  assert.equal(H.kodCoz("merhaba"), null);
});

test("konum hesapları", () => {
  for (const y of [0, 90, 200, 315]) {
    const [e, b] = H.hedef(41.6366, 32.3375, y, 120);
    assert.ok(Math.abs(H.mesafe(41.6366, 32.3375, e, b) - 120) < 0.01);
    assert.ok(Math.abs(H.aciFarki(y, H.yon(41.6366, 32.3375, e, b))) < 0.01);
  }
  assert.equal(H.sicaklik(30, 30), H.SICAKLIK.BULDUN);
  assert.equal(H.sicaklik(401, 30), H.SICAKLIK.SOGUK);
  assert.equal(H.mesafeYaz(1250), "1,3 km");
  assert.equal(H.aciFarki(10, 350), 20);
});

test("bip aralığı ve rozetler Android ile aynı", () => {
  assert.equal(H.bipAraligi(1000, 30), 1800);
  assert.equal(H.bipAraligi(10, 30), 120);
  assert.ok(H.bipAraligi(150, 30) > H.bipAraligi(40, 30));
  const s = (x) => x; // test saati: zaman damgası doğrudan saat
  const a = (olusturma, bulunma, enlem = 41.6366) => ({ tur: "ARANAN", olusturma, bulunma, enlem, boylam: 32.3375 });
  assert.deepEqual([...H.istatistik([], s).rozetler], []);
  const i = H.istatistik([a(0, 300000), a(0, null)], () => 12);
  assert.deepEqual([...i.rozetler].sort(), ["ILK_HAZINE", "SIMSEK"]);
  assert.equal(i.enHizli, 300000);
  assert.ok(H.istatistik([a(0, 7200000)], () => 23).rozetler.has("GECE_KUSU"));
  const uzak = H.hedef(41.6366, 32.3375, 0, 600)[0];
  const r = H.istatistik([...Array(4)].map(() => a(0, 3600000)).concat(a(0, 3600000, uzak)), () => 12).rozetler;
  assert.ok(r.has("KASIF") && r.has("HAZINE_AVCISI"));
  assert.ok(H.istatistik([1, 2, 3].map(() => ({ tur: "BIRAKILAN" })), () => 12).rozetler.has("COMERT"));
  assert.equal(H.sureYaz(75000), "1 dk 15 sn");
});

test("kamera yönü: dik tutulan telefon", () => {
  // Dik telefon (beta 90): alpha 0 iken kamera kuzeye, alpha 90 iken batıya bakar.
  assert.ok(Math.abs(H.aciFarki(H.kameraYonu(0, 90, 0), 0)) < 1e-6);
  assert.ok(Math.abs(H.kameraYonu(90, 90, 0) - 270) < 1e-6);
  assert.equal(H.kameraYonu(30, 0, 0), null); // ekran yukarı, kamera yere
});
