# mi. Browser 2.2.0 plan (from the open issues, interview 2026-12-02)

Open issues: #105 (tab menu tools), #104 (switch tabs by swiping the Pill). #44 and #45 are tracking epics.

## #105: tools always one tap away
The user's layout (mockup approved):

```
 ◎ New Tab · example.com   ⧉     pinned top: the tab, its four top buttons
 [Fav] [Bkmk] [Pin] [Share]
 [  Tab  | Extensions ]           pages: the tab's tiles, or its extensions
  Desktop site  Reader mode       (scrolls, fading under the page buttons)
  Find in page  Block ads
 ── Tools ──                      pinned bottom: at most 2 rows of 4
 (Scan)(QR)(Print)(Follow)
 (Shortcut)(Home)(Immersive)
 ─────────────────────────
 🗑 Close all tabs                 last, as now (and Close incognito / Exit and Clear)
```

- `ui/TabMenu.kt`: the Tools page goes; `MenuPage` keeps TAB and EXTENSIONS (the last one picked still remembered).
- Tools: 4 across, 2 rows (8). More than 8: sideways pages of 8 (HorizontalPager) with dots under them; the rows keep
  their height. Hold and drag still rearranges them within a page (7 tools today: one page).
- The middle (pages) takes the room left between the pinned top and bottom.
- Docs: the user guide's Tab Menu paragraph.

## #104: Swipe Sideways: Switch Tabs
- Setting: Settings › Gestures › Browsing Pill › **Swipe Sideways**: Back & Forward (default) · Switch Tabs
  (`data/Settings.kt`, an enum implementing `Choice`, `@SerialName("back"/"tabs")`; ChoiceItem in GesturesSettings.kt).
- Which tab: its neighbour in the tab switcher's order (older on the left), within the profile you're in. A pure rule
  in `tabs/TabRules.kt` with tests.
- Swipes don't reorder (the user's call): a tab reached by swiping keeps its place in the switcher's order (its
  `lastUsed` isn't bumped), so a run of swipes walks along the row as it is, and swiping back returns the way you came.
- Past the last tab (or before the first): nothing, as Back on the first page; the drag gives resistance and springs back.
- The gesture: the page slides with the finger 1:1 and the neighbouring tab slides in beside it (its preview snapshot,
  or a plain card with its site when it has none), revealing it as you go. Let go past ~20% of the width or flick
  (700px/s): it finishes at the finger's speed (`Motion.switcher` with the release velocity) and that tab becomes the
  one shown; short of that, it springs back. A haptic tick at the decision point, both ways. The Pill itself stays put
  (its text changes to the new tab's site as it lands).
- Forward: with Switch Tabs on, the tab menu's Tab page shows Back and Forward tiles (dimmed when there's nowhere to
  go); hidden with Back & Forward. Android's Back gesture still goes back.
- Screen readers: "Previous tab" / "Next tab" actions on the Pill in Switch Tabs mode.
- Tests: the neighbour rule (order, ends, profile), the setting's default and saved names.
- Docs: the user guide's Gestures section and its search entry.

## Order
#105 first (UI only, smaller), then #104. Version 2.2.0 (new features: MINOR).

## #107: Close all tabs with the tabs (interview 2026-12-04)
- A "Close all" text button at the top of the tab switcher, on the tab count's line (right side). It opens a choice
  list: Close All Tabs, Close Incognito Tabs (when any are open), Exit and Clear (with Clear on Exit on); with only
  Close All Tabs to offer, it goes straight to its confirmation.
- All three rows leave the tab menu (the user's call).

## #106: Back returns to the tab that opened it
- A tab opened from a link (in the background, or in front from a page) remembers the tab it came from (`openedFromId`,
  kept while mi runs, like a pop-up's `openerId`).
- Back on its first page closes it, with "Tab closed · Undo", and shows that tab again (closing it lands there anyway:
  `nextTabAfterClosing`). Only within the same profile, and only while that tab is still open; otherwise Back leaves mi
  as now. No "press Back twice" (mi-brand's rule stands).
