@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** One row of a menu: a title, an optional second line, an optional icon, and an optional trailing icon (a tick for the chosen one). */
class MenuEntry(
    val text: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val sub: String? = null,
    val trailing: ImageVector? = null,
    val tint: Color = Color.Unspecified,
)

/**
 * A labelled cluster of rows; each group is its own rounded container, with a small gap between groups. A [collapsible] group folds to its
 * label (with [summary], such as the current choice, beside it) and starts open only if [startOpen].
 */
class MenuGroup(val label: String?, val items: List<MenuEntry>, val collapsible: Boolean = false, val summary: String? = null, val startOpen: Boolean = false)

/**
 * The expressive menu: [DropdownMenuPopup] holding one [DropdownMenuGroup] per group, so every menu in the app is built the same way.
 * Empty groups are skipped, so callers can pass conditional groups without checking.
 */
@Composable
fun GroupedMenu(expanded: Boolean, onDismiss: () -> Unit, groups: List<MenuGroup>) {
    val shown = groups.filter { it.items.isNotEmpty() }
    val open = remember { mutableStateMapOf<String, Boolean>() }
    DropdownMenuPopup(expanded = expanded, onDismissRequest = onDismiss) {
        shown.forEachIndexed { gi, g ->
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(gi, shown.size)) {
                val fold = g.collapsible && g.label != null
                val key = g.label.orEmpty()
                val isOpen = !fold || (open[key] ?: g.startOpen)
                if (g.label != null) {
                    if (fold) MenuFold(g.label, g.summary.takeIf { !isOpen }, isOpen) { open[key] = !isOpen } else MenuLabel(g.label)
                    if (isOpen) HorizontalDivider(Modifier.padding(MenuDefaults.HorizontalDividerPadding))
                }
                if (fold) AnimatedVisibility(isOpen) { Column { MenuRows(g.items) } } else MenuRows(g.items)
            }
            if (gi != shown.lastIndex) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
        }
    }
}

@Composable
private fun MenuRows(items: List<MenuEntry>) {
    items.forEach { e ->
        DropdownMenuItem(
            text = {
                if (e.sub == null) Text(e.text, color = e.tint)
                else Column {
                    Text(e.text, color = e.tint)
                    Text(e.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            onClick = e.onClick,
            leadingIcon = e.icon?.let { ic -> { Icon(ic, null, tint = if (e.tint == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else e.tint) } },
            trailingIcon = e.trailing?.let { ic -> { Icon(ic, null) } },
        )
    }
}

/** The caption of a group that folds: tapping it opens or closes the rows, and while closed it shows [summary]. */
@Composable
private fun MenuFold(text: String, summary: String?, open: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Fold" else "Unfold", onClick = onClick).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
        Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, Modifier.size(20.dp), tint = cs.onSurfaceVariant)
    }
}

/** The small caption above a group of rows. */
@Composable
fun MenuLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp))
}
