package com.example.ilactakip

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class AyarlarActivity : BaseActivity() {

    private lateinit var etSunucu: EditText
    private lateinit var tvTest: TextView
    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
            if (verildi) testBildirimi()
            else Toast.makeText(this, "Bildirim izni verilmedi", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ayarlar)
        menuKur()
        altCubukKur(R.id.nav_ayar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.ayarKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val bosluk = (16 * resources.displayMetrics.density).toInt()
            v.setPadding(
                bars.left + bosluk, bars.top + bosluk,
                bars.right + bosluk, bars.bottom + bosluk
            )
            insets
        }

        etSunucu = findViewById(R.id.etAyarSunucu)
        tvTest = findViewById(R.id.tvTest)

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

    private fun baglantiTest() {
        val adres = adresAl()
        tvTest.text = "Deneniyor..."
        Thread {
            val sonuc = try {
                val istemci = OkHttpClient.Builder()
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(5, TimeUnit.SECONDS)
                    .build()
                val istek = Request.Builder().url("$adres/").build()
                istemci.newCall(istek).execute().use {
                    if (it.isSuccessful) "Sunucu çalışıyor"
                    else "Sunucu cevap verdi ama hata döndürdü (${it.code})"
                }
            } catch (e: Exception) {
                "Sunucuya ulaşılamıyor: ${e.message}"
            }
            runOnUiThread { tvTest.text = sonuc }
        }.start()
    }
}