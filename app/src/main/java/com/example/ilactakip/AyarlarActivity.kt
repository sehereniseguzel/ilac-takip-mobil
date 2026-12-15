package com.example.ilactakip

import android.Manifest
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class AyarlarActivity : BaseActivity() {

    private lateinit var etSunucu: EditText
    private lateinit var tvTest: TextView
    private lateinit var kutuTest: MaterialCardView
    private lateinit var ikonTest: ImageView
    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
            if (verildi) testBildirimi()
            else Toast.makeText(this, "Bildirim izni verilmedi", Toast.LENGTH_LONG).show()
        }

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ayarlar)
        altCubukKur(R.id.nav_ayar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.ayarKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, 0)
            val b = dp(20)
            findViewById<View>(R.id.ustAlan).setPadding(b, bars.top + b, b, b)
            insets
        }

        etSunucu = findViewById(R.id.etAyarSunucu)
        tvTest = findViewById(R.id.tvTest)
        kutuTest = findViewById(R.id.kutuTest)
        ikonTest = findViewById(R.id.ikonTest)

        val kayitli = getSharedPreferences("ayarlar", MODE_PRIVATE).getString("sunucu", null)
        etSunucu.setText(kayitli ?: "http://")

        findViewById<Button>(R.id.btnAyarKaydet).setOnClickListener {
            val adres = adresAl()
            if (!adres.startsWith("http://") && !adres.startsWith("https://")) {
                Toast.makeText(this, "Adres http:// ile başlamalı", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            getSharedPreferences("ayarlar", MODE_PRIVATE).edit()
                .putString("sunucu", adres).apply()
            Toast.makeText(this, "Kaydedildi", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnTest).setOnClickListener { baglantiTest() }
        findViewById<Button>(R.id.btnBildirim).setOnClickListener {
            if (Bildirim.izinVar(this)) testBildirimi()
            else izinIste.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun testBildirimi() {
        if (!SktKontrol.kontrolEt(this)) {
            Toast.makeText(
                this, "SKT'sine 30 gün ya da daha az kalan ilaç yok", Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun adresAl() = etSunucu.text.toString().trim().trimEnd('/')

    // Test sonucu kutusu: normalde yeşil, sorunda sarı
    private fun testYaz(metin: String, uyari: Boolean = false) {
        kutuTest.visibility = View.VISIBLE
        tvTest.text = metin
        if (uyari) {
            kutuTest.setCardBackgroundColor(Color.parseColor("#FEF0C7"))
            kutuTest.strokeColor = Color.parseColor("#FEDF89")
            ikonTest.setImageResource(R.drawable.ic_uyari)
            ikonTest.imageTintList = ColorStateList.valueOf(Color.parseColor("#7A4A00"))
            tvTest.setTextColor(Color.parseColor("#7A4A00"))
        } else {
            kutuTest.setCardBackgroundColor(getColor(R.color.ilac_ana_acik))
            kutuTest.strokeColor = getColor(R.color.ilac_cizgi)
            ikonTest.setImageResource(R.drawable.ic_tik_daire)
            ikonTest.imageTintList = ColorStateList.valueOf(getColor(R.color.ilac_ana))
            tvTest.setTextColor(getColor(R.color.ilac_yazi))
        }
    }

    private fun baglantiTest() {
        val adres = adresAl()
        testYaz("Deneniyor...")
        Thread {
            var sorun = false
            val sonuc = try {
                val istemci = OkHttpClient.Builder()
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(5, TimeUnit.SECONDS)
                    .build()
                val istek = Request.Builder().url("$adres/").build()
                istemci.newCall(istek).execute().use {
                    if (it.isSuccessful) "Sunucu çalışıyor"
                    else {
                        sorun = true
                        "Sunucu cevap verdi ama hata döndürdü (${it.code})"
                    }
                }
            } catch (e: Exception) {
                sorun = true
                "Sunucuya ulaşılamıyor: ${e.message}"
            }
            runOnUiThread { testYaz(sonuc, sorun) }
        }.start()
    }
}