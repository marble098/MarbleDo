package com.marble098.marbledo.notifications

import com.marble098.marbledo.R
import com.marbledo.core.designsystem.MarbleContrast

/**
 * The four looks of the ongoing notification, and how each one dresses the header.
 *
 * `scripts/generate_notification_layouts.py` writes the eight layouts from the same table, and
 * `scripts/tests/test_notification_designs.py` checks that the flags here match the ids each layout
 * declares. The flags keep [CalendarNotificationViews] honest: a `RemoteViews` action on an id the
 * layout does not have aborts the whole apply and takes the row, status-bar icon included, off the
 * screen, so the builder only touches what the look owns.
 *
 *  * [CLASSIC]: a calendar tile and a tonal state pill;
 *  * [MINIMAL]: text only, with a coloured dot and a word for the state;
 *  * [EDITORIAL]: the day as one large number over a hairline;
 *  * [BANNER]: a band in the theme accent that carries the date and the state.
 *
 * The strip of seven days, the tasks and the digest under the header are the same in all four, and the
 * plate is the only fill: a second surface under the tasks read as a box stuck onto the card.
 */
enum class NotificationLook(
    val key: String,
    /** The calendar tile leads the header. */
    val badge: Boolean = false,
    /** The state sits on a tonal pill; otherwise it is a dot and a word. */
    val chipPill: Boolean = false,
    /** The day is one large number before the date. */
    val numeral: Boolean = false,
    /** A hairline closes the header. */
    val headerDivider: Boolean = false,
    /** The header is a full-width band in the theme accent. */
    val band: Boolean = false,
) {
    CLASSIC("classic", badge = true, chipPill = true),
    MINIMAL("minimal"),
    EDITORIAL("editorial", numeral = true, headerDivider = true),
    BANNER("banner", band = true),
    ;

    companion object {
        /** The look a Settings value names; anything unknown is the documented fallback, classic. */
        fun from(key: String?): NotificationLook = entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

/**
 * The fills of the state pill, one per state and plate lightness.
 *
 * They are shape drawables rather than bitmaps so the pill scales to any word without its corners
 * being stretched, and they are literal colours because the card follows the app theme rather than
 * the device's night mode. The same values are repeated here so the builder can choose the ink
 * *against the fill the pill actually paints*; `test_notification_designs.py` keeps the two in step.
 */
internal object NotificationChipFills {
    const val OVERDUE_LIGHT = 0xFFF3D9D3L
    const val OVERDUE_DARK = 0xFF4E2B26L
    const val OCCASION_LIGHT = 0xFFE2DAF1L
    const val OCCASION_DARK = 0xFF3A3252L
    const val NEUTRAL_LIGHT = 0xFFE4E3E9L
    const val NEUTRAL_DARK = 0xFF35363EL

    fun fill(state: NotificationState, dark: Boolean): Long = when (state) {
        NotificationState.OVERDUE -> if (dark) OVERDUE_DARK else OVERDUE_LIGHT
        NotificationState.OCCASION -> if (dark) OCCASION_DARK else OCCASION_LIGHT
        NotificationState.TODAY, NotificationState.QUIET -> if (dark) NEUTRAL_DARK else NEUTRAL_LIGHT
    }

    fun drawable(state: NotificationState, dark: Boolean): Int = when (state) {
        NotificationState.OVERDUE -> if (dark) R.drawable.notification_chip_overdue_dark else R.drawable.notification_chip_overdue_light
        NotificationState.OCCASION -> if (dark) R.drawable.notification_chip_occasion_dark else R.drawable.notification_chip_occasion_light
        NotificationState.TODAY, NotificationState.QUIET -> if (dark) R.drawable.notification_chip_neutral_dark else R.drawable.notification_chip_neutral_light
    }

    /** The state's hue, moved in lightness only until it reads as text on its own pill. */
    fun ink(palette: NotificationPalette, state: NotificationState): Int =
        MarbleContrast.readable(palette.stateHue(state), fill(state, palette.isDark), MarbleContrast.TEXT_MINIMUM).toInt()
}

/** The hue a state is painted in on the card plate: warning red, the brand accent, calm purple. */
internal fun NotificationPalette.stateHue(state: NotificationState): Long = when (state) {
    NotificationState.OVERDUE -> overdue
    NotificationState.TODAY -> today
    NotificationState.OCCASION -> occasion
    NotificationState.QUIET -> muted
}
