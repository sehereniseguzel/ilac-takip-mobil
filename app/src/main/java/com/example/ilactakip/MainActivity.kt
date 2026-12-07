package com.example.ilactakip

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private val istemci = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private lateinit var etSunucu: EditText
    private lateinit var tvSonuc: TextView

    private lateinit var etAd: EditText

    private lateinit var etSkt: EditText

    private lateinit var etParti: EditText

    private val fotoSec =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) gonder(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val bosluk = (16 * resources.displayMetrics.density).toInt()
            v.setPadding(
                bars.left + bosluk, bars.top + bosluk,
                bars.right + bosluk, bars.bottom + bosluk
            )
            insets
        }

        etSunucu = findViewById(R.id.etSunucu)
        tvSonuc = findViewById(R.id.tvSonuc)
        etAd = findViewById(R.id.etAd)
        etSkt = findViewById(R.id.etSkt)
        etParti = findViewById(R.id.etParti)
        findViewById<Button>(R.id.btnSec).setOnClickListener {
            fotoSec.launch("image/*")
        }
    }

    private fun gonder(uri: Uri) {
        tvSonuc.text = "Gönderiliyor..."
        val adres = etSunucu.text.toString().trim().trimEnd('/') + "/karekod"
        Thread {
            val sonuc = try {
                val bytes = kucultVeSikistir(uri)
                val govde = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "dosya", "foto.jpg",
                        bytes.toRequestBody("image/jpeg".toMediaType())
                    )
                    .build()
                val istek = Request.Builder().url(adres).post(govde).build()
                istemci.newCall(istek).execute().use { it.body?.string() ?: "Boş cevap" }
            } catch (e: Exception) {
                "Hata: ${e.message}"
            }
            runOnUiThread { sonucuIsle(sonuc) }
        }.start()
    }

    private fun kucultVeSikistir(uri: Uri): ByteArray {
        val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, sinir)
        }
        var ornek = 1
        while (maxOf(sinir.outWidth, sinir.outHeight) / (ornek * 2) >= 1600) ornek *= 2
        val secenek = BitmapFactory.Options().apply { inSampleSize = ornek }
        val bmp = contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, secenek)
        }!!
        val cikis = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, cikis)
        return cikis.toByteArray()
    }

    private fun sonucuIsle(cevap: String) {
        try {
            val j = JSONObject(cevap)
            if (j.optString("durum") == "okundu") {
                val ad = if (j.isNull("ad")) "" else j.getString("ad")
                etAd.setText(ad)
                etSkt.setText(j.getString("skt"))
                etParti.setText(j.getString("parti"))
                tvSonuc.text = if (ad.isEmpty())
                    "İlaç tabloda yok, adını yazın"
                else
                    "Karekod okundu, bilgileri kontrol edin"
            } else {
                tvSonuc.text = "Okunamadı: " + j.optString("neden", "bilinmeyen sebep")
            }
        } catch (e: Exception) {
            tvSonuc.text = cevap
        }
    }
}