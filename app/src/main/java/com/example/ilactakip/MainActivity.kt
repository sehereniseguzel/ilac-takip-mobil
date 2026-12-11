package com.example.ilactakip

import androidx.core.content.FileProvider
import java.io.File
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.view.View
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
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
    private var sonGtin: String? = null
    private var adTabloda = false
    private var basarisiz = 0
    private var yaziModu = false
    private lateinit var btnTekrar: Button
    private lateinit var btnYazi: Button
    private val db by lazy { IlacDb(this) }

    private val fotoSec =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) gonder(uri)
        }

    private var cekilenUri: Uri? = null

    private val fotoCek =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { basarili ->
            if (basarili) cekilenUri?.let { gonder(it) }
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
        getSharedPreferences("ayarlar", MODE_PRIVATE)
            .getString("sunucu", null)?.let { etSunucu.setText(it) }
        tvSonuc = findViewById(R.id.tvSonuc)
        etAd = findViewById(R.id.etAd)
        etSkt = findViewById(R.id.etSkt)
        etParti = findViewById(R.id.etParti)
        findViewById<Button>(R.id.btnSec).setOnClickListener {
            fotoSec.launch("image/*")
        }
        findViewById<Button>(R.id.btnCek).setOnClickListener {
            val dosya = File.createTempFile("karekod", ".jpg", cacheDir)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", dosya)
            cekilenUri = uri
            fotoCek.launch(uri)
        }
        findViewById<Button>(R.id.btnKaydet).setOnClickListener { kaydet() }
        findViewById<Button>(R.id.btnListe).setOnClickListener {
            startActivity(Intent(this, ListeActivity::class.java))
        }
        btnTekrar = findViewById(R.id.btnTekrar)
        btnYazi = findViewById(R.id.btnYazi)
        btnTekrar.setOnClickListener {
            findViewById<Button>(R.id.btnCek).performClick()
        }
        btnYazi.setOnClickListener {
            yaziModu = true
            val dosya = File.createTempFile("karekod", ".jpg", cacheDir)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", dosya)
            cekilenUri = uri
            fotoCek.launch(uri)
        }
        findViewById<Button>(R.id.btnAnaSayfa).setOnClickListener {
            val i = Intent(this, OzetActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(i)
        }
    }

    override fun onResume() {
        super.onResume()
        val adlar = db.hepsi().map { it.ad }.distinct().sorted()
        (etAd as AutoCompleteTextView).setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, adlar)
        )
    }

    override fun onPause() {
        super.onPause()
        getSharedPreferences("ayarlar", MODE_PRIVATE).edit()
            .putString("sunucu", etSunucu.text.toString().trim())
            .apply()
    }

    private fun gonder(uri: Uri) {
        tvSonuc.text = "Gönderiliyor..."
        val yazi = yaziModu
        yaziModu = false
        val adres = etSunucu.text.toString().trim().trimEnd('/') +
                (if (yazi) "/skt" else "/karekod")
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
            runOnUiThread { if (yazi) yaziSonucuIsle(sonuc) else sonucuIsle(sonuc) }
        }.start()
    }

    private fun kucultVeSikistir(uri: Uri): ByteArray {
        val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, sinir)
        }
        var ornek = 1
        while (maxOf(sinir.outWidth, sinir.outHeight) / (ornek * 2) >= 3000) ornek *= 2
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
                sonGtin = j.getString("gtin")
                adTabloda = ad.isNotEmpty()
                basarisiz = 0
                tvSonuc.text = if (ad.isEmpty())
                    "İlaç tabloda yok, adını yazın"
                else
                    "Karekod okundu, bilgileri kontrol edin"
            } else {
                sonGtin = null
                basarisiz++
                tvSonuc.text = "Okunamadı: " + j.optString("neden", "bilinmeyen sebep")
            }
        } catch (e: Exception) {
            tvSonuc.text = cevap
        }
        yedekDugmeleriniGuncelle()
    }

    private fun yaziSonucuIsle(cevap: String) {
        sonGtin = "YAZI-" + System.currentTimeMillis()
        adTabloda = true
        etAd.setText("")
        etParti.setText("")
        try {
            val j = JSONObject(cevap)
            if (j.optString("durum") == "okundu") {
                val skt = j.getString("skt")
                etSkt.setText(skt)
                tvSonuc.text = "SKT yazıdan okundu: $skt. İlaç adını ve parti no'yu yazın, tarihi kontrol edin"
            } else {
                etSkt.setText("")
                tvSonuc.text = "SKT yazıdan okunamadı. Bilgileri elle yazıp kaydedebilirsiniz"
            }
        } catch (e: Exception) {
            tvSonuc.text = cevap
        }
    }

    private fun yedekDugmeleriniGuncelle() {
        btnTekrar.visibility = if (basarisiz == 1) View.VISIBLE else View.GONE
        btnYazi.visibility = if (basarisiz >= 1) View.VISIBLE else View.GONE
    }
    private fun kaydet() {
        val gtin = sonGtin
        val ad = etAd.text.toString().trim()
        val skt = etSkt.text.toString().trim()
        val parti = etParti.text.toString().trim()
        if (gtin == null) {
            tvSonuc.text = "Önce bir karekod okutun"
            return
        }
        if (ad.isEmpty()) {
            tvSonuc.text = "İlaç adını yazın"
            return
        }

        if (!Regex("^(0[1-9]|1[0-2])/20\\d{2}$").matches(skt)) {
            tvSonuc.text = "SKT şu biçimde olmalı: 07/2028"
            return
        }

        val yeni = db.ekle(gtin, ad, skt, parti)
        val telefonMesaji = if (yeni)
            "Telefona kaydedildi (toplam ${db.hepsi().size} ilaç)"
        else
            "Bu ilaç (aynı parti) zaten telefonda kayıtlı"

        if (adTabloda) {
            tvSonuc.text = telefonMesaji
            return
        }

        tvSonuc.text = telefonMesaji + "\nİlaç adı sunucuya gönderiliyor..."
        val adres = etSunucu.text.toString().trim().trimEnd('/') + "/ilac-adi"
        Thread {
            val cevap = try {
                val json = JSONObject().put("gtin", gtin).put("ad", ad).toString()
                val istek = Request.Builder().url(adres)
                    .post(json.toRequestBody("application/json".toMediaType()))
                    .build()
                val govde = istemci.newCall(istek).execute().use { it.body?.string() ?: "" }
                when (JSONObject(govde).optString("durum")) {
                    "kaydedildi" -> {
                        adTabloda = true
                        "İlaç adı öğrenildi, bir dahaki sefere otomatik gelecek"
                    }
                    "zaten_kayitli" -> "İlaç adı sunucuda zaten kayıtlı"
                    else -> "Hata: " + govde
                }
            } catch (e: Exception) {
                "Sunucuya gönderilemedi: ${e.message}"
            }
            runOnUiThread { tvSonuc.text = telefonMesaji + "\n" + cevap }
        }.start()
    }
}