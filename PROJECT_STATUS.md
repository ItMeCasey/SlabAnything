# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-25
Summary: 2026.12.3 adds standard Forge/NeoForge configs, Slab Save, 2-slabs-to-block crafting, and fixes duplicate Stonecutter entries.
Spend: none

## Releases
- [x] 2026.12.1 tagged (w:5)
- [x] 2026.12.2 released (w:3)

## 2026.12.3
- [x] Standard Forge (`ForgeConfigSpec`) and NeoForge (`ModConfigSpec` + Config screen) configs with one-time JSON migration (w:3)
- [x] Slab Save (`slabSave`) breaking only the aimed half with aimed-half destroy speed (w:3)
- [x] 2 matching slabs -> 1 full block crafting (`slabsRemakeBlock`) + Stonecutter deduplication (w:3)
- [x] Build and test all 15 targets, tag `v2026.12.3`, and upload release (w:3)
- [~] Check slabs in game where the log reported missing slab models: every loader on 1.21.1, Fabric on 26.x; mushroom block slabs on Forge and NeoForge 1.21.1 still to see (w:2)

## Listing gallery
- [x] CurseForge gallery: 10 Diorama pictures of vanilla blocks as slabs uploaded, titled and seen on the Media tab (w:2)

## 2026.12.4 checks (15 builds)
- [x] Mixin configuration error, double slab shading on NeoForge 26.x, deprecated calls (w:2)
- [x] Slab models: Fabric 26.x blocks and items, 1.21.1 items, particles, see-through parts, mushroom blocks, Cutout Leaves setting (w:3)
- [x] Code review by an independent reviewer, findings fixed (w:1)
- [x] Jar check and server start with the log read, on 15 builds (w:1)
- [x] Client start and joining a server with the log read, on 15 builds (w:2)
- [x] Released as 2026.12.4 (w:1)
