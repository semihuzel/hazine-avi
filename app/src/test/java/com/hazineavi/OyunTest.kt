package com.hazineavi

import com.hazineavi.konum.Konum
import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur
import com.hazineavi.oyun.Oyun
import com.hazineavi.oyun.Rozet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class OyunTest {

    private val istanbul = ZoneId.of("Europe/Istanbul")
    private fun saat(s: Int) = ZonedDateTime.of(2026, 12, 21, s, 0, 0, 0, istanbul).toInstant().toEpochMilli()

    private fun aranan(eklenme: Long, bulunma: Long?, enlem: Double = 41.6366) = Hazine(
        kod = "k$eklenme$bulunma$enlem", tur = Tur.ARANAN, ipucu = "", mesaj = "",
        enlem = enlem, boylam = 32.3375, yaricapM = 30, olusturma = eklenme, bulunma = bulunma
    )

    @Test
    fun `bos listede rozet yok`() {
        val i = Oyun.istatistik(emptyList(), istanbul)
        assertEquals(0, i.bulunan)
        assertNull(i.enHizliMs)
        assertTrue(i.rozetler.isEmpty())
    }

    @Test
    fun `ilk hazine ve simsek`() {
        val i = Oyun.istatistik(listOf(aranan(saat(12), saat(12) + 5 * 60_000), aranan(saat(13), null)), istanbul)
        assertEquals(1, i.bulunan)
        assertEquals(2, i.aranan)
        assertEquals(5 * 60_000L, i.enHizliMs)
        assertEquals(setOf(Rozet.ILK_HAZINE, Rozet.SIMSEK), i.rozetler)
    }

    @Test
    fun `gece kusu yalnizca gece`() {
        assertTrue(Rozet.GECE_KUSU in Oyun.istatistik(listOf(aranan(saat(20), saat(23))), istanbul).rozetler)
        assertTrue(Rozet.GECE_KUSU !in Oyun.istatistik(listOf(aranan(saat(15), saat(17))), istanbul).rozetler)
    }

    @Test
    fun `kasif ve cok hazine`() {
        val uzak = Konum.hedef(41.6366, 32.3375, 0.0, 600.0).first
        val liste = List(4) { aranan(saat(10), saat(11)) } + aranan(saat(10), saat(11), enlem = uzak)
        val r = Oyun.istatistik(liste, istanbul).rozetler
        assertTrue(Rozet.KASIF in r && Rozet.HAZINE_AVCISI in r)
    }

    @Test
    fun `comert ve yeni rozet`() {
        val birak = List(3) { aranan(0, null).copy(kod = "b$it", tur = Tur.BIRAKILAN) }
        assertTrue(Rozet.COMERT in Oyun.istatistik(birak, istanbul).rozetler)
        assertEquals(setOf(Rozet.COMERT), Oyun.yeniRozetler(birak.take(2), birak))
    }

    @Test
    fun `bip araligi yaklastikca kisalir`() {
        val uzak = Konum.bipAraligi(1000.0, 30)
        val orta = Konum.bipAraligi(150.0, 30)
        val yakin = Konum.bipAraligi(40.0, 30)
        assertEquals(1800L, uzak)
        assertTrue(uzak > orta && orta > yakin)
        assertEquals(120L, Konum.bipAraligi(10.0, 30))
    }

    @Test
    fun `sure yazimi`() {
        assertEquals("45 sn", Oyun.sureYaz(45_000))
        assertEquals("1 dk 15 sn", Oyun.sureYaz(75_000))
        assertEquals("1 sa 6 dk", Oyun.sureYaz(4_000_000))
    }
}
