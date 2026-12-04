// The tab switcher's background, its cards' shape, and the buttons on its bottom bar (shared with the Gesture Walkthrough's copy).
package com.jlees.mibrowser.tabs

import com.jlees.mibrowser.ui.*
import com.jlees.mibrowser.data.SwitcherPanel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.jlees.mibrowser.incognito.closeIncognitoTabs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.jlees.mibrowser.BrowserViewModel
import com.jlees.mibrowser.ui.common.*

/**
 * The switcher's background: the accent from darker (top-left) to lighter (bottom-right), so the cards stand out. Dark
 * mode: a quiet grey corner and a muted, dim touch of the accent; light: a real mid-tone of the accent, not the pastel;
 * Pure Black: black (pixels off). Also behind the Gesture Walkthrough's copy of the switcher.
 */
fun switcherGradient(ui: com.jlees.mibrowser.ui.common.UiConfig): androidx.compose.ui.graphics.Brush {
    val cs = ui.cs
    if (ui.pureBlack) return androidx.compose.ui.graphics.SolidColor(Color.Black)
    val dark = if (ui.isDark) lerp(cs.surfaceContainerLow, cs.primary, 0.02f) else lerp(cs.primaryContainer, cs.primary, 0.28f)
    val light = if (ui.isDark) lerp(cs.surfaceContainer, cs.primaryContainer, 0.16f) else lerp(cs.surfaceContainerLowest, cs.primaryContainer, 0.6f)
    return androidx.compose.ui.graphics.Brush.linearGradient(listOf(dark, light), start = Offset.Zero, end = Offset.Infinite)
}

/** A tab card's shape: the page's (so a page zooms exactly into its card), or the screen's before it's been measured. */
@Composable
fun cardAspect(vm: BrowserViewModel): Float =
    vm.switcher.pageBounds?.let { it.width / it.height } ?: LocalConfiguration.current.let { it.screenWidthDp.toFloat() / it.screenHeightDp }

/** Bookmarks / Settings buttons on either side of the switcher's bar. */
@Composable
fun SwitcherEdgeButton(icon: String, onClick: () -> Unit, modifier: Modifier = Modifier, label: String? = null) {
    val ui = LocalUi.current
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    IconButton(onClick = onClick, modifier.size(52.dp).pressScale(press), interactionSource = press) { Sym(icon, 26f, ui.cs.onSurface, label = label) } // icon only, on the gradient
}

/** The contents of the switcher's centre pill: History (also a swipe up), new tab and the tab menu. */
@Composable
fun SwitcherPillButtons(onNew: () -> Unit, onMenu: () -> Unit, up: SwitcherPanel = SwitcherPanel.HISTORY, onUp: () -> Unit = {}) {
    val ui = LocalUi.current
    Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
        // the page that a swipe up opens (History unless moved in Settings › Tabs)
        val pressUp = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val pressNew = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val pressMenu = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        IconButton(onClick = onUp, Modifier.padding(start = 4.dp, end = 4.dp).size(52.dp).pressScale(pressUp), interactionSource = pressUp) { Sym(up.icon, 24f, ui.cs.onSurface, label = up.label) }
        FilledIconButton(
            onClick = onNew, modifier = Modifier.size(56.dp).pressScale(pressNew), interactionSource = pressNew,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(ui.radius.dp), // the Corners setting: round, soft or square
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = ui.mainAction, contentColor = ui.onMainAction),
        ) { Sym("add", 30f, ui.onMainAction, label = "New tab") }
        IconButton(onClick = onMenu, Modifier.padding(horizontal = 4.dp).size(52.dp).pressScale(pressMenu), interactionSource = pressMenu) { Sym("more_vert", 24f, ui.cs.onSurface, label = "Tab menu") }
    }
}

/**
 * The tab switcher's "Close All", beside the tab count (#107): closing tabs belongs with the tabs. With only Close All
 * Tabs to offer, its confirmation at once; else a choice list with Close Incognito Tabs (when any are open) and Exit and
 * Clear (with Clear on Exit on).
 */
@Composable
fun CloseAllButton(vm: BrowserViewModel, modifier: Modifier = Modifier) {
    val ui = LocalUi.current
    val activity = androidx.activity.compose.LocalActivity.current
    var choosing by remember { mutableStateOf(false) }
    val incognito = vm.tabs.list.any { it.incognito }
    val exit = vm.settings.clearDataOnExit
    Txt("Close All", 14f, ui.cs.primary, ui.semibold,
        modifier.clip(CircleShape).touchable { if (incognito || exit) choosing = true else vm.clearAllTabs() }.padding(horizontal = 12.dp, vertical = 14.dp), maxLines = 1)
    val close = { choosing = false }
    com.jlees.mibrowser.ui.ModalFrame(choosing, close, dismissOnScrim = true) {
        DialogCard(null, actions = { DialogAction("Cancel", onClick = close) }) {
            DialogRow("Close All Tabs", color = ui.cs.error, mark = { Sym("delete", 20f, ui.cs.error) }) { close(); vm.clearAllTabs() }
            if (incognito) DialogRow("Close Incognito Tabs", mark = { Sym("incognito", 20f, ui.cs.onSurfaceVariant) }) { close(); vm.closeIncognitoTabs() }
            // with Clear on Exit on: close mi now (Android rarely closes apps itself), clearing what was chosen
            if (exit) DialogRow("Exit and Clear", color = ui.cs.error, mark = { Sym("power_settings_new", 20f, ui.cs.error) }) { close(); activity?.finishAndRemoveTask() }
        }
    }
}

