"""Cuts art/icons/sheet.png (3x2 grid: head, haft, timber / vein, harvest, magnet) into the six item icons in art/icons.

Run from the repo root: python scripts/cut_icons.py. make_assets.py copies the results into the mod's textures.
"""
from collections import deque
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "art/icons"
NAMES = ["arc_tool_head", "arc_tool_haft", "timber_upgrade", "vein_upgrade", "harvest_upgrade", "magnet_upgrade"]
SIZE = 64


def background(r, g, b):
    top = max(r, g, b)
    # the sheet's backdrop is a warm gray; the steel in the icons is a cool one
    return top > 62 and top - min(r, g, b) < 55 and r - b >= 4


def cut(cell):
    small = cell.convert("RGB").resize((cell.width // 2, cell.height // 2), Image.BOX)
    w, h = small.size
    px = small.load()
    outside = bytearray(w * h)
    queue = deque((x, y) for x in range(w) for y in range(h) if x in (0, w - 1) or y in (0, h - 1))
    while queue:
        x, y = queue.popleft()
        if 0 <= x < w and 0 <= y < h and not outside[y * w + x] and background(*px[x, y]):
            outside[y * w + x] = 1
            queue.extend(((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
    # keep the icon itself and drop specks of texture
    seen, best = bytearray(w * h), []
    for start in range(w * h):
        if outside[start] or seen[start]:
            continue
        part, todo = [], [start]
        seen[start] = 1
        while todo:
            i = todo.pop()
            part.append(i)
            x, y = i % w, i // w
            for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                j = ny * w + nx
                if 0 <= nx < w and 0 <= ny < h and not outside[j] and not seen[j]:
                    seen[j] = 1
                    todo.append(j)
        if len(part) > len(best):
            best = part
    mask = Image.new("L", (w, h))
    m = mask.load()
    for i in best:
        m[i % w, i // w] = 255
    art = small.convert("RGBA")
    art.putalpha(mask)
    art = art.crop(mask.getbbox())
    side = max(art.size)
    square = Image.new("RGBA", (side, side))
    square.paste(art, ((side - art.width) // 2, (side - art.height) // 2))
    icon = square.convert("RGBa").resize((SIZE, SIZE), Image.BOX).convert("RGBA")
    icon.putalpha(icon.getchannel("A").point(lambda a: 255 if a >= 110 else 0))
    return icon


sheet = Image.open(OUT / "sheet.png")
cw, ch = sheet.width // 3, sheet.height // 2
for i, name in enumerate(NAMES):
    cut(sheet.crop((i % 3 * cw, i // 3 * ch, (i % 3 + 1) * cw, (i // 3 + 1) * ch))).save(OUT / f"{name}.png", optimize=True)
print("wrote", len(NAMES), "icons")
