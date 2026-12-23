# Horizontal notification and responsive-control contract

## Reading order

A notification is a small planner, not a second app screen. Expanded, it answers four questions in
this order, in both Persian and English:

1. **What day is it?** The Jalali date with a labelled state in one row, and **the same day in the
   Gregorian and the lunar calendar on a line of its own under it**. In one line with the Jalali date
   the other two were cut to "قمری ۹ ج…" on every phone; in a line as wide as the card they fit.
2. **What does the week look like?** Seven days from today. A dot means a task or a payment is due, a
   red number is a holiday or a Friday, a disc marks the day on the card and a ring marks today.
3. **What do I do next?** A line that fills as today's tasks are done, then up to two tasks. *When* is
   at the end of the row: today is a clock ("۱۳:۰۰"), any other day is said in words ("دیروز",
   "۲ روز پیش", "فردا ۱۱:۰۰"), in the overdue colour when it is late.
4. **What else is there?** Below a hairline: the day's occasions, the nearest payment, the habits, or
   the next public holiday when a row is still free.

The second and the fourth block share **four rows at most** (`MAX_ROWS`), and a first title of two
lines counts as two. That keeps a full day at about 250dp, which is what SystemUI leaves between the
row's header and its buttons; it cuts a taller card from the bottom, buttons first.

The words never count hours. The card is redrawn when something changes and after midnight, so
"in 3 hours" would be wrong most of the time it is on screen.

Collapsed, it is the platform's own row and not a custom layout: the date in three calendars as the
title, the next task and when it is due as the text, the state in the header. It has no large icon,
because that takes the width the three dates need. The same words are the fallback of the expanded card
when the font is scaled over 1.15 or the screen is narrower than 360dp.

The card is private on the lock screen: titles and amounts are replaced by a public version there.

## What a tap does

- **A day of the strip** turns the card to that day in place, without opening the app. The collapsed
  row and the status-bar number stay on today. After 90 seconds
  (`PersistentCalendarNotificationWorker.RETURN_SECONDS`) the card goes back to today by itself, and
  its first button does so at once.
- **The circle of a task** ticks it off; its row opens the task.
- **The header** and the occasion row open the calendar, the payment row opens finance, the habits row
  opens the habits.
- **The buttons**: finish, postpone and new task. On another day than today they are "back to today" and
  "new task", which then starts on that day.

## Four looks, one information hierarchy

- **Classic:** a calendar tile and a tonal state pill.
- **Minimal:** plain text and a state dot.
- **Editorial:** the day as one large number and a masthead divider.
- **Banner:** an accent-band header with the rest on the card plate below.

The banner's band is 54dp high. An ImageView reports the height of its bitmap when it is measured, so
the cap bitmap must never be taller than the band: a 160dp cap once stretched the whole card to 341dp.
`BAND_HEIGHT` in the generator and `BAND_CAP_HEIGHT_DP` in `NotificationCardArtwork.kt` are checked
against each other, and so are the sizes of the other pictures.

State words are checked against the surface they actually occupy. Rounded banner caps use
fixed-width matrix slices, not a stretched rounded bitmap. All runtime colour changes use
RemoteViews-supported image or text actions, and no image carries a tint in the layout: where a tint is
honoured it wins over the picture the builder sets.

`scripts/generate_notification_layouts.py` is the layout source of truth. All four looks have an
LTR/RTL pair. Generated XML is never edited directly. A zero-width weighted view may only be a direct
child of a horizontal LinearLayout.

## Settings preview

`NotificationPreviewCard.kt` draws the same `NotificationCard`, palette, pictures, state-ink policy and
look flags as the notification, and its strip works too. It is not a pixel screenshot of SystemUI: the
device still supplies notification chrome, actions and available width. Its clock refreshes immediately
on resume and pauses in the background. The preview's spoken description uses the same reading order as
the delivered notification.

## Responsive controls

- Keep controls at least 48dp interactive, even when the visible colour dot or icon is smaller.
- Let habit-icon grids and task-priority options wrap instead of shrinking their targets or
  forcing a fixed number of columns.
- Colour and theme choices expose a radio role and selected state. A colour-only choice also has
  a localized name; a visible check is not replaced with colour alone.
- The task editor has one vertically scrolling form and a separate, persistent Save/Cancel row.
- Drawer and calendar transitions use the design system's motion specs and respect reduced motion.
- Small text accents must remain legible on both light and dark app palettes.

## Verification

Automated checks cover all eight generated layouts, RemoteViews widget/id/guard contracts,
header/strip/task/digest row relationships, positive width allocation, metadata limits, optional-row
visibility, bilingual direction parity, spoken content, control roles and responsive form structure.
The geometry check counts every nested inset and gap with a conservative 1.5em line allowance at default
font scale. It is a structural budget, **not** an Android renderer or an OEM compatibility
certification.

Manual device acceptance matrix (not replaced by these tests):

- Persian and English app language, including a device using the opposite direction.
- All four looks, collapsed/expanded/heads-up, light/dark app theme on light/dark SystemUI.
- 320dp and 360dp phones, landscape and tablet; default and 1.5x text.
- Empty day, long task/category, overdue count, two tasks and long occasion names.
- TalkBack reading order, selected options, keyboard-open editor actions and reduced motion.

No emulator/device screenshot validation is implied by the source checks or by a successful build.

## Calendar in the notification shade

The daily card is one notification on the date channel, without a group summary. Collapsed, the
platform draws it: the date, the next task and when it is due. SystemUI, not the app, decides the
available width and the initial expansion. On a very narrow phone or with large text the expanded
card is plain text with the same facts. Overdue reminders keep their separate alert group.
