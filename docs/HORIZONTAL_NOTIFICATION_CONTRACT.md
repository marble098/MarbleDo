# Horizontal notification and responsive-control contract

## Reading order

A notification is a small planner, not a second app screen. It reads in this order in both Persian
and English:

1. The weekday and Jalali date, with a labelled state, in one horizontal header. It is the card's
   only date; Gregorian and lunar dates belong to the calendar screen.
2. The next task, and *when* it is due at the end of the row. Today is a clock ("۱۳:۰۰"); any other
   day is said in words ("دیروز", "۲ روز پیش", "فردا ۱۱:۰۰"), in the overdue colour when it is late.
3. Expanded only: the heading with the number of open tasks and how much of today is done, and a
   second task.
4. Expanded only, below a hairline: the digest. It has **at most two** single-line rows, taken in
   this order: today's occasions, a payment that is late or within three days, today's habits, and
   the next public holiday when a row is still free.

The words never count hours. The card is redrawn when something changes and after midnight, so
"in 3 hours" would be wrong most of the time it is on screen.

The compact custom-content area on modern Android can be as short as 48dp. It therefore contains
two single-line rows. The expanded card is about 190dp on a full day and 115dp on an empty one, in
every look. Expanded content uses wrap-content heights, not a fixed-height box that clips larger
fonts; the second task and each digest row disappear when empty, including their gaps.

The card is private on the lock screen: titles and amounts are replaced by a public version there.

## Actions

Finish, postpone and new task. Opening the task is what a tap on the card does. Without a task the
card offers the calendar and a new task.

## Four looks, one information hierarchy

- **Classic:** a day badge and a tonal state pill.
- **Minimal:** plain text and a state dot.
- **Editorial:** a larger expanded date and a masthead divider.
- **Banner:** an accent-band header with the task rows on the card plate below.

The banner's band has a fixed height (22dp compact, 38dp expanded). An ImageView reports the height
of its bitmap when it is measured, so the cap bitmap must never be taller than the band: a 160dp cap
once stretched the whole card to 341dp. `BAND_HEIGHT` in the generator and `BAND_CAP_HEIGHT_DP` in
`NotificationArtwork.kt` are checked against each other.

State words are checked against the surface they actually occupy. Rounded banner caps use
fixed-width matrix slices, not a stretched rounded bitmap. All runtime colour changes use
RemoteViews-supported image or text actions. The fallback layouts also carry explicit text colours.

`scripts/generate_notification_layouts.py` is the layout source of truth. All four looks have a
compact/expanded and LTR/RTL pair. Generated XML is never edited directly. A zero-width weighted
view may only be a direct child of a horizontal LinearLayout.

## Settings preview

The preview consumes the same content model, palette, state-ink policy and look flags as the
notification. It mirrors the expanded row structure, including the digest. It is not a pixel screenshot of SystemUI: the device
still supplies notification chrome, actions and available width. The hint below the preview makes
that distinction explicit. Its clock refreshes immediately on resume and pauses in the background.
The preview's spoken description uses the same reading order as the delivered notification.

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

Automated checks cover all sixteen generated layouts, RemoteViews widget/id/guard contracts,
header/task/occasion row relationships, positive width allocation, metadata limits, optional-row
visibility, bilingual direction parity, spoken collapsed/expanded content, control roles and
responsive form structure. The compact geometry check counts every nested inset and gap with a
conservative 1.5em line allowance at default font scale. It is a structural budget, **not** an
Android renderer or an OEM compatibility certification.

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
