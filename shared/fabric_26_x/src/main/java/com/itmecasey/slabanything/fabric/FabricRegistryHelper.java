package com.itmecasey.slabanything.fabric;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import com.itmecasey.slabanything.common.VersionBridge;
import com.itmecasey.slabanything.version.SlabAnythingBlockEntity;
import com.itmecasey.slabanything.version.SlabAnythingBlockImpl;
import com.itmecasey.slabanything.version.SlabCraftingRecipe;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class FabricRegistryHelper {
    private static BlockEntityType<SlabAnythingBlockEntity> beType;

    private FabricRegistryHelper() {}

    public static void register() {
        List<Block> existing = new ArrayList<>();
        BuiltInRegistries.BLOCK.forEach(existing::add);
        for (Block b : existing) {
            tryRegisterForBlock(b);
        }

        beType = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            FabricBlockEntityTypeBuilder.create(
                SlabAnythingBlockEntity::new,
                ModObjects.SLAB_BLOCKS.values().toArray(new Block[0])
            ).build()
        );
        ModObjects.SLAB_BLOCK_ENTITY = () -> beType;

        RegistryEntryAddedCallback.event(BuiltInRegistries.BLOCK).register((rawId, id, block) ->
            tryRegisterForBlock(block)
        );

        RecipeSerializer<SlabCraftingRecipe> serializer = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab_crafting"),
            new RecipeSerializer<>(MapCodec.unit(() -> SlabCraftingRecipe.INSTANCE), StreamCodec.unit(SlabCraftingRecipe.INSTANCE))
        );
        ModObjects.SLAB_CRAFTING_SERIALIZER = () -> serializer;

        CreativeModeTab tab = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "main"),
            FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.slabanything.main"))
                .icon(() -> {
                    SlabAnythingItem first = ModObjects.SLAB_ITEMS.values().stream().findFirst().orElse(null);
                    return first != null ? new ItemStack(first) : new ItemStack(Items.STONE_SLAB);
                })
                .displayItems((params, output) -> {
                    for (Map.Entry<Block, SlabAnythingItem> entry : ModObjects.SLAB_ITEMS.entrySet()) {
                        if (SlabEligibilityCache.isEligible(entry.getKey())) {
                            output.accept(new ItemStack(entry.getValue()));
                        }
                    }
                })
                .build()
        );
        ModObjects.CREATIVE_TAB = () -> tab;
    }

    private static SlabAnythingBlock tryRegisterForBlock(Block b) {
        if (b instanceof SlabAnythingBlock || ModObjects.SLAB_BLOCKS.containsKey(b)) {
            return null;
        }
        if (!SlabEligibilityCache.isEligibleForRegistration(b)) {
            return null;
        }
        ModObjects.SlabId sid = ModObjects.slabIdFor(
            VersionBridge.INSTANCE.getBlockId(b),
            candidate -> {
                Identifier rl = Identifier.fromNamespaceAndPath(candidate.namespace(), candidate.path());
                return BuiltInRegistries.BLOCK.containsKey(rl)
                    || BuiltInRegistries.ITEM.containsKey(rl)
                    || ModObjects.REGISTERED_SLAB_IDS.contains(candidate.fullId());
            }
        );
        Identifier rl = Identifier.fromNamespaceAndPath(sid.namespace(), sid.path());
        SlabAnythingBlock slab = Registry.register(
            BuiltInRegistries.BLOCK, rl,
            new SlabAnythingBlockImpl(VersionBridge.INSTANCE.createSlabBlockProperties(sid.namespace(), sid.path()), b)
        );
        SlabAnythingItem item = Registry.register(
            BuiltInRegistries.ITEM, rl,
            new SlabAnythingItem(slab, VersionBridge.INSTANCE.createSlabItemProperties(sid.namespace(), sid.path()))
        );
        ModObjects.SLAB_BLOCKS.put(b, slab);
        ModObjects.SLAB_ITEMS.put(b, item);
        ModObjects.REGISTERED_SLAB_IDS.add(sid.fullId());
        return slab;
    }
}
