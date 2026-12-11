package com.itmecasey.slabanything.forge;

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
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Set;

public final class ForgeRegistryHelper {
    private ForgeRegistryHelper() {}

    public static void register(FMLJavaModLoadingContext context) {
        BusGroup modBus = context.getModBusGroup();
        DeferredRegister<DataComponentType<?>> components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ModObjects.MOD_ID);
        DeferredRegister<Block> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, ModObjects.MOD_ID);
        DeferredRegister<Item> items = DeferredRegister.create(ForgeRegistries.ITEMS, ModObjects.MOD_ID);
        DeferredRegister<BlockEntityType<?>> blockEntities = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ModObjects.MOD_ID);
        DeferredRegister<RecipeSerializer<?>> serializers = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ModObjects.MOD_ID);
        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModObjects.MOD_ID);

        RegistryObject<DataComponentType<String>> comp = components.register("slab_block",
            () -> DataComponentType.<String>builder()
                .persistent(Codec.STRING)
                .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                .build());
        RegistryObject<SlabAnythingBlock> block = blocks.register("slab",
            () -> new SlabAnythingBlockImpl(VersionBridge.INSTANCE.createSlabBlockProperties()));
        RegistryObject<SlabAnythingItem> item = items.register("slab",
            () -> new SlabAnythingItem(VersionBridge.INSTANCE.createSlabItemProperties()));
        RegistryObject<BlockEntityType<SlabAnythingBlockEntity>> be = blockEntities.register("slab",
            () -> new BlockEntityType<>(SlabAnythingBlockEntity::new, Set.of(block.get())));
        RegistryObject<RecipeSerializer<SlabCraftingRecipe>> ser = serializers.register("slab_crafting",
            () -> new RecipeSerializer<>(MapCodec.unit(SlabCraftingRecipe::new), StreamCodec.unit(new SlabCraftingRecipe())));
        RegistryObject<CreativeModeTab> tab = tabs.register("main",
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
