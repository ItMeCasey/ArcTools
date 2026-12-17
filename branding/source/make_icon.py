"""The logo: Arc Tools as the game shows them, rendered large from their own models and set on the studio's night tile.

Run from the repository root after scripts/make_assets.py: python branding/source/make_icon.py
"options" writes the three choices to branding/options; a, b or c writes that one as icon_<size>.png and the logo.
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "common/src/main/resources/assets/arctools"
OUT = ROOT / "branding/icon"

# Corners of each face as (top left, top right, bottom left), picking the low (0) or high (1) end of x, y, z.
FACES = {
    "north": ((1, 1, 0), (0, 1, 0), (1, 0, 0)), "south": ((0, 1, 1), (1, 1, 1), (0, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 0)), "east": ((1, 1, 1), (1, 1, 0), (1, 0, 1)),
    "up": ((0, 1, 0), (1, 1, 0), (0, 1, 1)), "down": ((0, 0, 1), (1, 0, 1), (0, 0, 0)),
}
LIGHT = (-0.35, 0.75, 0.56)


def turn(point, axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    p = list(point)
    i, j = [(1, 2), (2, 0), (0, 1)][axis]
    p[i], p[j] = c * point[i] - s * point[j], s * point[i] + c * point[j]
    return p


def render(size, path, texture, turned=None):
    model = json.loads((ASSETS / path).read_text(encoding="utf-8"))
    atlas = Image.open(ASSETS / texture).convert("RGBA")
    rx, ry, rz = turned or model["display"]["gui"]["rotation"]

    def view(p):
        return turn(turn(turn(p, 2, rz), 1, ry), 0, rx)

    quads = []
    for element in model["elements"]:
        ends = (element["from"], element["to"])
        own = element.get("rotation")
        for name, face in element["faces"].items():
            points = []
            for corner in FACES[name]:
                p = [ends[corner[k]][k] for k in range(3)]
                if own:
                    o = own["origin"]
                    p = turn([p[k] - o[k] for k in range(3)], "xyz".index(own["axis"]), own["angle"])
                    p = [p[k] + o[k] for k in range(3)]
                points.append(view([v - 8 for v in p]))
            tl, tr, bl = points
            across, down = [tr[k] - tl[k] for k in range(3)], [bl[k] - tl[k] for k in range(3)]
            normal = [down[1] * across[2] - down[2] * across[1], down[2] * across[0] - down[0] * across[2],
                      down[0] * across[1] - down[1] * across[0]]
            length = math.sqrt(sum(v * v for v in normal)) or 1.0
            normal = [v / length for v in normal]
            if normal[2] > 1e-6:
                shade = 0.62 + 0.45 * max(0.0, sum(normal[k] * LIGHT[k] for k in range(3)))
                quads.append((tl, across, down, face["uv"], shade))

    corners = [(tl[0] + a * across[0] + b * down[0], tl[1] + a * across[1] + b * down[1])
               for tl, across, down, _, _ in quads for a in (0, 1) for b in (0, 1)]
    xs, ys = [c[0] for c in corners], [c[1] for c in corners]
    scale = size / max(max(xs) - min(xs), max(ys) - min(ys))
    left, top = size / 2 - scale * (max(xs) + min(xs)) / 2, size / 2 + scale * (max(ys) + min(ys)) / 2

    image = Image.new("RGBA", (size, size))
    out, texels = image.load(), atlas.load()
    depth = [[-1e9] * size for _ in range(size)]
    glass = []
    for tl, across, down, uv, shade in quads:
        ox, oy = left + scale * tl[0], top - scale * tl[1]
        ax, ay, bx, by = scale * across[0], -scale * across[1], scale * down[0], -scale * down[1]
        det = ax * by - ay * bx
        if abs(det) < 1e-9:
            continue
        px = [ox, ox + ax, ox + bx, ox + ax + bx]
        py = [oy, oy + ay, oy + by, oy + ay + by]
        for y in range(max(0, int(min(py))), min(size, int(max(py)) + 2)):
            for x in range(max(0, int(min(px))), min(size, int(max(px)) + 2)):
                dx, dy = x + 0.5 - ox, y + 0.5 - oy
                a, b = (dx * by - dy * bx) / det, (dy * ax - dx * ay) / det
                if not (-0.001 <= a <= 1.001 and -0.001 <= b <= 1.001):
                    continue
                z = tl[2] + a * across[2] + b * down[2]
                if z <= depth[y][x]:
                    continue
                u = (uv[0] + (uv[2] - uv[0]) * min(max(a, 0.001), 0.999)) / 16 * atlas.width
                v = (uv[1] + (uv[3] - uv[1]) * min(max(b, 0.001), 0.999)) / 16 * atlas.height
                r, g, bl_, alpha = texels[min(atlas.width - 1, int(u)), min(atlas.height - 1, int(v))]
                color = (min(255, int(r * shade)), min(255, int(g * shade)), min(255, int(bl_ * shade)))
                if alpha == 255:
                    depth[y][x] = z
                    out[x, y] = color + (255,)
                elif alpha:
                    glass.append((z, x, y, color, alpha / 255))
    # the see-through parts, farthest first, over whatever is solid behind them
    for z, x, y, color, share in sorted(glass):
        if z > depth[y][x]:
            under = out[x, y]
            out[x, y] = tuple(int(color[k] * share + under[k] * (1 - share)) for k in range(3)) + (
                int(255 * share + under[3] * (1 - share)),)
    return image


def tile(size):
    """The studio's night tile with stepped corners and a cyan glow."""
    n = 32
    small = Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            cx, cy = min(max(x, 3.5), n - 4.5), min(max(y, 3.5), n - 4.5)
            if math.hypot(x - cx, y - cy) > 4:
                continue
            glow = max(0.0, 1.0 - math.hypot(x - 22, y - 9) / 17)
            small.putpixel((x, y), tuple(int(a + (b - a) * glow) for a, b in zip((24, 22, 38), (18, 98, 122))) + (255,))
    edge = small.copy()
    for y in range(n):
        for x in range(n):
            if small.getpixel((x, y))[3] and any(not (0 <= x + dx < n and 0 <= y + dy < n) or not small.getpixel((x + dx, y + dy))[3]
                                                 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                edge.putpixel((x, y), (58, 54, 88, 255) if y < n // 2 else (46, 42, 70, 255))
    return edge.resize((size, size), Image.NEAREST)


def tool(name, turned=None, size=1024):
    art = render(size, f"models/item/{name}.json", f"textures/item/{name}_model.png", turned)
    return art.crop(art.getbbox())


def fit(art, box):
    k = box / max(art.size)
    return art.resize((round(art.width * k), round(art.height * k)), Image.LANCZOS)


def place(canvas, art, x, y):
    rim = Image.new("L", canvas.size)
    rim.paste(art.getchannel("A"), (x, y))
    canvas.paste(Image.new("RGBA", canvas.size, (8, 7, 14, 255)), (0, 0), rim.filter(ImageFilter.MaxFilter(17)))
    canvas.alpha_composite(art, (x, y))


def middle(canvas, art):
    place(canvas, art, (1024 - art.width) // 2, (1024 - art.height) // 2)


def option(which):
    art = Image.new("RGBA", (1024, 1024))
    if which == "a":
        middle(art, fit(tool("arc_pickaxe"), 900))
    elif which == "b":
        middle(art, fit(tool("arc_lantern", [24, 38, 0]), 880))
    else:
        pick = fit(tool("arc_pickaxe"), 860)
        axe = fit(tool("arc_axe"), 860).transpose(Image.FLIP_LEFT_RIGHT)
        middle(art, axe)
        middle(art, pick)
    icon = tile(1024)
    art.putalpha(ImageChops.multiply(art.getchannel("A"), icon.getchannel("A")))
    icon.alpha_composite(art)
    return icon


def main():
    which = sys.argv[1]
    if which == "options":
        out = ROOT / "branding/options"
        out.mkdir(parents=True, exist_ok=True)
        sheet = Image.new("RGB", (3 * 532, 572), (16, 15, 24))
        draw = ImageDraw.Draw(sheet)
        font = ImageFont.truetype("arial.ttf", 34)
        for i, (key, label) in enumerate((("a", "1  Pickaxe"), ("b", "2  Lantern"), ("c", "3  Pickaxe + axe"))):
            icon = option(key).resize((512, 512), Image.LANCZOS)
            icon.save(out / f"option_{i + 1}.png", optimize=True)
            sheet.paste(icon, (i * 532 + 10, 10), icon)
            draw.text((i * 532 + 266, 546), label, fill=(244, 242, 255), font=font, anchor="mm")
        sheet.save(out / "icons.png", optimize=True)
        print("wrote", out)
        return
    OUT.mkdir(parents=True, exist_ok=True)
    # each tool alone, for the banners
    for name in ("pickaxe", "axe", "shovel", "hoe", "grappling_hook", "fishing_rod", "lantern"):
        art = fit(tool(f"arc_{name}", [24, 38, 0] if name == "lantern" else None), 512)
        square = Image.new("RGBA", (512, 512))
        square.paste(art, ((512 - art.width) // 2, (512 - art.height) // 2))
        square.save(OUT / f"{name}.png", optimize=True)
    icon = option(which)
    for size in (32, 64, 128, 256, 512, 1024):
        icon.resize((size, size), Image.LANCZOS).save(OUT / f"icon_{size}.png", optimize=True)
    icon.resize((512, 512), Image.LANCZOS).save(OUT / "arctools_logo.png", optimize=True)
    print("wrote", OUT)


def write_svg():
    """The same logo as an SVG, which carries the 512px render."""
    import base64
    data = base64.b64encode((OUT / "icon_512.png").read_bytes()).decode()
    (OUT / "icon.svg").write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512"><image width="512" height="512" '
                                  f'href="data:image/png;base64,{data}"/></svg>\n', encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
    if (OUT / "icon_512.png").exists():
        write_svg()
