package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabCraftingHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class SlabCraftingRecipe extends CustomRecipe {
    public static final SlabCraftingRecipe INSTANCE = new SlabCraftingRecipe();

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !SlabCraftingHelper.findCraftingResult(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return SlabCraftingHelper.findCraftingResult(input);
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return (RecipeSerializer<? extends CustomRecipe>) ModObjects.SLAB_CRAFTING_SERIALIZER.get();
    }
}
