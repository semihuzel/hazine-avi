package com.hazineavi.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import com.hazineavi.R
import com.hazineavi.konum.Sicaklik
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ekranların ortak kullandığı küçük yardımcılar. */

fun Sicaklik.renk(context: Context): Int = context.getColor(
    when (this) {
        Sicaklik.SOGUK -> R.color.soguk
        Sicaklik.ILIK -> R.color.ilik
        Sicaklik.SICAK -> R.color.sicak
        Sicaklik.COK_SICAK -> R.color.cok_sicak
        Sicaklik.BULDUN -> R.color.buldun
    }
)

fun tarihYaz(zaman: Long): String =
    SimpleDateFormat("d MMMM, HH.mm", Locale.forLanguageTag("tr-TR")).format(Date(zaman))

fun Context.kisaMesaj(metin: Int) = Toast.makeText(this, metin, Toast.LENGTH_SHORT).show()

/** Bekleme ve titreşim süreleri sırayla verilir (ms). */
fun Context.titret(vararg desen: Long) {
    val titresim = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    if (titresim.hasVibrator()) {
        titresim.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, *desen), -1))
    }
}
