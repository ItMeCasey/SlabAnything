package com.itmecasey.slabanything.common;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Optional runtime integration with SMWTI (Show Me What This Is).
 * When aiming at a double slab, shows the exact half (top or bottom) under the crosshair
 * and lists both halves in the tooltip when mixed.
 */
public final class SmwtiCompat {
    private SmwtiCompat() {}

    public static void initClient() {
        try {
            Class<?> apiClass = Class.forName("com.itmecasey.smwti.api.SmwtiApi");
            Class<?> overrideClass = Class.forName("com.itmecasey.smwti.api.TargetOverride");
            Class<?> blockViewClass = Class.forName("com.itmecasey.smwti.api.BlockView");

            Method stateGetter = blockViewClass.getMethod("state");
            Method posGetter = blockViewClass.getMethod("pos");
            Method entityGetter = blockViewClass.getMethod("entity");

            Object override = Proxy.newProxyInstance(
                SmwtiCompat.class.getClassLoader(),
                new Class<?>[]{overrideClass},
                (proxy, method, args) -> {
                    if (args == null || args.length != 1) {
                        return null;
                    }
                    Object view = args[0];
                    BlockState state = (BlockState) stateGetter.invoke(view);
                    if (!(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
                        return null;
                    }
                    if (state.getValue(SlabAnythingBlock.TYPE) != SlabType.DOUBLE) {
                        return null;
                    }
                    BlockPos pos = (BlockPos) posGetter.invoke(view);
                    BlockEntity be = (BlockEntity) entityGetter.invoke(view);
                    Block aimed = resolveAimedSource(slabBlock, pos, be);

                    if ("name".equals(method.getName())) {
                        return Component.translatable("block.slabanything.slab_named", aimed.getName());
                    }
                    if ("icon".equals(method.getName())) {
                        ItemStack stack = SlabAnythingItem.createStack(aimed, 1);
                        return stack.isEmpty() ? null : stack;
                    }
                    return null;
                }
            );

            Method overrideBlock = apiClass.getMethod("overrideBlock", overrideClass);
            overrideBlock.invoke(null, override);

            // Also register BlockProvider to show both halves when mixed
            Class<?> providerClass = Class.forName("com.itmecasey.smwti.api.BlockProvider");
            Class<?> tooltipClass = Class.forName("com.itmecasey.smwti.api.Tooltip");
            Method addLine = tooltipClass.getMethod("add", Component.class);

            Object provider = Proxy.newProxyInstance(
                SmwtiCompat.class.getClassLoader(),
                new Class<?>[]{providerClass},
                (proxy, method, args) -> {
                    if (!"append".equals(method.getName()) || args == null || args.length != 2) {
                        return null;
                    }
                    Object tooltip = args[0];
                    Object view = args[1];
                    BlockState state = (BlockState) stateGetter.invoke(view);
                    if (!(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
                        return null;
                    }
                    if (state.getValue(SlabAnythingBlock.TYPE) != SlabType.DOUBLE) {
                        return null;
                    }
                    BlockEntity be = (BlockEntity) entityGetter.invoke(view);
                    if (be instanceof AbstractSlabBlockEntity slabBe) {
                        Block bottom = slabBe.getBottomBlockId().isEmpty()
                            ? slabBlock.getSourceBlock()
                            : slabBe.getBottomState().getBlock();
                        Block top = slabBe.getTopBlockId().isEmpty()
                            ? slabBlock.getSourceBlock()
                            : slabBe.getTopState().getBlock();
                        if (bottom != top) {
                            addLine.invoke(tooltip, Component.literal("Top: ").append(top.getName()));
                            addLine.invoke(tooltip, Component.literal("Bottom: ").append(bottom.getName()));
                        }
                    }
                    return null;
                }
            );

            Method registerBlock = apiClass.getMethod("registerBlock", providerClass);
            registerBlock.invoke(null, provider);
        } catch (Throwable ignored) {
            // SMWTI not installed or different API version; safely ignore.
        }
    }

    private static Block resolveAimedSource(SlabAnythingBlock slabBlock, BlockPos pos, BlockEntity be) {
        Block bottom = slabBlock.getSourceBlock();
        Block top = bottom;
        if (be instanceof AbstractSlabBlockEntity slabBe) {
            if (!slabBe.getBottomBlockId().isEmpty()) {
                bottom = slabBe.getBottomState().getBlock();
            }
            if (!slabBe.getTopBlockId().isEmpty()) {
                top = slabBe.getTopState().getBlock();
            }
        }
        HitResult hit = Minecraft.getInstance().hitResult;
        if (hit instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK && bhr.getBlockPos().equals(pos)) {
            boolean aimedTop = (bhr.getLocation().y - pos.getY()) >= 0.5;
            return aimedTop ? top : bottom;
        }
        return bottom;
    }
}
