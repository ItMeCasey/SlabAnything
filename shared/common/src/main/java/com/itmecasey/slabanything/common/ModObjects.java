package com.itmecasey.slabanything.common;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Central registry holders populated by each loader (Fabric / NeoForge / Forge).
 */
public final class ModObjects {
    public static final String MOD_ID = "slabanything";

    public static final Map<Block, SlabAnythingBlock> SLAB_BLOCKS = new ConcurrentHashMap<>();
    public static final Map<Block, SlabAnythingItem> SLAB_ITEMS = new ConcurrentHashMap<>();
    public static final Set<String> REGISTERED_SLAB_IDS = ConcurrentHashMap.newKeySet();

    public static Supplier<BlockEntityType<? extends AbstractSlabBlockEntity>> SLAB_BLOCK_ENTITY;
    public static Supplier<RecipeSerializer<?>> SLAB_CRAFTING_SERIALIZER;
    public static Supplier<CreativeModeTab> CREATIVE_TAB;

    private ModObjects() {}

    public record SlabId(String namespace, String path) {
        public String fullId() {
            return namespace + ":" + path;
        }
    }

    public static SlabId slabIdFor(String blockId, Predicate<SlabId> isTaken) {
        int colon = blockId.indexOf(':');
        String ns = colon >= 0 ? blockId.substring(0, colon) : "minecraft";
        String rawPath = colon >= 0 ? blockId.substring(colon + 1) : blockId;
        SlabId preferred = new SlabId(ns, rawPath + "_slab");
        if (!isTaken.test(preferred)) {
            return preferred;
        }
        String sanitized = blockId.toLowerCase().replace(':', '_').replace('/', '_');
        return new SlabId(MOD_ID, sanitized + "_slab");
    }
}
