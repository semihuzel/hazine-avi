package com.hazineavi

import com.hazineavi.konum.Konum
import com.hazineavi.konum.Sicaklik
import org.junit.Assert.assertEquals
import org.junit.Test

class KonumTest {

    // Bartın Üniversitesi Kutlubey yerleşkesi civarı
    private val enlem = 41.6366
    private val boylam = 32.3375

    @Test
    fun `ayni nokta sifir metre`() {
        assertEquals(0.0, Konum.mesafe(enlem, boylam, enlem, boylam), 1e-9)
    }

    @Test
    fun `bilinen mesafe dogru`() {
        // Ankara Kızılay - İstanbul Taksim yaklaşık 350 km
        assertEquals(350_000.0, Konum.mesafe(39.9208, 32.8541, 41.0370, 28.9850), 5_000.0)
    }

    @Test
    fun `hedef noktaya gidip mesafe ve yon geri olculur`() {
        for (yon in listOf(0.0, 45.0, 90.0, 200.0, 315.0)) {
            val (e, b) = Konum.hedef(enlem, boylam, yon, 120.0)
            assertEquals(120.0, Konum.mesafe(enlem, boylam, e, b), 0.01)
            assertEquals(0f, Konum.aciFarki(yon.toFloat(), Konum.yon(enlem, boylam, e, b).toFloat()), 0.01f)
        }
    }

    @Test
    fun `sicaklik esikleri`() {
        assertEquals(Sicaklik.BULDUN, Konum.sicaklik(30.0, 30))
        assertEquals(Sicaklik.COK_SICAK, Konum.sicaklik(60.0, 30))
        assertEquals(Sicaklik.SICAK, Konum.sicaklik(150.0, 30))
        assertEquals(Sicaklik.ILIK, Konum.sicaklik(400.0, 30))
        assertEquals(Sicaklik.SOGUK, Konum.sicaklik(401.0, 30))
    }

    @Test
    fun `ok en kisa yoldan doner`() {
        assertEquals(20f, Konum.aciFarki(10f, 350f), 1e-4f)
        assertEquals(-20f, Konum.aciFarki(350f, 10f), 1e-4f)
        assertEquals(-90f, Konum.aciFarki(-90f, 720f), 1e-4f)
    }

    @Test
    fun `mesafe yazimi`() {
        assertEquals("42 m", Konum.mesafeYaz(42.4))
        assertEquals("1,3 km", Konum.mesafeYaz(1250.0))
    }
}
