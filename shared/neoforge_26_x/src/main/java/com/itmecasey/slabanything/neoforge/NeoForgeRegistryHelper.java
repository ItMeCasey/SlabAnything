package com.itmecasey.slabanything.neoforge;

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
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

public final class NeoForgeRegistryHelper {
    private NeoForgeRegistryHelper() {}

    public static void register(IEventBus modBus) {
        DeferredRegister<DataComponentType<?>> components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ModObjects.MOD_ID);
        DeferredRegister<Block> blocks = DeferredRegister.create(Registries.BLOCK, ModObjects.MOD_ID);
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, ModObjects.MOD_ID);
        DeferredRegister<BlockEntityType<?>> blockEntities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModObjects.MOD_ID);
        DeferredRegister<RecipeSerializer<?>> serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ModObjects.MOD_ID);
        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModObjects.MOD_ID);

        DeferredHolder<DataComponentType<?>, DataComponentType<String>> comp = components.register("slab_block",
            () -> DataComponentType.<String>builder()
                .persistent(Codec.STRING)
                .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                .build());
        DeferredHolder<Block, SlabAnythingBlock> block = blocks.register("slab",
            () -> new SlabAnythingBlockImpl(VersionBridge.INSTANCE.createSlabBlockProperties()));
        DeferredHolder<Item, SlabAnythingItem> item = items.register("slab",
            () -> new SlabAnythingItem(VersionBridge.INSTANCE.createSlabItemProperties()));
        DeferredHolder<BlockEntityType<?>, BlockEntityType<SlabAnythingBlockEntity>> be = blockEntities.register("slab",
            () -> new BlockEntityType<>(SlabAnythingBlockEntity::new, Set.of(block.get())));
        DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SlabCraftingRecipe>> ser = serializers.register("slab_crafting",
            () -> new RecipeSerializer<>(MapCodec.unit(SlabCraftingRecipe::new), StreamCodec.unit(new SlabCraftingRecipe())));
        DeferredHolder<CreativeModeTab, CreativeModeTab> tab = tabs.register("main",
            () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.slabanything.main"))
                .icon(() -> SlabAnythingItem.createStack("minecraft:bookshelf", 1))
                .displayItems((params, output) -> {
                    for (Block b : BuiltInRegistries.BLOCK) {
                        if (SlabEligibilityCache.isEligible(b)) {
                            output.accept(SlabAnythingItem.createStack(b, 1));
                        }
                    }
                })
                .build());

        ModObjects.SLAB_BLOCK_COMPONENT = comp;
        ModObjects.SLAB_BLOCK = block;
        ModObjects.SLAB_ITEM = item;
        ModObjects.SLAB_BLOCK_ENTITY = be::get;
        ModObjects.SLAB_CRAFTING_SERIALIZER = ser::get;
        ModObjects.CREATIVE_TAB = tab;

        components.register(modBus);
        blocks.register(modBus);
        items.register(modBus);
        blockEntities.register(modBus);
        serializers.register(modBus);
        tabs.register(modBus);
    }
}
