package com.example.ilactakip

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip

class ListeActivity : BaseActivity() {

    private val db by lazy { IlacDb(this) }
    private lateinit var lvIlaclar: ListView
    private lateinit var btnSil: Button
    private lateinit var tvSayi: TextView
    private lateinit var chipler: List<Chip>
    private var liste: List<Ilac> = emptyList()
    private val secili = mutableSetOf<Long>()
    private var aramaMetni = ""
    private var renkFiltresi = 0

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_liste)
        altCubukKur(R.id.nav_liste)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.listeKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, 0)
            val b = dp(20)
            findViewById<View>(R.id.ustAlan).setPadding(b, bars.top + b, b, b)
            insets
        }

        lvIlaclar = findViewById(R.id.lvIlaclar)
        btnSil = findViewById(R.id.btnSil)
        tvSayi = findViewById(R.id.tvSayi)

        chipler = listOf(R.id.chipHepsi, R.id.chipKirmizi, R.id.chipSari, R.id.chipYesil)
            .map { findViewById<Chip>(it) }
        val noktaRenkleri = listOf(null, R.color.skt_kirmizi, R.color.skt_sari, R.color.skt_yesil)
        chipler.forEachIndexed { i, c ->
            c.setOnClickListener { renkFiltresi = i; yenile() }
            val r = noktaRenkleri[i]
            if (r != null) {
                c.chipIcon = nokta(r)
                c.isChipIconVisible = true
                c.chipIconSize = dp(9).toFloat()
                c.chipIconTint = null
            }
        }

        lvIlaclar.setOnItemLongClickListener { _, _, position, _ ->
            sec(liste[position].id)
            true
        }
        lvIlaclar.setOnItemClickListener { _, _, position, _ ->
            if (secili.isNotEmpty()) {
                sec(liste[position].id)
            } else {
                val i = Intent(this, DetayActivity::class.java)
                i.putExtra("id", liste[position].id)
                startActivity(i)
            }
        }
        btnSil.setOnClickListener { silOnay() }

        findViewById<View>(R.id.btnPaylas).setOnClickListener { paylas() }

        findViewById<EditText>(R.id.etAra).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                aramaMetni = s?.toString()?.trim() ?: ""
                yenile()
            }
        })

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (secili.isNotEmpty()) {
                    secili.clear()
                    guncelle()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        yenile()
    }

    private fun nokta(renk: Int): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.OVAL
        d.setColor(getColor(renk))
        d.setSize(dp(9), dp(9))
        return d
    }

    private fun sec(id: Long) {
        if (!secili.add(id)) secili.remove(id)
        guncelle()
    }

    private fun guncelle() {
        btnSil.visibility = if (secili.isEmpty()) View.GONE else View.VISIBLE
        btnSil.text = "Seçilenleri sil (${secili.size})"
        (lvIlaclar.adapter as? ArrayAdapter<*>)?.notifyDataSetChanged()
    }

    private fun paylas() {
        val hepsi = db.hepsi().sortedBy { sktAnahtar(it.skt) }
        if (hepsi.isEmpty()) {
            Toast.makeText(this, "Paylaşılacak ilaç yok", Toast.LENGTH_SHORT).show()
            return
        }
        val metin = "İlaç listem (SKT sırasıyla):\n\n" + hepsi.joinToString("\n") {
            "${it.ad} - SKT: ${it.skt} - Parti: ${it.parti}"
        }
        val i = Intent(Intent.ACTION_SEND)
        i.type = "text/plain"
        i.putExtra(Intent.EXTRA_TEXT, metin)
        startActivity(Intent.createChooser(i, "Listeyi paylaş"))
    }

    private fun silOnay() {
        val n = secili.size
        AlertDialog.Builder(this)
            .setTitle("Silinsin mi?")
            .setMessage("$n ilaç silinecek. Bu işlem geri alınamaz.")
            .setPositiveButton("Evet, sil") { _, _ ->
                secili.forEach { db.sil(it) }
                secili.clear()
                yenile()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun chipleriGuncelle() {
        val hepsi = db.hepsi()
        val sayilar = listOf(
            hepsi.size,
            hepsi.count { renkKodu(it.skt) == 1 },
            hepsi.count { renkKodu(it.skt) == 2 },
            hepsi.count { renkKodu(it.skt) == 3 }
        )
        val adlar = listOf("Hepsi", "Kırmızı", "Sarı", "Yeşil")
        chipler.forEachIndexed { i, c ->
            c.text = "${adlar[i]} ${sayilar[i]}"
            if (i == renkFiltresi) {
                c.chipBackgroundColor = ColorStateList.valueOf(getColor(R.color.ilac_ana))
                c.setTextColor(Color.WHITE)
                c.chipStrokeWidth = 0f
            } else {
                c.chipBackgroundColor = ColorStateList.valueOf(Color.WHITE)
                c.setTextColor(getColor(R.color.ilac_yazi))
                c.chipStrokeWidth = dp(1).toFloat()
                c.chipStrokeColor = ColorStateList.valueOf(getColor(R.color.ilac_cizgi))
            }
        }
        tvSayi.text = "${hepsi.size} kayıtlı ilaç · SKT'ye göre sıralı"
    }

    private fun yenile() {
        val tr = java.util.Locale.forLanguageTag("tr")
        val sorgu = aramaMetni.lowercase(tr)
        liste = db.hepsi()
            .filter { sorgu.isEmpty() || it.ad.lowercase(tr).contains(sorgu) }
            .filter { renkFiltresi == 0 || renkKodu(it.skt) == renkFiltresi }
            .sortedBy { sktAnahtar(it.skt) }
        secili.retainAll(liste.map { it.id }.toSet())
        lvIlaclar.adapter = object : ArrayAdapter<Ilac>(
            this, R.layout.item_ilac, liste
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = convertView ?: layoutInflater.inflate(R.layout.item_ilac, parent, false)
                val ilac = getItem(position)!!
                val isaretli = ilac.id in secili
                val kalan = kalanAy(ilac.skt)

                v.findViewById<TextView>(R.id.tvAd).text =
                    (if (isaretli) "✓ " else "") + ilac.ad
                v.findViewById<TextView>(R.id.tvDetay).text =
                    "SKT ${ilac.skt}  ·  Parti ${ilac.parti}"

                val serit: Int
                val zemin: String
                val yazi: String
                when {
                    kalan == null -> {
                        serit = R.color.ilac_yazi_soluk; zemin = "#E4EADA"; yazi = "#404B3B"
                    }
                    kalan < 3 -> {
                        serit = R.color.skt_kirmizi; zemin = "#FEE4E2"; yazi = "#A31B12"
                    }
                    kalan < 6 -> {
                        serit = R.color.skt_sari; zemin = "#FEF0C7"; yazi = "#7A4A00"
                    }
                    else -> {
                        serit = R.color.skt_yesil; zemin = "#D1FADF"; yazi = "#05603A"
                    }
                }
                val etiket = when {
                    kalan == null -> "Tarih yok"
                    kalan < 0 -> "SKT geçti"
                    kalan == 0 -> "Bu ay"
                    else -> "$kalan ay kaldı"
                }
                v.findViewById<View>(R.id.seritRenk).setBackgroundColor(getColor(serit))
                v.findViewById<MaterialCardView>(R.id.kutuEtiket)
                    .setCardBackgroundColor(Color.parseColor(zemin))
                val tvEtiket = v.findViewById<TextView>(R.id.tvEtiket)
                tvEtiket.text = etiket
                tvEtiket.setTextColor(Color.parseColor(yazi))

                val kart = v.findViewById<MaterialCardView>(R.id.kart)
                if (isaretli) {
                    kart.setCardBackgroundColor(getColor(R.color.ilac_ana_acik))
                    kart.strokeColor = getColor(R.color.ilac_ana)
                    kart.strokeWidth = dp(2)
                } else {
                    kart.setCardBackgroundColor(getColor(R.color.white))
                    kart.strokeColor = getColor(R.color.ilac_cizgi)
                    kart.strokeWidth = dp(1)
                }
                return v
            }
        }
        chipleriGuncelle()
        guncelle()
    }

    private fun kalanAy(skt: String): Int? {
        val p = skt.split("/")
        val ay = p.getOrNull(0)?.toIntOrNull() ?: return null
        val yil = p.getOrNull(1)?.toIntOrNull() ?: return null
        val bugun = java.util.Calendar.getInstance()
        val simdi = bugun.get(java.util.Calendar.YEAR) * 12 + bugun.get(java.util.Calendar.MONTH)
        return (yil * 12 + (ay - 1)) - simdi
    }

    private fun renkKodu(skt: String): Int {
        val kalan = kalanAy(skt) ?: return 0
        return when {
            kalan < 3 -> 1
            kalan < 6 -> 2
            else -> 3
        }
    }

    private fun sktAnahtar(skt: String): Int {
        val p = skt.split("/")
        if (p.size != 2) return Int.MAX_VALUE
        val ay = p[0].toIntOrNull() ?: 99
        val yil = p[1].toIntOrNull() ?: 9999
        return yil * 100 + ay
    }
}