package com.hazineavi.konum

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/** Telefonun baktığı yönü (kuzeyden saat yönünde derece) dönme vektörü algılayıcısından okur. */
class Pusula(context: Context, private val yeniYon: (Float) -> Unit) : SensorEventListener {

    private val yonetici = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val algilayici: Sensor? = yonetici.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val matris = FloatArray(9)
    private val acilar = FloatArray(3)

    val mevcut: Boolean
        get() = algilayici != null

    fun baslat() {
        algilayici?.let { yonetici.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun durdur() = yonetici.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(matris, event.values)
        SensorManager.getOrientation(matris, acilar)
        yeniYon(((Math.toDegrees(acilar[0].toDouble()) + 360) % 360).toFloat())
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
