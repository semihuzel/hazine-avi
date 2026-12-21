package com.hazineavi.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.hazineavi.R
import com.hazineavi.konum.KonumTakipcisi
import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur
import com.hazineavi.paylasim.HazineKodu
import com.hazineavi.veri.Veritabani
import kotlin.math.roundToInt

/** Bulunduğun yere ipucu ve gizli mesajla bir hazine bırakır. */
class BirakActivity : AppCompatActivity() {

    private lateinit var takipci: KonumTakipcisi
    private lateinit var konumYazi: TextView
    private lateinit var birakButon: Button
    private var konum: Location? = null

    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { sonuc ->
            if (sonuc.values.any { it }) konumuBaslat()
            else {
                kisaMesaj(R.string.konum_izni_gerekli)
                finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_birak)
        konumYazi = findViewById(R.id.konumDurumu)
        birakButon = findViewById(R.id.birakButon)
        takipci = KonumTakipcisi(this) { konumGeldi(it) }
        birakButon.isEnabled = false
        birakButon.setOnClickListener { birak() }

        if (!izinVar()) izinIste.launch(KONUM_IZINLERI)
    }

    override fun onResume() {
        super.onResume()
        if (izinVar()) konumuBaslat()
    }

    override fun onPause() {
        takipci.durdur()
        super.onPause()
    }

    private fun izinVar() = KONUM_IZINLERI.any { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun konumuBaslat() {
        if (!takipci.acik) konumYazi.setText(R.string.konum_kapali)
        takipci.baslat()
    }

    private fun konumGeldi(yeni: Location) {
        konum = yeni
        val dogruluk = yeni.accuracy.roundToInt()
        val iyi = dogruluk <= 25
        konumYazi.text = getString(if (iyi) R.string.konum_hazir else R.string.konum_zayif, dogruluk)
        konumYazi.setTextColor(getColor(if (iyi) R.color.buldun else R.color.sicak))
        birakButon.isEnabled = true
    }

    private fun birak() {
        val ipucuGirisi = findViewById<EditText>(R.id.ipucu)
        val ipucu = ipucuGirisi.text.toString().trim()
        if (ipucu.isEmpty()) {
            ipucuGirisi.error = getString(R.string.ipucu_bos)
            ipucuGirisi.requestFocus()
            return
        }
        val k = konum ?: return
        val yaricap = when (findViewById<RadioGroup>(R.id.yaricap).checkedRadioButtonId) {
            R.id.yaricap15 -> 15
            R.id.yaricap60 -> 60
            else -> 30
        }
        val hazine = Hazine(
            kod = HazineKodu.yeniKimlik(),
            tur = Tur.BIRAKILAN,
            ipucu = ipucu,
            mesaj = findViewById<EditText>(R.id.mesaj).text.toString().trim(),
            enlem = k.latitude,
            boylam = k.longitude,
            yaricapM = yaricap,
            olusturma = System.currentTimeMillis()
        )
        val veritabani = Veritabani(this)
        val id = veritabani.ekle(hazine)
        veritabani.close()
        birakButon.isEnabled = false
        // Klavye animasyonun üstünü kapatmasın
        currentFocus?.clearFocus()
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(window.decorView.windowToken, 0)
        titret(40, 60, 120)
        SandikAnimasyonu.oynat(this, SandikAnimasyonu.Tur.GOMME) {
            startActivity(Intent(this, PaylasActivity::class.java).putExtra(AnaActivity.EK_HAZINE_ID, id))
            finish()
        }
    }

    companion object {
        val KONUM_IZINLERI = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }
}
