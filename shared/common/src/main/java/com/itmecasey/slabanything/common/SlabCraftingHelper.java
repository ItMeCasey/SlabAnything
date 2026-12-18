package com.itmecasey.slabanything.common;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;

/**
 * Shared matching logic for crafting:
 * - 3 matching eligible blocks in a horizontal row -> 6 slabs
 * - 2 matching slabs (shapeless) -> 1 full source block
 */
public final class SlabCraftingHelper {
    private SlabCraftingHelper() {}

    public static ItemStack findCraftingResult(CraftingInput input) {
        int nonEmptyCount = 0;
        ItemStack first = ItemStack.EMPTY;
        ItemStack second = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (!s.isEmpty()) {
                nonEmptyCount++;
                if (nonEmptyCount == 1) {
                    first = s;
                } else if (nonEmptyCount == 2) {
                    second = s;
                } else if (nonEmptyCount > 3) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (nonEmptyCount == 2 && SlabEligibilityCache.getConfig().slabsRemakeBlock) {
            if (first.getItem() instanceof SlabAnythingItem s0 && second.getItem() instanceof SlabAnythingItem s1) {
                Block source = s0.getSourceBlock();
                if (source == s1.getSourceBlock()) {
                    Item blockItem = Item.byBlock(source);
                    if (blockItem != Items.AIR) {
                        return new ItemStack(blockItem, 1);
                    }
                }
            }
            return ItemStack.EMPTY;
        }

        if (nonEmptyCount == 3) {
            Block block = findMatchingBlock(input);
            if (block != null) {
                return SlabAnythingItem.createStack(block, 6);
            }
        }
        return ItemStack.EMPTY;
    }

    public static Block findMatchingBlock(CraftingInput input) {
        if (!SlabEligibilityCache.getConfig().enableCraftingTable || input.width() < 3) {
            return null;
        }
        int nonEmptyCount = 0;
        for (int i = 0; i < input.size(); i++) {
            if (!input.getItem(i).isEmpty()) {
                nonEmptyCount++;
            }
        }
        if (nonEmptyCount != 3) {
            return null;
        }

        for (int row = 0; row < input.height(); row++) {
            for (int col = 0; col <= input.width() - 3; col++) {
                ItemStack s0 = input.getItem(col, row);
                ItemStack s1 = input.getItem(col + 1, row);
                ItemStack s2 = input.getItem(col + 2, row);
                if (!s0.isEmpty() && !s1.isEmpty() && !s2.isEmpty()
                    && s0.getItem() instanceof BlockItem b0
                    && s1.getItem() == s0.getItem()
                    && s2.getItem() == s0.getItem()) {
                    Block block = b0.getBlock();
                    if (SlabEligibilityCache.isEligible(block)) {
                        return block;
                    }
                }
            }
        }
        return null;
    }
}
