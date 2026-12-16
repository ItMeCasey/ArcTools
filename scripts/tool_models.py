"""The seven Arc tool models and the parts each chip adds, built to Casey's concepts in art/concepts.

Hafted tools and the rod stand along y; the grappling hook lies along z with its claws toward -z; the lantern stands on y=0."""
import math

from detail_models import box, MATERIALS

MATERIALS.setdefault("brass", ((206, 160, 62), 8, "bevel", True))
MATERIALS.setdefault("plasma", ((64, 216, 255), 8, "soft", False))
MATERIALS.setdefault("blade", ((138, 232, 255), 10, "soft", False))
MATERIALS.setdefault("gunmetal", ((66, 70, 82), 5, "bevel", True))
MATERIALS.setdefault("plate", ((96, 101, 114), 5, "bevel", False))

G = "plasma"


def post(y0, y1, r, mat, glows=False, x=8.0, z=8.0):
    """An octagonal section around an axis along y."""
    cut = r * 0.3
    return [box([x - r, y0, z - r + cut], [x + r, y1, z + r - cut], mat, glows),
            box([x - r + cut, y0 + 0.02, z - r], [x + r - cut, y1 - 0.02, z + r], mat, glows)]


def tube(z0, z1, r, mat, glows=False, x=8.0, y=8.0):
    """An octagonal section around an axis along z."""
    cut = r * 0.3
    return [box([x - r, y - r + cut, z0], [x + r, y + r - cut, z1], mat, glows),
            box([x - r + cut, y - r, z0 + 0.02], [x + r - cut, y + r, z1 - 0.02], mat, glows)]


def turned(parts, angle, origin, axis="z"):
    for p in parts:
        p["rotate"] = {"origin": list(origin), "axis": axis, "angle": angle}
    return parts


def mirror_x(parts):
    out = []
    for p in parts:
        q = dict(p, **{"from": [16 - p["to"][0], p["from"][1], p["from"][2]], "to": [16 - p["from"][0], p["to"][1], p["to"][2]]})
        if p.get("rotate"):
            r = p["rotate"]
            o = r["origin"]
            q["rotate"] = {"origin": [16 - o[0], o[1], o[2]], "axis": r["axis"],
                           "angle": r["angle"] if r["axis"] == "x" else -r["angle"]}
        out.append(q)
    return out


def both_faces(x0, y0, x1, y1, z_face, depth, mat, glows=False):
    """The same plate standing proud of the front and the back of something symmetric about z=8."""
    return [box([x0, y0, z_face - depth], [x1, y1, z_face], mat, glows),
            box([x0, y0, 16 - z_face], [x1, y1, 16 - z_face + depth], mat, glows)]


def rivets(points, z_face):
    out = []
    for x, y in points:
        out += both_faces(x - 0.25, y - 0.25, x + 0.25, y + 0.25, z_face, 0.18, "steel")
    return out


def housing(y0, y1, cross=False):
    """The block every head is built around: gunmetal, brass collars, and a caged plasma cell seen from both sides."""
    e = [box([5, y0, 5.6], [11, y1, 10.4], "gunmetal"),
         box([4.7, y1, 5.3], [11.3, y1 + 0.7, 10.7], "trim"), box([4.7, y0 - 0.7, 5.3], [11.3, y0, 10.7], "brass"),
         box([6, y1 + 0.7, 6.2], [10, y1 + 1.6, 9.8], "brass"), box([6.6, y1 + 1.6, 6.7], [9.4, y1 + 2.3, 9.3], "trim")]
    mid = (y0 + y1) / 2
    e += both_faces(6, y0 + 1, 10, y1 - 1, 5.6, 0.2, "black")
    if cross:
        e += both_faces(7.55, mid - 1.5, 8.45, mid + 1.5, 5.4, 0.2, G, True)
        e += both_faces(6.5, mid - 0.45, 7.55, mid + 0.45, 5.4, 0.2, G, True)
        e += both_faces(8.45, mid - 0.45, 9.5, mid + 0.45, 5.4, 0.2, G, True)
    else:
        e += both_faces(7, y0 + 1.5, 9, y1 - 1.5, 5.4, 0.2, G, True)
        e += both_faces(6.7, y0 + 1.15, 9.3, y0 + 1.75, 5.25, 0.35, "copper")
        e += both_faces(6.7, y1 - 1.75, 9.3, y1 - 1.15, 5.25, 0.35, "copper")
    e += both_faces(5.7, y0 + 0.7, 6.25, y1 - 0.7, 5.15, 0.45, "trim")
    e += both_faces(9.75, y0 + 0.7, 10.3, y1 - 0.7, 5.15, 0.45, "trim")
    e += rivets([(5.5, y0 + 0.6), (10.5, y0 + 0.6), (5.5, y1 - 0.6), (10.5, y1 - 0.6)], 5.6)
    return e


def haft(bottom, top):
    e = post(bottom + 8.5, top, 1.15, "gunmetal")
    e += post(top - 2.6, top - 1.6, 1.55, "brass")
    for y in (bottom + 12, bottom + 16.5):
        if y < top - 3:
            e += post(y, y + 0.55, 1.42, "copper")
    e += post(bottom + 8, bottom + 9.2, 1.6, "brass")
    for i in range(6):
        y = bottom + 1.4 + i * 1.1
        e += post(y, y + 1.1, 1.38 if i % 2 else 1.22, "grip")
    e += post(bottom, bottom + 1.4, 1.6, "brass")
    e += post(bottom - 1.2, bottom, 1.3, "trim")
    e += post(bottom - 1.7, bottom - 1.2, 0.8, G, True)
    return e


def pickaxe():
    e = haft(-13, 16) + housing(16, 24)
    arm = []
    # one arm toward -x in three falling sections, then mirrored
    for i, (length, angle, h) in enumerate(((4.6, 8, 3.0), (4.4, 20, 2.5), (4.0, 34, 1.9))):
        x1 = 5 - sum((4.6, 4.4, 4.0)[:i]) * 0.96
        y = 20.6 - (0, 0.65, 2.15)[i]
        sec = [box([x1 - length, y - h / 2, 6.6 + i * 0.12], [x1, y + h / 2, 9.4 - i * 0.12], "plate"),
               box([x1 - length + 0.2, y - h / 2 - 0.55, 7.3], [x1 - 0.2, y - h / 2 + 0.25, 8.7], G, True)]
        if i == 0:
            sec += [box([x1 - length + 0.5, y + h / 2 - 0.5, 6.35], [x1, y + h / 2 + 0.35, 9.65], "brass"),
                    box([x1 - 1.6, y - 0.2, 6.3], [x1 - 0.9, y + 0.5, 6.6], "steel"), box([x1 - 1.6, y - 0.2, 9.4], [x1 - 0.9, y + 0.5, 9.7], "steel")]
        if i == 2:
            sec += [box([x1 - length - 1.6, y - h / 2 - 0.3, 7.35], [x1 - length, y + 0.1, 8.65], "blade", True),
                    box([x1 - length - 2.7, y - h / 2 - 0.15, 7.55], [x1 - length - 1.6, y - 0.45, 8.45], "blade", True)]
        arm += turned(sec, angle, (x1, y, 8))
    return e + arm + mirror_x(arm)


def axe():
    e = haft(-13, 16) + housing(16, 24)
    # poll behind, coil neck and a broad bit in front (+x)
    e += [box([2.4, 16.8, 5.9], [5, 23.2, 10.1], "plate"), box([1.4, 16.2, 5.6], [2.4, 23.8, 10.4], "gunmetal")]
    for i in range(3):
        e += [box([11 + i * 0.75, 18.4, 6.4], [11.5 + i * 0.75, 21.6, 9.6], "copper")]
    e += [box([11, 19.2, 7.2], [13.4, 20.8, 8.8], "dark")]
    for i, (lo, hi) in enumerate(((17.6, 22.6), (16.4, 23.9), (14.8, 25.4), (12.9, 26.9), (11.6, 27.8))):
        x = 13.3 + i * 1.3
        e += [box([x, lo, 6.6 + i * 0.16], [x + 1.3, hi, 9.4 - i * 0.16], "plate")]
    e += [box([19.8, 11.0, 7.45], [21.0, 28.4, 8.55], "blade", True), box([21.0, 12.4, 7.65], [21.9, 27.0, 8.35], "blade", True),
          box([17.2, 27.8, 7.55], [19.8, 28.5, 8.45], G, True), box([17.2, 10.9, 7.55], [19.8, 11.6, 8.45], G, True)]
    e += both_faces(13.6, 19.7, 18.6, 20.3, 6.75, 0.2, "steel")
    # copper line down the haft
    e += [box([9.15, 4, 7.6], [9.95, 14.5, 8.4], "copper"), box([8.9, 3.2, 7.4], [10.2, 4.2, 8.6], "brass")]
    return e


def shovel():
    e = haft(-11, 12)
    e += post(12, 13.6, 1.9, "brass") + [box([6.2, 13.6, 6], [9.8, 19, 10], "gunmetal")]
    e += both_faces(7.55, 14.5, 8.45, 22.5, 6, 0.55, "copper")
    e += both_faces(7.2, 13.9, 8.8, 15, 6, 0.75, "brass")
    e += [box([3.4, 16.5, 7], [12.6, 26, 9], "plate"), box([5, 26, 7.1], [11, 27.6, 8.9], "plate"), box([6.6, 27.6, 7.2], [9.4, 29, 8.8], "plate")]
    e += [box([2.4, 15.6, 6.4], [4.2, 26, 9.6], "gunmetal"), box([11.8, 15.6, 6.4], [13.6, 26, 9.6], "gunmetal"),
          box([2.4, 14.6, 6.2], [13.6, 16.5, 9.8], "trim")]
    e += rivets([(3.3, 17.6), (3.3, 20.8), (3.3, 24), (12.7, 17.6), (12.7, 20.8), (12.7, 24)], 6.4)
    edge = [box([2.6, 26, 7.3], [4.9, 28, 8.7], "blade", True), box([11.1, 26, 7.3], [13.4, 28, 8.7], "blade", True),
            box([4.2, 27.6, 7.4], [6.5, 29.5, 8.6], "blade", True), box([9.5, 27.6, 7.4], [11.8, 29.5, 8.6], "blade", True),
            box([5.9, 29, 7.45], [10.1, 30.8, 8.55], "blade", True), box([7.2, 30.8, 7.55], [8.8, 32, 8.45], "blade", True)]
    e += edge
    e += both_faces(5.2, 24.6, 10.8, 25.3, 7, 0.25, G, True)
    # D grip
    e += [box([3.6, -14.6, 7], [5.2, -10.4, 9], "trim"), box([10.8, -14.6, 7], [12.4, -10.4, 9], "trim"),
          box([3.6, -11.4, 7], [12.4, -10.2, 9], "gunmetal"), box([5.2, -14.2, 7.25], [10.8, -12.6, 8.75], "grip"),
          box([2.6, -14.4, 7.1], [3.6, -12.4, 8.9], "brass"), box([12.4, -14.4, 7.1], [13.4, -12.4, 8.9], "brass")]
    return e


def hoe():
    e = haft(-13, 17) + housing(17, 25, cross=True)
    e += [box([11, 19, 7], [12.2, 23, 9], "copper"), box([12.2, 15.5, 7.5], [13, 22, 8.5], "copper"), box([9, 15, 7.5], [13, 16, 8.5], "copper")]
    # neck to +x, then down to the comb of plasma tines
    e += [box([11, 22, 6.4], [19.6, 25, 9.6], "plate"), box([13.4, 21.7, 6.1], [16.4, 25.3, 9.9], "brass")]
    e += both_faces(14.4, 23, 15.4, 24.2, 6.1, 0.2, G, True)
    e += turned([box([19, 17.8, 6.6], [22, 25, 9.4], "gunmetal")], 14, (19.6, 24, 8))
    e += [box([20.4, 15.6, 6.3], [23.6, 18.2, 9.7], "brass")]
    e += [box([17.4, 19.6, 6.9], [19.2, 22, 9.1], "brass"), box([14.4, 19.6, 7], [16.2, 22, 9], "brass")]
    for x, top, drop in ((21.2, 15.6, 6.2), (17.7, 19.6, 4.6), (14.7, 19.6, 3.6)):
        e += [box([x, top - drop, 7.3], [x + 1.3, top, 8.7], "blade", True), box([x + 0.3, top - drop - 1.3, 7.5], [x + 1.0, top - drop, 8.5], "blade", True)]
    return e


def rod():
    e = []
    e += post(-16, -15, 1.5, "trim") + post(-15, -13.8, 1.7, G, True) + post(-13.8, -12.4, 1.9, "brass")
    for i in range(7):
        y = -12.4 + i * 1.2
        e += post(y, y + 1.2, 1.6 if i % 2 else 1.42, "grip")
    e += post(-4, -2.6, 1.95, "brass")
    # the motor reel, hanging off the +x side
    e += [box([6.2, -2.6, 6.2], [9.8, 6, 9.8], "gunmetal"), box([9.8, -2, 5], [15.4, 5.4, 11], "gunmetal"),
          box([9.5, 5.4, 4.7], [15.7, 6.3, 11.3], "brass"), box([9.5, -2.9, 4.7], [15.7, -2, 11.3], "trim")]
    for i in range(5):
        e += [box([10.6, -0.9 + i * 1.15, 4.3], [14.6, -0.3 + i * 1.15, 11.7], "copper")]
    e += [box([15.4, 0, 6.6], [15.7, 3.6, 9.4], "black"), box([15.7, 0.6, 7.2], [15.9, 3, 8.8], G, True)]
    e += [box([15.7, 4.2, 7.6], [17.6, 4.9, 8.4], "steel"), box([16.8, 4.9, 7.5], [17.8, 7, 8.5], "brass")]
    # the blank, in three thinning sections with brass joints and line guides
    for y0, y1, r in ((6, 14.5, 1.25), (14.5, 22.5, 0.95), (22.5, 29.5, 0.7)):
        e += post(y0, y1, r, "gunmetal") + post(y0, y0 + 1.3, r + 0.4, "brass")
        e += [box([8 + r, y1 - 2.2, 7.4], [9.9 + r, y1 - 1.2, 8.6], "copper")]
    e += [box([5.6, 28.6, 7], [10.4, 29.8, 9], "trim"), box([5.6, 29.8, 7], [6.7, 32, 9], "trim"), box([9.3, 29.8, 7], [10.4, 32, 9], "trim"),
          box([6.7, 29.8, 7.3], [9.3, 31.2, 8.7], G, True), box([5.3, 30, 6.7], [7, 31.3, 9.3], "copper"), box([9, 30, 6.7], [10.7, 31.3, 9.3], "copper")]
    e += [box([9.85, 3.5, 7.8], [10.25, 29, 8.2], G, True)]
    return e


def bobber():
    """Hangs from the tip while the rod is not cast."""
    e = [box([11.4, 17.6, 7.8], [11.8, 30.4, 8.2], G, True), box([10.7, 16.6, 7.3], [12.5, 17.6, 8.7], "trim"),
         box([10, 15.6, 6.4], [13.2, 16.6, 9.6], "brass"), box([10.3, 12.2, 6.7], [12.9, 15.6, 9.3], G, True),
         box([10, 11.2, 6.4], [13.2, 12.2, 9.6], "brass"), box([10.9, 10, 7.3], [12.3, 11.2, 8.7], "trim")]
    for x, z in ((9.95, 6.35), (12.55, 6.35), (9.95, 8.95), (12.55, 8.95)):
        e.append(box([x, 12.2, z], [x + 0.7, 15.6, z + 0.7], "gunmetal"))
    return e


def claw(z_root, spread, reach, y=10.0):
    """Two jaws and a center spike, pointing toward -z."""
    e = []
    jaw = [box([8 - 0.8, y + 1.6, z_root - reach * 0.55], [8 + 0.8, y + 2.9, z_root], "plate"),
           box([8 - 0.65, y + 2.0, z_root - reach], [8 + 0.65, y + 3.0, z_root - reach * 0.5], G, True),
           box([8 - 0.55, y + 0.5, z_root - reach - 0.2], [8 + 0.55, y + 3.0, z_root - reach + 1.0], "blade", True)]
    e += turned(jaw, spread, (8, y + 2, z_root), "x")
    low = [dict(p, **{"from": [p["from"][0], 2 * y - p["to"][1], p["from"][2]], "to": [p["to"][0], 2 * y - p["from"][1], p["to"][2]], "rotate": None}) for p in jaw]
    e += turned(low, -spread, (8, y - 2, z_root), "x")
    e += tube(z_root - reach - 1.5, z_root, 0.55, "steel", y=y) + tube(z_root - reach - 2.6, z_root - reach - 1.5, 0.3, "blade", True, y=y)
    return e


def grappling_hook():
    y = 10.0
    e = claw(-1.0, -22, 6.0)
    e += tube(-1, 0.4, 2.5, "brass", y=y) + tube(0.4, 7.2, 2.15, "gunmetal", y=y)
    for x0, x1 in ((5.7, 5.95), (10.05, 10.3)):
        e += [box([x0, y - 0.35, 1.2], [x1, y + 0.35, 5.6], G, True)]
    e += tube(7.2, 8.6, 2.75, "brass", y=y)
    e += tube(8.6, 13.4, 1.4, "black", y=y)
    for i in range(6):
        e += tube(8.8 + i * 0.77, 9.3 + i * 0.77, 2.2, G if i % 2 else "copper", i % 2 == 1, y=y)
    e += tube(13.4, 14.9, 2.75, "brass", y=y)
    e += [box([6.2, 7.8, 14.9], [9.8, 12.4, 19.4], "gunmetal"), box([7.2, 12.4, 16.6], [8.8, 14.2, 17.4], "copper"),
          box([7.2, 13.4, 17.4], [8.8, 14.2, 19.2], "copper"), box([6, 8.6, 17.6], [6.2, 9.4, 18.6], "steel"), box([9.8, 8.6, 17.6], [10, 9.4, 18.6], "steel")]
    e += [box([7.3, 12.3, 3.2], [8.7, 13.1, 9], "copper")]
    # underslung motor
    e += [box([6.6, 5.4, 1.4], [9.4, 7.9, 9.6], "dark")]
    for i in range(5):
        e += [box([6.3, 5.1, 3 + i * 0.95], [9.7, 7.6, 3.5 + i * 0.95], "copper")]
    e += [box([7.5, 3.3, 10.2], [8.5, 3.9, 15], "gunmetal"), box([7.5, 3.9, 10.2], [8.5, 7.9, 10.8], "gunmetal"), box([7.7, 5, 12.3], [8.3, 7.9, 12.9], "copper")]
    grip = [box([6.6, -1.6, 14.8], [9.4, 8.2, 19], "grip"), box([6.3, -2.6, 14.4], [9.7, -1.6, 19.5], "trim")]
    for i in range(4):
        grip.append(box([6.45, 0 + i * 1.8, 15.6], [9.55, 0.6 + i * 1.8, 18.2], "dark"))
    e += turned(grip, -18, (8, 8.2, 16.9), "x")
    return e


def grapple_head():
    """What flies on the end of the tether."""
    e = claw(9.0, -26, 5.0, y=8.0)
    e += tube(9, 11, 2.2, "brass") + tube(11, 13.6, 1.5, G, True) + tube(13.6, 15, 2.0, "trim")
    return e


def lantern():
    e = [box([3.4, 0, 3.4], [12.6, 0.7, 12.6], "brass"), box([2.9, 0.7, 2.9], [13.1, 4, 13.1], "gunmetal"), box([2.6, 4, 2.6], [13.4, 4.7, 13.4], "brass"),
         box([4, 4.7, 4], [12, 5.8, 12], "trim")]
    for a, b in (((5.6, 1.4, 2.7), (10.4, 3.3, 2.9)), ((5.6, 1.4, 13.1), (10.4, 3.3, 13.3)), ((2.7, 1.4, 5.6), (2.9, 3.3, 10.4)), ((13.1, 1.4, 5.6), (13.3, 3.3, 10.4))):
        e.append(box(list(a), list(b), "vent"))
    for a, b in (((5.4, 4.7, 2.3), (10.6, 6.3, 4)), ((5.4, 4.7, 12), (10.6, 6.3, 13.7)), ((2.3, 4.7, 5.4), (4, 6.3, 10.6)), ((12, 4.7, 5.4), (13.7, 6.3, 10.6))):
        e.append(box(list(a), list(b), "copper"))
    # the plasma core behind glass, caged by four posts
    e += post(5.8, 15.6, 2.1, G, True) + post(5.8, 6.8, 3.0, "plate") + post(14.6, 15.6, 3.0, "plate")
    for x, z in ((6.4, 6.4), (9.6, 6.4), (6.4, 9.6), (9.6, 9.6)):
        e.append(box([x - 0.45, 6.8, z - 0.45], [x + 0.45, 7.9, z + 0.45], "copper"))
    e += [box([4.3, 5.8, 4.1], [11.7, 15.6, 4.3], "glass"), box([4.3, 5.8, 11.7], [11.7, 15.6, 11.9], "glass"),
          box([4.1, 5.8, 4.3], [4.3, 15.6, 11.7], "glass"), box([11.7, 5.8, 4.3], [11.9, 15.6, 11.7], "glass")]
    for x, z in ((3.1, 3.1), (11.5, 3.1), (3.1, 11.5), (11.5, 11.5)):
        e.append(box([x, 4.7, z], [x + 1.4, 16.4, z + 1.4], "gunmetal"))
        for y in (7, 13):
            e.append(box([x - 0.25, y, z - 0.25], [x + 1.65, y + 1.2, z + 1.65], "copper"))
    e += [box([2.6, 16.4, 2.6], [13.4, 19.6, 13.4], "gunmetal"), box([2.3, 16.2, 2.3], [13.7, 16.9, 13.7], "brass"),
          box([4, 19.6, 4], [12, 20.5, 12], "trim"), box([5.2, 20.5, 5.2], [10.8, 21.1, 10.8], "plate")]
    for x, z in ((2.3, 2.3), (11.6, 2.3), (2.3, 11.6), (11.6, 11.6)):
        e.append(box([x, 18.6, z], [x + 2.1, 19.9, z + 2.1], "brass"))
    e += [box([4, 20.5, 7.2], [5.2, 26.4, 8.8], "gunmetal"), box([10.8, 20.5, 7.2], [12, 26.4, 8.8], "gunmetal"),
          box([4, 26.4, 7.2], [12, 27.8, 8.8], "gunmetal"), box([3.7, 20.4, 6.9], [5.5, 22.2, 9.1], "copper"), box([10.5, 20.4, 6.9], [12.3, 22.2, 9.1], "copper"),
          box([5.4, 26.2, 7], [6.4, 28, 9], "copper"), box([9.6, 26.2, 7], [10.6, 28, 9], "copper")]
    e += [box([7.6, 1.8, 2.55], [8.4, 2.6, 2.7], G, True)]
    return e


TOOLS = {"arc_pickaxe": pickaxe, "arc_axe": axe, "arc_shovel": shovel, "arc_hoe": hoe,
         "arc_grappling_hook": grappling_hook, "arc_fishing_rod": rod, "arc_lantern": lantern}


# ---- chip parts. Each tool gives the places its chips go; each chip owns a place and a shape.

def pips(x, y, z, tier, step=0.75):
    return [box([x + i * step, y, z], [x + i * step + 0.45, y + 0.45, z + 0.3], "white", True) for i in range(tier)]


def grow(tier):
    return 0 if tier < 3 else 1 if tier < 5 else 2


def hafted_chip(chip, t, bottom=-13, h0=16, h1=24):
    s = grow(t)
    top = h1 + 2.3
    mid = (h0 + h1) / 2
    e = []
    if chip == "speed":
        for i in range(3 + s):
            e += post(bottom + 10 + i * 0.95, bottom + 10.45 + i * 0.95, 1.85, G if s == 2 and i % 2 else "copper", s == 2 and i % 2 == 1)
        e += pips(6.4, bottom + 9.2, 6.0, t)
    elif chip == "capacity":
        for i in range(1 + s):
            y = h1 - 2.2 - i * 2.4
            e += [box([6.2, y, 10.7], [9.8, y + 2, 12.6], "gunmetal"), box([6.7, y + 0.5, 12.6], [9.3, y + 1.5, 12.85], "cell_2", True)]
        e += pips(6.4, h1 + 0.15, 10.7, t)
    elif chip == "efficiency":
        for i in range(3 + s):
            e += [box([5.6, h0 + 0.8 + i * 1.25, 3.7], [7.4, h0 + 1.3 + i * 1.25, 5.1], "frost")]
        e += pips(5.4, h0 - 0.55, 4.5, t)
    elif chip == "fortune":
        gem = ["violet", "red", "sun"][s]
        e += [box([8.9, h0 + 1.6, 3.9], [10.9, h0 + 3.8, 5.1], "brass"), box([9.3, h0 + 2, 3.3], [10.5, h0 + 3.4, 3.9], gem, True)]
        e += pips(8.7, h0 + 0.7, 4.6, t, 0.55)
    elif chip == "width":
        for x0, x1 in ((3.0 - s * 0.5, 4.6), (11.4, 13.0 + s * 0.5)):
            e += [box([x0, top - 1.6, 7.3], [x1, top - 0.6, 8.7], "steel"), box([x0 + 0.3, top - 0.6, 7.6], [x0 + 1.1, top + 0.8 + s * 0.6, 8.4], G, True)]
        e += pips(11.5, h1 + 0.7, 7.0, t, 0.5)
    elif chip == "height":
        e += [box([7.1, top, 7.1], [8.9, top + 1.4, 8.9], "brass"), box([7.6, top + 1.4, 7.6], [8.4, top + 2.6 + s, 8.4], "blade", True)]
        e += pips(6.2, top - 0.6, 5.85, t)
    elif chip == "depth":
        e += [box([6.9, mid - 1.1, 3.4 - s * 0.5], [9.1, mid + 1.1, 5.2], "trim"), box([7.3, mid - 0.7, 3.0 - s * 0.5], [8.7, mid + 0.7, 3.4 - s * 0.5], G, True)]
        e += pips(6.2, mid - 2, 4.0, t)
    elif chip == "silk_touch":
        e += post(h0 - 1.6, h0 - 0.75, 2.2, "white", True)
    elif chip == "auto_smelt":
        e += [box([8.6, h0 + 1.4, 10.6], [11.6, h1 - 1.4, 12], "dark")]
        for i in range(3):
            e += [box([9, h0 + 2.1 + i * 1.3, 12], [11.2, h0 + 2.7 + i * 1.3, 12.3], "ember", True)]
    elif chip == "vein":
        for x in (2.6, 13.4):
            e += [box([x - 0.9, 19.6, 5.7], [x + 0.9, 21.4, 6.6], "brass"), box([x - 0.5 - s * 0.15, 20 - s * 0.15, 4.9], [x + 0.5 + s * 0.15, 21 + s * 0.15, 5.7], "violet", True)]
        e += pips(1.3, 22, 6.1, t, 0.55)
    elif chip == "timber":
        for i in range(3 + s):
            y = 16.4 + i * 1.5
            e += [box([0.2, y, 7.2], [1.4, y + 0.95, 8.8], "gold"), box([-0.7, y + 0.2, 7.5], [0.2, y + 0.75, 8.5], "steel")]
        e += pips(1.6, 24.2, 6.0, t, 0.6)
    elif chip == "harvest":
        e += post(27.4, 30, 1.6, "brass") + post(30, 31.4, 1.2, "cell_2", True)
    elif chip == "magnet":
        y = bottom + 7.6
        e += [box([3.6, y, 7.2], [12.4, y + 1.2, 8.8], "red"), box([3.6, y + 1.2, 7.2], [5.2, y + 4.4, 8.8], "red"), box([10.8, y + 1.2, 7.2], [12.4, y + 4.4, 8.8], "red"),
              box([3.6, y + 4.4, 7.2], [5.2, y + 5.6, 8.8], "steel"), box([10.8, y + 4.4, 7.2], [12.4, y + 5.6, 8.8], "steel")]
    return e


def shovel_chip(chip, t):
    s = grow(t)
    e = []
    if chip == "capacity":
        for i in range(1 + s):
            y = 13.8 + i * 2.5
            e += [box([6.6, y, 10.3], [9.4, y + 2.1, 12.2], "gunmetal"), box([7, y + 0.5, 12.2], [9, y + 1.6, 12.45], "cell_2", True)]
        e += pips(6.4, 12.9, 10.2, t)
    elif chip == "efficiency":
        for i in range(3 + s):
            e += [box([4.3, 18 + i * 1.3, 9.9], [6.6, 18.55 + i * 1.3, 11], "frost")]
        e += pips(4.2, 17, 9.95, t, 0.6)
    elif chip == "fortune":
        e += [box([6.9, 19.2, 4.9], [9.1, 21.6, 6.9], "brass"), box([7.3, 19.6, 4.2], [8.7, 21.2, 4.9], ["violet", "red", "sun"][s], True)]
        e += pips(6.2, 18.2, 6.6, t)
    elif chip == "width":
        for x0, x1 in ((0.6 - s * 0.5, 2.3), (13.7, 15.4 + s * 0.5)):
            e += [box([x0, 19, 7.1], [x1, 23, 8.9], "steel"), box([x0 + 0.3, 23, 7.5], [x0 + 1.3, 25.4 + s * 0.6, 8.5], G, True)]
        e += pips(13.8, 17.8, 7.0, t, 0.5)
    elif chip == "height":
        e += [box([6.6, 22.4, 9.1], [9.4, 24, 10.4], "brass"), box([7.3, 24, 9.2], [8.7, 26.4 + s, 10.2], G, True)]
        e += pips(6.2, 21.5, 9.1, t)
    elif chip == "depth":
        e += [box([6.9, 16.9, 4.6 - s * 0.5], [9.1, 18.9, 6.3], "trim"), box([7.3, 17.3, 4.1 - s * 0.5], [8.7, 18.5, 4.6 - s * 0.5], G, True)]
        e += pips(6.2, 16.1, 5.6, t)
    elif chip == "silk_touch":
        e += post(10.6, 11.7, 2.15, "white", True)
    else:
        return hafted_chip(chip, t, bottom=-11, h0=13, h1=19)
    return e


def grapple_chip(chip, t):
    s = grow(t)
    y, e = 10.0, []
    if chip == "speed":
        for i in range(3 + s):
            e += tube(1.2 + i * 1.5, 1.9 + i * 1.5, 2.55, "copper", y=y)
        e += pips(9.9, 12.7, 2.0, t, 0.6)
    elif chip == "range":
        e += [box([7.2, 13.1, 4], [8.8, 15.4, 4.9], "trim"), box([7.2, 13.1, 11], [8.8, 15.4, 11.9], "trim")]
        e += tube(2.6 - s, 13, 0.95, "gunmetal", y=15.9) + tube(2.1 - s, 2.6 - s, 1.15, G, True, y=15.9)
        e += pips(6.2, 16.95, 6.0, t)
    elif chip == "capacity":
        for i in range(1 + s):
            x = [4.0, 10.1, 4.0][i]
            yy = [8.2, 8.2, 10.7][i]
            e += [box([x, yy, 15.2], [x + 1.9, yy + 2.1, 19], "gunmetal"), box([x + 0.4, yy + 0.5, 19], [x + 1.5, yy + 1.6, 19.25], "cell_2", True)]
        e += pips(6.2, 6.9, 19.4, t)
    elif chip == "efficiency":
        for i in range(3 + s):
            e += [box([4.6, 5.6, 2 + i * 1.5], [6.2, 7.3, 2.6 + i * 1.5], "frost"), box([9.8, 5.6, 2 + i * 1.5], [11.4, 7.3, 2.6 + i * 1.5], "frost")]
        e += pips(9.8, 4.8, 2.0, t, 0.6)
    return e


def rod_chip(chip, t):
    s = grow(t)
    e = []
    if chip == "speed":
        for i in range(3 + s):
            e += post(7.6 + i * 1.25, 8.2 + i * 1.25, 1.95, G if s == 2 and i % 2 else "copper", s == 2 and i % 2 == 1)
        e += pips(6.4, 6.6, 5.6, t)
    elif chip == "fortune":
        e += [box([11.4, 6.3, 6.6], [13.8, 7.6, 9.4], "brass"), box([11.9, 7.6, 7.1], [13.3, 9, 8.9], ["violet", "red", "sun"][s], True)]
        e += pips(10.2, 6.4, 4.2, t)
    elif chip == "capacity":
        for i in range(1 + s):
            y = -2.3 + i * 2.6
            e += [box([3.9, y, 6.4], [6.1, y + 2.2, 9.6], "gunmetal"), box([3.65, y + 0.5, 7], [3.9, y + 1.7, 9], "cell_2", True)]
        e += pips(4, -3.3, 6.4, t, 0.6)
    elif chip == "efficiency":
        for i in range(3 + s):
            e += [box([10.2 + i * 1.05, -4.4, 6], [10.75 + i * 1.05, -3, 10], "frost")]
        e += pips(10.2, -5.1, 6.0, t)
    elif chip == "auto_smelt":
        e += [box([10.6, -0.6, 11.7], [14.6, 4, 12.9], "dark")]
        for i in range(3):
            e += [box([11, 0.1 + i * 1.3, 12.9], [14.2, 0.75 + i * 1.3, 13.2], "ember", True)]
    return e


def lantern_chip(chip, t):
    s = grow(t)
    e = []
    if chip == "range":
        e += [box([6, 21.1, 6], [10, 22.1, 10], "brass"), box([6.6, 22.1, 6.6], [9.4, 23.6 + s, 9.4], G, True)]
        e += pips(6.1, 20.55, 3.8, t)
    elif chip == "capacity":
        for i in range(1 + s):
            y = 7.4 + i * 2.9
            e += [box([13.45, y, 6.2], [15.2, y + 2.5, 9.8], "gunmetal"), box([15.2, y + 0.6, 6.9], [15.45, y + 1.9, 9.1], "cell_2", True)]
        e += pips(13.5, 6.4, 6.2, t, 0.6)
    elif chip == "efficiency":
        for i in range(3 + s):
            e += [box([0.9, 7 + i * 1.6, 5.6], [2.55, 7.65 + i * 1.6, 10.4], "frost")]
        e += pips(0.9, 6, 5.6, t, 0.6)
    return e


def chip_parts(tool, chip, t):
    return {"arc_shovel": shovel_chip, "arc_grappling_hook": grapple_chip, "arc_fishing_rod": rod_chip, "arc_lantern": lantern_chip}.get(tool, hafted_chip)(chip, t)
