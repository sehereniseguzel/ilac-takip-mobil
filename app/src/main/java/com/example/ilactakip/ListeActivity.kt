package com.example.ilactakip

import android.content.Intent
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
        val satirlar = sirali.map { "${it.ad}\nSKT: ${it.skt}   Parti: ${it.parti}" }
        lvIlaclar.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, satirlar)
    }

    private fun sktAnahtar(skt: String): Int {
        val p = skt.split("/")
        if (p.size != 2) return Int.MAX_VALUE
        val ay = p[0].toIntOrNull() ?: 99
        val yil = p[1].toIntOrNull() ?: 9999
        return yil * 100 + ay
    }
}