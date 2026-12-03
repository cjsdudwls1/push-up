#!/usr/bin/env python3
"""The launcher icon as pixel art: a rival in a sweatband, one brow up, grinning at you.

By the owner's request (2026-12-03): the app is now 너 푸시업 잘해?, a pushup ranking, and the icon
should feel like a competitor sneering at you. A manga burst of reds behind a round face.

Writes the adaptive icon's three layers (app/src/main/res/drawable/ic_launcher_{background,foreground,
monochrome}.xml) and the Play listing's docs/store-assets/icon-512.png from one grid, so they cannot
drift apart. One icon pixel is one dp of the adaptive icon's 108. The store icon is the middle 64 dp
at eight pixels each; everything that matters sits inside the 66 dp safe zone, and the script says
how far out it reaches.

Usage: python3 tools/pixel_icon.py [--preview DIR]
"""
from __future__ import annotations

import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from PIL import Image, ImageDraw  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parent.parent
G = 108  # icon pixels across the adaptive icon: one a dp
CROP = 64  # the store icon is the middle 64 of them, eight pixels each
SAFE = 33.0

from PIL import ImageDraw as _D  # noqa: E402

BG_DARK = (0x1A, 0x06, 0x10)
RAY_A = (0xFF, 0x3D, 0x3D)
RAY_B = (0xC8, 0x14, 0x3C)
OUT = (0x1E, 0x10, 0x0C)
SKIN = (0xFF, 0xC8, 0x3D)
SKIN_SHADE = (0xE8, 0x9A, 0x1E)
SKIN_LIGHT = (0xFF, 0xE8, 0x8A)
WHITE = (0xFF, 0xFF, 0xFF)
PUPIL = (0x1E, 0x10, 0x0C)
LID = (0xE8, 0x9A, 0x1E)
BAND = (0x20, 0x8C, 0xFF)
BAND_DARK = (0x14, 0x5C, 0xC8)
MOUTH = (0x5A, 0x14, 0x14)
TOOTH = (0xFF, 0xFF, 0xFF)


def grid():
    return [[None] * G for _ in range(G)]


def to_grid(img: Image.Image):
    g = grid()
    for y in range(G):
        for x in range(G):
            r, gg, b, a = img.getpixel((x, y))
            if a:
                g[y][x] = (r, gg, b)
    return g


def burst_background():
    """A manga burst: rays out from behind the face, two reds, on a dark ground at the corners."""
    img = Image.new("RGBA", (G, G), BG_DARK + (255,))
    d = _D.Draw(img)
    cx, cy = 54, 56
    rays = 16
    for i in range(rays):
        a0 = 2 * math.pi * i / rays
        a1 = a0 + 2 * math.pi / rays
        pts = [(cx, cy), (cx + 120 * math.cos(a0), cy + 120 * math.sin(a0)), (cx + 120 * math.cos(a1), cy + 120 * math.sin(a1))]
        d.polygon(pts, fill=(RAY_A if i % 2 == 0 else RAY_B) + (255,))
    return to_grid(img)


def smirk_face():
    """The rival: a sweatband, one brow up, eyes half shut and looking sideways, a lopsided grin.
    "너 푸시업 잘해?" said with a face."""
    img = Image.new("RGBA", (G, G), (0, 0, 0, 0))
    d = _D.Draw(img)
    cx, cy, r = 54, 57, 27
    d.ellipse([cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2], fill=OUT + (255,))
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=SKIN + (255,))
    # Shade on the lower right, light on the upper left.
    d.chord([cx - r, cy - r, cx + r, cy + r], 10, 110, fill=SKIN_SHADE + (255,))
    d.ellipse([cx - r + 4, cy - r + 4, cx + r - 6, cy + r - 4], fill=SKIN + (255,))
    d.ellipse([cx - 19, cy - 21, cx - 11, cy - 15], fill=SKIN_LIGHT + (255,))
    # The sweatband across the forehead, its knot's tails off the right side.
    d.rectangle([cx - r + 1, cy - 17, cx + r - 1, cy - 11], fill=BAND + (255,))
    d.rectangle([cx - r + 1, cy - 12, cx + r - 1, cy - 11], fill=BAND_DARK + (255,))
    # Trim the band to the head again.
    mask = Image.new("L", (G, G), 0)
    _D.Draw(mask).ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    band = img.copy()
    img = Image.new("RGBA", (G, G), (0, 0, 0, 0))
    d = _D.Draw(img)
    d.ellipse([cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2], fill=OUT + (255,))
    img.paste(band, (0, 0), mask)
    d = _D.Draw(img)
    d.polygon([(cx + r - 2, cy - 16), (cx + r + 5, cy - 19), (cx + r + 4, cy - 13)], fill=BAND + (255,))
    d.polygon([(cx + r - 2, cy - 13), (cx + r + 5, cy - 9), (cx + r + 1, cy - 6)], fill=BAND_DARK + (255,))
    # Eyes: white, the pupils pushed right, the top half under a heavy lid.
    for ex in (cx - 11, cx + 10):
        d.ellipse([ex - 7, cy - 6, ex + 7, cy + 4], fill=OUT + (255,))
        d.ellipse([ex - 6, cy - 5, ex + 6, cy + 3], fill=WHITE + (255,))
        d.rectangle([ex + 1, cy - 2, ex + 5, cy + 2], fill=PUPIL + (255,))
        d.rectangle([ex - 7, cy - 7, ex + 7, cy - 2], fill=LID + (255,))
        d.line([ex - 7, cy - 2, ex + 7, cy - 2], fill=OUT + (255,), width=1)
    # Brows: the left one flat and low, the right one raised in an arch.
    d.line([cx - 18, cy - 9, cx - 5, cy - 8], fill=OUT + (255,), width=2)
    d.line([cx + 3, cy - 9, cx + 9, cy - 13], fill=OUT + (255,), width=2)
    d.line([cx + 9, cy - 13, cx + 17, cy - 11], fill=OUT + (255,), width=2)
    # The grin: up on the right, a flash of teeth, a dimple at the corner.
    d.polygon([(cx - 12, cy + 13), (cx + 4, cy + 15), (cx + 16, cy + 8), (cx + 13, cy + 16), (cx + 2, cy + 19), (cx - 9, cy + 16)],
              fill=OUT + (255,))
    d.polygon([(cx - 9, cy + 14), (cx + 4, cy + 16), (cx + 13, cy + 11), (cx + 11, cy + 15), (cx + 2, cy + 18), (cx - 7, cy + 16)],
              fill=MOUTH + (255,))
    d.polygon([(cx - 7, cy + 14), (cx + 4, cy + 16), (cx + 12, cy + 12), (cx + 11, cy + 14), (cx + 3, cy + 16), (cx - 6, cy + 15)],
              fill=TOOTH + (255,))
    d.line([cx + 16, cy + 7, cx + 18, cy + 5], fill=OUT + (255,), width=1)
    return to_grid(img)


def smirk():
    return burst_background(), smirk_face()


VARIANTS = {"smirk": smirk}
CHOSEN = "smirk"


def rect(g, x, y, w, h, c):
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            if 0 <= xx < G and 0 <= yy < G:
                g[yy][xx] = c


# ---------------------------------------------------------------- output

def hexc(c):
    return "#FF%02X%02X%02X" % c


def runs(g):
    """Each colour's horizontal runs, merged down into rectangles where they repeat row after row.
    Sorted throughout, so the same picture always writes the same XML (sets alone came out in a
    different order on every run, which churned the diff)."""
    by_color: dict[str, list[tuple[int, int, int, int]]] = {}
    open_rects: dict[tuple, list[int]] = {}
    for y in range(G + 1):
        row_runs = set()
        if y < G:
            x = 0
            while x < G:
                c = g[y][x]
                if c is None:
                    x += 1
                    continue
                s = x
                while x < G and g[y][x] == c:
                    x += 1
                row_runs.add((s, x, c))
        for key in sorted(open_rects):
            if key not in row_runs:
                s, e, c = key
                top = open_rects.pop(key)[0]
                by_color.setdefault(hexc(c) if isinstance(c, tuple) else c, []).append((s, top, e - s, y - top))
        for key in sorted(row_runs):
            if key not in open_rects:
                open_rects[key] = [y]
    return {c: sorted(r, key=lambda t: (t[1], t[0])) for c, r in sorted(by_color.items())}


def vector(g, comment, tint=None, mono=False):
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        f"<!-- {comment}",
        "     Generated by tools/pixel_icon.py; edit that, not this. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="108dp"',
        '    android:height="108dp"',
        '    android:viewportWidth="108"',
        '    android:viewportHeight="108"' + (f'\n    android:tint="{tint}">' if tint else ">"),
    ]
    for color, rects in runs(g).items():
        d = "".join(f"M{x},{y}h{w}v{h}h-{w}z" for x, y, w, h in rects)
        lines.append("    <path")
        lines.append(f'        android:pathData="{d}"')
        lines.append(f'        android:fillColor="{"#FFFFFFFF" if mono else color}" />')
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def flat(bg, fg) -> Image.Image:
    img = Image.new("RGB", (G, G))
    for y in range(G):
        for x in range(G):
            c = fg[y][x] if fg[y][x] is not None else bg[y][x]
            img.putpixel((x, y), c)
    return img


def store_icon(bg, fg) -> Image.Image:
    lo = (G - CROP) // 2
    return flat(bg, fg).crop((lo, lo, lo + CROP, lo + CROP)).resize((512, 512), Image.NEAREST)


def reach(fg):
    return max(math.hypot(x + 0.5 - 54, y + 0.5 - 54) for y in range(G) for x in range(G) if fg[y][x] is not None)


def preview(dir_: pathlib.Path):
    """Each variant as the store shows it, and as launchers' circle and squircle masks show it."""
    dir_.mkdir(parents=True, exist_ok=True)
    for name, make in VARIANTS.items():
        bg, fg = make()
        print(f"{name}: reaches {reach(fg):.1f} dp from the middle (safe zone {SAFE:g})")
        store = store_icon(bg, fg)
        store.save(dir_ / f"{name}-store.png")
        full = flat(bg, fg).resize((G * 4, G * 4), Image.NEAREST)
        lo = 18 * 4
        launcher = full.crop((lo, lo, lo + 72 * 4, lo + 72 * 4))
        for shape in ("circle", "squircle"):
            m = Image.new("L", launcher.size, 0)
            d = ImageDraw.Draw(m)
            if shape == "circle":
                d.ellipse([0, 0, launcher.width - 1, launcher.height - 1], fill=255)
            else:
                d.rounded_rectangle([0, 0, launcher.width - 1, launcher.height - 1], radius=launcher.width // 3, fill=255)
            out = Image.new("RGB", launcher.size, (0xF2, 0xF2, 0xF6))
            out.paste(launcher, (0, 0), m)
            out.save(dir_ / f"{name}-{shape}.png")


def main():
    if "--preview" in sys.argv:
        preview(pathlib.Path(sys.argv[sys.argv.index("--preview") + 1]))
    bg, fg = VARIANTS[CHOSEN]()
    print(f"{CHOSEN}: reaches {reach(fg):.1f} dp from the middle (safe zone {SAFE:g})")
    mono = [[("#FFFFFFFF" if c is not None and c not in (OUT, PUPIL, MOUTH) else None) for c in row] for row in fg]
    res = ROOT / "app/src/main/res/drawable"
    (res / "ic_launcher_background.xml").write_text(
        vector(bg, "A manga burst of two reds behind the face."),
        encoding="utf-8")
    (res / "ic_launcher_foreground.xml").write_text(
        vector(fg, "The rival in a sweatband, one brow up and grinning: 너 푸시업 잘해?"),
        encoding="utf-8")
    (res / "ic_launcher_monochrome.xml").write_text(
        vector(mono, "Themed icons: the face as one silhouette, the eyes and the grin cut out.",
               tint="#FFFFFFFF", mono=True),
        encoding="utf-8")
    out = ROOT / "docs/store-assets/icon-512.png"
    store_icon(bg, fg).save(out)
    print(f"wrote the three layers and {out.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
