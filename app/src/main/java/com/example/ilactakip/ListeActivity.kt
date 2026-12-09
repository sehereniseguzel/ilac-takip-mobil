package com.example.ilactakip

import android.content.Intent
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class ListeActivity : AppCompatActivity() {

    private val db by lazy { IlacDb(this) }
    private lateinit var lvIlaclar: ListView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_liste)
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
        findViewById<Button>(R.id.btnYeni).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        yenile()
    }

    private fun yenile() {
        val sirali = db.hepsi().sortedBy { sktAnahtar(it.skt) }
        lvIlaclar.adapter = object : ArrayAdapter<Ilac>(
            this, android.R.layout.simple_list_item_1, sirali
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                val ilac = getItem(position)!!
                v.text = "${ilac.ad}\nSKT: ${ilac.skt}   Parti: ${ilac.parti}"
                v.setBackgroundColor(durumRengi(ilac.skt))
                v.setTextColor(Color.BLACK)
                return v
            }
        }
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

    private fun sktAnahtar(skt: String): Int {
        val p = skt.split("/")
        if (p.size != 2) return Int.MAX_VALUE
        val ay = p[0].toIntOrNull() ?: 99
        val yil = p[1].toIntOrNull() ?: 9999
        return yil * 100 + ay
    }
}