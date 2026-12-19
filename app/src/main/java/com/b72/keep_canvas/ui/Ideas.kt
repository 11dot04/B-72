@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.b72.keep_canvas.ui

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Idea

private fun iconFor(kind: String) = when (kind) {
    "shop" -> Icons.Rounded.ShoppingBag
    "style" -> Icons.Rounded.Checkroom
    "recipe" -> Icons.Rounded.Restaurant
    "care" -> Icons.Rounded.Eco
    "review" -> Icons.Rounded.Search
    "similar" -> Icons.Rounded.Palette
    "tip" -> Icons.Rounded.AutoAwesome
    "tag" -> Icons.Rounded.Tag
    else -> Icons.Rounded.AutoAwesome
}

/**
 * What the assistant noticed in this note's photos, as cards that each do one thing. It works from labels worked out on the
 * phone; a search opens only when you tap Open, and photos of people, documents or IDs are never given suggestions.
 */
@Composable
fun IdeasStrip(ideas: List<Idea>, fg: Color, onAdd: (Idea) -> Unit, onDismiss: (Idea) -> Unit, modifier: Modifier = Modifier) {
    if (ideas.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    Column(modifier.fillMaxWidth()) {
        Text("IDEAS", style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = .8.sp), color = fg.copy(alpha = .65f))
        // the contained carousel: the card in front is full size and the next ones narrow toward the edge, so nothing is cut off. The words on a
        // narrowed card fade out with how much of its width is left, so what peeks in is a clean tinted tile with its shape, never half a sentence
        androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel(
            state = androidx.compose.material3.carousel.rememberCarouselState { ideas.size },
            preferredItemWidth = 244.dp,
            itemSpacing = 12.dp,
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(268.dp),
        ) { n ->
            val info = carouselItemDrawInfo
            IdeaCard(n, ideas[n], onAdd, onDismiss, Modifier.fillMaxSize().maskClip(RoundedCornerShape(28.dp)), { info.maskRect }) {
                (info.size / info.maxSize.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
        }
        Text(if (ideas.any { it.url.isNotBlank() }) "Worked out on your phone. Nothing is searched until you tap Open." else "Worked out on your phone.", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = .5f), modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun IdeaCard(n: Int, i: Idea, onAdd: (Idea) -> Unit, onDismiss: (Idea) -> Unit, modifier: Modifier, mask: () -> androidx.compose.ui.geometry.Rect, visible: () -> Float) {
    val cs = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    val shape = listOf(MaterialShapes.Cookie6Sided, MaterialShapes.Flower, MaterialShapes.Gem, MaterialShapes.Clover4Leaf, MaterialShapes.Bun)[n % 5].toShape()
    val ink = cs.onTertiaryContainer
    var full by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    Box(modifier.background(cs.tertiaryContainer).onSizeChanged { full = it.width.toFloat() }) {
        // the shape stays; everything else fades as the card is cut off.
        // The card is laid out at its full width and cut by its mask, so on a narrowed card the shape slides from its place at the start of
        // the full card to the middle of the part still showing. How narrow the card is comes from the mask against the full width, not from
        // the text's fade; a mask that does not make sense against the card (outside it, or empty) leaves the shape where it is.
        Box(Modifier.padding(16.dp).offset {
            val r = mask()
            val w = full
            val sane = w > 0f && r.width > 1f && r.left >= -1f && r.right <= w + 1f
            val t = if (sane) (1f - r.width / w).coerceIn(0f, 1f) else 0f
            IntOffset((((r.center.x - 20.dp.toPx()) - 16.dp.toPx()) * t).roundToInt(), 0)
        }.size(40.dp).clip(shape).background(ink.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
            Icon(iconFor(i.kind), null, Modifier.size(20.dp), tint = ink)
        }
        Column(Modifier.fillMaxSize().padding(16.dp).graphicsLayer { alpha = ((visible() - .72f) / .22f).coerceIn(0f, 1f) }) {
            Row(verticalAlignment = Alignment.Top) {
                Spacer(Modifier.size(40.dp))
                Spacer(Modifier.weight(1f))
                IconButton({ onDismiss(i) }, Modifier.size(32.dp)) { Icon(Icons.Rounded.Close, "Not interested", Modifier.size(18.dp), tint = ink.copy(alpha = .7f)) }
            }
            Text(i.title, style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.padding(top = 10.dp), maxLines = 2)
            val said = i.body.ifBlank { i.detail }
            if (said.isNotBlank()) Text(said, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = .86f), modifier = Modifier.padding(top = 4.dp), maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (i.url.isNotBlank()) FilledTonalButton({ runCatching { uri.openUri(i.url) } }) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Open")
                }
                TextButton({ onAdd(i) }) { Text(if (i.kind == "tag") "Add tag" else if (i.url.isBlank()) "Keep in note" else "Add link") }
            }
        }
    }
}
