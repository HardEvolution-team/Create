/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.BatchedTiles;
import com.electrifiedded.archaiclib.modern.client.Pose;
import com.electrifiedded.archaiclib.modern.client.FluidBox;
import com.electrifiedded.archaiclib.modern.kinetics.client.KineticClock;
import com.electrifiedded.create.processing.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fluids.FluidTank;

import java.util.*;

/** Fluids side by side, the items floating in a ring, and what is being poured out. */
class BasinRenderer extends TileEntitySpecialRenderer<TileBasin> implements BatchedTiles {
    @Override public boolean drawsInBatch() { return true; }
    @Override
    public void render(TileBasin t, double x, double y, double z, float partial, int destroyStage, float alpha) {
        // small things, not worth drawing from afar
        if (x * x + y * y + z * z > 48 * 48) return;
        com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient.drawItems(t, x, y, z);
        Pose.begin(x, y, z);
        Pose.shade();
        Pose.enableRescaleNormal();
        float fluid = fluids(t);
        items(t, fluid, partial);
        pours(t, partial);
        Pose.disableRescaleNormal();
        Pose.end();
    }

    private static void item(ItemStack s) { Pose.item(s, TransformType.GROUND); }

    private static float fluids(TileBasin t) {
        int sum = 0;
        for (FluidTank k : t.tanks()) sum += k.getFluidAmount();
        if (sum < 1) return 0;
        float total = sum;
        Pose.direct(() -> layers(t, total));
        return top(total);
    }
    private static float top(float total) {
        float l = 1 - MathHelper.clamp(total / 2000, 0, 1);
        return 2 / 16f + 12 / 16f * (1 - l * l);
    }
    private static void layers(TileBasin t, float total) {
        float top = top(total), at = 2 / 16f;
        for (FluidTank k : t.tanks()) {
            if (k.getFluidAmount() == 0) continue;
            float to = at + k.getFluidAmount() / total * 12 / 16f;
            FluidBox.draw(k.getFluid(), at, 2 / 16f, 2 / 16f, to, top, 14 / 16f);
            at = to;
        }
    }

    private static void items(TileBasin t, float fluid, float partial) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < t.items.getSlots(); i++) if (!t.items.getStackInSlot(i).isEmpty()) l.add(t.items.getStackInSlot(i));
        if (l.isEmpty()) return;
        Random r = new Random(t.getPos().hashCode());
        float level = MathHelper.clamp(fluid - .3f, .125f, .6f), part = 360f / l.size();
        Pose.pushMatrix();
        Pose.translate(.5f, .2f, .5f);
        Pose.rotate(t.turnBefore + (t.turn - t.turnBefore) * partial, 0, 1, 0);
        for (int i = 0; i < l.size(); i++) {
            float a = part * (l.size() - i);
            Pose.pushMatrix();
            if (fluid > 0) Pose.translate(0, (Math.sin(KineticClock.time(partial) / 12 + a) + 1.5) / 32, 0);
            Pose.rotate(a, 0, 1, 0);
            Pose.translate(l.size() == 1 ? 0 : .125f, level, 0);
            Pose.rotate(35, 0, 1, 0);
            Pose.rotate(65, 1, 0, 0);
            for (int n = 0; n <= l.get(i).getCount() / 8; n++) {
                Pose.pushMatrix();
                Pose.translate((r.nextFloat() - .5f) / 8, (r.nextFloat() - .5f) / 8, (r.nextFloat() - .5f) / 8);
                item(l.get(i));
                Pose.popMatrix();
            }
            Pose.popMatrix();
        }
        Pose.popMatrix();
    }

    private static void pours(TileBasin t, float partial) {
        if (t.pours.isEmpty()) return;
        IBlockState s = t.getWorld().getBlockState(t.getPos());
        if (!(s.getBlock() instanceof BlockBasin) || s.getValue(BlockBasin.FACING) == EnumFacing.DOWN) return;
        EnumFacing f = s.getValue(BlockBasin.FACING);
        for (TileBasin.Pour p : t.pours) {
            float n = 1 - (p.ticks - partial) / TileBasin.POUR_TIME;
            if (n > .35f) continue;
            Pose.pushMatrix();
            Pose.translate(.5 + f.getXOffset() * (.55 + n * .5), Math.max(-.55f, -n * n * 2), .5 + f.getZOffset() * (.55 + n * .5));
            Pose.rotate(-f.getHorizontalAngle(), 0, 1, 0);
            Pose.rotate(n * 180, 1, 0, 0);
            item(p.stack);
            Pose.popMatrix();
        }
    }
}
