package com.itmecasey.slabanything.mixin;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin {
    @Shadow
    private List<RecipeHolder<StonecutterRecipe>> recipes;

    @Inject(method = "setupRecipeList", at = @At("RETURN"))
    private void slabanything$addSlabRecipe(Container container, ItemStack stack, CallbackInfo ci) {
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
        for (RecipeHolder<StonecutterRecipe> existing : recipes) {
            if (existing.id().getNamespace().equals(ModObjects.MOD_ID)) {
                return;
            }
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            ModObjects.MOD_ID,
            "stonecutter_" + BuiltInRegistries.BLOCK.getKey(block).getPath()
        );
        StonecutterRecipe recipe = new StonecutterRecipe("slabanything", Ingredient.of(stack.getItem()), result);
        RecipeHolder<StonecutterRecipe> holder = new RecipeHolder<>(id, recipe);
        try {
            recipes.add(holder);
        } catch (UnsupportedOperationException e) {
            recipes = new ArrayList<>(recipes);
            recipes.add(holder);
        }
    }
}
