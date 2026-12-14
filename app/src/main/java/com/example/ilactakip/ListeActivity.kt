package com.example.ilactakip

import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.Toast
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class ListeActivity : BaseActivity() {

    private val db by lazy { IlacDb(this) }
    private lateinit var lvIlaclar: ListView
    private lateinit var btnSil: Button
    private var liste: List<Ilac> = emptyList()
    private val secili = mutableSetOf<Long>()
    private var aramaMetni = ""
    private var renkFiltresi = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_liste)
        menuKur()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.listeKok)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val bosluk = (16 * resources.displayMetrics.density).toInt()
            v.setPadding(
                bars.left + bosluk, bars.top + bosluk,
                bars.right + bosluk, bars.bottom + bosluk
            )
            insets
        }

        lvIlaclar = findViewById(R.id.lvIlaclar)
        btnSil = findViewById(R.id.btnSil)
        findViewById<Button>(R.id.btnYeni).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        findViewById<Button>(R.id.btnAnaSayfa).setOnClickListener {
            val i = Intent(this, OzetActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(i)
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

        findViewById<Button>(R.id.btnPaylas).setOnClickListener { paylas() }

        findViewById<EditText>(R.id.etAra).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                aramaMetni = s?.toString()?.trim() ?: ""
                yenile()
            }
        })
        findViewById<Button>(R.id.btnFHepsi).setOnClickListener { renkFiltresi = 0; yenile() }
        findViewById<Button>(R.id.btnFKirmizi).setOnClickListener { renkFiltresi = 1; yenile() }
        findViewById<Button>(R.id.btnFSari).setOnClickListener { renkFiltresi = 2; yenile() }
        findViewById<Button>(R.id.btnFYesil).setOnClickListener { renkFiltresi = 3; yenile() }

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

    private fun yenile() {
        val tr = java.util.Locale.forLanguageTag("tr")
        val sorgu = aramaMetni.lowercase(tr)
        liste = db.hepsi()
            .filter { sorgu.isEmpty() || it.ad.lowercase(tr).contains(sorgu) }
            .filter { renkFiltresi == 0 || renkKodu(it.skt) == renkFiltresi }
            .sortedBy { sktAnahtar(it.skt) }
        secili.retainAll(liste.map { it.id }.toSet())
        lvIlaclar.adapter = object : ArrayAdapter<Ilac>(
            this, android.R.layout.simple_list_item_1, liste
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                val ilac = getItem(position)!!
                val isaretli = ilac.id in secili
                v.text = (if (isaretli) "✓ " else "") +
                        "${ilac.ad}\nSKT: ${ilac.skt}   Parti: ${ilac.parti}"
                v.setBackgroundColor(
                    if (isaretli) Color.parseColor("#90CAF9") else durumRengi(ilac.skt)
                )
                v.setTextColor(Color.BLACK)
                return v
            }
        }
        guncelle()
    }

    private fun renkKodu(skt: String): Int {
        val p = skt.split("/")
        val ay = p.getOrNull(0)?.toIntOrNull() ?: return 0
        val yil = p.getOrNull(1)?.toIntOrNull() ?: return 0
        val bugun = java.util.Calendar.getInstance()
        val simdi = bugun.get(java.util.Calendar.YEAR) * 12 + bugun.get(java.util.Calendar.MONTH)
        val kalan = (yil * 12 + (ay - 1)) - simdi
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

    private fun durumRengi(skt: String): Int {
        val p = skt.split("/")
        val ay = p.getOrNull(0)?.toIntOrNull()
        val yil = p.getOrNull(1)?.toIntOrNull()
        if (ay == null || yil == null) return Color.LTGRAY
        val bugun = java.util.Calendar.getInstance()
        val simdi = bugun.get(java.util.Calendar.YEAR) * 12 + bugun.get(java.util.Calendar.MONTH)
        val kalan = (yil * 12 + (ay - 1)) - simdi
        return when {
            kalan < 3 -> Color.parseColor("#FFCDD2")
            kalan < 6 -> Color.parseColor("#FFF59D")
            else -> Color.parseColor("#C8E6C9")
        }
    }
}