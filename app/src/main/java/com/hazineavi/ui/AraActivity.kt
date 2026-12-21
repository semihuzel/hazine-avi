package com.hazineavi.ui

import android.Manifest
import android.animation.ValueAnimator
import android.graphics.Color
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.hazineavi.R
import com.hazineavi.konum.Konum
import com.hazineavi.konum.KonumTakipcisi
import com.hazineavi.konum.Pusula
import com.hazineavi.konum.Sicaklik
import com.hazineavi.model.Hazine
import com.hazineavi.oyun.Oyun
import com.hazineavi.oyun.Rozet
import com.hazineavi.veri.Veritabani
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Sıcak-soğuk radarı. Ok hazineyi gösterir, ekranın rengi yakınlığa göre değişir.
 * Hazine alanına girilince gizli mesaj açılır.
 */
class AraActivity : AppCompatActivity() {

    private lateinit var veritabani: Veritabani
    private lateinit var hazine: Hazine
    private lateinit var takipci: KonumTakipcisi
    private lateinit var pusula: Pusula

    private lateinit var kok: View
    private lateinit var ok: ImageView
    private lateinit var mesafeYazi: TextView
    private lateinit var durumYazi: TextView
    private lateinit var dogrulukYazi: TextView
    private lateinit var acButon: Button
    private lateinit var odul: View
    private lateinit var sunumBant: View
    private lateinit var sunumButon: Button
    private lateinit var sesButon: Button
    private lateinit var kameraButon: Button
    private lateinit var onizleme: PreviewView
    private lateinit var arSandik: ArSandikView
    private var kameraSaglayici: ProcessCameraProvider? = null
    private var arModu = false
    private var kameraYonu: Float? = null

    private var hedefYon: Float? = null
    private var cihazYonu = 0f
    private var okAcisi = 0f
    private var sonSicaklik: Sicaklik? = null
    private var arkaRenk = 0

    private var sunumModu = false
    private var sunumAdimi = 0
    private val zamanlayici = Handler(Looper.getMainLooper())

    // Geiger sesi
    private var ses: ToneGenerator? = null
    private var sesAcik = true
    private var sonMesafe: Double? = null
    private val bipIsi = object : Runnable {
        override fun run() {
            val mesafe = sonMesafe
            if (mesafe == null || !sesAcik || hazine.bulundu) {
                zamanlayici.postDelayed(this, 500)
                return
            }
            ses?.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
            zamanlayici.postDelayed(this, Konum.bipAraligi(mesafe, hazine.yaricapM))
        }
    }

    private val kameraIzniIste =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
            if (verildi) kamerayiAc() else kisaMesaj(R.string.kamera_izni_gerekli)
        }

    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { sonuc ->
            if (sonuc.values.any { it }) konumuBaslat() else durumYazi.setText(R.string.konum_izni_gerekli)
        }

    /** Sınıfta GPS zayıf olduğu için: hazineye 320 m'den başlayıp yürüyormuş gibi yaklaşır. */
    private val sunumAdimiIsi = object : Runnable {
        override fun run() {
            val kalan = max(SUNUM_BASLANGIC_M * (1 - sunumAdimi.toDouble() / SUNUM_ADIM), hazine.yaricapM * 0.4)
            val (enlem, boylam) = Konum.hedef(hazine.enlem, hazine.boylam, 200.0, kalan)
            konumGeldi(Location("sunum").apply {
                latitude = enlem
                longitude = boylam
                accuracy = 5f
                time = System.currentTimeMillis()
            })
            if (sunumAdimi < SUNUM_ADIM) {
                sunumAdimi++
                zamanlayici.postDelayed(this, 1200)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ara)
        veritabani = Veritabani(this)
        val bulunan = veritabani.getir(intent.getLongExtra(AnaActivity.EK_HAZINE_ID, -1))
        if (bulunan == null) {
            finish()
            return
        }
        hazine = bulunan

        kok = findViewById(R.id.kok)
        ok = findViewById(R.id.ok)
        mesafeYazi = findViewById(R.id.mesafe)
        durumYazi = findViewById(R.id.durum)
        dogrulukYazi = findViewById(R.id.dogruluk)
        acButon = findViewById(R.id.acButon)
        odul = findViewById(R.id.odul)
        sunumBant = findViewById(R.id.sunumBant)
        sunumButon = findViewById(R.id.sunumButon)
        sesButon = findViewById(R.id.sesButon)
        sesButon.setOnClickListener {
            sesAcik = !sesAcik
            sesButon.setText(if (sesAcik) R.string.ses_acik else R.string.ses_kapali)
        }
        findViewById<TextView>(R.id.araIpucu).text = hazine.ipucu
        kameraButon = findViewById(R.id.kameraButon)
        onizleme = findViewById(R.id.kameraOnizleme)
        arSandik = findViewById(R.id.arSandik)
        arSandik.yaricap = hazine.yaricapM
        arSandik.sandigaDokunuldu = { if (!hazine.bulundu) hazineyiAc() }
        kameraButon.setOnClickListener {
            when {
                arModu -> kamerayiKapat()
                checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> kamerayiAc()
                else -> kameraIzniIste.launch(Manifest.permission.CAMERA)
            }
        }

        arkaRenk = getColor(R.color.soguk)
        kok.setBackgroundColor(arkaRenk)

        pusula = Pusula(this) { yon, kamera ->
            cihazYonu = yon
            kameraYonu = kamera
            okuDondur()
            arGuncelle()
        }
        if (!pusula.mevcut) findViewById<View>(R.id.pusulaUyari).visibility = View.VISIBLE
        takipci = KonumTakipcisi(this) { if (!sunumModu) konumGeldi(it) }

        acButon.setOnClickListener { hazineyiAc() }
        sunumButon.setOnClickListener { sunumModunuDegistir() }
        if (hazine.bulundu) oduluGoster(animasyonlu = false)
        if (!izinVar()) izinIste.launch(BirakActivity.KONUM_IZINLERI)
    }

    override fun onResume() {
        super.onResume()
        pusula.baslat()
        if (izinVar()) konumuBaslat()
        if (sunumModu) zamanlayici.post(sunumAdimiIsi)
        ses = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        } catch (e: RuntimeException) {
            null // ses donanımı meşgulse oyun sessiz devam eder
        }
        zamanlayici.post(bipIsi)
    }

    override fun onPause() {
        pusula.durdur()
        takipci.durdur()
        zamanlayici.removeCallbacks(sunumAdimiIsi)
        zamanlayici.removeCallbacks(bipIsi)
        ses?.release()
        ses = null
        super.onPause()
    }

    override fun onDestroy() {
        veritabani.close()
        super.onDestroy()
    }

    private fun izinVar() =
        BirakActivity.KONUM_IZINLERI.any { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun konumuBaslat() {
        if (!takipci.acik) durumYazi.setText(R.string.konum_kapali)
        takipci.baslat()
    }

    private fun konumGeldi(konum: Location) {
        val mesafe = Konum.mesafe(konum.latitude, konum.longitude, hazine.enlem, hazine.boylam)
        val sicaklik = Konum.sicaklik(mesafe, hazine.yaricapM)
        hedefYon = Konum.yon(konum.latitude, konum.longitude, hazine.enlem, hazine.boylam).toFloat()
        sonMesafe = mesafe
        arSandik.sicaklik = sicaklik
        arSandik.mesafe = mesafe

        mesafeYazi.text = Konum.mesafeYaz(mesafe)
        durumYazi.text = sicaklik.etiket
        dogrulukYazi.text =
            if (sunumModu) getString(R.string.sunum_dogruluk)
            else getString(R.string.dogruluk, konum.accuracy.roundToInt())
        acButon.visibility = if (sicaklik == Sicaklik.BULDUN && !hazine.bulundu) View.VISIBLE else View.GONE

        val onceki = sonSicaklik
        if (sicaklik != onceki) {
            sonSicaklik = sicaklik
            renkDegistir(sicaklik.renk(this))
            // Isındıkça kısa titreşim: göz ekranda değilken de yön bulunur.
            if (onceki != null && sicaklik > onceki) titret(60, 80, 60)
        }
        okuDondur()
        arGuncelle()
    }

    private fun arGuncelle() {
        val yon = hedefYon
        val kamera = kameraYonu
        arSandik.yonFarki = if (yon == null || kamera == null || !pusula.mevcut) null else Konum.aciFarki(yon, kamera)
    }

    private fun kamerayiAc() {
        val gelecek = ProcessCameraProvider.getInstance(this)
        gelecek.addListener({
            val saglayici = try {
                gelecek.get()
            } catch (e: Exception) {
                kisaMesaj(R.string.kamera_acilamadi)
                return@addListener
            }
            kameraSaglayici = saglayici
            val onizlemeKullanimi = Preview.Builder().build().also { it.setSurfaceProvider(onizleme.surfaceProvider) }
            try {
                saglayici.unbindAll()
                saglayici.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, onizlemeKullanimi)
            } catch (e: Exception) {
                kisaMesaj(R.string.kamera_acilamadi)
                return@addListener
            }
            arModu = true
            onizleme.visibility = View.VISIBLE
            arSandik.visibility = View.VISIBLE
            arSandik.invalidate()
            ok.visibility = View.GONE
            kok.setBackgroundColor(Color.TRANSPARENT)
            golgeler(true)
            kameraButon.setText(R.string.kamerayi_kapat)
        }, mainExecutor)
    }

    private fun kamerayiKapat() {
        kameraSaglayici?.unbindAll()
        arModu = false
        onizleme.visibility = View.GONE
        arSandik.visibility = View.GONE
        ok.visibility = View.VISIBLE
        kok.setBackgroundColor(arkaRenk)
        golgeler(false)
        kameraButon.setText(R.string.kamerada_ara)
    }

    /** Kamera görüntüsü üstünde yazıların okunması için gölge. */
    private fun golgeler(acik: Boolean) {
        val yazilar = listOf(R.id.araIpucu, R.id.mesafe, R.id.durum, R.id.dogruluk, R.id.kameraButon, R.id.sesButon, R.id.sunumButon)
        for (id in yazilar) findViewById<TextView>(id).setShadowLayer(if (acik) 6f else 0f, 0f, 2f, Color.argb(180, 0, 0, 0))
    }

    private fun okuDondur() {
        val yon = hedefYon ?: return
        // Pusula yoksa ok kuzeye göre yön gösterir.
        val hedef = if (pusula.mevcut) yon - cihazYonu else yon
        okAcisi += Konum.aciFarki(hedef, okAcisi)
        ok.animate().rotation(okAcisi).setDuration(150).start()
    }

    private fun renkDegistir(yeni: Int) {
        ValueAnimator.ofArgb(arkaRenk, yeni).apply {
            duration = 600
            addUpdateListener { if (!arModu) kok.setBackgroundColor(it.animatedValue as Int) }
            start()
        }
        arkaRenk = yeni
    }

    private fun hazineyiAc() {
        if (hazine.bulundu) return
        val zaman = System.currentTimeMillis()
        val once = veritabani.tum()
        veritabani.bulunduIsaretle(hazine.id, zaman, sunumModu)
        val yeni = Oyun.yeniRozetler(once, veritabani.tum())
        hazine = hazine.copy(bulunma = zaman, sunumModu = sunumModu)
        acButon.visibility = View.GONE
        arSandik.gizli = true
        titret(120, 80, 120, 80, 400)
        ses?.startTone(ToneGenerator.TONE_PROP_ACK, 400)
        SandikAnimasyonu.oynat(this, SandikAnimasyonu.Tur.ACILIS) { acilisBitti(yeni) }
    }

    private fun acilisBitti(yeni: Set<Rozet>) {
        if (isFinishing) return
        oduluGoster(animasyonlu = true)
        if (yeni.isNotEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(if (yeni.size == 1) R.string.yeni_rozet else R.string.yeni_rozetler)
                .setMessage(yeni.joinToString("\n") { "${it.baslik}: ${it.aciklama}" })
                .setPositiveButton(R.string.tamam, null)
                .show()
        }
    }

    private fun oduluGoster(animasyonlu: Boolean) {
        val bulunma = hazine.bulunma ?: return
        findViewById<TextView>(R.id.odulMesaj).text = hazine.mesaj.ifBlank { getString(R.string.mesaj_yok) }
        val ek = if (hazine.sunumModu) getString(R.string.sunum_eki) else ""
        findViewById<TextView>(R.id.odulZaman).text = getString(R.string.bulunma, tarihYaz(bulunma)) + ek
        odul.visibility = View.VISIBLE
        if (animasyonlu) {
            odul.alpha = 0f
            odul.scaleX = 0.6f
            odul.scaleY = 0.6f
            odul.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setInterpolator(OvershootInterpolator()).setDuration(450).start()
        }
    }

    private fun sunumModunuDegistir() {
        sunumModu = !sunumModu
        sunumBant.visibility = if (sunumModu) View.VISIBLE else View.GONE
        sunumButon.setText(if (sunumModu) R.string.sunum_kapat else R.string.sunum_ac)
        zamanlayici.removeCallbacks(sunumAdimiIsi)
        sonSicaklik = null
        if (sunumModu) {
            sunumAdimi = 0
            zamanlayici.post(sunumAdimiIsi)
        } else {
            sonMesafe = null
            mesafeYazi.setText(R.string.bos_deger)
            durumYazi.setText(R.string.konum_araniyor)
        }
    }

    companion object {
        private const val SUNUM_BASLANGIC_M = 320.0
        private const val SUNUM_ADIM = 20
    }
}
