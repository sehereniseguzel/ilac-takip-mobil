package com.example.ilactakip

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Calendar

class DetayActivity : BaseActivity() {

    private val db by lazy { IlacDb(this) }
    private var ilacId = -1L

    private lateinit var tvDurum: TextView
    private lateinit var etAd: EditText
    private lateinit var etSkt: EditText
    private lateinit var etParti: EditText
    private lateinit var etKimIcin: EditText
    private lateinit var etGundeKac: EditText
    private lateinit var etAdet: EditText
    private lateinit var etNot: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_detay)
        menuKur()
        altCubukKur(R.id.nav_liste)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detayKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvDurum = findViewById(R.id.tvDurum)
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
        etAd.setText(ilac.ad)
        etSkt.setText(ilac.skt)
        etParti.setText(ilac.parti)
        etKimIcin.setText(ilac.kimIcin)
        etGundeKac.setText(ilac.gundeKac)
        etAdet.setText(ilac.adet)
        etNot.setText(ilac.notMetni)
        durumGoster(ilac.skt)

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
        if (ay == null || yil == null) {
            tvDurum.text = "SKT okunamadı"
            tvDurum.setBackgroundColor(Color.LTGRAY)
            tvDurum.setTextColor(Color.BLACK)
            return
        }
        val bugun = Calendar.getInstance()
        val simdi = bugun.get(Calendar.YEAR) * 12 + bugun.get(Calendar.MONTH)
        val kalan = (yil * 12 + (ay - 1)) - simdi
        tvDurum.text = when {
            kalan < 0 -> "SKT geçmiş"
            kalan == 0 -> "SKT bu ay doluyor"
            else -> "SKT'ye yaklaşık $kalan ay var"
        }
        tvDurum.setBackgroundColor(
            Color.parseColor(
                when {
                    kalan < 3 -> "#FFCDD2"
                    kalan < 6 -> "#FFF59D"
                    else -> "#C8E6C9"
                }
            )
        )
        tvDurum.setTextColor(Color.BLACK)
    }
}