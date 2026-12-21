import * as H from "./hazine.js";
import { acilisOynat, gommeOynat, arCiz } from "./sandik.js";

const ANAHTAR = "hazine-avi";
const SITE = location.origin + location.pathname;
const $ = (id) => document.getElementById(id);

// --- Kayıt (yalnızca bu tarayıcı) ---
let hazineler = [];
try { hazineler = JSON.parse(localStorage.getItem(ANAHTAR)) || []; } catch { /* bellekte tut */ }
const kaydet = () => { try { localStorage.setItem(ANAHTAR, JSON.stringify(hazineler)); } catch { /* bellekte kalır */ } };

const tarihYaz = (t) => new Date(t).toLocaleString("tr-TR", { day: "numeric", month: "long", hour: "2-digit", minute: "2-digit" });
const linkOlustur = (h) => `${SITE}#${H.kodOlustur(h)}`;
const titret = (...d) => navigator.vibrate?.(d);

// --- Ekranlar ---
let aktif = null;     // açık ekranın temizlik fonksiyonu
let sekme = "ARANAN";

function ekran(ad, temizlik = null) {
  aktif?.();
  aktif = temizlik;
  for (const id of ["ana", "birak", "paylas", "ara", "istatistik", "harita"]) $(id).hidden = id !== ad;
  scrollTo(0, 0);
}
document.querySelectorAll("[data-geri]").forEach((b) => (b.onclick = anaGoster));

function anaGoster() {
  ekran("ana");
  const aranan = hazineler.filter((h) => h.tur === "ARANAN");
  const birakilan = hazineler.filter((h) => h.tur === "BIRAKILAN");
  $("sekmeAranan").textContent = `Aradıklarım (${aranan.length})`;
  $("sekmeBirakilan").textContent = `Bıraktıklarım (${birakilan.length})`;
  $("sekmeAranan").setAttribute("aria-selected", sekme === "ARANAN");
  $("sekmeBirakilan").setAttribute("aria-selected", sekme === "BIRAKILAN");
  const liste = (sekme === "ARANAN" ? aranan : birakilan)
    .sort((a, b) => (!!a.bulunma - !!b.bulunma) || b.olusturma - a.olusturma);
  $("bos").textContent = liste.length ? "" : sekme === "ARANAN"
    ? "Henüz aradığın hazine yok. Bir arkadaşının QR kodunu okut ya da kodunu yapıştır."
    : "Henüz hazine bırakmadın. Kampüste bir yer seç ve ilkini bırak.";
  $("liste").replaceChildren(...liste.map((h) => {
    const li = document.createElement("li"), b = document.createElement("button");
    const sol = document.createElement("span"), ad = document.createElement("b");
    const bilgi = document.createElement("small"), etiket = document.createElement("strong");
    ad.textContent = h.ipucu;
    if (h.tur === "BIRAKILAN") {
      bilgi.textContent = `Bırakıldı · ${tarihYaz(h.olusturma)}`;
      etiket.textContent = `${h.yaricap} m`;
      etiket.style.color = "var(--soluk)";
    } else if (h.bulunma) {
      bilgi.textContent = `Bulundu · ${tarihYaz(h.bulunma)}${h.sunum ? " · sunum modu" : ""}`;
      etiket.textContent = "Bulundu";
      etiket.style.color = "#1F7A55";
    } else {
      bilgi.textContent = `Eklendi · ${tarihYaz(h.olusturma)}`;
      etiket.textContent = "Aranıyor";
      etiket.style.color = "#A86B0C";
    }
    sol.append(ad, bilgi);
    b.append(sol, etiket);
    b.onclick = () => (h.tur === "ARANAN" ? araGoster(h) : paylasGoster(h));
    li.append(b);
    return li;
  }));
}
$("sekmeAranan").onclick = () => { sekme = "ARANAN"; anaGoster(); };
$("sekmeBirakilan").onclick = () => { sekme = "BIRAKILAN"; anaGoster(); };

// --- İstatistik ve rozetler ---
$("istatistikAc").onclick = () => {
  ekran("istatistik");
  const i = H.istatistik(hazineler);
  $("sBulunan").textContent = `${i.bulunan}/${i.aranan}`;
  $("sBirakilan").textContent = i.birakilan;
  $("sHizli").textContent = i.enHizli == null ? "–" : H.sureYaz(i.enHizli);
  $("sSunum").textContent = i.sunumdaBulunan ? `${i.sunumdaBulunan} hazine sunum modunda bulundu.` : "";
  $("rozetBaslik").textContent = `Rozetler (${i.rozetler.size}/${H.ROZETLER.length})`;
  const sirali = [...H.ROZETLER].sort((a, b) => i.rozetler.has(b.ad) - i.rozetler.has(a.ad));
  $("rozetListe").replaceChildren(...sirali.map((r) => {
    const li = document.createElement("li"), var_ = i.rozetler.has(r.ad);
    li.className = var_ ? "kazanildi" : "";
    li.innerHTML = '<span class="rozetIsaret" aria-hidden="true"></span><span class="rozetMetin"><b></b><small></small></span><span class="rozetDurum"></span>';
    li.querySelector(".rozetIsaret").textContent = r.baslik[0];
    li.querySelector("b").textContent = r.baslik;
    li.querySelector("small").textContent = r.aciklama;
    li.querySelector(".rozetDurum").textContent = var_ ? "Kazanıldı" : "Kilitli";
    return li;
  }));
};

// --- Harita (bulunmamış hazineler gösterilmez) ---
$("haritaAc").onclick = () => {
  const gosterilecek = hazineler.filter((h) => h.tur === "BIRAKILAN" || h.bulunma);
  const birakilan = gosterilecek.filter((h) => h.tur === "BIRAKILAN").length;
  $("haritaBilgi").textContent = gosterilecek.length
    ? `${birakilan} bırakılan · ${gosterilecek.length - birakilan} bulunan. Bulunmamış hazineler oyunu bozmasın diye gösterilmez.`
    : "Haritada henüz bir şey yok. Hazine bırakınca ya da bulunca burada görünür.";
  let harita = null;
  ekran("harita", () => harita?.remove());
  harita = L.map("haritaAlan", { zoomControl: true });
  L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
    maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  }).addTo(harita);
  const noktalar = gosterilecek.map((h) => {
    const birak = h.tur === "BIRAKILAN";
    const isaret = L.circleMarker([h.enlem, h.boylam], {
      radius: 10, weight: 3, color: "#fff", fillOpacity: 1, fillColor: birak ? "#1F5C4A" : "#C98A1E",
    }).addTo(harita);
    const p = document.createElement("div"), b = document.createElement("b"), s = document.createElement("div");
    b.textContent = h.ipucu;
    s.textContent = birak ? `Bırakıldı · ${tarihYaz(h.olusturma)}` : `Bulundu · ${tarihYaz(h.bulunma)}`;
    p.append(b, s);
    isaret.bindPopup(p);
    return [h.enlem, h.boylam];
  });
  if (noktalar.length > 1) harita.fitBounds(noktalar, { padding: [40, 40], maxZoom: 18 });
  else harita.setView(noktalar[0] || [41.6366, 32.3375], noktalar.length ? 17 : 15);
};

// --- Geiger sesi ---
let sesBaglami = null;
function bip() {
  if (!sesBaglami || sesBaglami.state !== "running") return;
  const t = sesBaglami.currentTime, o = sesBaglami.createOscillator(), g = sesBaglami.createGain();
  o.type = "square";
  o.frequency.value = 1500;
  g.gain.setValueAtTime(0.0001, t);
  g.gain.exponentialRampToValueAtTime(0.2, t + 0.005);
  g.gain.exponentialRampToValueAtTime(0.0001, t + 0.06);
  o.connect(g).connect(sesBaglami.destination);
  o.start(t);
  o.stop(t + 0.07);
}

function melodi(notalar) {
  if (!sesBaglami || sesBaglami.state !== "running") return;
  notalar.forEach((f, i) => {
    const t = sesBaglami.currentTime + i * 0.12, o = sesBaglami.createOscillator(), g = sesBaglami.createGain();
    o.type = "triangle";
    o.frequency.value = f;
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(0.25, t + 0.01);
    g.gain.exponentialRampToValueAtTime(0.0001, t + 0.35);
    o.connect(g).connect(sesBaglami.destination);
    o.start(t);
    o.stop(t + 0.4);
  });
}
// Bırakma ekranındaki ilk dokunuş sesi açar (gömme melodisi için).
$("birakAc").addEventListener("click", () => { try { sesBaglami ??= new AudioContext(); sesBaglami.resume(); } catch { /* ses yok */ } });

// --- Konum ---
const KONUM_HATALARI = {
  1: "Konum izni verilmedi. Tarayıcı ayarından izin ver.",
  2: "Konum bulunamadı. Açık alana çık.",
  3: "Konum gecikti, aranıyor…",
};
function konumIzle(geldi, hata) {
  if (!navigator.geolocation) { hata("Bu tarayıcı konum desteklemiyor."); return () => {}; }
  const id = navigator.geolocation.watchPosition(
    (p) => geldi(p.coords),
    (e) => hata(KONUM_HATALARI[e.code] || "Konum alınamadı."),
    { enableHighAccuracy: true, maximumAge: 2000, timeout: 20000 }
  );
  return () => navigator.geolocation.clearWatch(id);
}

// --- Bırakma ---
$("birakAc").onclick = () => {
  let konum = null;
  $("birakForm").reset();
  $("ipucuHata").textContent = "";
  $("birakButon").disabled = true;
  const durum = $("konumDurumu");
  durum.textContent = "Konum aranıyor";
  durum.style.color = "";
  const durdur = konumIzle((k) => {
    konum = k;
    const d = Math.round(k.accuracy), iyi = d <= 25;
    durum.textContent = iyi ? `Konum hazır · ±${d} m` : `Konum zayıf · ±${d} m. Açık alanda biraz bekle.`;
    durum.style.color = iyi ? "#1F7A55" : "#B5531A";
    $("birakButon").disabled = false;
  }, (m) => { durum.textContent = m; durum.style.color = "var(--kirmizi)"; });
  ekran("birak", durdur);

  $("birakForm").onsubmit = (e) => {
    e.preventDefault();
    const ipucu = $("ipucu").value.trim();
    if (!ipucu) { $("ipucuHata").textContent = "Arkadaşın için bir ipucu yaz"; $("ipucu").focus(); return; }
    if (!konum) return;
    const h = {
      kod: H.yeniKimlik(), tur: "BIRAKILAN", ipucu, mesaj: $("mesaj").value.trim(),
      enlem: konum.latitude, boylam: konum.longitude,
      yaricap: Number(new FormData($("birakForm")).get("yaricap")),
      olusturma: Date.now(), bulunma: null, sunum: false,
    };
    hazineler.push(h);
    kaydet();
    $("birakButon").disabled = true;
    melodi([523, 392, 262]);
    gommeOynat().then(() => paylasGoster(h));
  };
};
$("ipucu").oninput = () => ($("ipucuHata").textContent = "");

// --- Paylaşma ---
function paylasGoster(h) {
  ekran("paylas");
  const link = linkOlustur(h);
  const qr = qrcode(0, "M");
  qr.addData(link);
  qr.make();
  $("qr").innerHTML = qr.createSvgTag({ cellSize: 4, margin: 2, scalable: true });
  $("paylasIpucu").textContent = h.ipucu;
  $("paylasMesaj").textContent = h.mesaj || "Gizli mesaj bırakılmamış.";
  $("paylasBilgi").textContent = `${tarihYaz(h.olusturma)} · ${h.yaricap} m yaklaşınca açılır`;
  $("kopyalandi").textContent = "";
  $("paylasButon").onclick = async () => {
    const metin = `Kampüse senin için bir hazine bıraktım.\nİpucu: ${h.ipucu}\n\nAçmak için: ${link}`;
    try {
      if (navigator.share) await navigator.share({ title: "Hazine Avı", text: metin });
      else { await navigator.clipboard.writeText(metin); $("kopyalandi").textContent = "Link kopyalandı"; }
    } catch { /* paylaşım iptal edildi */ }
  };
  const sil = $("silButon");
  sil.textContent = "Hazineyi sil";
  delete sil.dataset.onay;
  sil.onclick = () => {
    if (!sil.dataset.onay) { sil.dataset.onay = "1"; sil.textContent = "Emin misin? Silmek için tekrar bas"; return; }
    hazineler = hazineler.filter((x) => x !== h);
    kaydet();
    anaGoster();
  };
}

// --- Kod ekleme ---
const dialog = $("kodDialog");
let tarayiciDurdur = null;
$("kodEkleAc").onclick = () => {
  $("kodMetin").value = "";
  $("kodHata").textContent = "";
  $("kodSecim").hidden = false;
  $("tarayici").hidden = true;
  dialog.showModal();
};
function dialogKapat() {
  tarayiciDurdur?.();
  tarayiciDurdur = null;
  if (dialog.open) dialog.close();
}
$("dialogKapat").onclick = dialogKapat;
dialog.addEventListener("close", () => { tarayiciDurdur?.(); tarayiciDurdur = null; });
$("kodEkle").onclick = () => koduEkle($("kodMetin").value);
$("kodMetin").oninput = () => ($("kodHata").textContent = "");

function koduEkle(metin) {
  const h = H.kodCoz(metin);
  if (!h) { $("kodHata").textContent = "Kod okunamadı. Eksik ya da bozuk kopyalanmış olabilir."; return false; }
  dialogKapat();
  const var_ = hazineler.find((x) => x.kod === h.kod);
  if (var_?.tur === "BIRAKILAN") { paylasGoster(var_); return true; }
  if (var_) { araGoster(var_); return true; }
  hazineler.push(h);
  kaydet();
  sekme = "ARANAN";
  araGoster(h);
  return true;
}

$("ornekEkle").onclick = () => {
  const h = {
    kod: "ornek-" + H.yeniKimlik(), tur: "ARANAN", ipucu: "Örnek: Kütüphane girişindeki çınar",
    mesaj: "Tebrikler, ilk hazineni buldun! Sıradaki hazineyi sen bırak.",
    enlem: 41.6366, boylam: 32.3375, yaricap: 30, olusturma: Date.now(), bulunma: null, sunum: false,
  };
  hazineler.push(h);
  kaydet();
  dialogKapat();
  sekme = "ARANAN";
  araGoster(h);
};

$("qrOkut").onclick = async () => {
  const video = $("kamera");
  try {
    const akis = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" }, audio: false });
    video.srcObject = akis;
    await video.play();
    $("kodSecim").hidden = true;
    $("tarayici").hidden = false;
    const tuval = document.createElement("canvas"), c = tuval.getContext("2d", { willReadFrequently: true });
    const sayac = setInterval(() => {
      if (!video.videoWidth) return;
      tuval.width = video.videoWidth;
      tuval.height = video.videoHeight;
      c.drawImage(video, 0, 0);
      const sonuc = jsQR(c.getImageData(0, 0, tuval.width, tuval.height).data, tuval.width, tuval.height);
      if (sonuc && H.kodBul(sonuc.data)) koduEkle(sonuc.data);
    }, 250);
    tarayiciDurdur = () => { clearInterval(sayac); akis.getTracks().forEach((t) => t.stop()); video.srcObject = null; };
  } catch {
    $("kodHata").textContent = "Kamera açılamadı. Kodu yapıştırmayı dene.";
  }
};

// --- Radar ---
function araGoster(h) {
  let hedefYon = null, cihazYonu = null, okAci = 0, son = null, sunum = false, adim = 0, sunumSayac = 0;
  let sonMesafe = null, sesAcik = true, bipSayac = 0;
  let kameraYonu = null, sonAd = null, arAkis = null, arKare = 0, arSandik = null;
  // Tarayıcılar sesi ancak bir dokunuştan sonra açar; link ile gelindiyse düğmeye basılır.
  try { sesBaglami ??= new AudioContext(); sesBaglami.resume(); } catch { /* ses yok */ }
  const sesYazisi = () => ($("sesButon").textContent = !sesAcik ? "Ses: kapalı"
    : sesBaglami?.state === "running" ? "Ses: açık" : "Sesi aç");
  sesYazisi();
  $("sesButon").onclick = async () => {
    if (sesBaglami && sesBaglami.state !== "running") { await sesBaglami.resume(); sesAcik = true; }
    else sesAcik = !sesAcik;
    sesYazisi();
  };
  setTimeout(sesYazisi, 300);
  function bipDongusu() {
    if (sonMesafe != null && sesAcik && !h.bulunma) bip();
    bipSayac = setTimeout(bipDongusu, sonMesafe == null || h.bulunma ? 500 : H.bipAraligi(sonMesafe, h.yaricap));
  }
  bipDongusu();
  const ok = $("ok");
  $("araIpucu").textContent = h.ipucu;
  $("mesafe").textContent = "–";
  $("durum").textContent = "Konum aranıyor";
  $("dogruluk").textContent = "";
  $("acButon").hidden = true;
  $("odul").hidden = true;
  $("sunumBant").hidden = true;
  $("sunumButon").textContent = "Sunum modu";
  renk(H.SICAKLIK.SOGUK.renk);
  if (h.bulunma) odulGoster(h, false);

  function renk(r) {
    $("ara").style.backgroundColor = r;
    document.body.style.setProperty("--radar", r);
    document.querySelector('meta[name="theme-color"]').content = r;
  }

  function okuDondur() {
    if (hedefYon == null) return;
    const hedefAci = cihazYonu == null ? hedefYon : hedefYon - cihazYonu;
    okAci += H.aciFarki(hedefAci, okAci);
    ok.style.transform = `rotate(${okAci}deg)`;
  }

  function konumGeldi(k) {
    const m = H.mesafe(k.latitude, k.longitude, h.enlem, h.boylam);
    const s = H.sicaklik(m, h.yaricap);
    hedefYon = H.yon(k.latitude, k.longitude, h.enlem, h.boylam);
    sonMesafe = m;
    $("mesafe").textContent = H.mesafeYaz(m);
    $("durum").textContent = s.etiket;
    $("dogruluk").textContent = sunum ? "Simüle edilen konum"
      : `Konum doğruluğu ±${Math.round(k.accuracy)} m${cihazYonu == null ? " · ok kuzeye göre" : ""}`;
    $("acButon").hidden = !(s === H.SICAKLIK.BULDUN && !h.bulunma);
    sonAd = Object.keys(H.SICAKLIK).find((a) => H.SICAKLIK[a] === s);
    if (s !== son) {
      if (son && s.sira > son.sira) titret(60, 80, 60);
      son = s;
      renk(s.renk);
    }
    okuDondur();
  }

  // Pusula: Android Chrome mutlak yön verir, iPhone izin ister.
  function yonGeldi(e) {
    const yonDeger = e.webkitCompassHeading ?? (e.absolute && e.alpha != null ? 360 - e.alpha : null);
    if (yonDeger == null) return;
    // Kamera görünümü için: telefonun arkasının (kameranın) baktığı yön.
    kameraYonu = e.webkitCompassHeading ?? H.kameraYonu(e.alpha, e.beta, e.gamma);
    cihazYonu = yonDeger;
    okuDondur();
  }
  const olay = "ondeviceorientationabsolute" in window ? "deviceorientationabsolute" : "deviceorientation";
  const pusulaAc = () => addEventListener(olay, yonGeldi);
  // iPhone yön verisini ancak dokunuşla verilen izinle gönderir: veri gelmezse düğme çıkar.
  pusulaAc();
  $("pusulaButon").hidden = true;
  const pusulaBekle = setTimeout(() => {
    if (cihazYonu == null && typeof DeviceOrientationEvent?.requestPermission === "function") $("pusulaButon").hidden = false;
  }, 1500);
  $("pusulaButon").onclick = async () => {
    try { if ((await DeviceOrientationEvent.requestPermission()) === "granted") $("pusulaButon").hidden = true; } catch { /* izin verilmedi */ }
  };

  const konumDurdur = konumIzle((k) => { if (!sunum) konumGeldi(k); }, (mesaj) => { if (!sunum) $("durum").textContent = mesaj; });

  // Sınıfta GPS zayıf: hazineye 320 m'den yürüyormuş gibi yaklaş.
  function sunumAdimi() {
    const kalan = Math.max(320 * (1 - adim / 20), h.yaricap * 0.4);
    const [enlem, boylam] = H.hedef(h.enlem, h.boylam, 200, kalan);
    konumGeldi({ latitude: enlem, longitude: boylam, accuracy: 5 });
    if (adim++ >= 20) clearInterval(sunumSayac);
  }
  $("sunumButon").onclick = () => {
    sunum = !sunum;
    clearInterval(sunumSayac);
    son = null;
    $("sunumBant").hidden = !sunum;
    $("sunumButon").textContent = sunum ? "Sunum modunu kapat" : "Sunum modu";
    if (sunum) { adim = 0; sunumAdimi(); sunumSayac = setInterval(sunumAdimi, 1200); }
    else { sonMesafe = null; $("mesafe").textContent = "–"; $("durum").textContent = "Konum aranıyor"; }
  };

  $("acButon").onclick = async () => {
    if (h.bulunma) return;
    const once = H.istatistik(hazineler).rozetler;
    h.bulunma = Date.now();
    h.sunum = sunum;
    kaydet();
    $("acButon").hidden = true;
    titret(120, 80, 120, 80, 400);
    melodi([523, 659, 784, 1047]);
    await acilisOynat();
    odulGoster(h, true);
    const yeni = H.ROZETLER.filter((r) => H.istatistik(hazineler).rozetler.has(r.ad) && !once.has(r.ad));
    $("odulRozet").textContent = yeni.length ? `Yeni rozet: ${yeni.map((r) => r.baslik).join(", ")}` : "";
  };

  // --- Kamerada sandık ---
  const tuval = $("arTuval");
  function arDongu(simdi) {
    const oran = Math.min(devicePixelRatio || 1, 2), W = tuval.clientWidth, Y = tuval.clientHeight;
    if (tuval.width !== Math.round(W * oran)) { tuval.width = Math.round(W * oran); tuval.height = Math.round(Y * oran); }
    const c = tuval.getContext("2d");
    c.setTransform(oran, 0, 0, oran, 0, 0);
    const yonFarki = hedefYon == null || kameraYonu == null ? null : H.aciFarki(hedefYon, kameraYonu);
    arSandik = h.bulunma ? null
      : arCiz(c, W, Y, { yonFarki, mesafe: sonMesafe, yaricap: h.yaricap, sicaklik: sonAd, zaman: simdi / 1000 });
    if (h.bulunma) c.clearRect(0, 0, W, Y);
    arKare = requestAnimationFrame(arDongu);
  }
  function arKapat() {
    cancelAnimationFrame(arKare);
    arAkis?.getTracks().forEach((t) => t.stop());
    arAkis = null;
    $("arKatman").hidden = true;
    $("ara").classList.remove("ar");
    $("kameraButon").textContent = "Kamerada ara";
  }
  $("kameraButon").textContent = "Kamerada ara";
  $("kameraButon").onclick = async () => {
    if (arAkis) { arKapat(); return; }
    try {
      arAkis = await navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: "environment" } }, audio: false });
    } catch {
      $("dogruluk").textContent = "Kamera açılamadı. Tarayıcıya kamera izni ver.";
      return;
    }
    $("arVideo").srcObject = arAkis;
    $("arKatman").hidden = false;
    $("ara").classList.add("ar");
    $("kameraButon").textContent = "Kamerayı kapat";
    if (kameraYonu == null) $("dogruluk").textContent = "Pusula yok: sandık ortada gösterilir";
    arKare = requestAnimationFrame(arDongu);
  };
  tuval.onclick = (e) => {
    if (!arSandik || sonAd !== "BULDUN" || h.bulunma) return;
    const r = tuval.getBoundingClientRect(), x = e.clientX - r.left, y = e.clientY - r.top;
    if (Math.abs(x - arSandik.x) < arSandik.w * 0.6 && y > arSandik.y - arSandik.w * 0.9 && y < arSandik.y + 10) $("acButon").click();
  };

  ekran("ara", () => {
    konumDurdur();
    clearInterval(sunumSayac);
    clearTimeout(pusulaBekle);
    clearTimeout(bipSayac);
    arKapat();
    removeEventListener(olay, yonGeldi);
    document.querySelector('meta[name="theme-color"]').content = "#14402F";
    document.body.style.removeProperty("--radar");
  });
}

function odulGoster(h, animasyon) {
  $("odulRozet").textContent = "";
  $("odulMesaj").textContent = h.mesaj || "Gizli mesaj bırakılmamış.";
  $("odulZaman").textContent = `Bulundu · ${tarihYaz(h.bulunma)}${h.sunum ? " · sunum modu" : ""}`;
  const o = $("odul");
  o.hidden = true;
  if (animasyon) void o.offsetWidth;
  o.hidden = false;
}

// QR ile gelen link: https://…/hazine-avi/#HAZINE1....
function linkKontrol() {
  const gelen = H.kodBul(decodeURIComponent(location.hash));
  if (location.hash) history.replaceState(null, "", SITE);
  if (gelen) koduEkle(gelen);
}
addEventListener("hashchange", linkKontrol);
anaGoster();
linkKontrol();
