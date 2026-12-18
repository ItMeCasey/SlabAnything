package com.itmecasey.slabanything.common;

import com.itmecasey.slabanything.core.SlabConfig;
import com.itmecasey.slabanything.core.SlabEligibility;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Evaluates and caches block eligibility against the active {@link SlabConfig}.
 */
public final class SlabEligibilityCache {
    private static SlabConfig config = new SlabConfig();
    private static final Map<Block, Boolean> CACHE = new ConcurrentHashMap<>();
    private static final Set<String> KNOWN_SLAB_BASES = new HashSet<>();

    private SlabEligibilityCache() {}

    public static void init(Path configPath) {
        config = SlabConfig.load(configPath);
        CACHE.clear();
        rebuildKnownSlabs();
    }

    public static void setConfig(SlabConfig newConfig) {
        if (newConfig != null) {
            newConfig.sanitize();
            config = newConfig;
            CACHE.clear();
            rebuildKnownSlabs();
        }
    }

    public static SlabConfig getConfig() {
        return config;
    }

    public static void clearCache() {
        CACHE.clear();
        rebuildKnownSlabs();
    }

    private static void rebuildKnownSlabs() {
        KNOWN_SLAB_BASES.clear();
        KNOWN_SLAB_BASES.addAll(VersionBridge.INSTANCE.collectKnownSlabBases());
    }

    public static boolean isEligible(Block block) {
        if (block == null || block == Blocks.AIR) {
            return false;
        }
        return CACHE.computeIfAbsent(block, SlabEligibilityCache::computeEligibility);
    }

    public static boolean isEligibleForRegistration(Block block) {
        if (block == null || block == Blocks.AIR) {
            return false;
        }
        if (KNOWN_SLAB_BASES.isEmpty()) {
            rebuildKnownSlabs();
        }
        SlabEligibility.BlockMetadata meta = buildMetadata(block, false);
        return meta != null && SlabEligibility.isEligibleForRegistration(config, meta);
    }

    private static boolean computeEligibility(Block block) {
        if (KNOWN_SLAB_BASES.isEmpty()) {
            rebuildKnownSlabs();
        }
        SlabEligibility.BlockMetadata meta = buildMetadata(block, true);
        return meta != null && SlabEligibility.isEligible(config, meta);
    }

    private static SlabEligibility.BlockMetadata buildMetadata(Block block, boolean includeTags) {
        String blockId = VersionBridge.INSTANCE.getBlockId(block);
        int colon = blockId.indexOf(':');
        String modId = colon >= 0 ? blockId.substring(0, colon) : "minecraft";
        BlockState state = block.defaultBlockState();

        boolean isAir = state.isAir();
        boolean isFullCube = Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        boolean hasBlockEntity = block instanceof EntityBlock;
        boolean isUnbreakable = state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) < 0.0f;
        boolean hasExistingSlab = block instanceof SlabBlock || KNOWN_SLAB_BASES.contains(blockId);

        if (includeTags && Item.byBlock(block) == Items.AIR) {
            return null;
        }

        Set<String> tags = includeTags ? VersionBridge.INSTANCE.getTagIds(state) : Set.of();

        return new SlabEligibility.BlockMetadata(
            blockId, modId, tags, isAir, isFullCube, hasBlockEntity, isUnbreakable, hasExistingSlab
        );
    }
}
