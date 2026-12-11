package com.itmecasey.slabanything.core;

import java.util.Set;

/**
 * Pure-Java eligibility evaluator determining whether a given block can be turned into a slab
 * under the active {@link SlabConfig}.
 */
public final class SlabEligibility {
    public static final String MOD_ID = "slabanything";

    private SlabEligibility() {}

    public record BlockMetadata(
        String blockId,
        String modId,
        Set<String> tags,
        boolean isAir,
        boolean isFullCube,
        boolean hasBlockEntity,
        boolean isUnbreakable,
        boolean hasExistingSlab
    ) {}

    public static boolean isEligible(SlabConfig config, BlockMetadata meta) {
        if (config == null || meta == null || meta.isAir()) {
            return false;
        }
        if (MOD_ID.equals(meta.modId())) {
            return false;
        }
        if (config.excludeNonFullBlocks && !meta.isFullCube()) {
            return false;
        }
        if (config.excludeBlockEntities && meta.hasBlockEntity()) {
            return false;
        }
        if (config.excludeUnbreakable && meta.isUnbreakable()) {
            return false;
        }
        if (config.skipExistingSlabs && meta.hasExistingSlab()) {
            return false;
        }

        boolean matchesFilterList = matchesAnyFilter(config, meta);
        return switch (config.filterMode) {
            case BLACKLIST -> !matchesFilterList;
            case WHITELIST -> matchesFilterList;
        };
    }

    /**
     * Registration-time check (before datapack tags are loaded).
     */
    public static boolean isEligibleForRegistration(SlabConfig config, BlockMetadata meta) {
        if (config == null || meta == null || meta.isAir() || MOD_ID.equals(meta.modId())) {
            return false;
        }
        if (config.excludeNonFullBlocks && !meta.isFullCube()) {
            return false;
        }
        if (config.excludeBlockEntities && meta.hasBlockEntity()) {
            return false;
        }
        if (config.excludeUnbreakable && meta.isUnbreakable()) {
            return false;
        }
        if (config.skipExistingSlabs && meta.hasExistingSlab()) {
            return false;
        }
        boolean matchesIdFilter = matchesIdFilter(config, meta);
        return switch (config.filterMode) {
            case BLACKLIST -> !matchesIdFilter;
            case WHITELIST -> matchesIdFilter || (config.tagList != null && !config.tagList.isEmpty());
        };
    }

    private static boolean matchesIdFilter(SlabConfig config, BlockMetadata meta) {
        if (config.modList != null) {
            for (String mod : config.modList) {
                if (mod != null && mod.trim().equalsIgnoreCase(meta.modId())) {
                    return true;
                }
            }
        }
        if (config.blockList != null) {
            for (String block : config.blockList) {
                if (block != null && block.trim().equalsIgnoreCase(meta.blockId())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean matchesAnyFilter(SlabConfig config, BlockMetadata meta) {
        if (config.modList != null) {
            for (String mod : config.modList) {
                if (mod != null && mod.trim().equalsIgnoreCase(meta.modId())) {
                    return true;
                }
            }
        }
        if (config.blockList != null) {
            for (String block : config.blockList) {
                if (block != null && block.trim().equalsIgnoreCase(meta.blockId())) {
                    return true;
                }
            }
        }
        if (config.tagList != null && meta.tags() != null) {
            for (String tag : config.tagList) {
                String norm = SlabConfig.normalizeTag(tag);
                if (!norm.isEmpty() && meta.tags().contains(norm)) {
                    return true;
                }
            }
        }
        return false;
    }
}
