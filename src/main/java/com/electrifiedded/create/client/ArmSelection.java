/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.arm.ArmPoint;
import com.electrifiedded.create.arm.BlockArm;
import com.electrifiedded.create.arm.TileArm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The places chosen for the arm in the hand; those of a placed one while a wrench points at it. */
public final class ArmSelection {
    static final ArmSelection IT = new ArmSelection();
    private final List<ArmPoint> list = new ArrayList<>();
    private World world;

    private static void say(TextFormatting c, String key, Object... a) { Minecraft.getMinecraft().player.sendStatusMessage(new TextComponentTranslation("create.mechanical_arm." + key, a).setStyle(new net.minecraft.util.text.Style().setColor(c)), true); }
    void choose(BlockPos p) {
        World w = Minecraft.getMinecraft().world;
        ArmPoint q = null;
        for (ArmPoint o : list) if (o.pos.equals(p)) q = o;
        ArmPoint.Kind k = ArmPoint.kindOf(w, p);
        // the first click takes from it, the next one lays down there
        if (q == null) list.add(q = new ArmPoint(p.toImmutable(), k != null && !only(k)));
        else q.take = !q.take && !only(k);
        say(q.take ? TextFormatting.AQUA : TextFormatting.GOLD, q.take ? "extract_from" : "deposit_to", w.getBlockState(p).getBlock().getLocalizedName());
    }
    private static boolean only(ArmPoint.Kind k) { return k == ArmPoint.Kind.BURNER || k == ArmPoint.Kind.CRUSHER || k == ArmPoint.Kind.FUNNEL; }
    void forget(BlockPos p) { list.removeIf(o -> o.pos.equals(p)); }
    void placed(BlockPos arm) {
        if (list.isEmpty()) return;
        int all = list.size();
        list.removeIf(o -> !TileArm.inRange(arm, o.pos));
        if (list.size() < all) say(TextFormatting.RED, "points_outside_range", all - list.size());
        else { int in = 0; for (ArmPoint o : list) if (o.take) in++; say(TextFormatting.WHITE, "summary", in, list.size() - in); }
        TileArm t = BlockArm.at(Minecraft.getMinecraft().world, arm);
        if (t != null) TileMessages.send(t, TileArm.pack(arm, list));
        list.clear();
    }

    private static boolean isArm(ItemStack s) { return s.getItem() == Item.getItemFromBlock(AllContent.MECHANICAL_ARM); }
    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || list.isEmpty()) return;
        if (mc.world != world || mc.player == null || !isArm(mc.player.getHeldItemMainhand())) list.clear();
        else list.removeIf(o -> mc.world.isBlockLoaded(o.pos) && ArmPoint.kindOf(mc.world, o.pos) == null);
    }
    private List<ArmPoint> shown(Minecraft mc) {
        world = mc.world;
        ItemStack s = mc.player.getHeldItemMainhand();
        if (isArm(s)) return list;
        RayTraceResult r = mc.objectMouseOver;
        TileArm t = s.getItem() instanceof WrenchItem && r != null && r.typeOfHit == RayTraceResult.Type.BLOCK ? BlockArm.at(mc.world, r.getBlockPos()) : null;
        return t == null ? Collections.emptyList() : t.all();
    }
    @SubscribeEvent
    public void draw(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) return;
        List<ArmPoint> l = shown(mc);
        if (l.isEmpty()) return;
        Entity v = mc.getRenderViewEntity();
        float f = e.getPartialTicks();
        double x = v.lastTickPosX + (v.posX - v.lastTickPosX) * f, y = v.lastTickPosY + (v.posY - v.lastTickPosY) * f, z = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * f;
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.glLineWidth(4);
        for (ArmPoint p : l) {
            AxisAlignedBB b = mc.world.getBlockState(p.pos).getSelectedBoundingBox(mc.world, p.pos).grow(.01).offset(-x, -y, -z);
            if (p.take) RenderGlobal.drawSelectionBoundingBox(b, .5f, .8f, .88f, 1); else RenderGlobal.drawSelectionBoundingBox(b, .87f, .76f, .4f, 1);
        }
        GlStateManager.glLineWidth(1);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }
}
