package com.hazineavi.konum

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper

/**
 * GPS ve ağ konumunu birlikte dinler, daha doğru ya da daha yeni olanı iletir.
 * İzin kontrolü çağıran ekranın görevidir.
 */
class KonumTakipcisi(context: Context, private val yeniKonum: (Location) -> Unit) {

    private val yonetici = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var son: Location? = null

    // Eski Android sürümleri bu metotların hepsini çağırabildiği için hepsi yazıldı.
    private val dinleyici = object : LocationListener {
        override fun onLocationChanged(location: Location) = kabulEt(location)
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
        @Deprecated("Android 10 ve öncesi için")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    val acik: Boolean
        get() = SAGLAYICILAR.any { yonetici.isProviderEnabled(it) }

    @SuppressLint("MissingPermission")
    fun baslat() {
        for (saglayici in SAGLAYICILAR) {
            if (!yonetici.isProviderEnabled(saglayici)) continue
            yonetici.requestLocationUpdates(saglayici, 1000L, 0f, dinleyici, Looper.getMainLooper())
            val bilinen = yonetici.getLastKnownLocation(saglayici)
            if (bilinen != null && System.currentTimeMillis() - bilinen.time < 60_000) kabulEt(bilinen)
        }
    }

    fun durdur() = yonetici.removeUpdates(dinleyici)

    private fun kabulEt(yeni: Location) {
        val eski = son
        val dahaIyi = eski == null ||
            yeni.time - eski.time > 10_000 ||
            yeni.accuracy <= eski.accuracy + 5
        if (dahaIyi) {
            son = yeni
            yeniKonum(yeni)
        }
    }

    companion object {
        private val SAGLAYICILAR = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    }
}
