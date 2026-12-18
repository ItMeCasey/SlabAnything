package com.itmecasey.slabanything.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SlabCoreTest {

    @Test
    void testConfigRoundTrip(@TempDir Path tempDir) {
        Path cfgPath = tempDir.resolve("slabanything.json");
        SlabConfig cfg = SlabConfig.load(cfgPath);
        assertEquals(SlabConfig.FilterMode.BLACKLIST, cfg.filterMode);
        assertTrue(cfg.excludeNonFullBlocks);
        assertTrue(cfg.skipExistingSlabs);
        assertTrue(cfg.slabSave);
        assertTrue(cfg.slabsRemakeBlock);
        assertTrue(cfg.slabsRemakeBlockInStonecutter);

        cfg.filterMode = SlabConfig.FilterMode.WHITELIST;
        cfg.modList = List.of("create", "botania");
        cfg.slabSave = false;
        cfg.slabsRemakeBlock = false;
        cfg.slabsRemakeBlockInStonecutter = false;
        cfg.save(cfgPath);

        SlabConfig reloaded = SlabConfig.load(cfgPath);
        assertEquals(SlabConfig.FilterMode.WHITELIST, reloaded.filterMode);
        assertEquals(List.of("create", "botania"), reloaded.modList);
        assertFalse(reloaded.slabSave);
        assertFalse(reloaded.slabsRemakeBlock);
        assertFalse(reloaded.slabsRemakeBlockInStonecutter);

        Path missing = tempDir.resolve("does_not_exist.json");
        assertNull(SlabConfig.readLegacyJson(missing));
        assertNotNull(SlabConfig.readLegacyJson(cfgPath));
    }

    @Test
    void testEligibilityBlacklistAndWhitelist() {
        SlabConfig cfg = new SlabConfig();
        cfg.modList = List.of("bannedmod");
        cfg.blockList = List.of("minecraft:tnt");
        cfg.tagList = List.of("#minecraft:shulker_boxes");

        var stone = new SlabEligibility.BlockMetadata(
            "minecraft:stone", "minecraft", Set.of("minecraft:base_stone_overworld"),
            false, true, false, false, true // hasExistingSlab = true
        );
        // skipExistingSlabs = true by default -> false
        assertFalse(SlabEligibility.isEligible(cfg, stone));

        var bookshelf = new SlabEligibility.BlockMetadata(
            "minecraft:bookshelf", "minecraft", Set.of(),
            false, true, false, false, false
        );
        assertTrue(SlabEligibility.isEligible(cfg, bookshelf));

        var tnt = new SlabEligibility.BlockMetadata(
            "minecraft:tnt", "minecraft", Set.of(),
            false, true, false, false, false
        );
        assertFalse(SlabEligibility.isEligible(cfg, tnt));

        var bannedModBlock = new SlabEligibility.BlockMetadata(
            "bannedmod:fancy_block", "bannedmod", Set.of(),
            false, true, false, false, false
        );
        assertFalse(SlabEligibility.isEligible(cfg, bannedModBlock));

        // Switch to WHITELIST
        cfg.filterMode = SlabConfig.FilterMode.WHITELIST;
        cfg.modList = List.of("allowedmod");
        cfg.blockList = List.of();
        cfg.tagList = List.of();

        assertFalse(SlabEligibility.isEligible(cfg, bookshelf));
        var allowedBlock = new SlabEligibility.BlockMetadata(
            "allowedmod:cool_brick", "allowedmod", Set.of(),
            false, true, false, false, false
        );
        assertTrue(SlabEligibility.isEligible(cfg, allowedBlock));
    }

    @Test
    void testUvMathBottomAndTop() {
        assertEquals(0.0f, UvMath.remapY(0.0f, UvMath.Half.BOTTOM), 1e-6f);
        assertEquals(0.5f, UvMath.remapY(1.0f, UvMath.Half.BOTTOM), 1e-6f);
        assertEquals(0.5f, UvMath.remapY(0.0f, UvMath.Half.TOP), 1e-6f);
        assertEquals(1.0f, UvMath.remapY(1.0f, UvMath.Half.TOP), 1e-6f);

        float v0 = 0.25f; // top of sprite
        float v1 = 0.75f; // bottom of sprite
        float vMid = 0.50f;

        // Bottom slab: top of slab (orig v0) -> vMid, bottom of slab (orig v1) -> v1
        assertEquals(vMid, UvMath.remapSideV(v0, v1, v0, UvMath.Half.BOTTOM), 1e-6f);
        assertEquals(v1, UvMath.remapSideV(v0, v1, v1, UvMath.Half.BOTTOM), 1e-6f);

        // Top slab: top of slab (orig v0) -> v0, bottom of slab (orig v1) -> vMid
        assertEquals(v0, UvMath.remapSideV(v0, v1, v0, UvMath.Half.TOP), 1e-6f);
        assertEquals(vMid, UvMath.remapSideV(v0, v1, v1, UvMath.Half.TOP), 1e-6f);
    }
}
