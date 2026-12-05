@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.b72.keep_canvas.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/** A connected button group choosing one of a screen's parts. Up to three share the width; more keep their own size and slide sideways. */
@Composable
fun GroupTabs(labels: List<String>, counts: List<Int>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val fits = labels.size <= 3
    Row(
        modifier.fillMaxWidth().then(if (fits) Modifier else Modifier.horizontalScroll(rememberScrollState())),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        labels.forEachIndexed { i, label ->
            ToggleButton(
                checked = i == selected,
                onCheckedChange = { onSelect(i) },
                modifier = (if (fits) Modifier.weight(1f) else Modifier).semantics { role = Role.RadioButton },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = if (fits) 8.dp else 16.dp),
            ) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                counts.getOrNull(i)?.let { Text("$it", maxLines = 1, modifier = Modifier.padding(start = 6.dp)) }
            }
        }
    }
}
