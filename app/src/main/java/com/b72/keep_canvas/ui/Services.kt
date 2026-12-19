@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.b72.keep_canvas.data.Cand
import com.b72.keep_canvas.data.Follow
import com.b72.keep_canvas.data.Team
import com.b72.keep_canvas.data.Repo
import com.b72.keep_canvas.data.Spotify
import kotlinx.coroutines.launch

/** Apps B-72 can read from. Spotify signs in and lists what you play; the rest arrive through the share sheet. */
@Composable
fun ServicesSheet(repo: Repo, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { Spotify.refresh(ctx); Follow.load(ctx) }
    var client by remember { mutableStateOf(Spotify.clientId(ctx)) }
    var source by remember { mutableStateOf(Spotify.Source.Recent) }
    var busy by remember { mutableStateOf(false) }
    var list by remember { mutableStateOf<List<Cand>>(emptyList()) }
    val added = remember { mutableStateListOf<String>() }
    LaunchedEffect(Spotify.connected, source) {
        if (!Spotify.connected) return@LaunchedEffect
        busy = true; list = Spotify.load(ctx, source); busy = false
    }
    ModalBottomSheet(onClose) {
        // scrolls, and rises above the keyboard, so the field being typed in and what it finds stay in view
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Text("Connected apps", style = flexStyle(androidx.compose.ui.unit.TextUnit(30f, androidx.compose.ui.unit.TextUnitType.Sp), wght = 720, rond = 40f))
            Text(
                "Share an activity from Strava, Garmin, Komoot or AllTrails, or a song, album or playlist from Spotify, to B-72 and it becomes a card with the numbers. Places from Google Maps and videos from YouTube arrive as link cards.",
                style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
            )
            Text("SPOTIFY", style = MaterialTheme.typography.labelMedium, color = cs.primary)
            if (!Spotify.connected) {
                OutlinedTextField(
                    client, { client = it; Spotify.setClientId(ctx, it) }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true,
                    label = { Text("Client id") },
                    supportingText = { Text("Make an app at developer.spotify.com and add ${Spotify.REDIRECT} as a redirect URI. Paste its client id here.") },
                )
                Button({ Spotify.begin(ctx) }, Modifier.padding(top = 8.dp), enabled = client.isNotBlank()) { Text("Sign in with Spotify") }
                if (Spotify.message.isNotEmpty()) Text(Spotify.message, color = cs.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            } else {
                androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (s in Spotify.Source.entries) FilterChip(source == s, { source = s }, { Text(s.label) })
                }
                if (busy) LoadingIndicator(Modifier.padding(16.dp).size(40.dp).align(Alignment.CenterHorizontally))
                else if (list.isEmpty()) Text("Nothing here yet.", Modifier.padding(vertical = 16.dp), color = cs.onSurfaceVariant)
                LazyColumn(Modifier.height(300.dp)) {
                    items(list, key = { it.title + it.sub }) { c ->
                        val done = c.title + c.sub in added
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                                Text(c.sub, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            FilledTonalIconButton({ if (!done) { added.add(c.title + c.sub); scope.launch { repo.addTrack(c) } } }) {
                                Icon(if (done) Icons.Rounded.Check else Icons.Rounded.Add, if (done) "Added" else "Add as a note")
                            }
                        }
                    }
                }
                OutlinedButton({ Spotify.logout(ctx) }, Modifier.padding(top = 8.dp)) { Text("Sign out of Spotify") }
            }
            Text("TEAMS YOU FOLLOW", style = MaterialTheme.typography.labelMedium, color = cs.primary, modifier = Modifier.padding(top = 20.dp))
            Text("After a match, the Notes tab gently asks what you thought of it.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
            val followed = Follow.teams
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (t in followed.toList()) androidx.compose.material3.InputChip(true, { Follow.unfollow(ctx, t) }, { Text(t.name) }, trailingIcon = { Icon(Icons.Rounded.Close, "Unfollow", Modifier.size(16.dp)) })
            }
            var tq by remember { mutableStateOf("") }
            var found by remember { mutableStateOf<List<Team>>(emptyList()) }
            var searching by remember { mutableStateOf(false) }
            var said by remember { mutableStateOf("") }
            val results = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
            fun runSearch() {
                val q = tq.trim()
                if (q.isEmpty() || searching) return
                scope.launch {
                    searching = true; said = ""
                    val r = Follow.search(q)
                    searching = false
                    if (r == null) { found = emptyList(); said = "Couldn't reach the sports service. Check the connection and try again." }
                    else { found = r; if (r.isEmpty()) said = "No team found for \u201C$q\u201D." }
                    runCatching { results.bringIntoView() }
                }
            }
            OutlinedTextField(
                tq, { tq = it }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, label = { Text("Find a team (Arsenal, Mumbai Indians, Lakers…)") },
                trailingIcon = { IconButton({ runSearch() }, enabled = tq.isNotBlank() && !searching) { Icon(Icons.Rounded.Search, "Search") } },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { runSearch() }),
            )
            Column(Modifier.fillMaxWidth().bringIntoViewRequester(results)) {
                if (searching) LoadingIndicator(Modifier.padding(12.dp).size(32.dp).align(Alignment.CenterHorizontally))
                if (said.isNotEmpty()) Text(said, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
            for (t in found.take(6)) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.titleSmall)
                    Text(listOf(t.sport, t.league).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                val on = followed.any { it.id == t.id }
                FilledTonalIconButton({ if (!on) Follow.follow(ctx, t) }) { Icon(if (on) Icons.Rounded.Check else Icons.Rounded.Add, if (on) "Following" else "Follow") }
            }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

