package com.b72.keep_canvas.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.translate
import kotlinx.coroutines.launch

/**
 * A spring for bounds that is over when it looks over. Left to itself a spring on a Rect runs on until it is within a hundredth of a
 * pixel, so a card stayed "in flight" (drawn over everything else) long after it had visibly landed. Half a pixel is enough.
 * Damping and stiffness are the Expressive motion scheme's.
 */
private fun settle(damping: Float, stiffness: Float) = androidx.compose.animation.core.spring(damping, stiffness, Rect.VisibilityThreshold)

/** The two scopes a shared element needs: the transition layout and the screen currently visible in it. */
@OptIn(ExperimentalSharedTransitionApi::class)
class SharedCtx(val st: SharedTransitionScope, val av: AnimatedVisibilityScope)

/**
 * Marks something that flies between the grid and the note page. Bounds follow the expressive
 * spatial spring, so they may overshoot slightly instead of easing.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.shared(ctx: SharedCtx, key: String, text: Boolean = false, remeasure: Boolean = false): Modifier {
    val spec = remember { settle(.8f, 380f) }
    val bounds = BoundsTransform { _, _ -> spec }
    return with(ctx.st) {
        if (text && !remeasure) {
            sharedBounds(
                rememberSharedContentState(key), ctx.av,
                enter = fadeIn(), exit = fadeOut(),
                boundsTransform = bounds,
            )
        } else {
            // the picture is re-laid-out at every frame's bounds, so it stays cropped to the frame all the way (no flash of the uncropped image)
            sharedBounds(
                rememberSharedContentState(key), ctx.av,
                enter = fadeIn(), exit = fadeOut(),
                boundsTransform = bounds,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            )
        }
    }
}

/**
 * Container transform, after the Material motion spec: the card you tap and the screen it opens are one container whose bounds travel on a
 * spatial spring (the slow one when it fills the screen, the default one when it only grows into a card). The incoming content fades in
 * over the outgoing within the first quarter, and the outgoing stays solid underneath until the end, so the container never goes
 * see-through. On the way back the outgoing page holds until the last third, then fades. [full] containers also lose their rounded
 * corners as they approach the size of the screen, so there is no jump when the transition ends. Put this before the clip and
 * background so both are part of what travels.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.container(ctx: SharedCtx, key: String, radius: Dp = 28.dp, full: Boolean = true, reveal: Boolean = false, revealShift: Dp = 0.dp, revealMin: Dp = 56.dp, z: Float = 0f, loose: Boolean = false, restRadius: Dp = 0.dp, settle: Float = 1f): Modifier {
    // springs, as in the Expressive motion scheme: growing uses the slow spatial spring (quick start, long settle, a little overshoot),
    // closing a critically damped one (a glide back with no bounce); a card that only grows into a card uses the default spatial spring
    val scheme = MaterialTheme.motionScheme
    val grow = remember(full) { if (full) settle(.8f, 200f) else settle(.8f, 380f) }
    val glide = remember { settle(1f, 700f) }
    val bounds = BoundsTransform { initial, target -> if (target.width * target.height >= initial.width * initial.height) grow else glide }
    val fadeInSpec = scheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = scheme.fastEffectsSpec<Float>()
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val screen = cfg.screenWidthDp.toFloat() * cfg.screenHeightDp
    val screen2 = cfg.screenHeightDp * androidx.compose.ui.platform.LocalDensity.current.density
    val clip = remember(radius, full, screen, restRadius, settle) {
        object : androidx.compose.ui.graphics.Shape {
            override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
                val r = if (!full) radius.value else {
                    val area = (size.width / density.density) * (size.height / density.density) / screen
                    // the corners relax from the tile's radius to the page's own at rest ([restRadius]), reached once the page is as large as it gets ([settle], its share of the screen)
                    restRadius.value + (radius.value - restRadius.value) * (1f - ((area - .12f) / (settle - .12f)).coerceIn(0f, 1f))
                }
                val px = r * density.density
                return androidx.compose.ui.graphics.Outline.Rounded(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, androidx.compose.ui.geometry.CornerRadius(px)))
            }
        }
    }
    // a destination whose first row sits [revealShift] below its own top (under the status bar, say) keeps that row on the container's top edge while it is small
    val density = androidx.compose.ui.platform.LocalDensity.current
    val shiftPx = with(density) { revealShift.toPx() }
    val minPx = with(density) { revealMin.toPx() }
    val align: androidx.compose.ui.Alignment = if (revealShift == 0.dp) androidx.compose.ui.Alignment.TopCenter else remember(shiftPx, minPx) {
        object : androidx.compose.ui.Alignment {
            override fun align(size: androidx.compose.ui.unit.IntSize, space: androidx.compose.ui.unit.IntSize, layoutDirection: androidx.compose.ui.unit.LayoutDirection): androidx.compose.ui.unit.IntOffset {
                val t = if (size.height > minPx) ((space.height - minPx) / (size.height - minPx)).coerceIn(0f, 1f) else 1f
                return androidx.compose.ui.unit.IntOffset((space.width - size.width) / 2, (-shiftPx * (1f - t)).toInt())
            }
        }
    }
    androidx.compose.runtime.SideEffect { Opening.screenH = screen2 }
    androidx.compose.runtime.DisposableEffect(key) {
        Opening.live[key] = (Opening.live[key] ?: 0) + 1
        onDispose { Opening.live[key] = ((Opening.live[key] ?: 1) - 1).coerceAtLeast(0) }
    }
    return with(ctx.st) {
        sharedBounds(
            rememberSharedContentState(key), ctx.av,
            // fade through, as in the spec: what leaves is gone in 90 ms (so no scaled-up ghost of it rides the growing shape), then what arrives fades in
            enter = fadeIn(fadeInSpec), exit = fadeOut(fadeOutSpec),
            boundsTransform = bounds,
            // where it sits among the other things drawn over the screen while it flies (a card keeps its place in the stack)
            zIndexInOverlay = z,
            // a destination is revealed, not shrunk: it is laid out at its real size and the growing container uncovers it from the top, as in the spec's videos
            resizeMode = if (reveal) SharedTransitionScope.ResizeMode.scaleToBounds(androidx.compose.ui.layout.ContentScale.None, align) else SharedTransitionScope.ResizeMode.scaleToBounds(),
            clipInOverlayDuringTransition = if (loose) NoClip else TuckClip(clip),
        )
    }
}

/** No cut in flight: for a card that is tilted or has no box of its own (a canvas card), whose corners a straight-edged clip would shave off. */
@OptIn(ExperimentalSharedTransitionApi::class)
private object NoClip : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState, bounds: Rect,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density,
    ): androidx.compose.ui.graphics.Path? = null
}

/** Room to leave at the foot of a screen that scrolls under the floating bar: the bar and its margin (the system navigation inset is added separately). */
val NavInset = 96.dp

/**
 * A floating button stays above a page that is shrinking back into its tile, so the page never covers it for a moment before it lands.
 * (Only while a page is closing: while one opens, the button is covered like the rest of the screen.)
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.floating(on: Boolean = true): Modifier {
    // [on] is false while a page that belongs to this screen is open (an artifact's page, say): the button then stays under it like the rest of the screen.
    // Opening.sub says the same for every screen that sets it, so a title or a tab row that floats cannot ride over the page growing out of the list.
    if (!on) return this
    val c = LocalShared.current ?: return this
    return with(c.st) { this@floating.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 10f, renderInOverlay = { isTransitionActive && !Opening.paging && !Opening.sub }) }
}

/**
 * What a flying container is clipped to: its own rounded shape and, while it settles back into a list, the list's top edge, so it slips under the
 * title and tabs the way an item scrolling up does, instead of riding over them. (Opening a page is not clipped: it grows to fill the screen.)
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class TuckClip(private val shape: androidx.compose.ui.graphics.Shape) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState, bounds: Rect,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density,
    ): androidx.compose.ui.graphics.Path? {
        val outline = shape.createOutline(bounds.size, layoutDirection, density) as androidx.compose.ui.graphics.Outline.Rounded
        val own = androidx.compose.ui.graphics.Path().apply { addRoundRect(outline.roundRect.translate(bounds.topLeft)) }
        if (Opening.clipTop <= 0f || Opening.paging || Opening.sub) return own
        // the cut eases in as the page shrinks (none while it still fills the screen, the whole edge by the time it is a tile)
        val h = Opening.screenH
        val ease = if (h > 0f) ((1f - bounds.height / h) * 1.5f).coerceIn(0f, 1f) else 1f
        val top = Opening.clipTop * ease
        if (top <= 0f) return own
        val below = androidx.compose.ui.graphics.Path().apply { addRect(Rect(-100000f, top, 100000f, 100000f)) }
        return androidx.compose.ui.graphics.Path.combine(androidx.compose.ui.graphics.PathOperation.Intersect, own, below)
    }
}

/**
 * For a note page's bottom bar: while a card of ANOTHER note is flying (a related note settling back into this page, say), the bar is drawn above it,
 * the way the Home bar and buttons are, so the card passes under it instead of over it. When it is this page's own note that flies, the bar stays
 * inside the page with the rest of it, uncovered as the container grows.
 *
 * Never for a page that is on its way out: what is drawn over the screen ignores the page's fade, so the bar would stay
 * solid over the list after its page had gone (two notes opened and closed in quick succession did this).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.aboveOtherFlights(ctx: SharedCtx, ownNoteId: String): Modifier =
    with(ctx.st) { renderInSharedTransitionScopeOverlay(zIndexInOverlay = 10f, renderInOverlay = {
        ctx.av.transition.targetState == androidx.compose.animation.EnterExitState.Visible &&
            Opening.cardFlight && (Opening.live["card-$ownNoteId"] ?: 0) < 2
    }) }

/** The transition scope of the screen showing right now, so any card that opens a note can be a container without it being passed down. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalShared = compositionLocalOf<SharedCtx?> { null }

/** A card that opens the note [id]: the same container transform as a home tile, so it grows into the page wherever the card is. */
@Composable
fun Modifier.noteContainer(id: String, radius: Dp = 28.dp, reveal: Boolean = false, z: Float = 0f, loose: Boolean = false): Modifier {
    val c = LocalShared.current ?: return this
    return container(c, "card-$id", radius, reveal = reveal, z = z, loose = loose)
}

/** True while a note is flying out of a card or back into one: its page and a card of that note are both composed. */
val Opening.cardFlight: Boolean get() = live.any { it.key.startsWith("card-") && it.value >= 2 }

/**
 * For something that is not a container until it is tapped (a related note), or one of several things on a screen that open the same note
 * (its cards on a canvas, its links on a shelf): [claim] makes the tapped one the container, it gets two frames to be measured, and only
 * then does [open] run, so the page grows out of what was touched.
 */
@Composable
fun rememberHandOff(): (claim: () -> Unit, open: () -> Unit) -> Unit {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return remember(scope) {
        { claim: () -> Unit, open: () -> Unit ->
            claim()
            scope.launch { androidx.compose.runtime.withFrameNanos { }; androidx.compose.runtime.withFrameNanos { }; open() }
            Unit
        }
    }
}

/**
 * For one card that shows whichever note is in focus (the library's panel under its shelf): the id its container key follows. It follows the focus only
 * while nothing is flying, so swiping to the next item just after a page has closed cannot pull that page's container out from under it and
 * send a ghost of the page flying back out of the panel.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberCarrierId(id: String): String {
    val c = LocalShared.current
    val active = c != null && with(c.st) { isTransitionActive }
    var held by remember { androidx.compose.runtime.mutableStateOf(id) }
    androidx.compose.runtime.LaunchedEffect(active, id) { if (!active) held = id }
    return held
}

/** Any container that is not a note: a canvas, say. Same transform, keyed by [key]. */
@Composable
fun Modifier.keyContainer(key: String, radius: Dp = 28.dp, reveal: Boolean = false): Modifier {
    val c = LocalShared.current ?: return this
    return container(c, key, radius, reveal = reveal)
}


/**
 * Neighbours react while a note opens: the tapped tile grows into the page, and every other tile drifts away from it and fades,
 * the way the Material reference shows. [press] is called just before the note opens; [clear] when the grid is back.
 */
object Opening {
    /** Where the list under a screen's title begins (its top edge, in screen pixels), or 0 when there is none to tuck under. */
    var clipTop by androidx.compose.runtime.mutableFloatStateOf(0f)
    /** The screen's height in pixels, so the tuck can ease in as a page shrinks rather than cutting its top at once. */
    var screenH = 0f
    var id by androidx.compose.runtime.mutableStateOf<String?>(null)
    /** True while a note or a canvas is showing over the tabs. */
    var paging by androidx.compose.runtime.mutableStateOf(false)
    /** True while a screen shows a page of its own (an artifact's page): the floating bar steps away for it. */
    var sub by androidx.compose.runtime.mutableStateOf(false)
    /** The note the home screen's lookback card shows: the card carries its container, and the same note's tile in the grid does not, so one page never has two places to grow from. */
    var revisit by androidx.compose.runtime.mutableStateOf<String?>(null)
    /** Page id to the related-note card tapped on it. No other related card is ever a container, so a page opening cannot pull its neighbours' tiles into itself. */
    val related = androidx.compose.runtime.mutableStateMapOf<String, String>()
    /** Note id to the one thing on a screen that carries its container, where several open the same note: a canvas card, a link. */
    val from = androidx.compose.runtime.mutableStateMapOf<String, String>()
    private val centres = HashMap<String, androidx.compose.ui.geometry.Offset>()
    /** Set by the app: lays the tapped note's words out in the background while the container is still travelling. */
    var warm: (String) -> Unit = {}
    fun press(tapped: String) { id = tapped; warm(tapped); Insights.tapped() }
    fun clear() { id = null }
    fun centre(k: String) = centres[k]
    fun put(k: String, c: androidx.compose.ui.geometry.Offset) { centres[k] = c }
    fun drop(k: String) { centres.remove(k) }
    /** How many containers with this key are composed right now: two means the tile a page grew from is still there to shrink back into. */
    val live = androidx.compose.runtime.mutableStateMapOf<String, Int>()
}

/** Registers this tile's centre. (Neighbours no longer drift away: the container transform is the only thing that moves.) */
@Composable
fun Modifier.opener(key: String, shrink: Float = 0f): Modifier {
    androidx.compose.runtime.DisposableEffect(key) { onDispose { Opening.drop(key) } }
    return this.onGloballyPositioned { Opening.put(key, it.boundsInRoot().center) }
}

/** Small physical confirmations: the lightest tick for a tap or a step, a firmer one when something is kept, picked up or let go. */
class Ticks(private val h: androidx.compose.ui.hapticfeedback.HapticFeedback) {
    private fun go(t: androidx.compose.ui.hapticfeedback.HapticFeedbackType) = runCatching { h.performHapticFeedback(t) }.let { }
    fun toggle(on: Boolean) = go(if (on) androidx.compose.ui.hapticfeedback.HapticFeedbackType.ToggleOn else androidx.compose.ui.hapticfeedback.HapticFeedbackType.ToggleOff)
    fun tick() = go(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentFrequentTick)
    fun lift() = go(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
    fun confirm() = go(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Confirm)
    fun reject() = go(androidx.compose.ui.hapticfeedback.HapticFeedbackType.Reject)
    fun threshold() = go(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate)
}

@androidx.compose.runtime.Composable
fun rememberTicks(): Ticks {
    val h = androidx.compose.ui.platform.LocalHapticFeedback.current
    return androidx.compose.runtime.remember(h) { Ticks(h) }
}
