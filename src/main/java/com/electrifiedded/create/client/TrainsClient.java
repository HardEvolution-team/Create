/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.gui.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import com.electrifiedded.create.equipment.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.contraption.client.*;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.trains.*;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.*;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;

/** Rails under the cursor, driving, and what is heard of trains. */
public final class TrainsClient {
    private TrainsClient() {}
    private static Minecraft mc() { return Minecraft.getMinecraft(); }
    static void install() {
        TrainRenderers.install();
        CreateNet.onClient("drive", (p, t) -> { Entity e = t.hasKey("E") ? p.world.getEntityByID(t.getInteger("E")) : null; if (e instanceof EntityCarriage) start((EntityCarriage) e, BlockPos.fromLong(t.getLong("P")), t.getString("Name")); else stop(false); });
        CreateNet.onClient("train_hud", (p, t) -> { speed = t.getDouble("Speed"); throttle = t.getDouble("Throttle"); });
        CreateNet.onClient("train_prompt", (p, t) -> { ITextComponent c = ITextComponent.Serializer.jsonToComponent(t.getString("Text")); prompt = c == null || c.getUnformattedText().isEmpty() ? null : c.getFormattedText(); shadow = t.getBoolean("Shadow"); promptFor = 30; });
        CreateNet.onClient("relocate", (p, t) -> { if (moving != null && BlockPos.fromLong(t.getLong("Pos")).equals(asked)) fits = t.getBoolean("Ok"); });
        CreateNet.onClient("station_names", (p, t) -> { TrainScreens.NAMES.clear(); for (NBTBase b : t.getTagList("Names", 8)) TrainScreens.NAMES.add(((NBTTagString) b).getString()); });
        CreateNet.onClient("honk", (p, t) -> { Entity e = p.world.getEntityByID(t.getInteger("E")); if (e instanceof EntityCarriage) honk((EntityCarriage) e, t.getBoolean("On"), t.getBoolean("Low"), t.getFloat("Pitch")); });
        ModernOverlays.custom((mc, p, w, h) -> hud(mc, p, w, h));
        ModernOverlays.custom((mc, p, w, h) -> cost(mc, p, w, h));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(TrainsClient.class);
    }

    // ---- driving ----

    @Nullable static EntityCarriage car;
    @Nullable static BlockPos desk;
    private static int keys, keep, honkIn, promptFor, throttleIn;
    private static double speed, throttle = 1;
    @Nullable private static Double edited;
    private static boolean honked, shadow;
    @Nullable private static String prompt;
    private static float shown, shownBefore, gas = 1, gasBefore = 1, wide, wideBefore, equip, equipBefore, push, pushBefore, steer, steerBefore;
    static float equip(float f) { return equipBefore + (equip - equipBefore) * f; }
    static float push(float f) { return pushBefore + (push - pushBefore) * f; }
    static float steer(float f) { return steerBefore + (steer - steerBefore) * f; }
    private static KeyBinding[] keyList() { GameSettings g = mc().gameSettings; return new KeyBinding[]{g.keyBindForward, g.keyBindBack, g.keyBindLeft, g.keyBindRight, g.keyBindJump, g.keyBindSneak}; }

    private static void start(EntityCarriage e, BlockPos p, String name) {
        car = e;
        desk = p;
        keys = keep = 0;
        edited = null;
        mc().player.sendStatusMessage(new TextComponentTranslation("create.contraption.controls.start_controlling", name), true);
    }
    private static void stop(boolean tell) {
        if (car == null) return;
        car = null;
        desk = null;
        for (KeyBinding k : keyList()) KeyBinding.setKeyBindState(k.getKeyCode(), GuiToolbelt.down(k.getKeyCode()));
        if (tell) { NBTTagCompound t = new NBTTagCompound(); t.setBoolean("Stop", true); CreateNet.toServer("drive", t); }
        if (honked) honk(false);
        if (mc().player != null) mc().player.sendStatusMessage(new TextComponentTranslation("create.contraption.controls.stop_controlling"), true);
    }
    private static void honk(boolean on) { NBTTagCompound t = new NBTTagCompound(); t.setBoolean("On", on); CreateNet.toServer("honk", t); honked = on; }
    private static float to(float a, double b, float f) { return (float) (a + (b - a) * f); }

    private static void drive() {
        shownBefore = shown; gasBefore = gas; wideBefore = wide; equipBefore = equip; pushBefore = push; steerBefore = steer;
        if (promptFor > 0) promptFor--; else prompt = null;
        wide = to(wide, prompt == null ? 0 : mc().fontRenderer.getStringWidth(prompt) + 17, .5f);
        equip = to(equip, car == null ? 0 : 1, .2f);
        push = to(push, car == null ? 0 : (keys & 1) != 0 || (keys & 2) != 0 ? 1 : speed > .05 ? .5 : 0, .2f);
        steer = to(steer, car == null ? 0 : (keys >> 2 & 1) - (keys >> 3 & 1), .2f);
        if (car == null) return;
        if (car.isDead || car.world != mc().world || mc().currentScreen instanceof GuiIngameMenu) { stop(true); return; }
        int now = 0;
        KeyBinding[] l = keyList();
        if (mc().currentScreen == null) for (int i = 0; i < l.length; i++) if (GuiToolbelt.down(l[i].getKeyCode())) now |= 1 << i;
        if (now != keys || keep-- <= 0) { NBTTagCompound t = new NBTTagCompound(); t.setInteger("Keys", now); CreateNet.toServer("drive", t); keep = 5; }
        keys = now;
        for (KeyBinding k : l) KeyBinding.setKeyBindState(k.getKeyCode(), false);
        double v = MathHelper.clamp(speed / CreateConfig.manualSpeed + .05, 0, 1);
        shown = to(shown, (int) (v * 18) / 18., .5f);
        gas = to(gas, edited != null ? edited : throttle, .75f);
        boolean horn = mc().currentScreen == null && GuiToolbelt.down(mc().gameSettings.keyBindSprint.getKeyCode());
        if (honkIn > 0) honkIn--;
        if (horn && honkIn == 0) { honk(true); honkIn = 5; }
        if (!horn && honked) { honk(false); honkIn = 0; }
        if (edited == null) return;
        if (Math.abs(edited - throttle) < 1e-4) { edited = null; return; }
        if (throttleIn-- <= 0) { NBTTagCompound t = new NBTTagCompound(); t.setDouble("Value", edited); CreateNet.toServer("throttle", t); throttleIn = 5; }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void still(InputUpdateEvent e) {
        if (car == null) return;
        MovementInput m = e.getMovementInput();
        m.moveForward = m.moveStrafe = 0;
        m.forwardKeyDown = m.backKeyDown = m.leftKeyDown = m.rightKeyDown = m.jump = m.sneak = false;
    }

    private static final ResourceLocation WIDGETS = new ResourceLocation("create:textures/gui/widgets.png"), ARROW = new ResourceLocation("create:textures/gui/placement_indicator.png");
    private static void blit(double x, double y, double u, double v, double w, double h) {
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX);
        b.pos(x, y + h, 0).tex(u / 256, (v + h) / 256).endVertex();
        b.pos(x + w, y + h, 0).tex((u + w) / 256, (v + h) / 256).endVertex();
        b.pos(x + w, y, 0).tex((u + w) / 256, v / 256).endVertex();
        b.pos(x, y, 0).tex(u / 256, v / 256).endVertex();
        Tessellator.getInstance().draw();
    }
    private static void hud(Minecraft mc, EntityPlayer p, int sw, int sh) {
        if (car == null || car.contraption == null || mc.gameSettings.hideGUI || p.isSpectator()) return;
        float f = mc.getRenderPartialTicks();
        GlStateManager.pushMatrix();
        GlStateManager.translate(sw / 2 - 91, sh - 29, 0);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableBlend();
        mc.getTextureManager().bindTexture(WIDGETS);
        blit(-2, 1, 0, 200, 186, 7);
        blit(0, 0, 0, 190, 182, 5);
        blit(0, 0, 0, 185, (int) (182 * (shownBefore + (shown - shownBefore) * f)), 5);
        int size = (int) (wideBefore + (wide - wideBefore) * f);
        if (size > 1) {
            double x = 91 - size / 2.;
            blit(x - 3, -27, 8, 209, 3, 16);
            blit(x + size, -27, 11, 209, 3, 16);
            blit(x, -27, 128 - size / 2., 230, size, 16);
            if (prompt != null && mc.fontRenderer.getStringWidth(prompt) < size - 10) {
                mc.fontRenderer.drawString(prompt, 91 - mc.fontRenderer.getStringWidth(prompt) / 2f, -23, 0x544D45, shadow);
                GlStateManager.color(1, 1, 1, 1);
                mc.getTextureManager().bindTexture(WIDGETS);
            }
        }
        blit(77, -20, 77, 165, 28, 20);
        int w = (int) (182 * (1 - (gasBefore + (gas - gasBefore) * f)));
        blit(182 - w, 0, 182 - w, 195, w, 5);
        blit(Math.max(1, 182 - w) - 3, -2, 0, 209, 6, 9);
        MovedBlock b = car.contraption.blocks.get(desk);
        boolean back = (keys & 2) != 0, turned = b != null && b.state.getBlock() == AllTrains.CONTROLS && b.state.getValue(ModernProps.FACING4) != car.body().along;
        // where the desk leads, seen from the player
        Vec3d d = new Vec3d(b == null ? car.body().along.getDirectionVec() : b.state.getValue(ModernProps.FACING4).getOpposite().getDirectionVec());
        d = car.rot(1).turn(d).scale(back ? -1 : 1);
        if (b != null && turned == (b.state.getValue(ModernProps.FACING4) == car.body().along)) d = d.scale(-1);
        float diff = MathHelper.wrapDegrees((float) Math.toDegrees(MathHelper.atan2(-d.x, d.z)) - p.rotationYaw);
        if (Math.abs(diff) < 60) diff = 0;
        int more = ((keys & 4) != 0 ? -45 : 0) + ((keys & 8) != 0 ? 45 : 0);
        float a = 22.5f * Math.round((diff + (back ? -more : more)) / 22.5f);
        GlStateManager.translate(91, -9, 0);
        GlStateManager.scale(.925f, .925f, 1);
        arrow(mc, a);
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }
    /** one of the 16 pictures of an arrow; 0 = up */
    private static void arrow(Minecraft mc, float deg) {
        mc.getTextureManager().bindTexture(ARROW);
        double v = Math.floorMod(Math.round(deg / 22.5f), 16) / 16.;
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX);
        double r = 8;
        b.pos(-r, r, 0).tex(0, v + 1 / 16.).endVertex();
        b.pos(r, r, 0).tex(1, v + 1 / 16.).endVertex();
        b.pos(r, -r, 0).tex(1, v).endVertex();
        b.pos(-r, -r, 0).tex(0, v).endVertex();
        Tessellator.getInstance().draw();
    }

    // ---- bends under the cursor ----

    static final class Hit { BlockTrack.Tile tile; Curve curve; int segment; Vec3d at, ahead, side, up; }
    @Nullable static Hit hit;
    private static List<BlockTrack.Tile> bends = Collections.emptyList();
    private static int breaking;
    private static boolean mayBreak;
    private static final AxisAlignedBB PIECE = new AxisAlignedBB(-22 / 16., -2 / 16., -.5, 22 / 16., 2 / 16., .5);

    private static void pick(float f) {
        hit = null;
        Entity v = mc().getRenderViewEntity();
        if (v != mc().player || bends.isEmpty()) return;
        Vec3d from = v.getPositionEyes(f);
        double range = mc().playerController.getBlockReachDistance(), most = range * range;
        RayTraceResult r = mc().objectMouseOver;
        if (r != null && r.typeOfHit != RayTraceResult.Type.MISS) most = Math.min(most, r.hitVec.squareDistanceTo(from));
        Vec3d to = from.add(v.getLook(f).scale(Math.min(range, Math.sqrt(most) + 1)));
        for (BlockTrack.Tile t : bends) {
            if (t.isInvalid()) continue;
            for (Curve c : t.curves.values()) {
                if (!c.primary || !c.bounds().contains(from) && c.bounds().calculateIntercept(from, to) == null) continue;
                int n = (int) (c.length() * 2);
                double mid = 1e9;
                double nearest = most;
                Hit here = null;
                for (int i = 0; i < n - 1; i++) {
                    double t1 = (i + 1.) / n;
                    Vec3d a = c.at(i / (double) n), b = c.at((i + 2.) / n), at = a.add(b).scale(.5), dir = b.subtract(a).normalize(), side = c.side(t1), up = dir.crossProduct(side).normalize();
                    Vec3d lf = local(from.subtract(at), side, up, dir), lt = local(to.subtract(at), side, up, dir);
                    RayTraceResult q = PIECE.calculateIntercept(lf, lt);
                    if (q == null) continue;
                    double d = q.hitVec.squareDistanceTo(lf), m = q.hitVec.squareDistanceTo(0, .25, 0);
                    if (d > most || m > mid) continue;
                    mid = m;
                    nearest = d;
                    here = new Hit();
                    here.tile = t; here.curve = c; here.segment = i; here.at = at; here.ahead = dir; here.side = side; here.up = up;
                }
                if (here != null) { hit = here; most = nearest; }
            }
        }
    }
    private static Vec3d local(Vec3d v, Vec3d x, Vec3d y, Vec3d z) { return new Vec3d(v.dotProduct(x), v.dotProduct(y), v.dotProduct(z)); }
    /** a box that is not along the axes */
    private static void slanted(Vec3d at, Vec3d x, Vec3d y, Vec3d z, AxisAlignedBB b, int color) {
        Vec3d[] c = new Vec3d[8];
        for (int i = 0; i < 8; i++) c[i] = at.add(x.scale((i & 1) == 0 ? b.minX : b.maxX)).add(y.scale((i & 2) == 0 ? b.minY : b.maxY)).add(z.scale((i & 4) == 0 ? b.minZ : b.maxZ));
        for (int i = 0; i < 8; i++) for (int k = 1; k < 8; k <<= 1) if ((i & k) == 0) WorldLines.line(c[i], c[i | k], color, 2);
    }
    @SubscribeEvent
    public static void outline(DrawBlockHighlightEvent e) {
        RayTraceResult r = e.getTarget();
        if (r == null || r.typeOfHit != RayTraceResult.Type.BLOCK || e.getSubID() != 0) return;
        if (hit != null) { e.setCanceled(true); return; }
        IBlockState s = e.getPlayer().world.getBlockState(r.getBlockPos());
        if (!BlockTrack.is(s)) return;
        RailShape q = s.getValue(BlockTrack.SHAPE);
        Vec3d z = q.axes.get(0).normalize();
        if (q.junction() || Math.abs(z.x) + Math.abs(z.y) + Math.abs(z.z) < 1.01) return;
        e.setCanceled(true);
        Vec3d y = q.normal, x = y.crossProduct(z);
        WorldLines.begin(e.getPartialTicks());
        double l = q.slope() ? Math.sqrt(2) / 2 : Math.sqrt(2) / 2;
        slanted(com.electrifiedded.archaiclib.modern.rail.IRail.middle(r.getBlockPos(), q), x, y, z, new AxisAlignedBB(-22 / 16., 0, -l, 22 / 16., .25, l), 0);
        WorldLines.end();
    }

    // ---- laying rails ----

    @Nullable private static TrackPlacement plan;
    private static float good;
    private static boolean sentWide;
    private static ItemStack held() { EntityPlayer p = mc().player; ItemStack s = p.getHeldItemMainhand(); return s.getItem() instanceof BlockTrack.ItemTrack ? s : p.getHeldItemOffhand(); }
    private static void plan() {
        plan = null;
        ItemStack s = held();
        RayTraceResult r = mc().objectMouseOver;
        boolean on = s.getItem() instanceof BlockTrack.ItemTrack, big = on && GuiToolbelt.down(mc().gameSettings.keyBindSprint.getKeyCode());
        if (big != sentWide) { sentWide = big; NBTTagCompound t = new NBTTagCompound(); t.setBoolean("On", big); CreateNet.toServer("track_wide", t); }
        if (!on || !BlockTrack.ItemTrack.started(s) || r == null || r.typeOfHit != RayTraceResult.Type.BLOCK) return;
        EntityPlayer p = mc().player;
        BlockPos at = r.getBlockPos();
        IBlockState b = p.world.getBlockState(at);
        if (!BlockTrack.is(b)) {
            if (!b.getBlock().isReplaceable(p.world, at)) at = at.offset(r.sideHit);
            b = BlockTrack.PLAIN.getStateForPlacement(p.world, at, r.sideHit, 0, 0, 0, 0, p);
        }
        plan = TrackPlacement.connect(p.world, p, at, b, s, false, big);
        good = to(good, plan.valid ? 1 : 0, .25f);
        TextComponentTranslation m = new TextComponentTranslation("create.track." + (plan.valid ? !big && plan.curve != null && p.ticksExisted % 100 > 60 ? "hold_for_smooth_curve" : "valid_connection" : plan.message == null ? "second_point" : plan.message), mc().gameSettings.keyBindSprint.getDisplayName());
        m.getStyle().setColor(plan.valid ? TextFormatting.GREEN : plan.message == null || plan.message.equals("second_point") ? TextFormatting.WHITE : TextFormatting.RED);
        p.sendStatusMessage(m, true);
    }
    /** the rails and stones that the plan needs; how many only while there are too few */
    private static void cost(Minecraft mc, EntityPlayer p, int w, int h) {
        TrackPlacement i = plan;
        if (i == null || p.isCreative() || mc.gameSettings.hideGUI || mc.currentScreen != null || !i.valid && i.enoughTracks && i.enoughPaving) return;
        List<ItemStack> l = new ArrayList<>();
        for (int n = i.tracks; n > 0; n -= 64) l.add(new ItemStack(BlockTrack.PLAIN, Math.min(64, n)));
        int rails = l.size();
        for (int n = i.paving; n > 0; n -= 64) l.add(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(p.getHeldItemOffhand(), Math.min(64, n)));
        int x = (w - 21 * l.size()) / 2, y = h - 100;
        GlStateManager.pushMatrix();
        for (int k = 0; k < l.size(); k++, x += 21) {
            boolean ok = k < rails ? i.enoughTracks : i.enoughPaving;
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableBlend();
            mc.getTextureManager().bindTexture(WIDGETS);
            blit(x, y, 0, ok ? 46 : 68, 22, 22);
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(l.get(k), x + 3, y + 3);
            mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, l.get(k), x + 3, y + 3, ok ? "" : TextFormatting.GOLD.toString() + l.get(k).getCount());
            RenderHelper.disableStandardItemLighting();
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }
    private static int blend(int a, int b, float f) { int r = 0; for (int i = 0; i < 24; i += 8) r |= Math.round((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * f) << i; return r; }
    private static void preview() {
        TrackPlacement i = plan;
        if (i == null || i.end1 == null || i.end2 == null || i.axis1 == null || i.axis2 == null) return;
        int c = blend(0xEA5C2B, 0x95CD41, good);
        Vec3d up = new Vec3d(0, .25, 0);
        for (int k = 0; k < 2; k++) {
            Vec3d e = (k == 0 ? i.end1 : i.end2).add(up), axis = k == 0 ? i.axis1 : i.axis2, a = axis.normalize(), n = (k == 0 ? i.normal1 : i.normal2).crossProduct(a).scale(15 / 16.);
            int l = !i.valid ? 0 : k == 0 ? i.long1 - (i.curve == null && i.long1 > 0 ? 2 : 0) : i.long2;
            Vec3d back = a.scale(-.125), on = axis.scale(l);
            for (int q = 1; q > -2; q -= 2) WorldLines.line(e.add(n.scale(q)).add(back), e.add(n.scale(q)).add(on), c, 5);
        }
        if (i.curve == null) return;
        Vec3d p1 = null, p2 = null;
        for (int k = 0, n = i.curve.segments(); k <= n; k++) {
            double t = k / (double) n;
            Vec3d v = i.curve.at(t).add(up), s = i.curve.side(t).scale(15 / 16.), a = v.add(s), b = v.subtract(s);
            if (p1 != null) {
                double f = good * 7 / 8 + 1 / 8.;
                Vec3d m1 = p1.add(a).scale(.5), m2 = p2.add(b).scale(.5);
                WorldLines.line(RailMath.lerp(f, m1, p1), RailMath.lerp(f, m1, a), c, 2 + good * 2);
                WorldLines.line(RailMath.lerp(f, m2, p2), RailMath.lerp(f, m2, b), c, 2 + good * 2);
            }
            p1 = a; p2 = b;
        }
    }

    // ---- moving a train ----

    @Nullable private static EntityCarriage moving;
    private static Vec3d movedFrom;
    @Nullable private static BlockPos asked;
    @Nullable private static NBTTagCompound lastAsk;
    @Nullable private static Boolean fits;
    private static void tell(String k, @Nullable TextFormatting c, Object... a) { TextComponentTranslation t = new TextComponentTranslation("create.train." + k, a); if (c != null) t.getStyle().setColor(c); mc().player.sendStatusMessage(t, true); }
    @Nullable
    private static NBTTagCompound where() {
        NBTTagCompound t = new NBTTagCompound();
        Vec3d look = mc().player.getLookVec();
        RayTraceResult r = mc().objectMouseOver;
        if (hit != null) {
            t.setLong("Pos", hit.tile.getPos().toLong());
            t.setLong("Curve", hit.curve.target().toLong());
            t.setInteger("Segment", hit.segment);
            t.setBoolean("Front", look.dotProduct(hit.ahead) < 0);
        } else {
            if (r == null || r.typeOfHit != RayTraceResult.Type.BLOCK) return null;
            IBlockState s = mc().world.getBlockState(r.getBlockPos());
            if (!BlockTrack.is(s)) return null;
            t.setLong("Pos", r.getBlockPos().toLong());
            t.setBoolean("Front", s.getValue(BlockTrack.SHAPE).nearest(look)[1].x > 0);
        }
        return t;
    }
    private static NBTTagCompound of(NBTTagCompound t, boolean test) { t = t.copy(); t.setUniqueId("Train", moving.trainId()); t.setInteger("E", moving.getEntityId()); t.setBoolean("Test", test); return t; }
    private static void moving() {
        if (moving == null) return;
        EntityPlayer p = mc().player;
        if (moving.isDead) { moving = null; return; }
        if (Math.abs(moving.posX - moving.prevPosX) + Math.abs(moving.posZ - moving.prevPosZ) > 1 / 32.) { tell("cannot_relocate_moving", TextFormatting.RED); moving = null; return; }
        if (!(p.getHeldItemMainhand().getItem() instanceof WrenchItem)) { tell("relocate.abort", TextFormatting.RED); moving = null; return; }
        if (p.getPositionVector().distanceTo(movedFrom) > 28) { tell("relocate.too_far", TextFormatting.RED); return; }
        NBTTagCompound t = where();
        if (t == null) { fits = null; lastAsk = null; tell("relocate", null, moving.title); return; }
        if (!t.equals(lastAsk) || p.ticksExisted % 20 == 0) { if (!t.equals(lastAsk)) fits = null; lastAsk = t; asked = BlockPos.fromLong(t.getLong("Pos")); CreateNet.toServer("relocate", of(t, true)); }
        if (fits != null) tell(fits ? "relocate.valid" : "relocate.invalid", fits ? TextFormatting.GREEN : TextFormatting.RED);
    }

    // ---- events ----

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void click(MouseEvent e) {
        EntityPlayer p = mc().player;
        if (p == null || mc().currentScreen != null) return;
        if (e.getDwheel() != 0 && car != null) {
            edited = MathHelper.clamp((edited == null ? throttle : edited) + Math.signum(e.getDwheel()) / 18., 1 / 18., 1);
            e.setCanceled(true);
            return;
        }
        if (e.getButton() < 0 || !e.isButtonstate()) return;
        boolean use = e.getButton() == mc().gameSettings.keyBindUseItem.getKeyCode() + 100, attack = e.getButton() == mc().gameSettings.keyBindAttack.getKeyCode() + 100;
        if (moving != null && (use || attack) && !p.isRiding()) {
            e.setCanceled(true);
            if (p.isSneaking() || p.getPositionVector().distanceTo(movedFrom) > 28) { tell("relocate.abort", TextFormatting.RED); moving = null; return; }
            NBTTagCompound t = where();
            if (t != null && Boolean.TRUE.equals(fits)) { CreateNet.toServer("relocate", of(t, false)); moving = null; }
            return;
        }
        ItemStack s = p.getHeldItemMainhand();
        if (hit != null && use) {
            if (s.getItem() instanceof ItemRailTarget) { CreateNet.toServer("rail_choose", where()); p.swingArm(EnumHand.MAIN_HAND); e.setCanceled(true); }
            else if (s.getItem() instanceof WrenchItem && p.isSneaking()) { cut(); e.setCanceled(true); }
            else if (held().getItem() instanceof BlockTrack.ItemTrack) { TextComponentTranslation t = new TextComponentTranslation("create.track.turn_start"); t.getStyle().setColor(TextFormatting.RED); p.sendStatusMessage(t, true); e.setCanceled(true); }
            return;
        }
        if (hit != null && attack) { mayBreak = true; breaking = 0; e.setCanceled(true); return; }
        if (use && s.getItem() instanceof WrenchItem && !p.isSneaking() && !p.isRiding()) {
            ContraptionClient.Target t = ContraptionClient.target();
            if (t == null || !(t.entity instanceof EntityCarriage)) return;
            moving = (EntityCarriage) t.entity;
            movedFrom = p.getPositionVector();
            lastAsk = null;
            fits = null;
            e.setCanceled(true);
        }
    }
    private static void cut() {
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("Pos", hit.tile.getPos().toLong());
        t.setLong("Curve", hit.curve.target().toLong());
        CreateNet.toServer("curve_break", t);
        mc().player.swingArm(EnumHand.MAIN_HAND);
    }
    private static void hack() {
        if (!mayBreak) return;
        if (hit == null || !org.lwjgl.input.Mouse.isButtonDown(mc().gameSettings.keyBindAttack.getKeyCode() + 100) || mc().currentScreen != null) { mayBreak = false; return; }
        EntityPlayer p = mc().player;
        BlockPos at = new BlockPos(hit.at);
        breaking++;
        p.swingArm(EnumHand.MAIN_HAND);
        float speed = BlockTrack.PLAIN.getDefaultState().getPlayerRelativeBlockHardness(p, p.world, at);
        if (breaking % 4 == 0) p.world.playSound(at.getX(), at.getY(), at.getZ(), SoundEvents.BLOCK_METAL_HIT, SoundCategory.BLOCKS, .5f, .7f, false);
        for (int i = 0; i < 3; i++) p.world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, hit.at.x + (p.world.rand.nextDouble() - .5) * 2, hit.at.y + .3, hit.at.z + p.world.rand.nextDouble() - .5, 0, 0, 0, Block.getStateId(BlockTrack.PLAIN.getDefaultState()));
        if (!p.isCreative() && breaking * speed < 1) return;
        cut();
        mayBreak = false;
    }
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc().player == null || mc().world == null) { car = null; desk = null; moving = null; hit = null; plan = null; bends = Collections.emptyList(); EntityCarriage.SEEN.clear(); TrainRenderers.sweep(null); return; }
        if (mc().player.ticksExisted % 10 == 0) {
            List<BlockTrack.Tile> l = new ArrayList<>();
            for (TileEntity t : mc().world.loadedTileEntityList) if (t instanceof BlockTrack.Tile && !((BlockTrack.Tile) t).curves.isEmpty()) l.add((BlockTrack.Tile) t);
            bends = l;
            EntityCarriage.SEEN.values().removeIf(c -> c.isDead || c.world != mc().world);
            if (mc().player.ticksExisted % 40 == 0) TrainRenderers.sweep(mc().world);
        }
        pick(1);
        drive();
        plan();
        moving();
        hack();
    }
    @SubscribeEvent
    public static void draw(RenderWorldLastEvent e) {
        EntityPlayer p = mc().player;
        if (p == null || mc().gameSettings.hideGUI) return;
        float f = e.getPartialTicks();
        pick(f);
        ItemStack s = p.getHeldItemMainhand();
        NBTTagCompound t = s.getItem() instanceof ItemRailTarget ? ItemRailTarget.chosen(s) : null;
        if (s.getItem() instanceof ItemRailTarget && t == null) t = where();
        if (t != null) {
            BlockPos r = BlockPos.fromLong(t.getLong("Pos"));
            RenderManager m = mc().getRenderManager();
            int l = p.world.getCombinedLight(r, 0);
            mc().entityRenderer.enableLightmap();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, l & 0xffff, l >> 16);
            mc().getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
            RenderHelper.enableStandardItemLighting();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.pushMatrix();
            GlStateManager.translate(r.getX() - m.viewerPosX, r.getY() - m.viewerPosY, r.getZ() - m.viewerPosZ);
            TrainRenderers.mark(TrainRenderers.markOf(s), p.world, r, t.getBoolean("Front"), t.hasKey("Curve") ? BlockPos.fromLong(t.getLong("Curve")) : null, t.getInteger("Segment"), 1 + 1 / 16f);
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
            mc().entityRenderer.disableLightmap();
        }
        if (hit == null && plan == null && (moving == null || lastAsk == null)) return;
        WorldLines.begin(f);
        if (hit != null) slanted(hit.at.add(0, .125, 0), hit.side, hit.up, hit.ahead, PIECE, held().getItem() instanceof BlockTrack.ItemTrack ? 0xEA5C2B : 0);
        preview();
        if (moving != null && lastAsk != null && fits != null && hit == null) WorldLines.box(new AxisAlignedBB(asked).grow(.1), fits ? 0x95CD41 : 0xEA5C2B, 4);
        WorldLines.end();
    }

    // ---- sounds and sparks ----

    private static final class Loop extends net.minecraft.client.audio.MovingSound {
        Loop(SoundEvent s) { super(s, SoundCategory.NEUTRAL); repeat = true; repeatDelay = 0; volume = .0001f; }
        void at(Vec3d v, float volume, float pitch) { xPosF = (float) v.x; yPosF = (float) v.y; zPosF = (float) v.z; this.volume = Math.max(volume, .0001f); this.pitch = pitch; }
        void end() { donePlaying = true; }
        @Override public void update() {}
    }
    private static final class Noise {
        @Nullable Loop wheels, near, seated, horn;
        float speed, brakes, last, steam, seat;
        boolean arrived = true;
        int hiss, tick, horns;
        void stop() { for (Loop l : new Loop[]{wheels, near, seated, horn}) if (l != null) l.end(); wheels = near = seated = horn = null; }
    }
    private static Loop play(Loop l, SoundEvent s) {
        if (l != null && mc().getSoundHandler().isSoundPlaying(l)) return l;
        Loop n = new Loop(s);
        mc().getSoundHandler().playSound(n);
        return n;
    }
    static void carriage(EntityCarriage e, double way) {
        EntityPlayer p = mc().player;
        if (p == null || e.contraption == null) return;
        Noise n = (Noise) e.sounds;
        if (n == null) e.sounds = n = new Noise();
        Vec3d a = TrainRenderers.under(e, 0, 1), b = TrainRenderers.under(e, e.body().spacing() > 0 ? 1 : 0, 1), ear = p.getPositionEyes(1);
        Vec3d near = a.squareDistanceTo(ear) < b.squareDistanceTo(ear) ? a : b;
        double far = near.distanceTo(ear);
        float len = (float) Math.abs(way);
        if (far > 96) { n.stop(); return; }
        n.tick++;
        n.speed = to(n.speed, len, .05f);
        n.seat = to(n.seat, p.getLowestRidingEntity() instanceof EntityCarriage ? 1 : 0, .1f);
        float close = (float) MathHelper.clamp(1 - (far - 3) / 64, 0, 1), volume = Math.min(n.speed, close);
        if (len > .01f) n.arrived = false;
        n.steam = Math.min(10, n.steam + Math.min(.5f, len / 10));
        if (n.speed > .002f && close > 0) {
            float pitch = MathHelper.clamp(n.speed * 2 + .25f, .75f, 1.95f) - e.getEntityId() * 10 % 13 / 36f;
            n.wheels = play(n.wheels, TrainSounds.TRAIN);
            n.near = play(n.near, TrainSounds.CHUGGA);
            n.seated = play(n.seated, TrainSounds.STEAM);
            float v = Math.min(volume, close / 8), w = Math.min(v, Math.max((n.speed - .25f) / 4 + .01f, 0));
            n.wheels.at(near, (1 - n.seat * .65f) * v / 2, pitch * 1.5f);
            n.near.at(near, w * (1 - n.seat) * 1.5f, 1);
            n.seated.at(near, w * n.seat, 1);
        } else if (n.wheels != null) { Loop h = n.horn; n.horn = null; n.stop(); n.horn = h; }
        if (e.index == 0) {
            float v = volume * (1 - n.seat * .35f) * .75f;
            if (n.tick % 4 == 1 && v > .001f) e.world.playSound(near.x, near.y, near.z, AllContent.STEAM, SoundCategory.NEUTRAL, v * ((n.tick + 7) % 8 == 0 ? .75f : .45f), 1.17f, false);
            if (n.tick % 16 == 0 && v > .001f) e.world.playSound(near.x, near.y, near.z, AllContent.STEAM, SoundCategory.NEUTRAL, v * 1.5f, .8f, false);
        }
        if (!n.arrived && len < .002f) {
            n.arrived = true;
            n.hiss = (int) (2 * n.steam);
            float r = n.steam / 10;
            if (e.index == 0 && n.steam > 1) {
                e.world.playSound(near.x, near.y, near.z, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.NEUTRAL, .25f * r, .78f, false);
                e.world.playSound(near.x, near.y, near.z, SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE, SoundCategory.NEUTRAL, .2f * r, 1.5f, false);
                e.world.playSound(near.x, near.y, near.z, AllContent.STEAM, SoundCategory.NEUTRAL, .75f * r, .5f, false);
            }
            n.steam = 0;
        } else if (len >= .002f) n.hiss = 0;
        if (n.horn != null) { n.horn.at(near, 1, n.horn.getPitch()); if (n.horns-- <= 0) { n.horn.end(); n.horn = null; } }
        if (n.hiss > 0) n.hiss--;
        n.brakes = to(n.brakes, n.last > len + len / 512 ? 1 : 0, .4f);
        n.last = len;
        if (far > 64) return;
        // sparks at the wheels, steam when it stands
        boolean spark = n.hiss == 0 || n.hiss > 10;
        float cut = len < 1 / 8f ? 0 : 1 / 8f;
        if (len > 1 / 6f) cut = Math.max(cut, n.brakes * 1.15f);
        Random r = e.world.rand;
        if (n.hiss == 0 && cut == 0) return;
        for (int i = 0; i < (e.body().spacing() > 0 ? 2 : 1); i++) {
            Vec3d at = TrainRenderers.under(e, i, 1), d = TrainRenderers.axle(e, i, 1), side = new Vec3d(d.z, 0, -d.x).normalize();
            for (int j = -1; j < 2; j += 2) for (int k = -1; k < 2; k += 2) {
                if (r.nextFloat() > cut && (n.hiss == 0 || r.nextInt(4) != 0)) continue;
                Vec3d v = at.add(side.scale(j * 1.15)).add(d.scale(k)), m = side.scale(j * (spark ? .5 : .25)).add(d.scale(way * .75));
                e.world.spawnParticle(spark ? EnumParticleTypes.CRIT : EnumParticleTypes.EXPLOSION_NORMAL, v.x, v.y + (spark ? -.6 : .32), v.z, m.x, spark ? .49 : -.29, m.z);
            }
        }
    }
    private static void honk(EntityCarriage e, boolean on, boolean low, float pitch) {
        if (e.sounds == null) e.sounds = new Noise();
        Noise n = (Noise) e.sounds;
        Vec3d v = e.place();
        if (on) {
            if (n.horn == null) { n.horn = play(null, low ? TrainSounds.WHISTLE_LOW : TrainSounds.WHISTLE_HIGH); n.horn.at(v, 1, pitch); }
            n.horns = 20;
        } else if (n.horn != null) { n.horn.end(); n.horn = null; }
    }
}
