#!/usr/bin/env python3
"""Renders the default "violet glass" wallpaper of Glass Launcher.

The scene is described in the coordinates of the reference screenshot
(841 x 1870) and rendered at OUT_W x OUT_H. Only numpy and Pillow are needed:

    python3 tools/wallpaper/generate_wallpaper.py [output.webp] [width]
"""
import sys

import numpy as np
from PIL import Image

REF_W, REF_H = 841.0, 1870.0
OUT = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/res/drawable-nodpi/wallpaper_default.webp"
OUT_W = int(sys.argv[2]) if len(sys.argv) > 2 else 1080
OUT_H = int(round(OUT_W * REF_H / REF_W))
S = OUT_W / REF_W  # output pixels per reference pixel

rng = np.random.default_rng(7)
xs = (np.arange(OUT_W, dtype=np.float32) + 0.5) / S  # reference px
ys = (np.arange(OUT_H, dtype=np.float32) + 0.5) / S
X, Y = np.meshgrid(xs, ys)


def hexc(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4)], dtype=np.float32)


def catmull(points, t):
    """Evaluates a Catmull-Rom spline through `points` (list of (a, b)) at parameter
    values t in [0, len-1]. Returns b(a) sampled along the curve."""
    p = np.array(points, dtype=np.float64)
    p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    i = np.clip(np.floor(t).astype(int), 0, len(points) - 2)
    u = t - i
    p0, p1, p2, p3 = p[i], p[i + 1], p[i + 2], p[i + 3]
    u = u[:, None]
    return 0.5 * ((2 * p1) + (-p0 + p2) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u ** 2 +
                  (-p0 + 3 * p1 - 3 * p2 + p3) * u ** 3)


def curve_function(points, grid):
    """Turns control points (a, b) with increasing a into b = f(a) sampled on grid."""
    t = np.linspace(0, len(points) - 1, 4000)
    c = catmull(points, t)
    order = np.argsort(c[:, 0])
    f = np.interp(grid, c[order, 0], c[order, 1])
    df = np.gradient(f, grid)
    return f.astype(np.float32), df.astype(np.float32)


def signed_distance(points, horizontal=True):
    """Signed perpendicular distance (reference px) to a curve y=f(x) (horizontal)
    or x=g(y) (vertical). Positive below / to the right."""
    if horizontal:
        f, df = curve_function(points, xs)
        return (Y - f[None, :]) / np.sqrt(1 + df[None, :] ** 2)
    g, dg = curve_function(points, ys)
    return (X - g[:, None]) / np.sqrt(1 + dg[:, None] ** 2)


def along(points, horizontal=True):
    """Position along the curve, 0..1 (by its main axis)."""
    a0, a1 = points[0][0], points[-1][0]
    v = X if horizontal else Y
    return np.clip((v - a0) / (a1 - a0), 0, 1)


def smoothstep(e0, e1, v):
    t = np.clip((v - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


img = np.zeros((OUT_H, OUT_W, 3), dtype=np.float32)

# ---------------------------------------------------------------- background
top, mid, bot = hexc("#07040d"), hexc("#0c0717"), hexc("#090511")
ty = (Y / REF_H)[..., None]
img += np.where(ty < 0.5, top + (mid - top) * (ty / 0.5), mid + (bot - mid) * ((ty - 0.5) / 0.5))


def glow(cx, cy, rx, ry, color, strength):
    d2 = ((X - cx) / rx) ** 2 + ((Y - cy) / ry) ** 2
    img[...] += hexc(color) * (strength * np.exp(-d2))[..., None]


glow(841, 560, 300, 230, "#5b21b6", 0.55)    # right, behind weather / media
glow(0, 780, 170, 330, "#4c1d95", 0.40)      # left edge, middle
glow(470, 1010, 260, 110, "#4c1d95", 0.15)   # behind the search bar
glow(841, 1250, 300, 230, "#6d28d9", 0.32)   # right, lower
glow(760, 640, 170, 120, "#7c3aed", 0.55)    # glossy lobe behind the media card
glow(0, 1730, 150, 120, "#5b21b6", 0.55)     # behind the left end of the dock
glow(841, 1760, 170, 110, "#5b21b6", 0.50)   # behind the right end of the dock
glow(180, 120, 330, 260, "#1e0b3d", 0.30)    # top-left haze
glow(700, 40, 260, 160, "#1a0a35", 0.30)     # top-right haze

# ------------------------------------------------------------------- helpers


def ribbon(points, width, color, hi_color, strength=1.0, horizontal=True, lit=-1,
           spec=0.45, spec_pos=0.55, spec_w=0.22, rim=0.45, glow_r=40.0, glow_s=0.35,
           fade=(0.0, 0.15, 0.85, 1.0), body=0.6):
    """A glossy glass/silk band. `lit` picks the bright edge (-1: above/left)."""
    d = signed_distance(points, horizontal)
    s = d / width * (-lit)  # s = 1 at the lit edge
    a = along(points, horizontal)
    fade_w = smoothstep(fade[0], fade[1], a) * (1 - smoothstep(fade[2], fade[3], a))
    inside = np.clip(1 - s * s, 0, 1)
    body_i = body * inside ** 0.6 * (0.3 + 0.7 * smoothstep(-1.0, 1.0, s))
    spec_i = spec * np.exp(-((s - spec_pos) / spec_w) ** 2) * (np.abs(s) < 1.0)
    edge_d = (np.abs(d) - width) * S  # output px from the rims
    lit_side = (s > 0)
    rim_i = rim * (np.exp(-(edge_d / 1.4) ** 2) + 0.35 * np.exp(-(edge_d / 8.0) ** 2)) * np.where(lit_side, 1.0, 0.35)
    outside = np.clip(np.abs(d) - width, 0, None)
    glow_i = glow_s * np.exp(-outside / glow_r) * (np.abs(s) >= 1) * np.where(lit_side, 1.0, 0.6)
    col = hexc(color)
    hi = hexc(hi_color)
    w = (fade_w * strength)[..., None]
    img[...] += w * (col * (body_i + glow_i)[..., None] + hi * (spec_i + rim_i)[..., None])


def edge_line(points, color, strength=0.5, horizontal=True, width_px=1.2,
              sheet=0.05, sheet_side=1, sheet_r=90.0, fade=(0.0, 0.1, 0.9, 1.0)):
    """A thin luminous edge of a glass sheet, with a faint sheet on one side."""
    d = signed_distance(points, horizontal)
    a = along(points, horizontal)
    fade_w = smoothstep(fade[0], fade[1], a) * (1 - smoothstep(fade[2], fade[3], a))
    dp = d * S
    line = strength * (np.exp(-(dp / width_px) ** 2) + 0.25 * np.exp(-(dp / 10.0) ** 2))
    side = np.clip(d * sheet_side, 0, None)
    sheet_i = sheet * np.exp(-side / sheet_r) * (d * sheet_side > 0)
    img[...] += fade_w[..., None] * hexc(color) * (line + sheet_i)[..., None]


# -------------------------------------------------------------- glass sheets
# Top-left sheet edge, curving from the left border up to the top.
edge_line([(-20, 640), (22, 450), (90, 250), (200, 100), (330, -20)], "#7c3aed", 0.30,
          horizontal=False, sheet=0.05, sheet_side=1, sheet_r=140)
# Top-right sheet edge.
edge_line([(500, -10), (630, 50), (740, 150), (860, 300)], "#6d28d9", 0.28, sheet=0.05, sheet_side=-1,
          sheet_r=120)
# Sheet edge under the widgets.
edge_line([(-10, 1010), (200, 945), (430, 915), (650, 940), (860, 1015)], "#6d28d9", 0.22,
          sheet=0.05, sheet_side=1, sheet_r=120)

# ------------------------------------------------------------------ ribbons
# Swoosh behind the weather / media cards (top right).
ribbon([(540, 720), (640, 672), (740, 618), (860, 585)], 68, "#6d28d9", "#d8b4fe", 1.1,
       lit=-1, rim=0.65, spec=0.4, spec_pos=0.75, spec_w=0.2, glow_r=60, glow_s=0.45,
       fade=(0.0, 0.25, 0.98, 1.0), body=0.9)
# Curved sheet edge rising from the clock card's bottom right between the cards.
# (vertical curves take (y, x) points)
edge_line([(260, 470), (360, 466), (440, 458), (500, 440), (538, 400), (566, 330)], "#a855f7", 0.55,
          horizontal=False, sheet=0.10, sheet_side=1, sheet_r=60, fade=(0.0, 0.3, 0.92, 1.0))
edge_line([(370, 806), (450, 800), (530, 790)], "#9333ea", 0.45, horizontal=False, sheet=0.08, sheet_side=-1,
          sheet_r=50, fade=(0.0, 0.2, 0.8, 1.0))
# Bright streak crossing the search bar.
ribbon([(880, 400), (950, 440), (1010, 468), (1090, 520)], 5, "#9333ea", "#e9d5ff", 1.0,
       horizontal=False, spec_pos=0.0, spec_w=0.6, spec=0.6, rim=0.3, glow_r=30, glow_s=0.9,
       fade=(0.0, 0.2, 0.8, 1.0))
# Long diagonal ribbon behind the first row of icons.
ribbon([(-20, 1340), (220, 1238), (460, 1112), (700, 1010), (860, 965)], 18, "#7c3aed", "#d8b4fe", 1.0,
       lit=-1, spec=0.5, rim=0.55, glow_r=50, glow_s=0.5, fade=(0.0, 0.05, 0.75, 0.97))
# Glossy lobe at the right, lower.
ribbon([(450, 1345), (620, 1275), (760, 1215), (860, 1180)], 70, "#6d28d9", "#c084fc", 1.0,
       lit=-1, spec=0.5, spec_pos=0.7, spec_w=0.18, rim=0.45, glow_r=80, glow_s=0.45,
       fade=(0.0, 0.35, 0.97, 1.0), body=0.85)
# Band crossing under the second row of icons.
ribbon([(-20, 1590), (200, 1545), (430, 1475), (650, 1405), (860, 1335)], 40, "#5b21b6", "#a78bfa", 0.65,
       lit=-1, spec=0.35, rim=0.35, glow_r=60, glow_s=0.2, fade=(0.0, 0.08, 0.8, 1.0))
# Bright band rising from the left border to the page dots.
ribbon([(-20, 1640), (120, 1606), (260, 1575), (400, 1548)], 22, "#7c3aed", "#d8b4fe", 1.0,
       lit=-1, spec=0.5, rim=0.6, glow_r=40, glow_s=0.4, fade=(0.0, 0.05, 0.8, 1.0), body=0.85)
# Arc over the right half of the dock.
ribbon([(470, 1560), (600, 1572), (720, 1600), (860, 1648)], 12, "#7c3aed", "#d8b4fe", 0.9,
       lit=-1, spec=0.4, rim=0.6, glow_r=35, glow_s=0.35, fade=(0.0, 0.2, 0.95, 1.0))
# Sheet edge falling from the dots to the dock.
edge_line([(410, 1530), (380, 1570), (345, 1610), (310, 1650)], "#a855f7", 0.5,
          sheet=0.06, sheet_side=-1, sheet_r=80)

# ---------------------------------------------------------------- finishing
# Soft tone mapping keeps highlights from clipping harshly.
img = 1.0 - np.exp(-img * 1.15)
img = img / (1.0 - np.exp(-1.15)) * 0.92
# Slight vignette.
v = ((X / REF_W - 0.5) ** 2 * 0.9 + (Y / REF_H - 0.45) ** 2 * 0.6)
img *= (1.0 - 0.35 * v)[..., None]
# Deep blacks: the reference is mostly near-black violet with bright neon bands.
img = np.clip(img, 0, 1) ** 1.6
# Dither to avoid banding.
img += rng.uniform(-0.6 / 255, 0.6 / 255, img.shape).astype(np.float32)
img = np.clip(img, 0, 1)

out = Image.fromarray((img * 255 + 0.5).astype(np.uint8), "RGB")
if OUT.endswith(".webp"):
    out.save(OUT, "WEBP", quality=90, method=6)
else:
    out.save(OUT)
print("wrote", OUT, out.size)
