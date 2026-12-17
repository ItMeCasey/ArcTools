# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-16
Summary: Arc Tools 2026.12.1 (NeoForge 26.3) is released as a beta; Forge and Fabric 26.3 are ported at 2026.12.2 and not released, the other versions are next.
Spend: ElevenLabs sound effects, about 18 credits

## Foundation
- [x] Repository, scaffold and design plan with Casey's decisions (w:2)
- [x] NeoForge 26.3 build on Barely Core, dependencies from the private Maven (w:2)

## Tools, NeoForge 26.3
- [x] Pickaxe with area mining and Vein (w:4)
- [x] Axe with Timber (w:2)
- [x] Shovel with area digging and paths (w:2)
- [x] Hoe with area tilling and Harvest (w:2)
- [x] Grappling hook (w:4)
- [x] Fishing rod with plasma line (w:3)
- [x] Lantern with real light and Arc Effects glow (w:4)
- [x] Magnet chip, battery pack draw, stops when out of power (w:2)
- [x] Settings page: color, volume, chip sliders, filter, Safe Mining (w:3)
- [x] 3D models with parts for every chip (w:5)
- [x] Sounds: all eight picked by Casey on the chooser page (w:2)

## Compatibility and tooling
- [x] Kitted lantern slot, tested with Kitted installed (w:2)
- [x] BEI, JEI and REI, checked on a client (EMI has no 26.3 build) (w:2)
- [x] ModJS global, tested with ModJS installed (w:3)
- [~] KubeJS helper script; no 26.3 KubeJS build to run it against (w:1)

## Testing and release
- [x] Unit tests and headless self test (w:3)
- [x] Client screenshot tour (w:2)
- [x] Casey has played it and said it is good (w:2)
- [x] Icon pick, banners, description and listing text (w:2)
- [x] Diorama gallery pictures and branding stage recorded in modflow (w:2)
- [x] CurseForge project (w:1)
- [x] Shared CI (w:2)
- [x] First beta release built and uploaded: 2026.12.1, CurseForge file 10371589 (w:2)
- [ ] First beta live on CurseForge after moderation, and the wiki CurseForge button added (w:1)

## Documentation
- [x] Scripting docs in the repo (w:1)
- [x] Wiki built (w:2)
- [x] Wiki live (w:1)

## Ports
- [x] Shared 26.3 code in version-26.3, NeoForge 26.3 on it at 2026.12.2 (w:2)
- [x] Forge 26.3, self test passing, not released (w:2)
- [x] Fabric 26.3, self test passing, not released (w:2)
- [ ] 26.4, 26.2 and 26.1.2 on all three loaders (w:5)
- [ ] 1.21.1 and 1.20.1 on all three loaders (w:5)

## Known bugs
- [ ] NeoForge: Auto-smelt on the fishing rod does nothing, because ItemFishedEvent's drops are a read-only copy; Forge and Fabric use a mixin and work (w:1)
