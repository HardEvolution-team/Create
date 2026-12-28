/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.ponder.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.*;

import java.util.function.Supplier;

/** The bird that hangs on a chain by its wrench. */
public final class ChainConveyorParrotElement extends ParrotElement {
    private final ItemStack wrench = AllRefs.AllItems.WRENCH.stack();
    public ChainConveyorParrotElement(Vec3d at, Supplier<? extends ParrotPose> p) { super(at, p); }
    /** at once and whole */
    public void appear() { setVisible(true); setFade(1); }

    @Override
    protected void draw(PonderScene s, int step, float partial) {
        if (step != LAST || entity == null) return;
        Vec3d at = getPositionOffset(), was = new Vec3d(entity.prevPosX, entity.prevPosY, entity.prevPosZ), now = was.add(at.subtract(was).scale(partial)).add(location);
        float yaw = entity.prevRotationYaw + MathHelper.wrapDegrees(entity.rotationYaw - entity.prevRotationYaw) * partial;
        GlStateManager.translate(now.x, now.y + 1.5, now.z);
        GlStateManager.rotate(yaw, 0, 1, 0);
        GlStateManager.rotate(MathHelper.sin((s.getCurrentTime() + partial) * .2f) * 10, 0, 0, 1);
        GlStateManager.rotate(-yaw, 0, 1, 0);
        GlStateManager.translate(-now.x, -now.y - 1.5, -now.z);
        entity.flapSpeed = 2;
        GlStateManager.pushMatrix();
        super.draw(s, step, partial);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.translate(now.x, now.y + 1.25, now.z);
        GlStateManager.rotate(yaw + 90, 0, 1, 0);
        GlStateManager.rotate(90, 1, 0, 0);
        GlStateManager.rotate(90, 0, 0, 1);
        Minecraft.getMinecraft().getRenderItem().renderItem(wrench, ItemCameraTransforms.TransformType.GROUND);
        GlStateManager.popMatrix();
    }
}
