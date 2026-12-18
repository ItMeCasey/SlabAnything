package com.itmecasey.slabanything.mixin;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @Mutable
    @Shadow
    @Final
    private RecipeMap recipes;

    @Inject(method = "finalizeRecipeLoading", at = @At("HEAD"))
    private void slabanything$injectSlabRecipes(FeatureFlagSet enabledFeatures, CallbackInfo ci) {
        if (ModObjects.SLAB_ITEMS.isEmpty()) {
            return;
        }
        RecipeMapAccessor acc = (RecipeMapAccessor) recipes;
        ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> byType = ImmutableMultimap.builder();
        byType.putAll(acc.slabanything$getByType());
        ImmutableMap.Builder<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = ImmutableMap.builder();
        byKey.putAll(acc.slabanything$getByKey());

        var existingKeys = acc.slabanything$getByKey().keySet();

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
            Identifier itemKey = BuiltInRegistries.ITEM.getKey(slabItem);
            String sanitized = itemKey.getNamespace() + "_" + itemKey.getPath();

            if (SlabEligibilityCache.getConfig().enableCraftingTable) {
                ResourceKey<Recipe<?>> craftKey = ResourceKey.create(
                    Registries.RECIPE,
                    Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "craft_" + sanitized)
                );
                if (!existingKeys.contains(craftKey)) {
                    ShapedRecipePattern pattern = ShapedRecipePattern.of(Map.of('#', Ingredient.of(blockItem)), "###");
                    ShapedRecipe craftRecipe = new ShapedRecipe(
                        new Recipe.CommonInfo(true),
                        new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.BUILDING, ""),
                        pattern,
                        ItemStackTemplate.fromNonEmptyStack(new ItemStack(slabItem, 6))
                    );
                    RecipeHolder<ShapedRecipe> holder = new RecipeHolder<>(craftKey, craftRecipe);
                    byType.put(RecipeType.CRAFTING, holder);
                    byKey.put(craftKey, holder);
                }
            }

            if (SlabEligibilityCache.getConfig().slabsRemakeBlock) {
                ResourceKey<Recipe<?>> remakeKey = ResourceKey.create(
                    Registries.RECIPE,
                    Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "remake_" + sanitized)
                );
                if (!existingKeys.contains(remakeKey)) {
                    ShapelessRecipe remakeRecipe = new ShapelessRecipe(
                        new Recipe.CommonInfo(true),
                        new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.BUILDING, ""),
                        ItemStackTemplate.fromNonEmptyStack(new ItemStack(blockItem, 1)),
                        java.util.List.of(Ingredient.of(slabItem), Ingredient.of(slabItem))
                    );
                    RecipeHolder<ShapelessRecipe> holder = new RecipeHolder<>(remakeKey, remakeRecipe);
                    byType.put(RecipeType.CRAFTING, holder);
                    byKey.put(remakeKey, holder);
                }
            }

            if (SlabEligibilityCache.getConfig().enableStonecutter) {
                ResourceKey<Recipe<?>> cutKey = ResourceKey.create(
                    Registries.RECIPE,
                    Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "cut_" + sanitized)
                );
                if (!existingKeys.contains(cutKey)) {
                    StonecutterRecipe cutRecipe = new StonecutterRecipe(
                        new Recipe.CommonInfo(true),
                        Ingredient.of(blockItem),
                        ItemStackTemplate.fromNonEmptyStack(new ItemStack(slabItem, 2))
                    );
                    RecipeHolder<StonecutterRecipe> holder = new RecipeHolder<>(cutKey, cutRecipe);
                    byType.put(RecipeType.STONECUTTING, holder);
                    byKey.put(cutKey, holder);
                }
            }
        }

        recipes = RecipeMapAccessor.slabanything$create(byType.build(), byKey.build());
    }
}
