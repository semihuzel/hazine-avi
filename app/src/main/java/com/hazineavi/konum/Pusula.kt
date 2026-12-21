package com.hazineavi.konum

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs

/**
 * Telefonun baktığı yönü (kuzeyden saat yönünde derece) dönme vektörü algılayıcısından okur.
 * İkinci değer arka kameranın baktığı yöndür; telefon yere paralel tutuluyorsa null gelir.
 */
class Pusula(context: Context, private val yeniYon: (yon: Float, kameraYonu: Float?) -> Unit) : SensorEventListener {

    private val yonetici = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val algilayici: Sensor? = yonetici.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val matris = FloatArray(9)
    private val acilar = FloatArray(3)
    private val kameraMatrisi = FloatArray(9)
    private val kameraAcilari = FloatArray(3)

    val mevcut: Boolean
        get() = algilayici != null

    fun baslat() {
        algilayici?.let { yonetici.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun durdur() = yonetici.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(matris, event.values)
        SensorManager.getOrientation(matris, acilar)
        // Kamera için eksenler yeniden eşlenir: telefon dik tutulduğunda arka kameranın yönü.
        val dikMi = abs(matris[8]) < 0.9f
        val kamera = if (dikMi) {
            SensorManager.remapCoordinateSystem(matris, SensorManager.AXIS_X, SensorManager.AXIS_Z, kameraMatrisi)
            SensorManager.getOrientation(kameraMatrisi, kameraAcilari)
            derece(kameraAcilari[0])
        } else null
        yeniYon(derece(acilar[0]), kamera)
    }

    private fun derece(radyan: Float) = ((Math.toDegrees(radyan.toDouble()) + 360) % 360).toFloat()

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
