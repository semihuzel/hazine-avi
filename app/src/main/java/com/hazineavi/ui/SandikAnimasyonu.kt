package com.hazineavi.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ekranı kaplayan kısa sandık animasyonu.
 * ACILIS: sandık düşer, sallanır, kapağı açılır, altınlar saçılır (hazine bulununca).
 * GOMME: açık sandığa mesaj girer, kapak kapanır, sandık toprağa gömülür (hazine bırakılınca).
 * Sistemde animasyonlar kapalıysa ValueAnimator hemen biter ve animasyon atlanır.
 */
class SandikAnimasyonu private constructor(
    context: Context,
    private val tur: Tur,
    private val bitti: () -> Unit
) : View(context) {

    enum class Tur(val sureMs: Long, val yazi: String, val yaziBasi: Float) {
        ACILIS(2900, "Hazineyi buldun!", 0.5f),
        GOMME(2600, "Hazine gömüldü", 0.76f)
    }

    private class Parca(
        val tur: Int, val vx: Float, val vy: Float, val don0: Float, val donHiz: Float,
        val gecikme: Float, val renk: Int, val r: Float
    )

    private var t = 0f
    private var kapandi = false
    private val boya = Paint(Paint.ANTI_ALIAS_FLAG)
    private val yaziBoya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFF3C4")
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 28f, resources.displayMetrics)
    }
    private val yol = Path()
    private val dikdortgen = RectF()
    private val parcalar: List<Parca>
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = tur.sureMs
        interpolator = LinearInterpolator()
        addUpdateListener {
            t = it.animatedValue as Float
            alpha = 1f - aralik(t, 0.86f, 1f)
            invalidate()
        }
        addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) = kapat()
        })
    }

    init {
        val r = Random(7)
        val adet = if (tur == Tur.ACILIS) 34 else 26
        val toprakRenk = intArrayOf(Color.parseColor("#6B4A2A"), Color.parseColor("#8A6A44"), Color.parseColor("#4E331B"))
        parcalar = List(adet) { i ->
            val a = -PI.toFloat() / 2 + (r.nextFloat() - 0.5f) * 2.2f
            val hiz = 0.55f + r.nextFloat() * 0.9f
            Parca(
                tur = if (tur == Tur.GOMME) 2 else if (i % 3 == 0) 1 else 0,
                vx = cos(a) * hiz, vy = sin(a) * hiz,
                don0 = r.nextFloat() * 6, donHiz = (r.nextFloat() - 0.5f) * 14, gecikme = r.nextFloat() * 0.08f,
                renk = toprakRenk[i % 3], r = (2 + r.nextFloat() * 4) * resources.displayMetrics.density / 2
            )
        }
        isClickable = true
        setOnClickListener { kapat() }
        contentDescription = tur.yazi
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private fun basla() {
        announceForAccessibility(tur.yazi)
        animator.start()
    }

    private fun kapat() {
        if (kapandi) return
        kapandi = true
        animator.cancel()
        (parent as? ViewGroup)?.removeView(this)
        bitti()
    }

    override fun onDraw(c: Canvas) {
        val W = width.toFloat()
        val H = height.toFloat()
        if (tur == Tur.ACILIS) acilis(c, W, H) else gomme(c, W, H)
        if (t > tur.yaziBasi) c.drawText(tur.yazi, W / 2, H * 0.78f, yaziBoya)
    }

    private fun karartma(c: Canvas, oran: Float) = c.drawColor(Color.argb((oran * 255).roundToInt(), 10, 14, 12))

    private fun acilis(c: Canvas, W: Float, H: Float) {
        val w = min(W * 0.62f, 300 * resources.displayMetrics.density)
        val cx = W / 2
        val zemin = H * 0.6f
        karartma(c, 0.88f * yumusak(aralik(t, 0f, 0.12f)))
        val dus = sekme(aralik(t, 0f, 0.2f))
        val y = zemin - (1 - dus) * (zemin + w)
        val salla = aralik(t, 0.2f, 0.42f)
        val aci = if (salla > 0 && salla < 1) sin(salla * PI.toFloat() * 6) * 5.2f * (1 - salla * 0.5f) else 0f
        val ac = geriTep(aralik(t, 0.42f, 0.56f))
        val isik = aralik(t, 0.42f, 0.6f)
        if (isik > 0) isinlar(c, cx, zemin - w * 0.5f, max(W, H), t * 126f, isik)
        SandikCizici.ciz(c, cx, y, w, kapak = ac.coerceIn(0f, 1.08f), parilti = 0.3f * salla + 0.7f * isik, aci = aci)
        val p = aralik(t, 0.44f, 1f)
        if (p > 0) for (q in parcalar) {
            val s = max(0f, p - q.gecikme) * 2.9f
            val x = cx + q.vx * s * w * 0.95f
            val yy = zemin - w * 0.55f + q.vy * s * w * 1.25f + s * s * w * 0.42f
            parcaCiz(c, q, x, yy, q.don0 + q.donHiz * s * 0.2f, 1 - aralik(p, 0.7f, 1f), w)
        }
    }

    private fun gomme(c: Canvas, W: Float, H: Float) {
        val w = min(W * 0.58f, 280 * resources.displayMetrics.density)
        val cx = W / 2
        val zemin = H * 0.6f
        karartma(c, 0.92f * yumusak(aralik(t, 0f, 0.1f)))
        boya.color = Color.parseColor("#4A2F1A")
        c.drawRect(0f, zemin, W, H, boya)
        boya.color = Color.parseColor("#5E3D22")
        dikdortgen.set(cx - w * 0.75f, zemin - w * 0.1f, cx + w * 0.75f, zemin + w * 0.1f)
        c.drawOval(dikdortgen, boya)

        val gir = geriTep(aralik(t, 0f, 0.16f))
        val not = aralik(t, 0.14f, 0.36f)
        val kapan = yumusak(aralik(t, 0.36f, 0.48f))
        val bat = aralik(t, 0.52f, 0.8f)
        val y = zemin + bat * bat * w
        c.save()
        c.clipRect(0f, 0f, W, zemin + w * 0.02f)
        c.save()
        c.translate(cx, y)
        c.scale(gir, gir)
        SandikCizici.ciz(c, 0f, 0f, w, kapak = 1 - kapan, parilti = 0.5f * (1 - bat), golge = bat < 0.05f)
        c.restore()
        c.restore()

        // Mesaj kâğıdı sandığa uçar
        if (not > 0 && not < 1) {
            val nx = cx + (1 - not) * w * 0.9f
            val ny = zemin - w * 0.7f - sin(not * PI.toFloat()) * w * 0.45f + not * w * 0.2f
            c.save()
            c.translate(nx, ny)
            c.rotate((1 - not) * 69f)
            c.scale(1 - not * 0.6f, 1 - not * 0.6f)
            dikdortgen.set(-w * 0.13f, -w * 0.08f, w * 0.13f, w * 0.08f)
            boya.color = Color.parseColor("#F4E6C4")
            c.drawRoundRect(dikdortgen, w * 0.02f, w * 0.02f, boya)
            boya.style = Paint.Style.STROKE
            boya.strokeWidth = 2 * resources.displayMetrics.density
            boya.color = Color.parseColor("#8A6A44")
            c.drawRoundRect(dikdortgen, w * 0.02f, w * 0.02f, boya)
            boya.style = Paint.Style.FILL
            boya.color = Color.parseColor("#C0392B")
            c.drawCircle(0f, 0f, w * 0.028f, boya)
            c.restore()
        }

        // Toprak saçılır
        val p = aralik(t, 0.5f, 0.85f)
        if (p > 0 && p < 1) for (q in parcalar) {
            val s = max(0f, p - q.gecikme) * 2.2f
            parcaCiz(c, q, cx + q.vx * s * w * 0.8f, zemin + q.vy * s * w * 0.8f + s * s * w * 0.6f, 0f, 1 - p, w)
        }

        // Tümsek ve çarpı işareti
        val isaret = yumusak(aralik(t, 0.78f, 0.9f))
        if (isaret > 0) {
            boya.color = Color.parseColor("#6E4A2A")
            dikdortgen.set(cx - w * 0.42f * isaret, zemin - w * 0.12f * isaret, cx + w * 0.42f * isaret, zemin + w * 0.12f * isaret)
            c.drawArc(dikdortgen, 180f, 180f, true, boya)
            boya.style = Paint.Style.STROKE
            boya.strokeCap = Paint.Cap.ROUND
            boya.strokeWidth = w * 0.045f
            boya.color = Color.parseColor("#C0392B")
            val r = w * 0.13f * isaret
            val my = zemin - w * 0.05f
            c.drawLine(cx - r, my - r * 0.45f, cx + r, my + r * 0.45f, boya)
            c.drawLine(cx + r, my - r * 0.45f, cx - r, my + r * 0.45f, boya)
            boya.style = Paint.Style.FILL
        }
    }

    private fun isinlar(c: Canvas, x: Float, y: Float, r: Float, aci: Float, guc: Float) {
        c.save()
        c.translate(x, y)
        c.rotate(aci)
        boya.color = Color.argb((0.22f * guc * 255).roundToInt(), 255, 206, 96)
        repeat(12) {
            c.rotate(30f)
            yol.reset()
            yol.moveTo(0f, 0f)
            yol.lineTo(r, -r * 0.13f)
            yol.lineTo(r, r * 0.13f)
            yol.close()
            c.drawPath(yol, boya)
        }
        c.restore()
    }

    private fun parcaCiz(c: Canvas, q: Parca, x: Float, y: Float, don: Float, saydamlik: Float, w: Float) {
        c.save()
        c.translate(x, y)
        c.rotate(Math.toDegrees(don.toDouble()).toFloat())
        val a = (saydamlik.coerceIn(0f, 1f) * 255).roundToInt()
        when (q.tur) {
            0 -> { // altın para, dönerken incelir
                val r = w * 0.055f
                c.scale(abs(cos(don * 2)) * 0.8f + 0.2f, 1f)
                boya.color = SandikCizici.ALTIN_KOYU
                boya.alpha = a
                c.drawCircle(0f, 0f, r, boya)
                boya.color = SandikCizici.ALTIN
                boya.alpha = a
                c.drawCircle(0f, 0f, r * 0.75f, boya)
            }
            1 -> { // parıltı yıldızı
                val r = w * 0.05f
                boya.color = Color.parseColor("#FFF3C4")
                boya.alpha = a
                yol.reset()
                for (i in 0 until 8) {
                    val aci = i * PI / 4
                    val rr = if (i % 2 == 1) r * 0.3f else r
                    val px = (cos(aci) * rr).toFloat()
                    val py = (sin(aci) * rr).toFloat()
                    if (i == 0) yol.moveTo(px, py) else yol.lineTo(px, py)
                }
                yol.close()
                c.drawPath(yol, boya)
            }
            else -> { // toprak
                boya.color = q.renk
                boya.alpha = a
                c.drawCircle(0f, 0f, q.r, boya)
            }
        }
        boya.alpha = 255
        c.restore()
    }

    companion object {
        /** Animasyonu etkinliğin üstünde oynatır, bitince (ya da dokununca) bitti çağrılır. */
        fun oynat(etkinlik: Activity, tur: Tur, bitti: () -> Unit) {
            val gorunum = SandikAnimasyonu(etkinlik, tur, bitti)
            etkinlik.addContentView(
                gorunum,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
            gorunum.basla()
        }

        internal fun aralik(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
        internal fun yumusak(x: Float) = 1 - (1 - x).pow(3)
        internal fun geriTep(x: Float): Float {
            val c = 1.7f
            return 1 + (c + 1) * (x - 1).pow(3) + c * (x - 1).pow(2)
        }

        internal fun sekme(girdi: Float): Float {
            val n = 7.5625f
            val d = 2.75f
            var x = girdi
            return when {
                x < 1 / d -> n * x * x
                x < 2 / d -> { x -= 1.5f / d; n * x * x + 0.75f }
                x < 2.5f / d -> { x -= 2.25f / d; n * x * x + 0.9375f }
                else -> { x -= 2.625f / d; n * x * x + 0.984375f }
            }
        }
    }
}
