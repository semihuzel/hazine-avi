// Hazine sandığının çizimi ve animasyonları (canvas 2D).
// Android tarafında aynı çizim SandikCizici.kt içindedir.

const RENK = {
  tahtaAcik: "#A9692F", tahta: "#8A5426", tahtaKoyu: "#6B3F1D", cizgi: "#3B200C",
  altin: "#E2AE45", altinKoyu: "#A8741C", ic: "#241207", parilti: "255,206,96",
};

const azalt = () => matchMedia("(prefers-reduced-motion: reduce)").matches;
const sinirla = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const aralik = (t, a, b) => sinirla((t - a) / (b - a));
const yumusak = (x) => 1 - Math.pow(1 - x, 3);
const geriTep = (x) => { const c = 1.7; return 1 + (c + 1) * Math.pow(x - 1, 3) + c * Math.pow(x - 1, 2); };
function sekme(x) {
  const n = 7.5625, d = 2.75;
  if (x < 1 / d) return n * x * x;
  if (x < 2 / d) return n * (x -= 1.5 / d) * x + 0.75;
  if (x < 2.5 / d) return n * (x -= 2.25 / d) * x + 0.9375;
  return n * (x -= 2.625 / d) * x + 0.984375;
}

/**
 * Sandığı tabanının ortası (x, y) olacak şekilde çizer.
 * kapak: 0 kapalı, 1 açık. parilti: arkadaki altın ışık. aci: radyan cinsinden eğim.
 */
export function sandikCiz(c, x, y, w, { kapak = 0, parilti = 0, aci = 0, golge = true } = {}) {
  const h = w * 0.5, lh = w * 0.34, cizgi = Math.max(1, w * 0.016);
  c.save();
  c.translate(x, y);
  if (parilti > 0) {
    const g = c.createRadialGradient(0, -h * 0.9, 0, 0, -h * 0.9, w * 1.15);
    g.addColorStop(0, `rgba(${RENK.parilti},${0.6 * parilti})`);
    g.addColorStop(1, `rgba(${RENK.parilti},0)`);
    c.fillStyle = g;
    c.fillRect(-w * 1.2, -h * 0.9 - w * 1.2, w * 2.4, w * 2.4);
  }
  if (golge) {
    c.fillStyle = "rgba(0,0,0,.28)";
    c.beginPath();
    c.ellipse(0, 0, w * 0.56, w * 0.07, 0, 0, Math.PI * 2);
    c.fill();
  }
  c.rotate(aci);
  c.lineWidth = cizgi;
  c.lineJoin = "round";
  c.strokeStyle = RENK.cizgi;

  // İç kısım ve altınlar (kapak açıldıkça görünür)
  const ag = lh * 0.6 * kapak;
  if (kapak > 0) {
    c.fillStyle = RENK.ic;
    c.beginPath();
    c.rect(-w * 0.47, -h - ag, w * 0.94, ag + 2);
    c.fill();
    const ici = c.createRadialGradient(0, -h, 0, 0, -h, w * 0.5);
    ici.addColorStop(0, `rgba(255,224,140,${0.95 * kapak})`);
    ici.addColorStop(1, "rgba(255,190,70,0)");
    c.fillStyle = ici;
    c.beginPath();
    c.ellipse(0, -h - ag * 0.2, w * 0.44, ag * 0.7 + 1, 0, Math.PI, 0);
    c.fill();
  }

  // Gövde
  const govde = c.createLinearGradient(0, -h, 0, 0);
  govde.addColorStop(0, RENK.tahtaAcik);
  govde.addColorStop(1, RENK.tahtaKoyu);
  c.fillStyle = govde;
  c.beginPath();
  c.roundRect(-w / 2, -h, w, h, w * 0.035);
  c.fill();
  c.save();
  c.clip();
  c.strokeStyle = "rgba(40,18,4,.35)";
  for (const k of [0.36, 0.68]) {
    c.beginPath();
    c.moveTo(-w / 2, -h * k);
    c.lineTo(w / 2, -h * k);
    c.stroke();
  }
  bantlar(c, w, -h, 0);
  c.restore();
  c.strokeStyle = RENK.cizgi;
  c.beginPath();
  c.roundRect(-w / 2, -h, w, h, w * 0.035);
  c.stroke();

  // Kapak: arka menteşeden kalkar, açıldıkça alt yüzü görünür
  c.save();
  c.translate(0, -h - ag);
  c.scale(1, 1 - 0.5 * kapak);
  const kapakYolu = new Path2D();
  kapakYolu.moveTo(-w / 2, 0);
  kapakYolu.lineTo(-w / 2, -lh * 0.42);
  kapakYolu.bezierCurveTo(-w / 2, -lh * 1.12, w / 2, -lh * 1.12, w / 2, -lh * 0.42);
  kapakYolu.lineTo(w / 2, 0);
  kapakYolu.closePath();
  const kg = c.createLinearGradient(0, -lh, 0, 0);
  kg.addColorStop(0, RENK.tahtaAcik);
  kg.addColorStop(1, RENK.tahta);
  c.fillStyle = kg;
  c.fill(kapakYolu);
  c.save();
  c.clip(kapakYolu);
  bantlar(c, w, -lh, 0);
  c.fillStyle = RENK.altinKoyu;
  c.fillRect(-w / 2, -lh * 0.12, w, lh * 0.12);
  if (kapak > 0) {
    c.fillStyle = `rgba(36,18,7,${0.55 * kapak})`;
    c.fillRect(-w, -lh * 2, w * 2, lh * 2);
  }
  c.restore();
  c.lineWidth = cizgi / Math.max(0.5, 1 - 0.5 * kapak);
  c.stroke(kapakYolu);
  c.restore();

  // Kilit (kapak kapalıyken)
  if (kapak < 0.5) {
    c.globalAlpha = 1 - kapak * 2;
    const ky = -h - w * 0.03;
    c.fillStyle = RENK.altin;
    c.beginPath();
    c.roundRect(-w * 0.075, ky, w * 0.15, w * 0.17, w * 0.025);
    c.fill();
    c.stroke();
    c.fillStyle = RENK.ic;
    c.beginPath();
    c.arc(0, ky + w * 0.065, w * 0.022, 0, Math.PI * 2);
    c.moveTo(-w * 0.014, ky + w * 0.07);
    c.lineTo(w * 0.014, ky + w * 0.07);
    c.lineTo(0, ky + w * 0.125);
    c.fill();
    c.globalAlpha = 1;
  }
  c.restore();
}

function bantlar(c, w, ust, alt) {
  const g = c.createLinearGradient(-w / 2, 0, w / 2, 0);
  g.addColorStop(0, RENK.altinKoyu);
  g.addColorStop(0.5, RENK.altin);
  g.addColorStop(1, RENK.altinKoyu);
  c.fillStyle = g;
  for (const x of [-0.36, 0.28]) c.fillRect(w * x, ust, w * 0.08, alt - ust);
}

function parca(c, p, w) {
  c.save();
  c.translate(p.x, p.y);
  c.rotate(p.don);
  c.globalAlpha = p.saydam;
  if (p.tur === "para") {
    const r = w * 0.055;
    c.scale(Math.abs(Math.cos(p.don * 2)) * 0.8 + 0.2, 1);
    c.fillStyle = RENK.altinKoyu;
    c.beginPath();
    c.arc(0, 0, r, 0, Math.PI * 2);
    c.fill();
    c.fillStyle = RENK.altin;
    c.beginPath();
    c.arc(0, 0, r * 0.75, 0, Math.PI * 2);
    c.fill();
  } else if (p.tur === "yildiz") {
    const r = w * 0.05;
    c.fillStyle = "#FFF3C4";
    c.beginPath();
    for (let i = 0; i < 8; i++) {
      const a = (i * Math.PI) / 4, rr = i % 2 ? r * 0.3 : r;
      c.lineTo(Math.cos(a) * rr, Math.sin(a) * rr);
    }
    c.fill();
  } else {
    c.fillStyle = p.renk;
    c.beginPath();
    c.arc(0, 0, p.r, 0, Math.PI * 2);
    c.fill();
  }
  c.restore();
}

function isinlar(c, x, y, r, aci, guc) {
  c.save();
  c.translate(x, y);
  c.rotate(aci);
  c.fillStyle = `rgba(${RENK.parilti},${0.22 * guc})`;
  for (let i = 0; i < 12; i++) {
    c.rotate(Math.PI / 6);
    c.beginPath();
    c.moveTo(0, 0);
    c.lineTo(r, -r * 0.13);
    c.lineTo(r, r * 0.13);
    c.fill();
  }
  c.restore();
}

/** Ekranı kaplayan bir tuval açar, her karede ciz(c, t, W, H) çağırır, süre bitince kapanır. */
function oynat(sure, ciz) {
  return new Promise((bitti) => {
    const tuval = document.createElement("canvas");
    tuval.className = "animasyonTuval";
    tuval.setAttribute("aria-hidden", "true");
    const yazi = document.createElement("p");
    yazi.className = "animasyonYazi";
    yazi.setAttribute("role", "status");
    document.body.append(tuval, yazi);
    const oran = Math.min(devicePixelRatio || 1, 2);
    const W = innerWidth, H = innerHeight;
    tuval.width = W * oran;
    tuval.height = H * oran;
    const c = tuval.getContext("2d");
    c.scale(oran, oran);
    const kisa = azalt();
    const toplam = kisa ? 900 : sure;
    const bas = performance.now();
    let bitis = false;
    const kapat = () => {
      if (bitis) return;
      bitis = true;
      tuval.remove();
      yazi.remove();
      bitti();
    };
    tuval.addEventListener("click", kapat);
    function kare(simdi) {
      if (bitis) return;
      const t = kisa ? 1 : Math.min(1, (simdi - bas) / toplam);
      const son = kisa ? Math.min(1, (simdi - bas) / toplam) : t;
      c.clearRect(0, 0, W, H);
      const metin = ciz(c, t, W, H);
      if (metin != null && yazi.textContent !== metin) yazi.textContent = metin;
      const solma = aralik(son, 0.86, 1);
      tuval.style.opacity = yazi.style.opacity = String(1 - solma);
      if (son >= 1) kapat();
      else requestAnimationFrame(kare);
    }
    requestAnimationFrame(kare);
  });
}

function parcaciklar(adet, tur, rastgele = Math.random) {
  return Array.from({ length: adet }, (_, i) => {
    const a = -Math.PI / 2 + (rastgele() - 0.5) * 2.2;
    const hiz = 0.55 + rastgele() * 0.9;
    return {
      tur: typeof tur === "function" ? tur(i) : tur, vx: Math.cos(a) * hiz, vy: Math.sin(a) * hiz,
      don0: rastgele() * 6, donHiz: (rastgele() - 0.5) * 14, gecikme: rastgele() * 0.08,
      renk: ["#6B4A2A", "#8A6A44", "#4E331B"][i % 3], r: 2 + rastgele() * 4,
    };
  });
}

/** Hazine bulununca: sandık düşer, sallanır, kapağı açılır, altınlar saçılır. */
export function acilisOynat() {
  const pts = parcaciklar(34, (i) => (i % 3 ? "para" : "yildiz"));
  return oynat(2900, (c, t, W, H) => {
    const w = Math.min(W * 0.62, 300), cx = W / 2, zemin = H * 0.6;
    c.fillStyle = `rgba(10,14,12,${0.82 * yumusak(aralik(t, 0, 0.12))})`;
    c.fillRect(0, 0, W, H);
    const dus = sekme(aralik(t, 0, 0.2));
    const y = zemin - (1 - dus) * (zemin + w);
    const salla = aralik(t, 0.2, 0.42);
    const aci = salla > 0 && salla < 1 ? Math.sin(salla * Math.PI * 6) * 0.09 * (1 - salla * 0.5) : 0;
    const ac = geriTep(aralik(t, 0.42, 0.56));
    const isik = aralik(t, 0.42, 0.6);
    if (isik > 0) isinlar(c, cx, zemin - w * 0.5, Math.max(W, H), t * 2.2, isik);
    sandikCiz(c, cx, y, w, { kapak: sinirla(ac, 0, 1.08), parilti: 0.3 * salla + 0.7 * isik, aci });
    const p = aralik(t, 0.44, 1);
    if (p > 0) {
      for (const q of pts) {
        const s = Math.max(0, p - q.gecikme) * 2.9;
        const x = cx + q.vx * s * w * 0.95;
        const yy = zemin - w * 0.55 + q.vy * s * w * 1.25 + s * s * w * 0.42;
        parca(c, { ...q, x, y: yy, don: q.don0 + q.donHiz * s * 0.2, saydam: 1 - aralik(p, 0.7, 1) }, w);
      }
    }
    return t > 0.5 ? "Hazineyi buldun!" : "";
  });
}

/** Hazine bırakılınca: açık sandığa mesaj girer, kapak kapanır, sandık toprağa gömülür. */
export function gommeOynat() {
  const toprak = parcaciklar(26, "toprak");
  return oynat(2600, (c, t, W, H) => {
    const w = Math.min(W * 0.58, 280), cx = W / 2, zemin = H * 0.6;
    c.fillStyle = `rgba(10,14,12,${0.92 * yumusak(aralik(t, 0, 0.1))})`;
    c.fillRect(0, 0, W, H);
    // Toprak
    c.fillStyle = "#4A2F1A";
    c.fillRect(0, zemin, W, H - zemin);
    c.fillStyle = "#5E3D22";
    c.beginPath();
    c.ellipse(cx, zemin, w * 0.75, w * 0.1, 0, 0, Math.PI * 2);
    c.fill();

    const gir = geriTep(aralik(t, 0, 0.16));
    const not = aralik(t, 0.14, 0.36);
    const kapan = yumusak(aralik(t, 0.36, 0.48));
    const bat = aralik(t, 0.52, 0.8);
    const y = zemin + bat * bat * w * 1.0;
    c.save();
    c.beginPath();
    c.rect(0, 0, W, zemin + w * 0.02);
    c.clip();
    c.save();
    c.translate(cx, y);
    c.scale(gir, gir);
    sandikCiz(c, 0, 0, w, { kapak: 1 - kapan, parilti: 0.5 * (1 - bat), golge: bat < 0.05 });
    c.restore();
    c.restore();
    // Mesaj kâğıdı sandığa uçar
    if (not > 0 && not < 1) {
      const nx = cx + (1 - not) * w * 0.9, ny = zemin - w * 0.7 - Math.sin(not * Math.PI) * w * 0.45 + not * w * 0.2;
      c.save();
      c.translate(nx, ny);
      c.rotate((1 - not) * 1.2);
      c.scale(1 - not * 0.6, 1 - not * 0.6);
      c.fillStyle = "#F4E6C4";
      c.strokeStyle = "#8A6A44";
      c.lineWidth = 2;
      c.beginPath();
      c.roundRect(-w * 0.13, -w * 0.08, w * 0.26, w * 0.16, w * 0.02);
      c.fill();
      c.stroke();
      c.fillStyle = "#C0392B";
      c.beginPath();
      c.arc(0, 0, w * 0.028, 0, Math.PI * 2);
      c.fill();
      c.restore();
    }
    // Toprak saçılır
    const p = aralik(t, 0.5, 0.85);
    if (p > 0 && p < 1) {
      for (const q of toprak) {
        const s = Math.max(0, p - q.gecikme) * 2.2;
        parca(c, {
          ...q, x: cx + q.vx * s * w * 0.8, y: zemin + q.vy * s * w * 0.8 + s * s * w * 0.6,
          don: 0, saydam: 1 - p,
        }, w);
      }
    }
    // Tümsek ve çarpı işareti
    const isaret = yumusak(aralik(t, 0.78, 0.9));
    if (isaret > 0) {
      c.fillStyle = "#6E4A2A";
      c.beginPath();
      c.ellipse(cx, zemin, w * 0.42 * isaret, w * 0.12 * isaret, 0, Math.PI, 0);
      c.fill();
      c.strokeStyle = "#C0392B";
      c.lineCap = "round";
      c.lineWidth = w * 0.045;
      const r = w * 0.13 * isaret, my = zemin - w * 0.05;
      c.beginPath();
      c.moveTo(cx - r, my - r * 0.45);
      c.lineTo(cx + r, my + r * 0.45);
      c.moveTo(cx + r, my - r * 0.45);
      c.lineTo(cx - r, my + r * 0.45);
      c.stroke();
    }
    return t > 0.76 ? "Hazine gömüldü" : "";
  });
}

/** Kamera görünümündeki sandık. Yön farkına göre yatay konum, mesafeye göre boyut. */
export function arCiz(c, W, H, { yonFarki, mesafe, yaricap, sicaklik, zaman }) {
  c.clearRect(0, 0, W, H);
  if (mesafe == null) return null;
  const gorus = 25; // ekranın yarısı ~25 derece
  const f = 1 - Math.min(mesafe, 400) / 400;
  const icinde = mesafe <= yaricap;
  const w = W * (icinde ? 0.62 : 0.14 + 0.42 * f * f);
  const parilti = { SOGUK: 0, ILIK: 0.2, SICAK: 0.45, COK_SICAK: 0.7, BULDUN: 0.85 + 0.15 * Math.sin(zaman * 6) }[sicaklik] ?? 0;
  if (yonFarki == null || Math.abs(yonFarki) <= gorus + 8) {
    const x = W / 2 + ((yonFarki ?? 0) / gorus) * (W / 2);
    const y = H * 0.66 + Math.sin(zaman * 2.4) * w * 0.05;
    const aci = icinde ? Math.sin(zaman * 9) * 0.04 : 0;
    sandikCiz(c, x, y, w, { parilti, aci });
    return { x, y, w };
  }
  // Görüş dışında: kenarda yön oku
  const sag = yonFarki > 0, x = sag ? W - 36 : 36, y = H * 0.62;
  c.save();
  c.translate(x, y + Math.sin(zaman * 5) * 4);
  c.fillStyle = "rgba(0,0,0,.45)";
  c.beginPath();
  c.arc(0, 0, 28, 0, Math.PI * 2);
  c.fill();
  c.fillStyle = "#FFFFFF";
  c.beginPath();
  const s = sag ? 1 : -1;
  c.moveTo(s * 12, 0);
  c.lineTo(-s * 7, -12);
  c.lineTo(-s * 7, 12);
  c.fill();
  c.restore();
  return null;
}
