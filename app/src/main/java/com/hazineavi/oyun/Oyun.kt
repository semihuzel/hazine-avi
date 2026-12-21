package com.hazineavi.oyun

import com.hazineavi.konum.Konum
import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur
import java.time.Instant
import java.time.ZoneId

enum class Rozet(val baslik: String, val aciklama: String) {
    ILK_HAZINE("İlk hazine", "Bir hazine bul"),
    HAZINE_AVCISI("Hazine avcısı", "5 hazine bul"),
    COMERT("Cömert", "3 hazine bırak"),
    SIMSEK("Şimşek", "Bir hazineyi ekledikten sonra 10 dakika içinde bul"),
    GECE_KUSU("Gece kuşu", "Saat 22.00 ile 05.00 arasında bir hazine bul"),
    KASIF("Kaşif", "Birbirinden en az 500 m uzak iki hazine bul")
}

data class Istatistik(
    val bulunan: Int,
    val aranan: Int,
    val birakilan: Int,
    val sunumdaBulunan: Int,
    val enHizliMs: Long?,
    val rozetler: Set<Rozet>
)

/** İstatistik ve rozet kuralları. Android sınıfı kullanmaz, telefonsuz test edilir. */
object Oyun {

    private const val ON_DAKIKA = 10 * 60 * 1000L

    fun istatistik(hazineler: List<Hazine>, saatDilimi: ZoneId = ZoneId.systemDefault()): Istatistik {
        val aranan = hazineler.filter { it.tur == Tur.ARANAN }
        val bulunan = aranan.filter { it.bulundu }
        val birakilan = hazineler.count { it.tur == Tur.BIRAKILAN }
        val sureler = bulunan.mapNotNull { h -> h.bulunma?.let { it - h.olusturma } }

        val rozetler = buildSet {
            if (bulunan.isNotEmpty()) add(Rozet.ILK_HAZINE)
            if (bulunan.size >= 5) add(Rozet.HAZINE_AVCISI)
            if (birakilan >= 3) add(Rozet.COMERT)
            if (sureler.any { it <= ON_DAKIKA }) add(Rozet.SIMSEK)
            if (bulunan.any { geceMi(it.bulunma!!, saatDilimi) }) add(Rozet.GECE_KUSU)
            if (uzakIkiliVar(bulunan)) add(Rozet.KASIF)
        }
        return Istatistik(
            bulunan = bulunan.size,
            aranan = aranan.size,
            birakilan = birakilan,
            sunumdaBulunan = bulunan.count { it.sunumModu },
            enHizliMs = sureler.minOrNull(),
            rozetler = rozetler
        )
    }

    /** Bir hazine bulununca yeni kazanılan rozetler. */
    fun yeniRozetler(once: List<Hazine>, sonra: List<Hazine>): Set<Rozet> =
        istatistik(sonra).rozetler - istatistik(once).rozetler

    /** 75_000 -> "1 dk 15 sn", 4_000_000 -> "1 sa 6 dk" */
    fun sureYaz(ms: Long): String {
        val sn = ms / 1000
        return when {
            sn < 60 -> "$sn sn"
            sn < 3600 -> "${sn / 60} dk ${sn % 60} sn"
            else -> "${sn / 3600} sa ${sn % 3600 / 60} dk"
        }
    }

    private fun geceMi(zaman: Long, saatDilimi: ZoneId): Boolean {
        val saat = Instant.ofEpochMilli(zaman).atZone(saatDilimi).hour
        return saat >= 22 || saat < 5
    }

    private fun uzakIkiliVar(bulunan: List<Hazine>): Boolean =
        bulunan.indices.any { i ->
            (i + 1 until bulunan.size).any { j ->
                Konum.mesafe(bulunan[i].enlem, bulunan[i].boylam, bulunan[j].enlem, bulunan[j].boylam) >= 500
            }
        }
}
