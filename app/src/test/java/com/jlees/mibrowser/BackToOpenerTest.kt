package com.jlees.mibrowser

import com.jlees.mibrowser.data.newTab
import com.jlees.mibrowser.tabs.TabsState
import com.jlees.mibrowser.tabs.backToOpener
import com.jlees.mibrowser.tabs.closeTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Back from the first page of a tab a link opened returns to the tab it came from (#106). */
class BackToOpenerTest {
    private val page = newTab("https://news.example").copy(lastUsed = 1)
    private val link = newTab("https://story.example").copy(openedFromId = page.id, lastUsed = 2)
    private val newer = newTab("https://other.example").copy(lastUsed = 9)

    @Test fun backOnALinksFirstPageReturnsToItsPage() {
        assertEquals(page.id, backToOpener(link, listOf(page, link)))
        // further in: Back goes back in the tab first
        assertNull(backToOpener(link.copy(historyStack = listOf("a", "b"), currentIndex = 1), listOf(page, link)))
        // its page closed, or in another profile: Back leaves mi as usual
        assertNull(backToOpener(link, listOf(link)))
        assertNull(backToOpener(link, listOf(page.copy(container = "w"), link)))
        // not opened from a link; a pop-up has its own way back
        assertNull(backToOpener(newer, listOf(page, newer)))
        assertNull(backToOpener(link.copy(openerId = page.id), listOf(page, link)))
    }

    @Test fun aRedirectOnItsFirstPageStillLetsBackCloseIt() {
        // a search result's link redirects to the story as it loads: the WebView has only the one page, so the redirect
        // replaces the entry instead of adding one (else Back went "back" to the redirect, which led straight here again)
        val opened = link.copy(historyStack = listOf("https://www.google.com/url?q=story"), currentIndex = 0, url = "https://www.google.com/url?q=story")
        val (stack, idx) = com.jlees.mibrowser.tabs.applyNavUpdate(opened, "https://story.example/", canGoForward = false, canGoBack = false)
        assertEquals(listOf("https://story.example/"), stack)
        assertEquals(page.id, backToOpener(opened.copy(historyStack = stack, currentIndex = idx), listOf(page, opened)))
        // a link tapped on that page is a page to go back from: the WebView says so, and it's added
        val (more, at) = com.jlees.mibrowser.tabs.applyNavUpdate(opened.copy(url = "https://story.example/", historyStack = stack, currentIndex = idx), "https://story.example/2", canGoForward = false, canGoBack = true)
        assertEquals(listOf("https://story.example/", "https://story.example/2"), more); assertEquals(1, at)
    }

    @Test fun closingItShowsThePageItCameFrom() {
        // not the more recently used tab: the one whose link opened it
        val after = closeTabs(TabsState(listOf(page, link, newer), link.id), setOf(link.id))
        assertEquals(page.id, after.activeId)
    }
}
