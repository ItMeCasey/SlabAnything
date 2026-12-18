package com.itmecasey.slabanything.neoforge;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.VersionBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.io.IOException;

/**
 * Fresh showcase world for testing Slab Anything features by hand when SLABANYTHING_SHOWCASE=1.
 */
final class SlabShowcase {
    private static final String WORLD = "slabanything_showcase";
    private static boolean loading;
    private static boolean requested;
    private static int idle;

    private SlabShowcase() {}

    static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!loading) {
            create(mc);
        } else if (!requested && mc.level != null && mc.player != null && ++idle > 40) {
            requested = true;
            MinecraftServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> build(server));
            }
        }
    }

    private static void create(Minecraft mc) {
        if (mc.level != null || ++idle < 60) {
            return;
        }
        LevelStorageSource source = mc.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException ignored) {}
        }
        LevelSettings settings = new LevelSettings(
            WORLD,
            GameType.SURVIVAL,
            new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false),
            true,
            WorldDataConfiguration.DEFAULT
        );
        loading = true;
        idle = 0;
        mc.createWorldOpenFlows().createFreshLevel(
            WORLD,
            settings,
            new WorldOptions(0L, false, false),
            registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
            new TitleScreen()
        );
    }

    private static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        BlockPos origin = new BlockPos(0, -60, 0);

        // Clear a small flat area and lay a stone-brick showcase pad
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                level.setBlock(origin.offset(dx, -1, dz), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }

        // Stations: Crafting Table & Stonecutter + Supply Chest
        level.setBlock(origin.offset(-2, 0, -3), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(origin.offset(-1, 0, -3), Blocks.STONECUTTER.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos chestPos = origin.offset(0, 0, -3);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(chestPos) instanceof Container chest) {
            chest.setItem(0, new ItemStack(Blocks.BOOKSHELF, 12));
            chest.setItem(1, new ItemStack(Blocks.GRASS_BLOCK, 12));
            chest.setItem(2, new ItemStack(Blocks.GLASS, 12));
            chest.setItem(3, new ItemStack(Blocks.GLOWSTONE, 12));
            chest.setItem(4, new ItemStack(Blocks.DIAMOND_BLOCK, 12));
            chest.setItem(5, SlabAnythingItem.createStack(Blocks.BOOKSHELF, 16));
            chest.setItem(6, SlabAnythingItem.createStack(Blocks.GRASS_BLOCK, 16));
            chest.setItem(7, SlabAnythingItem.createStack(Blocks.GLOWSTONE, 16));
            chest.setItem(8, SlabAnythingItem.createStack(Blocks.DIAMOND_BLOCK, 16));
            chest.setItem(9, new ItemStack(Items.DIAMOND_PICKAXE));
            chest.setItem(10, new ItemStack(Items.DIAMOND_AXE));
            chest.setItem(11, new ItemStack(Items.DIAMOND_SHOVEL));
        }

        // Single bottom & top slabs
        placeSingleSlab(level, origin.offset(-3, 0, 2), Blocks.GRASS_BLOCK, SlabType.BOTTOM);
        placeSingleSlab(level, origin.offset(-2, 0, 2), Blocks.GRASS_BLOCK, SlabType.TOP);
        placeSingleSlab(level, origin.offset(-1, 0, 2), Blocks.BOOKSHELF, SlabType.BOTTOM);
        placeSingleSlab(level, origin.offset(0, 0, 2), Blocks.BOOKSHELF, SlabType.TOP);
        placeSingleSlab(level, origin.offset(1, 0, 2), Blocks.GLOWSTONE, SlabType.BOTTOM);
        placeSingleSlab(level, origin.offset(2, 0, 2), Blocks.GLASS, SlabType.TOP);

        // Same-type & mixed double slabs (for testing Slab Save #29)
        placeDoubleSlab(level, origin.offset(-2, 0, 4), Blocks.BOOKSHELF, Blocks.BOOKSHELF);
        placeDoubleSlab(level, origin.offset(-1, 0, 4), Blocks.BOOKSHELF, Blocks.OAK_LOG);
        placeDoubleSlab(level, origin.offset(0, 0, 4), Blocks.GRASS_BLOCK, Blocks.GLOWSTONE);
        placeDoubleSlab(level, origin.offset(1, 0, 4), Blocks.DIAMOND_BLOCK, Blocks.DIRT);
        placeDoubleSlab(level, origin.offset(2, 0, 4), Blocks.OBSIDIAN, Blocks.GLASS);

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.teleportTo(level, 0.5, -60.0, -0.5, java.util.Set.of(), 0.0f, 10.0f, true);
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIAMOND_PICKAXE));
            player.getInventory().add(new ItemStack(Items.DIAMOND_AXE));
            player.getInventory().add(new ItemStack(Items.DIAMOND_SHOVEL));
            player.getInventory().add(SlabAnythingItem.createStack(Blocks.BOOKSHELF, 16));
            player.getInventory().add(SlabAnythingItem.createStack(Blocks.GRASS_BLOCK, 16));
            player.getInventory().add(SlabAnythingItem.createStack(Blocks.GLOWSTONE, 16));
            player.getInventory().add(new ItemStack(Blocks.BOOKSHELF, 6));
            player.getInventory().add(new ItemStack(Blocks.DIAMOND_BLOCK, 6));
        }
    }

    private static void placeSingleSlab(ServerLevel level, BlockPos pos, Block source, SlabType type) {
        SlabAnythingBlock slabBlock = ModObjects.SLAB_BLOCKS.get(source);
        if (slabBlock == null) {
            return;
        }
        int light = Math.max(0, Math.min(15, VersionBridge.INSTANCE.getLightEmission(source.defaultBlockState())));
        BlockState state = slabBlock.defaultBlockState()
            .setValue(SlabAnythingBlock.TYPE, type)
            .setValue(SlabAnythingBlock.WATERLOGGED, false)
            .setValue(SlabAnythingBlock.LIGHT, light);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity be) {
            String id = VersionBridge.INSTANCE.getBlockId(source);
            if (type == SlabType.BOTTOM) {
                be.setBlocks(id, "");
            } else {
                be.setBlocks("", id);
            }
        }
    }

    private static void placeDoubleSlab(ServerLevel level, BlockPos pos, Block bottom, Block top) {
        SlabAnythingBlock slabBlock = ModObjects.SLAB_BLOCKS.get(bottom);
        if (slabBlock == null) {
            return;
        }
        int light = Math.max(
            VersionBridge.INSTANCE.getLightEmission(bottom.defaultBlockState()),
            VersionBridge.INSTANCE.getLightEmission(top.defaultBlockState())
        );
        BlockState state = slabBlock.defaultBlockState()
            .setValue(SlabAnythingBlock.TYPE, SlabType.DOUBLE)
            .setValue(SlabAnythingBlock.WATERLOGGED, false)
            .setValue(SlabAnythingBlock.LIGHT, Math.max(0, Math.min(15, light)));
        level.setBlock(pos, state, Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity be) {
            be.setBlocks(VersionBridge.INSTANCE.getBlockId(bottom), VersionBridge.INSTANCE.getBlockId(top));
        }
    }
}
