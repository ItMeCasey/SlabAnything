package com.itmecasey.slabanything.forge;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import com.itmecasey.slabanything.common.VersionBridge;
import com.itmecasey.slabanything.version.SlabAnythingBlockEntity;
import com.itmecasey.slabanything.version.SlabAnythingBlockImpl;
import com.itmecasey.slabanything.version.SlabCraftingRecipe;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ForgeRegistryHelper {
    private ForgeRegistryHelper() {}

    public static void register(FMLJavaModLoadingContext context) {
        RegisterEvent.getBus(context.getModBusGroup()).addListener(Priority.LOWEST, ForgeRegistryHelper::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            List<Block> existing = new ArrayList<>();
            BuiltInRegistries.BLOCK.forEach(existing::add);
            event.register(Registries.BLOCK, helper -> {
                for (Block b : existing) {
                    if (SlabEligibilityCache.isEligibleForRegistration(b)) {
                        ModObjects.SlabId sid = ModObjects.slabIdFor(
                            VersionBridge.INSTANCE.getBlockId(b),
                            candidate -> {
                                Identifier rl = Identifier.fromNamespaceAndPath(candidate.namespace(), candidate.path());
                                return BuiltInRegistries.BLOCK.containsKey(rl)
                                    || BuiltInRegistries.ITEM.containsKey(rl)
                                    || ModObjects.REGISTERED_SLAB_IDS.contains(candidate.fullId());
                            }
                        );
                        SlabAnythingBlock slab = new SlabAnythingBlockImpl(
                            VersionBridge.INSTANCE.createSlabBlockProperties(sid.namespace(), sid.path()), b
                        );
                        helper.register(Identifier.fromNamespaceAndPath(sid.namespace(), sid.path()), slab);
                        ModObjects.SLAB_BLOCKS.put(b, slab);
                        ModObjects.REGISTERED_SLAB_IDS.add(sid.fullId());
                    }
                }
            });
        } else if (event.getRegistryKey().equals(Registries.ITEM)) {
            event.register(Registries.ITEM, helper -> {
                for (Map.Entry<Block, SlabAnythingBlock> entry : ModObjects.SLAB_BLOCKS.entrySet()) {
                    Block b = entry.getKey();
                    SlabAnythingBlock slab = entry.getValue();
                    Identifier blockKey = BuiltInRegistries.BLOCK.getKey(slab);
                    SlabAnythingItem item = new SlabAnythingItem(
                        slab, VersionBridge.INSTANCE.createSlabItemProperties(blockKey.getNamespace(), blockKey.getPath())
                    );
                    helper.register(blockKey, item);
                    ModObjects.SLAB_ITEMS.put(b, item);
                }
            });
        } else if (event.getRegistryKey().equals(Registries.BLOCK_ENTITY_TYPE)) {
            event.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
                BlockEntityType<SlabAnythingBlockEntity> be = new BlockEntityType<>(
                    SlabAnythingBlockEntity::new,
                    Set.copyOf(ModObjects.SLAB_BLOCKS.values())
                );
                helper.register(Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"), be);
                ModObjects.SLAB_BLOCK_ENTITY = () -> be;
            });
        } else if (event.getRegistryKey().equals(Registries.RECIPE_SERIALIZER)) {
            event.register(Registries.RECIPE_SERIALIZER, helper -> {
                RecipeSerializer<SlabCraftingRecipe> ser = new RecipeSerializer<>(
                    MapCodec.unit(() -> SlabCraftingRecipe.INSTANCE),
                    StreamCodec.unit(SlabCraftingRecipe.INSTANCE)
                );
                helper.register(Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab_crafting"), ser);
                ModObjects.SLAB_CRAFTING_SERIALIZER = () -> ser;
            });
        } else if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
            event.register(Registries.CREATIVE_MODE_TAB, helper -> {
                CreativeModeTab tab = CreativeModeTab.builder()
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
                    .build();
                helper.register(Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "main"), tab);
                ModObjects.CREATIVE_TAB = () -> tab;
            });
        }
    }
}
