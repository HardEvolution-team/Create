/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.create.CreateConfig;
import com.electrifiedded.create.belt.ItemBeltConnector;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** After the first shaft: dust along the belt that would be built, green if it can be. */
public final class BeltPreview {
    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.world == null || mc.currentScreen != null || mc.isGamePaused()) return;
        for (EnumHand h : EnumHand.values()) {
            ItemStack s = mc.player.getHeldItem(h);
            BlockPos first = s.getItem() instanceof ItemBeltConnector ? ItemBeltConnector.first(s) : null;
            if (first != null && ItemBeltConnector.isShaft(mc.world, first)) { show(mc, mc.world, first); return; }
        }
    }

    private static void show(Minecraft mc, World w, BlockPos first) {
        Random r = w.rand;
        RayTraceResult hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            if (r.nextInt(50) == 0) dust(w, first.getX() + .5 + r.nextFloat() * .5 - .25, first.getY() + .5 + r.nextFloat() * .5 - .25, first.getZ() + .5 + r.nextFloat() * .5 - .25, true);
            return;
        }
        BlockPos to = hit.getBlockPos();
        if (w.getBlockState(to).getBlock().isReplaceable(w, to)) return;
        if (!ItemBeltConnector.isShaft(w, to)) to = to.offset(hit.sideHit);
        int max = CreateConfig.maxBeltLength;
        if (to.equals(first) || to.distanceSq(first) >= max * max) return;
        boolean good = ItemBeltConnector.canConnect(w, first, to);
        Axis a = w.getBlockState(first).getValue(ModernProps.AXIS);
        int x = a == Axis.X ? 0 : to.getX() - first.getX(), y = a == Axis.Y ? 0 : to.getY() - first.getY(), z = a == Axis.Z ? 0 : to.getZ() - first.getZ();
        int length = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
        if (length == 0) return;
        // the nearest of the eight directions
        double sx = Math.round((double) x / length), sy = Math.round((double) y / length), sz = Math.round((double) z / length);
        if (a == Axis.Y && sx != 0 && sz != 0) return;
        for (float f = 0; f < length; f += .0625f)
            if (r.nextInt(10) == 0) dust(w, first.getX() + .5 + sx * f, first.getY() + .5 + sy * f, first.getZ() + .5 + sz * f, good);
    }

    /** the speed of redstone dust is its colour */
    private static void dust(World w, double x, double y, double z, boolean good) {
        w.spawnParticle(EnumParticleTypes.REDSTONE, x, y, z, good ? .3 : .9, good ? .9 : .3, .5);
    }
}
