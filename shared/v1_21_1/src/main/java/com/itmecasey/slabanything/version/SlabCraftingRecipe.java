package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabCraftingHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class SlabCraftingRecipe extends CustomRecipe {
    public SlabCraftingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !SlabCraftingHelper.findCraftingResult(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return SlabCraftingHelper.findCraftingResult(input);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<CustomRecipe> getSerializer() {
        return (RecipeSerializer<CustomRecipe>) ModObjects.SLAB_CRAFTING_SERIALIZER.get();
    }
}
