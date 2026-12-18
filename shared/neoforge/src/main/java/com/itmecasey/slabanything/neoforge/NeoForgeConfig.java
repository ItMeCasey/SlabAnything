package com.itmecasey.slabanything.neoforge;

import com.itmecasey.slabanything.common.SlabEligibilityCache;
import com.itmecasey.slabanything.core.SlabConfig;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * ModConfigSpec definition for Slab Anything (config/slabanything-common.toml).
 * Migrates legacy config/slabanything.json once if present.
 */
public final class NeoForgeConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("SlabAnything");

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.EnumValue<SlabConfig.FilterMode> FILTER_MODE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> MOD_LIST;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLOCK_LIST;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> TAG_LIST;

    private static final ModConfigSpec.BooleanValue EXCLUDE_NON_FULL_BLOCKS;
    private static final ModConfigSpec.BooleanValue EXCLUDE_BLOCK_ENTITIES;
    private static final ModConfigSpec.BooleanValue EXCLUDE_UNBREAKABLE;
    private static final ModConfigSpec.BooleanValue SKIP_EXISTING_SLABS;

    private static final ModConfigSpec.BooleanValue ALLOW_MIXED_DOUBLE_SLABS;
    private static final ModConfigSpec.BooleanValue INHERIT_LIGHT_LEVEL;
    private static final ModConfigSpec.BooleanValue INHERIT_BIOME_TINT;
    private static final ModConfigSpec.BooleanValue INHERIT_PHYSICS;

    private static final ModConfigSpec.BooleanValue ENABLE_STONECUTTER;
    private static final ModConfigSpec.BooleanValue ENABLE_CRAFTING_TABLE;
    private static final ModConfigSpec.BooleanValue SLAB_SAVE;
    private static final ModConfigSpec.BooleanValue SLABS_REMAKE_BLOCK;
    private static final ModConfigSpec.BooleanValue SLABS_REMAKE_BLOCK_IN_STONECUTTER;

    private static SlabConfig pendingMigration;
    private static Path pendingLegacyPath;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("filtering");
        FILTER_MODE = b.comment("BLACKLIST excludes matching entries; WHITELIST allows only matching entries.")
            .defineEnum("filterMode", SlabConfig.FilterMode.BLACKLIST);
        MOD_LIST = b.comment("Mod IDs to exclude (BLACKLIST) or exclusively allow (WHITELIST).")
            .defineListAllowEmpty("modList", ArrayList::new, () -> "", o -> o instanceof String);
        BLOCK_LIST = b.comment("Specific block IDs (e.g. minecraft:bedrock) to exclude or allow.")
            .defineListAllowEmpty("blockList", ArrayList::new, () -> "", o -> o instanceof String);
        TAG_LIST = b.comment("Block tags (e.g. #minecraft:shulker_boxes) to exclude or allow.")
            .defineListAllowEmpty(
                "tagList",
                () -> new ArrayList<>(List.of("#minecraft:shulker_boxes", "#minecraft:beds", "#minecraft:doors")),
                () -> "",
                o -> o instanceof String
            );
        EXCLUDE_NON_FULL_BLOCKS = b.comment("Exclude blocks whose shape is not a full 1x1x1 cube.")
            .define("excludeNonFullBlocks", true);
        EXCLUDE_BLOCK_ENTITIES = b.comment("Exclude blocks that have a BlockEntity.")
            .define("excludeBlockEntities", true);
        EXCLUDE_UNBREAKABLE = b.comment("Exclude unbreakable blocks (destroySpeed < 0).")
            .define("excludeUnbreakable", true);
        SKIP_EXISTING_SLABS = b.comment("Skip blocks that already have a vanilla or mod-added slab.")
            .define("skipExistingSlabs", true);
        b.pop();

        b.push("behavior");
        ALLOW_MIXED_DOUBLE_SLABS = b.comment("Allow placing two different slab types in the same block space.")
            .define("allowMixedDoubleSlabs", true);
        INHERIT_LIGHT_LEVEL = b.comment("Inherit light emission from the source block.")
            .define("inheritLightLevel", true);
        INHERIT_BIOME_TINT = b.comment("Inherit biome tinting (grass, foliage, etc.) from the source block.")
            .define("inheritBiomeTint", true);
        INHERIT_PHYSICS = b.comment("Inherit slipperiness and falling behavior from the source block.")
            .define("inheritPhysics", true);
        SLAB_SAVE = b.comment("Breaking a double slab removes only the aimed half and leaves the other half in place.")
            .define("slabSave", true);
        b.pop();

        b.push("recipes");
        ENABLE_STONECUTTER = b.comment("Enable 1 block -> 2 slabs in the Stonecutter.")
            .define("enableStonecutter", true);
        ENABLE_CRAFTING_TABLE = b.comment("Enable 3 blocks -> 6 slabs in the Crafting Table.")
            .define("enableCraftingTable", true);
        SLABS_REMAKE_BLOCK = b.comment("Enable 2 matching slabs -> 1 full block in the Crafting Table.")
            .define("slabsRemakeBlock", true);
        SLABS_REMAKE_BLOCK_IN_STONECUTTER = b.comment("Enable 2 matching slabs -> 1 full block in the Stonecutter.")
            .define("slabsRemakeBlockInStonecutter", true);
        b.pop();

        SPEC = b.build();
    }

    private NeoForgeConfig() {}

    public static void prepareMigration(Path configDir) {
        Path legacyJson = configDir.resolve("slabanything.json");
        Path tomlPath = configDir.resolve("slabanything-common.toml");
        if (Files.exists(legacyJson) && !Files.exists(tomlPath)) {
            SlabConfig legacy = SlabConfig.readLegacyJson(legacyJson);
            if (legacy != null) {
                pendingMigration = legacy;
                pendingLegacyPath = legacyJson;
                SlabEligibilityCache.setConfig(legacy);
                return;
            }
        }
        SlabEligibilityCache.setConfig(new SlabConfig());
    }

    public static void onConfigLoadOrReload(ModConfig config) {
        if (config.getSpec() != SPEC) {
            return;
        }
        if (pendingMigration != null) {
            SlabConfig legacy = pendingMigration;
            Path legacyPath = pendingLegacyPath;
            pendingMigration = null;
            pendingLegacyPath = null;
            writeFrom(legacy);
            SPEC.save();
            if (legacyPath != null) {
                try {
                    Path migrated = legacyPath.resolveSibling("slabanything.json.migrated");
                    if (!Files.exists(migrated)) {
                        Files.move(legacyPath, migrated);
                    }
                } catch (Exception e) {
                    LOGGER.warn("Could not rename migrated config {}: {}", legacyPath, e.getMessage());
                }
            }
        }
        SlabEligibilityCache.setConfig(toSlabConfig());
    }

    private static void writeFrom(SlabConfig src) {
        FILTER_MODE.set(src.filterMode);
        MOD_LIST.set(new ArrayList<>(src.modList));
        BLOCK_LIST.set(new ArrayList<>(src.blockList));
        TAG_LIST.set(new ArrayList<>(src.tagList));
        EXCLUDE_NON_FULL_BLOCKS.set(src.excludeNonFullBlocks);
        EXCLUDE_BLOCK_ENTITIES.set(src.excludeBlockEntities);
        EXCLUDE_UNBREAKABLE.set(src.excludeUnbreakable);
        SKIP_EXISTING_SLABS.set(src.skipExistingSlabs);
        ALLOW_MIXED_DOUBLE_SLABS.set(src.allowMixedDoubleSlabs);
        INHERIT_LIGHT_LEVEL.set(src.inheritLightLevel);
        INHERIT_BIOME_TINT.set(src.inheritBiomeTint);
        INHERIT_PHYSICS.set(src.inheritPhysics);
        ENABLE_STONECUTTER.set(src.enableStonecutter);
        ENABLE_CRAFTING_TABLE.set(src.enableCraftingTable);
        SLAB_SAVE.set(src.slabSave);
        SLABS_REMAKE_BLOCK.set(src.slabsRemakeBlock);
        SLABS_REMAKE_BLOCK_IN_STONECUTTER.set(src.slabsRemakeBlockInStonecutter);
    }

    public static SlabConfig toSlabConfig() {
        SlabConfig cfg = new SlabConfig();
        cfg.filterMode = FILTER_MODE.get();
        cfg.modList = new ArrayList<>(MOD_LIST.get());
        cfg.blockList = new ArrayList<>(BLOCK_LIST.get());
        cfg.tagList = new ArrayList<>(TAG_LIST.get());
        cfg.excludeNonFullBlocks = EXCLUDE_NON_FULL_BLOCKS.get();
        cfg.excludeBlockEntities = EXCLUDE_BLOCK_ENTITIES.get();
        cfg.excludeUnbreakable = EXCLUDE_UNBREAKABLE.get();
        cfg.skipExistingSlabs = SKIP_EXISTING_SLABS.get();
        cfg.allowMixedDoubleSlabs = ALLOW_MIXED_DOUBLE_SLABS.get();
        cfg.inheritLightLevel = INHERIT_LIGHT_LEVEL.get();
        cfg.inheritBiomeTint = INHERIT_BIOME_TINT.get();
        cfg.inheritPhysics = INHERIT_PHYSICS.get();
        cfg.enableStonecutter = ENABLE_STONECUTTER.get();
        cfg.enableCraftingTable = ENABLE_CRAFTING_TABLE.get();
        cfg.slabSave = SLAB_SAVE.get();
        cfg.slabsRemakeBlock = SLABS_REMAKE_BLOCK.get();
        cfg.slabsRemakeBlockInStonecutter = SLABS_REMAKE_BLOCK_IN_STONECUTTER.get();
        cfg.sanitize();
        return cfg;
    }
}
