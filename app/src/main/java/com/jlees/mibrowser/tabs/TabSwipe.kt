// Swipe Sideways on Switch Tabs (Settings › Gestures): swiping the browsing Pill sideways slides the page with the
// finger and brings the neighbouring tab in beside it (its snapshot, or a card with its site), revealing it as you go.
// Past OPEN_AT of the width, or flicked, it finishes at the finger's speed and that tab shows; short of that, it springs
// back. With no tab that way the page gives a little and springs back. A tab reached so keeps its place in the
// switcher's order (swipeNeighbour), so a run of swipes walks along the row and swiping back returns the way you came.
package com.jlees.mibrowser.tabs

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.jlees.mibrowser.BrowserViewModel
import com.jlees.mibrowser.data.SwipeSideways
import com.jlees.mibrowser.data.TabItem
import com.jlees.mibrowser.logic.displayHost
import com.jlees.mibrowser.ui.common.Haptics
import com.jlees.mibrowser.ui.common.LocalUi
import com.jlees.mibrowser.ui.common.Motion
import com.jlees.mibrowser.ui.common.NetImage
import com.jlees.mibrowser.ui.common.Txt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** Whether the Pill's sideways swipe switches tabs (else it goes back and forward). */
val BrowserViewModel.swipeSwitchesTabs get() = settings.swipeSideways == SwipeSideways.SWITCH_TABS

/** The tab beside the one showing, in the switcher's order, among the profile you're in's tabs (containers/). */
fun BrowserViewModel.swipeNeighbour(toNext: Boolean): TabItem? =
    swipeNeighbour(com.jlees.mibrowser.containers.profileTabs(tabs.list, tabs.current?.container, settings.profilesEnabled), tabs.activeId, toNext)

/** A flick on the Pill that finishes its sideways swipe, back/forward or switching tabs (dp/ms; about 700px/s). */
internal const val FLICK_DP_PER_MS = 0.25f

/** The swipe as it goes: driven by the Pill's drag ([move], [release]), drawn by [TabSwipePeek] and the page's offset. */
class TabSwipe(private val scope: CoroutineScope, private val vm: BrowserViewModel, private val haptics: Haptics?) {
    /** How far the page has slid with the finger (dp; right is positive). */
    val offset = Animatable(0f)
    /** The tab coming in beside the page, and from which side (the next one from the right). */
    var incoming by mutableStateOf<TabItem?>(null); private set
    var fromRight by mutableStateOf(false); private set
    /** The tab just switched to: its snapshot covers the page while it draws, then fades ([coverAlpha]). */
    var cover by mutableStateOf<TabItem?>(null); private set
    val coverAlpha = Animatable(0f)
    /** The page's width (dp), set by the screen. */
    var widthDp = 400f
    private var armed = false

    /** The finger is [dx] dp from where it went down. */
    suspend fun move(dx: Float) {
        val next = vm.swipeNeighbour(toNext = dx < 0) // moving left brings in the next tab, from the right
        incoming = next; fromRight = dx < 0
        offset.snapTo(if (next != null) dx else dx / 4) // nowhere to go: it gives a little
        val a = next != null && abs(dx) > widthDp * OPEN_AT
        if (a != armed) { armed = a; haptics?.tick() } // the point where letting go switches, both ways
    }

    /** Let go at [dx] dp, moving at [vx] dp/ms. */
    fun release(dx: Float, vx: Float) {
        armed = false
        val target = incoming
        val go = target != null && (abs(dx) > widthDp * OPEN_AT || (abs(vx) > FLICK_DP_PER_MS && sign(vx) == sign(dx)))
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (target != null && go) {
                offset.animateTo(sign(dx) * widthDp, Motion.switcher, initialVelocity = vx * 1000f) // at the finger's speed
                cover = target; coverAlpha.snapTo(1f); incoming = null
                vm.setActiveTab(target.id, bump = false)
                offset.snapTo(0f)
                delay(150) // the page draws under its snapshot first
                coverAlpha.animateTo(0f, Motion.exit(150))
                cover = null
            } else {
                offset.animateTo(0f, Motion.spatial(), initialVelocity = vx * 1000f)
                incoming = null
            }
        }
    }
}

/**
 * Drawn over the page while swiping: the incoming tab beside it, following the finger, then (switched) its snapshot over
 * the page until the page has drawn.
 */
@Composable
fun TabSwipePeek(swipe: TabSwipe, modifier: Modifier) {
    swipe.incoming?.let { t ->
        Peek(t, modifier.offset { IntOffset((swipe.offset.value + if (swipe.fromRight) swipe.widthDp else -swipe.widthDp).dp.roundToPx(), 0) })
    }
    swipe.cover?.let { t -> Peek(t, modifier.graphicsLayer { alpha = swipe.coverAlpha.value }) }
}

/** A tab as its snapshot, or (none yet) a plain card with its site, as its switcher card shows it. */
@Composable
private fun Peek(t: TabItem, modifier: Modifier) {
    val ui = LocalUi.current
    Box(modifier.fillMaxSize().background(if (t.isHome) com.jlees.mibrowser.home.homeBackground(t.incognito) else ui.cs.surfaceContainer)) {
        val shot = t.previewImage
        if (shot != null) NetImage(shot, Modifier.fillMaxSize(), ContentScale.FillWidth, alignmentTop = true)
        else Txt(if (t.isHome) "New Tab" else displayHost(t.url.orEmpty()), 16f, ui.cs.onSurfaceVariant, ui.extrabold, Modifier.align(Alignment.Center), maxLines = 1, pan = false)
    }
}
