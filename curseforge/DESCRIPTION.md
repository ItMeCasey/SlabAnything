![Slab Anything Banner](https://raw.githubusercontent.com/ItMeCasey/SlabAnything/main/branding/banners/banner.png)

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/y4NyMbT4nh) [![Wiki](https://img.shields.io/badge/Wiki-Read-2ea44f)](https://itmecasey.com/wiki/slabanything/)

Turn **any block** into a slab — vanilla or modded — with dynamic lower/upper half texture slicing, mixed double slabs, inherited properties, and a robust mod/block/tag config.

![Features](https://raw.githubusercontent.com/ItMeCasey/SlabAnything/main/branding/banners/h_features.png)

- **Any-Block Slabs**: Craft **3 matching blocks** in a horizontal row into **6 slabs**, or cut **1 block** into **2 slabs** in a **Stonecutter**.
- **Lower & Upper Half Texture Mapping**:
  - **Bottom slabs** sample the **bottom half** of the source block's side textures and inherit its top/bottom faces (e.g., a bottom Grass Block slab shows dirt on the lower half and grass on top).
  - **Top slabs** sample the **top half** of the source block's side textures and inherit its top/bottom faces.
- **Mixed Double Slabs**: Combine two *different* slabs in the same 1×1×1 block space (e.g., Bookshelf bottom + Oak Log top). Breaking drops both slabs.
- **Inherited Properties**: Hardness, blast resistance, tool/sound type, light emission (Glowstone/Sea Lantern slabs glow), biome tinting (Grass/Leaves), slipperiness (Ice), and falling behavior (Sand/Gravel).

![Config](https://raw.githubusercontent.com/ItMeCasey/SlabAnything/main/branding/banners/h_config.png)

Configured via `config/slabanything.json`:
- **`filterMode`**: `BLACKLIST` (default — slab everything except excluded) or `WHITELIST` (only slab what you allow).
- **`modList` / `blockList` / `tagList`**: Filter by Mod ID (`create`), Block ID (`minecraft:tnt`), or Block Tag (`#minecraft:shulker_boxes`).
- **Safety Exclusions**: `excludeNonFullBlocks`, `excludeBlockEntities`, `excludeUnbreakable`, and `skipExistingSlabs` (skips blocks that already have a vanilla or mod-added slab) are all enabled by default and configurable.

![Versions](https://raw.githubusercontent.com/ItMeCasey/SlabAnything/main/branding/banners/h_versions.png)

- **Minecraft**: `1.21.1`, `26.1.2`, `26.2`, `26.3`, `26.4`
- **Loaders**: Fabric, Forge, NeoForge (single universal JAR per loader)
- **Wiki**: [https://itmecasey.com/wiki/slabanything/](https://itmecasey.com/wiki/slabanything/)
- **Source & Issues**: [https://github.com/ItMeCasey/SlabAnything](https://github.com/ItMeCasey/SlabAnything)
