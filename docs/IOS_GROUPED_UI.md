# The grouped look

Every screen is drawn like the iPhone's own Settings: a grey page, white blocks of rows, a coloured
icon tile in front of a row, the current value and an arrow at its end. The parts live in one place,
`core/designsystem`, so a row on the finance page is exactly a row in Settings.

| File | What it holds |
| --- | --- |
| `IosFoundation.kt` | Measurements (`IosMetrics`), system colours (`IosColors`), fills, separators, the press wash, `Modifier.iosCell` for lazy lists |
| `IosComponents.kt` | Titles, groups, rows, menus, switches, segmented control, chips, buttons, stepper, wheel, search, text field, sheet, alert, empty state |
| `IosMotion.kt` | Every movement: springs, `turn` (next or previous month), `swap` (one thing in the place of another), `view` (another view of the same page), `unfold` / `fold` (rows), `none` (reduced motion) |
| `IosPress.kt` | What a touch looks like: rows turn grey, capsules sink, bare words and glyphs go pale |
| `IosMenu.kt`, `IosShadow.kt`, `IosScroll.kt`, `IosOverscroll.kt`, `IosTick.kt` | The menu, soft shadows, fading edges, the bounce at the end of a list, the tick of a task |
| `CounterDigits.kt` | The rolling digits of the countdowns (font Estedad, digits and signs only) |
| `WidgetPlate.kt`, `HostDirection.kt` | Round corners for widgets before Android 12, and the direction of the launcher |
| `MarbleTheme.kt` | The palettes and the type scale (34 / 17 / 15 / 13) |

## Rules

1. Blocks are `IosGroup`; rows go in it with an `IosSeparator` between them. In a `LazyColumn` with many
   rows, give each item `Modifier.iosCell(first, last)` instead, so the list stays lazy.
2. A header or footer sits outside the block, in grey. Do not put a title inside a card.
3. The row is the touch target. `IosSwitchRow` toggles from anywhere on the row and is one stop for TalkBack.
4. A colour from `IosColors` fills a tile or a bar. It never carries small text: `#007AFF` on white is
   4.02:1. Text uses the theme's `primary`, `error`, or `iosPositive()` / `iosWarning()`, which pass 4.5:1.
5. One choice out of a few short words is an `IosSegmentedControl`; a longer list is an `IosMenuRow` or
   `IosCheckRow`s. Chips are for filters and presets.
6. A sheet starts with `IosSheetHeader` and scrolls inside `IosSheetBody`. A question is an `IosAlert`.
   Deleting something that cannot be undone always asks.
7. From a font scale of 1.3 a row's value moves under its title. Check new screens at 1.5 and at 320 dp.
8. Take a movement from `IosMotion`; do not write a duration in a screen. Everything that moves asks
   `LocalReduceMotion` and uses `IosMotion.none()` when the user wants less motion.
9. An `IosSeparator` between rows starts under the text and keeps its end inset. A line that splits a
   whole sheet, menu or picker runs edge to edge: `startInset = 0.dp, endInset = 0.dp`.
10. While something loads, use `IosSpinner`, not a Material progress ring.
11. A number followed by a word is a `plurals` resource in both languages.

## Settings

Settings is a list that pushes pages, not one long page. A new setting goes on the page it belongs to and
into `SETTINGS_INDEX`, which is what the search field reads.
