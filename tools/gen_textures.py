#!/usr/bin/env python3
"""Draws the mod's own Bedrock-style GUI sprites, pixel by pixel.

All artwork here is original (no Mojang files are used or traced). Run it after changing a
design; it writes PNGs (plus nine-slice .mcmeta files) into
src/shared/resources/assets/bedrockcreative/textures/gui/sprites/.

    python3 tools/gen_textures.py [--preview out.png]
"""
import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "shared", "resources", "assets", "bedrockcreative", "textures", "gui", "sprites")

# Soft, low-glare palette: neutral greys with a faint cool tint, no pure white or black.
OUTLINE = (34, 35, 38)
PANEL = (200, 201, 205)
PANEL_HI = (234, 235, 239)
PANEL_SH = (140, 141, 147)
INSET = (176, 177, 182)
INSET_SH = (118, 119, 125)
INSET_HI = (222, 223, 227)
BTN = (214, 215, 219)
BTN_HOVER = (226, 228, 233)
BTN_HI = (240, 241, 244)
BTN_EDGE = (92, 93, 98)
BTN_PRESSED = (184, 185, 190)
SLOT = (139, 140, 145)
SLOT_SH = (70, 71, 76)
SLOT_HI = (214, 215, 220)
GROUP = (150, 164, 186)
GROUP_HI = (196, 207, 224)
CHILD = (120, 136, 162)
ACCENT = (98, 152, 222)
TRASH = (176, 92, 92)
TRASH_SH = (110, 52, 54)
TRASH_HI = (214, 150, 150)
TRACK = (82, 83, 89)
HEADER = (184, 186, 192)


def img(w, h):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def px(im, x, y, c, a=255):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), (*c[:3], a))


def rect(im, x0, y0, x1, y1, c, a=255):
    """Fills [x0, x1) x [y0, y1)."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(im, x, y, c, a)


def rounded_frame(im, fill, hi, sh, hi_w=2, sh_w=2, outline=OUTLINE):
    """Chunky Bedrock panel: 1px outline with clipped corners, light top-left bevel, dark bottom-right bevel."""
    w, h = im.size
    rect(im, 1, 0, w - 1, h, outline)
    rect(im, 0, 1, w, h - 1, outline)
    rect(im, 1, 1, w - 1, h - 1, fill)
    rect(im, 1, 1, w - 1, 1 + hi_w, hi)
    rect(im, 1, 1, 1 + hi_w, h - 1, hi)
    rect(im, 1, h - 1 - sh_w, w - 1, h - 1, sh)
    rect(im, w - 1 - sh_w, 1, w - 1, h - 1, sh)
    # soften the two corners where light and shadow meet
    for i in range(min(hi_w, sh_w)):
        px(im, w - 2 - i, 1 + i, fill)
        px(im, 1 + i, h - 2 - i, fill)


def save(name, im, border=None, size=None):
    path = os.path.join(OUT, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)
    meta = path + ".mcmeta"
    if border is not None:
        w, h = size or im.size
        with open(meta, "w") as f:
            json.dump({"gui": {"scaling": {"type": "nine_slice", "width": w, "height": h, "border": border}}}, f, indent=2)
    elif os.path.exists(meta):
        os.remove(meta)
    SPRITES[name] = im


SPRITES = {}


def panel():
    im = img(16, 16)
    rounded_frame(im, PANEL, PANEL_HI, PANEL_SH)
    save("panel", im, border=4)


def header():
    # Title strip: slightly darker than the panel, with an engraved line underneath.
    im = img(16, 16)
    rect(im, 0, 0, 16, 13, HEADER)
    rect(im, 0, 0, 16, 1, (196, 198, 203))
    rect(im, 0, 13, 16, 14, PANEL_SH)
    rect(im, 0, 14, 16, 15, PANEL_HI)
    rect(im, 0, 15, 16, 16, PANEL)
    save("header", im, border=3)


def inset(name="inset", fill=INSET):
    im = img(16, 16)
    rect(im, 0, 0, 16, 16, INSET_SH)
    rect(im, 1, 1, 16, 16, INSET_HI)
    rect(im, 1, 1, 15, 15, fill)
    # gentle inner shadow under the top edge
    rect(im, 1, 1, 15, 2, tuple(max(0, v - 14) for v in fill))
    save(name, im, border=3)


def button(name, face, pressed=False):
    im = img(16, 16)
    w, h = im.size
    rect(im, 1, 0, w - 1, h, OUTLINE)
    rect(im, 0, 1, w, h - 1, OUTLINE)
    if pressed:
        rect(im, 1, 1, w - 1, h - 1, face)
        rect(im, 1, 1, w - 1, 2, tuple(max(0, v - 30) for v in face))
    else:
        rect(im, 1, 1, w - 1, h - 1, BTN_EDGE)          # thick lower lip
        rect(im, 1, 1, w - 1, h - 3, face)
        rect(im, 1, 1, w - 1, 2, BTN_HI)                 # top highlight
        rect(im, 1, 2, 2, h - 3, tuple(min(255, v + 10) for v in face))
    save(name, im, border=3)


def tab(name, face, hi):
    # Unselected tab: a button sitting slightly lower than the selected one.
    im = img(24, 24)
    w, h = im.size
    rect(im, 1, 0, w - 1, h, OUTLINE)
    rect(im, 0, 1, w, h - 1, OUTLINE)
    rect(im, 1, 1, w - 1, h - 1, BTN_EDGE)
    rect(im, 1, 1, w - 1, h - 3, face)
    rect(im, 1, 1, w - 1, 2, hi)
    rect(im, 1, 2, 2, h - 3, hi)
    save(name, im, border=4)


def tab_selected():
    # Selected tab: open at the bottom so it flows into the content box below.
    im = img(24, 24)
    w, h = im.size
    rect(im, 1, 0, w - 1, h, OUTLINE)
    rect(im, 0, 1, w, h, OUTLINE)
    rect(im, 1, 1, w - 1, h, INSET)
    rect(im, 1, 1, w - 1, 2, INSET_HI)
    rect(im, 1, 2, 2, h, INSET_HI)
    save("tab_selected", im, border=4)


def slot(name, fill, sh=SLOT_SH, hi=SLOT_HI):
    im = img(18, 18)
    rect(im, 0, 0, 18, 18, sh)
    rect(im, 1, 1, 18, 18, hi)
    rect(im, 1, 1, 17, 17, fill)
    px(im, 17, 0, fill)
    px(im, 0, 17, fill)
    save(name, im)


def slot_group():
    im = img(18, 18)
    rect(im, 0, 0, 18, 18, SLOT_SH)
    rect(im, 1, 1, 18, 18, SLOT_HI)
    rect(im, 1, 1, 17, 17, GROUP)
    # faint stacked-card hint in the top-right corner
    rect(im, 13, 2, 16, 3, GROUP_HI)
    rect(im, 15, 2, 16, 5, GROUP_HI)
    px(im, 17, 0, GROUP)
    px(im, 0, 17, GROUP)
    save("slot_group", im)


def slot_child():
    im = img(18, 18)
    rect(im, 0, 0, 18, 18, SLOT_SH)
    rect(im, 1, 1, 18, 18, SLOT_HI)
    rect(im, 1, 1, 17, 17, CHILD)
    rect(im, 2, 15, 16, 16, ACCENT)                       # accent underline
    px(im, 17, 0, CHILD)
    px(im, 0, 17, CHILD)
    save("slot_child", im)


def slot_trash():
    im = img(18, 18)
    rect(im, 0, 0, 18, 18, TRASH_SH)
    rect(im, 1, 1, 18, 18, TRASH_HI)
    rect(im, 1, 1, 17, 17, TRASH)
    px(im, 17, 0, TRASH)
    px(im, 0, 17, TRASH)
    save("slot_trash", im)


def slot_hover():
    # Overlay: soft white ring plus a light wash.
    im = img(18, 18)
    rect(im, 1, 1, 17, 17, (255, 255, 255), 70)
    for i in range(18):
        for (x, y) in ((i, 0), (i, 17), (0, i), (17, i)):
            px(im, x, y, (250, 250, 252), 235)
    for (x, y) in ((0, 0), (17, 0), (0, 17), (17, 17)):
        px(im, x, y, (250, 250, 252), 120)
    save("slot_hover", im)


def slot_selected():
    # Hotbar selection: a 22x22 rounded frame drawn around the 18x18 slot.
    im = img(22, 22)
    c = (246, 247, 250)
    rect(im, 1, 0, 21, 2, c)
    rect(im, 1, 20, 21, 22, c)
    rect(im, 0, 1, 2, 21, c)
    rect(im, 20, 1, 22, 21, c)
    for (x, y) in ((1, 1), (20, 1), (1, 20), (20, 20)):
        px(im, x, y, c)
    save("slot_selected", im)


def scroll_track():
    im = img(8, 16)
    rect(im, 0, 0, 8, 16, (60, 61, 66))
    rect(im, 1, 1, 8, 16, (120, 121, 127))
    rect(im, 1, 1, 7, 15, TRACK)
    save("scroll_track", im, border=2)


def scroll_thumb(name, face):
    im = img(8, 16)
    w, h = im.size
    rect(im, 1, 0, w - 1, h, OUTLINE)
    rect(im, 0, 1, w, h - 1, OUTLINE)
    rect(im, 1, 1, w - 1, h - 1, BTN_EDGE)
    rect(im, 1, 1, w - 1, h - 2, face)
    rect(im, 1, 1, w - 1, 2, BTN_HI)
    save(name, im, border=3)


def grip():
    # Three engraved lines drawn in the middle of the scrollbar thumb.
    im = img(4, 5)
    for y in (0, 2, 4):
        rect(im, 0, y, 4, y + 1, (120, 121, 127))
    save("grip", im)


def preview_frame():
    # Dark, slightly blue backdrop for the player preview with a soft top glow.
    im = img(16, 16)
    rect(im, 0, 0, 16, 16, (60, 61, 66))
    rect(im, 1, 1, 16, 16, (214, 215, 220))
    rect(im, 1, 1, 15, 15, (30, 33, 40))
    rect(im, 1, 1, 15, 2, (46, 50, 60))
    save("preview", im, border=2)


def badge(name, fill, glyph, glyph_color, edge=(72, 74, 80)):
    # Small 7x7 corner badge with clipped corners: readable but quiet.
    im = img(7, 7)
    rect(im, 1, 0, 6, 7, edge)
    rect(im, 0, 1, 7, 6, edge)
    rect(im, 1, 1, 6, 6, fill)
    rect(im, 2, 3, 5, 4, glyph_color)
    if glyph == "+":
        rect(im, 3, 2, 4, 5, glyph_color)
    save(name, im)


def field(name, edge):
    # Search field: dark, softly inset, rounded; the edge colour brightens when focused.
    im = img(16, 16)
    rect(im, 1, 0, 15, 16, edge)
    rect(im, 0, 1, 16, 15, edge)
    rect(im, 1, 1, 15, 15, (56, 58, 65))
    rect(im, 1, 1, 15, 2, (44, 46, 52))
    rect(im, 1, 14, 15, 15, (66, 68, 76))
    save(name, im, border=2)


def icon_close():
    im = img(9, 9)
    c = (64, 65, 70)
    soft = (64, 65, 70)
    for i in range(9):
        px(im, i, i, c)
        px(im, 8 - i, i, c)
        if i < 8:
            px(im, i + 1, i, soft, 110)
            px(im, 7 - i, i, soft, 110)
    save("icon_close", im)


def icon_search():
    # Magnifying glass: steel rim, pale-blue lens with a glint, warm wooden handle.
    rim, rim_dark, glass, glass_hi = (96, 102, 112), (56, 60, 68), (160, 206, 236), (236, 248, 255)
    handle, handle_dark = (150, 104, 62), (98, 64, 36)
    im = img(16, 16)
    ring = [(4, 1), (5, 1), (6, 1), (7, 1), (3, 2), (8, 2), (2, 3), (9, 3), (1, 4), (10, 4), (1, 5), (10, 5),
            (1, 6), (10, 6), (1, 7), (10, 7), (2, 8), (9, 8), (3, 9), (8, 9), (4, 10), (5, 10), (6, 10), (7, 10)]
    for x, y in ring:
        px(im, x, y, rim)
    for y in range(2, 10):
        for x in range(2, 10):
            if im.getpixel((x, y))[3] == 0 and (x - 5.5) ** 2 + (y - 5.5) ** 2 < 16:
                px(im, x, y, glass)
    for x, y in [(4, 3), (5, 3), (3, 4), (3, 5)]:
        px(im, x, y, glass_hi)
    for x, y in [(8, 9), (9, 8), (9, 9)]:
        px(im, x, y, rim_dark)
    for i in range(4):
        px(im, 10 + i, 10 + i, handle)
        px(im, 11 + i, 10 + i, handle)
        px(im, 10 + i, 11 + i, handle_dark)
    px(im, 14, 14, handle_dark)
    save("icon_search", im)


def icon_trash():
    # Rounded bin: lid with a handle, ribbed body, soft shading. Light so it reads on the red slot.
    light, mid, dark = (238, 238, 242), (206, 207, 214), (150, 151, 160)
    im = img(16, 16)
    rect(im, 6, 1, 10, 2, mid)                 # handle
    rect(im, 3, 2, 13, 4, light)               # lid
    rect(im, 3, 3, 13, 4, mid)
    rect(im, 4, 5, 12, 15, light)              # body
    rect(im, 11, 5, 12, 15, mid)
    rect(im, 4, 14, 12, 15, mid)
    px(im, 4, 14, (0, 0, 0), 0)
    px(im, 11, 14, (0, 0, 0), 0)
    for x in (6, 8, 10):                       # ribs
        rect(im, x, 6, x + 1, 13, dark)
    save("icon_trash", im)


def main():
    for f in [panel, header, inset, tab_selected, slot_group, slot_child, slot_trash, slot_hover,
              slot_selected, scroll_track, grip, preview_frame, icon_close, icon_search, icon_trash]:
        f()
    button("button", BTN)
    button("button_hover", BTN_HOVER)
    button("button_pressed", BTN_PRESSED, pressed=True)
    tab("tab", BTN, BTN_HI)
    tab("tab_hover", BTN_HOVER, BTN_HI)
    slot("slot", SLOT)
    scroll_thumb("scroll_thumb", BTN)
    scroll_thumb("scroll_thumb_hover", BTN_HOVER)
    badge("badge_plus", (224, 226, 231), "+", (70, 72, 78))
    badge("badge_minus", (104, 168, 92), "-", (240, 248, 238), edge=(52, 96, 46))
    field("field", (40, 41, 46))
    field("field_focused", (178, 196, 226))

    if "--preview" in sys.argv:
        out = sys.argv[sys.argv.index("--preview") + 1]
        scale, pad = 8, 8
        names = sorted(SPRITES)
        cols = 6
        cell = 26 * scale + pad
        sheet = Image.new("RGBA", (cols * cell + pad, ((len(names) + cols - 1) // cols) * cell + pad), (90, 92, 98, 255))
        for i, n in enumerate(names):
            im = SPRITES[n].resize((SPRITES[n].width * scale, SPRITES[n].height * scale), Image.NEAREST)
            sheet.alpha_composite(im, (pad + (i % cols) * cell, pad + (i // cols) * cell))
        sheet.save(out)
    print("wrote", len(SPRITES), "sprites to", OUT)


if __name__ == "__main__":
    main()
