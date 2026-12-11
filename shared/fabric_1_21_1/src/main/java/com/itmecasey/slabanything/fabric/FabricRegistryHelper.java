package com.itmecasey.slabanything.fabric;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.version.SlabCraftingRecipe;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import com.itmecasey.slabanything.common.VersionBridge;
import com.itmecasey.slabanything.version.SlabAnythingBlockEntity;
import com.itmecasey.slabanything.version.SlabAnythingBlockImpl;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class FabricRegistryHelper {
    private FabricRegistryHelper() {}

    public static void register() {
        DataComponentType<String> comp = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "slab_block"),
            DataComponentType.<String>builder()
                .persistent(Codec.STRING)
                .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                .build()
        );
        ModObjects.SLAB_BLOCK_COMPONENT = () -> comp;

        SlabAnythingBlock block = Registry.register(
            BuiltInRegistries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            new SlabAnythingBlockImpl(VersionBridge.INSTANCE.createSlabBlockProperties())
        );
        ModObjects.SLAB_BLOCK = () -> block;

        SlabAnythingItem item = Registry.register(
            BuiltInRegistries.ITEM,
            ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            new SlabAnythingItem(VersionBridge.INSTANCE.createSlabItemProperties())
        );
        ModObjects.SLAB_ITEM = () -> item;

        BlockEntityType<SlabAnythingBlockEntity> beType = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            BlockEntityType.Builder.of(SlabAnythingBlockEntity::new, block).build(null)
        );
        ModObjects.SLAB_BLOCK_ENTITY = () -> beType;

        RecipeSerializer<SlabCraftingRecipe> serializer = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "slab_crafting"),
            new SimpleCraftingRecipeSerializer<>(SlabCraftingRecipe::new)
        );
        ModObjects.SLAB_CRAFTING_SERIALIZER = () -> serializer;

        CreativeModeTab tab = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "main"),
            FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.slabanything.main"))
                .icon(() -> SlabAnythingItem.createStack("minecraft:bookshelf", 1))
                .displayItems((params, output) -> {
                    for (Block b : BuiltInRegistries.BLOCK) {
                        if (SlabEligibilityCache.isEligible(b)) {
                            output.accept(SlabAnythingItem.createStack(b, 1));
                        }
                    }
                })
                .build()
        );
        ModObjects.CREATIVE_TAB = () -> tab;
    }
}
