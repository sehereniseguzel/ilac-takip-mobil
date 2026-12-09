package com.example.ilactakip

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Ilac(
    val id: Long,
    val gtin: String,
    val ad: String,
    val skt: String,
    val parti: String,
    val kimIcin: String = "",
    val gundeKac: String = "",
    val adet: String = "",
    val notMetni: String = ""
)

class IlacDb(context: Context) : SQLiteOpenHelper(context, "ilac.db", null, 2) {

    private val sutunlar = "id, gtin, ad, skt, parti, kim_icin, gunde_kac, adet, not_metni"

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE ilac (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "gtin TEXT, ad TEXT, skt TEXT, parti TEXT, " +
                    "kim_icin TEXT DEFAULT '', gunde_kac TEXT DEFAULT '', " +
                    "adet TEXT DEFAULT '', not_metni TEXT DEFAULT '')"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, eski: Int, yeni: Int) {
        if (eski < 2) {
            db.execSQL("ALTER TABLE ilac ADD COLUMN kim_icin TEXT DEFAULT ''")
            db.execSQL("ALTER TABLE ilac ADD COLUMN gunde_kac TEXT DEFAULT ''")
            db.execSQL("ALTER TABLE ilac ADD COLUMN adet TEXT DEFAULT ''")
            db.execSQL("ALTER TABLE ilac ADD COLUMN not_metni TEXT DEFAULT ''")
        }
    }

    private fun satir(c: Cursor) = Ilac(
        c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "",
        c.getString(3) ?: "", c.getString(4) ?: "", c.getString(5) ?: "",
        c.getString(6) ?: "", c.getString(7) ?: "", c.getString(8) ?: ""
    )

    fun ekle(gtin: String, ad: String, skt: String, parti: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT id FROM ilac WHERE gtin=? AND parti=?", arrayOf(gtin, parti)
        ).use { if (it.moveToFirst()) return false }
        val v = ContentValues().apply {
            put("gtin", gtin)
            put("ad", ad)
            put("skt", skt)
            put("parti", parti)
        }
        writableDatabase.insert("ilac", null, v)
        return true
    }

    fun hepsi(): List<Ilac> {
        val liste = mutableListOf<Ilac>()
        readableDatabase.rawQuery("SELECT $sutunlar FROM ilac", null).use {
            while (it.moveToNext()) liste.add(satir(it))
        }
        return liste
    }

    fun getir(id: Long): Ilac? {
        readableDatabase.rawQuery(
            "SELECT $sutunlar FROM ilac WHERE id=?", arrayOf(id.toString())
        ).use { return if (it.moveToFirst()) satir(it) else null }
    }

    fun guncelle(
        id: Long, ad: String, skt: String, parti: String,
        kimIcin: String, gundeKac: String, adet: String, notMetni: String
    ) {
        val v = ContentValues().apply {
            put("ad", ad)
            put("skt", skt)
            put("parti", parti)
            put("kim_icin", kimIcin)
            put("gunde_kac", gundeKac)
            put("adet", adet)
            put("not_metni", notMetni)
        }
        writableDatabase.update("ilac", v, "id=?", arrayOf(id.toString()))
    }

    fun sil(id: Long) {
        writableDatabase.delete("ilac", "id=?", arrayOf(id.toString()))
    }
}