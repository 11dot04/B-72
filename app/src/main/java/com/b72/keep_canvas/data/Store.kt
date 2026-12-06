package com.b72.keep_canvas.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.File

val AppJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
}

enum class Source { Empty, Own, ImportedFromFlutter }

/** [error] set means the notes could not be read: what is in memory is not what is on disk, so nothing may be written over it. */
data class Loaded(val library: Library, val source: Source, val error: String? = null)

/**
 * Notes live in the database (see [Db]), one row per note. Until this version they lived in files/b72/notes.json (one per profile): the
 * first time a profile is read, that file is copied into the database, read back and compared, and only then does the database take over.
 * The file is never modified or deleted after that, so it stays as it was on the day of the move. If the copy does not come out identical,
 * the profile carries on in its file as before.
 *
 * On a first run the Flutter build's app_flutter/notes.json is taken in the same way, and is not touched either.
 */
object Store {
    private fun own(ctx: Context, profile: String) = Profiles.file(ctx, profile)
    private fun flutter(ctx: Context) = File(ctx.filesDir.parentFile, "app_flutter/notes.json")

    /** Everything that reads or writes goes through this, one at a time. */
    private val lock = kotlinx.coroutines.sync.Mutex()

    /** Numbers each save in the order the edits were made, so a slow older save can never land after a newer one. */
    private val seqs = java.util.concurrent.atomic.AtomicLong()
    private val written = HashMap<String, Long>()

    /** What the database holds for a profile, and the note each row was made from, so unchanged notes are not encoded again. */
    private class Held(val rows: Map<RowKey, Row>, val made: Map<RowKey, Any>)
    private val held = HashMap<String, Held>()

    suspend fun load(ctx: Context, which: String? = null): Loaded = withContext(Dispatchers.IO) {
        val profile = which ?: run { Profiles.load(ctx); Profiles.activeId }
        lock.withLock {
            runCatching { read(ctx, profile) }
                .getOrElse { Loaded(Library(), Source.Own, "Could not read notes: ${it.message}. Nothing will be changed.") }
        }
    }

    private fun read(ctx: Context, profile: String): Loaded {
        val db = Db.get(ctx)
        val mine = own(ctx, profile)
        val stamp = db.stamp(profile)
        if (stamp != null) {
            val lib = assemble(profile, db.read(profile))
            return Loaded(takeInOlder(ctx, profile, lib, stamp), Source.Own)
        }
        if (mine.exists()) {
            val text = mine.readText()
            val lib = runCatching { parse(text) }.getOrElse { first ->
                // Two saves at once used to be able to leave the tail of the longer one after the end of the shorter. Everything up to the end
                // of the first complete document is intact, so that is read and the damaged file is kept beside it.
                val head = firstValue(text)
                val whole = if (head != null && head.length < text.length) runCatching { parse(head) }.getOrNull() else null
                if (whole != null) runCatching { File(mine.parentFile, "notes.damaged.json").writeText(text) }
                whole ?: throw first
            }
            runCatching { write(db, profile, lib, stampOf(mine), verify = true) }
                .onSuccess { notice(ctx, "Notes moved to the new storage. The old file is kept as it was.") }
                .onFailure { held.remove(profile); notice(ctx, "Notes stayed in the old storage: ${it.message}") }
            return Loaded(lib, Source.Own)
        }
        val old = flutter(ctx)
        if (profile == Profiles.MAIN && old.exists()) {
            return runCatching {
                val lib = parse(old.readText())
                write(db, profile, lib, "", verify = true)
                Loaded(lib, Source.ImportedFromFlutter)
            }.getOrElse { Loaded(Library(), Source.Empty, "Could not import the old notes: ${it.message}") }
        }
        return Loaded(Library(), Source.Empty)
    }

    suspend fun save(ctx: Context, lib: Library, profile: String = Profiles.activeId) {
        val seq = seqs.incrementAndGet()   // taken before the thread switch, so it follows the order of the edits
        withContext(Dispatchers.IO) {
            lock.withLock {
                // a newer snapshot already reached the disk: this older one would only take the notes backwards
                if ((written[profile] ?: 0L) > seq) return@withLock
                val db = Db.get(ctx)
                val stamp = db.stamp(profile)
                // a profile that could not be moved yet carries on in its file
                if (stamp == null && own(ctx, profile).exists()) writeFile(own(ctx, profile), lib)
                else write(db, profile, lib, stamp.orEmpty())
                written[profile] = seq
            }
        }
    }

    /** Forgets a deleted profile. */
    suspend fun remove(ctx: Context, profile: String) = withContext(Dispatchers.IO) {
        lock.withLock { held.remove(profile); Db.get(ctx).remove(profile) }
    }

    /** All the text stored for a profile, wherever it is, including its old file: whatever any of it names is still wanted. Throws if unreadable. */
    suspend fun allText(ctx: Context, profile: String): String = withContext(Dispatchers.IO) {
        lock.withLock {
            val db = Db.get(ctx)
            buildString {
                if (db.stamp(profile) != null) db.read(profile).forEach { append(it.body); append('\n') }
                val f = own(ctx, profile)
                if (f.exists()) append(f.readText())
            }
        }
    }

    /** Whether a note (not necessarily a showing one) belongs to a profile. */
    suspend fun holds(ctx: Context, profile: String, noteId: String): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            runCatching {
                val db = Db.get(ctx)
                if (db.stamp(profile) != null) db.read(profile).any { it.box != Rows.REST && it.key == noteId }
                else own(ctx, profile).readText().contains("\"id\":\"$noteId\"")
            }.getOrDefault(false)
        }
    }

    /** Something to tell the person once about their storage, or null. */
    fun takeNotice(ctx: Context): String? {
        val sp = ctx.applicationContext.getSharedPreferences("b72_store", Context.MODE_PRIVATE)
        return sp.getString("notice", null)?.also { sp.edit().remove("notice").apply() }
    }

    private fun notice(ctx: Context, text: String) {
        ctx.applicationContext.getSharedPreferences("b72_store", Context.MODE_PRIVATE).edit().putString("notice", text).apply()
    }

    // ---- the database side

    private fun lists(lib: Library) = listOf(Rows.NOTES to lib.notes, Rows.ARCHIVE to lib.archive, Rows.TRASH to lib.trash)

    private fun write(db: Db, profile: String, lib: Library, stamp: String, verify: Boolean = false) {
        val was = held[profile] ?: Held(if (db.stamp(profile) == null) emptyMap() else db.read(profile).associateBy { RowKey(it.box, it.key) }, emptyMap())
        val rows = ArrayList<Row>()
        val made = HashMap<RowKey, Any>()
        for ((box, notes) in lists(lib)) {
            val keys = Rows.keys(notes.map { it.id })
            val places = Rows.places(box, keys, was.rows)
            notes.forEachIndexed { i, n ->
                val k = RowKey(box, keys[i])
                val body = was.rows[k]?.body?.takeIf { was.made[k] === n } ?: AppJson.encodeToString(Note.serializer(), n)
                rows.add(Row(box, keys[i], places[i], body))
                made[k] = n
            }
        }
        rows.add(Row(Rows.REST, "library", 0, AppJson.encodeToString(Library.serializer(), lib.copy(notes = emptyList(), archive = emptyList(), trash = emptyList()))))
        db.apply(profile, Rows.changes(was.rows, rows), stamp) {
            if (verify) check(assemble(profile, db.read(profile)) == lib) { "the copy did not match the original" }
        }
        held[profile] = Held(rows.associateBy { RowKey(it.box, it.key) }, made)
    }

    /** A library from its rows; also remembers them as what the database holds. Throws on a row that cannot be read, so none is quietly lost. */
    private fun assemble(profile: String, rows: List<Row>): Library {
        val made = HashMap<RowKey, Any>()
        fun list(box: Int) = rows.filter { it.box == box }.sortedBy { it.pos }.map { r -> AppJson.decodeFromString(Note.serializer(), r.body).also { made[RowKey(box, r.key)] = it } }
        val rest = rows.firstOrNull { it.box == Rows.REST } ?: error("the database is missing part of the library")
        val lib = AppJson.decodeFromString(Library.serializer(), rest.body).copy(notes = list(Rows.NOTES), archive = list(Rows.ARCHIVE), trash = list(Rows.TRASH))
        held[profile] = Held(rows.associateBy { RowKey(it.box, it.key) }, made)
        return lib
    }

    /**
     * Going back to an older version of the app shows the old file, and anything written there would be unseen after updating again. So when
     * that file has changed since it was last looked at, its notes that are new, or edited more recently, are brought in. Nothing is removed.
     */
    private fun takeInOlder(ctx: Context, profile: String, lib: Library, stamp: String): Library {
        val f = own(ctx, profile)
        if (!f.exists() || stamp.substringBeforeLast(':') == "${f.length()}:${f.lastModified()}") return lib
        return runCatching {
            val now = stampOf(f)
            val db = Db.get(ctx)
            if (stamp.substringAfterLast(':') == now.substringAfterLast(':')) { db.setStamp(profile, now); return lib }
            val old = parse(f.readText())
            val have = (lib.notes + lib.archive + lib.trash).mapTo(HashSet()) { it.id }
            val newer = old.notes.associateBy { it.id }
            val merged = lib.copy(
                notes = lib.notes.map { n -> newer[n.id]?.takeIf { it.edited > n.edited } ?: n } + old.notes.filter { it.id !in have },
                archive = lib.archive + old.archive.filter { it.id !in have },
                trash = lib.trash + old.trash.filter { it.id !in have },
            )
            write(db, profile, merged, now)
            if (merged != lib) notice(ctx, "Brought in notes written with an older version of the app.")
            merged
        }.getOrDefault(lib)
    }

    /** Length, time and a hash of the contents. The first two spare hashing a file that has not been touched. */
    private fun stampOf(f: File): String {
        val hash = java.security.MessageDigest.getInstance("SHA-1").digest(f.readBytes()).joinToString("") { "%02x".format(it) }
        return "${f.length()}:${f.lastModified()}:$hash"
    }

    // ---- the old file side

    private fun writeFile(f: File, lib: Library) {
        f.parentFile?.mkdirs()
        val bytes = AppJson.encodeToString(Library.serializer(), lib).toByteArray()
        val tmp = File(f.parentFile, "notes.json.tmp")   // beside its own file, so each profile has its own
        java.io.FileOutputStream(tmp).use { o -> o.write(bytes); o.fd.sync() }   // on the disk, not just in the cache
        try {
            // replaces the old file in one step: at every moment there is a whole file, old or new
            java.nio.file.Files.move(tmp.toPath(), f.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
        } catch (e: Exception) {
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        }
    }

    /** The text of the first complete top-level object or array in [t], or null if there is none. */
    private fun firstValue(t: String): String? {
        var depth = 0; var inStr = false; var esc = false; var start = -1
        for (i in t.indices) {
            val c = t[i]
            if (inStr) { if (esc) esc = false else if (c == '\\') esc = true else if (c == '"') inStr = false; continue }
            when (c) {
                '"' -> inStr = true
                '{', '[' -> { if (depth == 0) start = i; depth++ }
                '}', ']' -> { depth--; if (depth == 0 && start >= 0) return t.substring(start, i + 1) }
            }
        }
        return null
    }

    /** The Flutter file is either a bare list of notes (very old) or {notes, stickers}. */
    private fun parse(text: String): Library {
        val root = AppJson.parseToJsonElement(text)
        return when (root) {
            is JsonArray -> Library(notes = root.map { AppJson.decodeFromJsonElement<Note>(it) })
            is JsonObject -> runCatching { AppJson.decodeFromJsonElement(Library.serializer(), root) }.getOrNull() ?: Library(
                notes = root["notes"]?.jsonArray?.map { AppJson.decodeFromJsonElement<Note>(it) } ?: emptyList(),
                stickers = root["stickers"]?.jsonArray?.toList() ?: emptyList(),
            )
            else -> Library()
        }
    }
}
