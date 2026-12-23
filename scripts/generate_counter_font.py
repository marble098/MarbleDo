#!/usr/bin/env python3
"""Cuts the counter digits of the app out of the Estedad variable font.

The countdowns, the home screen widget and the notification write their big numbers in Estedad: its
Persian zero is a ring instead of a dot, so "۲۰" cannot be read as "۲", and its Latin digits belong to
the same family. The full font is 250 KB and its digits have different widths, which makes a running
clock shiver. This script keeps the digits and the few marks around them, gives every digit of one
script the same width and lifts the colon to the middle of the digits.

    pip install fonttools
    python3 scripts/generate_counter_font.py "path/to/Estedad[wght].ttf"

The source is https://github.com/aminabedi68/Estedad (SIL OFL 1.1, no reserved font name).
"""

from __future__ import annotations

import sys
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

OUT = Path(__file__).resolve().parents[1] / "core/designsystem/src/main/res/font"
WEIGHTS = {"counter_light": 300, "counter_medium": 560, "counter_bold": 760}
SCRIPTS = (range(0x06F0, 0x06FA), range(0x0660, 0x066A), range(0x30, 0x3A))
MARKS = " :.,/%+-\u2212\u00b7\u066a\u066b"


def tabular(font: TTFont) -> None:
    """One advance per script, with the ink of each digit in the middle of it."""
    cmap, glyf, hmtx = font.getBestCmap(), font["glyf"], font["hmtx"]
    done: set[str] = set()
    for script in SCRIPTS:
        names = [cmap[c] for c in script if c in cmap]
        inks = {n: glyf[n].xMax - glyf[n].xMin for n in names}
        cell = round(max(inks.values()) + 0.066 * font["head"].unitsPerEm)
        for name in names:
            if name in done:
                continue
            done.add(name)
            left = round((cell - inks[name]) / 2)
            shift(glyf, name, left - glyf[name].xMin, 0)
            hmtx[name] = (cell, left)


def shift(glyf, name: str, dx: int, dy: int) -> None:
    glyph = glyf[name]
    if glyph.isComposite():
        for part in glyph.components:
            part.x, part.y = part.x + dx, part.y + dy
    else:
        glyph.coordinates.translate((dx, dy))
    glyph.recalcBounds(glyf)


def raise_colon(font: TTFont) -> None:
    glyf, cmap = font["glyf"], font.getBestCmap()
    top = glyf[cmap[0x30]].yMax
    colon = glyf[cmap[ord(":")]]
    shift(glyf, cmap[ord(":")], 0, round(top / 2 - (colon.yMax + colon.yMin) / 2))


def main(source: str) -> None:
    for name, weight in WEIGHTS.items():
        font = instancer.instantiateVariableFont(TTFont(source), {"wght": weight})
        options = subset.Options(layout_features=[], name_IDs=[0, 1, 2, 3, 4, 5, 6, 13, 14], notdef_outline=True, hinting=False)
        cutter = subset.Subsetter(options)
        cutter.populate(unicodes=[c for s in SCRIPTS for c in s] + [ord(c) for c in MARKS])
        cutter.subset(font)
        tabular(font)
        raise_colon(font)
        for record in font["name"].names:
            if record.nameID in (1, 4):
                record.string = f"Estedad Counter {weight}"
            elif record.nameID == 6:
                record.string = f"EstedadCounter-{weight}"
        font["hhea"].advanceWidthMax = max(width for width, _ in font["hmtx"].metrics.values())
        path = OUT / f"{name}.ttf"
        # A fixed timestamp keeps the output the same on every run.
        font["head"].modified = font["head"].created
        font.recalcTimestamp = False
        font.save(path)
        print(path.name, path.stat().st_size, "bytes")


if __name__ == "__main__":
    main(sys.argv[1])
