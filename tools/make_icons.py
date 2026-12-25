#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Generates NextStop's five selectable launcher icons (all vector-style art drawn here with PIL).

Variants: classic (default), dark (mono), light (minimal), subway, bus.
Outputs:
  res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_<id>{,_round,_foreground}.png
  res/mipmap-{...}/ic_launcher_monochrome.png                 (shared themed-icon mask)
  res/mipmap-{...}/ic_launcher{,_round,_foreground}.png       (copies of classic)
  res/mipmap-anydpi-v26/ic_launcher_<id>{,_round}.xml         (adaptive icon XML)
  res/mipmap-anydpi-v26/ic_launcher{,_round}.xml              (copies of classic)
  res/drawable-nodpi/ic_icon_preview_<id>.png                 (in-app ICON card thumbnails)
  docs/icon.png                                               (512 px classic preview)
"""
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
S = 1024  # master canvas
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
LAYER = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
FG_SCALE = 0.90
PREVIEW_PX = 144
COLORS = 64

VARIANTS = [
    ("classic", "클래식 스탑", "#0E1014"),
    ("dark", "모노 다크", "#000000"),
    ("light", "미니멀 화이트", "#F5F6F8"),
    ("subway", "지하철 라인", "#16324F"),
    ("bus", "버스 · 시외", "#3A2A1A"),
]


def hex_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def rrect(d, box, r, fill):
    d.rounded_rectangle(box, radius=r, fill=fill)


def ring(d, cx, cy, r_out, w, color):
    d.ellipse((cx - r_out, cy - r_out, cx + r_out, cy + r_out), fill=color)
    ri = r_out - w
    return ri


def glyph_classic(img, fg, bg):
    d = ImageDraw.Draw(img)
    # vertical route line
    rrect(d, (392, 214, 474, 810), 41, fg)
    # two hollow stop rings + one solid current node
    for cy in (286, 738):
        d.ellipse((350, cy - 78, 506, cy + 78), fill=fg)
        d.ellipse((394, cy - 34, 462, cy + 34), fill=bg)
    d.ellipse((326, 512 - 132, 540, 512 + 132), fill=fg)
    d.ellipse((402, 512 - 56, 466, 512 + 56), fill=bg)
    # bold next-stop arrow to the right
    rrect(d, (566, 512 - 42, 770, 512 + 42), 42, fg)
    d.polygon([(720, 512 - 130), (880, 512), (720, 512 + 130)], fill=fg)


def glyph_minimal(img, fg, bg):
    d = ImageDraw.Draw(img)
    # thinner outline style: route line + 3 rings + slim arrow
    rrect(d, (412, 232, 462, 792), 25, fg)
    for cy in (296, 512, 728):
        d.ellipse((362, cy - 74, 512, cy + 74), fill=fg)
        d.ellipse((392, cy - 44, 482, cy + 44), fill=bg)
    rrect(d, (566, 512 - 28, 772, 512 + 28), 28, fg)
    d.polygon([(730, 512 - 92), (868, 512), (730, 512 + 92)], fill=fg)


def glyph_target(img, fg, bg):
    d = ImageDraw.Draw(img)
    # monochrome "stop target": three dots on a line, big bullseye in the middle
    for cy in (262, 762):
        d.ellipse((512 - 62, cy - 62, 512 + 62, cy + 62), fill=fg)
    rrect(d, (486, 262, 538, 762), 26, fg)
    d.ellipse((512 - 236, 512 - 236, 512 + 236, 512 + 236), fill=fg)
    d.ellipse((512 - 122, 512 - 122, 512 + 122, 512 + 122), fill=bg)
    d.ellipse((512 - 58, 512 - 58, 512 + 58, 512 + 58), fill=fg)


def glyph_subway(img, fg, bg):
    d = ImageDraw.Draw(img)
    # front-view train
    rrect(d, (286, 198, 738, 716), 112, fg)
    rrect(d, (348, 276, 478, 430), 28, bg)
    rrect(d, (546, 276, 676, 430), 28, bg)
    rrect(d, (348, 498, 478, 544), 23, bg)
    rrect(d, (546, 498, 676, 544), 23, bg)
    d.ellipse((366, 596, 430, 660), fill=bg)
    d.ellipse((594, 596, 658, 660), fill=bg)
    # rails
    d.line((348, 742, 250, 886), fill=fg, width=46)
    d.line((676, 742, 774, 886), fill=fg, width=46)
    for (x1, y1, x2, y2) in ((348, 742, 250, 886), (676, 742, 774, 886)):
        d.ellipse((x1 - 23, y1 - 23, x1 + 23, y1 + 23), fill=fg)
        d.ellipse((x2 - 23, y2 - 23, x2 + 23, y2 + 23), fill=fg)
    # small track cross-tie
    rrect(d, (430, 800, 594, 846), 23, fg)


def glyph_bus(img, fg, bg):
    d = ImageDraw.Draw(img)
    # side-view bus body
    rrect(d, (176, 388, 800, 742), 92, fg)
    rrect(d, (244, 456, 442, 586), 22, bg)
    rrect(d, (478, 456, 732, 586), 22, bg)
    rrect(d, (244, 626, 376, 664), 19, bg)
    # wheels
    for cx in (338, 652):
        d.ellipse((cx - 76, 742 - 76, cx + 76, 742 + 76), fill=fg)
        d.ellipse((cx - 36, 742 - 36, cx + 36, 742 + 36), fill=bg)
    # stop sign pole + sign
    rrect(d, (842, 232, 886, 392), 16, fg)
    d.ellipse((864 - 86, 232 - 86, 864 + 86, 232 + 86), fill=fg)
    d.ellipse((864 - 36, 232 - 36, 864 + 36, 232 + 36), fill=bg)


GLYPHS = {
    "classic": glyph_classic,
    "dark": glyph_target,
    "light": glyph_minimal,
    "subway": glyph_subway,
    "bus": glyph_bus,
}


def render_master(vid, bg_hex):
    bg = hex_rgb(bg_hex)
    img = Image.new("RGB", (S, S), bg)
    fg = (255, 255, 255) if vid != "light" else (14, 16, 20)
    GLYPHS[vid](img, fg, bg)
    return img


def render_glyph_layer(vid, bg_hex, size):
    """Transparent layer with only the glyph (adaptive foreground)."""
    bg = hex_rgb(bg_hex)
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    fg = (255, 255, 255, 255) if vid != "light" else (14, 16, 20, 255)
    bg_rgba = bg + (255,)
    GLYPHS[vid](layer, fg, bg_rgba)
    inner = round(size * FG_SCALE)
    scaled = layer.resize((inner, inner), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    off = (size - inner) // 2
    canvas.paste(scaled, (off, off), scaled)
    return canvas


def circle_mask(im):
    size = im.size[0]
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    pad = max(1, size // 64)
    d.ellipse((pad, pad, size - pad - 1, size - pad - 1), fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def monochrome(im, size):
    """Themed-icon mask: glyph luminance becomes alpha (white)."""
    lum = im.convert("L")
    bg_lum = lum.getpixel((4, 4))
    glyph_is_bright = bg_lum < 128
    if glyph_is_bright:
        alpha = lum.point(lambda v: max(0, min(255, int((v - 60) * 255 / 120))))
    else:
        alpha = lum.point(lambda v: max(0, min(255, int((bg_lum - v) * 255 / 120))))
    inner = round(size * FG_SCALE)
    white = Image.new("RGBA", (S, S), (255, 255, 255, 255))
    white.putalpha(alpha)
    scaled = white.resize((inner, inner), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    off = (size - inner) // 2
    canvas.paste(scaled, (off, off), scaled)
    return canvas


def quantize(im):
    alpha = im.getchannel("A") if im.mode == "RGBA" else None
    rgb = im.convert("RGB").quantize(colors=COLORS, method=Image.MEDIANCUT, dither=Image.NONE).convert("RGB")
    out = rgb.convert("RGBA")
    if alpha is not None:
        out.putalpha(alpha)
    return out


ADAPTIVE_XML = """<?xml version="1.0" encoding="utf-8"?>
<!-- SPDX-License-Identifier: GPL-3.0-only -->
<!-- {label} ({id}) adaptive launcher icon; generated by tools/make_icons.py. -->
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
  <background android:drawable="@color/icon_bg_{id}"/>
  <foreground android:drawable="@mipmap/ic_launcher_{id}_foreground"/>
  <monochrome android:drawable="@mipmap/ic_launcher_monochrome"/>
</adaptive-icon>
"""


def main():
    previews = ROOT / "res" / "drawable-nodpi"
    previews.mkdir(parents=True, exist_ok=True)
    anydpi = ROOT / "res" / "mipmap-anydpi-v26"
    anydpi.mkdir(parents=True, exist_ok=True)

    masters = {}
    for vid, label, bg_hex in VARIANTS:
        master = render_master(vid, bg_hex)
        masters[vid] = master
        # previews
        quantize(master.resize((PREVIEW_PX, PREVIEW_PX), Image.LANCZOS)).save(
            previews / f"ic_icon_preview_{vid}.png", optimize=True)
        # adaptive XML (normal + round)
        (anydpi / f"ic_launcher_{vid}.xml").write_text(
            ADAPTIVE_XML.format(label=label, id=vid), encoding="utf-8")
        (anydpi / f"ic_launcher_{vid}_round.xml").write_text(
            ADAPTIVE_XML.format(label=label, id=vid), encoding="utf-8")
        for dpi, px in LEGACY.items():
            folder = ROOT / "res" / f"mipmap-{dpi}"
            folder.mkdir(parents=True, exist_ok=True)
            square = master.resize((px, px), Image.LANCZOS).convert("RGBA")
            quantize(square).save(folder / f"ic_launcher_{vid}.png", optimize=True)
            quantize(circle_mask(square)).save(folder / f"ic_launcher_{vid}_round.png", optimize=True)
        for dpi, px in LAYER.items():
            folder = ROOT / "res" / f"mipmap-{dpi}"
            render_glyph_layer(vid, bg_hex, px).save(
                folder / f"ic_launcher_{vid}_foreground.png", optimize=True)

    # classic aliases (ic_launcher*), used by <application android:icon> and default manifest
    for dpi in LEGACY:
        folder = ROOT / "res" / f"mipmap-{dpi}"
        for suffix in ("", "_round"):
            src = folder / f"ic_launcher_classic{suffix}.png"
            (folder / f"ic_launcher{suffix}.png").write_bytes(src.read_bytes())
    for dpi, px in LAYER.items():
        folder = ROOT / "res" / f"mipmap-{dpi}"
        (folder / "ic_launcher_foreground.png").write_bytes(
            (folder / "ic_launcher_classic_foreground.png").read_bytes())
        monochrome(masters["classic"], px).save(folder / "ic_launcher_monochrome.png", optimize=True)
    (anydpi / "ic_launcher.xml").write_bytes((anydpi / "ic_launcher_classic.xml").read_bytes())
    (anydpi / "ic_launcher_round.xml").write_bytes((anydpi / "ic_launcher_classic_round.xml").read_bytes())

    docs = ROOT / "docs"
    docs.mkdir(exist_ok=True)
    masters["classic"].resize((512, 512), Image.LANCZOS).save(docs / "icon.png", optimize=True)
    print("NextStop icons written to", ROOT / "res")


if __name__ == "__main__":
    main()
