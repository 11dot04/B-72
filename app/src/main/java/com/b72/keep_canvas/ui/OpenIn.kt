package com.b72.keep_canvas.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.layout.Box
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Block
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.field

/** A web address a song, book or film can be looked up at; a phone app that claims it opens instead of the browser. */
private class Site(val name: String, val url: String)

private fun sitesFor(b: Block, noteTitle: String): List<Site> {
    fun v(k: String) = b.field(k)
    val title = b.title.ifBlank { noteTitle }.trim()
    fun q(vararg parts: String) = Uri.encode(parts.filter { it.isNotBlank() }.joinToString(" "))
    return when (b.kind) {
        Kind.Track -> listOfNotNull(
            v("url").takeIf { it.startsWith("http") }?.let { Site(v("src").ifEmpty { "Song" }, it) },
            Site("Spotify", "https://open.spotify.com/search/" + q(title, v("artist"))),
            Site("YouTube Music", "https://music.youtube.com/search?q=" + q(title, v("artist"))),
            Site("Apple Music", "https://music.apple.com/search?term=" + q(title, v("artist"))),
        )
        Kind.Book -> listOf(
            Site("Goodreads", "https://www.goodreads.com/search?q=" + q(title, v("author"))),
            Site("Open Library", "https://openlibrary.org/search?q=" + q(title, v("author"))),
            Site("Google Books", "https://books.google.com/books?q=" + q(title, v("author"))),
        )
        Kind.Film -> listOf(
            Site("Letterboxd", "https://letterboxd.com/search/" + q(title) + "/"),
            Site("IMDb", "https://www.imdb.com/find/?q=" + q(title, v("year"))),
            Site("JustWatch", "https://www.justwatch.com/search?q=" + q(title)),
        )
        else -> emptyList()
    }
}

private class Target(val label: String, val pkg: String?, val url: String)

/** The installed apps that handle each site's address (browsers left out), else the site itself, which opens in the browser. */
private fun targetsFor(ctx: android.content.Context, sites: List<Site>): List<Target> {
    val pm = ctx.packageManager
    fun handlers(url: String) = runCatching {
        pm.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE), PackageManager.MATCH_ALL)
    }.getOrDefault(emptyList())
    val browsers = handlers("https://example.com/").map { it.activityInfo.packageName }.toSet()
    val seen = HashSet<String>()
    val out = ArrayList<Target>()
    for (s in sites) {
        val apps = handlers(s.url).map { it.activityInfo.packageName }.filter { it !in browsers && it != ctx.packageName }.distinct()
        if (apps.isEmpty()) out += Target(s.name, null, s.url)
        else for (p in apps) if (seen.add(p)) out += Target(runCatching { pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString() }.getOrDefault(s.name), p, s.url)
    }
    return out
}

/** The app's monochrome layer when it has one (Android 13 and later), else its foreground, drawn as a plain mask to be tinted. */
private fun maskOf(ctx: android.content.Context, pkg: String): ImageBitmap? = runCatching {
    val d = ctx.packageManager.getApplicationIcon(pkg)
    val layer = if (d is AdaptiveIconDrawable) (if (Build.VERSION.SDK_INT >= 33) d.monochrome else null) ?: d.foreground else d
    val s = 108
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    layer.setBounds(0, 0, s, s)
    layer.draw(Canvas(bmp))
    bmp.asImageBitmap()
}.getOrNull()

/** "Open in": one long pill with a play icon; it opens a small menu of the music, book or film apps this phone has (one app is opened straight away). */
@Composable
fun OpenInRow(b: Block, noteTitle: String, fg: Color, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val targets = remember(b.id, b.title, b.field("url"), b.field("artist"), b.field("author")) { targetsFor(ctx, sitesFor(b, noteTitle)) }
    if (targets.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    fun launch(t: Target) {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(t.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        t.pkg?.let { i.setPackage(it) }
        runCatching { ctx.startActivity(i) }.onFailure { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(t.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
    val cs = MaterialTheme.colorScheme
    Box(modifier.padding(top = 14.dp)) {
        Box(
            Modifier.height(48.dp).width(96.dp).clip(CircleShape).background(cs.secondaryContainer)
                .clickable(onClickLabel = "Open in an app") { if (targets.size == 1) launch(targets[0]) else open = true },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.PlayArrow, "Open in an app", tint = cs.onSecondaryContainer) }
        DropdownMenu(open, { open = false }) {
            for (t in targets) {
                val mask = remember(t.pkg) { t.pkg?.let { maskOf(ctx, it) } }
                DropdownMenuItem(
                    text = { Text(t.label) },
                    onClick = { open = false; launch(t) },
                    leadingIcon = {
                        // an adaptive icon's picture sits in the middle two-thirds of its square, so the square is drawn half again larger than the space it takes
                        if (mask != null) Image(mask, null, Modifier.requiredSize(36.dp), colorFilter = ColorFilter.tint(cs.onSurface, BlendMode.SrcIn))
                        else Icon(Icons.AutoMirrored.Rounded.OpenInNew, null)
                    },
                )
            }
        }
    }
}
