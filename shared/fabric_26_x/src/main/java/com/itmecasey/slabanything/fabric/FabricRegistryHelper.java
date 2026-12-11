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
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class FabricRegistryHelper {
    private FabricRegistryHelper() {}

    public static void register() {
        DataComponentType<String> comp = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab_block"),
            DataComponentType.<String>builder()
                .persistent(Codec.STRING)
                .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                .build()
        );
        ModObjects.SLAB_BLOCK_COMPONENT = () -> comp;

        SlabAnythingBlock block = Registry.register(
            BuiltInRegistries.BLOCK,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            new SlabAnythingBlockImpl(VersionBridge.INSTANCE.createSlabBlockProperties())
        );
        ModObjects.SLAB_BLOCK = () -> block;

        SlabAnythingItem item = Registry.register(
            BuiltInRegistries.ITEM,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            new SlabAnythingItem(VersionBridge.INSTANCE.createSlabItemProperties())
        );
        ModObjects.SLAB_ITEM = () -> item;

        BlockEntityType<SlabAnythingBlockEntity> beType = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            FabricBlockEntityTypeBuilder.create(SlabAnythingBlockEntity::new, block).build()
        );
        ModObjects.SLAB_BLOCK_ENTITY = () -> beType;

        RecipeSerializer<SlabCraftingRecipe> serializer = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab_crafting"),
            new RecipeSerializer<>(MapCodec.unit(SlabCraftingRecipe::new), StreamCodec.unit(new SlabCraftingRecipe()))
        );
        ModObjects.SLAB_CRAFTING_SERIALIZER = () -> serializer;

        CreativeModeTab tab = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "main"),
            FabricCreativeModeTab.builder()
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
