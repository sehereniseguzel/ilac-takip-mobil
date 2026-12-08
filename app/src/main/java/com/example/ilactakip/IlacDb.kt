package com.example.ilactakip

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Ilac(
    val id: Long,
    val gtin: String,
    val ad: String,
    val skt: String,
    val parti: String
)

class IlacDb(context: Context) : SQLiteOpenHelper(context, "ilac.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE ilac (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "gtin TEXT, ad TEXT, skt TEXT, parti TEXT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, eski: Int, yeni: Int) {}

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
        readableDatabase.rawQuery("SELECT id, gtin, ad, skt, parti FROM ilac", null).use {
            while (it.moveToNext()) {
                liste.add(
                    Ilac(it.getLong(0), it.getString(1), it.getString(2),
                        it.getString(3), it.getString(4))
                )
            }
        }
        return liste
    }

    fun sil(id: Long) {
        writableDatabase.delete("ilac", "id=?", arrayOf(id.toString()))
    }
}


