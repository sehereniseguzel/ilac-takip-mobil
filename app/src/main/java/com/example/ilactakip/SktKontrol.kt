package com.example.ilactakip

import android.content.Context
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object SktKontrol {

    fun kalanGun(skt: String): Long? {
        val p = skt.split("/")
        val ay = p.getOrNull(0)?.toIntOrNull() ?: return null
        val yil = p.getOrNull(1)?.toIntOrNull() ?: return null
        if (ay !in 1..12) return null
        val son = YearMonth.of(yil, ay).atEndOfMonth()
        return ChronoUnit.DAYS.between(LocalDate.now(), son)
    }

    // SKT'sine esikGun gün ya da daha az kalan (veya geçmiş) ilaçlar varsa
    // bildirim gönderir. Bildirim gönderdiyse true döner.
    fun kontrolEt(context: Context, esikGun: Long = 30): Boolean {
        val yaklasan = IlacDb(context).hepsi()
            .mapNotNull { ilac -> kalanGun(ilac.skt)?.let { ilac to it } }
            .filter { it.second <= esikGun }
            .sortedBy { it.second }
        if (yaklasan.isEmpty()) return false

        val satirlar = yaklasan.map { (ilac, gun) ->
            if (gun < 0) "${ilac.ad}: SKT geçmiş"
            else "${ilac.ad}: SKT'sine $gun gün kaldı"
        }
        val baslik = if (yaklasan.size == 1) "SKT uyarısı"
        else "${yaklasan.size} ilacın SKT'si yaklaşıyor"
        Bildirim.goster(context, 2, baslik, satirlar.joinToString("\n"))
        return true
    }
}