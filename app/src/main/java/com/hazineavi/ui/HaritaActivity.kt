package com.hazineavi.ui

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.hazineavi.R
import com.hazineavi.model.Tur
import com.hazineavi.veri.Veritabani
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * Bırakılan ve bulunan hazineler OpenStreetMap üzerinde.
 * Henüz bulunmamış hazineler gösterilmez; yoksa harita oyunu bozardı.
 */
class HaritaActivity : AppCompatActivity() {

    private lateinit var harita: MapView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // OpenStreetMap karo sunucuları uygulamanın kendini tanıtmasını ister.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            load(this@HaritaActivity, getSharedPreferences("osmdroid", MODE_PRIVATE))
        }
        setContentView(R.layout.activity_harita)

        harita = findViewById(R.id.haritaGorunum)
        harita.setTileSource(TileSourceFactory.MAPNIK)
        harita.setMultiTouchControls(true)
        harita.zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)

        val veritabani = Veritabani(this)
        val gosterilecek = veritabani.tum().filter { it.tur == Tur.BIRAKILAN || it.bulundu }
        veritabani.close()

        val birakilan = gosterilecek.count { it.tur == Tur.BIRAKILAN }
        findViewById<TextView>(R.id.haritaBilgi).text =
            if (gosterilecek.isEmpty()) getString(R.string.harita_bos)
            else getString(R.string.harita_ozet, birakilan, gosterilecek.size - birakilan)

        val noktalar = gosterilecek.map { h ->
            val nokta = GeoPoint(h.enlem, h.boylam)
            harita.overlays.add(Marker(harita).apply {
                position = nokta
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = getDrawable(if (h.tur == Tur.BIRAKILAN) R.drawable.pin_birakilan else R.drawable.pin_bulunan)
                title = h.ipucu
                snippet = if (h.tur == Tur.BIRAKILAN) getString(R.string.harita_birakildi, tarihYaz(h.olusturma))
                else getString(R.string.harita_bulundu, tarihYaz(h.bulunma!!))
            })
            nokta
        }

        when (noktalar.size) {
            0 -> { harita.controller.setZoom(15.0); harita.controller.setCenter(GeoPoint(41.6366, 32.3375)) }
            1 -> { harita.controller.setZoom(17.0); harita.controller.setCenter(noktalar[0]) }
            else -> harita.addOnFirstLayoutListener { _, _, _, _, _ ->
                harita.zoomToBoundingBox(BoundingBox.fromGeoPoints(noktalar), false, 120)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        harita.onResume()
    }

    override fun onPause() {
        harita.onPause()
        super.onPause()
    }
}
