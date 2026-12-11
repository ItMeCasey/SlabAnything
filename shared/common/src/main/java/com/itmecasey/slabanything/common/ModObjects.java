package com.itmecasey.slabanything.common;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/**
 * Central registry holders populated by each loader (Fabric / NeoForge / Forge).
 */
public final class ModObjects {
    public static final String MOD_ID = "slabanything";

    public static Supplier<SlabAnythingBlock> SLAB_BLOCK;
    public static Supplier<SlabAnythingItem> SLAB_ITEM;
    public static Supplier<BlockEntityType<? extends AbstractSlabBlockEntity>> SLAB_BLOCK_ENTITY;
    public static Supplier<DataComponentType<String>> SLAB_BLOCK_COMPONENT;
    public static Supplier<RecipeSerializer<?>> SLAB_CRAFTING_SERIALIZER;
    public static Supplier<CreativeModeTab> CREATIVE_TAB;

    private ModObjects() {}
}
