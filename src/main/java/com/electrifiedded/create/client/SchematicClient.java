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
import com.electrifiedded.archaiclib.modern.build.Schematic;
import com.electrifiedded.archaiclib.modern.contraption.client.StillBlocks;
import com.electrifiedded.create.schematic.*;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.io.*;

/** The held schematic: shows where it will stand and moves it. The held quill: marks what is cut out. Files to the server. */
public final class SchematicClient {
    private SchematicClient() {}
    static final KeyBinding MENU = new KeyBinding("create.keyinfo.toolmenu", net.minecraftforge.client.settings.KeyConflictContext.IN_GAME, Keyboard.KEY_LMENU, "Create");
    private static final ResourceLocation ICONS = new ResourceLocation("create:textures/gui/icons.png"), OVERLAY = new ResourceLocation("create:textures/gui/overlay.png"), WIDGETS = new ResourceLocation("create:textures/gui/widgets.png");
    private static final int MOVE = 0, MOVE_Y = 1, DEPLOY = 2, ROTATE = 3, FLIP = 4, PRINT = 5;
    private static final String[] TOOLS = {"move", "move_y", "deploy", "rotate", "flip", "print"};
    private static final int[] TOOL_ICONS = {64, 65, 48, 66, 67, Panel.CONFIRM};
    static void install() { ClientRegistry.registerKeyBinding(MENU); MinecraftForge.EVENT_BUS.register(SchematicClient.class); }
    private static Minecraft mc() { return Minecraft.getMinecraft(); }

    // ---- where it stands ----

    private static boolean active;
    static boolean deployed;
    @Nullable private static String shown;
    private static ItemStack held = ItemStack.EMPTY;
    private static int slot, sync, tool = DEPLOY;
    private static boolean focus;
    private static float lift, wasLift;
    private static Vec3d size = Vec3d.ZERO;
    /** the corner that follows the target, mirrors as -1..1, the turn in degrees */
    private static Vec3d at = Vec3d.ZERO, wasAt = Vec3d.ZERO;
    private static BlockPos target = BlockPos.ORIGIN;
    private static float fb = 1, wasFb = 1, lr = 1, wasLr = 1, rot, wasRot;
    private static int toFb = 1, toLr = 1, toRot;
    private static final StillBlocks[] LOOKS = new StillBlocks[3];

    static boolean active() { return active; }
    static String name() { return shown == null ? "-" : shown; }
    private static Vec3d shift(boolean plain) {
        double x = size.x / 2, z = size.z / 2;
        if ((int) size.x % 2 == (int) size.z % 2) return Vec3d.ZERO;
        double a = x > z ? 0 : .5, b = x > z ? .5 : 0;
        return new Vec3d(plain ? a : a * toFb, 0, plain ? b : b * toLr);
    }
    private static Vec3d corner() {
        Vec3d o = shift(false), v = new Vec3d(.5 - size.x / 2 - o.x, 0, .5 - size.z / 2 - o.z);
        return new Vec3d(v.x * toFb, 0, v.z * toLr).rotateYaw((float) Math.toRadians(toRot)).add(size.x / 2, 0, size.z / 2);
    }
    private static BlockPos floor(Vec3d v) { return new BlockPos(MathHelper.floor(v.x + 1e-4), MathHelper.floor(v.y + 1e-4), MathHelper.floor(v.z + 1e-4)); }
    static BlockPos anchor() { return floor(corner().add(new Vec3d(target))); }
    static Rotation rotation() { int i = Math.floorMod(toRot + (toFb < 0 && toLr < 0 ? 180 : 0), 360); return i == 90 ? Rotation.COUNTERCLOCKWISE_90 : i == 180 ? Rotation.CLOCKWISE_180 : i == 270 ? Rotation.CLOCKWISE_90 : Rotation.NONE; }
    static Mirror mirror() { return toFb < 0 == toLr < 0 ? Mirror.NONE : toFb < 0 ? Mirror.FRONT_BACK : Mirror.LEFT_RIGHT; }
    private static void init(BlockPos anchor, Rotation r, Mirror m) {
        toLr = m == Mirror.LEFT_RIGHT ? -1 : 1;
        toFb = m == Mirror.FRONT_BACK ? -1 : 1;
        toRot = -90 * r.ordinal();
        lr = wasLr = toLr;
        fb = wasFb = toFb;
        rot = wasRot = toRot;
        target = anchor.subtract(floor(corner()));
        at = wasAt = new Vec3d(target);
    }
    private static Vec3d local(Vec3d v) {
        Vec3d o = shift(true), h = new Vec3d(size.x / 2, 0, size.z / 2);
        v = v.subtract(at).subtract(h).subtract(o).rotateYaw((float) Math.toRadians(-rot)).add(o);
        return new Vec3d(v.x * toFb, v.y, v.z * toLr).add(h);
    }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    static void put(BlockPos p, Rotation r, Mirror m) { if (held.isEmpty()) return; init(p, r, m); deploy(); }
    private static void deploy() { sync = 10; if (!deployed) { deployed = true; looks(); tool = MOVE; } mark(); }
    /** the item shows it at once, the server hears later */
    private static void mark() { NBTTagCompound t = held.getTagCompound(); if (t == null) return; t.setBoolean("Deployed", deployed); t.setLong("Anchor", anchor().toLong()); t.setInteger("Rotation", rotation().ordinal()); t.setInteger("Mirror", mirror().ordinal()); }
    private static void send() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Slot", slot);
        t.setBoolean("Deployed", deployed);
        t.setLong("Anchor", anchor().toLong());
        t.setInteger("Rotation", rotation().ordinal());
        t.setInteger("Mirror", mirror().ordinal());
        CreateNet.toServer("schematic_move", t);
    }
    private static void clear() { for (int i = 0; i < 3; i++) if (LOOKS[i] != null) { LOOKS[i].delete(); LOOKS[i] = null; } }
    private static void looks() {
        clear();
        Schematic s = null;
        try (InputStream i = new BufferedInputStream(new FileInputStream(new File(Schematics.folder(), new File(name()).getName())))) { s = Schematic.load(CompressedStreamTools.readCompressed(i)); }
        catch (IOException | RuntimeException e) { mc().player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("create.schematic.error"), false); CreateMod.LOG.warn("No preview of {}: {}", shown, e.toString()); }
        if (s == null) return;
        LOOKS[0] = new StillBlocks(s);
        LOOKS[1] = new StillBlocks(s.turned(Mirror.FRONT_BACK, Rotation.NONE));
        LOOKS[2] = new StillBlocks(s.turned(Mirror.LEFT_RIGHT, Rotation.NONE));
    }

    // ---- what the player points at ----

    @Nullable private static BlockPos spot;
    private static Vec3d follow = Vec3d.ZERO, wasFollow = Vec3d.ZERO;
    @Nullable private static EnumFacing face;
    private static int range = 10;
    private static boolean ctrl() { return GuiScreen.isCtrlKeyDown(); }
    /** the block at the crosshair, or the one on top of it */
    @Nullable
    private static BlockPos aimed() {
        EntityPlayer p = mc().player;
        Vec3d a = p.getPositionEyes(1);
        RayTraceResult r = p.world.rayTraceBlocks(a, a.add(p.getLookVec().scale(75)), false, true, false);
        if (r == null || r.typeOfHit != RayTraceResult.Type.BLOCK) return null;
        BlockPos b = r.getBlockPos();
        return r.sideHit.getAxis().isVertical() && !p.world.getBlockState(b).getBlock().isReplaceable(p.world, b) ? b.offset(r.sideHit) : b;
    }
    @Nullable
    private static EnumFacing side(AxisAlignedBB b, Vec3d a, Vec3d to) {
        boolean in = b.contains(a);
        RayTraceResult r = in ? b.calculateIntercept(to, a) : b.calculateIntercept(a, to);
        return r == null ? null : r.sideHit;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc().player == null || mc().world == null) { active = false; shown = null; from = to = null; clear(); UPLOADS.clear(); return; }
        push();
        quill();
        ItemStack s = mc().player.getHeldItemMainhand();
        if (!Schematics.has(s) || mc().player.isSpectator()) { if (sync > 0) { sync = 0; send(); } active = false; return; }
        held = s;
        slot = mc().player.inventory.currentItem;
        if (!active || !s.getTagCompound().getString("File").equals(shown)) {
            boolean other = !s.getTagCompound().getString("File").equals(shown);
            shown = s.getTagCompound().getString("File");
            int[] z = s.getTagCompound().getIntArray("Size");
            size = z.length == 3 ? new Vec3d(z[0], z[1], z[2]) : Vec3d.ZERO;
            deployed = Schematics.deployed(s);
            init(Schematics.anchor(s), Schematics.rotation(s), Schematics.mirror(s));
            active = true;
            range = -1;
            spot = null;
            if (deployed) { if (other || LOOKS[0] == null) looks(); if (other || tool == PRINT && !mc().player.isCreative()) tool = MOVE; } else tool = DEPLOY;
        }
        if (sync > 0 && --sync == 0) send();
        wasAt = at; wasFb = fb; wasLr = lr; wasRot = rot; wasLift = lift;
        at = at.add(new Vec3d(target).subtract(at).scale(.45));
        fb = lerp(fb, toFb, .45f); lr = lerp(lr, toLr, .45f); rot = lerp(rot, toRot, .45f);
        lift = focus ? lerp(lift, 10, .1f) : lift * .9f;
        focus = tools() > 1 && mc().currentScreen == null && GuiToolbelt.down(MENU.getKeyCode());
        face = null;
        if (deployed) {
            Vec3d a = mc().player.getPositionEyes(1);
            face = side(new AxisAlignedBB(0, 0, 0, size.x, size.y, size.z), local(a), local(a.add(mc().player.getLookVec().scale(70))));
        }
        if (tool != DEPLOY) { spot = null; return; }
        if (range < 0) range = (int) MathHelper.clamp(size.length() / 4, 1, 100);
        boolean snap = spot == null;
        spot = ctrl() ? floor(mc().player.getPositionEyes(1).add(mc().player.getLookVec().scale(range))) : aimed();
        if (spot == null) return;
        if (snap) follow = new Vec3d(spot);
        wasFollow = follow;
        follow = follow.add(new Vec3d(spot).subtract(follow).scale(.5));
    }
    private static int tools() { return !deployed ? 1 : mc().player.isCreative() ? 6 : 5; }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void mouse(MouseEvent e) {
        if (mc().currentScreen != null || mc().player == null) return;
        int d = Integer.signum(e.getDwheel());
        boolean use = e.isButtonstate() && e.getButton() - 100 == mc().gameSettings.keyBindUseItem.getKeyCode();
        if (d == 0 && !use) return;
        if (cutting()) { if (use ? cut() : stretch(d)) e.setCanceled(true); return; }
        if (!active) return;
        if (d != 0) {
            if (focus) { tool = Math.floorMod(tool - d, tools()); e.setCanceled(true); return; }
            if (!ctrl()) return;
            e.setCanceled(true);
            switch (tool) {
                case DEPLOY: range = MathHelper.clamp(range + d, 1, 100); return;
                case MOVE:
                    if (face == null || face.getAxis().isVertical()) return;
                    Vec3d v = new Vec3d(face.getDirectionVec()).scale(-d);
                    v = new Vec3d(v.x * toFb, 0, v.z * toLr).rotateYaw((float) Math.toRadians(toRot));
                    target = target.add(Math.round(v.x), 0, Math.round(v.z));
                    break;
                case MOVE_Y: target = target.up(d); break;
                case ROTATE: toRot += d > 0 ? -90 : 90; break;
                case FLIP: flip(); break;
                default: return;
            }
            sync = 10;
            mark();
            return;
        }
        if (mc().player.isSneaking()) return;
        RayTraceResult r = mc().objectMouseOver;
        if (r != null && r.typeOfHit == RayTraceResult.Type.BLOCK) { net.minecraft.block.Block b = mc().world.getBlockState(r.getBlockPos()).getBlock(); if (b == AllContent.SCHEMATICANNON || b == AllContent.DEPLOYER) return; }
        if (tool == DEPLOY) {
            if (spot == null) return;
            target = spot.add(-(int) (size.x / 2), 0, -(int) (size.z / 2));
            at = wasAt = new Vec3d(target);
            deploy();
        } else if (tool == FLIP) { flip(); sync = 10; mark(); }
        else if (tool == PRINT) { send(); sync = 0; CreateNet.toServer("schematic_print", new NBTTagCompound()); deployed = false; held.getTagCompound().setBoolean("Deployed", false); active = false; }
        else return;
        e.setCanceled(true);
    }
    private static void flip() { if (face == null || face.getAxis().isVertical()) return; if (face.getAxis() == EnumFacing.Axis.X) toLr = -toLr; else toFb = -toFb; }

    // ---- schematic and quill ----

    @Nullable private static BlockPos from, to, look;
    @Nullable private static EnumFacing pull;
    private static int reach = 10;
    private static boolean cutting() { return mc().player.getHeldItemMainhand().getItem() == AllContent.SCHEMATIC_AND_QUILL; }
    private static void say(String k, Object... a) { mc().player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("create.schematicAndQuill." + k, a), true); }
    private static void quill() {
        if (!cutting() || mc().currentScreen != null) return;
        look = ctrl() ? floor(mc().player.getPositionEyes(1).add(mc().player.getLookVec().scale(reach))) : aimed();
        pull = null;
        if (to == null) return;
        Vec3d a = mc().player.getPositionEyes(1);
        pull = side(area(from, to).grow(.45), a, a.add(mc().player.getLookVec().scale(70)));
    }
    private static AxisAlignedBB area(BlockPos a, BlockPos b) { return new AxisAlignedBB(a).union(new AxisAlignedBB(b)); }
    static void discard() { from = to = null; say("abort"); }
    private static boolean cut() {
        if (mc().player.isSneaking()) { discard(); return true; }
        if (to != null) { mc().displayGuiScreen(new GuiQuill()); return true; }
        if (look == null) say("noTarget");
        else if (from != null) { AxisAlignedBB b = area(from, look); from = new BlockPos(b.minX, b.minY, b.minZ); to = new BlockPos(b.maxX - 1, b.maxY - 1, b.maxZ - 1); say("secondPos"); }
        else { from = look; say("firstPos"); }
        return true;
    }
    private static boolean stretch(int d) {
        if (!ctrl()) return false;
        if (to == null) { reach = MathHelper.clamp(reach + d, 1, 100); return true; }
        if (pull == null) return true;
        if (area(from, to).contains(mc().player.getPositionEyes(1))) d = -d;
        if (pull.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) { BlockPos n = to.offset(pull, d); if (part(n, pull) >= part(from, pull)) to = n; }
        else { BlockPos n = from.offset(pull, d); if (part(n, pull) <= part(to, pull)) from = n; }
        say("dimensions", to.getX() - from.getX() + 1, to.getY() - from.getY() + 1, to.getZ() - from.getZ() + 1);
        return true;
    }
    private static int part(BlockPos p, EnumFacing f) { return f.getAxis() == EnumFacing.Axis.X ? p.getX() : f.getAxis() == EnumFacing.Axis.Y ? p.getY() : p.getZ(); }
    static void save(String name, boolean upload) {
        if (from == null || to == null) return;
        String f = Schematics.save(Schematics.folder(), name, false, mc().world, from, to);
        if (f == null) { say("failed"); return; }
        say("saved", f);
        if (upload && fits(new File(Schematics.folder(), f).length())) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("File", f);
            t.setLong("From", from.toLong());
            t.setLong("To", to.toLong());
            CreateNet.toServer("schematic_cut", t);
        }
        from = to = null;
    }

    // ---- files ----

    private static final Deque<NBTTagCompound> UPLOADS = new ArrayDeque<>();
    private static int wait;
    static List<String> files() {
        List<String> l = new ArrayList<>();
        File d = Schematics.folder();
        d.mkdirs();
        File[] f = d.listFiles((x, n) -> n.toLowerCase(Locale.ROOT).endsWith(".nbt"));
        if (f != null) for (File x : f) if (x.isFile()) l.add(x.getName());
        l.sort(String.CASE_INSENSITIVE_ORDER);
        return l;
    }
    private static void tell(String s) { mc().player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(s), false); }
    private static boolean fits(long size) {
        if (size <= CreateConfig.maxSchematicSize * 1000L) return true;
        tell(Panel.tr("schematics.uploadTooLarge") + " (" + size / 1000 + " KB).");
        tell(Panel.tr("schematics.maxAllowedSize") + " " + CreateConfig.maxSchematicSize + " KB");
        return false;
    }
    static void upload(String name) {
        File f = new File(Schematics.folder(), name);
        try {
            if (!f.isFile() || !fits(f.length()) || !UPLOADS.isEmpty()) return;
            byte[] b = java.nio.file.Files.readAllBytes(f.toPath());
            if (b.length < 2 || (b[0] & 255) != 0x1F || (b[1] & 255) != 0x8B) { tell(Panel.tr("schematics.wrongFormat")); return; }
            NBTTagCompound t = new NBTTagCompound();
            t.setString("File", name);
            t.setLong("Size", b.length);
            UPLOADS.add(t);
            for (int i = 0; i < b.length; i += 24000) { t = new NBTTagCompound(); t.setByteArray("Data", Arrays.copyOfRange(b, i, Math.min(b.length, i + 24000))); UPLOADS.add(t); }
            UPLOADS.add(new NBTTagCompound());
        } catch (IOException e) { CreateMod.LOG.error("Upload of {} failed", name, e); }
    }
    private static void push() { if (!UPLOADS.isEmpty() && wait-- <= 0) { wait = 2; CreateNet.toServer("schematic_file", UPLOADS.poll()); } }

    // ---- drawing ----

    private static void turn(float partial) {
        double hx = size.x / 2, hz = size.z / 2;
        Vec3d o = shift(true);
        GlStateManager.translate(hx + o.x, 0, hz + o.z);
        GlStateManager.rotate(lerp(wasRot, rot, partial), 0, 1, 0);
        GlStateManager.translate(-o.x, 0, -o.z);
    }
    private static void box(AxisAlignedBB b, float r, float g, float bl) {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.glLineWidth(3);
        RenderGlobal.drawSelectionBoundingBox(b, r, g, bl, 1);
        RenderGlobal.renderFilledBox(b, r, g, bl, .08f);
        GlStateManager.glLineWidth(1);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
    }
    private static final float R = 0x68 / 255f, G = 0x86 / 255f, B = 0xC5 / 255f;
    @SubscribeEvent
    public static void world(RenderWorldLastEvent e) {
        if (mc().player == null) return;
        float partial = e.getPartialTicks();
        double x = mc().getRenderManager().viewerPosX, y = mc().getRenderManager().viewerPosY, z = mc().getRenderManager().viewerPosZ;
        if (cutting()) {
            AxisAlignedBB b = to != null ? area(from, to) : from != null ? area(from, look == null ? from : look) : look == null ? null : new AxisAlignedBB(look);
            if (b == null) return;
            box(b.grow(.01).offset(-x, -y, -z), R, G, B);
            if (pull != null) { double g = .02; AxisAlignedBB f = b.grow(g); AxisAlignedBB s = pull.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? f.contract(pull.getXOffset() * (f.maxX - f.minX - .02), pull.getYOffset() * (f.maxY - f.minY - .02), pull.getZOffset() * (f.maxZ - f.minZ - .02)).offset(0, 0, 0) : f; if (s != f) box(s.offset(-x, -y, -z), 1, 1, 1); }
            return;
        }
        if (!active) return;
        AxisAlignedBB all = new AxisAlignedBB(0, 0, 0, size.x, size.y, size.z);
        if (tool == DEPLOY && spot != null) {
            Vec3d p = wasFollow.add(follow.subtract(wasFollow).scale(partial));
            GlStateManager.pushMatrix();
            GlStateManager.translate(p.x - (int) (size.x / 2) - x, p.y - y, p.z - (int) (size.z / 2) - z);
            turn(partial);
            box(all.offset(-size.x / 2, 0, -size.z / 2), R, G, B);
            GlStateManager.popMatrix();
        }
        if (!deployed) return;
        float f = lerp(wasFb, fb, partial), l = lerp(wasLr, lr, partial);
        Vec3d p = wasAt.add(at.subtract(wasAt).scale(partial));
        GlStateManager.pushMatrix();
        GlStateManager.translate(p.x - x, p.y - y, p.z - z);
        turn(partial);
        if (f < 0 && l < 0) GlStateManager.rotate(180, 0, 1, 0);
        GlStateManager.scale(Math.max(.001f, Math.abs(f)), 1, Math.max(.001f, Math.abs(l)));
        GlStateManager.translate(-size.x / 2, 0, -size.z / 2);
        int k = f < 0 == l < 0 ? 0 : f < 0 ? 1 : 2;
        if (LOOKS[k] != null) {
            GlStateManager.pushMatrix();
            if (k == 1) GlStateManager.translate(size.x - 1, 0, 0);
            if (k == 2) GlStateManager.translate(0, 0, size.z - 1);
            LOOKS[k].draw(partial);
            GlStateManager.popMatrix();
        }
        box(all.grow(.01), R, G, B);
        if (tool == ROTATE) { double h = size.y + Math.max(20, size.y); Vec3d o = shift(false); box(new AxisAlignedBB(size.x / 2 + o.x - .03, size.y / 2 - h / 2, size.z / 2 + o.z - .03, size.x / 2 + o.x + .03, size.y / 2 + h / 2, size.z / 2 + o.z + .03), .87f, .87f, .87f); }
        if (tool == FLIP && face != null && face.getAxis().isHorizontal()) box(face.getAxis() == EnumFacing.Axis.X ? new AxisAlignedBB(-1, -1, size.z / 2, size.x + 1, size.y + 1, size.z / 2 + .01) : new AxisAlignedBB(size.x / 2, -1, -1, size.x / 2 + .01, size.y + 1, size.z + 1), .87f, .87f, .87f);
        if (tool == MOVE && face != null && face.getAxis().isHorizontal()) { AxisAlignedBB s = face == EnumFacing.EAST ? new AxisAlignedBB(size.x, 0, 0, size.x + .02, size.y, size.z) : face == EnumFacing.WEST ? new AxisAlignedBB(-.02, 0, 0, 0, size.y, size.z) : face == EnumFacing.SOUTH ? new AxisAlignedBB(0, 0, size.z, size.x, size.y, size.z + .02) : new AxisAlignedBB(0, 0, -.02, size.x, size.y, 0); box(s, 1, 1, 1); }
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }

    @SubscribeEvent
    public static void overlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !active || mc().player == null || mc().gameSettings.hideGUI) return;
        int sw = e.getResolution().getScaledWidth(), sh = e.getResolution().getScaledHeight(), n = tools();
        sheet(WIDGETS, sw / 2 - 88 + 20 * slot, sh - 19, 54, 0, 16, 16, 1);
        float up = lerp(wasLift, lift, e.getPartialTicks()), a = up / 10;
        int w = Math.max(n * 50 + 30, 220), x = (sw - w) / 2 + 15, y = sh - 30 - 75;
        FontRenderer f = mc().fontRenderer;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, -up, focus ? 100 : 0);
        tiled(x - 15, y, w, 30, 1, 1, 1, focus ? 7 / 8f : .5f);
        if (a > .25f) {
            tiled(x - 15, y + 33, w, 52, .7f, .7f, .8f, a);
            int[] ys = {38, 50, 60, 72}, c = {0xEEEEEE, 0xCCDDFF, 0xCCDDFF, 0xCCCCDD};
            for (int i = 0; i < 4; i++) f.drawString(Panel.tr("schematic.tool." + TOOLS[tool] + ".description." + i), x - 10, y + ys[i], c[i] | (int) (a * 255) << 24);
        }
        if (n > 1) { String s = focus ? Panel.tr("gui.toolmenu.cycle") : Panel.tr("gui.toolmenu.focusKey", MENU.getDisplayName().toUpperCase(Locale.ROOT)); f.drawStringWithShadow(s, (sw - f.getStringWidth(s)) / 2f, y - 10, 0xCCDDFF); }
        else x += 65;
        for (int i = 0; i < n; i++) {
            int k = n == 1 ? DEPLOY : i;
            boolean on = k == tool;
            int up2 = on ? 10 : 0, ic = TOOL_ICONS[k], ix = x + i * 50 + 16;
            if (on) { String s = Panel.tr("schematic.tool." + TOOLS[k]); f.drawStringWithShadow(s, x + i * 50 + 24 - f.getStringWidth(s) / 2f, y + 28 - up2, 0xCCDDFF); }
            float v = on || focus ? 1 : .2f;
            GlStateManager.color(0, 0, 0, v);
            raw(ICONS, ix, y + 12 - up2, ic % 16 * 16, ic / 16 * 16, 16, 16);
            sheet(ICONS, ix, y + 11 - up2, ic % 16 * 16, ic / 16 * 16, 16, 16, v);
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
        mc().getTextureManager().bindTexture(Gui.ICONS);
    }
    private static void raw(ResourceLocation t, int x, int y, int u, int v, int w, int h) { GlStateManager.enableBlend(); mc().getTextureManager().bindTexture(t); Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, w, h, 256, 256); }
    private static void sheet(ResourceLocation t, int x, int y, int u, int v, int w, int h, float a) { GlStateManager.color(1, 1, 1, a); raw(t, x, y, u, v, w, h); }
    private static void tiled(int x, int y, int w, int h, float r, float g, float b, float a) { GlStateManager.color(r, g, b, a); GlStateManager.enableBlend(); mc().getTextureManager().bindTexture(OVERLAY); Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, w, h, 16, 16); GlStateManager.color(1, 1, 1, 1); }

    // ---- cannon ----

    static final class Cannon extends PartRenderer<BlockCannon.Tile> {
        private static final PartialModel CONNECTOR = PartialModel.of("create:block/schematicannon/connector"), PIPE = PartialModel.of("create:block/schematicannon/pipe");
        @Override
        protected void parts(BlockCannon.Tile t, IBlockState s, float partial) {
            double yaw = t.yaw, pitch = 40, recoil = 0;
            if (t.target != null) {
                Vec3d d = new Vec3d(t.target).subtract(new Vec3d(t.getPos()));
                if (t.before != null) d = new Vec3d(t.before).add(new Vec3d(t.target.subtract(t.before)).scale(partial)).subtract(new Vec3d(t.getPos()));
                yaw = Math.toDegrees(Math.atan2(d.x, d.z));
                double r = Math.sqrt(d.x * d.x + d.z * d.z);
                pitch = Math.toDegrees(Math.atan2(r, d.y * 3 + r * 2)) + 10;
            }
            for (BlockCannon.Shot b : t.flying) if (b.left > 0 && b.left + 1 - partial > b.total - 10) recoil = Math.max(recoil, b.left + 1 - partial - b.total + 10);
            GlStateManager.pushMatrix();
            turn((float) yaw + 90, 0);
            draw(CONNECTOR, s);
            GlStateManager.translate(.5, 15 / 16d, .5);
            GlStateManager.rotate((float) pitch, 0, 0, 1);
            GlStateManager.translate(-.5, -15 / 16d - recoil / 100, -.5);
            draw(PIPE, s);
            GlStateManager.popMatrix();
            for (BlockCannon.Shot b : t.flying) if (b.left > 0) shot(t, b, partial);
        }
        private static void shot(BlockCannon.Tile t, BlockCannon.Shot b, float partial) {
            Vec3d start = new Vec3d(t.getPos()).add(.5, 1.5, .5), to = new Vec3d(b.to).add(.5, .5, .5), d = to.subtract(start);
            double high = d.length() * .6 + d.y;
            Vec3d off = d.add(0, high, 0).normalize().scale(2);
            start = start.add(off);
            double dy = to.y - start.y, f = (b.total - (b.left + 1 - partial)) / b.total;
            Vec3d q = to.subtract(start).scale(f);
            Vec3d at = new Vec3d(q.x + .5 + off.x, 2 * (1 - f) * f * high + f * f * dy + 1.5 + off.y, q.z + .5 + off.z);
            GlStateManager.pushMatrix();
            GlStateManager.translate(at.x, at.y, at.z);
            GlStateManager.rotate((float) (360 * f), 0, 1, 0);
            GlStateManager.rotate((float) (360 * f), 1, 0, 0);
            if (b.block != null && b.block.state.getRenderType() == EnumBlockRenderType.MODEL) {
                GlStateManager.scale(.3, .3, .3);
                GlStateManager.translate(-.5, -.5, .5);
                Minecraft.getMinecraft().getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
                GlStateManager.color(1, 1, 1, 1);
                Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlockBrightness(b.block.state.getBlock() == AllContent.BELT ? AllContent.SHAFT.getDefaultState() : b.block.state, 1);
            } else if (!b.icon.isEmpty()) {
                GlStateManager.scale(1.2, 1.2, 1.2);
                Minecraft.getMinecraft().getRenderItem().renderItem(b.icon, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.GROUND);
            }
            GlStateManager.popMatrix();
            if (t.fresh && b.left == b.total) {
                t.fresh = false;
                Random r = t.getWorld().rand;
                for (int i = 0; i < 10; i++) t.getWorld().spawnParticle(EnumParticleTypes.CLOUD, start.x - .5 + r.nextFloat() - off.x * .4, start.y - .5 + r.nextFloat() - (off.y + 1) * .4, start.z - .5 + r.nextFloat() - off.z * .4, off.x * .01, (off.y + 1) * .01, off.z * .01);
            }
        }
        @Override public boolean isGlobalRenderer(BlockCannon.Tile t) { return true; }
    }
}
