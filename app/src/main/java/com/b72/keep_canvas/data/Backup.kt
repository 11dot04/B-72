package com.b72.keep_canvas.data

import android.content.Context
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * One zip holds the whole second mind: library.json plus every photo and cut-out it points at.
 * Paths inside the zip are relative ("media/..."), so a backup restores on any phone.
 */
object Backup {
    private const val LIB = "library.json"
    private const val MEDIA = "media/"

    private fun mediaName(path: String) = "${path.hashCode().toUInt()}_${File(path).name}"

    /** Block fields that hold a picture path besides [Block.path]. */
    private val PATH_KEYS = listOf("cut", "icon", "inkBg")

    /** Rewrites every picture path in the library (notes, archive, trash, stickers, canvas placements) through [f]. */
    private fun mapPaths(lib: Library, f: (String?) -> String?): Library {
        fun note(n: Note) = n.copy(blocks = n.blocks.map { b ->
            var d = b.data
            for (k in PATH_KEYS) { val v = b.str(k); if (!v.isNullOrEmpty()) d = d + (k to JsonPrimitive(f(v))) }
            b.copy(path = f(b.path), data = d)
        })
        return lib.copy(
            notes = lib.notes.map { note(it) },
            archive = lib.archive.map { note(it) },
            trash = lib.trash.map { note(it) },
            stickers = lib.stickers.map { s ->
                val o = s as? JsonObject
                val p = (o?.get("p") as? JsonPrimitive)?.content
                val src = (o?.get("src") as? JsonPrimitive)?.content
                if (o != null && p != null) {
                    // a stamp also keeps the photo it was cut from
                    val m = o.toMutableMap()
                    m["p"] = JsonPrimitive(f(p))
                    if (src != null) m["src"] = JsonPrimitive(f(src))
                    JsonObject(m)
                } else s
            },
            placed = lib.placed.mapValues { (_, l) -> l.map { s -> if (s.k.startsWith("s:")) s.copy(k = "s:" + f(s.k.removePrefix("s:"))) else s } },
        )
    }

    fun export(lib: Library, out: OutputStream) {
        ZipOutputStream(out.buffered()).use { zip ->
            val written = HashSet<String>()
            fun pack(path: String?): String? {
                if (path.isNullOrEmpty()) return path
                val f = File(path)
                if (!f.exists()) return path
                val name = MEDIA + mediaName(path)
                if (written.add(name)) {
                    zip.putNextEntry(ZipEntry(name))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                return name
            }
            val packed = mapPaths(lib) { pack(it) }
            zip.putNextEntry(ZipEntry(LIB))
            zip.write(AppJson.encodeToString(Library.serializer(), packed).toByteArray())
            zip.closeEntry()
        }
    }

    /** Unpacks the media into our photo folder and returns the library with real paths, or null if this is not a B-72 backup. */
    fun read(ctx: Context, input: InputStream): Library? {
        val dir = imageDir(ctx)
        var json: String? = null
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                when {
                    e.name == LIB -> json = zip.readBytes().decodeToString()
                    e.name.startsWith(MEDIA) -> {
                        val target = File(dir, e.name.removePrefix(MEDIA).substringAfterLast('/'))
                        if (!target.exists()) target.outputStream().use { zip.copyTo(it) }
                    }
                }
            }
        }
        val lib = json?.let { runCatching { AppJson.decodeFromString(Library.serializer(), it) }.getOrNull() } ?: return null
        fun real(p: String?) = if (p != null && p.startsWith(MEDIA)) File(dir, p.removePrefix(MEDIA).substringAfterLast('/')).absolutePath else p
        return mapPaths(lib) { real(it) }
    }
}
