package com.b72.keep_canvas.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.b72.keep_canvas.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Updates from the project's GitHub releases: finds the newest release, downloads its APK, checks that Android will accept it as an update
 * of this app, and hands it to the system installer. Nothing is sent anywhere but the two requests to GitHub, and nothing is installed without
 * the system's own confirmation.
 */
object Updater {
    const val REPO = "11dot04/B-72"

    class Release(val tag: String, val name: String, val notes: String, val apkUrl: String, val size: Long)

    /** The newer release found by the last check, if any. The menu reads this to say an update is waiting. */
    var available by mutableStateOf<Release?>(null)
        private set

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("updater", Context.MODE_PRIVATE)

    fun autoCheck(ctx: Context) = prefs(ctx).getBoolean("auto", true)
    fun setAutoCheck(ctx: Context, on: Boolean) { prefs(ctx).edit().putBoolean("auto", on).apply() }

    val current: String get() = BuildConfig.VERSION_NAME

    /** "v1.2.10" against "1.2.9": compared number by number, so 1.2.10 is the newer. Anything after a dash, such as -rc1, is ignored. */
    fun isNewer(tag: String, have: String = current): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+').split('.').map { it.toIntOrNull() ?: 0 }
        val a = parts(tag); val b = parts(have)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Asks GitHub for the newest release. Null when it cannot be read (offline, rate limited, or no release); [available] is updated either way. */
    suspend fun check(ctx: Context): Result<Release?> = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
            c.connectTimeout = 12_000; c.readTimeout = 12_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "B-72/${BuildConfig.VERSION_NAME}")
            try {
                if (c.responseCode == 404) { available = null; return@runCatching null }
                if (c.responseCode != 200) error("GitHub answered ${c.responseCode}")
                val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                val assets = j.optJSONArray("assets")
                var apk: JSONObject? = null
                if (assets != null) for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk", ignoreCase = true)) { apk = a; break }
                }
                prefs(ctx).edit().putLong("last", System.currentTimeMillis()).apply()
                val tag = j.optString("tag_name")
                if (apk == null || tag.isBlank()) { available = null; return@runCatching null }
                val rel = Release(tag, j.optString("name").ifBlank { tag }, j.optString("body"), apk.getString("browser_download_url"), apk.optLong("size", 0L))
                available = if (isNewer(tag)) rel else null
                rel
            } finally { c.disconnect() }
        }
    }

    /** The quiet check on opening the app: at most once a day, and only when the person has not turned it off. */
    suspend fun autoCheckIfDue(ctx: Context) {
        if (!autoCheck(ctx)) return
        if (System.currentTimeMillis() - prefs(ctx).getLong("last", 0L) < 24L * 60 * 60 * 1000) return
        check(ctx)
    }

    /** Downloads the release's APK, reporting progress from 0 to 1. The file is replaced if it was fetched before. */
    suspend fun download(ctx: Context, rel: Release, progress: (Float) -> Unit): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "B-72-${rel.tag.filter { it.isLetterOrDigit() || it == '.' || it == '-' }}.apk")
            val c = URL(rel.apkUrl).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "B-72/${BuildConfig.VERSION_NAME}")
            try {
                if (c.responseCode != 200) error("GitHub answered ${c.responseCode}")
                val total = c.contentLengthLong.takeIf { it > 0 } ?: rel.size
                var done = 0L; var last = -1
                c.inputStream.use { input ->
                    file.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n); done += n
                            if (total > 0) {
                                val pct = (done * 100 / total).toInt()
                                if (pct != last) { last = pct; progress((done.toFloat() / total).coerceIn(0f, 1f)) }
                            }
                        }
                    }
                }
                if (total > 0 && done != total) error("The download was cut short")
            } finally { c.disconnect() }
            file
        }
    }

    /**
     * Whether Android will take this file as an update of the installed app: it must be a readable APK for this package, newer, and signed with
     * the same key. Returns a sentence saying what is wrong, or null when it is fine. A file signed with another key would be refused by the
     * installer anyway, so this says why before it tries.
     */
    @Suppress("DEPRECATION")
    fun problem(ctx: Context, file: File): String? {
        val pm = ctx.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val theirs = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return "The downloaded file is not a readable app."
        if (theirs.packageName != ctx.packageName) return "The downloaded file is a different app."
        val mine = pm.getPackageInfo(ctx.packageName, flags)
        if (theirs.longVersionCode <= mine.longVersionCode) return "That build is not newer than the one installed."
        fun keys(p: android.content.pm.PackageInfo) = p.signingInfo?.apkContentsSigners?.map { it.toByteArray().contentHashCode() }?.toSet().orEmpty()
        val a = keys(theirs); val b = keys(mine)
        if (a.isEmpty() || (a intersect b).isEmpty()) {
            return "This build is signed with a different key from the installed app, so Android will not update it in place. Back up first: installing it means removing the current app, and its data with it."
        }
        return null
    }

    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    /** Opens the system screen where installs from this app are allowed. */
    fun allowInstalls(ctx: Context) {
        runCatching {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Hands the file to the system installer, which asks for the final confirmation. */
    fun install(ctx: Context, file: File) {
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }
}
