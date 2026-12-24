package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.VersionBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * Minecraft 1.21.1 VersionBridge implementation.
 */
public class VersionBridgeImpl implements VersionBridge {

    @Override
    public String getBlockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    @Override
    public Block getBlockById(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return net.minecraft.world.level.block.Blocks.AIR;
        }
        return BuiltInRegistries.BLOCK.get(rl);
    }

    @Override
    public Set<String> getTagIds(BlockState state) {
        Set<String> tags = new HashSet<>();
        state.getTags().forEach(tagKey -> tags.add(tagKey.location().toString()));
        return tags;
    }

    @Override
    public boolean isKnownSlab(Block block) {
        return block instanceof SlabBlock;
    }

    @Override
    public Set<String> collectKnownSlabBases() {
        Set<String> bases = new HashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof SlabBlock) {
                ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
                String path = key.getPath();
                if (path.endsWith("_slab")) {
                    String base = path.substring(0, path.length() - 5);
                    String ns = key.getNamespace();
                    bases.add(ns + ":" + base);
                    bases.add(ns + ":" + base + "_planks");
                    bases.add(ns + ":" + base + "s");
                    if ("stone_brick".equals(base)) bases.add("minecraft:stone_bricks");
                    else if ("brick".equals(base)) bases.add("minecraft:bricks");
                    else if ("nether_brick".equals(base)) bases.add("minecraft:nether_bricks");
                    else if ("red_nether_brick".equals(base)) bases.add("minecraft:red_nether_bricks");
                    else if ("mud_brick".equals(base)) bases.add("minecraft:mud_bricks");
                    else if ("prismarine_brick".equals(base)) bases.add("minecraft:prismarine_bricks");
                    else if ("end_stone_brick".equals(base)) bases.add("minecraft:end_stone_bricks");
                    else if ("polished_blackstone_brick".equals(base)) bases.add("minecraft:polished_blackstone_bricks");
                    else if ("deepslate_brick".equals(base)) bases.add("minecraft:deepslate_bricks");
                    else if ("deepslate_tile".equals(base)) bases.add("minecraft:deepslate_tiles");
                    else if ("quartz".equals(base)) bases.add("minecraft:quartz_block");
                    else if ("purpur".equals(base)) bases.add("minecraft:purpur_block");
                }
            }
        }
        return bases;
    }

    @Override
    public BlockBehaviour.Properties createSlabBlockProperties(String namespace, String path) {
        return BlockBehaviour.Properties.of()
            .strength(1.5F, 6.0F)
            .lightLevel(state -> state.getValue(com.itmecasey.slabanything.common.SlabAnythingBlock.LIGHT))
            .noOcclusion();
    }

    @Override
    public Item.Properties createSlabItemProperties(String namespace, String path) {
        return new Item.Properties();
    }

    @Override
    public Path getConfigDir() {
        return Path.of("config");
    }

    @SuppressWarnings("deprecation") // Forge's and NeoForge's own asks for the block at a position; the copied block is not there
    @Override
    public int getLightEmission(BlockState state) {
        return state.getLightEmission();
    }

    @Override
    public boolean isFallingBlock(Block block) {
        return block instanceof FallingBlock;
    }

    @Override
    public void checkFall(Level level, BlockPos pos, BlockState slabState, BlockState sourceState) {
        if (FallingBlock.isFree(level.getBlockState(pos.below())) && pos.getY() >= level.getMinBuildHeight()) {
            FallingBlockEntity.fall(level, pos, slabState);
        }
    }

    @SuppressWarnings("deprecation") // NeoForge's own asks for the block at a position; the copied block is not there
    @Override
    public void playPlaceSound(Level level, BlockPos pos, Block sourceBlock, Player player) {
        SoundType sound = sourceBlock.defaultBlockState().getSoundType();
        level.playSound(
            player, pos, sound.getPlaceSound(), SoundSource.BLOCKS,
            (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F
        );
    }
}
