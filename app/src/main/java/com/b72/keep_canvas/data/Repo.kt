package com.b72.keep_canvas.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

import android.content.Context
import android.net.Uri
import android.graphics.BitmapFactory
import android.media.ExifInterface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** The notes the UI shows. Every change is written straight back to the database (see [Store]). */
class Repo(private val ctx: Context, private val scope: CoroutineScope) {
    companion object {
        /** One repository for the whole process. It must outlive the activity: a rotation, a theme change or a lock
         *  must never cancel a save that is still on its way to disk, or throw away the notes held in memory. */
        private val appScope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)
        @Volatile private var shared: Repo? = null
        fun get(ctx: Context): Repo = shared ?: synchronized(this) { shared ?: Repo(ctx.applicationContext, appScope).also { shared = it } }
    }
    private var ready = false

    var loaded by mutableStateOf<Loaded?>(null)
        private set

    /** Progress of the background picture work (words read, subjects cut): how many are done of how many were found. */
    var prepDone by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    var prepTotal by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    private val brain by lazy { Brain(ctx) }

    /** The notes most related to one note; meaning-aware when the packaged language model is there. */
    suspend fun related(id: String, k: Int = 6): List<Note> = withContext(Dispatchers.Default) {
        val all = loaded?.library?.notes ?: return@withContext emptyList()
        val me = all.firstOrNull { it.id == id } ?: return@withContext emptyList()
        Related.rank(all, me, k, vector = { brain.vector(it) })
    }

    /** What each note says, as vectors (only for the notes that have words, and only when the language model is packaged). */
    suspend fun vectors(ids: Collection<String>): Map<String, FloatArray> = withContext(Dispatchers.Default) {
        val all = loaded?.library?.notes.orEmpty().filter { it.id in ids }
        buildMap { for (n in all) brain.vector(n)?.let { put(n.id, it) } }
    }

    /** Notes that mean something close to a search phrase, even with none of its words; empty when the language model isn't packaged. */
    suspend fun similar(q: String, k: Int = 8): List<Note> = withContext(Dispatchers.Default) {
        val all = loaded?.library?.notes ?: return@withContext emptyList()
        val qv = brain.query(q) ?: return@withContext emptyList()
        all.mapNotNull { n -> brain.vector(n)?.let { n to brain.similarity(qv, it) } }
            .filter { it.second >= 0.42f }.sortedByDescending { it.second }.take(k).map { it.first }
    }

    /** Which profile's library is showing. Changes only through [switchProfile]. */
    var profileId by mutableStateOf(Profiles.MAIN)
        private set

    /** Shows another profile's notes (loading its file), and forgets the undo steps of the one left. Anything the UI held open from the old one must be closed by the caller. */
    suspend fun switchProfile(id: String) {
        if (id == profileId) return
        Profiles.setActive(ctx, id)
        val next = Store.load(ctx, id)
        hist.clear(); histTick++
        profileId = id
        loaded = next
        prepTotal = 0; prepDone = 0
        com.b72.keep_canvas.widget.TripWidget.refresh(ctx); com.b72.keep_canvas.widget.ArtifactWidget.refresh(ctx)
    }

    /** Waits until the first library has been read. */
    suspend fun awaitLoaded() { androidx.compose.runtime.snapshotFlow { loaded }.first { it != null } }

    /** Which profile holds a note, or null if none does (a reminder tapped for a note in another profile). */
    suspend fun profileOf(noteId: String): String? = withContext(Dispatchers.IO) {
        if (loaded?.library?.let { l -> l.notes.any { it.id == noteId } || l.archive.any { it.id == noteId } } == true) return@withContext profileId
        Profiles.all.toList().firstOrNull { p -> p.id != profileId && Store.holds(ctx, p.id, noteId) }?.id
    }

    /** Moves a note into another profile's library (it keeps its tags and pictures) and takes it out of this one. */
    suspend fun moveToProfile(noteId: String, target: String): Boolean {
        val l = loaded?.library ?: return false
        val n = l.notes.firstOrNull { it.id == noteId } ?: return false
        if (target == profileId || Profiles.all.none { it.id == target }) return false
        val other = Store.load(ctx, target)
        if (other.error != null || loaded?.error != null) return false   // never write over notes that could not be read
        val there = other.library
        if (there.notes.none { it.id == noteId }) Store.save(ctx, there.copy(notes = there.notes + n), target)
        TripAlerts.cancel(ctx, noteId)
        commit(l.copy(notes = l.notes.filter { it.id != noteId }))
        return true
    }

    suspend fun addProfile(name: String, hue: Int, kit: String = ""): Profile { val p = Profiles.add(ctx, name, hue, kit); switchProfile(p.id); return p }

    /** Deletes a profile and everything in it. If it is the one showing, the main profile comes back. */
    suspend fun removeProfile(id: String) {
        if (id == Profiles.MAIN) return
        if (id == profileId) switchProfile(Profiles.MAIN)
        Profiles.remove(ctx, id)
        Store.remove(ctx, id)
        cleanOrphans()
    }

    suspend fun init() {
        if (ready) return   // the activity came back (rotation, unlock): everything is already here
        Profiles.load(ctx)
        profileId = Profiles.activeId
        loaded = Store.load(ctx, profileId)
        // the trash is emptied of anything older than 30 days
        loaded?.library?.let { l -> val cut = System.currentTimeMillis() - 30 * 86_400_000L; if (l.trash.any { it.trashedAt in 1 until cut }) commit(l.copy(trash = l.trash.filter { it.trashedAt == 0L || it.trashedAt >= cut })) }
        autoClean()
        ready = true   // only once loaded: a first run that was cancelled half way must be allowed to try again
    }

    /** Deletes picture files that no note, cut-out, sticker or placed item refers to any more (and are over a day old, so a note being written is safe). Returns the bytes freed. */
    suspend fun cleanOrphans(): Long = withContext(Dispatchers.IO) {
        val now = loaded
        if (now == null || now.error != null) return@withContext 0L
        // a picture another profile uses stays, and so does one the old notes.json still names. The open library is also read from memory
        // (it may not be saved yet). If any of it cannot be read, nothing is deleted.
        Profiles.load(ctx)
        val text = runCatching {
            AppJson.encodeToString(Library.serializer(), now.library) + Profiles.all.toList().map { Store.allText(ctx, it.id) }.joinToString("\n")
        }.getOrNull() ?: return@withContext 0L
        val cutoff = System.currentTimeMillis() - 24 * 3_600_000L
        var freed = 0L
        imageDir(ctx).listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff && !text.contains(f.name)) { val n = f.length(); if (f.delete()) freed += n }
        }
        freed
    }

    /** Once a week, quietly. */
    private suspend fun autoClean() {
        val sp = ctx.getSharedPreferences("b72", Context.MODE_PRIVATE)
        if (System.currentTimeMillis() - sp.getLong("cleaned", 0) < 7 * 86_400_000L) return
        cleanOrphans()
        sp.edit().putLong("cleaned", System.currentTimeMillis()).apply()
    }

    fun note(id: String): Note? = loaded?.library?.notes?.firstOrNull { it.id == id }

    // ---- undo and redo: what each note looked like before its last edits (kept while the app runs)
    private class Hist { val undo = ArrayList<Note>(); val redo = ArrayList<Note>(); var at = 0L }
    private val hist = HashMap<String, Hist>()
    private var histTick by androidx.compose.runtime.mutableIntStateOf(0)
    private var restoring = false
    private fun Note.undoSig(): List<Any?> = contentSig() + listOf(layout, title, blocks.map { listOf(it.field("lyric"), it.field("pop"), it.id) })
    fun canUndo(id: String): Boolean { histTick; return hist[id]?.undo?.isNotEmpty() == true }
    fun canRedo(id: String): Boolean { histTick; return hist[id]?.redo?.isNotEmpty() == true }
    fun undo(id: String) {
        val h = hist[id] ?: return
        val cur = note(id) ?: return
        val prev = h.undo.removeLastOrNull() ?: return
        h.redo.add(cur); restoring = true; upsert(prev); restoring = false; h.at = 0L; histTick++
    }
    fun redo(id: String) {
        val h = hist[id] ?: return
        val cur = note(id) ?: return
        val next = h.redo.removeLastOrNull() ?: return
        h.undo.add(cur); restoring = true; upsert(next); restoring = false; h.at = 0L; histTick++
    }

    fun upsert(n0: Note) {
        val l = loaded?.library ?: return
        val old = l.notes.firstOrNull { it.id == n0.id }
        if (old != null && !restoring && old.undoSig() != n0.undoSig()) {
            val h = hist.getOrPut(n0.id) { Hist() }
            val now = System.currentTimeMillis()
            // a burst of typing is one step
            if (h.undo.isEmpty() || now - h.at > 900) { h.undo.add(old); if (h.undo.size > 60) h.undo.removeAt(0) }
            h.at = now; h.redo.clear(); histTick++
        }
        val n = if (old != null && old.contentSig() != n0.contentSig()) n0.copy(edited = System.currentTimeMillis()) else n0
        val notes = if (old != null) l.notes.map { if (it.id == n.id) n else it } else l.notes + n
        commit(l.copy(notes = notes))
    }

    /**
     * Background work on pictures, once each: the words in a photo (for search) and the subject's cut-out (for the pop-out
     * and for canvases that overlap cards). Each result is stored with its block, one note write per picture.
     */
    private val prepLock = kotlinx.coroutines.sync.Mutex()
    private var forceId: String? = null

    /** Reads one note's words now (summary, tags, title), whatever the reading mode is. */
    fun readNow(noteId: String) { scope.launch { forceId = noteId; prepare(); forceId = null } }

    suspend fun prepare() = prepLock.withLock { prepareNow() }

    private suspend fun prepareNow() {
        val force = forceId
        val pid = profileId
        val todo = loaded?.library?.notes.orEmpty().flatMap { n -> n.blocks.filter { needsWork(it) || (n.id == force && aiStale(it, true)) }.map { n.id to it.id } }
        prepTotal = todo.size
        prepDone = 0
        var session: Assistant.Session? = null
        var tried = false
        for ((nid, bid) in todo) {
            if (profileId != pid) break   // another profile was opened: this work is for notes no longer showing
            prepDone++
            val b = note(nid)?.blocks?.firstOrNull { it.id == bid } ?: continue
            val path = b.path
            var d = b.data
            if (path != null) {
                if (b.kind == Kind.Photo && ("ocr" !in d || b.dbl("ocrV") != OCR_V)) Ocr.read(ctx, path)?.let { d = d + ("ocr" to JsonPrimitive(it)) + ("ocrV" to JsonPrimitive(OCR_V)) }
                if (b.kind == Kind.Photo && "lbl" !in d) Vision.labels(ctx, path)?.let { d = d + ("lbl" to JsonPrimitive(it)) }
                if (b.kind in CUT_KINDS && cutStale(b)) {
                    makeCut(path, imageDir(ctx)).onSuccess { c ->
                        b.cutPath()?.let { old -> runCatching { File(old).delete() } }
                        d = if (c == null) d + mapOf("cut" to JsonPrimitive(""), "cutOk" to JsonPrimitive(0), "cutWhy" to JsonPrimitive("no clear subject"), "cutV" to JsonPrimitive(CUT_VERSION))
                        else d + mapOf(
                            "cut" to JsonPrimitive(c.path), "cutBox" to JsonArray(c.box.map { JsonPrimitive(it) }),
                            "cutAspect" to JsonPrimitive(c.aspect), "cutFrac" to JsonPrimitive(c.frac),
                            "cutOk" to JsonPrimitive(if (c.ok) 1 else 0), "cutWhy" to JsonPrimitive(c.why), "cutV" to JsonPrimitive(CUT_VERSION),
                        )
                    }
                }
            }
            // the assistant (if installed) reads the text: summary, tags, facts, and a ticket the plain readers missed
            var cur = b.copy(data = d)
            var ai: Analysis? = null
            if (aiStale(cur, nid == force)) {
                if (!tried) { tried = true; session = withContext(Dispatchers.Default) { Assistant.open(ctx) } }
                session?.let { s ->
                    val text = cur.tripText()
                    val known = loaded?.library?.notes.orEmpty().flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(40).map { it.key }
                    ai = withContext(Dispatchers.Default) { Assistant.analyse(s, text, known) }
                }
                ai?.let { d = d + it.toData(cur); cur = cur.copy(data = d) }
            }
            // free-form ideas from the local model, only for photos the guard allows
            cur = cur.copy(data = d)
            if (ideasStale(cur)) {
                if (!tried) { tried = true; session = withContext(Dispatchers.Default) { Assistant.open(ctx) } }
                session?.let { sn ->
                    val found = withContext(Dispatchers.Default) { Assistant.ideas(sn, cur.labels().map { it.first }, note(nid)?.title.orEmpty(), cur.field("ocr"), note(nid)?.blocks.orEmpty().filter { it.kind == Kind.Text }.joinToString(" ") { it.body }, note(nid)?.tags.orEmpty()) }
                    d = d + ("aiIdeas" to ideasToData(found)) + ("ideasV" to JsonPrimitive(IDEAS_V))
                }
            }
            // dates, addresses, phone numbers, flights and parcels in the words, found by ML Kit with no assistant needed
            if (entStale(cur)) Entities.find(cur.body)?.let { hits -> d = d + ("ent" to entToData(hits)) + ("entH" to JsonPrimitive(cur.body.hashCode().toDouble())) }
            var trip: Trip? = cur.trip()
            var tripChanged = false
            if (tripStale(cur) || ai != null) {
                trip = Trips.parse(cur.tripText())?.fill(ai?.trip) ?: ai?.trip
                d = if (trip != null) d + ("trip" to AppJson.encodeToJsonElement(Trip.serializer(), trip)) else d - "trip"
                d = d + ("tripH" to JsonPrimitive(tripHash(cur)))
                tripChanged = true
            }
            if (d == b.data) continue
            if (profileId != pid) break
            val n = note(nid) ?: continue
            upsert(n.copy(blocks = n.blocks.map { if (it.id == bid) it.copy(data = d) else it }))
            if (tripChanged) {
                if (trip != null) TripAlerts.schedule(ctx, n.id, n.title, trip) else TripAlerts.cancel(ctx, n.id)
            }
        }
        withContext(Dispatchers.Default) { session?.close() }
        prepTotal = 0
    }

    /** Stickers are kept in the library as {i, p} objects, newest first, exactly as the old app wrote them. */
    fun addStickers(paths: List<String>) {
        val l = loaded?.library ?: return
        val made = paths.map { kotlinx.serialization.json.buildJsonObject { put("i", JsonPrimitive(it.substringAfterLast('/'))); put("p", JsonPrimitive(it)) } }
        commit(l.copy(stickers = made + l.stickers))
    }

    /** A stamp is an entry like any artifact's, with two more things in it: the kept photo it was cut from (its path) and where on it ("l,t,r,b" as fractions). */
    fun addStamp(m: StampMade) {
        val l = loaded?.library ?: return
        val e = kotlinx.serialization.json.buildJsonObject {
            put("i", JsonPrimitive(File(m.path).name)); put("p", JsonPrimitive(m.path))
            put("src", JsonPrimitive(m.src)); put("crop", JsonPrimitive(m.crop.text())); put("v", JsonPrimitive(2))
        }
        commit(l.copy(stickers = listOf<kotlinx.serialization.json.JsonElement>(e) + l.stickers))
    }

    private fun editSticker(path: String, f: (Map<String, kotlinx.serialization.json.JsonElement>) -> Map<String, kotlinx.serialization.json.JsonElement>) {
        val l = loaded?.library ?: return
        commit(l.copy(stickers = l.stickers.map { e ->
            val o = e as? kotlinx.serialization.json.JsonObject
            if (o != null && (o["p"] as? JsonPrimitive)?.content == path) kotlinx.serialization.json.JsonObject(f(o)) else e
        }))
    }

    /** Remembers where a stamp was cut from after it was cut again. */
    fun setStampCrop(path: String, crop: StampCrop) = editSticker(path) { it + ("crop" to JsonPrimitive(crop.text())) }

    /** Marks a stamp as one with the current look (an older one is cut again once, then marked). */
    fun markStamp(path: String) = editSticker(path) { it + ("v" to JsonPrimitive(2)) }

    private fun stampSource(l: Library, path: String): String? =
        l.stickers.firstNotNullOfOrNull { e -> (e as? kotlinx.serialization.json.JsonObject)?.takeIf { (it["p"] as? JsonPrimitive)?.content == path }?.get("src")?.let { (it as? JsonPrimitive)?.content } }

    fun removeSticker(path: String) {
        val l = loaded?.library ?: return
        val src = stampSource(l, path)
        commit(l.copy(placed = l.placed.mapValues { (_, v) -> v.filter { it.k != "s:$path" } }, stickers = l.stickers.filter { (it as? kotlinx.serialization.json.JsonObject)?.get("p")?.let { p -> (p as? JsonPrimitive)?.content } != path }))
        runCatching { File(path).delete() }
        if (src != null) runCatching { File(src).delete() }
    }

    /** Removes an artifact like [removeSticker] and returns what brings it back: its file, its entry and the places it was put on canvases. */
    fun removeStickerUndo(path: String): () -> Unit {
        val l = loaded?.library ?: return {}
        val saved = File(ctx.cacheDir, "undo-sticker-${System.nanoTime()}")
        runCatching { File(path).copyTo(saved, true) }
        val srcName = stampSource(l, path)
        val savedSrc = srcName?.let { File(ctx.cacheDir, "undo-sticker-src-${System.nanoTime()}").also { f -> runCatching { File(it).copyTo(f, true) } } }
        val entry = l.stickers.filter { (it as? kotlinx.serialization.json.JsonObject)?.get("p")?.let { p -> (p as? JsonPrimitive)?.content } == path }
        val spots = l.placed.mapValues { (_, v) -> v.filter { it.k == "s:$path" } }.filterValues { it.isNotEmpty() }
        removeSticker(path)
        return {
            runCatching { saved.copyTo(File(path), true) }
            if (srcName != null && savedSrc != null) runCatching { savedSrc.copyTo(File(srcName), true); savedSrc.delete() }
            loaded?.library?.let { cur -> commit(cur.copy(stickers = cur.stickers + entry, placed = (cur.placed.keys + spots.keys).associateWith { k -> cur.placed[k].orEmpty() + spots[k].orEmpty() })) }
            runCatching { saved.delete() }
        }
    }

    /** Sets one loose value on one block (for example the pop-out override). */
    fun setData(noteId: String, blockId: String, key: String, value: kotlinx.serialization.json.JsonElement) {
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks.map { if (it.id == blockId) it.copy(data = it.data + (key to value)) else it }))
    }

    /** Gives a book or film a different cover; what was cut out of the old one no longer applies. */
    /** A new cover; [edition] carries that edition's own title, author, publisher and page count (the year stays the book's first publication, the note's own words are never touched). */
    fun setCover(noteId: String, blockId: String, path: String, edition: Map<String, String> = emptyMap()) {
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks.map {
            if (it.id != blockId) it else {
                val d = it.data.filterKeys { k -> k !in CUT_KEYS }.toMutableMap()
                for ((k, v) in edition) if (k != "title") d[k] = kotlinx.serialization.json.JsonPrimitive(v)
                it.copy(path = path, data = d, title = edition["title"] ?: it.title)
            }
        }))
    }

    /** Switches a note's text between plain and smart (poster) layout; the assistant re-reads it so the facts are fresh. */
    fun setSmart(noteId: String, on: Boolean) {
        val n = note(noteId) ?: return
        val from = if (on) Kind.Text else Kind.Poster
        val to = if (on) Kind.Poster else Kind.Text
        upsert(n.copy(blocks = n.blocks.map { if (it.kind == from) it.copy(k = to.ordinal, data = it.data - "aiH") else it }))
    }

    /** Adds a block of plain text to the end of a note (what the brainstorm wrote). */
    fun appendText(noteId: String, text: String) {
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks + newBlock(Kind.Text, "ai${System.nanoTime()}", body = text.trim())))
    }

    /** What the assistant suggested, added as a block of its own: a small label with a hairline, then the lines. The person's words are not touched. */
    fun appendSection(noteId: String, label: String, lines: List<String>) {
        val n = note(noteId) ?: return
        val body = label + "\n" + lines.joinToString("\n")
        val b = newBlock(Kind.Text, "ai${System.nanoTime()}", body = body).copy(data = mapOf("spans" to JsonPrimitive("0,${label.length},pl")))
        upsert(n.copy(blocks = n.blocks + b))
    }

    /** Renames a tag everywhere; if the new name is already a tag the two simply become one. Its canvas marks and stickers move along. */
    fun renameTag(old: String, new: String) {
        val l = loaded?.library ?: return
        val to = new.trim().trimStart('#')
        if (to.isEmpty() || to == old) return
        val notes = l.notes.map { n -> if (old in n.tags) n.copy(tags = n.tags.map { if (it == old) to else it }.distinct()) else n }
        val moved = l.placed[old]
        val placed = if (moved == null) l.placed else (l.placed - old) + (to to (l.placed[to].orEmpty() + moved))
        commit(l.copy(notes = notes, placed = placed))
    }

    fun setPlaced(tag: String, items: List<Stuck>) {
        val l = loaded?.library ?: return
        if (l.placed[tag].orEmpty() == items) return
        commit(l.copy(placed = if (items.isEmpty()) l.placed - tag else l.placed + (tag to items)))
    }

    /** A track from a service (Spotify) becomes a note with a track card: cover, artist, album, year and a link back. */
    suspend fun addTrack(c: Cand, tag: String? = null): String {
        val id = (System.currentTimeMillis() * 1000).toString()
        val path = saveImage(c.image, imageDir(ctx))
        val data = c.data.filterValues { it.isNotEmpty() }.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) as kotlinx.serialization.json.JsonElement } +
            ("src" to kotlinx.serialization.json.JsonPrimitive("Spotify"))
        val b = newBlock(Kind.Track, "tr$id", title = c.title, path = path).copy(data = data)
        upsert(Note(id = id, blocks = listOf(b), tags = listOfNotNull(tag)))
        return id
    }

    // ---- adding things to a note, and notes from shares

    fun appendBlock(noteId: String, b: Block) {
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks + b))
    }

    /** Swaps one block for another (a drawing opened again and kept). */
    fun replaceBlock(noteId: String, blockId: String, b: Block) {
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks.map { if (it.id == blockId) b else it }))
    }

    fun removeBlock(noteId: String, blockId: String) {
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks.filterNot { it.id == blockId }))
    }

    /** A film, book or track picked from a search becomes a record on the note. */
    suspend fun appendCand(noteId: String, kind: Kind, c: Cand) {
        val path = saveImage(c.image, imageDir(ctx))
        val data = c.data.filterValues { it.isNotEmpty() }.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) as kotlinx.serialization.json.JsonElement }
        appendBlock(noteId, newBlock(kind, "r${System.nanoTime()}", title = c.title, path = path).copy(data = data))
    }

    /**
     * A film, book or song named inline in a note: it is kept in the Library as an item of its own (or the one already there is used), and the
     * note links to it. Returns the title that the link points at.
     */
    private val entityLock = kotlinx.coroutines.sync.Mutex()

    suspend fun addEntity(kind: Kind, c: Cand): String {
        // one at a time: a second tap on the same result waits for the first to be saved, then finds it already there
        entityLock.lock()
        try { return addEntityLocked(kind, c) } finally { entityLock.unlock() }
    }

    private suspend fun addEntityLocked(kind: Kind, c: Cand): String {
        val title = c.title.trim()
        val have = loaded?.library?.notes.orEmpty().firstOrNull { n -> n.isLibrary && n.blocks.any { it.kind == kind && it.title.equals(title, true) } }
        if (have != null) return have.title.ifBlank { title }   // already in the Library: link to that one
        val id = (System.currentTimeMillis() * 1000).toString()
        val path = saveImage(c.image, imageDir(ctx))
        val data = c.data.filterValues { it.isNotEmpty() }.mapValues { kotlinx.serialization.json.JsonPrimitive(it.value) as kotlinx.serialization.json.JsonElement }
        upsert(Note(id = id, blocks = listOf(newBlock(kind, "r$id", title = title, path = path).copy(data = data))))
        return title
    }

    /** A link card; the preview (title, picture, numbers for an activity) is filled in as soon as it arrives. */
    fun appendLink(noteId: String, url: String) {
        val id = "l${System.nanoTime()}"
        appendBlock(noteId, newBlock(Kind.Link, id, body = url.trim()))
        scope.launch { fillLink(noteId, id) }
    }

    suspend fun fillLink(noteId: String, blockId: String) {
        val b = note(noteId)?.blocks?.firstOrNull { it.id == blockId } ?: return
        val p = linkPreview(b.body.trim())
        if (p.isEmpty()) return
        val path = saveImage(p["image"], imageDir(ctx))
        val icon = saveImage(p["icon"], imageDir(ctx), 100)
        val extra = (LINK_KEYS.mapNotNull { k -> p[k]?.takeIf { it.isNotEmpty() }?.let { k to (JsonPrimitive(it) as kotlinx.serialization.json.JsonElement) } } +
            listOfNotNull(icon?.let { "icon" to (JsonPrimitive(it) as kotlinx.serialization.json.JsonElement) }, "rev" to (JsonPrimitive("2") as kotlinx.serialization.json.JsonElement))).toMap()
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks.map { if (it.id == blockId) it.copy(title = b.title.ifEmpty { p["title"] ?: "" }, path = path ?: it.path, data = it.data + extra) else it }))
    }

    /** A recipe read from a web page. Returns false when the page has none. */
    suspend fun appendRecipe(noteId: String, url: String): Boolean {
        val r = importRecipe(url.trim())
        if (r.isEmpty()) return false
        val path = saveImage(r["image"], imageDir(ctx))
        val data = listOf("ingredients", "steps", "time", "servings", "url").mapNotNull { k -> r[k]?.takeIf { it.isNotEmpty() }?.let { k to (JsonPrimitive(it) as kotlinx.serialization.json.JsonElement) } }.toMap()
        appendBlock(noteId, newBlock(Kind.Recipe, "r${System.nanoTime()}", title = r["title"].orEmpty(), path = path).copy(data = data))
        return true
    }

    /** Fire-and-forget versions that outlive the sheet that asked for them. */
    fun addCand(noteId: String, kind: Kind, c: Cand) { scope.launch { appendCand(noteId, kind, c) } }
    fun addPhotos(noteId: String, uris: List<Uri>) { scope.launch { appendPhotos(noteId, uris) } }

    /** Takes up a suggestion: a link card for a search, or a tag. */
    fun addIdea(noteId: String, i: Idea) {
        val n = note(noteId) ?: return
        if (i.kind == "tag") { upsert(n.copy(tags = (n.tags + i.tag).distinct())); return }
        if (i.url.isBlank()) { upsert(n.copy(blocks = n.blocks + newBlock(Kind.Text, "tip${System.nanoTime()}", body = i.title + "\n" + i.body))); return }
        val id = "l${System.nanoTime()}"
        upsert(n.copy(blocks = n.blocks + newBlock(Kind.Link, id, title = i.title, body = i.url)))
    }

    /** Hides a suggestion for good (kept on the photo it came from). */
    fun dismissIdea(noteId: String, i: Idea) {
        val n = note(noteId) ?: return
        upsert(n.copy(blocks = n.blocks.map { if (it.id == i.blockId) it.copy(data = it.data + ("ideaOff" to JsonPrimitive((it.field("ideaOff").split('|').filter { s -> s.isNotEmpty() } + i.id).joinToString("|")))) else it }))
    }

    suspend fun appendPhotos(noteId: String, uris: List<Uri>) {
        for (u in uris) importPhoto(u, "p${System.nanoTime()}")?.let { appendBlock(noteId, it) }
    }

    /** Something shared from another app becomes a note straight away: links as link cards, pictures imported, the rest as words. */
    suspend fun addShare(sh: Share, tag: String? = null): String {
        val id = (System.currentTimeMillis() * 1000).toString()
        val urls = Regex("https?://[^\\s]+").findAll(sh.text).map { it.value.trimEnd('.', ',', ')') }.distinct().take(2).toList()
        val words = urls.fold(sh.text) { acc, u -> acc.replace(u, "") }.trim()
        val blocks = buildList {
            if (sh.title.isNotBlank() && urls.isEmpty()) add(newBlock(Kind.Bare, "t$id", title = sh.title.trim()))
            if (words.isNotBlank()) add(newBlock(Kind.Text, "in_$id", body = words))
            for ((i, u) in urls.withIndex()) add(newBlock(Kind.Link, "l$id$i", title = sh.title.trim().takeIf { urls.size == 1 && it.isNotBlank() } ?: "", body = u))
        }
        upsert(Note(id = id, blocks = blocks, tags = listOfNotNull(tag)))
        for ((i, _) in urls.withIndex()) scope.launch { fillLink(id, "l$id$i") }
        scope.launch { for (u in sh.uris) importPhoto(u, "p${System.nanoTime()}")?.let { appendBlock(id, it) } }
        return id
    }

    /** A markdown file becomes a note: its first heading is the title, the rest keeps its formatting, task lines become a checklist. */
    fun addMarkdown(fileName: String, src: String): String {
        val id = (System.currentTimeMillis() * 1000 + (System.nanoTime() % 1000)).toString()
        val r = Markdown.parse(src, fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim())
        val blocks = buildList {
            if (r.title.isNotBlank()) add(newBlock(Kind.Bare, "t$id", title = r.title))
            if (r.text.isNotBlank()) add(newBlock(Kind.Text, "in_$id", body = r.text).copy(data = if (r.spans.isNotEmpty()) mapOf("spans" to JsonPrimitive(r.spans)) else emptyMap()))
            if (r.tasks.isNotEmpty()) add(newBlock(Kind.Checklist, "c$id", title = "List", items = r.tasks))
        }
        upsert(Note(id = id, blocks = blocks))
        harvestLinks(id)
        return id
    }

    // ---- inline editing: the note page edits in place, so each field saves on its own

    /** A new note with one empty block of [kind] (text or checklist), ready to type into. Returns its id. */
    fun newDraft(kind: Kind, tag: String? = null, starter: Boolean = false): String {
        val id = (System.currentTimeMillis() * 1000).toString()
        // a profile made for something can start a plain note or checklist with its first lines (a dated title, a packing list)
        val kit = if (starter) Kits.forProfile(profileId) else null
        val st = if (kind == Kind.Checklist) kit?.startList else kit?.start
        val b = if (kind == Kind.Checklist) newBlock(Kind.Checklist, "in_$id", title = "List", items = st?.items.orEmpty().filter { it.isNotBlank() } + "")
        else newBlock(Kind.Text, "in_$id", body = st?.body.orEmpty())
        val title = st?.titleNow().orEmpty()
        val blocks = if (title.isNotBlank()) listOf(newBlock(Kind.Bare, "t${System.nanoTime()}", title = title), b) else listOf(b)
        upsert(Note(id = id, blocks = blocks, tags = listOfNotNull(tag)))
        // a note left exactly as it began is not worth keeping
        if (st != null) note(id)?.let { seeded[id] = it.blocks.map { x -> listOf(x.title, x.body, x.items) } }
        return id
    }

    private val seeded = HashMap<String, List<Any?>>()

    fun addTag(noteId: String, tag: String) { note(noteId)?.let { n -> if (n.tags.none { it.equals(tag, true) }) upsert(n.copy(tags = n.tags + tag)) } }

    /** Throws away a note that was started and left blank. */
    fun discardIfEmpty(id: String) {
        val n = note(id) ?: return
        val untouched = seeded[id]?.let { it == n.blocks.map { x -> listOf(x.title, x.body, x.items) } } == true
        val blank = untouched || n.blocks.all { b ->
            when (b.kind) {
                Kind.Text, Kind.Bare -> b.body.isBlank() && b.title.isBlank()
                Kind.Checklist -> b.checkItems.all { it.isBlank() }
                else -> false
            }
        }
        if (blank) delete(id, hard = true)
    }

    /** Sets the note's own title, kept in a title-only block (older notes kept it on their text block). */
    fun setTitle(noteId: String, title: String) {
        val n = note(noteId) ?: return
        val t = title.trim()
        val has = n.blocks.indexOfFirst { it.kind != Kind.Checklist && it.title.isNotBlank() }
        val blocks = when {
            has >= 0 -> n.blocks.mapIndexed { i, b -> if (i == has) b.copy(title = t) else b }
                .filterNot { it.kind == Kind.Bare && it.title.isBlank() }
            t.isNotEmpty() -> listOf(newBlock(Kind.Bare, "t${System.nanoTime()}", title = t)) + n.blocks
            else -> n.blocks
        }
        upsert(n.copy(blocks = blocks))
    }

    /** Sets the words of a text block; a block that does not exist yet (id [blockId]) is created at the end of the words. */
    fun setBody(noteId: String, blockId: String, text: String) {
        val n = note(noteId) ?: return
        val blocks = if (n.blocks.any { it.id == blockId }) n.blocks.map { if (it.id == blockId) it.copy(body = text, data = it.data - "aiH") else it }
        else if (text.isBlank()) n.blocks
        else n.blocks + newBlock(Kind.Text, blockId, body = text)
        upsert(n.copy(blocks = blocks))
    }

    /** Words with their formatting: spans are kept in the block's data, [indent] turns on first-line indents. */
    fun setRich(noteId: String, blockId: String, text: String, spans: String, indent: Boolean) {
        val n = note(noteId) ?: return
        val blocks = if (n.blocks.any { it.id == blockId }) n.blocks.map {
            if (it.id == blockId) it.copy(body = text, data = (it.data - "aiH") + ("spans" to JsonPrimitive(spans)) + ("indent" to JsonPrimitive(if (indent) 1 else 0))) else it
        } else if (text.isBlank()) n.blocks
        else n.blocks + newBlock(Kind.Text, blockId, body = text).copy(data = mapOf("spans" to JsonPrimitive(spans), "indent" to JsonPrimitive(if (indent) 1 else 0)))
        upsert(n.copy(blocks = blocks))
        harvestLinks(noteId)
    }

    /** Every web address typed into a note (once it is finished: followed by a space or a new line) also becomes a link card, so it lands in the Library. */
    private fun harvestLinks(noteId: String) {
        val n = note(noteId) ?: return
        val have = n.blocks.filter { it.kind == Kind.Link }.map { it.body.trim().trimEnd('/') }.toSet()
        val urls = n.blocks.filter { it.kind == Kind.Text }
            .flatMap { b -> Regex("""https?://[^\s]+(?=\s)""").findAll(b.body).map { it.value.trimEnd('.', ',', ')', ';', '!', '?') }.toList() }
            .distinct().filter { it.trimEnd('/') !in have }.take(3)
        for (u in urls) appendLink(noteId, u)
    }

    /** Sets the rows of a checklist; blank rows are left out. */
    fun setItems(noteId: String, blockId: String, items: List<String>) {
        val n = note(noteId) ?: return
        val keep = items.filter { it.isNotBlank() }
        upsert(n.copy(blocks = n.blocks.map { if (it.id == blockId) it.copy(items = keep, body = keep.joinToString("\n")) else it }))
    }

    fun toggleStar(noteId: String) {
        val n = note(noteId) ?: return
        upsert(n.copy(starred = !n.starred))
    }

    /** Crosses an item of a note's checklist off, or back on. Items are marked "x " as in the old app. */
    fun toggleItem(noteId: String, blockId: String, index: Int) {
        val n = note(noteId) ?: return
        fun flip(s: String) = if (s.startsWith("x ")) escItem(s.substring(2)) else "x $s"
        upsert(n.copy(blocks = n.blocks.map { b ->
            when {
                b.id != blockId -> b
                b.items.isNotEmpty() -> b.copy(items = b.items.mapIndexed { i, s -> if (i == index) flip(s) else s })
                else -> b.copy(body = b.body.lines().filter { it.isNotBlank() }.mapIndexed { i, s -> if (i == index) flip(s) else s }.joinToString("\n"))
            }
        }))
    }

    /** Adds the notes of a restored backup that are not here yet; existing notes are never overwritten. Returns how many were added. */
    fun merge(lib: Library): Int {
        val cur = loaded?.takeIf { it.error == null }?.library ?: return 0
        val have = (cur.notes + cur.archive + cur.trash).map { it.id }.toSet()
        val fresh = lib.notes.filter { it.id !in have }
        val freshArchive = lib.archive.filter { it.id !in have }
        val freshTrash = lib.trash.filter { it.id !in have }
        fun sp(e: kotlinx.serialization.json.JsonElement) = ((e as? kotlinx.serialization.json.JsonObject)?.get("p") as? kotlinx.serialization.json.JsonPrimitive)?.content
        val haveStickers = cur.stickers.mapNotNull { sp(it) }.toSet()
        val freshStickers = lib.stickers.filter { s -> sp(s)?.let { it !in haveStickers } ?: false }
        val placed = cur.placed + lib.placed.filterKeys { it !in cur.placed }
        val n = fresh.size + freshArchive.size + freshTrash.size
        if (n > 0 || freshStickers.isNotEmpty() || placed.size != cur.placed.size)
            commit(cur.copy(notes = cur.notes + fresh, archive = cur.archive + freshArchive, trash = cur.trash + freshTrash, stickers = cur.stickers + freshStickers, placed = placed))
        return n
    }

    /** Several notes in one write (the canvas stores every card it had to move at once). */
    fun upsertAll(ns: List<Note>) {
        val l = loaded?.library ?: return
        val by = ns.associateBy { it.id }
        commit(l.copy(notes = l.notes.map { by[it.id] ?: it }))
    }

    /** Deleting moves a note to the trash for 30 days; [hard] (a blank draft) throws it away at once. */
    fun delete(id: String, hard: Boolean = false) {
        val l = loaded?.library ?: return
        val n = l.notes.firstOrNull { it.id == id } ?: return
        TripAlerts.cancel(ctx, id)
        commit(l.copy(notes = l.notes.filter { it.id != id }, trash = if (hard) l.trash else l.trash + n.copy(trashedAt = System.currentTimeMillis())))
    }

    // ---- several notes at once (the selection on the home grid)
    fun setOrder(ids: List<String>) { val l = loaded?.library ?: return; commit(l.copy(order = ids)) }
    fun starMany(ids: Set<String>, on: Boolean) { val l = loaded?.library ?: return; commit(l.copy(notes = l.notes.map { if (it.id in ids) it.copy(starred = on) else it })) }
    fun colorMany(ids: Set<String>, color: Int) { val l = loaded?.library ?: return; commit(l.copy(notes = l.notes.map { if (it.id in ids) it.copy(color = color) else it })) }
    fun archiveMany(ids: Set<String>) {
        val l = loaded?.library ?: return
        commit(l.copy(notes = l.notes.filter { it.id !in ids }, archive = l.archive + l.notes.filter { it.id in ids }))
    }
    fun deleteMany(ids: Set<String>) {
        val l = loaded?.library ?: return
        val gone = l.notes.filter { it.id in ids }
        gone.forEach { TripAlerts.cancel(ctx, it.id); Reminders.cancel(ctx, it.id) }
        val now = System.currentTimeMillis()
        commit(l.copy(notes = l.notes.filter { it.id !in ids }, trash = l.trash + gone.map { it.copy(trashedAt = now) }))
    }

    /** Puts a note away without deleting it. */
    fun archive(id: String) {
        val l = loaded?.library ?: return
        val n = l.notes.firstOrNull { it.id == id } ?: return
        commit(l.copy(notes = l.notes.filter { it.id != id }, archive = l.archive + n))
    }

    /** Brings a note back from the archive or the trash. */
    fun restore(id: String) {
        val l = loaded?.library ?: return
        val n = (l.archive + l.trash).firstOrNull { it.id == id } ?: return
        commit(l.copy(notes = l.notes + n.copy(trashedAt = 0), archive = l.archive.filter { it.id != id }, trash = l.trash.filter { it.id != id }))
    }

    /** Removes a trashed note for good (all of them when [id] is null). */
    fun purge(id: String?) {
        val l = loaded?.library ?: return
        commit(l.copy(trash = if (id == null) emptyList() else l.trash.filter { it.id != id }))
    }

    private fun commit(lib: Library) {
        if (loaded?.error != null) return   // the notes could not be read: writing what is in memory would replace them
        loaded = Loaded(lib, Source.Own)
        val pid = profileId   // a save that is still running when the profile changes goes to the profile it was made in
        scope.launch { Store.save(ctx, lib, pid); com.b72.keep_canvas.widget.TripWidget.refresh(ctx); com.b72.keep_canvas.widget.ArtifactWidget.refresh(ctx) }
    }

    /** Copies a picked photo into our own folder and measures it (height / width, clamped like the old cards). */
    suspend fun importPhoto(uri: Uri, id: String): Block? {
        if (ctx.contentResolver.getType(uri) == "application/pdf") return importPdf(uri, id)
        return importImage(uri, id)
    }

    /** A shared PDF (a ticket, a bill): its first page becomes the picture and the words of up to four pages are read for search. */
    private suspend fun importPdf(uri: Uri, id: String): Block? = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(ctx.cacheDir, "in_${System.nanoTime()}.pdf")
            ctx.contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            val text = StringBuilder()
            var block: Block? = null
            android.os.ParcelFileDescriptor.open(tmp, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                android.graphics.pdf.PdfRenderer(fd).use { r ->
                    for (i in 0 until minOf(r.pageCount, 4)) r.openPage(i).use { pg ->
                        val w = 1600
                        val h = (pg.height * w.toDouble() / pg.width).toInt().coerceAtLeast(1)
                        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        pg.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        Ocr.readBitmap(bmp)?.takeIf { it.isNotBlank() }?.let { text.append(it).append('\n') }
                        if (i == 0) {
                            val f = File(imageDir(ctx), "${System.currentTimeMillis()}_${id.takeLast(4)}.jpg")
                            f.outputStream().use { o -> bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, o) }
                            block = newBlock(Kind.Photo, id, path = f.path, aspect = (h.toDouble() / w).coerceIn(.6, 1.4))
                        }
                        bmp.recycle()
                    }
                }
            }
            tmp.delete()
            block?.copy(data = mapOf("ocr" to JsonPrimitive(text.toString().trim())))
        }.getOrNull()
    }

    private suspend fun importImage(uri: Uri, id: String): Block? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(ctx.filesDir, "b72/photos").apply { mkdirs() }
            val f = File(dir, "${System.currentTimeMillis()}_${id.takeLast(4)}.jpg")
            ctx.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, o)
            val turned = runCatching { ExifInterface(f.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1) in setOf(5, 6, 7, 8)
            val w = (if (turned) o.outHeight else o.outWidth).coerceAtLeast(1)
            val h = (if (turned) o.outWidth else o.outHeight).coerceAtLeast(1)
            newBlock(Kind.Photo, id, path = f.path, aspect = (h.toDouble() / w).coerceIn(.6, 1.4))
        }.getOrNull()
    }
}

/** Where downloaded posters, covers and link images are kept. */
fun imageDir(ctx: Context) = File(ctx.filesDir, "b72/photos").apply { mkdirs() }

private val CUT_KINDS = setOf(Kind.Photo, Kind.Recipe)

/** True when a picture still has its text read or its subject cut. */
const val OCR_V = 2.0

fun needsWork(b: Block) = ideasStale(b) || (b.path != null && ((b.kind == Kind.Photo && ("ocr" !in b.data || b.dbl("ocrV") != OCR_V || "lbl" !in b.data)) || (b.kind in CUT_KINDS && cutStale(b)))) || tripStale(b) || aiStale(b) || entStale(b)

/** True until the photo has been cut with the current recipe. */
fun cutStale(b: Block) = (b.dbl("cutV") ?: 0.0) < CUT_VERSION
