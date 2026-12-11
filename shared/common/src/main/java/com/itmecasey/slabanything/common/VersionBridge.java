package com.itmecasey.slabanything.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;
import java.util.Set;

/**
 * Version abstraction between Minecraft 1.21.1 and 26.x.
 */
public interface VersionBridge {
    VersionBridge INSTANCE = loadBridge();

    private static VersionBridge loadBridge() {
        try {
            Class<?> cls = Class.forName("com.itmecasey.slabanything.version.VersionBridgeImpl");
            return (VersionBridge) cls.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load VersionBridgeImpl", e);
        }
    }

    String getBlockId(Block block);

    Block getBlockById(String id);

    Set<String> getTagIds(BlockState state);

    boolean isKnownSlab(Block block);

    Set<String> collectKnownSlabBases();

    BlockBehaviour.Properties createSlabBlockProperties(String namespace, String path);

    Item.Properties createSlabItemProperties(String namespace, String path);

    Path getConfigDir();

    /**
     * Gets the light emission of a source state.
     */
    int getLightEmission(BlockState state);

    /**
     * Gets the friction/slipperiness of a source block.
     */
    float getFriction(Block block);

    /**
     * Returns true if the source block is a FallingBlock (sand, gravel, concrete powder, etc.).
     */
    boolean isFallingBlock(Block block);

    /**
     * Triggers falling entity spawn if applicable when unsupported.
     */
    void checkFall(Level level, BlockPos pos, BlockState slabState, BlockState sourceState);

    /**
     * Plays the block placement sound for the given source block.
     */
    void playPlaceSound(Level level, BlockPos pos, Block sourceBlock, Player player);
}
