@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.b72.keep_canvas.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The top bar of a top-level screen: Material 3 Expressive's flexible bar, title and one line under it, folding away as the list scrolls.
 * It has no surface or blur of its own: the page's surface is already behind it.
 */
@Composable
fun SubTopBar(title: String, subtitle: String, behavior: TopAppBarScrollBehavior, modifier: Modifier = Modifier, large: Boolean = true) {
    val colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)
    val name = @Composable { Text(title) }
    val under = @Composable { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    if (large) LargeFlexibleTopAppBar(title = name, subtitle = under, modifier = modifier, colors = colors, scrollBehavior = behavior)
    else MediumFlexibleTopAppBar(title = name, subtitle = under, modifier = modifier, colors = colors, scrollBehavior = behavior)
}

/**
 * A connected button group choosing one of a screen's parts; it always fits the width. Up to three parts share it evenly, each with its
 * name and count. With more, and [icons] to stand for them, the chosen part widens to show icon, name and count and the rest are icons.
 */
@Composable
fun GroupTabs(labels: List<String>, counts: List<Int>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, icons: List<ImageVector>? = null) {
    val compact = icons != null && labels.size > 3
    val ticks = rememberTicks()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            val share by animateFloatAsState(if (compact && on) 2.5f else 1f, MaterialTheme.motionScheme.fastSpatialSpec<Float>(), label = "share")
            val count = counts.getOrNull(i)
            ToggleButton(
                checked = on,
                onCheckedChange = { if (!on) ticks.tick(); onSelect(i) },
                modifier = Modifier.weight(share.coerceAtLeast(.5f)).semantics { role = Role.RadioButton },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = if (compact) 4.dp else 8.dp),
            ) {
                if (compact) Icon(icons!![i], if (on) null else listOfNotNull(label, count?.toString()).joinToString(", "), Modifier.size(20.dp))
                if (!compact || on) {
                    Text(label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(start = if (compact) 6.dp else 0.dp))
                    count?.let { Text("$it", maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp)) }
                }
            }
        }
    }
}
