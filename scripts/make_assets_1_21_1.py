"""Writes the assets and data that differ on 1.21.1 into version-1.21.1/src/main/resources, from what make_assets.py wrote into
common. Run it after make_assets.py, from the repo root: python scripts/make_assets_1_21_1.py

This version has no item definition files and its model loader refuses the tools' angles and glowing elements, so the tools'
model files go to assets/arctools/tool_models, which the mod bakes itself, and each tool's own item model keeps only its
display transforms. Recipes get this version's ingredient format and item names. Everything else is used from common as it is."""
import json
import shutil

from make_assets import DATA, NS, RES, ROOT, SLOTS, levels, write

OUT = ROOT / "version-1.21.1/src/main/resources"
ASSETS = OUT / "assets/arctools"
COMMON = RES / "assets/arctools/models/item"

FLAT = ("arc_tool_head", "arc_tool_haft", "timber_upgrade", "vein_upgrade", "harvest_upgrade", "magnet_upgrade")
RENAMED = {"minecraft:iron_chain": "minecraft:chain"}


def models():
    baked = 0
    for source in sorted(COMMON.rglob("*.json")):
        path = source.relative_to(COMMON)
        model = json.loads(source.read_text(encoding="utf-8"))
        if path.parent.name == "" and path.stem in FLAT:
            write(ASSETS / "models/item" / path, model)
            continue
        model.get("display", {}).pop("none", None)
        write(ASSETS / "tool_models/item" / path, model)
        baked += 1
    for name in SLOTS:
        model = json.loads((COMMON / f"{name}.json").read_text(encoding="utf-8"))
        write(ASSETS / f"models/item/{name}.json", {"textures": {"particle": model["textures"]["particle"]}, "display": model["display"]})
    needed = ["arc_grapple_head", "arc_fishing_rod_bobber"]
    for name, chips in SLOTS.items():
        needed += [name, f"preview/{name}", f"icon/{name}"]
        for chip in chips:
            for t in range(1, levels(chip) + 1):
                needed += [f"{folder}augment/{name}/{chip}_{t}" for folder in ("", "preview/")] + [f"icon/{name}/{chip}_{t}"]
    missing = [key for key in needed if not (ASSETS / f"tool_models/item/{key}.json").exists()]
    if missing:
        raise SystemExit(f"common has no model for {missing}; run make_assets.py first")
    return baked


def recipes():
    count = 0
    for source in sorted((DATA / "recipe").rglob("*.json")):
        recipe = json.loads(source.read_text(encoding="utf-8"))
        for entry in recipe["ingredients"]:
            item = entry["ingredient"]
            if not isinstance(item, str) or item.startswith("#"):
                raise SystemExit(f"{source.name}: no rule for ingredient {item}")
            entry["ingredient"] = {"item": RENAMED.get(item, item)}
        write(OUT / f"data/{NS}/recipe" / source.relative_to(DATA / "recipe"), recipe)
        count += 1
    return count


if __name__ == "__main__":
    shutil.rmtree(OUT, ignore_errors=True)
    print(f"{models()} tool model files, {recipes()} recipes")
