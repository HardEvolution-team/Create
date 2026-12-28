/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.BatchedTiles;
import com.electrifiedded.archaiclib.modern.client.Pose;
import com.electrifiedded.archaiclib.modern.client.LyingItems;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.create.logistics.TileDepot;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;

import java.util.Random;

class DepotRenderer extends TileEntitySpecialRenderer<TileDepot> implements BatchedTiles {
    @Override public boolean drawsInBatch() { return true; }
    @Override
    public void render(TileDepot t, double x, double y, double z, float partial, int destroyStage, float alpha) {
        if (x * x + y * y + z * z > 48 * 48) return;
        x += .5;
        z += .5;
        Pose.begin(x, y + 15 / 16f, z);
        Pose.shade();
        Carried c = t.held;
        if (c != null) {
            float left = 0;
            if (c.from.getAxis() != EnumFacing.Axis.Y) left = c.prevPosition + (c.position - c.prevPosition) * partial - .5f;
            Pose.pushMatrix();
            Pose.translate(c.from.getXOffset() * left, 0, c.from.getZOffset() * left);
            LyingItems.draw(c.stack, c.angle, new Random(0), x, z);
            Pose.popMatrix();
        }
        for (int i = 0; i < t.results.getSlots(); i++) {
            ItemStack s = t.results.getStackInSlot(i);
            if (s.isEmpty()) continue;
            Random r = new Random(i + 1);
            Pose.pushMatrix();
            Pose.rotate(45 * i, 0, 1, 0);
            Pose.translate(.35f, 0, 0);
            if (LyingItemRules.isUpright(s)) Pose.rotate(-45 * i, 0, 1, 0);
            LyingItems.draw(s, (int) (360 * r.nextFloat()), r, x, z);
            Pose.popMatrix();
        }
        Pose.end();
    }
}
