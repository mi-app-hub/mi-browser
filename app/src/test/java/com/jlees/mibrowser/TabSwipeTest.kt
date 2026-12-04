package com.jlees.mibrowser

import com.jlees.mibrowser.containers.profileTabs
import com.jlees.mibrowser.data.JsonStore
import com.jlees.mibrowser.data.KeepClosedTabs
import com.jlees.mibrowser.data.Settings
import com.jlees.mibrowser.data.SwipeSideways
import com.jlees.mibrowser.data.newTab
import com.jlees.mibrowser.tabs.TabsStore
import com.jlees.mibrowser.tabs.swipeNeighbour
import com.jlees.mibrowser.tabs.switcherOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files

/** Gestures › Swipe Sideways on Switch Tabs (#104): which tab a swipe brings in, and that swiping keeps the order. */
class TabSwipeTest {
    private val a = newTab("https://a.example").copy(lastUsed = 1)
    private val b = newTab("https://b.example").copy(lastUsed = 2)
    private val c = newTab("https://c.example").copy(lastUsed = 3)

    @Test fun aSwipeBringsInTheNeighbourInTheSwitchersOrder() {
        // the switcher: least recently used on the left
        assertEquals(listOf(a, b, c), switcherOrder(listOf(c, a, b)))
        assertEquals(c, swipeNeighbour(listOf(c, a, b), b.id, toNext = true))
        assertEquals(a, swipeNeighbour(listOf(c, a, b), b.id, toNext = false))
        // nothing past either end
        assertNull(swipeNeighbour(listOf(a, b, c), c.id, toNext = true))
        assertNull(swipeNeighbour(listOf(a, b, c), a.id, toNext = false))
    }

    @Test fun itStaysInTheProfileYoureIn() {
        val work = b.copy(container = "w")
        val mine = profileTabs(listOf(a, work, c), null)
        assertEquals(c, swipeNeighbour(mine, a.id, toNext = true)) // skips the Work tab
    }

    @Test fun aTabReachedBySwipingKeepsItsPlace() {
        val s = TabsStore(JsonStore(Files.createTempDirectory("swipe").toFile()), { KeepClosedTabs.SESSION }) {}
        listOf(a, b, c).forEach { s.openInBackground(it) }
        s.select(a.id, bump = false)
        assertEquals(1L, s[a.id]?.lastUsed)
        // so swiping on from it goes to b, not back to the tab you came from
        assertEquals(b, swipeNeighbour(s.list, a.id, toNext = true)?.let { s[it.id] })
        s.select(a.id) // chosen in the switcher: it's the most recent now
        assertEquals(a.id, switcherOrder(s.list).last().id)
    }

    @Test fun backAndForwardIsTheDefault() {
        assertEquals(SwipeSideways.BACK_FORWARD, Settings().swipeSideways)
        val saved = com.jlees.mibrowser.data.json.encodeToString(Settings.serializer(), Settings(swipeSideways = SwipeSideways.SWITCH_TABS))
        assertEquals(true, saved.contains("\"swipeSideways\":\"tabs\""))
    }
}
