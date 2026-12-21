package com.hazineavi.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.hazineavi.R
import com.hazineavi.oyun.Oyun
import com.hazineavi.oyun.Rozet
import com.hazineavi.veri.Veritabani

/** Sayılar ve rozetler. Kilitli rozetler de nasıl kazanılacaklarıyla birlikte gösterilir. */
class IstatistikActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_istatistik)

        val veritabani = Veritabani(this)
        val i = Oyun.istatistik(veritabani.tum())
        veritabani.close()

        findViewById<TextView>(R.id.sayiBulunan).text = "${i.bulunan}/${i.aranan}"
        findViewById<TextView>(R.id.sayiBirakilan).text = i.birakilan.toString()
        findViewById<TextView>(R.id.sayiHizli).text = i.enHizliMs?.let(Oyun::sureYaz) ?: getString(R.string.bos_deger)
        findViewById<TextView>(R.id.sunumdaBulunan).apply {
            text = getString(R.string.sunumda_bulunan, i.sunumdaBulunan)
            visibility = if (i.sunumdaBulunan > 0) TextView.VISIBLE else TextView.GONE
        }
        findViewById<TextView>(R.id.rozetBaslik).text =
            getString(R.string.rozetler_baslik, i.rozetler.size, Rozet.entries.size)

        val liste = findViewById<LinearLayout>(R.id.rozetListe)
        // Kazanılanlar önce
        for (rozet in Rozet.entries.sortedBy { it !in i.rozetler }) {
            val satir = LayoutInflater.from(this).inflate(R.layout.satir_rozet, liste, false)
            val kazanildi = rozet in i.rozetler
            satir.findViewById<TextView>(R.id.rozetIsaret).apply {
                text = rozet.baslik.take(1)
                setBackgroundResource(if (kazanildi) R.drawable.rozet_acik else R.drawable.rozet_kilitli)
            }
            satir.findViewById<TextView>(R.id.rozetAd).text = rozet.baslik
            satir.findViewById<TextView>(R.id.rozetAciklama).text = rozet.aciklama
            satir.findViewById<TextView>(R.id.rozetDurum).apply {
                setText(if (kazanildi) R.string.rozet_acik else R.string.rozet_kilitli)
                setTextColor(getColor(if (kazanildi) R.color.buldun else R.color.metin_soluk))
            }
            satir.contentDescription = "${rozet.baslik}, ${rozet.aciklama}, " +
                getString(if (kazanildi) R.string.rozet_acik else R.string.rozet_kilitli)
            liste.addView(satir)
        }
    }
}
