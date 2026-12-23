#!/usr/bin/env python3
"""Generate the eight SystemUI layouts of the daily notification from one look table.

The ongoing "today" notification is drawn by SystemUI from a ``RemoteViews`` tree, in one of four
*looks* the user picks in Settings. Every look has the same four blocks, top to bottom:

1. **The header.** The Jalali date and the state of the day in one row, and the same day in the
   Gregorian and the lunar calendar on a line of its own under it.
2. **The strip.** Today and the six days after it. A dot means something is due that day, a red
   number is a public holiday, and a tap shows that day in the card without opening the app.
3. **The tasks.** Up to two rows with a circle that ticks the task off, its title and when it is due.
4. **The digest.** Up to two rows about the rest of the day: an occasion, a payment, the habits.

What differs is how the header is dressed:

* **classic**: a calendar tile leads and the state is a tonal pill.
* **minimal**: text only, with a coloured dot before the state.
* **editorial**: the day as one large number, and a hairline that closes the masthead.
* **banner**: a band in the theme accent carries the header.

The collapsed notification has no layout here: it is the platform's own row, which every phone
measures and draws correctly.

Rules every layout obeys
------------------------

* **A height that can be added up.** SystemUI gives an expanded card about 250 dp and cuts the rest,
  buttons first. Every image therefore has a fixed size in dp (an ``ImageView`` reports the height of
  its bitmap when it is measured, and a tall one once stretched the banner to 341 dp), and the
  builder never fills more than four rows under the strip.
* **Only first-class RemoteViews actions.** Every element the builder recolours is an ``ImageView``
  painted with ``setImageViewResource``/``setImageViewBitmap`` or a ``TextView`` painted with
  ``setTextColor``. No ``android:background``, no ``setInt(...)``.
* **No stretched corners.** The plate, the pill and the hairlines scale, so they are shape drawables
  with literal colours, one per lightness. The banner's caps are bitmaps that are never scaled, and
  every other bitmap is drawn at the size of its view.
* **The plate ignores the device's night mode.** The card follows the *app* theme, so its colours are
  literals and not ``@color`` references that would re-resolve against the system configuration.
* **A direction pair is a copy** apart from ``rtl``/``ltr``: the app language is not the language of
  the phone, and RemoteViews cannot mirror a layout by itself.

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
OVERDUE = "@color/notification_state_overdue"

PLATE_LIGHT = "@drawable/notification_card_plate_light"
HAIRLINE_LIGHT = "@drawable/notification_hairline_light"
CHIP_NEUTRAL_LIGHT = "@drawable/notification_chip_neutral_light"

FONT = "@font/vazirmatn_variable"

# The type scale, in sp. Nothing is set below 11: Persian letters are small for their size.
DATES = 12
STATE = 11
DAY_NAME = 11
DAY_NUMBER = 14
TASK_TITLE = 15
SECOND_TASK = 14
DIGEST = 13
META = 12

# "When" sits at the end of the row, like the value of a settings row: as wide as its words, up to
# this bound, which keeps one long word from pushing the title out.
TASK_META_MAX = 104
STATE_MAX = 112

SIDE = 12            # padding of the card
MARK = 18            # the tick and the tiles of the digest share one column
GAP = 10             # between that column and the words
TILE = 44            # the calendar tile of the classic look
NUMERAL = 38         # height of the large day of the editorial look; it is as wide as its digits
DAY_MARK = 28        # the disc behind a day number; DAY_MARK_DP in NotificationCardArtwork.kt
DOT = 4
ROW = 30             # a task row, which is also how tall its tick is to the finger
DAYS = 7             # NotificationDays.COUNT

# The banner's band. An ImageView reports the height of its bitmap when it is measured, so
# ``BAND_CAP_HEIGHT_DP`` in NotificationCardArtwork.kt must be exactly this.
BAND_HEIGHT = 54

# The rows of the digest: id stem, mark. The mark is a white glyph on a tile of its own colour.
DIGEST_ROWS = (
    ("occasions", "ic_notification_occasion_star"),
    ("payment", "ic_notification_payment"),
    ("habits", "ic_notification_habit"),
)

# Texts that carry something the user wrote, or a holiday's name, in a language of their own.
MIXED = {
    "notification_task_title", "notification_task_second_title", "notification_task_meta",
    "notification_task_second_meta", "notification_occasions_text", "notification_payment_text",
}


@dataclass(frozen=True)
class Look:
    key: str
    comment: str
    title_sp: int
    badge: bool = False
    chip_pill: bool = False
    numeral: bool = False
    header_divider: bool = False
    band: bool = False


LOOKS = {
    "classic": Look(
        key="classic", badge=True, chip_pill=True, title_sp=16,
        comment="Classic: a calendar tile leads the header and the state is a tonal pill.",
    ),
    "minimal": Look(
        key="minimal", title_sp=17,
        comment="Minimal: text only, with a dot and a word for the state.",
    ),
    "editorial": Look(
        key="editorial", numeral=True, header_divider=True, title_sp=17,
        comment="Editorial: the day as one large number, closed by a hairline.",
    ),
    "banner": Look(
        key="banner", band=True, title_sp=16,
        comment="Banner: a band in the theme accent carries the date and the state.",
    ),
}

DIRECTION = "rtl"

# --- elements ------------------------------------------------------------------------------


def _indent(block: str, spaces: int) -> str:
    return "\n".join(" " * spaces + line if line else line for line in block.splitlines())


def _element(tag: str, attributes: list[tuple[str, object | None]], children: list[str] | None = None) -> str:
    lines = [f"<{tag}"]
    for name, value in attributes:
        if value is None:
            continue
        prefix = "" if ":" in name else "android:"
        lines.append(f'    {prefix}{name}="{value}"')
    if not children:
        lines[-1] += " />"
        return "\n".join(lines)
    lines[-1] += ">"
    lines += [_indent(child, 4) for child in children]
    lines.append(f"</{tag}>")
    return "\n".join(lines)


def _dp(value: int | None) -> str | None:
    return None if value is None else f"{value}dp"


def _id(view_id: str | None) -> str | None:
    return None if view_id is None else f"@+id/{view_id}"


def text(view_id: str, *, size: int, color: str, bold: bool = False, max_lines: int = 1, width: str = "0dp",
         max_width: int | None = None, margin_start: int | None = None, margin_top: int | None = None,
         centered: bool = False, height: str = "wrap_content") -> str:
    """One text view. A width of ``0dp`` takes what its horizontal row has left."""
    return _element("TextView", [
        ("id", _id(view_id)),
        ("layout_width", width),
        ("layout_height", height),
        ("layout_weight", 1 if width == "0dp" else None),
        ("layout_marginStart", _dp(margin_start)),
        ("layout_marginTop", _dp(margin_top)),
        ("ellipsize", "end"),
        ("fontFamily", FONT),
        ("gravity", "center" if centered else None),
        ("includeFontPadding", "false"),
        ("maxLines", max_lines),
        ("maxWidth", _dp(max_width)),
        ("textAlignment", "center" if centered else "viewStart"),
        ("textColor", color),
        ("textDirection", "firstStrong" if view_id in MIXED else DIRECTION),
        ("textSize", f"{size}sp"),
        ("textStyle", "bold" if bold else None),
    ])


def image(view_id: str, *, width: str, height: str, src: str | None = None, scale: str = "fitXY",
          weight: int | None = None, margin_end: int | None = None, margin_top: int | None = None,
          padding_vertical: int | None = None, padding_end: int | None = None) -> str:
    return _element("ImageView", [
        ("id", _id(view_id)),
        ("layout_width", width),
        ("layout_height", height),
        ("layout_weight", weight),
        ("layout_marginEnd", _dp(margin_end)),
        ("layout_marginTop", _dp(margin_top)),
        ("contentDescription", "@null"),
        ("paddingTop", _dp(padding_vertical)),
        ("paddingEnd", _dp(padding_end)),
        ("paddingBottom", _dp(padding_vertical)),
        ("scaleType", scale),
        ("src", src),
    ])


def linear(children: list[str], *, vertical: bool, view_id: str | None = None, width: str = "match_parent",
           height: str = "wrap_content", gravity: str | None = None, margin_top: int | None = None,
           margin_start: int | None = None, padding: tuple[int, int, int] | None = None) -> str:
    """[padding] is (sides, top, bottom)."""
    sides, top, bottom = padding if padding else (None, None, None)
    return _element("LinearLayout", [
        ("id", _id(view_id)),
        ("layout_width", width),
        ("layout_height", height),
        ("layout_weight", 1 if width == "0dp" else None),
        ("layout_marginStart", _dp(margin_start)),
        ("layout_marginTop", _dp(margin_top)),
        ("baselineAligned", None if vertical else "false"),
        ("gravity", gravity),
        ("orientation", "vertical" if vertical else "horizontal"),
        ("paddingStart", _dp(sides)),
        ("paddingTop", _dp(top)),
        ("paddingEnd", _dp(sides)),
        ("paddingBottom", _dp(bottom)),
    ], children)


def frame(children: list[str], *, view_id: str | None = None, width: str = "match_parent",
          height: str = "wrap_content", margin_start: int | None = None) -> str:
    return _element("FrameLayout", [
        ("id", _id(view_id)),
        ("layout_width", width),
        ("layout_height", height),
        ("layout_marginStart", _dp(margin_start)),
    ], children)


# --- the header ----------------------------------------------------------------------------


def state(look: Look) -> str:
    """The state of the day at the end of the first row: a tonal pill, or a dot and a word.

    The pill's plate and the row on it are both ``match_parent`` because a ``wrap_content``
    ``FrameLayout`` measures such children again only when it has at least two of them; a plate that is
    alone stays 0x0 and is never drawn.
    """
    if look.chip_pill:
        row = linear([
            image("notification_state_icon", width="12dp", height="12dp", src="@drawable/ic_notification_warning",
                  margin_end=4),
            text("notification_state_label", size=STATE, color=OVERDUE, bold=True, width="wrap_content", max_width=STATE_MAX),
        ], vertical=False, gravity="center_vertical", padding=(8, 4, 4), height="match_parent")
        plate = image("notification_state_chip_plate", width="match_parent", height="match_parent", src=CHIP_NEUTRAL_LIGHT)
        return frame([plate, row], view_id="notification_state_container", width="wrap_content", margin_start=8)
    return linear([
        image("notification_state_icon", width="7dp", height="7dp", src="@drawable/ic_notification_state_dot",
              margin_end=5),
        text("notification_state_label", size=STATE, color=OVERDUE, bold=True, width="wrap_content", max_width=STATE_MAX),
    ], vertical=False, view_id="notification_state_container", width="wrap_content", gravity="center_vertical", margin_start=8)


def header(look: Look) -> str:
    """The date and the state in one row, and the other calendars under them.

    The other calendars have a line to themselves. They used to share one with the date, which cut
    them to "قمری ۹ ج…" on every phone, and were then dropped from the card.
    """
    words = linear([
        linear([text("notification_title", size=look.title_sp, color=TITLE, bold=True), state(look)],
               vertical=False, gravity="center_vertical"),
        text("notification_dates", size=DATES, color=MUTED, width="match_parent", margin_top=3),
    ], vertical=True, width="0dp")
    lead = []
    if look.badge:
        lead.append(image("notification_badge", width=f"{TILE}dp", height=f"{TILE}dp", margin_end=GAP))
    if look.numeral:
        lead.append(image("notification_numeral", width="wrap_content", height=f"{NUMERAL}dp", margin_end=GAP))
    if look.band:
        band = linear([
            image("notification_band_start", width="20dp", height="match_parent", scale="matrix"),
            image("notification_band_fill", width="0dp", height="match_parent", weight=1),
            image("notification_band_end", width="20dp", height="match_parent", scale="matrix"),
        ], vertical=False, height="match_parent")
        row = linear([words], vertical=False, view_id="notification_header", gravity="center_vertical",
                     height="match_parent", padding=(SIDE, 0, 0))
        return frame([band, row], height=f"{BAND_HEIGHT}dp")
    row = linear(lead + [words], vertical=False, view_id="notification_header", gravity="center_vertical")
    if not look.header_divider:
        return row
    line = image("notification_header_divider", width="match_parent", height="1dp", margin_top=6, src=HAIRLINE_LIGHT)
    return linear([row, line], vertical=True)


# --- the strip -----------------------------------------------------------------------------


def strip() -> str:
    """Seven days as seven equal columns: the name, the number on its disc, and a dot when it is busy."""
    cells = []
    for index in range(DAYS):
        stem = f"notification_day_{index}"
        cells.append(linear([
            text(f"{stem}_name", size=DAY_NAME, color=MUTED, width="match_parent", centered=True),
            frame([
                image(f"{stem}_mark", width="match_parent", height="match_parent"),
                text(f"{stem}_number", size=DAY_NUMBER, color=TITLE, bold=True, width="match_parent",
                     height="match_parent", centered=True),
            ], width=f"{DAY_MARK}dp", height=f"{DAY_MARK}dp"),
            image(f"{stem}_dot", width=f"{DOT}dp", height=f"{DOT}dp", margin_top=1),
        ], vertical=True, view_id=stem, width="0dp", gravity="center_horizontal"))
    return linear(cells, vertical=False, view_id="notification_days", margin_top=6)


# --- the rows ------------------------------------------------------------------------------


def meta(view_id: str, max_width: int) -> str:
    return text(view_id, size=META, color=MUTED, width="wrap_content", max_width=max_width, margin_start=GAP)


def task_row(stem: str, *, size: int, max_lines: int) -> str:
    """A tick, the title and when it is due. The tick is as tall as the row, so a finger finds it.

    The weight of the title is a span the builder adds: the same view says "nothing is due" in a quiet
    voice when there is no task, and a RemoteViews cannot change a text style afterwards.
    """
    around = (ROW - MARK) // 2
    return linear([
        image(f"{stem}_tick", width=f"{MARK + GAP}dp", height=f"{ROW}dp", padding_vertical=around, padding_end=GAP),
        text(f"{stem}_title", size=size, color=TITLE, max_lines=max_lines),
        meta(f"{stem}_meta", TASK_META_MAX),
    ], vertical=False, view_id=f"{stem}_row", gravity="center_vertical")


def tasks() -> str:
    return linear([
        task_row("notification_task", size=TASK_TITLE, max_lines=2),
        task_row("notification_task_second", size=SECOND_TASK, max_lines=1),
    ], vertical=True, view_id="notification_tasks_container", margin_top=2)


def digest() -> str:
    """The rest of the day; the builder shows two rows at most and hides the block when it is empty."""
    parts = [image("notification_digest_divider", width="match_parent", height="1dp", margin_top=2, src=HAIRLINE_LIGHT)]
    for index, (stem, mark) in enumerate(DIGEST_ROWS):
        parts.append(linear([
            image(f"notification_{stem}_icon", width=f"{MARK}dp", height=f"{MARK}dp", src=f"@drawable/{mark}", margin_end=GAP),
            text(f"notification_{stem}_text", size=DIGEST, color=TITLE),
            meta(f"notification_{stem}_meta", TASK_META_MAX),
        ], vertical=False, view_id=f"notification_{stem}_row", gravity="center_vertical", margin_top=5))
    return linear(parts, vertical=True, view_id="notification_digest_container")


def progress() -> str:
    """The line between the strip and the tasks fills up as the day's tasks are done."""
    return image("notification_progress", width="match_parent", height="3dp", margin_top=6, src=HAIRLINE_LIGHT)


def card(look: Look) -> str:
    body = [strip(), progress(), tasks(), digest()]
    if look.band:
        content = linear([header(look), linear(body, vertical=True, padding=(SIDE, 0, 10))], vertical=True)
    else:
        content = linear([header(look)] + body, vertical=True, padding=(SIDE, 10, 10))
    plate = image("notification_card_plate", width="match_parent", height="match_parent", src=PLATE_LIGHT)
    root = _element("FrameLayout", [
        ("xmlns:android", "http://schemas.android.com/apk/res/android"),
        ("id", "@+id/notification_root"),
        ("layout_width", "match_parent"),
        ("layout_height", "wrap_content"),
        ("layoutDirection", DIRECTION),
    ], [plate, content])
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- {look.comment}\n"
        "     Generated by scripts/generate_notification_layouts.py; edit the table there. -->\n"
        f"{root}\n"
    )


def build() -> dict[str, str]:
    global DIRECTION
    files: dict[str, str] = {}
    for look in LOOKS.values():
        for direction in ("rtl", "ltr"):
            DIRECTION = direction
            files[f"notification_{look.key}_{direction}.xml"] = card(look)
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
    unknown = sorted(path.name for path in LAYOUT_DIR.glob("notification_*.xml") if path.name not in files)
    if args.check and (stale or unknown):
        print("These layouts are out of date: " + ", ".join(sorted(stale) + unknown))
        return 1
    print(f"{len(files)} notification layouts " + ("are current." if args.check else "written."))
    return 0


if __name__ == "__main__":
    sys.exit(main())
