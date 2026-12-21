package com.hazineavi.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.hazineavi.konum.Sicaklik
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * Kamera görüntüsünün üstünde duran sandık. Hazinenin yönü ile kameranın baktığı yön
 * arasındaki farka göre yatayda kayar, mesafe azaldıkça büyür, ısındıkça parlar.
 * Görüş alanı dışındaysa kenarda hazinenin hangi tarafta olduğunu gösteren ok çıkar.
 */
class ArSandikView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    /** Hazine yönü eksi kamera yönü (derece, -180..180). Pusula yoksa null: sandık ortada durur. */
    var yonFarki: Float? = null
    var mesafe: Double? = null
    var yaricap = 30
    var sicaklik: Sicaklik? = null
    var gizli = false

    /** Hazine alanındayken sandığa dokunulunca çağrılır. */
    var sandigaDokunuldu: (() -> Unit)? = null

    private var sandikX = 0f
    private var sandikY = 0f
    private var sandikW = 0f
    private val boya = Paint(Paint.ANTI_ALIAS_FLAG)
    private val yol = Path()

    override fun onDraw(c: Canvas) {
        val m = mesafe
        sandikW = 0f
        if (m != null && !gizli) {
            val W = width.toFloat()
            val H = height.toFloat()
            val zaman = SystemClock.uptimeMillis() / 1000f
            val yakinlik = 1f - (min(m, 400.0) / 400.0).toFloat()
            val icinde = m <= yaricap
            val w = W * if (icinde) 0.62f else 0.14f + 0.42f * yakinlik * yakinlik
            val parilti = when (sicaklik) {
                Sicaklik.ILIK -> 0.2f
                Sicaklik.SICAK -> 0.45f
                Sicaklik.COK_SICAK -> 0.7f
                Sicaklik.BULDUN -> 0.85f + 0.15f * sin(zaman * 6)
                else -> 0f
            }
            val fark = yonFarki
            if (fark == null || abs(fark) <= GORUS + 8) {
                sandikX = W / 2 + ((fark ?: 0f) / GORUS) * (W / 2)
                sandikY = H * 0.66f + sin(zaman * 2.4f) * w * 0.05f
                sandikW = w
                val aci = if (icinde) sin(zaman * 9) * 2.3f else 0f
                SandikCizici.ciz(c, sandikX, sandikY, w, parilti = parilti, aci = aci)
            } else {
                kenarOku(c, fark > 0, W, H, zaman)
            }
        }
        if (visibility == VISIBLE) postInvalidateOnAnimation()
    }

    private fun kenarOku(c: Canvas, sag: Boolean, W: Float, H: Float, zaman: Float) {
        val d = resources.displayMetrics.density
        val x = if (sag) W - 36 * d else 36 * d
        val y = H * 0.62f + sin(zaman * 5) * 4 * d
        boya.color = Color.argb(115, 0, 0, 0)
        c.drawCircle(x, y, 28 * d, boya)
        val s = if (sag) 1f else -1f
        yol.reset()
        yol.moveTo(x + s * 12 * d, y)
        yol.lineTo(x - s * 7 * d, y - 12 * d)
        yol.lineTo(x - s * 7 * d, y + 12 * d)
        yol.close()
        boya.color = Color.WHITE
        c.drawPath(yol, boya)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (sandikW <= 0f || sicaklik != Sicaklik.BULDUN) return false
        val ustunde = abs(e.x - sandikX) < sandikW * 0.6f && e.y > sandikY - sandikW * 0.9f && e.y < sandikY + sandikW * 0.1f
        if (!ustunde) return false
        if (e.action == MotionEvent.ACTION_UP) performClick()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        sandigaDokunuldu?.invoke()
        return true
    }

    companion object {
        /** Ekranın yarısına denk gelen açı (telefon kamerasının yatay görüşünün yaklaşık yarısı). */
        private const val GORUS = 25f
    }
}
