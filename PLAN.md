# Arc Tools

Powered pickaxe, axe, shovel, hoe, grappling hook, fishing rod and lantern for Arc Driller.

- Mod id: `arctools`, package `com.itmecasey.arctools`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- Required: Barely Core, Arc Driller, Arc Effects. Optional: Kitted, BEI, JEI, REI, EMI, ModJS, KubeJS.
- Every dependency comes from the private Maven (Casey, 2026-12-16). No jars in `libs/`.
- License: MIT
- Looks: `art/concepts/` (Casey's pack, 2026-12-16): gunmetal, brass, copper coils, cyan plasma.

## First iteration

All seven are Arc Driller `ArcTool`s: chips are fitted on its Assembly Table, FE comes from its Charging Station, Wireless Charger or any FE charger. Parts and tools are `arcdriller:assembly` recipes. No durability. Out of FE, a tool draws from Battery Packs in the inventory; with none left it stops working (Casey, 2026-12-16).

| Item | Use | Chips |
|---|---|---|
| Arc Pickaxe | Netherite-grade pickaxe; area mining with Width, Height, Depth; Vein mines the connected ore (sneak for one block) | Speed, Capacity, Efficiency, Fortune, Width, Height, Depth, Silk Touch, Auto-smelt, **Vein** (5), **Magnet** (1) |
| Arc Axe | Axe; Timber fells the connected logs (sneak for one log) | Speed, Capacity, Efficiency, Fortune, Silk Touch, **Timber** (5), **Magnet** |
| Arc Shovel | Shovel; area digging (sneak for one block) | Speed, Capacity, Efficiency, Fortune, Width, Height, Depth, Silk Touch, **Magnet** |
| Arc Hoe | Hoe; tills an area; with Harvest, use on a grown crop harvests the area and replants | Speed, Capacity, Efficiency, Fortune, Width, Height, Silk Touch, **Harvest** (1), **Magnet** |
| Arc Grappling Hook | Works like a vanilla fishing rod (Casey): use casts the hook, use again reels. Hooked in a block it pulls you there; hooked on a mob or item it pulls that to you | Speed, Range, Capacity, Efficiency |
| Arc Fishing Rod | Vanilla fishing with a cyan plasma line | Speed (Lure), Fortune (Luck of the Sea), Capacity, Efficiency, Auto-smelt (cooked catch) |
| Arc Lantern | Use switches it on and off. While on, in either hand or the Kitted lantern slot: invisible full-strength light blocks on a grid around the player (12 to 28 blocks with Range) plus an optional cyan Arc Effects glow (off by default: it costs most of the frame rate while drawn) | Range, Capacity, Efficiency |

Numbers are in `common/.../ToolRules.java`; chip tiers shared with the drill use Arc Driller's `Upgrades`.

## Compatibility (required for the first release)

- [x] BEI, JEI, REI (the recipes are Assembly Table recipes, which Arc Driller shows in each); EMI has no 26.3 build
- [x] SMWTI or Jade: adds no blocks or entities
- [x] Kitted: `arctools:lantern` slot
- [x] ModJS global, then the KubeJS bridge and datapack JSON

## Decided with Casey (2026-12-16)

- NeoForge 26.3 first; 26.4 and the rest are ports after the first release.
- Settings page on sneak + use, per tool: plasma color picker, sound volume and mute, sliders that turn chips down (Width, Height, Depth, Vein, Timber, lantern radius), the drill's item filter/void and Safe Mining switch. The lantern's on/off switch is on this page.
- Models: 3D, matching the concepts, with visible parts for each fitted chip.
- Sounds: Casey picks them on a chooser page (ElevenLabs takes plus Arc Effects' sounds).
