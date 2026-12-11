package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabCraftingHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class SlabCraftingRecipe extends CustomRecipe {
    public SlabCraftingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return SlabCraftingHelper.findMatchingBlock(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Block block = SlabCraftingHelper.findMatchingBlock(input);
        return block == null ? ItemStack.EMPTY : SlabAnythingItem.createStack(block, 6);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 1;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<CustomRecipe> getSerializer() {
        return (RecipeSerializer<CustomRecipe>) ModObjects.SLAB_CRAFTING_SERIALIZER.get();
    }
}
