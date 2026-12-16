package com.example.ilactakip

import android.content.Intent
import android.view.View
import android.widget.PopupMenu
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

open class BaseActivity : AppCompatActivity() {

    private var aktifSekme = 0
    private var sekmeAyarlaniyor = false

    protected fun altCubukKur(aktifId: Int) {
        aktifSekme = aktifId
        val bar = findViewById<BottomNavigationView>(R.id.altCubuk) ?: return
        bar.selectedItemId = aktifId
        bar.setOnItemSelectedListener { item ->
            if (sekmeAyarlaniyor) return@setOnItemSelectedListener true
            val hedef = when (item.itemId) {
                R.id.nav_ana -> OzetActivity::class.java
                R.id.nav_liste -> ListeActivity::class.java
                R.id.nav_ekle -> MainActivity::class.java
                else -> AyarlarActivity::class.java
            }
            if (hedef.name != javaClass.name) {
                val i = Intent(this, hedef)
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(i)
            }
            true
        }
    }

    override fun onResume() {
        super.onResume()
        if (aktifSekme != 0) {
            val bar = findViewById<BottomNavigationView>(R.id.altCubuk)
            if (bar != null) {
                sekmeAyarlaniyor = true
                bar.selectedItemId = aktifSekme
                sekmeAyarlaniyor = false
            }
        }
    }

    protected fun menuKur() {
        findViewById<View>(R.id.btnMenu)?.setOnClickListener { v ->
            val popup = PopupMenu(this, v)
            popup.menu.add(0, 1, 0, "Ana sayfa")
            popup.menu.add(0, 2, 1, "İlaçlarım")
            popup.menu.add(0, 3, 2, "Yeni ilaç ekle")
            popup.menu.add(0, 4, 3, "Ayarlar")
            popup.setOnMenuItemClickListener { item ->
                val hedef = when (item.itemId) {
                    1 -> OzetActivity::class.java
                    2 -> ListeActivity::class.java
                    3 -> MainActivity::class.java
                    else -> AyarlarActivity::class.java
                }
                if (hedef.name != javaClass.name) {
                    val i = Intent(this, hedef)
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    startActivity(i)
                }
                true
            }
            popup.show()
        }
    }
}