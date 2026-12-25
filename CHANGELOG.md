# Changelog

## 2026.12.4

- Fixed: the mod logged a mixin configuration error at startup.
- Fixed: on Fabric for Minecraft 26.x, placed slabs and slab items had no model.
- Fixed: on Fabric for Minecraft 1.21.1, see-through parts of slabs were drawn black, such as the sides of a grass block slab.
- Fixed: on Forge and NeoForge for Minecraft 1.21.1, placed slabs of mushroom blocks were invisible.
- Fixed: on Minecraft 26.x, slabs of leaves ignored the See-Through Leaves video setting.
- Fixed: on Minecraft 1.21.1, slab items were not shown at the angle of a block, and breaking a slab showed missing-texture particles.
- Fixed: on NeoForge 26.x, a tinted face on the top half of a double slab ignored it when the block's model switches smooth lighting off for that face.
- Replaced calls that Minecraft and the loaders have deprecated.

## 2026.12.3

- Added: **Slab Save** (`slabSave`, enabled by default) — breaking a double slab removes only the aimed half and leaves the other half in place, using the aimed half's hardness and tool.
- Added: **Remake Full Block** (`slabsRemakeBlock`, enabled by default) — craft 2 matching slabs back into 1 full block in a 2×2 or 3×3 crafting grid, visible in recipe viewers and the recipe book.
- Changed: Forge (`ForgeConfigSpec`) and NeoForge (`ModConfigSpec`, with in-game Config screen) now use standard loader TOML configs (`config/slabanything-common.toml`), with one-time automatic migration from `config/slabanything.json`.
- Fixed: duplicate slab entries in the Stonecutter when both `RecipeManager` and `StonecutterMenu` added the same recipe.

## 2026.12.2

- Fixed: the combined jars did not work on most Minecraft versions. There is now one jar for each mod loader and Minecraft version.
- Fixed: on Forge, the mod's textures, models and other files were not loaded.
