#!/usr/bin/env python3
"""Generate the sixteen SystemUI notification layouts from one look table.

The ongoing "today" notification is drawn by SystemUI from a ``RemoteViews`` tree, and it can be
shown in one of four *looks* the user picks in Settings. The layouts are **horizontal rows**: the
card is a stack of rows, and every row is a horizontal pairing — the date and the state share one
row, a task title and its meta share one row, the occasions sit under one hairline. Nothing is
piled vertically that can sit side by side, so the card reads as a tidy list of rows instead of a
tower of stacked lines.

The four looks
--------------

* **classic** — the Material card. A day badge leads the header and the state is a tonal pill.
* **minimal** — text only: no badge, no pill. A coloured dot and a word state the day, and the
  task title is the largest text on the card.
* **editorial** — the poster. The Jalali date is set large and a hairline closes the masthead.
* **banner** — the band. A full-width strip in the theme accent carries the date and the state;
  the task rows read on the plain plate below it.

The card is deliberately flat between these lines. Earlier revisions put the tasks on a tonal
panel (classic) and beside a vertical accent rule (editorial); on a real phone the panel read as a
second, brighter surface under the text — "a yellow box" — and the rule landed on the task's first
character in RTL. Both are gone: the plate is the only fill, and the rows are separated by spacing
and hairline rules instead.

Rules every layout obeys
------------------------

* **Rows, not towers.** The header is one row (date … state), each task is one row
  (title … when), and so is every line of the day's digest (mark, words … value), the way a list
  row reads in a settings screen. A line that can sit beside another line does not get its own.
* **A height that can be added up.** Nothing on the card may size itself from a bitmap. The banner's
  caps used to: they are drawn on a tall bitmap, their row was ``match_parent`` inside a
  ``wrap_content`` frame, and a frame measures such children *before* it knows its own height. The
  frame therefore grew to the bitmap, a 160 dp block of solid accent above the tasks. The band now
  has a height of its own (``BAND_HEIGHT``) and the bitmap is no taller than it.
* **Only first-class RemoteViews actions.** Every element the builder recolours is an
  ``ImageView`` painted with ``setImageViewResource``/``setImageViewBitmap`` or a ``TextView``
  painted with ``setTextColor``. No ``android:background`` tinting, no ``setInt(...)``.
* **No stretched corners.** A bitmap with rounded corners cannot be ``fitXY``-stretched to an
  unknown size without turning its corners into ellipses. Shapes that must scale (the card plate,
  the task panel, the state pill, the hairlines) are therefore *shape drawables* with literal
  colours, one per lightness, and the builder picks the light or dark twin. Bitmaps are only used
  where stretching is harmless: the banner band (drawn at screen width and at its exact dp
  height) and the editorial rule (a plain rectangle).
* **The plate ignores the device's night mode.** The card follows the *app* theme, so the
  colours are literals in drawables rather than ``@color`` references that would re-resolve
  against the system configuration.
* **A direction pair is a byte-for-byte copy** apart from ``rtl``/``ltr``; RemoteViews cannot
  mirror a layout by itself and the app language is not the host locale.

Run with ``--check`` to compare the files on disk with the table without writing anything.
"""
from __future__ import annotations

import argparse
import sys
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LAYOUT_DIR = ROOT / "app/src/main/res/layout"

# --- design tokens -------------------------------------------------------------------------

# Fallback text colours only: the builder states every colour at run time from the palette.
TITLE = "@color/notification_card_text"
MUTED = "@color/notification_card_muted"
ACCENT = "@color/notification_card_accent"
OVERDUE = "@color/notification_state_overdue"
OCCASION = "@color/notification_state_occasion"

PLATE_LIGHT = "@drawable/notification_card_plate_light"
HAIRLINE_LIGHT = "@drawable/notification_hairline_light"
CHIP_NEUTRAL_LIGHT = "@drawable/notification_chip_neutral_light"

FONT = "@font/vazirmatn_variable"

# The type scale, in sp. The task title is the largest text on every look except editorial, where
# the date is the poster and the task is the body. Nothing is set below 11 sp: Persian in
# Vazirmatn has a low x-height and the old 10 sp labels were unreadable in the shade.
TASK_TITLE = (14, 16)        # compact, expanded
TASK_META = 12
CHIP = 11
SECTION_LABEL = 12
SECOND_TASK = 14
DIGEST = 13
DIGEST_META = 12

# "When" sits at the end of the row, like the value of a settings row: as wide as its word, and the
# title takes the rest. The bound keeps one long word from pushing the title out.
TASK_META_MAX = (84, 104)    # compact, expanded

# The banner's band, in dp: the compact one fits the 48 dp collapsed card. ``BAND_CAP_HEIGHT_DP`` in
# NotificationArtwork.kt is the taller of the two.
BAND_HEIGHT = (22, 38)

# The rows under the tasks: id stem, mark, fallback colour of the mark.
DIGEST_ROWS = (
    ("occasions", "ic_notification_occasion_star", OCCASION),
    ("payment", "ic_notification_payment", ACCENT),
    ("habits", "ic_notification_habit", ACCENT),
)


@dataclass(frozen=True)
class Look:
    key: str
    comment: str
    badge: bool
    chip_pill: bool
    band: bool
    header_divider: bool
    title_sp: tuple[int, int]
    badge_dp: tuple[int, int] = (20, 30)


LOOKS = {
    "classic": Look(
        key="classic",
        comment="Classic: a day badge leads the header and the state is a tonal pill. Flat otherwise.",
        badge=True, chip_pill=True, band=False, header_divider=False,
        title_sp=(12, 15),
    ),
    "minimal": Look(
        key="minimal",
        comment="Minimal: text only. A dot and a word for the state, no badge, no pill.",
        badge=False, chip_pill=False, band=False, header_divider=False,
        title_sp=(12, 14),
    ),
    "editorial": Look(
        key="editorial",
        comment="Editorial: a large date masthead closed by a hairline; the tasks read as plain rows.",
        badge=False, chip_pill=False, band=False, header_divider=True,
        title_sp=(13, 18),
    ),
    "banner": Look(
        key="banner",
        comment="Banner: a full-width accent band carries the date and the state; the tasks read below it.",
        badge=False, chip_pill=False, band=True, header_divider=False,
        title_sp=(12, 15),
    ),
}

DIRECTION = "rtl"
# User content can contain Latin names, URLs or Arabic/Persian in either locale.
MIXED_TEXT_IDS = {"notification_task_title", "notification_task_second_title", "notification_task_meta",
                  "notification_task_second_meta", "notification_occasions_text", "notification_payment_text"}


def _indent(block: str, spaces: int) -> str:
    pad = " " * spaces
    return "\n".join(pad + line if line else line for line in block.splitlines())


def _attrs(attrs: list[str]) -> str:
    return "\n".join(f"    {attr}" for attr in attrs)


def text(
    view_id: str,
    *,
    size: int,
    color: str,
    bold: bool = False,
    max_lines: int = 1,
    width: str = "match_parent",
    weight: int | None = None,
    max_width: int | None = None,
    margin_top: int | None = None,
    margin_start: int | None = None,
    margin_end: int | None = None,
) -> str:
    attrs = [f'android:id="@+id/{view_id}"', f'android:layout_width="{width}"', 'android:layout_height="wrap_content"']
    if weight is not None:
        attrs.append(f'android:layout_weight="{weight}"')
    if max_width is not None:
        attrs.append(f'android:maxWidth="{max_width}dp"')
    if margin_top is not None:
        attrs.append(f'android:layout_marginTop="{margin_top}dp"')
    if margin_start is not None:
        attrs.append(f'android:layout_marginStart="{margin_start}dp"')
    if margin_end is not None:
        attrs.append(f'android:layout_marginEnd="{margin_end}dp"')
    attrs += [
        'android:ellipsize="end"',
        f'android:fontFamily="{FONT}"',
        'android:includeFontPadding="false"',
        f'android:maxLines="{max_lines}"',
        'android:textAlignment="viewStart"',
        f'android:textColor="{color}"',
        f'android:textDirection="{"firstStrong" if view_id in MIXED_TEXT_IDS else DIRECTION}"',
        f'android:textSize="{size}sp"',
    ]
    if bold:
        attrs.append('android:textStyle="bold"')
    return f"<TextView\n{_attrs(attrs)} />"


def image(
    view_id: str,
    *,
    width: str = "wrap_content",
    height: str = "wrap_content",
    size: int | None = None,
    src: str | None = None,
    margin_top: int | None = None,
    margin_start: int | None = None,
    margin_end: int | None = None,
    tint: str | None = None,
    weight: int | None = None,
    scale: str = "fitXY",
) -> str:
    attrs = [f'android:id="@+id/{view_id}"']
    if weight is not None:
        attrs += ['android:layout_width="0dp"', f'android:layout_height="{height}"', f'android:layout_weight="{weight}"']
    elif size is not None:
        attrs += [f'android:layout_width="{size}dp"', f'android:layout_height="{size}dp"']
    else:
        attrs += [f'android:layout_width="{width}"', f'android:layout_height="{height}"']
    if margin_top is not None:
        attrs.append(f'android:layout_marginTop="{margin_top}dp"')
    if margin_start is not None:
        attrs.append(f'android:layout_marginStart="{margin_start}dp"')
    if margin_end is not None:
        attrs.append(f'android:layout_marginEnd="{margin_end}dp"')
    attrs.append('android:importantForAccessibility="no"')
    attrs.append(f'android:scaleType="{scale}"')
    if src is not None:
        attrs.append(f'android:src="{src}"')
    if tint is not None:
        # `app:tint`, not `android:tint`: lint's UseAppTint rejects the framework attribute when
        # AppCompat is on the classpath; RemoteViews inflates with the app's inflater, so both
        # resolve identically. The tint is only the fallback for the pre-tinted bitmap.
        attrs.append(f'app:tint="{tint}"')
    return f"<ImageView\n{_attrs(attrs)} />"


def linear(
    children: list[str],
    *,
    orientation: str,
    view_id: str | None = None,
    width: str = "match_parent",
    height: str = "wrap_content",
    weight: int | None = None,
    gravity: str | None = None,
    padding: tuple[int, int] | tuple[int, int, int] | None = None,
    margin_top: int | None = None,
    margin_start: int | None = None,
    margin_end: int | None = None,
) -> str:
    attrs = []
    if view_id is not None:
        attrs.append(f'android:id="@+id/{view_id}"')
    attrs += [f'android:layout_width="{width}"', f'android:layout_height="{height}"']
    if weight is not None:
        attrs.append(f'android:layout_weight="{weight}"')
    if margin_top is not None:
        attrs.append(f'android:layout_marginTop="{margin_top}dp"')
    if margin_start is not None:
        attrs.append(f'android:layout_marginStart="{margin_start}dp"')
    if margin_end is not None:
        attrs.append(f'android:layout_marginEnd="{margin_end}dp"')
    attrs.append(f'android:layoutDirection="{DIRECTION}"')
    if gravity is not None:
        attrs.append(f'android:gravity="{gravity}"')
    attrs.append(f'android:orientation="{orientation}"')
    if padding is not None:
        horizontal, top, bottom = padding if len(padding) == 3 else (padding[0], padding[1], padding[1])
        attrs += [
            f'android:paddingStart="{horizontal}dp"',
            f'android:paddingEnd="{horizontal}dp"',
            f'android:paddingTop="{top}dp"',
            f'android:paddingBottom="{bottom}dp"',
        ]
    return "\n".join(["<LinearLayout", _attrs(attrs) + ">", *(_indent(c, 4) for c in children), "</LinearLayout>"])


def frame(children: list[str], *, view_id: str, width: str = "match_parent", height: str = "wrap_content",
          margin_top: int | None = None, margin_start: int | None = None) -> str:
    attrs = [f'android:id="@+id/{view_id}"', f'android:layout_width="{width}"', f'android:layout_height="{height}"']
    if margin_top is not None:
        attrs.append(f'android:layout_marginTop="{margin_top}dp"')
    if margin_start is not None:
        attrs.append(f'android:layout_marginStart="{margin_start}dp"')
    attrs.append(f'android:layoutDirection="{DIRECTION}"')
    return "\n".join(["<FrameLayout", _attrs(attrs) + ">", *(_indent(c, 4) for c in children), "</FrameLayout>"])


# --- card anatomy --------------------------------------------------------------------------

def card_plate() -> str:
    """The opaque plate behind the whole card, first in the tree so everything reads on it."""
    return image("notification_card_plate", width="match_parent", height="match_parent", src=PLATE_LIGHT)


def state_chip(look: Look, expanded: bool) -> str:
    """The state: "۳ عقب‌افتاده" / "امروز" as a tonal pill (classic) or a dot and a word.

    A FrameLayout so the pill can be an ImageView under the word; a background colour on a
    TextView is not a first-class RemoteViews action. The pill is a *shape drawable*, picked per
    state and lightness by the builder, so it scales to any word without distorting its corners.
    """
    if look.chip_pill:
        plate = image("notification_state_chip_plate", width="match_parent", height="match_parent", src=CHIP_NEUTRAL_LIGHT)
        icon = image("notification_state_icon", size=12, src="@drawable/ic_notification_warning", tint=OVERDUE)
        label = text("notification_state_label", size=CHIP, color=OVERDUE, bold=True, width="wrap_content",
                     margin_start=4, max_width=112 if expanded else 88)
        # Both children are match_parent on purpose. A wrap_content FrameLayout measures its
        # match_parent children a second time only when there are at least two of them; with the
        # plate alone, the pill kept its first size of 0x0 and was never drawn on any phone.
        row = linear([icon, label], orientation="horizontal", width="match_parent", height="match_parent",
                     gravity="start|center_vertical", padding=(8, 3 if expanded else 2))
        return frame([plate, row], view_id="notification_state_container", width="wrap_content", margin_start=8)
    icon = image("notification_state_icon", size=7, src="@drawable/ic_notification_state_dot", tint=OVERDUE)
    label = text("notification_state_label", size=CHIP, color=OVERDUE, bold=True, width="wrap_content",
                 margin_start=5, max_width=112 if expanded else 88)
    row = linear([icon, label], orientation="horizontal", width="wrap_content", gravity="start|center_vertical")
    return frame([row], view_id="notification_state_container", width="wrap_content", margin_start=8)


def band_plate() -> str:
    """The banner's accent strip, bled to the card's edge, in three slices.

    A single rounded bitmap cannot be stretched to an unknown width and height without its
    corners turning into ellipses. The band is therefore a start cap, a flat fill and an end cap:
    the caps are 20 dp wide (exactly their bitmap width) and drawn with ``scaleType="matrix"``,
    which never scales — the bitmap is painted at its own size from the top and clipped at the
    bottom, so the card-radius corner stays a true circle at any band height. The fill between
    them is a plain colour, which ``fitXY`` cannot distort.
    """
    start = image("notification_band_start", width="20dp", height="match_parent", scale="matrix")
    fill = image("notification_band_fill", height="match_parent", weight=1)
    end = image("notification_band_end", width="20dp", height="match_parent", scale="matrix")
    return linear([start, fill, end], orientation="horizontal", height="match_parent")


def title(look: Look, expanded: bool, *, paired: bool = True) -> str:
    """The Jalali date, weighted so it owns the row it shares with the state."""
    return text("notification_title", size=look.title_sp[1 if expanded else 0], color=TITLE, bold=True,
                width="0dp" if paired else "match_parent", weight=1 if paired else None)


def header(look: Look, expanded: bool) -> str:
    """One horizontal row: the date on the start, the state on the end.

    This is the whole header. There is no second date line under it any more: the Gregorian and
    lunar cross-check truncated to "قمری ۹ ج…" on every narrow phone and made the reader choose
    between three calendars in a two-second card, so the card states the Jalali date and the app's
    calendar screen carries the rest.
    """
    if look.band:
        inner = linear(
            [title(look, expanded), state_chip(look, expanded)], orientation="horizontal", height="match_parent",
            gravity="start|center_vertical", padding=(14 if expanded else 12, 0),
        )
        return frame([band_plate(), inner], view_id="notification_header", height=f"{BAND_HEIGHT[1 if expanded else 0]}dp")

    leading = [image("notification_badge", size=look.badge_dp[1 if expanded else 0], margin_end=10 if expanded else 6)] if look.badge else []
    row = linear(leading + [title(look, expanded), state_chip(look, expanded)], orientation="horizontal",
                 gravity="center_vertical")
    if not look.header_divider:
        return row
    divider = image("notification_header_divider", width="match_parent", height="1dp",
                    margin_top=6 if expanded else 0, src=HAIRLINE_LIGHT)
    return linear([row, divider], orientation="vertical", view_id="notification_header")


def value(view_id: str, size: int, max_width: int) -> str:
    """The trailing word of a row: as wide as it needs to be, and never wider than [max_width]."""
    return text(view_id, size=size, color=MUTED, width="wrap_content", max_width=max_width, margin_start=10)


def paired_task_row(title_id: str, meta_id: str, *, title_size: int, title_lines: int, margin_top: int | None,
                    meta_max: int, view_id: str | None = None, bold: bool = True) -> str:
    """One horizontal row: the task title filling the width, and when it is due at the end."""
    title_view = text(title_id, size=title_size, color=TITLE, bold=bold, max_lines=title_lines, width="0dp", weight=1)
    return linear([title_view, value(meta_id, TASK_META, meta_max)], orientation="horizontal", gravity="center_vertical",
                  margin_top=margin_top, view_id=view_id)


def task_rows(expanded: bool) -> str:
    """Priority 1: the tasks, as horizontal rows inside their container.

    The collapsed card has one single-line row within SystemUI's 48dp custom-content budget.
    Expanding gives the task two lines and a second task. How many more there are is in the heading
    ("کارها · ۶"), which also says how much of today is done, so the overflow needs no row.
    """
    parts: list[str] = []
    if expanded:
        parts.append(linear([
            text("notification_tasks_label", size=SECTION_LABEL, color=ACCENT, bold=True, width="0dp", weight=1),
            value("notification_tasks_summary", SECTION_LABEL, 176),
        ], orientation="horizontal", gravity="center_vertical", view_id="notification_tasks_heading"))
    parts.append(paired_task_row(
        "notification_task_title", "notification_task_meta",
        title_size=TASK_TITLE[1 if expanded else 0], title_lines=2 if expanded else 1,
        margin_top=4 if expanded else None, meta_max=TASK_META_MAX[1 if expanded else 0],
    ))
    if expanded:
        parts.append(paired_task_row(
            "notification_task_second_title", "notification_task_second_meta",
            title_size=SECOND_TASK, title_lines=1, margin_top=5,
            meta_max=TASK_META_MAX[1], view_id="notification_task_second_row", bold=False,
        ))
    return linear(parts, orientation="vertical", view_id="notification_tasks_container")


def task_block(look: Look, expanded: bool) -> str:
    """Priority 1 on the plain plate.

    There is no panel under the tasks and no rule beside them any more. Both were second surfaces:
    the panel was a brighter fill that read as a box stuck onto the card, and the rule landed on the
    first character of the title in RTL. Spacing and the card's own padding separate the block now.
    """
    return linear([task_rows(expanded)], orientation="vertical", view_id="notification_next_container",
                  margin_top=6 if expanded else 3)


def digest_section() -> str:
    """Priority 2: the rest of the day, one row each under a hairline; hidden whole when there is nothing.

    A row is a small mark, the words and a value at the end. There are three kinds (an occasion or the
    next holiday, a payment, today's habits) and the builder shows two at most, which is what keeps
    the card's height bounded. The mark's colour names the kind, so no heading is needed above it.
    """
    parts = [image("notification_digest_divider", width="match_parent", height="1dp", margin_top=8, src=HAIRLINE_LIGHT)]
    for stem, mark, tint in DIGEST_ROWS:
        parts.append(linear([
            image(f"notification_{stem}_icon", size=14, src=f"@drawable/{mark}", margin_end=8, tint=tint),
            text(f"notification_{stem}_text", size=DIGEST, color=TITLE, width="0dp", weight=1),
            value(f"notification_{stem}_meta", DIGEST_META, 112),
        ], orientation="horizontal", gravity="center_vertical", margin_top=6, view_id=f"notification_{stem}_row"))
    return linear(parts, orientation="vertical", view_id="notification_digest_container")


def card_root(content: str) -> str:
    return "\n".join(
        [
            '<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"',
            '    xmlns:app="http://schemas.android.com/apk/res-auto"',
            '    android:id="@+id/notification_root"',
            '    android:layout_width="match_parent"',
            '    android:layout_height="wrap_content"',
            f'    android:layoutDirection="{DIRECTION}">',
            _indent(card_plate(), 4),
            _indent(content, 4),
            "</FrameLayout>",
        ]
    )


def compact(look: Look) -> str:
    """The heads-up card: one header row, then one task row — the shortest card that still says
    the date, the state and the next task.

    The whole card stays inside 48 dp, which is where Android 12 clips a collapsed custom view.
    """
    if look.band:
        # The band bleeds to the card's edge; the body keeps the normal side padding.
        body = linear([task_block(look, False)], orientation="vertical", padding=(12, 0, 2))
        content = linear([header(look, False), body], orientation="vertical", padding=(0, 0))
    else:
        content = linear([header(look, False), task_block(look, False)], orientation="vertical", padding=(12, 1))
    return file_header(look, "compact") + card_root(content) + "\n"


def expanded(look: Look) -> str:
    """The opened card: the header, the tasks, then the digest when the day has any.

    12 dp side insets and 11 dp above and below; the banner's band is the header row itself and
    starts at the card's own edge.
    """
    body = [task_block(look, True), digest_section()]
    if look.band:
        content = linear([header(look, True), linear(body, orientation="vertical", padding=(12, 0, 12))],
                         orientation="vertical", padding=(0, 0))
    else:
        content = linear([header(look, True), linear(body, orientation="vertical")], orientation="vertical", padding=(12, 11, 12))
    return file_header(look, "expanded") + card_root(content) + "\n"


def file_header(look: Look, size: str) -> str:
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- {look.comment}\n"
        f"     {size.capitalize()} card. Generated by scripts/generate_notification_layouts.py; edit the table there. -->\n"
    )


def build() -> dict[str, str]:
    global DIRECTION
    files: dict[str, str] = {}
    for look in LOOKS.values():
        for size, render in (("compact", compact), ("expanded", expanded)):
            for direction in ("rtl", "ltr"):
                DIRECTION = direction
                files[f"notification_{look.key}_{size}_{direction}.xml"] = render(look)
    DIRECTION = "rtl"
    return files


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="fail instead of writing when a file differs")
    args = parser.parse_args()
    files = build()
    stale = []
    for name, content in files.items():
        path = LAYOUT_DIR / name
        current = path.read_text(encoding="utf-8") if path.exists() else None
        if current != content:
            stale.append(name)
            if not args.check:
                path.write_text(content, encoding="utf-8")
    if args.check and stale:
        print("These layouts are out of date: " + ", ".join(sorted(stale)))
        return 1
    print(f"{len(files)} notification layouts " + ("are current." if args.check else "written."))
    return 0


if __name__ == "__main__":
    sys.exit(main())
