package com.example.ilactakip

import android.content.Intent
import android.view.View
import android.graphics.Color
import android.widget.LinearLayout
import com.google.android.material.card.MaterialCardView
import android.os.Bundle
import android.Manifest
import android.widget.Toast
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Calendar

class OzetActivity : BaseActivity() {

    private val db by lazy { IlacDb(this) }
    private lateinit var tvToplam: TextView
    private lateinit var tvKirmizi: TextView
    private lateinit var tvSari: TextView
    private lateinit var tvYesil: TextView
    private lateinit var tvYakin: TextView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ozet)
        menuKur()
        altCubukKur(R.id.nav_ana)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.ozetKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, 0)
            val bosluk = (20 * resources.displayMetrics.density).toInt()
            findViewById<View>(R.id.ustAlan).setPadding(
                bosluk, bars.top + bosluk, bosluk, bosluk * 3
            )
            insets
        }

        tvToplam = findViewById(R.id.tvToplam)
        tvKirmizi = findViewById(R.id.tvKirmizi)
        tvSari = findViewById(R.id.tvSari)
        tvYesil = findViewById(R.id.tvYesil)
        tvYakin = findViewById(R.id.tvYakin)

        findViewById<TextView>(R.id.tvTumu).setOnClickListener {
            startActivity(Intent(this, ListeActivity::class.java))
        }

        val istek = PeriodicWorkRequestBuilder<SktIsi>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "skt_kontrol", ExistingPeriodicWorkPolicy.KEEP, istek
        )
    }

    override fun onResume() {
        super.onResume()
        guncelle()
    }

    private fun guncelle() {
        val hepsi = db.hepsi()
        var kirmizi = 0
        var sari = 0
        var yesil = 0
        for (ilac in hepsi) {
            val k = kalanAy(ilac.skt)
            when {
                k == null -> {}
                k < 3 -> kirmizi++
                k < 6 -> sari++
                else -> yesil++
            }
        }
        tvToplam.text = "Toplam: ${hepsi.size} ilaç"
        findViewById<TextView>(R.id.tvTarih).text =
            java.text.SimpleDateFormat("d MMMM yyyy, EEEE", java.util.Locale("tr", "TR"))
                .format(java.util.Date())
        tvKirmizi.text = "3 aydan az"
        tvSari.text = "3-6 ay"
        tvYesil.text = "6 aydan fazla"
        findViewById<TextView>(R.id.tvKirmiziSayi).text = kirmizi.toString()
        findViewById<TextView>(R.id.tvSariSayi).text = sari.toString()
        findViewById<TextView>(R.id.tvYesilSayi).text = yesil.toString()
        findViewById<DonutView>(R.id.donut).veriGir(kirmizi, sari, yesil)

        val liste = findViewById<LinearLayout>(R.id.yaklasanListe)
        liste.removeAllViews()
        val yakinlar = hepsi
            .filter { kalanAy(it.skt) != null }
            .sortedBy { kalanAy(it.skt)!! }
            .take(3)
        for (ilac in yakinlar) {
            val k = kalanAy(ilac.skt)!!
            val satir = layoutInflater.inflate(R.layout.item_yaklasan, liste, false)
            satir.findViewById<TextView>(R.id.tvAd).text = ilac.ad
            satir.findViewById<TextView>(R.id.tvDetay).text =
                "SKT ${ilac.skt}  ·  Parti ${ilac.parti}"
            val serit: Int
            val zemin: String
            val yazi: String
            when {
                k < 3 -> { serit = R.color.skt_kirmizi; zemin = "#FEE4E2"; yazi = "#A31B12" }
                k < 6 -> { serit = R.color.skt_sari; zemin = "#FEF0C7"; yazi = "#7A4A00" }
                else -> { serit = R.color.skt_yesil; zemin = "#D1FADF"; yazi = "#05603A" }
            }
            val etiket = when {
                k < 0 -> "SKT geçti"
                k == 0 -> "Bu ay"
                else -> "$k ay kaldı"
            }
            satir.findViewById<View>(R.id.seritRenk).setBackgroundColor(getColor(serit))
            satir.findViewById<MaterialCardView>(R.id.kutuEtiket)
                .setCardBackgroundColor(Color.parseColor(zemin))
            val tvEtiket = satir.findViewById<TextView>(R.id.tvEtiket)
            tvEtiket.text = etiket
            tvEtiket.setTextColor(Color.parseColor(yazi))
            liste.addView(satir)
        }

        val enYakin = hepsi
            .filter { kalanAy(it.skt) != null }
            .minByOrNull { kalanAy(it.skt)!! }
        tvYakin.text = if (enYakin == null) "Henüz ilaç yok"
        else "En yakın SKT: ${enYakin.ad} (${enYakin.skt})"
    }

    private fun kalanAy(skt: String): Int? {
        val p = skt.split("/")
        val ay = p.getOrNull(0)?.toIntOrNull() ?: return null
        val yil = p.getOrNull(1)?.toIntOrNull() ?: return null
        val bugun = Calendar.getInstance()
        val simdi = bugun.get(Calendar.YEAR) * 12 + bugun.get(Calendar.MONTH)
        return (yil * 12 + (ay - 1)) - simdi
    }
}