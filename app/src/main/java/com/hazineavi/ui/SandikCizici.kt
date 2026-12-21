package com.hazineavi.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Hazine sandığını kodla çizer (resim dosyası yok). Kapak açıklığı ve parıltı
 * parametre olduğu için aynı çizim kamerada, bırakmada ve bulmada kullanılır.
 * Tarayıcı sürümündeki docs/sandik.js ile aynı ölçüleri kullanır.
 */
object SandikCizici {

    private val TAHTA_ACIK = Color.parseColor("#A9692F")
    private val TAHTA = Color.parseColor("#8A5426")
    private val TAHTA_KOYU = Color.parseColor("#6B3F1D")
    private val CIZGI = Color.parseColor("#3B200C")
    val ALTIN = Color.parseColor("#E2AE45")
    val ALTIN_KOYU = Color.parseColor("#A8741C")
    private val IC = Color.parseColor("#241207")

    private val boya = Paint(Paint.ANTI_ALIAS_FLAG)
    private val kontur = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = CIZGI
    }
    private val dikdortgen = RectF()
    private val yol = Path()

    private fun saydam(oran: Float, r: Int, g: Int, b: Int) =
        Color.argb((oran.coerceIn(0f, 1f) * 255).roundToInt(), r, g, b)

    /**
     * Sandığı tabanının ortası (x, y) olacak şekilde çizer.
     * kapak: 0 kapalı, 1 açık. parilti: arkadaki altın ışık (0-1). aci: derece cinsinden eğim.
     */
    fun ciz(
        c: Canvas, x: Float, y: Float, w: Float,
        kapak: Float = 0f, parilti: Float = 0f, aci: Float = 0f, golge: Boolean = true
    ) {
        val h = w * 0.5f
        val lh = w * 0.34f
        val cizgi = max(1f, w * 0.016f)
        c.save()
        c.translate(x, y)

        if (parilti > 0f) {
            boya.shader = RadialGradient(
                0f, -h * 0.9f, w * 1.15f,
                saydam(0.6f * parilti, 255, 206, 96), saydam(0f, 255, 206, 96), Shader.TileMode.CLAMP
            )
            c.drawCircle(0f, -h * 0.9f, w * 1.15f, boya)
            boya.shader = null
        }
        if (golge) {
            boya.color = saydam(0.28f, 0, 0, 0)
            dikdortgen.set(-w * 0.56f, -w * 0.07f, w * 0.56f, w * 0.07f)
            c.drawOval(dikdortgen, boya)
        }
        c.rotate(aci)
        kontur.strokeWidth = cizgi

        // İç kısım ve altınların ışığı (kapak açıldıkça görünür)
        val ag = lh * 0.6f * kapak
        if (kapak > 0f) {
            boya.color = IC
            c.drawRect(-w * 0.47f, -h - ag, w * 0.47f, -h + 2f, boya)
            boya.shader = RadialGradient(
                0f, -h, w * 0.5f,
                saydam(0.95f * kapak.coerceAtMost(1f), 255, 224, 140), saydam(0f, 255, 190, 70),
                Shader.TileMode.CLAMP
            )
            val ry = ag * 0.7f + 1f
            dikdortgen.set(-w * 0.44f, -h - ag * 0.2f - ry, w * 0.44f, -h - ag * 0.2f + ry)
            c.drawArc(dikdortgen, 180f, 180f, true, boya)
            boya.shader = null
        }

        // Gövde
        val kose = w * 0.035f
        val govde = RectF(-w / 2, -h, w / 2, 0f)
        boya.shader = LinearGradient(0f, -h, 0f, 0f, TAHTA_ACIK, TAHTA_KOYU, Shader.TileMode.CLAMP)
        c.drawRoundRect(govde, kose, kose, boya)
        boya.shader = null
        c.save()
        c.clipRect(govde)
        val tahtaCizgisi = Paint(kontur).apply { color = saydam(0.35f, 40, 18, 4) }
        for (k in floatArrayOf(0.36f, 0.68f)) c.drawLine(-w / 2, -h * k, w / 2, -h * k, tahtaCizgisi)
        bantlar(c, w, -h, 0f)
        c.restore()
        c.drawRoundRect(govde, kose, kose, kontur)

        // Kapak: arka menteşeden kalkar, açıldıkça alt yüzü görünür
        val basik = 1f - 0.5f * kapak.coerceAtMost(1.1f)
        c.save()
        c.translate(0f, -h - ag)
        c.scale(1f, basik)
        yol.reset()
        yol.moveTo(-w / 2, 0f)
        yol.lineTo(-w / 2, -lh * 0.42f)
        yol.cubicTo(-w / 2, -lh * 1.12f, w / 2, -lh * 1.12f, w / 2, -lh * 0.42f)
        yol.lineTo(w / 2, 0f)
        yol.close()
        boya.shader = LinearGradient(0f, -lh, 0f, 0f, TAHTA_ACIK, TAHTA, Shader.TileMode.CLAMP)
        c.drawPath(yol, boya)
        boya.shader = null
        c.save()
        c.clipPath(yol)
        bantlar(c, w, -lh, 0f)
        boya.color = ALTIN_KOYU
        c.drawRect(-w / 2, -lh * 0.12f, w / 2, 0f, boya)
        if (kapak > 0f) {
            boya.color = saydam(0.55f * kapak, 36, 18, 7)
            c.drawRect(-w, -lh * 2, w, 0f, boya)
        }
        c.restore()
        kontur.strokeWidth = cizgi / max(0.5f, basik)
        c.drawPath(yol, kontur)
        c.restore()
        kontur.strokeWidth = cizgi

        // Kilit (kapak kapalıyken)
        if (kapak < 0.5f) {
            val gorunurluk = ((1f - kapak * 2f) * 255).roundToInt()
            val ky = -h - w * 0.03f
            boya.color = ALTIN
            boya.alpha = gorunurluk
            kontur.alpha = gorunurluk
            dikdortgen.set(-w * 0.075f, ky, w * 0.075f, ky + w * 0.17f)
            c.drawRoundRect(dikdortgen, w * 0.025f, w * 0.025f, boya)
            c.drawRoundRect(dikdortgen, w * 0.025f, w * 0.025f, kontur)
            boya.color = IC
            boya.alpha = gorunurluk
            c.drawCircle(0f, ky + w * 0.065f, w * 0.022f, boya)
            yol.reset()
            yol.moveTo(-w * 0.014f, ky + w * 0.07f)
            yol.lineTo(w * 0.014f, ky + w * 0.07f)
            yol.lineTo(0f, ky + w * 0.125f)
            yol.close()
            c.drawPath(yol, boya)
            kontur.alpha = 255
        }
        c.restore()
    }

    private fun bantlar(c: Canvas, w: Float, ust: Float, alt: Float) {
        boya.shader = LinearGradient(
            -w / 2, 0f, w / 2, 0f,
            intArrayOf(ALTIN_KOYU, ALTIN, ALTIN_KOYU), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
        for (x in floatArrayOf(-0.36f, 0.28f)) c.drawRect(w * x, ust, w * x + w * 0.08f, alt, boya)
        boya.shader = null
    }
}
