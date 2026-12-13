package com.b72.keep_canvas.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Sends what a canvas shows right now as a picture: its cards, arrows, drawings and stamps (not the buttons over them), on the canvas's own ground.
 * [layer] holds the board's content as it was last drawn; [ground] is the board's background colour as an ARGB int.
 */
suspend fun shareCanvasImage(ctx: Context, layer: GraphicsLayer, ground: Int, name: String) {
    val shot = layer.toImageBitmap().asAndroidBitmap()
    // a hardware bitmap cannot be drawn onto a software canvas
    val soft = if (shot.config == Bitmap.Config.HARDWARE) shot.copy(Bitmap.Config.ARGB_8888, false) else shot
    val out = Bitmap.createBitmap(soft.width, soft.height, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(out)
    c.drawColor(ground)
    c.drawBitmap(soft, 0f, 0f, null)
    val file = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val safe = name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "canvas" }
        File(dir, "$safe-canvas.png").also { f -> f.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    intent.clipData = android.content.ClipData.newRawUri(name, uri)
    runCatching { ctx.startActivity(Intent.createChooser(intent, "Share canvas as image").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
