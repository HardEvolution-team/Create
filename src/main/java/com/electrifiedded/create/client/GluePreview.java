/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.contraption.EntityGlue;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.contraption.ItemSuperGlue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/** Super glue in the hand: shows what is glued around and what the next click glues. */
public final class GluePreview {
    private GluePreview() {}
    @Nullable private static BlockPos first;

    private static boolean holds(EntityPlayer p) { return p != null && p.getHeldItemMainhand().getItem() == AllContent.SUPER_GLUE; }
    @Nullable
    private static BlockPos aimed() { RayTraceResult r = Minecraft.getMinecraft().objectMouseOver; return r != null && r.typeOfHit == RayTraceResult.Type.BLOCK ? r.getBlockPos() : null; }

    /** the glue the player looks at */
    @Nullable
    private static EntityGlue looked(EntityPlayer p) {
        Vec3d a = p.getPositionEyes(1), b = a.add(p.getLook(1).scale(6));
        EntityGlue best = null;
        double near = Double.MAX_VALUE;
        for (EntityGlue g : EntityGlue.all(p.world)) {
            RayTraceResult r = g.isDead || g.area().contains(a) ? null : g.area().calculateIntercept(a, b);
            if (r != null && r.hitVec.squareDistanceTo(a) < near) { near = r.hitVec.squareDistanceTo(a); best = g; }
        }
        return best;
    }

    @SubscribeEvent
    public static void click(MouseEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!e.isButtonstate() || mc.currentScreen != null || !holds(mc.player)) return;
        int key = e.getButton() - 100;
        if (key == mc.gameSettings.keyBindAttack.getKeyCode()) {
            if (first != null) { first = null; e.setCanceled(true); return; }
            EntityGlue g = looked(mc.player);
            if (g != null) { ItemSuperGlue.remove(g); mc.player.swingArm(net.minecraft.util.EnumHand.MAIN_HAND); e.setCanceled(true); }
            return;
        }
        if (key != mc.gameSettings.keyBindUseItem.getKeyCode()) return;
        if (mc.player.isSneaking() && first != null) { first = null; say(mc, "abort"); e.setCanceled(true); return; }
        BlockPos p = aimed();
        // a chassis takes the glue itself
        if (p == null || first == null && mc.world.getBlockState(p).getBlock() instanceof com.electrifiedded.create.contraption.BlockChassis) return;
        e.setCanceled(true);
        mc.player.swingArm(net.minecraft.util.EnumHand.MAIN_HAND);
        if (first == null) { first = p; say(mc, "first_pos"); return; }
        if (!ItemSuperGlue.fits(mc.world, first, p)) { say(mc, "cannot_reach"); return; }
        ItemSuperGlue.glue(first, p);
        first = null;
        say(mc, "success");
    }
    private static void say(Minecraft mc, String key) { mc.player.sendStatusMessage(new TextComponentTranslation("create.super_glue." + key), true); }

    @SubscribeEvent
    public static void draw(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!holds(mc.player)) { first = null; return; }
        double x = mc.getRenderManager().viewerPosX, y = mc.getRenderManager().viewerPosY, z = mc.getRenderManager().viewerPosZ;
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.glLineWidth(3);
        EntityGlue at = first == null ? looked(mc.player) : null;
        for (EntityGlue g : EntityGlue.all(mc.world))
            if (!g.isDead && g.area().getCenter().squareDistanceTo(mc.player.getPositionVector()) < 48 * 48) { float a = g == at ? 1 : .5f; RenderGlobal.drawSelectionBoundingBox(g.area().grow(.01).offset(-x, -y, -z), .3f, .67f, .42f, a); }
        BlockPos p = aimed();
        if (first != null) {
            BlockPos to = p == null ? first : p;
            boolean ok = to.equals(first) || ItemSuperGlue.fits(mc.world, first, to);
            RenderGlobal.drawSelectionBoundingBox(new AxisAlignedBB(first).union(new AxisAlignedBB(to)).grow(.02).offset(-x, -y, -z), ok ? .3f : .77f, ok ? .77f : .33f, ok ? .47f : .28f, 1);
        }
        GlStateManager.glLineWidth(1);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }
}
