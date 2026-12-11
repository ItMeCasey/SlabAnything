"""Draws the Slab Anything icon as 32x32 pixel art: two isometric slabs
separated by a clean gap inside the standard ItMeCasey dark-slate + cyan frame.

Run from the repository root: python branding/source/make_icon.py
Writes branding/icon/icon_<size>.png and branding/icon/icon.svg.
"""
import math
from pathlib import Path

from PIL import Image

N = 32
OUT = Path(__file__).resolve().parent.parent / "icon"

BG = (24, 22, 38)
BG_EDGE = (46, 42, 70)
BG_TOP = (58, 54, 88)

px = [[None] * N for _ in range(N)]


def put(x, y, c):
    if 0 <= x < N and 0 <= y < N:
        px[y][x] = c


# Background tile with stepped rounded corners.
R = 4
for y in range(N):
    for x in range(N):
        cx = min(max(x, R - 0.5), N - R - 0.5)
        cy = min(max(y, R - 0.5), N - R - 0.5)
        if math.hypot(x - cx, y - cy) <= R:
            px[y][x] = BG
for y in range(N):
    for x in range(N):
        if px[y][x] is None:
            continue
        edge = any(
            not (0 <= x + dx < N and 0 <= y + dy < N) or px[y + dy][x + dx] is None
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
        )
        if edge:
            px[y][x] = BG_TOP if y < N // 2 else BG_EDGE


def draw_iso_slab(cx, top_y, half_w, height, col_outline, col_top, col_top_hi, col_left, col_right):
    """Draws a crisp 2:1 isometric slab centered at cx with top vertex at top_y."""
    half_h = half_w // 2
    interior = set()

    # 1) Draw vertical front-left & front-right faces first (below the front edges of the top diamond)
    for dy in range(half_h, 2 * half_h + 1):
        span = half_w - (dy - half_h) * 2
        y_edge = top_y + dy
        for h in range(1, height + 1):
            y = y_edge + h
            for dx in range(-span, 0):
                interior.add((cx + dx, y))
                put(cx + dx, y, col_left)
            for dx in range(0, span + 1):
                interior.add((cx + dx, y))
                put(cx + dx, y, col_right)

    # 2) Draw the top diamond face on top, with a bright 1px front-edge bevel
    for dy in range(0, 2 * half_h + 1):
        span = half_w - abs(dy - half_h) * 2
        y = top_y + dy
        is_front_edge = dy >= half_h
        for dx in range(-span, span + 1):
            x = cx + dx
            interior.add((x, y))
            on_front_rim = is_front_edge and (abs(dx) >= span - 1)
            if on_front_rim:
                put(x, y, col_top_hi)
            else:
                put(x, y, col_top)

    # 3) Crisp 1px pixel outline around the silhouette
    for (x, y) in list(interior):
        is_border = any((x + dx, y + dy) not in interior for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if is_border:
            put(x, y, col_outline)


# Bottom isometric slab (stone/slate)
draw_iso_slab(
    cx=16, top_y=18, half_w=7, height=5,
    col_outline=(16, 14, 24),
    col_top=(148, 158, 184),
    col_top_hi=(196, 206, 230),
    col_left=(96, 104, 128),
    col_right=(64, 70, 90),
)

# Top isometric slab (glowing cyan) separated by a clean gap above the bottom slab
draw_iso_slab(
    cx=16, top_y=3, half_w=7, height=5,
    col_outline=(16, 14, 24),
    col_top=(64, 214, 232),
    col_top_hi=(196, 250, 255),
    col_left=(34, 152, 174),
    col_right=(22, 104, 124),
)

# Corner highlight ticks
for (x, y) in [(3, 3), (4, 3), (3, 4), (28, 3), (27, 3), (28, 4), (3, 28), (4, 28), (3, 27), (28, 28), (27, 28), (28, 27)]:
    put(x, y, (180, 246, 255))

OUT.mkdir(parents=True, exist_ok=True)
base = Image.new("RGBA", (N, N), (0, 0, 0, 0))
for y in range(N):
    for x in range(N):
        if px[y][x] is not None:
            base.putpixel((x, y), (*px[y][x], 255))

for size in (32, 128, 256, 512, 1024):
    resized = base.resize((size, size), Image.NEAREST)
    resized.save(OUT / f"icon_{size}.png", optimize=True)

rects = []
for y in range(N):
    for x in range(N):
        if px[y][x] is not None:
            r, g, b = px[y][x]
            rects.append(f'<rect x="{x}" y="{y}" width="1" height="1" fill="#{r:02x}{g:02x}{b:02x}"/>')
svg = (
    f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {N} {N}" shape-rendering="crispEdges">\n'
    + "\n".join(rects)
    + "\n</svg>\n"
)
(OUT / "icon.svg").write_text(svg, encoding="utf-8")
print("Generated isometric icons in", OUT)
