"""Writes version-1.20.1/src/main/resources from the assets make_assets.py wrote into common (run that first if they changed).

What differs on 1.20.1:
 - there are no item definition files; client/ToolModel.java puts the chip parts together from the same model files.
 - a model element may only be turned by 0, 22.5 or 45 degrees and cannot glow. Any other turn is taken out of the element and
   listed in assets/arctools/arc_rotations.json, and the element's faces get a tint index that names the turn and whether they
   glow; ToolModel puts both back on the baked quads.
 - an item display entity draws with no display transform, so the flying grappling hook head is scaled here.
 - recipes are in data/.../recipes with the older format, tags in tags/items, and the chain is minecraft:chain.

Run from the repo root: python scripts/make_assets_1_20_1.py
"""
import json
import shutil
from pathlib import Path

from make_assets import NS, RES, ROOT, write

OUT = ROOT / "version-1.20.1/src/main/resources"
ASSETS = OUT / f"assets/{NS}"
DATA = OUT / f"data/{NS}"
SRC = RES / f"assets/{NS}"
MARKED = 1000
ALLOWED = (0, 22.5, -22.5, 45, -45)
RENAMED = {"minecraft:iron_chain": "minecraft:chain"}

rotations = []


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def scaled(element, factor):
    for key in ("from", "to"):
        element[key] = [round(8 + (v - 8) * factor, 4) for v in element[key]]
    turn = element.get("rotation")
    if turn:
        turn["origin"] = [round(8 + (v - 8) * factor, 4) for v in turn["origin"]]


def element(e, where):
    for v in e["from"] + e["to"]:
        if not -16 <= v <= 32:
            raise ValueError(f"{where}: {v} is outside what a 1.20.1 model may hold")
    glows = 1 if e.pop("light_emission", 0) else 0
    index = 0
    turn = e.get("rotation")
    if turn is not None and turn["angle"] not in ALLOWED:
        entry = [turn["axis"], turn["angle"]] + list(turn["origin"])
        if entry not in rotations:
            rotations.append(entry)
        index = rotations.index(entry) + 1
        del e["rotation"]
    code = index * 2 + glows
    if code:
        for face in e["faces"].values():
            face["tintindex"] = MARKED + code


def models():
    for path in sorted((SRC / "models").rglob("*.json")):
        model = read(path)
        for e in model.get("elements", []):
            if path.name == "arc_grapple_head.json":
                scaled(e, model["display"]["none"]["scale"][0])
            element(e, path.name)
        model.get("display", {}).pop("none", None)
        write(ASSETS / "models" / path.relative_to(SRC / "models"), model)
    write(ASSETS / "arc_rotations.json", rotations)


def copies():
    for folder in ("textures", "sounds", "lang", "blockstates"):
        shutil.copytree(SRC / folder, ASSETS / folder)
    shutil.copyfile(SRC / "sounds.json", ASSETS / "sounds.json")


def item(name):
    return RENAMED.get(name, name)


def data():
    for path in sorted((RES / f"data/{NS}/recipe").rglob("*.json")):
        recipe = read(path)
        for entry in recipe["ingredients"]:
            entry["ingredient"] = {"item": item(entry["ingredient"])}
        recipe["result"] = {"item": recipe["result"]["id"], "count": recipe["result"]["count"]}
        write(DATA / "recipes" / path.relative_to(RES / f"data/{NS}/recipe"), recipe)
    for name in ("pickaxes", "axes", "shovels", "hoes"):
        write(OUT / f"data/minecraft/tags/items/{name}.json", read(RES / f"data/minecraft/tags/item/{name}.json"))
    write(DATA / "tags/items/slots/lantern.json", read(RES / f"data/{NS}/tags/item/slots/lantern.json"))
    write(DATA / "accessory_slots/lantern.json", read(RES / f"data/{NS}/accessory_slots/lantern.json"))


if __name__ == "__main__":
    shutil.rmtree(OUT / "assets", ignore_errors=True)
    shutil.rmtree(OUT / "data", ignore_errors=True)
    copies()
    models()
    data()
    print(f"ok, {len(rotations)} rotations")
