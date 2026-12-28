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
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.settings.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Client side of the tools: the ring of the toolboxes, the wand's mirror, the worldshaper's shape, the linked controller, the blueprint. */
public final class ToolsClient {
    private ToolsClient() {}
    static final KeyBinding BELT = new KeyBinding("create.keyinfo.toolbelt", net.minecraftforge.client.settings.KeyConflictContext.IN_GAME, Keyboard.KEY_LMENU, "Create");
    static final PartialModel[] MIRRORS = {PartialModel.of("create:block/symmetry_effect/plane"), PartialModel.of("create:block/symmetry_effect/crossplane"), PartialModel.of("create:block/symmetry_effect/tripleplane")};
    private static final PartialModel DRAWER = PartialModel.of("create:block/toolbox/drawer");
    private static final Map<EnumDyeColor, PartialModel> LIDS = new EnumMap<>(EnumDyeColor.class);
    private static final PartialModel[] SHEETS = {PartialModel.of("create:entity/crafting_blueprint_small"), PartialModel.of("create:entity/crafting_blueprint_medium"), PartialModel.of("create:entity/crafting_blueprint_large")};
    private static final ResourceLocation WIDGETS = new ResourceLocation("create:textures/gui/widgets.png");
    static int wait;

    static void install() {
        for (EnumDyeColor c : EnumDyeColor.values()) LIDS.put(c, PartialModel.of("create:block/toolbox/lid/" + (c == EnumDyeColor.SILVER ? "light_gray" : c.getName())));
        ClientRegistry.registerKeyBinding(BELT);
        ClientRegistry.bindTileEntitySpecialRenderer(Toolbox.Tile.class, new Box());
        RenderingRegistry.registerEntityRenderingHandler(Blueprint.Sheet.class, Paper::new);
        ResourceLocation w = new ResourceLocation(Reference.MOD_ID, "wand_of_symmetry"), s = new ResourceLocation(Reference.MOD_ID, "handheld_worldshaper"), on = new ResourceLocation(Reference.MOD_ID, "linked_controller/powered");
        for (String k : new String[]{"core", "core_glow", "bits"}) ItemModelParts.add(w, PartialModel.of("create:item/wand_of_symmetry/" + k));
        for (String k : new String[]{"core", "core_glow", "accelerator"}) ItemModelParts.add(s, PartialModel.of("create:item/handheld_worldshaper/" + k));
        PartialModel button = PartialModel.of("create:item/linked_controller/button");
        int[][] at = {{2, 8}, {6, 8}, {4, 10}, {4, 6}, {3, 3}, {5, 3}};
        for (int[] a : at) {
            javax.vecmath.Matrix4f m = new javax.vecmath.Matrix4f();
            m.setIdentity();
            m.setTranslation(new javax.vecmath.Vector3f(a[0] / 16f, 0, a[1] / 16f));
            String key = "controller" + a[0] + "_" + a[1];
            button.turn(key, m);
            ItemModelParts.add(on, () -> button.turned(key));
        }
        ModelResourceLocation still = new ModelResourceLocation(new ResourceLocation(Reference.MOD_ID, "linked_controller"), "inventory"), lit = new ModelResourceLocation(on, "inventory");
        ModelBakery.registerItemVariants(AllContent.LINKED_CONTROLLER, still, lit);
        ModelLoader.setCustomMeshDefinition(AllContent.LINKED_CONTROLLER, i -> mode != 0 && Minecraft.getMinecraft().player != null && (i == Minecraft.getMinecraft().player.getHeldItemMainhand() || i == Minecraft.getMinecraft().player.getHeldItemOffhand()) ? lit : still);
        CreateNet.onClient("toolbox", Toolbox::told);
        CreateNet.onClient("symmetry", ToolsClient::mirrored);
        CreateNet.onClient("zap", ToolsClient::zapped);
        MinecraftForge.EVENT_BUS.register(ToolsClient.class);
    }

    // ---- toolbox ----

    private static final class Box extends PartRenderer<Toolbox.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(Toolbox.Tile t, IBlockState s, float partial) {
            turn(-s.getValue(ModernProps.FACING4).getOpposite().getHorizontalAngle(), 0);
            Pose.pushMatrix();
            Pose.translate(0, 6 / 16f, 12 / 16f);
            Pose.rotate(135 * t.lid(partial), 1, 0, 0);
            Pose.translate(0, -6 / 16f, -12 / 16f);
            draw(LIDS.get(((Toolbox.OfBlock) s.getBlock()).color), s);
            Pose.popMatrix();
            for (int i = 0; i < 2; i++) {
                Pose.pushMatrix();
                Pose.translate(0, i / 8f, -t.drawers(partial) * .175f * (2 - i));
                draw(DRAWER, s);
                Pose.popMatrix();
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.world == null) { if (mc.world == null) mode = 0; return; }
        controller(mc);
        shape(mc);
        if (mc.isGamePaused()) return;
        if (mc.world.getTotalWorldTime() % 10 == 0) for (int i = 0; i < 9; i++) {
            BlockPos c = SymmetryWand.centre(mc.player.inventory.getStackInSlot(i));
            Random r = mc.world.rand;
            if (c != null) mc.world.spawnParticle(EnumParticleTypes.END_ROD, c.getX() + .35 + r.nextDouble() * .3, c.getY() + .25, c.getZ() + .35 + r.nextDouble() * .3, 0, r.nextDouble() / 8, 0);
        }
        boolean down = GuiToolbelt.down(BELT.getKeyCode());
        if (wait > 0) { if (!down) wait--; return; }
        if (!down || mc.currentScreen != null || mc.player.isSpectator() || mode != 0 || SchematicClient.active()) return;
        List<Toolbox.Tile> l = Toolbox.around(mc.player, 8);
        l.sort(Comparator.comparing(t -> t.id));
        NBTTagCompound d = Toolbox.data(mc.player);
        String key = "" + mc.player.inventory.currentItem;
        if (d.hasKey(key)) {
            BlockPos p = BlockPos.fromLong(d.getCompoundTag(key).getLong("Pos"));
            Toolbox.Tile t = Toolbox.near(mc.player, p) ? Toolbox.OfBlock.at(mc.world, p) : null;
            mc.displayGuiScreen(t == null ? new GuiToolbelt(Collections.emptyList(), null, false) : new GuiToolbelt(l, t, true));
        } else if (!l.isEmpty()) mc.displayGuiScreen(new GuiToolbelt(l, l.size() == 1 ? l.get(0) : null, false));
    }
    /** the pick key takes from a box what the player looks at */
    @SubscribeEvent
    public static void pick(net.minecraftforge.fml.common.gameevent.InputEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.currentScreen != null || mc.player.isCreative() || mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit != RayTraceResult.Type.BLOCK || !mc.gameSettings.keyBindPickBlock.isKeyDown() || wait > 0) return;
        BlockPos p = mc.objectMouseOver.getBlockPos();
        IBlockState s = mc.world.getBlockState(p);
        ItemStack want = s.getBlock().getPickBlock(s, mc.objectMouseOver, mc.world, p, mc.player);
        if (want.isEmpty()) return;
        for (ItemStack i : mc.player.inventory.mainInventory) if (i.isItemEqual(want)) return;
        for (Toolbox.Tile t : Toolbox.around(mc.player, 8)) for (int k = 0; k < Toolbox.KINDS; k++) if (t.box.count(k) > 0 && t.box.kind[k].isItemEqual(want)) {
            NBTTagCompound n = new NBTTagCompound();
            n.setLong("Pos", t.getPos().toLong());
            n.setInteger("Slot", k);
            n.setInteger("Hotbar", mc.player.inventory.currentItem);
            CreateNet.toServer("toolbox", n);
            wait = 5;
            return;
        }
    }
    @SubscribeEvent
    public static void overlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || mc.player == null || mc.player.isSpectator()) return;
        int w = e.getResolution().getScaledWidth(), h = e.getResolution().getScaledHeight();
        NBTTagCompound d = Toolbox.data(mc.player);
        for (int i = 0; i < 9; i++) {
            if (!d.hasKey("" + i)) continue;
            boolean near = Toolbox.near(mc.player, BlockPos.fromLong(d.getCompoundTag("" + i).getLong("Pos"))), at = mc.player.inventory.currentItem == i;
            sheet(w / 2 - 90 + 20 * i - (at ? 1 : 0), h - 23 + (at ? 1 : 0), at ? near ? 22 : 0 : near ? 20 : 0, at ? 155 : 130, at ? 22 : 20, at ? 22 : 24);
        }
        if (mode == 2) {
            Object[] k = new Object[6];
            for (int i = 0; i < 6; i++) k[i] = keys()[i].getDisplayName();
            List<String> l = new ArrayList<>();
            l.add(TextFormatting.GOLD + Panel.tr("linked_controller.bind_mode"));
            for (String s : mc.fontRenderer.listFormattedStringToWidth(Panel.tr("linked_controller.press_keybind", k), 200)) l.add(TextFormatting.GRAY + s);
            int most = 0;
            for (String s : l) most = Math.max(most, mc.fontRenderer.getStringWidth(s));
            net.minecraftforge.fml.client.config.GuiUtils.drawHoveringText(l, w / 3 - most / 2 - 12, h - l.size() * 9 - 12, w, h, 220, mc.fontRenderer);
            RenderHelper.disableStandardItemLighting();
        }
        sheetHud(mc, w, h);
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(Gui.ICONS);
    }
    private static void sheet(int x, int y, int u, int v, int w, int h) { GlStateManager.color(1, 1, 1, 1); GlStateManager.enableBlend(); Minecraft.getMinecraft().getTextureManager().bindTexture(WIDGETS); Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, w, h, 256, 256); }

    // ---- wand ----

    private static void mirrored(EntityPlayer p, NBTTagCompound t) {
        Vec3d a = new Vec3d(BlockPos.fromLong(t.getLong("From"))).add(.5, .5, .5);
        Random r = p.world.rand;
        for (NBTBase b : t.getTagList("To", 4)) {
            Vec3d d = new Vec3d(BlockPos.fromLong(((NBTTagLong) b).getLong())).add(.5, .5, .5).subtract(a), step = d.normalize().scale(.8);
            int n = (int) (d.length() / .8);
            for (int i = 3; i < n - 1; i++) { Vec3d q = a.add(step.scale(i)); p.world.spawnParticle(EnumParticleTypes.REDSTONE, q.x, q.y, q.z, 1, 1, 1); }
            for (int i : new int[]{2, n}) { Vec3d q = a.add(step.scale(i)); p.world.spawnParticle(EnumParticleTypes.END_ROD, q.x, q.y, q.z, 0, r.nextDouble() / 32, 0); }
        }
    }

    // ---- worldshaper ----

    private static List<BlockPos> shape = Collections.emptyList();
    private static final List<Object[]> BEAMS = new ArrayList<>();
    private static void shape(Minecraft mc) {
        ItemStack s = Worldshaper.active(mc.player);
        BEAMS.removeIf(b -> (int) (b[2] = (int) b[2] - 1) <= 0);
        if (s == null) { shape = Collections.emptyList(); return; }
        shape = Worldshaper.covered(mc.player, s, Worldshaper.aim(mc.player));
    }
    private static void zapped(EntityPlayer me, NBTTagCompound t) {
        net.minecraft.entity.Entity by = me.world.getEntityByID(t.getInteger("By"));
        if (!(by instanceof EntityPlayer)) return;
        boolean right = t.getBoolean("Main") == (((EntityPlayer) by).getPrimaryHand() == EnumHandSide.RIGHT);
        Vec3d from = by.getPositionEyes(1).add(new Vec3d(right ? -.35 : .35, -.1, 1).rotatePitch((float) Math.toRadians(-by.rotationPitch)).rotateYaw((float) Math.toRadians(-by.rotationYaw))), to = new Vec3d(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"));
        BEAMS.add(new Object[]{from, to, 8});
        for (int i = 0; i < 10; i++) me.world.spawnParticle(EnumParticleTypes.END_ROD, to.x, to.y, to.z, (me.world.rand.nextDouble() - .5) * .2, (me.world.rand.nextDouble() - .5) * .2, (me.world.rand.nextDouble() - .5) * .2);
    }

    @SubscribeEvent
    public static void world(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        double x = mc.getRenderManager().viewerPosX, y = mc.getRenderManager().viewerPosY, z = mc.getRenderManager().viewerPosZ;
        for (int i = 0; i < 9; i++) {
            ItemStack s = mc.player.inventory.getStackInSlot(i);
            BlockPos c = SymmetryWand.centre(s);
            PartialModel m = c == null ? null : MIRRORS[SymmetryWand.mirror(s).ordinal()];
            if (m == null || m.model() == null) continue;
            GlStateManager.pushMatrix();
            GlStateManager.translate(c.getX() - x, c.getY() - y + .2 + Math.sin((mc.world.getTotalWorldTime() + e.getPartialTicks()) / 16) / 5, c.getZ() - z);
            GlStateManager.translate(.5, .5, .5);
            GlStateManager.rotate(SymmetryWand.mirror(s).turned(SymmetryWand.way(s)), 0, 1, 0);
            GlStateManager.translate(-.5, -.5, -.5);
            mc.getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.color(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GlStateManager.disableLighting();
            RotorMesh.draw(m.model(), Blocks.STONE.getDefaultState());
            GlStateManager.popMatrix();
        }
        if (shape.isEmpty() && BEAMS.isEmpty() && (mode != 2 || bind == null)) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(-x, -y, -z);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.glLineWidth(2);
        Set<BlockPos> all = new HashSet<>(shape);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuffer();
        // only the outer faces
        b.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_COLOR);
        for (BlockPos p : shape) for (EnumFacing f : EnumFacing.VALUES) if (!all.contains(p.offset(f))) face(b, p, f);
        GlStateManager.disableCull();
        t.draw();
        GlStateManager.enableCull();
        for (Object[] a : BEAMS) {
            Vec3d p = (Vec3d) a[0], q = (Vec3d) a[1];
            GlStateManager.glLineWidth((int) a[2]);
            b.begin(1, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_COLOR);
            b.pos(p.x, p.y, p.z).color(1, 1, 1, .8f).endVertex();
            b.pos(q.x, q.y, q.z).color(1, 1, 1, .8f).endVertex();
            t.draw();
        }
        if (mode == 2 && bind != null) RenderGlobal.drawSelectionBoundingBox(mc.world.getBlockState(bind).getSelectedBoundingBox(mc.world, bind).grow(.01), .72f, .24f, .18f, 1);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }
    private static void face(BufferBuilder b, BlockPos p, EnumFacing f) {
        double g = .01, x0 = p.getX() - g, y0 = p.getY() - g, z0 = p.getZ() - g, x1 = p.getX() + 1 + g, y1 = p.getY() + 1 + g, z1 = p.getZ() + 1 + g;
        double[][] v;
        switch (f) {
            case DOWN: v = new double[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}}; break;
            case UP: v = new double[][]{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}; break;
            case NORTH: v = new double[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}}; break;
            case SOUTH: v = new double[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}}; break;
            case WEST: v = new double[][]{{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}}; break;
            default: v = new double[][]{{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}};
        }
        for (double[] q : v) b.pos(q[0], q[1], q[2]).color(.75f, .75f, .75f, .3f).endVertex();
    }

    // ---- linked controller: 0 = off, 1 = its keys send, 2 = the next key is bound ----

    private static int mode, keys, keep;
    @Nullable private static BlockPos bind;
    static KeyBinding[] keys() { GameSettings s = Minecraft.getMinecraft().gameSettings; return new KeyBinding[]{s.keyBindForward, s.keyBindBack, s.keyBindLeft, s.keyBindRight, s.keyBindJump, s.keyBindSneak}; }
    static void turned() { if (mode == 0) mode = 1; else off(); }
    static void binds(BlockPos p) { if (mode == 0) { mode = 2; bind = p; } else off(); }
    private static void off() { if (mode == 1 && keys != 0) press(keys, false); mode = keys = 0; bind = null; }
    private static void press(int k, boolean on) { NBTTagCompound t = new NBTTagCompound(); t.setInteger("Keys", k); t.setBoolean("On", on); CreateNet.toServer("controller", t); }
    private static void click(Minecraft mc, float pitch) { mc.world.playSound(mc.player, mc.player.getPosition(), AllContent.CONTROLLER_CLICK, SoundCategory.PLAYERS, .35f, pitch); }
    private static void controller(Minecraft mc) {
        if (mode == 0) return;
        if (mc.currentScreen != null || mc.player.isSpectator() || mc.player.getHeldItemMainhand().getItem() != AllContent.LINKED_CONTROLLER && mc.player.getHeldItemOffhand().getItem() != AllContent.LINKED_CONTROLLER) { off(); return; }
        int now = 0;
        KeyBinding[] l = keys();
        for (int i = 0; i < l.length; i++) if (GuiToolbelt.down(l[i].getKeyCode())) now |= 1 << i;
        int more = now & ~keys, less = keys & ~now;
        if (mode == 2) {
            if (more != 0 && bind != null) {
                NBTTagCompound t = new NBTTagCompound();
                int k = Integer.numberOfTrailingZeros(more);
                t.setInteger("Key", k);
                t.setLong("Pos", bind.toLong());
                CreateNet.toServer("controller_bind", t);
                mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("create.linked_controller.key_bound", l[k].getDisplayName()), true);
                mode = 0;
                keys = 0;
                return;
            }
        } else {
            if (less != 0) { press(less, false); click(mc, .5f); }
            if (more != 0) { press(more, true); click(mc, .75f); }
            if (keep-- <= 0) { keep = 5; if (now != 0) press(now, true); }
        }
        keys = now;
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void still(InputUpdateEvent e) {
        if (mode == 0) return;
        MovementInput m = e.getMovementInput();
        m.moveForward = m.moveStrafe = 0;
        m.forwardKeyDown = m.backKeyDown = m.leftKeyDown = m.rightKeyDown = m.jump = m.sneak = false;
    }

    // ---- blueprint ----

    private static final class Paper extends Render<Blueprint.Sheet> {
        Paper(RenderManager m) { super(m); }
        @Nullable @Override protected ResourceLocation getEntityTexture(Blueprint.Sheet s) { return null; }
        @Override
        public void doRender(Blueprint.Sheet s, double x, double y, double z, float yaw, float partial) {
            PartialModel m = SHEETS[s.size - 1];
            if (m.model() == null) return;
            bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-s.rotationYaw, 0, 1, 0);
            GlStateManager.pushMatrix();
            GlStateManager.rotate(90 + s.rotationPitch, 1, 0, 0);
            GlStateManager.translate(-.5, -1 / 32d, -.5);
            if (s.size == 2) GlStateManager.translate(.5, 0, -.5);
            GlStateManager.disableLighting();
            GlStateManager.color(1, 1, 1, 1);
            RotorMesh.draw(m.model(), Blocks.STONE.getDefaultState());
            GlStateManager.popMatrix();
            GlStateManager.rotate(s.rotationPitch, 1, 0, 0);
            GlStateManager.translate(0, 0, 1 / 32f + .002f);
            if (s.size == 3) GlStateManager.translate(-1, -1, 0);
            for (int i = 0; i < s.size * s.size; i++) {
                net.minecraftforge.items.ItemStackHandler h = s.items(i);
                for (int k = 0; k < 2; k++) {
                    ItemStack q = h.getStackInSlot(9 + k);
                    if (q.isEmpty()) continue;
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(i % s.size, i / s.size, 0);
                    GlStateManager.scale(.5f, .5f, 1 / 512f);
                    if (k == 1) { GlStateManager.translate(.325f, -.325f, 1); GlStateManager.scale(.625f, .625f, 1); }
                    RenderHelper.enableGUIStandardItemLighting();
                    Minecraft.getMinecraft().getRenderItem().renderItem(q, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.GUI);
                    RenderHelper.enableStandardItemLighting();
                    GlStateManager.popMatrix();
                }
            }
            GlStateManager.popMatrix();
            GlStateManager.enableLighting();
            super.doRender(s, x, y, z, yaw, partial);
        }
    }
    /** what the sheet the player looks at needs, and what of it is there */
    private static void sheetHud(Minecraft mc, int w, int h) {
        RayTraceResult r = mc.objectMouseOver;
        if (r == null || !(r.entityHit instanceof Blueprint.Sheet)) return;
        Blueprint.Sheet s = (Blueprint.Sheet) r.entityHit;
        net.minecraftforge.items.ItemStackHandler l = s.items(s.field(r.hitVec.subtract(s.getPositionVector())));
        ItemStack out = l.getStackInSlot(9);
        if (out.isEmpty()) return;
        List<ItemStack> need = new ArrayList<>();
        List<Boolean> ok = new ArrayList<>();
        int[] left = new int[36];
        for (int i = 0; i < 36; i++) left[i] = mc.player.inventory.getStackInSlot(i).getCount();
        boolean all = true;
        for (int i = 0; i < 9; i++) {
            ItemStack q = l.getStackInSlot(i);
            if (q.isEmpty()) continue;
            java.util.function.Predicate<ItemStack> t = com.electrifiedded.archaiclib.modern.filter.ItemFilter.compile(q);
            boolean has = false;
            for (int k = 0; k < 36 && !has; k++) if (left[k] > 0 && t.test(mc.player.inventory.getStackInSlot(k))) { left[k]--; has = true; }
            all &= has;
            int at = -1;
            for (int k = 0; k < need.size(); k++) if (net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(need.get(k), q) && ok.get(k) == has) at = k;
            if (at < 0) { need.add(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(q, 1)); ok.add(has); } else need.get(at).grow(1);
        }
        int x = (w - need.size() * 21 - 51) / 2, y = h - 74;
        for (int i = 0; i < need.size(); i++, x += 21) { sheet(x, y, 0, ok.get(i) ? 46 : 68, 22, 22); hudItem(mc, need.get(i), x + 3, y + 3); }
        x += 5;
        sheet(x, y + (all ? 5 : 3), all ? 24 : 52, 51, 20, all ? 12 : 15);
        x += 25;
        sheet(x, y, 0, all ? 46 : 68, 22, 22);
        hudItem(mc, out, x + 3, y + 3);
    }
    private static void hudItem(Minecraft mc, ItemStack s, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(s, x, y);
        mc.getRenderItem().renderItemOverlays(mc.fontRenderer, s, x, y);
        RenderHelper.disableStandardItemLighting();
    }

    // ---- clipboard: what a click would do ----

    private static List<String> hint = Collections.emptyList();
    @SubscribeEvent
    public static void hint(RenderGameOverlayEvent.Text e) {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult r = mc.objectMouseOver;
        if (mc.player == null || mc.currentScreen != null || r == null || r.typeOfHit != RayTraceResult.Type.BLOCK || mc.player.getHeldItemMainhand().getItem() != Item.getItemFromBlock(AllContent.CLIPBOARD)) return;
        net.minecraft.tileentity.TileEntity t = mc.world.getTileEntity(r.getBlockPos());
        if (t == null) return;
        List<String> l = new ArrayList<>();
        String use = mc.gameSettings.keyBindUseItem.getDisplayName(), hit = mc.gameSettings.keyBindAttack.getDisplayName();
        if (t instanceof Clipboard.Tile) l.add(Panel.tr("clipboard.copy_other_clipboard", use));
        else {
            if (com.electrifiedded.archaiclib.modern.value.ValueCopy.copy(t, r.sideHit).isEmpty()) return;
            l.add(Panel.tr("clipboard.to_copy", use));
            ItemStack s = mc.player.getHeldItemMainhand();
            if (s.hasTagCompound() && s.getTagCompound().hasKey("Copied") && com.electrifiedded.archaiclib.modern.value.ValueCopy.paste(mc.player, t, r.sideHit, s.getTagCompound().getCompoundTag("Copied"), true)) l.add(Panel.tr("clipboard.to_paste", hit));
        }
        l.add(0, TextFormatting.GOLD + Panel.tr("clipboard.actions"));
        int w = e.getResolution().getScaledWidth(), y = e.getResolution().getScaledHeight() - 75 - l.size() * 12;
        for (String s : l) { mc.fontRenderer.drawStringWithShadow(s, (w - mc.fontRenderer.getStringWidth(s)) / 2f, y, 0xFFFFFF); y += 12; }
    }
}
