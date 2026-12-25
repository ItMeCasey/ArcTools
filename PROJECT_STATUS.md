# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-25
Summary: Arc Tools 2026.12.2 is released as a beta on all 17 builds; most ports have not been opened in a client, and the wiki CurseForge button waits for moderation.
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

- [x] NeoForge, Forge and Fabric 26.3 at 2026.12.2: build and headless self test (w:3)
- [x] NeoForge, Forge and Fabric 26.1.2, 26.2 and 26.4: build and headless self test (w:4)
- [x] NeoForge, Forge and Fabric 1.21.1: build and headless self test (w:3)
- [x] Forge and Fabric 1.20.1: build and headless self test (w:3)
- [x] CI green on all 17 builds (w:1)
- [~] Ported builds looked at in a client: Casey tried NeoForge 26.4 including the fishing rod line; the other builds have not been opened (w:3)
- [x] 2026.12.2 released as a beta on all 17 builds (w:2)

## 2026.12.3 checks (11 builds)
- [x] Startup log and deprecated calls cleaned up (w:2)
- [x] Code review by an independent reviewer, findings fixed (w:1)
- [x] Jar check and server start with the log read, on 11 builds (w:1)
- [x] Client start and joining a server with the log read, on 16 builds (the five Forge builds still log the mixin message of Barely Core and Arc Effects) (w:2)
- [x] Released as 2026.12.3 (w:1)
