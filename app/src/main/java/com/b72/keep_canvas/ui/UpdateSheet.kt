@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.b72.keep_canvas.data.Updater
import kotlinx.coroutines.launch
import java.io.File

/** Where an update stands, from the check to the installer. */
private sealed interface Step {
    data object Checking : Step
    data object Current : Step
    data class Found(val rel: Updater.Release) : Step
    data class Fetching(val rel: Updater.Release, val done: Float) : Step
    data class Ready(val rel: Updater.Release, val file: File, val warning: String?) : Step
    data class Failed(val why: String, val retry: Updater.Release?) : Step
}

/** Looks for a new release quietly when the app opens; the menu then says so. Runs at most once a day. */
@Composable
fun AutoUpdateCheck() {
    val ctx = LocalContext.current.applicationContext
    LaunchedEffect(Unit) { runCatching { Updater.autoCheckIfDue(ctx) } }
}

/** Checks for a newer release, downloads it and passes it to the installer. */
@Composable
fun UpdateSheet(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf<Step>(Step.Checking) }
    var auto by remember { mutableStateOf(Updater.autoCheck(ctx)) }

    fun look() {
        step = Step.Checking
        scope.launch {
            val r = Updater.check(ctx)
            step = r.fold(
                onSuccess = { rel ->
                    if (rel == null) Step.Failed("No release with an APK was found on GitHub.", null)
                    else if (Updater.isNewer(rel.tag)) Step.Found(rel)
                    else Step.Current
                },
                onFailure = { Step.Failed("Could not reach GitHub. Check the connection and try again.", null) },
            )
        }
    }
    LaunchedEffect(Unit) { look() }

    fun fetch(rel: Updater.Release) {
        step = Step.Fetching(rel, 0f)
        scope.launch {
            val r = Updater.download(ctx, rel) { p -> step = Step.Fetching(rel, p) }
            step = r.fold(
                onSuccess = { f -> Step.Ready(rel, f, Updater.problem(ctx, f)) },
                onFailure = { Step.Failed("The download did not finish. Check the connection and try again.", rel) },
            )
        }
    }

    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Updates", style = MaterialTheme.typography.headlineSmall)
            Text("Installed: ${Updater.current}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)

            when (val s = step) {
                Step.Checking -> Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) { LoadingIndicator(Modifier.size(48.dp)) }

                Step.Current -> {
                    Text("You are up to date.", style = MaterialTheme.typography.titleMedium)
                    FilledTonalButton(onClick = { look() }) { Text("Check again") }
                }

                is Step.Found -> {
                    Text("${s.rel.name} is available", style = MaterialTheme.typography.titleMedium)
                    Notes(s.rel.notes)
                    if (s.rel.size > 0) Text("${"%.1f".format(s.rel.size / 1_048_576f)} MB", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Button(onClick = { fetch(s.rel) }, Modifier.fillMaxWidth()) { Text("Download") }
                }

                is Step.Fetching -> {
                    Text("Downloading ${s.rel.name}", style = MaterialTheme.typography.titleMedium)
                    LinearWavyProgressIndicator(progress = { s.done }, modifier = Modifier.fillMaxWidth())
                }

                is Step.Ready -> {
                    if (s.warning != null) {
                        Text("Not installed", style = MaterialTheme.typography.titleMedium, color = cs.error)
                        Text(s.warning, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("${s.rel.name} is ready", style = MaterialTheme.typography.titleMedium)
                        Text("Android will ask you to confirm. Your notes stay as they are.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        if (!Updater.canInstall(ctx)) {
                            Text("Allow B-72 to install apps first, then come back and tap Install.", style = MaterialTheme.typography.bodyMedium)
                            FilledTonalButton(onClick = { Updater.allowInstalls(ctx) }, Modifier.fillMaxWidth()) { Text("Allow installs from B-72") }
                        }
                        Button(onClick = { Updater.install(ctx, s.file) }, Modifier.fillMaxWidth(), enabled = Updater.canInstall(ctx)) { Text("Install") }
                    }
                }

                is Step.Failed -> {
                    Text(s.why, style = MaterialTheme.typography.bodyMedium)
                    FilledTonalButton(onClick = { s.retry?.let { fetch(it) } ?: look() }) { Text("Try again") }
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Look for updates when the app opens", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(auto, { auto = it; Updater.setAutoCheck(ctx, it) })
            }
        }
    }
}

/** The release's notes, as the plain text GitHub has them, in a box that scrolls. */
@Composable
private fun Notes(text: String) {
    val clean = text.lines().joinToString("\n") { it.trimEnd().removePrefix("### ").removePrefix("## ").removePrefix("# ") }.trim()
    if (clean.isEmpty()) return
    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
        Text(clean, style = MaterialTheme.typography.bodyMedium)
    }
}
