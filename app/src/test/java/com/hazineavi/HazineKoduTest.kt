package com.hazineavi

import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur
import com.hazineavi.paylasim.HazineKodu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HazineKoduTest {

    private val hazine = Hazine(
        id = 7, kod = "a1b2c3d4e5f6", tur = Tur.BIRAKILAN,
        ipucu = "Kütüphane girişindeki çınarın altı", mesaj = "Çayları ben ısmarlıyorum! ğüşiöç",
        enlem = 41.636612, boylam = 32.337541, yaricapM = 30, olusturma = 1_000
    )

    @Test
    fun `kod geri cozulunce ayni hazine aranan olarak gelir`() {
        val cozulen = HazineKodu.coz(HazineKodu.olustur(hazine), 5_000)!!
        assertEquals(hazine.copy(id = 0, tur = Tur.ARANAN, olusturma = 5_000), cozulen)
    }

    @Test
    fun `mesajin icindeki kod bulunur`() {
        val mesaj = "Sana hazine bıraktım!\n\n${HazineKodu.olustur(hazine)}\n\nBol şans"
        assertNotNull(HazineKodu.coz(mesaj, 0))
    }

    @Test
    fun `bozuk veya yarim kod reddedilir`() {
        val kod = HazineKodu.olustur(hazine)
        assertNull(HazineKodu.coz(kod.dropLast(4), 0))
        val degismis = kod.substring(0, 20) + (if (kod[20] == 'A') 'B' else 'A') + kod.substring(21)
        assertNull(HazineKodu.coz(degismis, 0))
        assertNull(HazineKodu.coz("merhaba", 0))
        assertNull(HazineKodu.coz("HAZINE1.AAAAAAAAAAAAAAAAAAAAAAAA", 0))
    }

    @Test
    fun `kod qr icin kisa kalir`() {
        val uzun = hazine.copy(ipucu = "i".repeat(80), mesaj = "m".repeat(300))
        assertTrue(HazineKodu.olustur(uzun).length < 700)
    }

    @Test
    fun `yeni kimlikler farklidir`() {
        assertEquals(100, List(100) { HazineKodu.yeniKimlik() }.toSet().size)
    }

    @Test
    fun `site linki kodu tasir ve cozulur`() {
        val link = HazineKodu.link(hazine)
        assertTrue(link.startsWith("https://semihuzel.github.io/hazine-avi/#HAZINE1."))
        assertNotNull(HazineKodu.coz(link, 0))
    }
}
