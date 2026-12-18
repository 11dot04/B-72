package com.b72.keep_canvas.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.b72.keep_canvas.data.Images

/** One button on the viewer's floating pill. [run] may return a short message to show for a moment. */
class ViewerTool(val icon: ImageVector, val label: String, val active: Boolean = false, val run: () -> String?)

/** Full-screen photos: swipe between them, pinch or double-tap to zoom, drag to look around when zoomed. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewer(paths: List<String>, start: Int, onClose: () -> Unit, tools: (Int) -> List<ViewerTool> = { emptyList() }, bar: Color = Color(0xFF2B2B2B), ink: Color = Color.White) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val pager = rememberPagerState(start.coerceIn(0, (paths.size - 1).coerceAtLeast(0))) { paths.size }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 12.dp) { i -> ZoomPage(paths[i]) }
            IconButton(
                onClose, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = .45f), contentColor = Color.White),
            ) { Icon(Icons.Rounded.Close, "Close") }
            val list = tools(pager.currentPage)
            var note by remember { mutableStateOf<String?>(null) }
            androidx.compose.runtime.LaunchedEffect(note) { if (note != null) { kotlinx.coroutines.delay(2200); note = null } }
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                note?.let {
                    Text(
                        it, color = Color.White, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 12.dp).padding(horizontal = 24.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                if (paths.size > 1) Text(
                    "${pager.currentPage + 1} / ${paths.size}", color = Color.White, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(bottom = if (list.isEmpty()) 0.dp else 12.dp),
                )
                if (list.isNotEmpty()) Row(
                    Modifier.shadow(8.dp, CircleShape).clip(CircleShape).background(bar).padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (t in list) {
                        Row(
                            Modifier.clip(CircleShape).background(if (t.active) ink.copy(alpha = .16f) else Color.Transparent)
                                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = t.label) { note = t.run() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(t.icon, null, Modifier.size(20.dp), tint = ink)
                            Spacer(Modifier.width(8.dp))
                            Text(t.label, color = ink, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomPage(path: String) {
    val img by produceState<ImageBitmap?>(Images.peek(path, 2000), path) { value = Images.load(path, 2000) }
    var scale by remember { mutableFloatStateOf(1f) }
    var off by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { if (scale > 1f) { scale = 1f; off = Offset.Zero } else scale = 2.5f })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val ev = awaitPointerEvent()
                        val z = ev.calculateZoom()
                        val pan = ev.calculatePan()
                        if (z != 1f || scale > 1f) {
                            scale = (scale * z).coerceIn(1f, 6f)
                            off = if (scale <= 1f) Offset.Zero else off + pan
                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        img?.let {
            Image(
                it, null, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y },
                contentScale = ContentScale.Fit,
            )
        }
    }
}
