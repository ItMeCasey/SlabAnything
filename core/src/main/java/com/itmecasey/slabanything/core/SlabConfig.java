package com.itmecasey.slabanything.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Configuration model for Slab Anything.
 * Supports BLACKLIST or WHITELIST filtering by mod ID, block ID, or block tag,
 * plus safety exclusions and inherited property toggles.
 */
public class SlabConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("SlabAnything");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public enum FilterMode {
        BLACKLIST,
        WHITELIST
    }

    public FilterMode filterMode = FilterMode.BLACKLIST;

    /** Mod IDs to exclude (in BLACKLIST mode) or exclusively allow (in WHITELIST mode). */
    public List<String> modList = new ArrayList<>();

    /** Specific block IDs (e.g. "minecraft:bedrock") to exclude or allow. */
    public List<String> blockList = new ArrayList<>();

    /** Block tags (e.g. "#minecraft:shulker_boxes") to exclude or allow. */
    public List<String> tagList = new ArrayList<>(List.of(
        "#minecraft:shulker_boxes",
        "#minecraft:beds",
        "#minecraft:doors"
    ));

    /** Exclude blocks whose collision/visual shape is not a full 1x1x1 cube (stairs, fences, existing slabs, etc.). */
    public boolean excludeNonFullBlocks = true;

    /** Exclude blocks that have a BlockEntity (chests, furnaces, signs, etc.). */
    public boolean excludeBlockEntities = true;

    /** Exclude unbreakable blocks (destroySpeed < 0, e.g., bedrock, barriers, command blocks). */
    public boolean excludeUnbreakable = true;

    /** Skip blocks that already have a vanilla or mod-added slab variant. */
    public boolean skipExistingSlabs = true;

    /** Allow placing two different slab types in the same block space. */
    public boolean allowMixedDoubleSlabs = true;

    /** Inherit light emission from the source block. */
    public boolean inheritLightLevel = true;

    /** Inherit biome tinting (grass, foliage, etc.) from the source block. */
    public boolean inheritBiomeTint = true;

    /** Inherit slipperiness (ice) and falling behavior (sand, gravel) from the source block. */
    public boolean inheritPhysics = true;

    /** Enable 1 block -> 2 slabs in the Stonecutter. */
    public boolean enableStonecutter = true;

    /** Enable 3 blocks -> 6 slabs in the Crafting Table. */
    public boolean enableCraftingTable = true;

    /** Breaking a double slab removes only the aimed half and leaves the other half in place. */
    public boolean slabSave = true;

    /** Enable 2 matching slabs -> 1 full block in the Crafting Table. */
    public boolean slabsRemakeBlock = true;

    /** Enable 2 matching slabs -> 1 full block in the Stonecutter. */
    public boolean slabsRemakeBlockInStonecutter = true;

    public static String normalizeTag(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim().toLowerCase();
        return trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
    }

    /**
     * Reads an existing legacy JSON config without creating one if missing.
     * Returns null if the file does not exist or cannot be parsed.
     */
    public static SlabConfig readLegacyJson(Path path) {
        if (!Files.exists(path)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            SlabConfig loaded = GSON.fromJson(reader, SlabConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                return loaded;
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to read legacy JSON config at {}: {}", path, e.getMessage());
        }
        return null;
    }

    public static SlabConfig load(Path path) {
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                SlabConfig loaded = GSON.fromJson(reader, SlabConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    return loaded;
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to read config at {}, using defaults: {}", path, e.getMessage());
            }
        }
        SlabConfig defaults = new SlabConfig();
        defaults.save(path);
        return defaults;
    }

    public void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to save config to {}: {}", path, e.getMessage());
        }
    }

    public void sanitize() {
        if (filterMode == null) filterMode = FilterMode.BLACKLIST;
        if (modList == null) modList = new ArrayList<>();
        if (blockList == null) blockList = new ArrayList<>();
        if (tagList == null) tagList = new ArrayList<>();
    }
}
