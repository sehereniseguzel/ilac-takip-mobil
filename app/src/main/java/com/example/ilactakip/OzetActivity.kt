package com.example.ilactakip

import android.content.Intent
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
    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
            if (verildi) testBildirimi()
            else Toast.makeText(this, "Bildirim izni verilmedi", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ozet)
        menuKur()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.ozetKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val bosluk = (16 * resources.displayMetrics.density).toInt()
            v.setPadding(
                bars.left + bosluk, bars.top + bosluk,
                bars.right + bosluk, bars.bottom + bosluk
            )
            insets
        }

        tvToplam = findViewById(R.id.tvToplam)
        tvKirmizi = findViewById(R.id.tvKirmizi)
        tvSari = findViewById(R.id.tvSari)
        tvYesil = findViewById(R.id.tvYesil)
        tvYakin = findViewById(R.id.tvYakin)

        findViewById<Button>(R.id.btnListe).setOnClickListener {
            startActivity(Intent(this, ListeActivity::class.java))
        }
        findViewById<Button>(R.id.btnEkle).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
        findViewById<Button>(R.id.btnAyarlar).setOnClickListener {
            startActivity(Intent(this, AyarlarActivity::class.java))
        }
        findViewById<Button>(R.id.btnTest).setOnClickListener {
            if (Bildirim.izinVar(this)) testBildirimi()
            else izinIste.launch(Manifest.permission.POST_NOTIFICATIONS)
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
        tvKirmizi.text = "Kırmızı (SKT geçmiş ya da 3 aydan az): $kirmizi"
        tvSari.text = "Sarı (3-6 ay arası): $sari"
        tvYesil.text = "Yeşil (6 aydan fazla): $yesil"

        val enYakin = hepsi
            .filter { kalanAy(it.skt) != null }
            .minByOrNull { kalanAy(it.skt)!! }
        tvYakin.text = if (enYakin == null) "Henüz ilaç yok"
        else "En yakın SKT: ${enYakin.ad} (${enYakin.skt})"
    }

    private fun testBildirimi() {
        if (!SktKontrol.kontrolEt(this)) {
            Toast.makeText(
                this, "SKT'sine 30 gün ya da daha az kalan ilaç yok", Toast.LENGTH_LONG
            ).show()
        }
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