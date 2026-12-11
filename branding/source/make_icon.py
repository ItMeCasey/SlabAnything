"""Draws the Slab Anything icon as 32x32 pixel art (a split glowing-cyan half-slab block)
in the standard ItMeCasey dark-slate + cyan frame.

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


def stamp(rows, pal, x0, y0):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch in pal:
                put(x0 + i, y0 + j, pal[ch])


# Isometric-style split block: floating upper cyan-rimmed slab + solid lower stone/wood slab
ART = [
    ".......CCCCCCCCCC.......",
    ".....CCLLLLLLLLLLCC.....",
    "...CCLLLLLLLLLLLLLLCC...",
    "..CLLLLLLLLLLLLLLLLLLC..",
    "..CddddddddddddddddddC..",
    "..CdWWWWWWWWWWWWWWWWdC..",
    "..CdWbbbbbbbbbbbbbbWdC..",
    "..CddddddddddddddddddC..",
    "...CCddddddddddddddCC...",
    ".....CCCCCCCCCCCCCC.....",
    "........................",
    "....CCCCCCCCCCCCCCCC....",
    "..CCttttttttttttttttCC..",
    ".CttttttttttttttttttttC.",
    ".CddddddddddddddddddddC.",
    ".CdSSSSSSSSSSSSSSSSSSdC.",
    ".CdSssssssssssssssssSdC.",
    ".CdSssssssssssssssssSdC.",
    ".CdSssssssssssssssssSdC.",
    ".CddddddddddddddddddddC.",
    "..CCCCCCCCCCCCCCCCCCCC..",
]

PAL = {
    "C": (46, 196, 214),    # glowing cyan outline
    "L": (180, 246, 255),   # bright cyan top highlight
    "d": (16, 14, 24),      # dark pixel border
    "W": (184, 130, 72),    # warm wood highlight
    "b": (146, 98, 50),     # wood body
    "t": (140, 152, 176),   # stone top highlight
    "S": (110, 120, 142),   # stone body highlight
    "s": (82, 90, 110),     # stone body
}

stamp(ART, PAL, 4, 5)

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

# Also write crisp SVG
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
print("Generated icons in", OUT)
