package com.b72.keep_canvas.data

import android.content.ContentValues
import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * The notes database (databases/b72.db). `rows` holds each profile's library (see [Rows]); `profiles` says which profiles live here, and
 * what their old notes.json looked like when it was taken in. Callers keep to one thread at a time (see [Store]).
 */
class Db private constructor(ctx: Context) : SQLiteOpenHelper(
    ctx, "b72.db", null, 1,
    // the system's default answer to a damaged database is to delete it. The notes are in there: leave the file alone and let the open fail.
    DatabaseErrorHandler { },
) {
    companion object {
        @Volatile private var shared: Db? = null
        fun get(ctx: Context): Db = shared ?: synchronized(this) { shared ?: Db(ctx.applicationContext).also { shared = it } }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE rows (profile TEXT NOT NULL, box INTEGER NOT NULL, k TEXT NOT NULL, part INTEGER NOT NULL, pos INTEGER NOT NULL, body TEXT NOT NULL, PRIMARY KEY (profile, box, k, part))")
        db.execSQL("CREATE TABLE profiles (profile TEXT PRIMARY KEY, stamp TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    /** What was noted about the profile's old file, or null when the profile is not in the database. */
    fun stamp(profile: String): String? =
        readableDatabase.rawQuery("SELECT stamp FROM profiles WHERE profile = ?", arrayOf(profile)).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    fun setStamp(profile: String, stamp: String) {
        writableDatabase.insertWithOnConflict("profiles", null, ContentValues().apply { put("profile", profile); put("stamp", stamp) }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Every row of a profile, long ones put back together. */
    fun read(profile: String): List<Row> {
        val out = ArrayList<Row>()
        readableDatabase.rawQuery("SELECT box, k, part, pos, body FROM rows WHERE profile = ? ORDER BY box, k, part", arrayOf(profile)).use { c ->
            var box = -1; var key = ""; var pos = 0L; val body = StringBuilder()
            fun done() { if (box >= 0) out.add(Row(box, key, pos, body.toString())); body.setLength(0) }
            while (c.moveToNext()) {
                if (c.getInt(2) == 0) { done(); box = c.getInt(0); key = c.getString(1); pos = c.getLong(3) }
                body.append(c.getString(4))
            }
            done()
        }
        return out
    }

    /** Applies [ch] and records the profile, all or nothing. [check] runs before it is made permanent: if it throws, nothing changed. */
    fun apply(profile: String, ch: RowChanges, stamp: String, check: () -> Unit = {}) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val where = "profile = ? AND box = ? AND k = ?"
            fun args(box: Int, k: String) = arrayOf(profile, box.toString(), k)
            ch.drop.forEach { db.delete("rows", where, args(it.box, it.key)) }
            ch.write.forEach { r ->
                db.delete("rows", where, args(r.box, r.key))
                Rows.split(r.body).forEachIndexed { i, part ->
                    db.insertOrThrow("rows", null, ContentValues().apply {
                        put("profile", profile); put("box", r.box); put("k", r.key); put("part", i); put("pos", r.pos); put("body", part)
                    })
                }
            }
            ch.move.forEach { r -> db.update("rows", ContentValues().apply { put("pos", r.pos) }, where, args(r.box, r.key)) }
            setStamp(profile, stamp)
            check()
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun remove(profile: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("rows", "profile = ?", arrayOf(profile))
            db.delete("profiles", "profile = ?", arrayOf(profile))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
