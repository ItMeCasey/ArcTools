"""Writes every asset and data file of the NeoForge 26.3 build: models with their atlases and chip parts, item definitions,
icons, recipes, tags, lang, sounds and the Kitted slot. Run from the repo root: python scripts/make_assets.py"""
import json
import math
import shutil
from pathlib import Path

from PIL import Image, ImageDraw

import detail_models as dm
import tool_models as tm

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "common/src/main/resources"
ASSETS = RES / "assets/arctools"
DATA = RES / "data/arctools"
NS = "arctools"

SLOTS = {
    "arc_pickaxe": ["speed", "capacity", "efficiency", "fortune", "width", "height", "depth", "silk_touch", "auto_smelt", "vein", "magnet"],
    "arc_axe": ["speed", "capacity", "efficiency", "fortune", "silk_touch", "timber", "magnet"],
    "arc_shovel": ["speed", "capacity", "efficiency", "fortune", "width", "height", "depth", "silk_touch", "magnet"],
    "arc_hoe": ["speed", "capacity", "efficiency", "fortune", "width", "height", "silk_touch", "harvest", "magnet"],
    "arc_grappling_hook": ["speed", "range", "capacity", "efficiency"],
    "arc_fishing_rod": ["speed", "fortune", "capacity", "efficiency", "auto_smelt"],
    "arc_lantern": ["range", "capacity", "efficiency"],
}
SINGLE = {"silk_touch", "auto_smelt", "harvest", "magnet"}


def levels(chip):
    return 1 if chip in SINGLE else 5


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


# ---- display transforms

def matrix(rotation):
    def turn(axis, degrees):
        c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
        i, j = [(1, 2), (2, 0), (0, 1)][axis]
        m = [[float(r == k) for k in range(3)] for r in range(3)]
        m[i][i], m[i][j], m[j][i], m[j][j] = c, -s, s, c
        return m
    return times(turn(0, rotation[0]), times(turn(1, rotation[1]), turn(2, rotation[2])))


def times(a, b):
    return [[sum(a[r][k] * b[k][c] for k in range(3)) for c in range(3)] for r in range(3)]


def apply(m, v):
    return [sum(m[r][k] * v[k] for k in range(3)) for r in range(3)]


def gui_rotation(yaw, pitch, tilt):
    def turn(axis, degrees):
        c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
        i, j = [(1, 2), (2, 0), (0, 1)][axis]
        m = [[float(r == k) for k in range(3)] for r in range(3)]
        m[i][i], m[i][j], m[j][i], m[j][j] = c, -s, s, c
        return m
    m = times(turn(2, tilt), times(turn(0, pitch), turn(1, yaw)))
    return [round(math.degrees(v), 1) for v in (math.atan2(-m[1][2], m[2][2]), math.asin(max(-1, min(1, m[0][2]))), math.atan2(-m[0][1], m[0][0]))]


def corners(elements):
    for e in elements:
        for x in (e["from"][0], e["to"][0]):
            for y in (e["from"][1], e["to"][1]):
                for z in (e["from"][2], e["to"][2]):
                    p = [x, y, z]
                    turn = e.get("rotate")
                    if turn:
                        rotation = [0, 0, 0]
                        rotation["xyz".index(turn["axis"])] = turn["angle"]
                        rel = apply(matrix(rotation), [p[i] - turn["origin"][i] for i in range(3)])
                        p = [rel[i] + turn["origin"][i] for i in range(3)]
                    yield p


def held(rotation, scale, grip, at):
    offset = apply(matrix(rotation), [(grip[i] - 8) * scale for i in range(3)])
    return {"rotation": rotation, "translation": [round(at[i] - offset[i], 2) for i in range(3)], "scale": [scale] * 3}


def fitted(elements, rotation, width, height):
    m = matrix(rotation)
    points = [apply(m, [c - 8 for c in p]) for p in corners(elements)]
    lo = [min(p[i] for p in points) for i in range(2)]
    hi = [max(p[i] for p in points) for i in range(2)]
    scale = round(min(4.0, width / (hi[0] - lo[0]), height / (hi[1] - lo[1])), 3)
    center = [(lo[i] + hi[i]) / 2 for i in range(2)]
    return {"rotation": rotation, "translation": [round(-center[0] * scale, 2), round(-center[1] * scale, 2), 0], "scale": [scale] * 3}


def displays(name, elements):
    third_at = [0.0, 1.0, -0.6]
    if name == "arc_grappling_hook":
        grip = [8, 3.5, 17]
        fp, tp = held([0, 0, 0], 0.36, grip, [-1.0, 2.0, 2.6]), held([0, 0, 0], 0.42, grip, [0, 0.5, 1.5])
        icon, fixed, bay, ground = gui_rotation(-65, 15, 38), gui_rotation(-90, 0, 35), [20, -65, 0], 0.34
    elif name == "arc_lantern":
        grip = [8, 27, 8]
        fp, tp = held([0, 25, 0], 0.26, grip, [0.5, 6.4, 0.0]), held([0, 0, 0], 0.34, grip, [0, 1.0, -0.5])
        icon, fixed, bay, ground = gui_rotation(45, 14, 0), [0, 0, 0], [15, 35, 0], 0.3
    else:
        grip = [8, -7, 8]
        front = name in ("arc_axe", "arc_hoe")
        fp = held([-20, 100 if front else -80, -8 if front else 8], 0.34, grip, [0.5, 1.3, 2.4])
        tp = held([-10, 90, 0], 0.5, grip, third_at)
        if name == "arc_fishing_rod":
            fp = held([-30, 100, -8], 0.34, grip, [0.5, 1.6, 2.4])
            tp = held([-30, 90, 0], 0.55, grip, third_at)
        icon, fixed, bay, ground = gui_rotation(0, 0, -45), gui_rotation(0, 0, -45), gui_rotation(-18, 12, -90), 0.27
    display = {"gui": fitted(elements, icon, 15.5, 15.5), "fixed": fitted(elements, fixed, 15, 15),
               "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [ground] * 3},
               "firstperson_righthand": fp, "firstperson_lefthand": fp, "thirdperson_righthand": tp, "thirdperson_lefthand": tp}
    return display, fitted(elements, bay, 62, 46)


# ---- z-fighting

def clash(a, b):
    for axis in range(3):
        for sign, side in ((1, "to"), (-1, "from")):
            if abs(a[side][axis] - b[side][axis]) > 1e-6:
                continue
            overlap = 1.0
            for other in range(3):
                if other == axis:
                    continue
                low = max(a["from"][other], b["from"][other])
                high = min(a["to"][other], b["to"][other])
                if high - low <= 1e-6:
                    overlap = 0.0
                    break
                overlap *= high - low
            if overlap > 1e-6:
                return axis, sign
    return None


def settle(elements):
    out = [dict(e, **{"from": list(e["from"]), "to": list(e["to"])}) for e in elements]
    for _ in range(80):
        moved = False
        flat = [e for e in out if not e.get("rotate")]
        for i, a in enumerate(flat):
            for b in flat[i + 1:]:
                hit = clash(a, b)
                if hit:
                    axis, sign = hit
                    side = "to" if sign > 0 else "from"
                    b[side][axis] = round(b[side][axis] - sign * 0.017, 4)
                    moved = True
        if not moved:
            return out
    raise ValueError("coplanar faces did not settle")


# ---- models

def ref(path):
    return {"type": "minecraft:model", "model": f"{NS}:item/{path}"}


def item_model(name, base, part):
    parts = [base]
    for index, chip in enumerate(SLOTS[name]):
        parts.append({"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": index,
                      "entries": [{"threshold": t, "model": part(f"{chip}_{t}")} for t in range(1, levels(chip) + 1)],
                      "fallback": {"type": "minecraft:empty"}})
    return {"type": "minecraft:composite", "models": parts}


# ---- the flat picture a tool is drawn as when dropped or framed, where the full model is too heavy to draw many times

# each face as origin, across and down, in fractions of the box
FACE_QUADS = {
    "north": ((1, 1, 0), (-1, 0, 0), (0, -1, 0)), "south": ((0, 1, 1), (1, 0, 0), (0, -1, 0)),
    "west": ((0, 1, 0), (0, 0, 1), (0, -1, 0)), "east": ((1, 1, 1), (0, 0, -1), (0, -1, 0)),
    "up": ((0, 1, 0), (1, 0, 0), (0, 0, 1)), "down": ((0, 0, 1), (1, 0, 0), (0, 0, -1)),
}


def picture(atlas, elements, view, behind=(), size=128, over=3):
    """Renders baked elements the way the inventory shows them (orthographic, through the gui display transform). Elements in
    {@code behind} hide what is behind them but are not drawn, which leaves a chip's parts alone as a layer over the tool."""
    big = size * over
    image = Image.new("RGBA", (big, big))
    pixels, texels = image.load(), atlas.load()
    depth = [-1e9] * (big * big)
    m = matrix(view["rotation"])
    scale, shift = view["scale"][0], view["translation"]
    solid = [(e, False) for e in behind] + [(e, True) for e in elements]
    for e, drawn in solid:
        turn = e.get("rotation")
        tm_ = None
        if turn:
            angles = [0, 0, 0]
            angles["xyz".index(turn["axis"])] = turn["angle"]
            tm_ = matrix(angles)

        def place(f):
            p = [e["from"][i] + f[i] * (e["to"][i] - e["from"][i]) for i in range(3)]
            if tm_:
                rel = apply(tm_, [p[i] - turn["origin"][i] for i in range(3)])
                p = [rel[i] + turn["origin"][i] for i in range(3)]
            v = apply(m, [c - 8 for c in p])
            x, y, z = (v[i] * scale + shift[i] for i in range(3))
            return ((x + 8) * big / 16, (8 - y) * big / 16, z)

        for name, face in e["faces"].items():
            o, du, dv = FACE_QUADS[name]
            a = place(o)
            b = place([o[i] + du[i] for i in range(3)])
            c = place([o[i] + dv[i] for i in range(3)])
            ux, uy, uz = (b[i] - a[i] for i in range(3))
            vx, vy, vz = (c[i] - a[i] for i in range(3))
            det = ux * vy - uy * vx
            if abs(det) < 1e-9:
                continue
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, det
            length = math.sqrt(nx * nx + ny * ny + nz * nz * (big / 16) ** 2)
            light = 1.0 if e.get("light_emission") else 0.6 + 0.4 * abs(nz * big / 16) / length
            u0, v0, u1, v1 = (t * atlas.width / 16 for t in face["uv"])
            xs = (a[0], b[0], c[0], b[0] + vx)
            ys = (a[1], b[1], c[1], b[1] + vy)
            for py in range(max(0, int(min(ys))), min(big, int(max(ys)) + 1)):
                for px in range(max(0, int(min(xs))), min(big, int(max(xs)) + 1)):
                    rx, ry = px + 0.5 - a[0], py + 0.5 - a[1]
                    u = (rx * vy - ry * vx) / det
                    v = (ux * ry - uy * rx) / det
                    if not (0 <= u <= 1 and 0 <= v <= 1):
                        continue
                    z = a[2] + u * uz + v * vz
                    if z <= depth[py * big + px]:
                        continue
                    r, g, b_, alpha = texels[min(int(u0 + u * (u1 - u0)), int(u1) - 1), min(int(v0 + v * (v1 - v0)), int(v1) - 1)]
                    if alpha < 128:
                        continue
                    depth[py * big + px] = z
                    pixels[px, py] = (int(r * light), int(g * light), int(b_ * light), 255) if drawn else (0, 0, 0, 0)
    small = image.resize((size, size), Image.BOX)
    alpha = small.getchannel("A").point(lambda x: 255 if x >= 110 else 0)
    small.putalpha(alpha)
    return small


def flat_model(name, layer):
    """One sheet of the flat icon. Later layers are a little thicker, so they sit on top from either side."""
    d = 0.02 * (layer + 1)
    face = {"uv": [0, 0, 16, 16], "texture": "#icon"}
    write(ASSETS / f"models/item/icon/{name}.json", {
        "textures": {"icon": f"{NS}:item/icon/{name}", "particle": f"{NS}:item/icon/{name}"},
        "elements": [{"from": [0, 0, 8 - d], "to": [16, 16, 8 + d], "faces": {"south": face, "north": face}}],
        "display": {"ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5] * 3},
                    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1] * 3}}})


def bake_to(texture_name, variants):
    atlas, baked = dm.bake(variants)
    path = ASSETS / f"textures/item/{texture_name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(path)
    return f"{NS}:item/{texture_name}", baked


def models():
    for folder in ("models/item", "items"):
        shutil.rmtree(ASSETS / folder, ignore_errors=True)
    for name, build in tm.TOOLS.items():
        base = settle(build())
        variants = {name: base}
        if name == "arc_fishing_rod":
            variants["arc_fishing_rod_bobber"] = settle(base + tm.bobber())[len(base):]
        so_far = list(base)
        for chip in SLOTS[name]:
            for t in range(1, levels(chip) + 1):
                parts = tm.chip_parts(name, chip, t)
                if not parts:
                    raise ValueError(f"{name} has no parts for {chip}")
                variants[f"augment/{name}/{chip}_{t}"] = settle(so_far + parts)[len(so_far):]
            so_far += variants[f"augment/{name}/{chip}_{levels(chip)}"]
        texture, baked = bake_to(name + "_model", variants)
        display, bay = displays(name, base)
        atlas = Image.open(ASSETS / f"textures/item/{name}_model.png").convert("RGBA")
        # framed wide enough for the biggest chip parts, so every layer shares one frame
        most = [e for chip in SLOTS[name] for e in variants[f"augment/{name}/{chip}_{levels(chip)}"]]
        view = fitted(base + most, display["gui"]["rotation"], 15.5, 15.5)
        layers = [(name, baked[name], (), 0)]
        for index, chip in enumerate(SLOTS[name]):
            for t in range(1, levels(chip) + 1):
                layers.append((f"{name}/{chip}_{t}", baked[f"augment/{name}/{chip}_{t}"], baked[name], index + 1))
        for key, elements, behind, layer in layers:
            icon_path = ASSETS / f"textures/item/icon/{key}.png"
            icon_path.parent.mkdir(parents=True, exist_ok=True)
            picture(atlas, elements, view, behind).save(icon_path)
            flat_model(key, layer)
        for key, elements in baked.items():
            write(ASSETS / f"models/item/{key}.json", {"textures": {"atlas": texture, "particle": texture}, "elements": elements, "display": display})
            write(ASSETS / f"models/item/preview/{key}.json", {"parent": f"{NS}:item/{key}", "display": {"gui": bay}})
        whole = ref(name)
        if name == "arc_fishing_rod":
            whole = {"type": "minecraft:composite", "models": [ref(name), {"type": "minecraft:condition", "property": "minecraft:fishing_rod/cast",
                     "on_true": {"type": "minecraft:empty"}, "on_false": ref("arc_fishing_rod_bobber")}]}
        write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:select", "property": "minecraft:display_context",
              "cases": [{"when": ["ground", "fixed"], "model": item_model(name, ref(f"icon/{name}"), lambda key: ref(f"icon/{name}/{key}"))}],
              "fallback": item_model(name, whole, lambda key: ref(f"augment/{name}/{key}"))}})
        write(ASSETS / f"items/{name}_preview.json", {"oversized_in_gui": True,
              "model": item_model(name, ref("preview/" + name), lambda key: ref(f"preview/augment/{name}/{key}"))})
    head = settle(tm.grapple_head())
    texture, baked = bake_to("arc_grapple_head_model", {"arc_grapple_head": head})
    write(ASSETS / "models/item/arc_grapple_head.json", {"textures": {"atlas": texture, "particle": texture}, "elements": baked["arc_grapple_head"],
          "display": {"none": {"scale": [0.5] * 3}, "gui": fitted(head, gui_rotation(-65, 15, 38), 15, 15)}})
    write(ASSETS / "items/arc_grapple_head.json", {"model": ref("arc_grapple_head")})
    write(ASSETS / "blockstates/lantern_light.json", {"variants": {"": {"model": "minecraft:block/air"}}})


# ---- flat icons for the two parts and the four chips, cut from Casey's sheet by scripts/cut_icons.py

def icons():
    for name in ("arc_tool_head", "arc_tool_haft", "timber_upgrade", "vein_upgrade", "harvest_upgrade", "magnet_upgrade"):
        shutil.copyfile(ROOT / f"art/icons/{name}.png", ASSETS / f"textures/item/{name}.png")
        write(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}})
        write(ASSETS / f"items/{name}.json", {"model": ref(name)})


# ---- data

def recipe(name, category, count, *ingredients):
    write(DATA / f"recipe/assembly/{name}.json", {"type": "arcdriller:assembly", "category": category,
          "ingredients": [{"ingredient": item, "count": n} for item, n in ingredients], "result": {"id": f"{NS}:{name}", "count": count}})


def data():
    shutil.rmtree(RES / "data", ignore_errors=True)
    d, m, a = "arcdriller:", "minecraft:", "arctools:"
    head, haft = (a + "arc_tool_head", 1), (a + "arc_tool_haft", 1)
    board, power = (d + "control_board", 1), (d + "power_pack", 1)
    recipe("arc_tool_head", "part", 1, (m + "iron_ingot", 4), (m + "gold_ingot", 1), (m + "redstone", 4), (d + "copper_coil", 1))
    recipe("arc_tool_haft", "part", 1, (m + "iron_ingot", 3), (m + "copper_ingot", 2), (m + "leather", 2))
    recipe("arc_pickaxe", "drill", 1, head, haft, power, board, (m + "diamond", 3))
    recipe("arc_axe", "drill", 1, head, haft, power, board, (m + "diamond", 3), (m + "copper_ingot", 2))
    recipe("arc_shovel", "drill", 1, head, haft, power, board, (m + "diamond", 1))
    recipe("arc_hoe", "drill", 1, head, haft, power, board, (m + "diamond", 2))
    recipe("arc_grappling_hook", "drill", 1, head, (d + "grip_assembly", 1), power, board, (m + "iron_chain", 4), (m + "tripwire_hook", 2))
    recipe("arc_fishing_rod", "drill", 1, head, haft, power, board, (m + "string", 4), (m + "fishing_rod", 1))
    recipe("arc_lantern", "drill", 1, head, power, board, (m + "glass", 4), (m + "glowstone", 2), (m + "lantern", 1))
    chip = [board, (m + "redstone", 4), (d + "singularity_lens", 1)]
    recipe("timber_upgrade", "upgrade", 1, *chip, (m + "iron_axe", 1))
    recipe("vein_upgrade", "upgrade", 1, *chip, (m + "amethyst_shard", 4))
    recipe("harvest_upgrade", "upgrade", 1, *chip, (m + "hay_block", 4))
    recipe("magnet_upgrade", "upgrade", 1, *chip, (m + "ender_pearl", 2))
    for tag, name in (("pickaxes", "arc_pickaxe"), ("axes", "arc_axe"), ("shovels", "arc_shovel"), ("hoes", "arc_hoe"), ("enchantable/fishing", "arc_fishing_rod")):
        write(RES / f"data/minecraft/tags/item/{tag}.json", {"values": [a + name]})
    write(DATA / "accessory_slots/lantern.json", {"size": 1, "icon": "arctools:lantern_slot", "priority": 0})
    write(DATA / "tags/item/slots/lantern.json", {"values": [a + "arc_lantern"]})


def slot_icon():
    image = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(image)
    ink = (120, 126, 140, 190)
    d.rectangle([6, 1, 9, 3], outline=ink)
    d.rectangle([4, 4, 11, 5], outline=ink)
    d.rectangle([5, 6, 10, 11], outline=ink)
    d.rectangle([4, 12, 11, 14], outline=ink)
    path = ASSETS / "textures/gui/sprites/lantern_slot.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


NAMES = {
    "arc_pickaxe": "Arc Pickaxe", "arc_axe": "Arc Axe", "arc_shovel": "Arc Shovel", "arc_hoe": "Arc Hoe",
    "arc_grappling_hook": "Arc Grappling Hook", "arc_fishing_rod": "Arc Fishing Rod", "arc_lantern": "Arc Lantern",
    "arc_tool_head": "Arc Tool Head", "arc_tool_haft": "Arc Tool Haft", "timber_upgrade": "Timber Upgrade", "vein_upgrade": "Vein Upgrade",
    "harvest_upgrade": "Harvest Upgrade", "magnet_upgrade": "Magnet Upgrade",
}
GUI = {
    "settings": "Tool Settings", "color": "Color", "color.default": "Default", "safe": "Safe Mining", "on": "Light", "glow": "Plasma Glow", "volume": "Volume",
    "width": "Width", "height": "Height", "depth": "Depth", "vein": "Vein", "timber": "Timber", "light": "Brightness", "filter": "Filter",
    "filter.0": "Off", "filter.1": "Void", "filter.2": "Keep",
}
# event, volume and subtitle. The event is the placeholder for a sound with no chosen take in assets/arctools/sounds.
SOUNDS = {
    "cast": ("minecraft:entity.fishing_bobber.throw", 0.6, "Arc tool casts"),
    "reel": ("minecraft:entity.fishing_bobber.retrieve", 0.8, "Arc tool reels"),
    "hook": ("arceffects:hit_marker_metal", 0.5, "Grappling hook catches"),
    "fell": ("arceffects:lightning", 0.45, "Tree is felled"),
    "vein": ("arceffects:lightning", 0.45, "Vein is mined"),
    "harvest": ("arceffects:pulse", 0.5, "Crops are harvested"),
    "lantern_on": ("arceffects:charge_up", 0.35, "Arc Lantern lights"),
    "lantern_off": ("arceffects:tether", 0.3, "Arc Lantern goes out"),
}


def lang_and_sounds():
    lang = {f"item.{NS}.{k}": v for k, v in NAMES.items()}
    lang.update({f"gui.{NS}.{k}": v for k, v in GUI.items()})
    lang["itemGroup.arctools"] = "Arc Tools"
    lang["block.arctools.lantern_light"] = "Arc Lantern Light"
    lang["tooltip.arctools.stored"] = "Energy"
    lang["tooltip.arctools.energy"] = "%s / %s FE"
    lang["kitted.slot.arctools.lantern"] = "Lantern"
    sounds = {}
    for name, (event, volume, subtitle) in SOUNDS.items():
        chosen = (ASSETS / f"sounds/{name}.ogg").exists()
        sound = {"name": f"{NS}:{name}", "volume": 0.6} if chosen else {"name": event, "type": "event", "volume": volume}
        sounds[name] = {"subtitle": f"subtitles.{NS}.{name}", "sounds": [sound]}
        lang[f"subtitles.{NS}.{name}"] = subtitle
    write(ASSETS / "lang/en_us.json", lang)
    write(ASSETS / "sounds.json", sounds)


if __name__ == "__main__":
    models()
    icons()
    slot_icon()
    data()
    lang_and_sounds()
    print("ok")
