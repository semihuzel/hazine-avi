package com.hazineavi.ui

import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.hazineavi.R
import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur
import com.hazineavi.paylasim.HazineKodu
import com.hazineavi.veri.Veritabani
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

/** Giriş ekranı: aranan ve bırakılan hazineler, yeni hazine bırakma ve kod ekleme. */
class AnaActivity : AppCompatActivity() {

    private lateinit var veritabani: Veritabani
    private lateinit var sekmeAranan: TextView
    private lateinit var sekmeBirakilan: TextView
    private lateinit var bos: TextView
    private var secili = Tur.ARANAN
    private val hazineAdapter = HazineAdapter { ac(it) }

    private val qrOku = registerForActivityResult(ScanContract()) { sonuc ->
        sonuc.contents?.let { koduEkle(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ana)
        veritabani = Veritabani(this)
        sekmeAranan = findViewById(R.id.sekmeAranan)
        sekmeBirakilan = findViewById(R.id.sekmeBirakilan)
        bos = findViewById(R.id.bos)

        val liste = findViewById<RecyclerView>(R.id.liste)
        liste.layoutManager = LinearLayoutManager(this)
        liste.adapter = hazineAdapter

        sekmeAranan.setOnClickListener { secili = Tur.ARANAN; yenile() }
        sekmeBirakilan.setOnClickListener { secili = Tur.BIRAKILAN; yenile() }
        findViewById<Button>(R.id.birak).setOnClickListener {
            startActivity(Intent(this, BirakActivity::class.java))
        }
        findViewById<Button>(R.id.kodEkle).setOnClickListener { kodEklemeSor() }
        findViewById<Button>(R.id.istatistik).setOnClickListener {
            startActivity(Intent(this, IstatistikActivity::class.java))
        }
        findViewById<Button>(R.id.harita).setOnClickListener {
            startActivity(Intent(this, HaritaActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        yenile()
    }

    override fun onDestroy() {
        veritabani.close()
        super.onDestroy()
    }

    private fun yenile() {
        val aranan = veritabani.liste(Tur.ARANAN)
        val birakilan = veritabani.liste(Tur.BIRAKILAN)
        sekmeAranan.text = getString(R.string.sekme_aranan, aranan.size)
        sekmeBirakilan.text = getString(R.string.sekme_birakilan, birakilan.size)
        sekmeAranan.isSelected = secili == Tur.ARANAN
        sekmeBirakilan.isSelected = secili == Tur.BIRAKILAN

        val gosterilen = if (secili == Tur.ARANAN) aranan else birakilan
        hazineAdapter.guncelle(gosterilen)
        bos.setText(if (secili == Tur.ARANAN) R.string.bos_aranan else R.string.bos_birakilan)
        bos.visibility = if (gosterilen.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun ac(h: Hazine) {
        val hedef = if (h.tur == Tur.ARANAN) AraActivity::class.java else PaylasActivity::class.java
        startActivity(Intent(this, hedef).putExtra(EK_HAZINE_ID, h.id))
    }

    private fun kodEklemeSor() {
        AlertDialog.Builder(this)
            .setTitle(R.string.kod_ekle)
            .setItems(
                arrayOf(getString(R.string.qr_okut), getString(R.string.kod_yapistir), getString(R.string.ornek_ekle))
            ) { _, secim ->
                when (secim) {
                    0 -> qrAc()
                    1 -> yapistirmaSor()
                    else -> ornekEkle()
                }
            }
            .show()
    }

    private fun qrAc() {
        qrOku.launch(
            ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(getString(R.string.qr_ipucu))
                .setBeepEnabled(false)
                .setOrientationLocked(false)
        )
    }

    private fun yapistirmaSor() {
        val giris = EditText(this).apply {
            setHint(R.string.kod_yapistir_ipucu)
            minLines = 3
            setText(panodakiKod().orEmpty())
        }
        val kenar = (20 * resources.displayMetrics.density).toInt()
        val kutu = FrameLayout(this).apply { setPadding(kenar, kenar / 2, kenar, 0); addView(giris) }
        AlertDialog.Builder(this)
            .setTitle(R.string.kod_yapistir)
            .setView(kutu)
            .setPositiveButton(R.string.ekle) { _, _ -> koduEkle(giris.text.toString()) }
            .setNegativeButton(R.string.vazgec, null)
            .show()
    }

    private fun panodakiKod(): String? {
        val pano = getSystemService(ClipboardManager::class.java)
        val metin = pano.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)
        return metin?.toString()?.let { HazineKodu.bul(it) }
    }

    /** Tek telefonla sunum yaparken arama ekranını göstermek için hazır bir hazine. */
    private fun ornekEkle() {
        val ornek = Hazine(
            kod = "ornek-" + HazineKodu.yeniKimlik(),
            tur = Tur.ARANAN,
            ipucu = getString(R.string.ornek_ipucu),
            mesaj = getString(R.string.ornek_mesaj),
            enlem = 41.6366,
            boylam = 32.3375,
            yaricapM = 30,
            olusturma = System.currentTimeMillis()
        )
        val id = veritabani.ekle(ornek)
        secili = Tur.ARANAN
        ac(ornek.copy(id = id))
    }

    private fun koduEkle(metin: String) {
        val hazine = HazineKodu.coz(metin, System.currentTimeMillis())
        if (hazine == null) {
            kisaMesaj(R.string.kod_gecersiz)
            return
        }
        val mevcut = veritabani.bul(hazine.kod)
        when {
            mevcut?.tur == Tur.BIRAKILAN -> kisaMesaj(R.string.kendi_hazinen)
            mevcut != null -> { kisaMesaj(R.string.zaten_var); ac(mevcut) }
            else -> {
                val id = veritabani.ekle(hazine)
                secili = Tur.ARANAN
                ac(hazine.copy(id = id))
            }
        }
    }

    companion object {
        const val EK_HAZINE_ID = "hazine_id"
    }
}
