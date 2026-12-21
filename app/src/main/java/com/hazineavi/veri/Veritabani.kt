package com.hazineavi.veri

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.hazineavi.model.Hazine
import com.hazineavi.model.Tur

/** Bırakılan ve aranan hazineleri telefonda (SQLite) saklar. */
class Veritabani(context: Context) : SQLiteOpenHelper(context, "hazineavi.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE hazine (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kod TEXT NOT NULL UNIQUE,
                tur TEXT NOT NULL,
                ipucu TEXT NOT NULL,
                mesaj TEXT NOT NULL,
                enlem REAL NOT NULL,
                boylam REAL NOT NULL,
                yaricap INTEGER NOT NULL,
                olusturma INTEGER NOT NULL,
                bulunma INTEGER,
                sunum_modu INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // İlk sürüm: taşınacak eski veri yok.
    }

    /** Aynı kod zaten varsa -1 döner. */
    fun ekle(h: Hazine): Long = writableDatabase.insertWithOnConflict(
        "hazine", null,
        ContentValues().apply {
            put("kod", h.kod)
            put("tur", h.tur.name)
            put("ipucu", h.ipucu)
            put("mesaj", h.mesaj)
            put("enlem", h.enlem)
            put("boylam", h.boylam)
            put("yaricap", h.yaricapM)
            put("olusturma", h.olusturma)
        },
        SQLiteDatabase.CONFLICT_IGNORE
    )

    fun liste(tur: Tur): List<Hazine> = sorgula(
        "SELECT * FROM hazine WHERE tur = ? ORDER BY bulunma IS NOT NULL, olusturma DESC",
        tur.name
    )

    fun tum(): List<Hazine> = sorgula("SELECT * FROM hazine ORDER BY olusturma")

    fun getir(id: Long): Hazine? = sorgula("SELECT * FROM hazine WHERE id = ?", id.toString()).firstOrNull()

    fun bul(kod: String): Hazine? = sorgula("SELECT * FROM hazine WHERE kod = ?", kod).firstOrNull()

    fun bulunduIsaretle(id: Long, zaman: Long, sunumModu: Boolean) {
        writableDatabase.update(
            "hazine",
            ContentValues().apply {
                put("bulunma", zaman)
                put("sunum_modu", if (sunumModu) 1 else 0)
            },
            "id = ?", arrayOf(id.toString())
        )
    }

    fun sil(id: Long) {
        writableDatabase.delete("hazine", "id = ?", arrayOf(id.toString()))
    }

    private fun sorgula(sql: String, vararg arg: String): List<Hazine> =
        readableDatabase.rawQuery(sql, arg).use { c -> buildList { while (c.moveToNext()) add(oku(c)) } }

    private fun oku(c: Cursor): Hazine {
        fun sutun(ad: String) = c.getColumnIndexOrThrow(ad)
        val bulunma = sutun("bulunma")
        return Hazine(
            id = c.getLong(sutun("id")),
            kod = c.getString(sutun("kod")),
            tur = Tur.valueOf(c.getString(sutun("tur"))),
            ipucu = c.getString(sutun("ipucu")),
            mesaj = c.getString(sutun("mesaj")),
            enlem = c.getDouble(sutun("enlem")),
            boylam = c.getDouble(sutun("boylam")),
            yaricapM = c.getInt(sutun("yaricap")),
            olusturma = c.getLong(sutun("olusturma")),
            bulunma = if (c.isNull(bulunma)) null else c.getLong(bulunma),
            sunumModu = c.getInt(sutun("sunum_modu")) == 1
        )
    }
}
