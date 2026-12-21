package com.hazineavi.konum

import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** Hazineye ne kadar yakınsın? */
enum class Sicaklik(val etiket: String) {
    SOGUK("Soğuk"),
    ILIK("Ilık"),
    SICAK("Sıcak"),
    COK_SICAK("Çok sıcak!"),
    BULDUN("Buldun!")
}

/**
 * Konum hesapları. Android sınıfı kullanmaz, bu yüzden telefonsuz test edilebilir.
 * Dünya küre kabul edilir; birkaç kilometrelik kampüs ölçeğinde hata santimetre düzeyindedir.
 */
object Konum {

    private const val DUNYA_YARICAPI = 6_371_000.0

    /** İki nokta arası metre (haversine formülü). */
    fun mesafe(enlem1: Double, boylam1: Double, enlem2: Double, boylam2: Double): Double {
        val f1 = Math.toRadians(enlem1)
        val f2 = Math.toRadians(enlem2)
        val df = Math.toRadians(enlem2 - enlem1)
        val dl = Math.toRadians(boylam2 - boylam1)
        val a = sin(df / 2).pow(2) + cos(f1) * cos(f2) * sin(dl / 2).pow(2)
        return 2 * DUNYA_YARICAPI * asin(min(1.0, sqrt(a)))
    }

    /** Birinci noktadan ikinciye yön, kuzeyden saat yönünde 0-360 derece. */
    fun yon(enlem1: Double, boylam1: Double, enlem2: Double, boylam2: Double): Double {
        val f1 = Math.toRadians(enlem1)
        val f2 = Math.toRadians(enlem2)
        val dl = Math.toRadians(boylam2 - boylam1)
        val y = sin(dl) * cos(f2)
        val x = cos(f1) * sin(f2) - sin(f1) * cos(f2) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** Bir noktadan verilen yönde ve mesafede gidilince varılan nokta (enlem, boylam). */
    fun hedef(enlem: Double, boylam: Double, yonDerece: Double, mesafeM: Double): Pair<Double, Double> {
        val d = mesafeM / DUNYA_YARICAPI
        val t = Math.toRadians(yonDerece)
        val f1 = Math.toRadians(enlem)
        val l1 = Math.toRadians(boylam)
        val f2 = asin(sin(f1) * cos(d) + cos(f1) * sin(d) * cos(t))
        val l2 = l1 + atan2(sin(t) * sin(d) * cos(f1), cos(d) - sin(f1) * sin(f2))
        return Math.toDegrees(f2) to (Math.toDegrees(l2) + 540) % 360 - 180
    }

    fun sicaklik(mesafeM: Double, yaricapM: Int): Sicaklik = when {
        mesafeM <= yaricapM -> Sicaklik.BULDUN
        mesafeM <= yaricapM + 40 -> Sicaklik.COK_SICAK
        mesafeM <= 150 -> Sicaklik.SICAK
        mesafeM <= 400 -> Sicaklik.ILIK
        else -> Sicaklik.SOGUK
    }

    /**
     * Geiger sesi: iki bip arası süre (ms). 400 m ve ötesinde yaklaşık 2 saniye,
     * hazine alanına girince 120 ms. Karekök, son metrelerde değişimi belirginleştirir.
     */
    fun bipAraligi(mesafeM: Double, yaricapM: Int): Long {
        if (mesafeM <= yaricapM) return 120
        val oran = ((mesafeM - yaricapM) / (400.0 - yaricapM)).coerceIn(0.0, 1.0)
        return (150 + 1650 * sqrt(oran)).roundToLong()
    }

    /** 42 -> "42 m", 1250 -> "1,3 km" */
    fun mesafeYaz(metre: Double): String =
        if (metre < 1000) "${metre.roundToInt()} m"
        else String.format(Locale.forLanguageTag("tr-TR"), "%.1f km", metre / 1000)

    /** Okun bir açıdan diğerine en kısa yoldan dönmesi için -180..180 arası fark. */
    fun aciFarki(hedef: Float, mevcut: Float): Float {
        var fark = (hedef - mevcut) % 360f
        if (fark > 180f) fark -= 360f
        if (fark < -180f) fark += 360f
        return fark
    }
}
