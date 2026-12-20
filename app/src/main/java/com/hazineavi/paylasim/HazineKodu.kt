package com.hazineavi.paylasim

import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.util.Base64
import java.util.UUID
import java.util.zip.CRC32

/**
 * Hazineyi internet sunucusu olmadan paylaşmak için tek satırlık koda çevirir.
 * Kod: "HAZINE1." + Base64(sürüm, kimlik, konum, yarıçap, ipucu, mesaj, CRC32).
 * CRC32 sayesinde yarım kopyalanmış ya da bozulmuş kod reddedilir.
 */
object HazineKodu {

    private const val ON_EK = "HAZINE1."
    private const val SURUM = 1
    private val DESEN = Regex("""HAZINE1\.[A-Za-z0-9_-]{20,}""")

    /** Web sürümünün adresi; QR kodu ve paylaşılan mesaj bu linki taşır. */
    const val SITE = "https://semihuzel.github.io/hazine-avi/"

    fun link(hazine: Hazine): String = SITE + "#" + olustur(hazine)

    fun yeniKimlik(): String = UUID.randomUUID().toString().replace("-", "").take(12)

    fun olustur(hazine: Hazine): String {
        val akis = ByteArrayOutputStream()
        DataOutputStream(akis).use { yaz ->
            yaz.writeByte(SURUM)
            yaz.writeUTF(hazine.kod)
            yaz.writeDouble(hazine.enlem)
            yaz.writeDouble(hazine.boylam)
            yaz.writeShort(hazine.yaricapM)
            yaz.writeUTF(hazine.ipucu)
            yaz.writeUTF(hazine.mesaj)
        }
        val veri = akis.toByteArray()
        val tam = veri + ByteBuffer.allocate(4).putInt(crc(veri)).array()
        return ON_EK + Base64.getUrlEncoder().withoutPadding().encodeToString(tam)
    }

    /** WhatsApp mesajı gibi uzun bir metnin içinden kodu bulur. */
    fun bul(metin: String): String? = DESEN.find(metin)?.value

    /** Kodu çözer; geçersizse null döner. Gelen hazine her zaman "aranan" türündedir. */
    fun coz(metin: String, simdi: Long): Hazine? {
        val kod = bul(metin) ?: return null
        return try {
            val tam = Base64.getUrlDecoder().decode(kod.removePrefix(ON_EK))
            if (tam.size < 5) return null
            val veri = tam.copyOfRange(0, tam.size - 4)
            if (ByteBuffer.wrap(tam, tam.size - 4, 4).int != crc(veri)) return null

            DataInputStream(ByteArrayInputStream(veri)).use { oku ->
                if (oku.readByte().toInt() != SURUM) return null
                val kimlik = oku.readUTF()
                val enlem = oku.readDouble()
                val boylam = oku.readDouble()
                val yaricap = oku.readShort().toInt()
                val ipucu = oku.readUTF()
                val mesaj = oku.readUTF()
                val gecerli = kimlik.isNotBlank() && enlem in -90.0..90.0 &&
                    boylam in -180.0..180.0 && yaricap in 5..500
                if (!gecerli) return null
                Hazine(
                    kod = kimlik, tur = Tur.ARANAN, ipucu = ipucu, mesaj = mesaj,
                    enlem = enlem, boylam = boylam, yaricapM = yaricap, olusturma = simdi
                )
            }
        } catch (e: Exception) {
            null // bozuk Base64, eksik bayt vb.
        }
    }

    private fun crc(veri: ByteArray): Int = CRC32().apply { update(veri) }.value.toInt()
}
