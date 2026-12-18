package com.itmecasey.slabanything.mixin;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {
    @Shadow
    private SelectableRecipe.SingleInputSet<StonecutterRecipe> recipesForInput;

    @Inject(method = "setupRecipeList", at = @At("RETURN"))
    private void slabanything$addSlabRecipe(ItemStack stack, CallbackInfo ci) {
        if (!SlabEligibilityCache.getConfig().enableStonecutter || stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return;
        }
        Block block = blockItem.getBlock();
        if (!SlabEligibilityCache.isEligible(block)) {
            return;
        }
        ItemStack result = SlabAnythingItem.createStack(block, 2);
        if (result.isEmpty()) {
            return;
        }
        for (SelectableRecipe.SingleInputEntry<StonecutterRecipe> existing : recipesForInput.entries()) {
            if (existing.recipe().recipe().map(h -> h.id().identifier().getNamespace().equals(ModObjects.MOD_ID)).orElse(false)) {
                return;
            }
        }
        ResourceKey<Recipe<?>> key = ResourceKey.create(
            Registries.RECIPE,
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "stonecutter_" + BuiltInRegistries.BLOCK.getKey(block).getPath())
        );
        StonecutterRecipe recipe = new StonecutterRecipe(
            new Recipe.CommonInfo(true),
            Ingredient.of(stack.getItem()),
            ItemStackTemplate.fromNonEmptyStack(result)
        );
        SelectableRecipe.SingleInputEntry<StonecutterRecipe> entry = new SelectableRecipe.SingleInputEntry<>(
            Ingredient.of(stack.getItem()),
            new SelectableRecipe<>(new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(result)), Optional.of(new RecipeHolder<>(key, recipe)))
        );
        List<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> entries = new ArrayList<>(recipesForInput.entries());
        entries.add(entry);
        recipesForInput = new SelectableRecipe.SingleInputSet<>(entries);
    }
}
