"""The drill and dock models. Each box face gets its own painted patch in an atlas: bevelled edges, grain, rivets and trim."""
import math
import random

from PIL import Image, ImageDraw

PPU = 4  # texture pixels per model unit: four times the detail of a 16x16 block
FACES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}

# base color, grain, edge style ("bevel", "soft" or None), rivets
MATERIALS = {
    "metal": ((58, 61, 70), 5, "bevel", True),
    "trim": ((104, 109, 122), 5, "bevel", True),
    "steel": ((142, 148, 160), 6, "bevel", False),
    "flat": ((54, 57, 66), 4, None, False),
    "dark": ((38, 40, 48), 3, "bevel", False),
    "black": ((20, 21, 27), 2, "soft", False),
    "bronze": ((86, 66, 56), 6, "bevel", True),
    "copper": ((200, 108, 64), 9, "bevel", False),
    "gold": ((226, 176, 58), 9, "bevel", False),
    "grip": ((48, 40, 38), 4, "soft", False),
    "hazard": ((232, 184, 56), 5, "bevel", False),
    "vent": ((66, 69, 78), 4, "bevel", False),
    "cyan": ((132, 236, 255), 8, "soft", False),
    "red": ((250, 62, 96), 10, "soft", False),
    "lamp": ((255, 96, 70), 8, "soft", False),
    "glass": ((196, 236, 246), 0, None, False),
    "hot": ((255, 150, 80), 10, "soft", False),
    "crimson": ((255, 36, 84), 12, "soft", False),
    "violet": ((172, 92, 255), 10, "soft", False),
    "sun": ((255, 204, 64), 10, "soft", False),
    "frost": ((158, 206, 255), 6, "bevel", False),
    "white": ((230, 236, 246), 4, "soft", False),
    "ember": ((255, 126, 32), 16, "soft", False),
    # the cells of battery pack tiers II to IV, matching their icons
    "cell_2": ((110, 255, 110), 8, "soft", False),
    "cell_3": ((205, 130, 255), 8, "soft", False),
    "cell_4": ((255, 90, 80), 8, "soft", False),
    "off": ((44, 58, 66), 3, "soft", False),
}


def box(start, end, material="metal", glows=False, rotate=None):
    return {"from": start, "to": end, "material": material, "glows": glows, "rotate": rotate}


def shade(color, amount):
    return tuple(max(0, min(255, int(c + amount))) for c in color[:3])


def patch(material, width, height, rng):
    base, grain, edge, rivets = MATERIALS[material]
    image = Image.new("RGBA", (width, height))
    for y in range(height):
        for x in range(width):
            image.putpixel((x, y), shade(base, rng.randint(-grain, grain)) + (255,))
    d = ImageDraw.Draw(image)
    if material == "glass":
        d.rectangle([0, 0, width - 1, height - 1], fill=base + (46,), outline=base + (190,))
        for offset in (width // 5, width // 5 + 3):
            d.line([offset, height - 2, offset + height, 1], fill=(255, 255, 255, 120))
        return image
    if material == "hazard":
        for y in range(height):
            for x in range(width):
                if (x + y) // 5 % 2:
                    image.putpixel((x, y), shade((34, 32, 30), rng.randint(-3, 3)) + (255,))
    if material == "vent" and height > 7:
        for x in range(3, width - 3, 4):
            d.rectangle([x, 3, x + 1, height - 4], fill=(18, 19, 24, 255))
            d.line([x + 2, 3, x + 2, height - 4], fill=shade(base, 34) + (255,))
    if material in ("cyan", "lamp", "red", "cell_2", "cell_3", "cell_4") and min(width, height) >= 3:
        inset = min(width, height) // 4
        d.rectangle([inset, inset, width - 1 - inset, height - 1 - inset], fill=shade(base, 70) + (255,))
    if material == "red" and height >= 3:
        x, y = 0, height // 2
        while x < width:
            nx, ny = x + rng.randint(2, 4), max(1, min(height - 2, y + rng.randint(-3, 3)))
            d.line([x, y, nx, ny], fill=(255, 224, 232, 255))
            x, y = nx, ny
    if material == "copper" and min(width, height) >= 6:
        d.line([1, height // 2, width - 2, height // 2], fill=shade(base, 34) + (255,))
    if edge and width > 2 and height > 2:
        strength = 1.0 if edge == "bevel" else 0.5
        d.line([1, 1, width - 2, 1], fill=shade(base, 40 * strength) + (255,))
        d.line([1, 1, 1, height - 2], fill=shade(base, 26 * strength) + (255,))
        d.line([1, height - 2, width - 2, height - 2], fill=shade(base, -26 * strength) + (255,))
        d.line([width - 2, 1, width - 2, height - 2], fill=shade(base, -18 * strength) + (255,))
        d.rectangle([0, 0, width - 1, height - 1], outline=shade(base, -46 * strength) + (255,))
    if rivets and width >= 16 and height >= 16:
        for x in (4, width - 6):
            for y in (4, height - 6):
                d.rectangle([x, y, x + 1, y + 1], fill=shade(base, -36) + (255,))
                d.point((x, y), fill=shade(base, 62) + (255,))
    # a few scratches and stains, so large plates are not flat
    for _ in range(width * height // 180 if material in ("metal", "trim", "bronze", "flat") else 0):
        x, y = rng.randint(2, max(2, width - 3)), rng.randint(2, max(2, height - 3))
        if x < width and y < height:
            stain = (16, 4, -8) if material == "bronze" or rng.random() < 0.35 else (18, 18, 18)
            image.putpixel((x, y), tuple(max(0, min(255, c + s)) for c, s in zip(base, stain)) + (255,))
    return image


def face_size(element, face):
    a, b = FACES[face]
    return tuple(max(1, int(math.ceil((element["to"][i] - element["from"][i]) * PPU - 1e-6))) for i in (a, b))


def bake(models):
    """Paints one atlas for all the given element lists. Returns the atlas and, per model, the elements as model JSON."""
    # faces with the same material and size share a patch
    keys = sorted({(e["material"], *face_size(e, f)) for elements in models.values() for e in elements for f in FACES},
                  key=lambda k: (-k[2], -k[1], k[0]))
    size = 64
    while True:
        spots, x, y, row = {}, 0, 0, 0
        for key in keys:
            _, w, h = key
            if x + w > size:
                x, y, row = 0, y + row, 0
            spots[key] = (x, y)
            x, row = x + w, max(row, h)
        if y + row <= size and max(k[1] for k in keys) <= size:
            break
        size *= 2
    atlas = Image.new("RGBA", (size, size))
    for key, spot in spots.items():
        material, w, h = key
        atlas.paste(patch(material, w, h, random.Random(f"{material}{w}x{h}")), spot)
    unit = 16 / size
    result = {}
    for name, elements in models.items():
        out = []
        for e in elements:
            faces = {}
            for f in FACES:
                w, h = face_size(e, f)
                x, y = spots[(e["material"], w, h)]
                faces[f] = {"uv": [x * unit, y * unit, (x + w) * unit, (y + h) * unit], "texture": "#atlas"}
            element = {"from": [round(v, 3) for v in e["from"]], "to": [round(v, 3) for v in e["to"]], "faces": faces}
            if e["glows"]:
                element["light_emission"] = 15
            if e["rotate"]:
                element["rotation"] = e["rotate"]
            out.append(element)
        result[name] = out
    return atlas, result


# ---- the drill: same size as before, emitter toward -z

def octagon(z0, z1, radius, material, glows=False):
    """Two crossed slabs, which read as a rounded collar around the barrel axis."""
    cut = radius * 0.3
    return [box([8 - radius, 8 - radius + cut, z0], [8 + radius, 8 + radius - cut, z1], material, glows),
            box([8 - radius + cut, 8 - radius, z0 + 0.02], [8 + radius - cut, 8 + radius, z1 - 0.02], material, glows)]


def drill():
    e = []
    # emitter: a glowing rod caged by four rails, with claws around its root
    e.append(box([7.45, 7.45, 0.35], [8.55, 8.55, 3], "cyan", True))
    for x, y in ((6.7, 6.7), (8.9, 6.7), (6.7, 8.9), (8.9, 8.9)):
        e.append(box([x, y, 0.25], [x + 0.4, y + 0.4, 3], "steel"))
    e += [box([6.6, 6.6, 0], [9.4, 7.15, 0.55], "trim"), box([6.6, 8.85, 0], [9.4, 9.4, 0.55], "trim"),
          box([6.6, 7.15, 0], [7.15, 8.85, 0.55], "trim"), box([8.85, 7.15, 0], [9.4, 8.85, 0.55], "trim")]
    e += [box([5.8, 7.55, 1.9], [6.7, 8.45, 3], "bronze"), box([9.3, 7.55, 1.9], [10.2, 8.45, 3], "bronze"),
          box([7.55, 9.3, 1.9], [8.45, 10.2, 3], "bronze"), box([7.55, 5.8, 1.9], [8.45, 6.7, 3], "bronze")]
    e += [box([5.8, 7.7, 1.6], [6.25, 8.3, 1.9], "steel"), box([9.75, 7.7, 1.6], [10.2, 8.3, 1.9], "steel")]
    # head with a hazard band
    e += octagon(3, 3.6, 2.0, "trim")
    e += octagon(3.6, 5.6, 2.6, "metal")
    e += octagon(4.15, 4.95, 2.72, "hazard")
    e += [box([7.2, 10.55, 3.9], [8.8, 11.1, 4.6], "trim"), box([7.65, 11.1, 4.1], [8.35, 11.7, 4.45], "dark")]
    # copper coil
    e.append(box([6.4, 6.4, 5.6], [9.6, 9.6, 9.2], "black"))
    for i in range(5):
        z = 5.75 + i * 0.68
        e += octagon(z, z + 0.42, 2.4, "copper")
    e += [box([5.2, 7.45, 5.2], [5.75, 8.55, 9.6], "trim"), box([10.25, 7.45, 5.2], [10.8, 8.55, 9.6], "trim")]
    # middle housing with vents
    e += octagon(9.2, 10, 2.5, "bronze")
    e += [box([5.3, 7, 9.25], [5.5, 9, 9.95], "vent"), box([10.5, 7, 9.25], [10.7, 9, 9.95], "vent")]
    # glass chamber with the red core
    e.append(box([7.05, 7.05, 10], [8.95, 8.95, 12.6], "red", True))
    for z in (10.15, 12.15):
        e.append(box([6.8, 6.8, z], [9.2, 9.2, z + 0.3], "dark"))
    for x, y in ((5.75, 5.75), (9.85, 5.75), (5.75, 9.85), (9.85, 9.85)):
        e.append(box([x, y, 10], [x + 0.4, y + 0.4, 12.6], "steel"))
    e += [box([6.15, 10.05, 10], [9.85, 10.15, 12.6], "glass"), box([5.85, 6.15, 10], [5.95, 9.85, 12.6], "glass"),
          box([10.05, 6.15, 10], [10.15, 9.85, 12.6], "glass"), box([5.9, 5.6, 10], [10.1, 6.3, 12.6], "bronze")]
    e += [box([10.12, 5.7, 10.6], [10.28, 6.2, 12.1], "hazard"), box([5.72, 5.7, 10.6], [5.88, 6.2, 12.1], "hazard")]
    e += octagon(12.6, 13, 2.5, "bronze")
    # battery pack
    e.append(box([4.8, 5, 13], [11.2, 11.2, 16], "metal"))
    for x0, x1 in ((4.8, 5.9), (10.1, 11.2)):
        e.append(box([x0, 11.2, 13], [x1, 11.4, 16], "trim"))
    e += [box([5.9, 11.2, 13], [10.1, 11.4, 13.7], "trim"), box([5.9, 11.2, 15.3], [10.1, 11.4, 16], "trim"),
          box([6.4, 11.2, 13.9], [9.6, 11.25, 15.1], "black"), box([8.4, 11.2, 15.35], [9.8, 11.55, 15.9], "gold")]
    e += [box([11.2, 8.9, 13.3], [11.6, 10.3, 14.6], "gold"), box([4.4, 8.9, 13.3], [4.8, 10.3, 14.6], "gold")]
    for x in (11.2, 4.65):
        e.append(box([x, 6, 13.4], [x + 0.15, 7.9, 15.6], "black"))
        for i in range(4):
            e.append(box([x - 0.05, 6.2, 13.65 + i * 0.5], [x + 0.2, 7.7, 13.9 + i * 0.5], "gold"))
    e.append(box([5.4, 6.4, 16], [10.6, 9.8, 16.05], "vent"))
    # carry handle
    e += [box([7.55, 10.3, 6.1], [8.45, 12, 6.6], "trim"), box([7.55, 10.3, 9.3], [8.45, 12, 9.8], "trim"),
          box([7.4, 11.5, 6.2], [8.6, 12.2, 9.7], "black"), box([7.25, 11.55, 6.9], [8.75, 12.15, 9], "grip")]
    # lower rail and foregrip
    e.append(box([6.6, 5.1, 8.6], [9.4, 6, 13], "dark"))
    e.append(box([6.85, 5.3, 5.2], [9.15, 5.9, 7], "trim"))
    for i in range(6):
        y = 2.5 + i * 0.47
        inset = 0.0 if i % 2 == 0 else 0.12
        e.append(box([7.2 + inset, y, 5.55 + inset], [8.8 - inset, y + 0.47, 6.65 - inset], "grip"))
    e.append(box([7, 2.1, 5.35], [9, 2.5, 6.85], "trim"))
    # pistol grip, raked back, with trigger and guard
    e += [box([7.15, 4.2, 11], [8.85, 5.4, 12.35], "grip"), box([7.1, 3, 11.3], [8.9, 4.2, 12.7], "grip"),
          box([7.15, 1.9, 11.6], [8.85, 3, 13], "grip"), box([6.95, 1.5, 11.6], [9.05, 1.9, 13.2], "bronze")]
    e += [box([7.75, 4, 10.25], [8.25, 5.2, 10.6], "copper"), box([7.6, 3.1, 9.4], [8.4, 3.5, 11.4], "dark"),
          box([7.6, 3.5, 9.4], [8.4, 5.2, 9.8], "dark")]
    return e


# ---- the dock: front faces north, so a viewer has +x on their left

def profile(z):
    """Height of the cradle walls: flat at the front, a ramp, flat at the back."""
    return 8.0 + max(0.0, min(1.0, (z - 4.0) / 8.0)) * 4.5


def dock():
    e = [box([0.25, 0, 0.25], [15.75, 0.5, 15.75], "black"), box([0, 0.5, 0], [16, 1.6, 16], "metal"),
         box([0.6, 1.6, 0.6], [15.4, 2, 15.4], "dark")]
    for x in (0, 13.6):
        for z in (0, 13.6):
            e.append(box([x, 1.6, z], [x + 2.4, 2.3, z + 2.4], "trim"))
    e.append(box([1, 2, 1], [15, 6, 15], "metal"))
    # floor of the channel, with guide rails and contact pads
    e.append(box([5.5, 6, 1.6], [10.5, 6.25, 13.5], "black"))
    for x in (5.7, 10.0):
        e.append(box([x, 6.25, 1.6], [x + 0.3, 6.45, 13.5], "trim"))
    for z in (4.0, 9.0):
        e.append(box([7.2, 6.25, z], [8.8, 6.4, z + 1.2], "gold"))
    # back stop
    e += [box([4.5, 6, 13.5], [11.5, 12.5, 15], "metal"), box([4.5, 12.5, 13.3], [11.5, 13.2, 15], "trim"),
          box([6, 7.5, 13.4], [10, 11.3, 13.5], "vent")]
    angle = -math.degrees(math.atan2(4.5, 8.0))
    length = math.hypot(4.5, 8.0)
    for x0, x1, lip in ((1, 4.5, 3.4), (11.5, 15, 11.5)):
        for i in range(56):
            z = 1.0 + i * 0.25
            e.append(box([x0, 6, z], [x1, profile(z), z + 0.25], "flat"))
        # outer panel and the three trim caps that make the wall read as one smooth piece
        panel_x = (x0 - 0.1, x0) if x0 < 8 else (x1, x1 + 0.1)
        e.append(box([panel_x[0], 2.6, 11.8], [panel_x[1], 11.6, 14.8], "metal"))
        e.append(box([lip, 8, 1], [lip + 1.1, 8.7, 4], "trim"))
        e.append(box([lip, 8, 4], [lip + 1.1, 8.7, 4 + length], "trim",
                     rotate={"origin": [lip, 8, 4], "axis": "x", "angle": round(angle, 3)}))
        e.append(box([lip, 12.5, 11.9], [lip + 1.1, 13.2, 15], "trim"))
    # copper ribs over the shoulders
    for i in range(10):
        z = 1.9 + i * 1.02
        top = profile(z + 0.3) + 0.45
        for outer, inner in ((0.15, 1.0), (15.0, 15.85)):
            e.append(box([outer, 3, z], [inner, top, z + 0.6], "copper"))
        e.append(box([1, top - 0.55, z], [3.1, top, z + 0.6], "copper"))
        e.append(box([12.9, top - 0.55, z], [15, top, z + 0.6], "copper"))
    for x0, x1 in ((0.05, 1.0), (15.0, 15.95)):
        e.append(box([x0, 2.6, 1.5], [x1, 3.4, 11.8], "trim"))
    # corner caps
    for x in (0.6, 12.4):
        e.append(box([x, 2, 0.3], [x + 3, 3, 1.4], "trim"))
        e.append(box([x, 13.2, 12.8], [x + 3, 13.6, 15.4], "trim"))
        e.append(box([x, 6, 14.9], [x + 3, 13.2, 15.4], "metal"))
    # battery display, lamp sockets and vents
    e += [box([6.9, 2.3, 0.75], [14.1, 5.9, 1], "black"),
          box([6.6, 5.35, 0.4], [14.4, 6.05, 1], "trim"), box([6.6, 2.15, 0.4], [14.4, 2.85, 1], "trim"),
          box([13.7, 2.85, 0.4], [14.4, 5.35, 1], "trim"), box([6.6, 2.85, 0.4], [7.3, 5.35, 1], "trim"),
          box([6.2, 3.4, 0.55], [6.6, 4.8, 1], "steel"),
          box([1.9, 2.6, 0.65], [3.3, 5.4, 1], "trim"), box([2.1, 2.9, 0.6], [3.1, 5.1, 0.65], "black"),
          box([3.8, 2.6, 0.65], [5.2, 5.4, 1], "trim"), box([4.0, 2.9, 0.6], [5.0, 5.1, 0.65], "black"),
          box([6, 0.75, -0.02], [10, 1.35, 0], "vent")]
    for y in (3.0, 3.75, 4.5):
        for x in (15.0, 0.75):
            e.append(box([x, y, 12.4], [x + 0.25, y + 0.45, 14.4], "gold"))
    e.append(box([4, 3, 15], [12, 5.2, 15.2], "vent"))
    return e


def dock_parts():
    """The pieces the block state adds: the four gauge bars, the two lamps and a docked battery."""
    parts = {}
    for level in range(1, 5):
        x = 13.2 - level * 1.45
        parts[f"dock_bar_{level}"] = [box([x, 3.15, 0.5], [x + 1.05, 5.05, 0.75], "cyan", True)]
    # a battery pack lying in the cradle, its cells in the color of its tier
    for tier, cells in enumerate(("cyan", "cell_2", "cell_3", "cell_4"), 1):
        parts[f"dock_battery_{tier}"] = [box([5.9, 6.45, 3.0], [10.1, 9.2, 12.0], "dark"),
                                         box([5.8, 6.45, 4.0], [10.2, 9.35, 4.8], "gold"),
                                         box([5.8, 6.45, 10.2], [10.2, 9.35, 11.0], "gold"),
                                         box([6.8, 9.2, 5.6], [9.2, 9.45, 9.4], cells, True),
                                         box([6.5, 7.0, 12.0], [7.4, 8.4, 12.6], "copper"),
                                         box([8.6, 7.0, 12.0], [9.5, 8.4, 12.6], "copper")]
    parts["dock_lamp_charging"] = [box([4.15, 3.05, 0.4], [4.85, 4.95, 0.6], "lamp", True)]
    parts["dock_lamp_full"] = [box([2.25, 3.05, 0.4], [2.95, 4.95, 0.6], "cyan", True)]
    return parts


# ---- the assembly table: the dock's sibling, front faces north

def table():
    # the dock's plinth and corner feet
    e = [box([0.25, 0, 0.25], [15.75, 0.5, 15.75], "black"), box([0, 0.5, 0], [16, 1.6, 16], "metal"),
         box([0.6, 1.6, 0.6], [15.4, 2, 15.4], "dark")]
    for x in (0, 13.6):
        for z in (0, 13.6):
            e.append(box([x, 1.6, z], [x + 2.4, 2.3, z + 2.4], "trim"))
    e.append(box([1, 2, 1], [15, 8, 15], "metal"))
    # sunken work bed with guide rails and contact pads
    e.append(box([4.6, 8, 1.6], [11.4, 8.25, 14.4], "black"))
    for x in (4.8, 10.9):
        e.append(box([x, 8.25, 1.6], [x + 0.3, 8.45, 14.4], "trim"))
    for z in (3.6, 7.4, 11.2):
        e.append(box([7.2, 8.25, z], [8.8, 8.4, z + 1.2], "gold"))
    # raised sides with trim caps, and end stops
    for x0, x1, lip in ((1, 4.6, 3.5), (11.4, 15, 11.4)):
        e.append(box([x0, 8, 1], [x1, 10.2, 15], "flat"))
        e.append(box([lip, 10.2, 1], [lip + 1.1, 10.9, 15], "trim"))
    e += [box([4.6, 8, 1], [11.4, 9, 1.6], "trim"), box([4.6, 8, 14.4], [11.4, 10.2, 15], "trim")]
    # copper ribs over the shoulders, as on the dock
    for i in range(10):
        z = 1.9 + i * 1.02
        for outer, inner in ((0.15, 1.0), (15.0, 15.85)):
            e.append(box([outer, 3, z], [inner, 10.65, z + 0.6], "copper"))
        e.append(box([1, 10.1, z], [3.5, 10.65, z + 0.6], "copper"))
        e.append(box([12.5, 10.1, z], [15, 10.65, z + 0.6], "copper"))
    for x0, x1 in ((0.05, 1.0), (15.0, 15.95)):
        e.append(box([x0, 2.6, 1.5], [x1, 3.4, 14.5], "trim"))
    # two thick emitters at the back corners, aimed over the bed
    for x, inward in ((1.0, 1), (12.2, -1)):
        near = x + 2.8 if inward > 0 else x
        e += [box([x, 10.2, 11.6], [x + 2.8, 11.2, 14.8], "trim"), box([x + 0.4, 11.2, 12], [x + 2.4, 14.2, 14.4], "metal")]
        for i in range(3):
            e.append(box([x + 0.2, 11.5 + i * 0.85, 11.8], [x + 2.6, 11.95 + i * 0.85, 14.6], "copper"))
        e.append(box([x + 0.1, 14.2, 11.7], [x + 2.7, 15.6, 14.7], "trim"))
        tip = sorted((near, near + inward * 1.2))
        e.append(box([tip[0], 14.4, 12.6], [tip[1], 15.4, 13.8], "dark"))
        end = sorted((near + inward * 1.2, near + inward * 1.8))
        e.append(box([end[0], 14.6, 12.85], [end[1], 15.2, 13.55], "cyan", True))
    for x in (0.6, 12.4):
        e.append(box([x, 2, 0.3], [x + 3, 3, 1.4], "trim"))
        e.append(box([x, 2, 14.6], [x + 3, 3, 15.7], "trim"))
    # front panel framed like the battery gauge, showing a drill schematic (high x is the viewer's left)
    e += [box([2.6, 3.2, 0.75], [13.4, 7.4, 1], "black"),
          box([2.2, 7.1, 0.4], [13.8, 7.8, 1], "trim"), box([2.2, 2.8, 0.4], [13.8, 3.5, 1], "trim"),
          box([13.1, 3.5, 0.4], [13.8, 7.1, 1], "trim"), box([2.2, 3.5, 0.4], [2.9, 7.1, 1], "trim")]
    for x0, y0, x1, y1 in ((11, 5.1, 12.4, 5.5), (9.6, 4.6, 11, 6), (6.4, 4.9, 9.6, 5.7), (4, 4.5, 6.4, 6.2),
                           (5.2, 3.9, 6, 4.5), (7.4, 4.1, 8, 4.9), (7, 6.1, 9, 6.5)):
        e.append(box([x0, y0, 0.6], [x1, y1, 0.75], "cyan", True))
    for y in (3.6, 4.35, 5.1):
        for x in (15.0, 0.75):
            e.append(box([x, y, 6.5], [x + 0.25, y + 0.45, 9.5], "gold"))
    e.append(box([4, 3.5, 15], [12, 6.5, 15.2], "vent"))
    return e


def generator(lit):
    """The dock's plinth under a firebox: a grille in front, copper coils on the sides and a capped flue at the back."""
    e = [box([0.25, 0, 0.25], [15.75, 0.5, 15.75], "black"), box([0, 0.5, 0], [16, 1.6, 16], "metal"),
         box([0.6, 1.6, 0.6], [15.4, 2, 15.4], "dark")]
    for x in (0, 13.6):
        for z in (0, 13.6):
            e.append(box([x, 1.6, z], [x + 2.4, 2.3, z + 2.4], "trim"))
    e += [box([1, 2, 1], [15, 11, 15], "metal"), box([0.8, 11, 0.8], [15.2, 12, 15.2], "trim"),
          box([2.5, 12, 2.5], [13.5, 12.4, 8], "vent")]
    # the firebox door, framed, with bars over the fire
    e.append(box([3.6, 3.4, 0.75], [12.4, 8.6, 1], "ember" if lit else "black", lit))
    e += [box([3, 8.6, 0.4], [13, 9.4, 1], "trim"), box([3, 2.6, 0.4], [13, 3.4, 1], "trim"),
          box([3, 3.4, 0.4], [3.6, 8.6, 1], "trim"), box([12.4, 3.4, 0.4], [13, 8.6, 1], "trim")]
    for x in (5.2, 7.0, 8.8, 10.6):
        e.append(box([x, 3.4, 0.5], [x + 0.35, 8.6, 0.75], "dark"))
    e.append(box([6.5, 9.7, 0.6], [9.5, 10.5, 1], "cyan" if lit else "black", lit))
    # copper coils on both sides between trim rails
    for i in range(9):
        z = 2.4 + i * 1.25
        for x0, x1 in ((0.15, 1.0), (15.0, 15.85)):
            e.append(box([x0, 3.4, z], [x1, 10, z + 0.7], "copper"))
    for x0, x1 in ((0.05, 1.0), (15.0, 15.95)):
        e += [box([x0, 2.6, 1.6], [x1, 3.4, 14], "trim"), box([x0, 10, 1.6], [x1, 10.8, 14], "trim")]
    # the flue
    e += [box([5, 12, 9.5], [11, 12.8, 14.5], "trim"), box([5.8, 12.8, 10.2], [10.2, 15.2, 13.8], "metal"),
          box([5.4, 15.2, 9.8], [10.6, 15.9, 14.2], "trim"), box([6.4, 15.9, 10.8], [9.6, 16, 13.2], "black")]
    for y in (3.8, 5.0, 6.2):
        e.append(box([5, y, 15], [11, y + 0.6, 15.2], "gold"))
    return e


# ---- the wireless charger: a tesla coil on the dock's plinth

def ring(y0, y1, radius, material, glows=False):
    """octagon() turned upright: a rounded collar around the vertical axis."""
    out = []
    for e in octagon(y0, y1, radius, material, glows):
        a, b = e["from"], e["to"]
        out.append(box([a[0], a[2], a[1]], [b[0], b[2], b[1]], material, glows))
    return out


def wireless(status):
    """One model per status; the gauge bars are separate parts."""
    on = status == "charging"

    def lit(material):
        return (material, True) if on else ("off", False)

    e = [box([0.25, 0, 0.25], [15.75, 0.5, 15.75], "black"), box([0, 0.5, 0], [16, 1.6, 16], "metal"),
         box([0.6, 1.6, 0.6], [15.4, 2, 15.4], "dark")]
    for x in (0, 13.6):
        for z in (0, 13.6):
            e.append(box([x, 1.6, z], [x + 2.4, 2.3, z + 2.4], "trim"))
    e += [box([1.2, 2, 1.2], [14.8, 6.2, 14.8], "metal"), box([1, 6.2, 1], [15, 6.9, 15], "trim")]
    e += [box([2.6, 2.7, 0.75], [13.4, 5.9, 1.2], "black"),
          box([2.2, 5.6, 0.4], [13.8, 6.2, 1.2], "trim"), box([2.2, 2.2, 0.4], [13.8, 2.9, 1.2], "trim"),
          box([13.1, 2.9, 0.4], [13.8, 5.6, 1.2], "trim"), box([2.2, 2.9, 0.4], [2.9, 5.6, 1.2], "trim")]
    for level in range(1, 5):
        x = 13.0 - level * 1.45
        e.append(box([x, 3.25, 0.55], [x + 1.05, 5.25, 0.75], "off"))
    red = status != "idle"
    e.append(box([4.9, 3.3, 0.45], [5.6, 5.2, 0.75], "lamp" if red else "off", red))
    e.append(box([3.4, 3.3, 0.45], [4.1, 5.2, 0.75], "off" if red else "cyan", not red))
    for y in (2.9, 3.8, 4.7):
        for x in (14.8, 0.95):
            e.append(box([x, y, 6.5], [x + 0.25, y + 0.45, 9.5], "gold"))
    e.append(box([3.4, 6.9, 3.4], [12.6, 7.4, 12.6], "dark"))
    for x in (1.5, 12.3):
        for z in (1.5, 12.3):
            cx, cz = x + 1.1, z + 1.1
            e.append(box([x, 6.9, z], [x + 2.2, 9.6, z + 2.2], "bronze"))
            e.append(box([x - 0.15, 7.7, z - 0.15], [x + 2.35, 8.2, z + 2.35], "copper"))
            e.append(box([x - 0.15, 8.6, z - 0.15], [x + 2.35, 9.1, z + 2.35], "copper"))
            material, glows = lit("cyan")
            e.append(box([cx - 0.55, 9.6, cz - 0.55], [cx + 0.55, 10.2, cz + 0.55], material, glows))
    material, glows = lit("cyan")
    e += ring(7.4, 8.1, 3.4, "trim")
    e.append(box([6.6, 8.1, 6.6], [9.4, 12.2, 9.4], material, glows))
    for i in range(5):
        y = 8.35 + i * 0.78
        e += ring(y, y + 0.42, 2.25, "copper")
    for x, z in ((5.45, 5.45), (10.05, 5.45), (5.45, 10.05), (10.05, 10.05)):
        e.append(box([x, 8.1, z], [x + 0.5, 12.2, z + 0.5], "steel"))
    e += ring(12.2, 12.8, 3.2, "bronze")
    e += ring(12.8, 14.0, 4.5, "steel")
    e += ring(13.1, 13.7, 4.62, "hazard")
    material, glows = lit("violet")
    e += ring(14.0, 15.3, 2.0, material, glows)
    material, glows = lit("white")
    e.append(box([7.15, 15.3, 7.15], [8.85, 16, 8.85], material, glows))
    for x, z in ((3.9, 7.6), (11.5, 7.6), (7.6, 3.9), (7.6, 11.5)):
        e.append(box([x, 14.0, z], [x + 0.6, 15.0, z + 0.6], "trim"))
    return e


def wireless_parts():
    models = {f"wireless_charger_{status}": wireless(status) for status in ("idle", "charging", "no_power")}
    for level in range(1, 5):
        x = 13.0 - level * 1.45
        models[f"wireless_bar_{level}"] = [box([x, 3.25, 0.45], [x + 1.05, 5.25, 0.75], "cyan", True)]
    return models


# ---- augments: extra pieces stacked on the drill, one model per augment and tier

AUGMENT_TIERS = {"speed": 5, "fortune": 5, "capacity": 5, "range": 5, "width": 5, "height": 5, "depth": 5,
                 "efficiency": 5, "silk_touch": 1, "auto_smelt": 1}


def mirrored(element, axis=0):
    """The same box on the other side of the barrel axis."""
    start, end = list(element["from"]), list(element["to"])
    start[axis], end[axis] = 16 - element["to"][axis], 16 - element["from"][axis]
    return box(start, end, element["material"], element["glows"])


def pair(element, axis=0):
    return [element, mirrored(element, axis)]


def pips(count, x, y, z):
    """One small light per tier, in a row along the barrel, on both sides."""
    out = []
    for i in range(count):
        out += pair(box([x, y, z + i * 0.36], [x + 0.14, y + 0.22, z + i * 0.36 + 0.22], "white", True))
    return out


def augment(name, tier):
    """The pieces for one augment. Shapes step up at tiers 3 and 5; the lights give the exact tier."""
    level = 1 if tier < 3 else 2 if tier < 5 else 3
    e = []
    if name == "speed":
        for i in range(level + 1):
            z = 6.2 + i * 0.68
            e += octagon(z, z + 0.2, 2.58, "hot", True)
        e += pips(tier, 5.06, 8.0, 5.4)
    elif name == "fortune":
        e.append(box([6.96, 6.96, 10.05], [9.04, 9.04, 12.55], ["crimson", "violet", "sun"][level - 1], True))
        e += pips(tier, 5.7, 5.78, 10.25)
    elif name == "capacity":
        for x in [[7.4], [6.1, 8.7], [5.0, 7.4, 9.8]][level - 1]:
            e += [box([x, 11.4, 13.1], [x + 1.2, 12.6, 15.2], "gold"),
                  box([x - 0.06, 11.45, 13.7], [x + 1.26, 12.66, 14.6], "cyan", True),
                  box([x + 0.3, 11.7, 12.85], [x + 0.9, 12.3, 13.1], "trim")]
        for i in range(tier):
            e.append(box([6.2 + i * 0.75, 10.3, 16.05], [6.7 + i * 0.75, 10.8, 16.2], "white", True))
    elif name == "range":
        e += [box([7.6, 12.15, 7.0], [8.4, 12.7, 7.4], "trim"), box([7.6, 12.15, 8.5], [8.4, 12.7, 8.9], "trim"),
              box([7.35, 12.7, 6.6], [8.65, 13.8, 9.4], "dark"), box([7.6, 12.95, 6.45], [8.4, 13.55, 6.6], "cyan", True)]
        if level > 1:
            e.append(box([7.15, 12.55, 5.6], [8.85, 13.95, 6.45], "trim"))
        if level > 2:
            e.append(box([7.7, 13.8, 7.2], [8.3, 14.4, 8.8], "cyan", True))
        front = [-0.5, -1.1, -1.8][level - 1]
        for x in (6.72, 8.92):
            for y in (6.72, 8.92):
                e += [box([x, y, front], [x + 0.36, y + 0.36, 0.0], "steel"),
                      box([x - 0.04, y - 0.04, front - 0.3], [x + 0.4, y + 0.4, front], "cyan", True)]
        e += pips(tier, 7.2, 13.1, 7.2)
    elif name in ("width", "height"):
        out = [5.2, 4.5, 3.8][level - 1]
        arm = [box([out + 0.5, 7.7, 0.9], [6.65, 8.3, 1.45], "bronze"),
               box([out, 7.6, -0.5], [out + 0.5, 8.4, 1.5], "steel"),
               box([out + 0.06, 7.7, -0.95], [out + 0.56, 8.3, -0.5], "cyan", True)]
        lights = [box([out - 0.12, 7.9, -0.35 + i * 0.36], [out, 8.12, -0.13 + i * 0.36], "white", True)
                  for i in range(tier)]
        for piece in arm + lights:
            if name == "height":  # the same arm, turned from the side to the bottom
                (x0, y0, z0), (x1, y1, z1) = piece["from"], piece["to"]
                piece = box([y0, x0, z0], [y1, x1, z1], piece["material"], piece["glows"])
            e += pair(piece, 1 if name == "height" else 0)
    elif name == "depth":
        for i in range(level):
            r, z = 1.15 - i * 0.18, -0.75 - i * 0.75
            e += pair(box([8 - r, 8 - r, z], [8 + r, 8 - r + 0.28, z + 0.28], "violet", True), 1)
            e += pair(box([8 - r, 8 - r + 0.28, z], [8 - r + 0.28, 8 + r - 0.28, z + 0.28], "violet", True), 0)
            e.append(box([8 - r + 0.28, 8 - r + 0.28, z + 0.1], [8 + r - 0.28, 8 + r - 0.28, z + 0.18], "glass"))
        for i in range(tier):
            e.append(box([7.15 + i * 0.36, 6.4, 0.15], [7.37 + i * 0.36, 6.6, 0.4], "white", True))
    elif name == "efficiency":
        levels = level + 1
        for i in range(levels):
            y = 8 - (levels - 1) * 0.4 + i * 0.8 - 0.14
            e += pair(box([4.25, y, 9.15], [5.35, y + 0.28, 10.0], "frost", True))
        e += pips(tier, 4.11, 8.0 - (levels - 1) * 0.4 - 0.1, 9.15) if tier < 3 else pips(tier, 4.11, 7.9, 8.6)
    elif name == "silk_touch":
        e += octagon(0.62, 1.08, 1.85, "white", True)
        e += octagon(1.15, 1.35, 1.65, "white")
    elif name == "auto_smelt":
        for i in range(3):
            e.append(box([5.9 + i * 1.6, 6.7, 16.06], [6.9 + i * 1.6, 9.5, 16.18], "ember", True))
        for i in range(4):  # over the side grilles of the battery pack, where they are seen
            e += pair(box([4.45, 6.1, 13.63 + i * 0.5], [4.62, 7.8, 13.93 + i * 0.5], "ember", True))
        for i in range(4):
            e += pair(box([6.42, 5.2, 8.9 + i], [6.6, 5.85, 9.5 + i], "ember", True))
    return e


def augments():
    return {f"{name}_{tier}": augment(name, tier)
            for name, tiers in AUGMENT_TIERS.items() for tier in range(1, tiers + 1)}
