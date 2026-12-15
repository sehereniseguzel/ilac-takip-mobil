package com.example.ilactakip

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

class DonutView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private var kirmizi = 0
    private var sari = 0
    private var yesil = 0

    private val halka = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val yazi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    fun veriGir(k: Int, s: Int, y: Int) {
        kirmizi = k
        sari = s
        yesil = y
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = resources.displayMetrics.density
        val w = width.toFloat()
        val h = height.toFloat()
        val kalinlik = 12 * d
        halka.strokeWidth = kalinlik
        val cap = minOf(w, h) - kalinlik
        val sol = (w - cap) / 2
        val ust = (h - cap) / 2
        val alan = RectF(sol, ust, sol + cap, ust + cap)

        halka.color = ContextCompat.getColor(context, R.color.ilac_cizgi)
        canvas.drawArc(alan, 0f, 360f, false, halka)

        val toplam = kirmizi + sari + yesil
        if (toplam > 0) {
            val dilimler = listOf(
                kirmizi to R.color.skt_kirmizi,
                sari to R.color.skt_sari,
                yesil to R.color.skt_yesil
            ).filter { it.first > 0 }
            val bosluk = if (dilimler.size > 1) 3f else 0f
            var baslangic = -90f
            for ((adet, renk) in dilimler) {
                val aci = 360f * adet / toplam
                halka.color = ContextCompat.getColor(context, renk)
                canvas.drawArc(alan, baslangic, aci - bosluk, false, halka)
                baslangic += aci
            }
        }

        yazi.typeface = Typeface.DEFAULT_BOLD
        yazi.textSize = 30 * d
        yazi.color = ContextCompat.getColor(context, R.color.ilac_yazi)
        canvas.drawText(toplam.toString(), w / 2, h / 2 + 6 * d, yazi)

        yazi.typeface = Typeface.DEFAULT
        yazi.textSize = 12 * d
        yazi.color = ContextCompat.getColor(context, R.color.ilac_yazi_soluk)
        canvas.drawText("ilaç", w / 2, h / 2 + 24 * d, yazi)
    }
}