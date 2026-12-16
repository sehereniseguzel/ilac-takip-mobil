package com.example.ilactakip

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

class MainActivity : BaseActivity() {

    private val istemci = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private lateinit var etSunucu: EditText
    private lateinit var tvSonuc: TextView
    private lateinit var kutuSonuc: MaterialCardView
    private lateinit var ikonSonuc: ImageView
    private lateinit var etAd: EditText
    private lateinit var etSkt: EditText
    private lateinit var etParti: EditText
    private var sonGtin: String? = null
    private var adTabloda = false
    private var basarisiz = 0
    private var yaziModu = false
    private lateinit var btnTekrar: Button
    private lateinit var btnYazi: Button
    private lateinit var btnAyarAc: Button
    private val db by lazy { IlacDb(this) }

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    private val fotoSec =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) gonder(uri)
        }

    private var cekilenUri: Uri? = null

    private val fotoCek =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { basarili ->
            if (basarili) cekilenUri?.let { gonder(it) }
        }

    // Kamera izni: önce izin sorulur, verilirse bekleyen iş yapılır
    private var izinSonrasi: (() -> Unit)? = null

    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
            if (verildi) izinSonrasi?.invoke()
            else Toast.makeText(this, "Kamera izni verilmedi", Toast.LENGTH_LONG).show()
            izinSonrasi = null
        }

    private val taramaSonuc =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { sonuc ->
            if (sonuc.resultCode == RESULT_OK) {
                sonuc.data?.getStringExtra("karekod")?.let { karekoduIsle(it) }
            }
        }

    private fun kameraIzniylle(islem: () -> Unit) {
        val izinVar = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (izinVar) {
            islem()
        } else {
            izinSonrasi = islem
            izinIste.launch(Manifest.permission.CAMERA)
        }
    }

    private fun fotoCekBaslat() {
        val dosya = File.createTempFile("karekod", ".jpg", cacheDir)
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", dosya)
        cekilenUri = uri
        fotoCek.launch(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        altCubukKur(R.id.nav_ekle)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, 0)
            val b = dp(20)
            findViewById<View>(R.id.ustAlan).setPadding(b, bars.top + b, b, b)
            insets
        }

        etSunucu = findViewById(R.id.etSunucu)
        getSharedPreferences("ayarlar", MODE_PRIVATE)
            .getString("sunucu", null)?.let { etSunucu.setText(it) }
        tvSonuc = findViewById(R.id.tvSonuc)
        kutuSonuc = findViewById(R.id.kutuSonuc)
        ikonSonuc = findViewById(R.id.ikonSonuc)
        etAd = findViewById(R.id.etAd)
        etSkt = findViewById(R.id.etSkt)
        etParti = findViewById(R.id.etParti)
        findViewById<Button>(R.id.btnSec).setOnClickListener {
            fotoSec.launch("image/*")
        }
        findViewById<Button>(R.id.btnCek).setOnClickListener {
            kameraIzniylle { fotoCekBaslat() }
        }
        findViewById<Button>(R.id.btnCanli).setOnClickListener {
            kameraIzniylle {
                taramaSonuc.launch(Intent(this, TaramaActivity::class.java))
            }
        }
        findViewById<Button>(R.id.btnKaydet).setOnClickListener { kaydet() }
        btnTekrar = findViewById(R.id.btnTekrar)
        btnYazi = findViewById(R.id.btnYazi)
        btnAyarAc = findViewById(R.id.btnAyarAc)
        btnAyarAc.setOnClickListener {
            startActivity(Intent(this, AyarlarActivity::class.java))
        }
        btnTekrar.setOnClickListener {
            findViewById<Button>(R.id.btnCek).performClick()
        }
        btnYazi.setOnClickListener {
            yaziModu = true
            kameraIzniylle { fotoCekBaslat() }
        }
    }

    override fun onResume() {
        super.onResume()
        getSharedPreferences("ayarlar", MODE_PRIVATE).getString("sunucu", null)
            ?.let { etSunucu.setText(it) }
        val adlar = db.hepsi().map { it.ad }.distinct().sorted()
        (etAd as AutoCompleteTextView).setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, adlar)
        )
    }

    // Durum kutusu: normalde yeşil, uyarıda sarı
    private fun sonucYaz(metin: String, uyari: Boolean = false) {
        tvSonuc.text = metin
        if (uyari) {
            kutuSonuc.setCardBackgroundColor(Color.parseColor("#FEF0C7"))
            kutuSonuc.strokeColor = Color.parseColor("#FEDF89")
            ikonSonuc.imageTintList = ColorStateList.valueOf(Color.parseColor("#7A4A00"))
            tvSonuc.setTextColor(Color.parseColor("#7A4A00"))
        } else {
            kutuSonuc.setCardBackgroundColor(getColor(R.color.ilac_ana_acik))
            kutuSonuc.strokeColor = getColor(R.color.ilac_cizgi)
            ikonSonuc.imageTintList = ColorStateList.valueOf(getColor(R.color.ilac_ana))
            tvSonuc.setTextColor(getColor(R.color.ilac_yazi))
        }
    }

    // ---- Canlı kameradan gelen karekod ----

    private fun gs1Coz(ham: String): Map<String, String>? {
        val metin = ham.removePrefix("]d2").trimStart('\u001d')
        if (metin.contains("(01)")) {
            return Regex("\\((\\d{2})\\)([^(]*)").findAll(metin)
                .associate { it.groupValues[1] to it.groupValues[2] }
        }
        val gs = '\u001d'
        val sonuc = mutableMapOf<String, String>()
        var i = 0
        while (i + 2 <= metin.length) {
            val ai = metin.substring(i, i + 2)
            i += 2
            when (ai) {
                "01" -> {
                    if (i + 14 > metin.length) return null
                    sonuc[ai] = metin.substring(i, i + 14)
                    i += 14
                }
                "17" -> {
                    if (i + 6 > metin.length) return null
                    sonuc[ai] = metin.substring(i, i + 6)
                    i += 6
                }
                "10", "21" -> {
                    val son = metin.indexOf(gs, i)
                    val bitis = when {
                        son >= 0 -> son
                        ai == "21" && i + 13 <= metin.length -> i + 13
                        else -> metin.length
                    }
                    sonuc[ai] = metin.substring(i, bitis)
                    i = if (son >= 0) son + 1 else bitis
                }
                else -> return if (sonuc.containsKey("01")) sonuc else null
            }
        }
        return if (sonuc.containsKey("01")) sonuc else null
    }

    private fun sktBicimle(a: String): String? {
        if (a.length != 6 || !a.all { it.isDigit() }) return null
        val ay = a.substring(2, 4).toInt()
        if (ay !in 1..12) return null
        return String.format("%02d/20%s", ay, a.substring(0, 2))
    }

    private fun karekoduIsle(ham: String) {
        Log.d("Tarama", "ham: " + ham.replace('\u001d', '|'))
        val alan = gs1Coz(ham)
        val gtin = alan?.get("01")
        val skt = alan?.get("17")?.let { sktBicimle(it) }
        if (alan == null || gtin == null || skt == null) {
            sonGtin = null
            sonucYaz("Karekod okundu ama içeriği anlaşılamadı, tekrar deneyin", true)
            return
        }
        sonGtin = gtin
        etSkt.setText(skt)
        etParti.setText(alan["10"] ?: "")
        etAd.setText("")
        adTabloda = false
        basarisiz = 0
        yedekDugmeleriniGuncelle()
        btnAyarAc.visibility = View.GONE
        sonucYaz("Karekod okundu, ilaç adı aranıyor...")

        val adres = etSunucu.text.toString().trim().trimEnd('/') + "/ilac-adi/" + gtin
        Thread {
            var sunucuSorunu = false
            val ad = try {
                val istek = Request.Builder().url(adres).build()
                val govde = istemci.newCall(istek).execute().use { it.body?.string() ?: "" }
                val j = JSONObject(govde)
                if (j.optString("durum") == "bulundu") j.optString("ad") else ""
            } catch (e: Exception) {
                sunucuSorunu = true
                ""
            }
            runOnUiThread {
                if (ad.isNotEmpty()) {
                    etAd.setText(ad)
                    adTabloda = true
                    sonucYaz("Karekod okundu, bilgileri kontrol edin")
                } else if (sunucuSorunu) {
                    btnAyarAc.visibility = View.VISIBLE
                    sonucYaz("Sunucuya ulaşılamadı, ilaç adını yazın", true)
                } else {
                    sonucYaz("İlaç tabloda yok, adını yazın", true)
                }
            }
        }.start()
    }

    // ---- Fotoğraf yöntemi ----

    private fun gonder(uri: Uri) {
        sonucYaz("Gönderiliyor...")
        btnAyarAc.visibility = View.GONE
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
            runOnUiThread {
                btnAyarAc.visibility =
                    if (sonuc.startsWith("Hata: ")) View.VISIBLE else View.GONE
                if (yazi) yaziSonucuIsle(sonuc) else sonucuIsle(sonuc)
            }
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
                if (ad.isEmpty())
                    sonucYaz("İlaç tabloda yok, adını yazın", true)
                else
                    sonucYaz("Karekod okundu, bilgileri kontrol edin")
            } else {
                sonGtin = null
                basarisiz++
                sonucYaz("Okunamadı: " + j.optString("neden", "bilinmeyen sebep"), true)
            }
        } catch (e: Exception) {
            sonucYaz(cevap, true)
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
                sonucYaz("SKT yazıdan okundu: $skt. İlaç adını ve parti no'yu yazın, tarihi kontrol edin")
            } else {
                etSkt.setText("")
                sonucYaz("SKT yazıdan okunamadı. Bilgileri elle yazıp kaydedebilirsiniz", true)
            }
        } catch (e: Exception) {
            sonucYaz(cevap, true)
        }
    }

    private fun yedekDugmeleriniGuncelle() {
        btnTekrar.visibility = if (basarisiz == 1) View.VISIBLE else View.GONE
    }

    private fun kaydet() {
        val gtin = sonGtin
        val ad = etAd.text.toString().trim()
        val skt = etSkt.text.toString().trim()
        val parti = etParti.text.toString().trim()
        if (gtin == null) {
            sonucYaz("Önce bir karekod okutun", true)
            return
        }
        if (ad.isEmpty()) {
            sonucYaz("İlaç adını yazın", true)
            return
        }

        if (!Regex("^(0[1-9]|1[0-2])/20\\d{2}$").matches(skt)) {
            sonucYaz("SKT şu biçimde olmalı: 07/2028", true)
            return
        }

        val yeni = db.ekle(gtin, ad, skt, parti)
        val telefonMesaji = if (yeni)
            "Telefona kaydedildi (toplam ${db.hepsi().size} ilaç)"
        else
            "Bu ilaç (aynı parti) zaten telefonda kayıtlı"

        if (adTabloda) {
            sonucYaz(telefonMesaji)
            return
        }

        sonucYaz(telefonMesaji + "\nİlaç adı sunucuya gönderiliyor...")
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
            val sorunlu = cevap.startsWith("Hata") || cevap.startsWith("Sunucuya")
            runOnUiThread { sonucYaz(telefonMesaji + "\n" + cevap, sorunlu) }
        }.start()
    }
}