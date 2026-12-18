package com.itmecasey.slabanything.mixin;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.gson.JsonElement;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @Shadow
    private Multimap<RecipeType<?>, RecipeHolder<?>> byType;
    @Shadow
    private Map<ResourceLocation, RecipeHolder<?>> byName;

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("RETURN"))
    private void slabanything$injectSlabRecipes(Map<ResourceLocation, JsonElement> object, ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci) {
        if (ModObjects.SLAB_ITEMS.isEmpty()) {
            return;
        }
        ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> typeBuilder = ImmutableMultimap.builder();
        typeBuilder.putAll(byType);
        ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>> nameBuilder = ImmutableMap.builder();
        nameBuilder.putAll(byName);

        for (Map.Entry<Block, SlabAnythingItem> entry : ModObjects.SLAB_ITEMS.entrySet()) {
            Block source = entry.getKey();
            SlabAnythingItem slabItem = entry.getValue();
            if (!SlabEligibilityCache.isEligible(source)) {
                continue;
            }
            Item blockItem = Item.byBlock(source);
            if (blockItem == Items.AIR) {
                continue;
            }
            ResourceLocation itemKey = BuiltInRegistries.ITEM.getKey(slabItem);
            String sanitized = itemKey.getNamespace() + "_" + itemKey.getPath();

            if (SlabEligibilityCache.getConfig().enableCraftingTable) {
                ResourceLocation craftId = ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "craft_" + sanitized);
                if (!byName.containsKey(craftId)) {
                    ShapedRecipePattern pattern = ShapedRecipePattern.of(Map.of('#', Ingredient.of(blockItem)), "###");
                    ShapedRecipe craftRecipe = new ShapedRecipe(
                        "", CraftingBookCategory.BUILDING, pattern, new ItemStack(slabItem, 6)
                    );
                    RecipeHolder<ShapedRecipe> holder = new RecipeHolder<>(craftId, craftRecipe);
                    typeBuilder.put(RecipeType.CRAFTING, holder);
                    nameBuilder.put(craftId, holder);
                }
            }

            if (SlabEligibilityCache.getConfig().slabsRemakeBlock) {
                ResourceLocation remakeId = ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "remake_" + sanitized);
                if (!byName.containsKey(remakeId)) {
                    NonNullList<Ingredient> inputs = NonNullList.of(Ingredient.EMPTY, Ingredient.of(slabItem), Ingredient.of(slabItem));
                    ShapelessRecipe remakeRecipe = new ShapelessRecipe(
                        "", CraftingBookCategory.BUILDING, new ItemStack(blockItem, 1), inputs
                    );
                    RecipeHolder<ShapelessRecipe> holder = new RecipeHolder<>(remakeId, remakeRecipe);
                    typeBuilder.put(RecipeType.CRAFTING, holder);
                    nameBuilder.put(remakeId, holder);
                }
            }

            if (SlabEligibilityCache.getConfig().enableStonecutter) {
                ResourceLocation cutId = ResourceLocation.fromNamespaceAndPath(ModObjects.MOD_ID, "cut_" + sanitized);
                if (!byName.containsKey(cutId)) {
                    StonecutterRecipe cutRecipe = new StonecutterRecipe(
                        "", Ingredient.of(blockItem), new ItemStack(slabItem, 2)
                    );
                    RecipeHolder<StonecutterRecipe> holder = new RecipeHolder<>(cutId, cutRecipe);
                    typeBuilder.put(RecipeType.STONECUTTING, holder);
                    nameBuilder.put(cutId, holder);
                }
            }
        }

        byType = typeBuilder.build();
        byName = nameBuilder.build();
    }
}
