package com.example.ilactakip

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import java.util.Calendar

class DetayActivity : BaseActivity() {

    private val db by lazy { IlacDb(this) }
    private var ilacId = -1L

    private lateinit var tvDurum: TextView
    private lateinit var tvDurumAlt: TextView
    private lateinit var kutuDurum: MaterialCardView
    private lateinit var ikonDurum: ImageView
    private lateinit var etAd: EditText
    private lateinit var etSkt: EditText
    private lateinit var etParti: EditText
    private lateinit var etKimIcin: EditText
    private lateinit var etGundeKac: EditText
    private lateinit var etAdet: EditText
    private lateinit var etNot: EditText

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_detay)
        altCubukKur(R.id.nav_liste)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detayKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, 0)
            val b = dp(20)
            findViewById<View>(R.id.ustAlan).setPadding(b, bars.top + b, b, b)
            insets
        }

        tvDurum = findViewById(R.id.tvDurum)
        tvDurumAlt = findViewById(R.id.tvDurumAlt)
        kutuDurum = findViewById(R.id.kutuDurum)
        ikonDurum = findViewById(R.id.ikonDurum)
        etAd = findViewById(R.id.etAd)
        etSkt = findViewById(R.id.etSkt)
        etParti = findViewById(R.id.etParti)
        etKimIcin = findViewById(R.id.etKimIcin)
        etGundeKac = findViewById(R.id.etGundeKac)
        etAdet = findViewById(R.id.etAdet)
        etNot = findViewById(R.id.etNot)

        ilacId = intent.getLongExtra("id", -1L)
        val ilac = db.getir(ilacId)
        if (ilac == null) {
            finish()
            return
        }
        findViewById<TextView>(R.id.tvBaslik).text = ilac.ad
        findViewById<TextView>(R.id.tvAlt).text = "SKT ${ilac.skt}"
        etAd.setText(ilac.ad)
        etSkt.setText(ilac.skt)
        etParti.setText(ilac.parti)
        etKimIcin.setText(ilac.kimIcin)
        etGundeKac.setText(ilac.gundeKac)
        etAdet.setText(ilac.adet)
        etNot.setText(ilac.notMetni)
        durumGoster(ilac.skt)

        findViewById<View>(R.id.btnGeri).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnKaydet).setOnClickListener { kaydet() }
        findViewById<Button>(R.id.btnBilgi).setOnClickListener { bilgiAc() }
        findViewById<Button>(R.id.btnSil).setOnClickListener { silOnay() }
    }

    private fun kaydet() {
        val ad = etAd.text.toString().trim()
        val skt = etSkt.text.toString().trim()
        if (ad.isEmpty()) {
            Toast.makeText(this, "İlaç adı boş olamaz", Toast.LENGTH_SHORT).show()
            return
        }
        if (!Regex("^(0[1-9]|1[0-2])/20\\d{2}$").matches(skt)) {
            Toast.makeText(this, "SKT şu biçimde olmalı: 07/2028", Toast.LENGTH_LONG).show()
            return
        }
        db.guncelle(
            ilacId, ad, skt, etParti.text.toString().trim(),
            etKimIcin.text.toString().trim(), etGundeKac.text.toString().trim(),
            etAdet.text.toString().trim(), etNot.text.toString().trim()
        )
        Toast.makeText(this, "Kaydedildi", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun silOnay() {
        AlertDialog.Builder(this)
            .setTitle("Silinsin mi?")
            .setMessage("Bu ilaç silinecek. Bu işlem geri alınamaz.")
            .setPositiveButton("Evet, sil") { _, _ ->
                db.sil(ilacId)
                finish()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun bilgiAc() {
        val ad = etAd.text.toString().trim()
        val adres = "https://www.google.com/search?q=" + Uri.encode("$ad ne için kullanılır")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adres)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Tarayıcı açılamadı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun durumGoster(skt: String) {
        val p = skt.split("/")
        val ay = p.getOrNull(0)?.toIntOrNull()
        val yil = p.getOrNull(1)?.toIntOrNull()

        val baslik: String
        val alt: String
        val zemin: String
        val cerceve: String
        val yazi: String
        val ikon: Int

        if (ay == null || yil == null) {
            baslik = "SKT okunamadı"
            alt = "Tarihi kontrol edin."
            zemin = "#E4EADA"; cerceve = "#DEE5D3"; yazi = "#404B3B"
            ikon = R.drawable.ic_uyari
        } else {
            val bugun = Calendar.getInstance()
            val simdi = bugun.get(Calendar.YEAR) * 12 + bugun.get(Calendar.MONTH)
            val kalan = (yil * 12 + (ay - 1)) - simdi
            when {
                kalan < 0 -> {
                    baslik = "SKT geçmiş"
                    alt = "Bu ilacı kullanmayın."
                    zemin = "#FEE4E2"; cerceve = "#FDA29B"; yazi = "#A31B12"
                    ikon = R.drawable.ic_uyari
                }
                kalan == 0 -> {
                    baslik = "SKT bu ay doluyor"
                    alt = "Kullanmadan önce tarihi kontrol edin."
                    zemin = "#FEE4E2"; cerceve = "#FDA29B"; yazi = "#A31B12"
                    ikon = R.drawable.ic_uyari
                }
                kalan < 3 -> {
                    baslik = "SKT'ye $kalan ay kaldı"
                    alt = "Kullanmadan önce tarihi kontrol edin."
                    zemin = "#FEE4E2"; cerceve = "#FDA29B"; yazi = "#A31B12"
                    ikon = R.drawable.ic_uyari
                }
                kalan < 6 -> {
                    baslik = "SKT'ye $kalan ay kaldı"
                    alt = "Tarih yaklaşıyor, takip edin."
                    zemin = "#FEF0C7"; cerceve = "#FEDF89"; yazi = "#7A4A00"
                    ikon = R.drawable.ic_uyari
                }
                else -> {
                    baslik = "SKT'ye $kalan ay kaldı"
                    alt = "Son kullanma tarihi uygun."
                    zemin = "#D1FADF"; cerceve = "#A6F4C5"; yazi = "#05603A"
                    ikon = R.drawable.ic_tik_daire
                }
            }
        }

        tvDurum.text = baslik
        tvDurumAlt.text = alt
        tvDurum.setTextColor(Color.parseColor(yazi))
        tvDurumAlt.setTextColor(Color.parseColor(yazi))
        kutuDurum.setCardBackgroundColor(Color.parseColor(zemin))
        kutuDurum.strokeColor = Color.parseColor(cerceve)
        ikonDurum.setImageResource(ikon)
        ikonDurum.imageTintList = ColorStateList.valueOf(Color.parseColor(yazi))
    }
}