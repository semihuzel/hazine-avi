package com.hazineavi.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.zxing.BarcodeFormat
import com.hazineavi.R
import com.hazineavi.model.Hazine
import com.hazineavi.paylasim.HazineKodu
import com.hazineavi.veri.Veritabani
import com.journeyapps.barcodescanner.BarcodeEncoder

/** Bırakılan hazinenin QR kodu ve paylaşma seçenekleri. */
class PaylasActivity : AppCompatActivity() {

    private lateinit var veritabani: Veritabani

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_paylas)
        veritabani = Veritabani(this)
        val hazine = veritabani.getir(intent.getLongExtra(AnaActivity.EK_HAZINE_ID, -1))
        if (hazine == null) {
            finish()
            return
        }
        // QR, kodu sitenin linkine ekler: uygulaması olmayan da telefon kamerasıyla okutup web'de oynayabilir.
        val link = HazineKodu.link(hazine)

        try {
            findViewById<ImageView>(R.id.qr)
                .setImageBitmap(BarcodeEncoder().encodeBitmap(link, BarcodeFormat.QR_CODE, 720, 720))
        } catch (e: Exception) {
            kisaMesaj(R.string.qr_hatasi)
        }
        findViewById<TextView>(R.id.paylasIpucu).text = hazine.ipucu
        findViewById<TextView>(R.id.paylasMesaj).text =
            hazine.mesaj.ifBlank { getString(R.string.mesaj_yok) }
        findViewById<TextView>(R.id.paylasBilgi).text = getString(
            R.string.paylas_bilgi,
            tarihYaz(hazine.olusturma),
            hazine.yaricapM
        )
        findViewById<Button>(R.id.paylas).setOnClickListener { paylas(hazine, link) }
        findViewById<Button>(R.id.sil).setOnClickListener { silSor(hazine) }
    }

    override fun onDestroy() {
        veritabani.close()
        super.onDestroy()
    }

    private fun paylas(hazine: Hazine, link: String) {
        val gonder = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, getString(R.string.paylas_metni, hazine.ipucu, link))
        startActivity(Intent.createChooser(gonder, getString(R.string.paylas)))
    }

    private fun silSor(hazine: Hazine) {
        AlertDialog.Builder(this)
            .setTitle(R.string.sil_baslik)
            .setMessage(R.string.sil_mesaj)
            .setPositiveButton(R.string.sil) { _, _ ->
                veritabani.sil(hazine.id)
                finish()
            }
            .setNegativeButton(R.string.vazgec, null)
            .show()
    }
}
