// Android uygulamasındaki Konum.kt ve HazineKodu.kt dosyalarının tarayıcı karşılığı.
// Kod biçimi aynıdır: web'de bırakılan hazine uygulamada, uygulamada bırakılan web'de bulunur.

export const SICAKLIK = {
  SOGUK: { sira: 0, etiket: "Soğuk", renk: "#2F5F96" },
  ILIK: { sira: 1, etiket: "Ilık", renk: "#86701A" },
  SICAK: { sira: 2, etiket: "Sıcak", renk: "#B5531A" },
  COK_SICAK: { sira: 3, etiket: "Çok sıcak!", renk: "#A8261E" },
  BULDUN: { sira: 4, etiket: "Buldun!", renk: "#1F7A55" },
};

const R = 6371000;
const rad = (d) => (d * Math.PI) / 180;
const der = (r) => (r * 180) / Math.PI;

export function mesafe(e1, b1, e2, b2) {
  const df = rad(e2 - e1), dl = rad(b2 - b1);
  const a = Math.sin(df / 2) ** 2 + Math.cos(rad(e1)) * Math.cos(rad(e2)) * Math.sin(dl / 2) ** 2;
  return 2 * R * Math.asin(Math.min(1, Math.sqrt(a)));
}

export function yon(e1, b1, e2, b2) {
  const f1 = rad(e1), f2 = rad(e2), dl = rad(b2 - b1);
  const y = Math.sin(dl) * Math.cos(f2);
  const x = Math.cos(f1) * Math.sin(f2) - Math.sin(f1) * Math.cos(f2) * Math.cos(dl);
  return (der(Math.atan2(y, x)) + 360) % 360;
}

export function hedef(e, b, yonDerece, metre) {
  const d = metre / R, t = rad(yonDerece), f1 = rad(e), l1 = rad(b);
  const f2 = Math.asin(Math.sin(f1) * Math.cos(d) + Math.cos(f1) * Math.sin(d) * Math.cos(t));
  const l2 = l1 + Math.atan2(Math.sin(t) * Math.sin(d) * Math.cos(f1), Math.cos(d) - Math.sin(f1) * Math.sin(f2));
  return [der(f2), ((der(l2) + 540) % 360) - 180];
}

export function sicaklik(metre, yaricap) {
  if (metre <= yaricap) return SICAKLIK.BULDUN;
  if (metre <= yaricap + 40) return SICAKLIK.COK_SICAK;
  if (metre <= 150) return SICAKLIK.SICAK;
  if (metre <= 400) return SICAKLIK.ILIK;
  return SICAKLIK.SOGUK;
}

export const mesafeYaz = (m) =>
  m < 1000 ? `${Math.round(m)} m` : `${(m / 1000).toFixed(1).replace(".", ",")} km`;

export function aciFarki(hedefAci, mevcut) {
  let f = (hedefAci - mevcut) % 360;
  if (f > 180) f -= 360;
  if (f < -180) f += 360;
  return f;
}

// --- Paylaşım kodu (Java DataOutputStream ile birebir aynı bayt düzeni) ---

const ON_EK = "HAZINE1.";
const DESEN = /HAZINE1\.[A-Za-z0-9_-]{20,}/;

/** Java'nın writeUTF biçimi: 2 bayt uzunluk + "modified UTF-8". */
function utfYaz(baytlar, metin) {
  const b = [];
  for (let i = 0; i < metin.length; i++) {
    const c = metin.charCodeAt(i);
    if (c >= 0x01 && c <= 0x7f) b.push(c);
    else if (c <= 0x7ff) b.push(0xc0 | (c >> 6), 0x80 | (c & 0x3f));
    else b.push(0xe0 | (c >> 12), 0x80 | ((c >> 6) & 0x3f), 0x80 | (c & 0x3f));
  }
  if (b.length > 65535) throw new Error("metin çok uzun");
  baytlar.push(b.length >> 8, b.length & 0xff, ...b);
}

function utfOku(g) {
  const n = (g.v.getUint8(g.i) << 8) | g.v.getUint8(g.i + 1);
  g.i += 2;
  const son = g.i + n;
  if (son > g.v.byteLength) throw new Error("eksik veri");
  let s = "";
  while (g.i < son) {
    const a = g.v.getUint8(g.i++);
    if (a < 0x80) s += String.fromCharCode(a);
    else if ((a & 0xe0) === 0xc0) s += String.fromCharCode(((a & 0x1f) << 6) | (g.v.getUint8(g.i++) & 0x3f));
    else {
      const b = g.v.getUint8(g.i++), c = g.v.getUint8(g.i++);
      s += String.fromCharCode(((a & 0x0f) << 12) | ((b & 0x3f) << 6) | (c & 0x3f));
    }
  }
  if (g.i !== son) throw new Error("bozuk metin");
  return s;
}

const CRC_TABLO = Array.from({ length: 256 }, (_, n) => {
  let c = n;
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  return c >>> 0;
});
function crc32(baytlar) {
  let c = 0xffffffff;
  for (const b of baytlar) c = CRC_TABLO[(c ^ b) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}

function base64url(baytlar) {
  let s = "";
  for (const b of baytlar) s += String.fromCharCode(b);
  return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}
function base64urlCoz(metin) {
  const s = atob(metin.replace(/-/g, "+").replace(/_/g, "/"));
  return Uint8Array.from(s, (c) => c.charCodeAt(0));
}

export function yeniKimlik() {
  const b = crypto.getRandomValues(new Uint8Array(6));
  return Array.from(b, (x) => x.toString(16).padStart(2, "0")).join("");
}

export function kodOlustur(h) {
  const b = [1];
  utfYaz(b, h.kod);
  const sayi = new DataView(new ArrayBuffer(18));
  sayi.setFloat64(0, h.enlem);
  sayi.setFloat64(8, h.boylam);
  sayi.setInt16(16, h.yaricap);
  b.push(...new Uint8Array(sayi.buffer));
  utfYaz(b, h.ipucu);
  utfYaz(b, h.mesaj);
  const crc = crc32(b);
  b.push(crc >>> 24, (crc >>> 16) & 0xff, (crc >>> 8) & 0xff, crc & 0xff);
  return ON_EK + base64url(b);
}

export const kodBul = (metin) => (metin.match(DESEN) || [null])[0];

/** Geçersizse null. Gelen hazine her zaman "aranan" türündedir. */
export function kodCoz(metin, simdi = Date.now()) {
  const kod = kodBul(metin);
  if (!kod) return null;
  try {
    const tam = base64urlCoz(kod.slice(ON_EK.length));
    if (tam.length < 5) return null;
    const veri = tam.subarray(0, tam.length - 4);
    const v = new DataView(tam.buffer);
    if (v.getUint32(tam.length - 4) !== crc32(veri)) return null;
    const g = { v: new DataView(veri.buffer, veri.byteOffset, veri.byteLength), i: 0 };
    if (g.v.getUint8(g.i++) !== 1) return null;
    const kimlik = utfOku(g);
    const enlem = g.v.getFloat64(g.i), boylam = g.v.getFloat64(g.i + 8), yaricap = g.v.getInt16(g.i + 16);
    g.i += 18;
    const ipucu = utfOku(g), mesaj = utfOku(g);
    const gecerli = kimlik.trim() && Math.abs(enlem) <= 90 && Math.abs(boylam) <= 180 && yaricap >= 5 && yaricap <= 500;
    if (!gecerli) return null;
    return { kod: kimlik, tur: "ARANAN", ipucu, mesaj, enlem, boylam, yaricap, olusturma: simdi, bulunma: null, sunum: false };
  } catch {
    return null;
  }
}

// --- Geiger sesi ve rozetler (Konum.kt ve Oyun.kt ile aynı kurallar) ---

/**
 * Telefonun arka kamerasının baktığı pusula yönü (derece). deviceorientation açılarından
 * (alpha, beta, gamma) cihazın -z ekseninin doğu ve kuzey bileşenleri hesaplanır.
 */
export function kameraYonu(alpha, beta, gamma) {
  if (alpha == null || beta == null || gamma == null) return null;
  const r = Math.PI / 180, a = alpha * r, b = beta * r, g = gamma * r;
  const x = Math.cos(a) * Math.sin(g) + Math.sin(a) * Math.sin(b) * Math.cos(g);
  const y = Math.sin(a) * Math.sin(g) - Math.cos(a) * Math.sin(b) * Math.cos(g);
  if (Math.hypot(x, y) < 0.2) return null; // telefon yere bakıyor
  return ((Math.atan2(-x, -y) / r) + 360) % 360;
}

export function bipAraligi(metre, yaricap) {
  if (metre <= yaricap) return 120;
  const oran = Math.min(1, Math.max(0, (metre - yaricap) / (400 - yaricap)));
  return Math.round(150 + 1650 * Math.sqrt(oran));
}

export const ROZETLER = [
  { ad: "ILK_HAZINE", baslik: "İlk hazine", aciklama: "Bir hazine bul" },
  { ad: "HAZINE_AVCISI", baslik: "Hazine avcısı", aciklama: "5 hazine bul" },
  { ad: "COMERT", baslik: "Cömert", aciklama: "3 hazine bırak" },
  { ad: "SIMSEK", baslik: "Şimşek", aciklama: "Bir hazineyi ekledikten sonra 10 dakika içinde bul" },
  { ad: "GECE_KUSU", baslik: "Gece kuşu", aciklama: "Saat 22.00 ile 05.00 arasında bir hazine bul" },
  { ad: "KASIF", baslik: "Kaşif", aciklama: "Birbirinden en az 500 m uzak iki hazine bul" },
];

/** saat: zaman damgasından yerel saati veren fonksiyon (testte sabitlenir). */
export function istatistik(hazineler, saat = (t) => new Date(t).getHours()) {
  const aranan = hazineler.filter((h) => h.tur === "ARANAN");
  const bulunan = aranan.filter((h) => h.bulunma);
  const birakilan = hazineler.filter((h) => h.tur === "BIRAKILAN").length;
  const sureler = bulunan.map((h) => h.bulunma - h.olusturma);
  const uzak = bulunan.some((a, i) => bulunan.slice(i + 1).some((b) => mesafe(a.enlem, a.boylam, b.enlem, b.boylam) >= 500));
  const rozetler = new Set();
  if (bulunan.length) rozetler.add("ILK_HAZINE");
  if (bulunan.length >= 5) rozetler.add("HAZINE_AVCISI");
  if (birakilan >= 3) rozetler.add("COMERT");
  if (sureler.some((s) => s <= 600000)) rozetler.add("SIMSEK");
  if (bulunan.some((h) => { const s = saat(h.bulunma); return s >= 22 || s < 5; })) rozetler.add("GECE_KUSU");
  if (uzak) rozetler.add("KASIF");
  return {
    bulunan: bulunan.length, aranan: aranan.length, birakilan,
    sunumdaBulunan: bulunan.filter((h) => h.sunum).length,
    enHizli: sureler.length ? Math.min(...sureler) : null, rozetler,
  };
}

export function sureYaz(ms) {
  const sn = Math.floor(ms / 1000);
  if (sn < 60) return `${sn} sn`;
  if (sn < 3600) return `${Math.floor(sn / 60)} dk ${sn % 60} sn`;
  return `${Math.floor(sn / 3600)} sa ${Math.floor((sn % 3600) / 60)} dk`;
}
