package com.b72.keep_canvas.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * What the canvas looks like on the screen right now, copied from the window itself like a screenshot of that rectangle, so the picture can never
 * differ from what is seen. The caller hides the buttons and the top blur first. Null if the window could not be copied.
 */
suspend fun captureBoard(ctx: Context, area: androidx.compose.ui.geometry.Rect): Bitmap? {
    val activity = generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull() ?: return null
    val r = android.graphics.Rect(area.left.toInt(), area.top.toInt(), area.right.toInt(), area.bottom.toInt())
    if (r.width() <= 0 || r.height() <= 0) return null
    val bmp = Bitmap.createBitmap(r.width(), r.height(), Bitmap.Config.ARGB_8888)
    val ok = suspendCancellableCoroutine<Boolean> { k ->
        PixelCopy.request(activity.window, r, bmp, PixelCopy.OnPixelCopyFinishedListener { code -> k.resume(code == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
    }
    return if (ok) bmp else null
}

/** Sends a picture of a canvas to whichever app the person picks. */
suspend fun shareBoardImage(ctx: Context, shot: Bitmap, name: String) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val safe = name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "canvas" }
        // a new name every time: the share sheet keeps its preview of a file by its address, so a reused name shows the first picture for ever
        dir.listFiles()?.forEach { it.delete() }
        File(dir, "$safe-canvas-${System.currentTimeMillis()}.png").also { f -> f.outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    intent.clipData = android.content.ClipData.newRawUri(name, uri)
    runCatching { ctx.startActivity(Intent.createChooser(intent, "Share canvas as image").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
