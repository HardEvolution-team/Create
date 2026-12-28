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
import com.electrifiedded.archaiclib.modern.logistics.Stock;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.packages.*;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Packages, packagers, ports, chains, lamps, cloths and gauges. */
final class PackageRenderers {
    private PackageRenderers() {}
    private static PartialModel m(String s) { return PartialModel.of("create:block/" + s); }
    private static final Map<Item, PartialModel> BOXES = new HashMap<>(), RIGS = new HashMap<>();
    private static final PartialModel HATCH_OPEN = m("packager/hatch_open"), HATCH = m("packager/hatch_closed"), TRAY = m("packager/tray"), TRAY2 = m("repackager/tray"),
            BODY = m("package_frogport/body"), HEAD = m("package_frogport/head"), HEAD2 = m("package_frogport/head_goggles"), TONGUE = m("package_frogport/tongue"), FLAG = m("package_postbox/flag"),
            GUARD = m("chain_conveyor/guard"), WHEEL = m("chain_conveyor/wheel"), SHAFT = m("chain_conveyor/shaft"), TUBE = m("display_link/tube"), GLOW = m("display_link/glow"),
            PRICE_SIDE = m("table_cloth/price_tag_side"), PRICE_TOP = m("table_cloth/price_tag_top"), BULB = m("factory_gauge/bulb_light"), BULB_RED = m("factory_gauge/bulb_red"),
            PANEL = m("factory_gauge/panel"), PANEL_ON = m("factory_gauge/panel_with_bulb"), REFILL = m("factory_gauge/panel_restocker"), REFILL_ON = m("factory_gauge/panel_restocker_with_bulb");
    private static PartialModel[] four(String n) { PartialModel[] r = new PartialModel[4]; for (EnumFacing f : EnumFacing.HORIZONTALS) r[f.getHorizontalIndex()] = m("factory_gauge/connections/" + n + "_" + f.getName()); return r; }
    private static final PartialModel[] ARROWS = four("arrow"), LINES = four("line"), DOTS = four("dotted");
    private static final PartialModel[] CORNERS = {m("table_cloth/south_west"), m("table_cloth/north_west"), m("table_cloth/north_east"), m("table_cloth/south_east")};
    private static final ResourceLocation CHAIN = new ResourceLocation("archaiclib:textures/blocks/chain.png");
    private static final String MOVING = "create:block/factory_panel_connections_animated", STILL = "create:block/factory_panel_connections";

    static void install() {
        for (Box b : Box.ALL) { BOXES.put(b, PartialModel.of("create:item/" + b.getRegistryName().getPath())); RIGS.put(b, PartialModel.of("create:item/package/rigging_" + b.width + "x" + b.height)); }
        RenderingRegistry.registerEntityRenderingHandler(EntityBox.class, Boxes::new);
        ClientRegistry.bindTileEntitySpecialRenderer(BlockPackager.Tile.class, new Packager());
        ClientRegistry.bindTileEntitySpecialRenderer(PackagePort.Frog.class, new Frog());
        ClientRegistry.bindTileEntitySpecialRenderer(PackagePort.Mail.class, new Mail());
        ClientRegistry.bindTileEntitySpecialRenderer(ChainConveyor.Tile.class, new Chains());
        ClientRegistry.bindTileEntitySpecialRenderer(StockLink.Tile.class, new Link());
        ClientRegistry.bindTileEntitySpecialRenderer(Shop.ClothTile.class, new Cloth());
        ClientRegistry.bindTileEntitySpecialRenderer(FactoryGauge.Tile.class, new Gauge());
        for (Block b : AllContent.TABLE_CLOTHS) ModelWraps.add(b.getRegistryName().toString(), ClothModel::new);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(PackageRenderers.class);
    }
    @SubscribeEvent public static void textures(TextureStitchEvent.Pre e) { e.getMap().registerSprite(new ResourceLocation(MOVING)); }

    /** the corner of the block is at the origin */
    static void box(ItemStack s, boolean rig, IBlockState st) { PartialModel m = (rig ? RIGS : BOXES).get(s.getItem()); if (m != null && m.model() != null) RotorMesh.draw(m.model(), st); }
    private static void lit(boolean on, float[] was) { if (on) { was[0] = OpenGlHelper.lastBrightnessX; was[1] = OpenGlHelper.lastBrightnessY; OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240); } else OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, was[0], was[1]); }
    private static void light(net.minecraft.world.World w, BlockPos p) { int l = w.getCombinedLight(p, 0); OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, l & 65535, l >> 16); }
    /** adds the light of a lamp */
    private static void shine(PartialModel m, IBlockState s, float g) {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        GlStateManager.disableLighting();
        GlStateManager.color(g, g, g, 1);
        RotorMesh.draw(m.model(), s);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableLighting();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
    }

    private static final class Boxes extends net.minecraft.client.renderer.entity.Render<EntityBox> {
        Boxes(net.minecraft.client.renderer.entity.RenderManager m) { super(m); shadowSize = .5f; }
        @Override
        public void doRender(EntityBox e, double x, double y, double z, float yaw, float f) {
            if (e.getItem().isEmpty()) return;
            bindEntityTexture(e);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-yaw - 90, 0, 1, 0);
            GlStateManager.translate(-.5, 0, -.5);
            RenderHelper.enableStandardItemLighting();
            GlStateManager.enableRescaleNormal();
            box(e.getItem(), false, Blocks.STONE.getDefaultState());
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
            super.doRender(e, x, y, z, yaw, f);
        }
        @Override protected ResourceLocation getEntityTexture(EntityBox e) { return net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE; }
    }

    private static final class Packager extends PartRenderer<BlockPackager.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(BlockPackager.Tile t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING6).getOpposite();
            float yaw = f.getAxis().isHorizontal() ? -f.getHorizontalAngle() : 0, far = t.tray(partial) * .5f;
            Pose.pushMatrix();
            Pose.translate(f.getXOffset() * .49999f, f.getYOffset() * .49999f, f.getZOffset() * .49999f);
            turn(f.getAxis().isHorizontal() ? 180 - f.getHorizontalAngle() : 0, f == EnumFacing.UP ? 90 : f == EnumFacing.DOWN ? -90 : 0);
            draw(t.open() ? HATCH_OPEN : HATCH, s);
            Pose.popMatrix();
            Pose.translate(f.getXOffset() * far, f.getYOffset() * far, f.getZOffset() * far);
            Pose.pushMatrix();
            turn(yaw, 0);
            draw(t.joins() ? TRAY2 : TRAY, s);
            Pose.popMatrix();
            ItemStack b = t.shown();
            if (b.isEmpty()) return;
            Pose.translate(.5, .5 + 2 / 16., .5);
            Pose.rotate(yaw, 0, 1, 0);
            Pose.scale(1.49f, 1.49f, 1.49f);
            Pose.item(b, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIXED);
        }
    }

    private static final class Frog extends PartRenderer<PackagePort.Frog> {
        @Override protected boolean batched() { return true; }
        private static float pow(double a, int n) { return (float) Math.pow(a, n); }
        @Override
        protected void parts(PackagePort.Frog t, IBlockState s, float partial) {
            float yaw = t.turn(), pitch = 80, reach = 0, tongue = 0, open = 0;
            Vec3d to = t.target == null ? null : t.target.spot(t.getWorld(), t.getPos()), d = Vec3d.ZERO;
            if (to != null) {
                d = to.subtract(0, t.busy && t.out ? 0 : .75, 0).subtract(new Vec3d(t.getPos()).add(.5, .5, .5));
                tongue = (float) Math.toDegrees(MathHelper.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z) + 3 / 16.));
                reach = Math.max((float) d.length(), 1);
                pitch = MathHelper.clamp(tongue * 2, 60, 100);
            }
            if (t.busy) {
                float q = t.progressBefore + (t.progress - t.progressBefore) * partial, scale, at;
                if (t.out) {
                    at = (float) Math.max(reach * Math.min(1, (q - .25) * 3), reach * Math.max(0, 1 - pow((q - .25) * 4 - 1, 4)));
                    reach *= Math.max(0, 1 - pow((q * 1.25 - .25) * 4 - 1, 4));
                    open = Math.max(0, 1 - pow(q * 1.25 * 2 - 1, 4));
                    scale = .25f + q * .75f;
                } else {
                    reach *= pow(Math.max(0, 1 - q * 1.25), 5);
                    open = 1 - (float) MathHelper.clamp((q * q * 2.25 - .5) * 2, 0, 1);
                    scale = Math.max(.5f, 1 - q * 1.25f);
                    at = reach;
                }
                if (!t.moving.isEmpty() && scale >= .45f) {
                    Vec3d v = d.normalize().scale(at);
                    Pose.pushMatrix();
                    Pose.translate(v.x + .5, v.y + .5 + 3 / 16. - (t.out ? .75 : 0), v.z + .5);
                    Pose.scale(scale, scale, scale);
                    Pose.translate(-.5, -.5, -.5);
                    Pose.enableRescaleNormal();
                    box(t.moving, false, s);
                    if (t.out) box(t.moving, true, s);
                    Pose.disableRescaleNormal();
                    Pose.popMatrix();
                }
            } else {
                reach = 0;
                float a = t.expectsBefore + (t.expects - t.expectsBefore) * partial;
                open = a > 0 ? Math.max(0, 1 - pow(a * 1.25 * 2 - 1, 4)) : 0;
            }
            float mouth = t.mouthBefore + (t.mouth - t.mouthBefore) * partial;
            pitch = Math.max(pitch * open, mouth * 60);
            reach = Math.max(reach, mouth * .25f);
            turn(yaw, 0);
            draw(BODY, s);
            Pose.pushMatrix();
            Pose.translate(.5, 10 / 16., 11 / 16.);
            Pose.rotate(pitch, 1, 0, 0);
            Pose.translate(-.5, -10 / 16., -11 / 16.);
            draw(t.goggles ? HEAD2 : HEAD, s);
            Pose.popMatrix();
            Pose.translate(.5, 10 / 16., 11 / 16.);
            Pose.rotate(tongue, 1, 0, 0);
            Pose.scale(1, 1, reach / (7 / 16f));
            Pose.translate(-.5, -10 / 16., -11 / 16.);
            Pose.enableRescaleNormal();
            if (reach > .001f) draw(TONGUE, s);
            Pose.disableRescaleNormal();
        }
        @Override protected boolean quietExtras() { return false; }
        @Override protected void extras(PackagePort.Frog t, IBlockState s, double x, double y, double z, float partial) { name(this, t, x, y, z); }
        void plate(PackagePort.Tile t, double x, double y, double z) { setLightmapDisabled(true); drawNameplate((PackagePort.Frog) t, t.address, x, y, z, 12); setLightmapDisabled(false); }
        private static void name(Frog r, PackagePort.Tile t, double x, double y, double z) { RayTraceResult h = Minecraft.getMinecraft().objectMouseOver; if (!t.address.trim().isEmpty() && h != null && h.typeOfHit == RayTraceResult.Type.BLOCK && h.getBlockPos().equals(t.getPos())) r.plate(t, x, y, z); }
        @Override public boolean isGlobalRenderer(PackagePort.Frog t) { return t.busy; }
    }
    private static final class Mail extends PartRenderer<PackagePort.Mail> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(PackagePort.Mail t, IBlockState s, float partial) {
            float v = t.flagBefore + (t.flag - t.flagBefore) * partial, p = Math.min(v * 5, 1);
            p *= p;
            if (t.up && v > .2f) p += Math.sin((v - .2f) / .8f * 2 * Math.PI * 4) / 8 * (1 - v);
            turn(180 - s.getValue(ModernProps.FACING4).getHorizontalAngle(), 0);
            Pose.translate(0, 10 / 16., 2 / 16.);
            Pose.rotate(-p * 90, 1, 0, 0);
            Pose.translate(0, -10 / 16., -2 / 16.);
            draw(FLAG, s);
        }
        @Override protected boolean quietExtras() { return false; }
        @Override
        protected void extras(PackagePort.Mail t, IBlockState s, double x, double y, double z, float partial) {
            RayTraceResult h = Minecraft.getMinecraft().objectMouseOver;
            if (t.address.trim().isEmpty() || h == null || h.typeOfHit != RayTraceResult.Type.BLOCK || !h.getBlockPos().equals(t.getPos())) return;
            setLightmapDisabled(true);
            drawNameplate(t, t.address, x, y, z, 12);
            setLightmapDisabled(false);
        }
    }

    private static final class Chains extends KineticRenderer<ChainConveyor.Tile> {
        @Override
        protected void parts(ChainConveyor.Tile t, IBlockState s, float partial) {
            float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
            BlockPos p = t.getPos();
            turn(SHAFT.model(), s, Axis.Y, angle(t, s, Axis.Y, 1, partial), EnumFacing.UP, true);
            RotorMesh.draw(WHEEL.model(), s);
            for (ChainConveyor.Load l : t.loop) load(t, l, s, p, partial);
            for (List<ChainConveyor.Load> q : t.moving.values()) for (ChainConveyor.Load l : q) load(t, l, s, p, partial);
            float time = t.speed() == 0 ? 0 : (float) (com.electrifiedded.archaiclib.modern.kinetics.client.KineticClock.time(partial) * Math.abs(t.speed()) / 360 % 1);
            for (BlockPos w : t.ways) {
                ChainConveyor.Path c = t.path(w);
                if (c == null) continue;
                Vec3d d = c.to.subtract(c.from);
                float yaw = (float) Math.toDegrees(MathHelper.atan2(d.x, d.z)), pitch = (float) Math.toDegrees(MathHelper.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
                GlStateManager.pushMatrix();
                GlStateManager.translate(.5, .5, .5);
                GlStateManager.rotate(yaw, 0, 1, 0);
                GlStateManager.translate(-.5, -.5, -.5);
                RotorMesh.draw(GUARD.model(), s);
                GlStateManager.popMatrix();
                GlStateManager.pushMatrix();
                GlStateManager.translate(c.from.x - p.getX(), c.from.y - p.getY(), c.from.z - p.getZ());
                GlStateManager.rotate(yaw, 0, 1, 0);
                GlStateManager.rotate(90 - pitch, 1, 0, 0);
                GlStateManager.rotate(45, 0, 1, 0);
                Vec3d eye = Minecraft.getMinecraft().player.getPositionVector();
                chain(t.getWorld(), p, p.add(w), time - .5f, c.length, eye.squareDistanceTo(new Vec3d(p).add(w.getX() / 2., w.getY() / 2., w.getZ() / 2.)) > 48 * 48);
                GlStateManager.popMatrix();
            }
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        }
        private static void chain(net.minecraft.world.World w, BlockPos a, BlockPos b, float move, float length, boolean far) {
            int la = w.getCombinedLight(a, 0), lb = w.isBlockLoaded(b) ? w.getCombinedLight(b, 0) : la;
            float r = far ? 1 / 16f : 1.5f / 16, v0 = far ? 0 : move, v1 = far ? 1 / 16f : length + move, u0 = far ? 3 / 16f : 0, u1 = far ? 4 / 16f : 3 / 16f, o = far ? 0 : 3 / 16f;
            Minecraft.getMinecraft().getTextureManager().bindTexture(CHAIN);
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableAlpha();
            BufferBuilder q = Tessellator.getInstance().getBuffer();
            q.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.BLOCK);
            for (int i = 0; i < 2; i++) {
                double x0 = i == 0 ? 0 : r, z0 = i == 0 ? r : 0, x1 = -x0, z1 = -z0;
                float m = u0 + i * o, n = u1 + i * o;
                q.pos(x0, length, z0).color(255, 255, 255, 255).tex(n, v0).lightmap(lb >> 16 & 65535, lb & 65535).endVertex();
                q.pos(x0, 0, z0).color(255, 255, 255, 255).tex(n, v1).lightmap(la >> 16 & 65535, la & 65535).endVertex();
                q.pos(x1, 0, z1).color(255, 255, 255, 255).tex(m, v1).lightmap(la >> 16 & 65535, la & 65535).endVertex();
                q.pos(x1, length, z1).color(255, 255, 255, 255).tex(m, v0).lightmap(lb >> 16 & 65535, lb & 65535).endVertex();
            }
            Tessellator.getInstance().draw();
            GlStateManager.enableCull();
            GlStateManager.enableLighting();
            Minecraft.getMinecraft().getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
        }
        private static Vec3d mix(Vec3d a, Vec3d b, float f) { return a.add(b.subtract(a).scale(f)); }
        private static void load(ChainConveyor.Tile t, ChainConveyor.Load l, IBlockState s, BlockPos p, float f) {
            ChainConveyor.Load.Swing w = ChainConveyor.Tile.SWINGS.get(l.id);
            if (w == null || w.before == null || w.toBefore == null) return;
            Vec3d at = mix(w.before, w.at, f), to = mix(w.toBefore, w.to, f), d = to.add(0, .5, 0).subtract(at);
            float yaw = w.yawBefore + MathHelper.wrapDegrees(w.yaw - w.yawBefore) * f, a = (float) Math.toRadians(-yaw);
            double dx = d.x * Math.cos(a) + d.z * Math.sin(a), dz = d.z * Math.cos(a) - d.x * Math.sin(a);
            float rz = MathHelper.clamp(MathHelper.wrapDegrees((float) Math.toDegrees(MathHelper.atan2(-dx, d.y))) / 2, -25, 25), rx = MathHelper.clamp(MathHelper.wrapDegrees((float) Math.toDegrees(MathHelper.atan2(dz, d.y))) / 2, -25, 25);
            light(t.getWorld(), new BlockPos(at));
            for (int i = 0; i < 2; i++) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(to.x - p.getX(), to.y - p.getY() + 10 / 16., to.z - p.getZ());
                GlStateManager.rotate(yaw, 0, 1, 0);
                GlStateManager.rotate(rz, 0, 0, 1);
                GlStateManager.rotate(rx, 1, 0, 0);
                if (i == 0 && w.flipped) GlStateManager.rotate(180, 0, 1, 0);
                GlStateManager.translate(-.5, -((Box) l.box.getItem()).hook / 16. - 1 / 16., -.5);
                box(l.box, i == 0, s);
                GlStateManager.popMatrix();
            }
        }
        @Override public boolean isGlobalRenderer(ChainConveyor.Tile t) { return true; }
    }

    private static final class Link extends PartRenderer<StockLink.Tile> {
        @Override
        protected void parts(StockLink.Tile t, IBlockState s, float partial) {
            float g = t.glowBefore + (t.glow - t.glowBefore) * partial;
            if (g < .125f) return;
            ModernProps.AttachFace f = s.getValue(ModernProps.FACE);
            boolean wall = f == ModernProps.AttachFace.WALL;
            turn(-s.getValue(ModernProps.FACING4).getHorizontalAngle() + (f == ModernProps.AttachFace.CEILING ? 180 : 0), f == ModernProps.AttachFace.CEILING ? 180 : wall ? 90 : 0);
            GlStateManager.translate((wall ? 11 : 5) / 16f, 6 / 16f, (wall ? 5 : 11) / 16f);
            float[] was = new float[2];
            lit(true, was);
            draw(TUBE, s);
            shine(GLOW, s, (float) (1 - 2 * Math.pow(Math.min(g, 1) - .75, 2)));
            lit(false, was);
        }
    }

    private static final class ClothModel extends net.minecraftforge.client.model.BakedModelWrapper<net.minecraft.client.renderer.block.model.IBakedModel> {
        private List<List<net.minecraft.client.renderer.block.model.BakedQuad>> corners;
        ClothModel(net.minecraft.client.renderer.block.model.IBakedModel m) { super(m); }
        @Override public boolean isAmbientOcclusion(IBlockState s) { return false; }
        @Override
        public List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(IBlockState s, EnumFacing side, long rand) {
            if (!(s instanceof com.electrifiedded.archaiclib.modern.block.PlacedState)) return super.getQuads(s, side, rand);
            com.electrifiedded.archaiclib.modern.block.PlacedState p = (com.electrifiedded.archaiclib.modern.block.PlacedState) s;
            List<net.minecraft.client.renderer.block.model.BakedQuad> l = super.getQuads(p.plain, side, rand);
            if (side == null || side.getAxis() == Axis.Y || Shop.Cloth.hidden(p.world, p.pos, side.rotateY())) return l;
            l = new ArrayList<>(l);
            l.addAll(corners().get(side.getHorizontalIndex()));
            return l;
        }
        private synchronized List<List<net.minecraft.client.renderer.block.model.BakedQuad>> corners() {
            if (corners != null) return corners;
            List<List<net.minecraft.client.renderer.block.model.BakedQuad>> r = new ArrayList<>();
            net.minecraft.client.renderer.texture.TextureAtlasSprite to = originalModel.getParticleTexture();
            for (PartialModel m : CORNERS) {
                List<net.minecraft.client.renderer.block.model.BakedQuad> l = new ArrayList<>();
                if (m.model() != null) for (net.minecraft.client.renderer.block.model.BakedQuad q : m.model().getQuads(null, null, 0)) l.add(new net.minecraft.client.renderer.block.model.BakedQuadRetextured(q, to));
                r.add(l);
            }
            return corners = r;
        }
    }
    private static final class Cloth extends PartRenderer<Shop.ClothTile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(Shop.ClothTile t, IBlockState s, float partial) {
            float yaw = 180 - t.facing.getHorizontalAngle();
            List<ItemStack> l = t.shown();
            turn(yaw, 0);
            if (t.isShop()) draw(t.flat ? PRICE_TOP : PRICE_SIDE, s);
            for (int i = 0; i < l.size(); i++) {
                float a = i * 360f / l.size() + 45;
                Pose.pushMatrix();
                Pose.translate(.5, 3 / 16., .5);
                if (l.size() > 1) { Pose.rotate(a, 0, 1, 0); Pose.translate(0, i % 2 == 0 ? -.005 : 0, 5 / 16.); Pose.rotate(-a, 0, 1, 0); }
                if (!Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getItemModel(l.get(i)).isGui3d()) Pose.rotate(-yaw + 180, 0, 1, 0);
                LyingItems.draw(l.get(i), 0, new Random(0), t.getPos().getX() + .5, t.getPos().getZ() + .5);
                Pose.popMatrix();
            }
        }
        @Override protected void extras(Shop.ClothTile t, IBlockState s, double x, double y, double z, float partial) { com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient.drawItems(t, x, y, z); }
    }

    private static final class Gauge extends PartRenderer<FactoryGauge.Tile> {
        @Override
        protected void parts(FactoryGauge.Tile t, IBlockState s, float partial) {
            turn(FactoryGauge.yaw(s), FactoryGauge.pitch(s));
            turn(180, 0);
            for (FactoryGauge.Panel p : t.panels) {
                if (!p.active) continue;
                GlStateManager.pushMatrix();
                GlStateManager.translate(FactoryGauge.slotX(p.slot) * .5, 0, FactoryGauge.slotY(p.slot) * .5);
                boolean on = p.count > 0;
                draw(t.refills ? on ? REFILL_ON : REFILL : on ? PANEL_ON : PANEL, s);
                float g = p.glowBefore + (p.glow - p.glowBefore) * partial;
                if (on) {
                    PartialModel b = p.paused || p.noAddress() ? BULB_RED : BULB;
                    float[] was = new float[2];
                    GlStateManager.enableBlend();
                    if (g > .125f) lit(true, was);
                    draw(b, s);
                    GlStateManager.disableBlend();
                    if (g > .125f) { shine(b, s, .78f * MathHelper.clamp((float) (1 - 2 * Math.pow(g - .75, 2)), 0, 1)); lit(false, was); }
                }
                for (FactoryGauge.Arrow a : p.inputs.values()) path(t, p, a, s, g);
                for (FactoryGauge.Arrow a : p.links.values()) path(t, p, a, s, g);
                GlStateManager.popMatrix();
            }
        }
        private static void path(FactoryGauge.Tile t, FactoryGauge.Panel p, FactoryGauge.Arrow a, IBlockState s, float g) {
            net.minecraft.world.World w = t.getWorld();
            TileEntity q = p.links.containsValue(a) && w.isBlockLoaded(a.from.pos) ? w.getTileEntity(a.from.pos) : null;
            FactoryGauge.Partner l = q instanceof FactoryGauge.Partner ? (FactoryGauge.Partner) q : null;
            boolean back = l != null && !l.gaugeReads(), dots = l != null && l.gaugeDisplay(), moves = false;
            int c;
            float up;
            if (dots) { c = 0x3C9852; up = 0; }
            else if (l != null) { c = back ? p.count == 0 ? 0x888898 : p.satisfied ? 0xEF0000 : 0x580101 : p.paused ? 0xEF0000 : 0x580101; up = .5f; }
            else {
                c = p.color();
                up = 1 + (p.promised ? 1 : p.satisfied ? 0 : 2);
                if (!p.paused && !p.waiting && g > 0 && !p.satisfied) { float f = 1 - (1 - g) * (1 - g); c = mix(c, a.ok ? 0xEAF2EC : 0xE5654B, f); if (!p.promised) up += (a.ok ? 1 : 2) * f; }
                moves = !p.noAddress() && !p.waiting && !p.satisfied && !p.paused;
            }
            net.minecraft.client.renderer.texture.TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
            net.minecraft.client.renderer.texture.TextureAtlasSprite from = map.getAtlasSprite(STILL), to = map.getAtlasSprite(MOVING);
            // the moving picture has its own place in the atlas
            if (moves) { GlStateManager.matrixMode(5890); GlStateManager.pushMatrix(); GlStateManager.translate(to.getMinU() - from.getMinU(), to.getMinV() - from.getMinV(), 0); GlStateManager.matrixMode(5888); }
            color(c);
            float x = .25f, z = .25f;
            List<EnumFacing> path = a.path(w, s, p.spot());
            for (int i = 0; i < path.size(); i++) {
                EnumFacing d = path.get(i);
                if (!back) { x += d.getXOffset() * .5f; z += d.getZOffset() * .5f; }
                GlStateManager.pushMatrix();
                GlStateManager.translate(x, (up + d.getHorizontalIndex() % 2 * .125f) / 512, z);
                draw((dots ? DOTS : i == (back ? path.size() - 1 : 0) ? ARROWS : LINES)[(back ? d : d.getOpposite()).getHorizontalIndex()], s);
                GlStateManager.popMatrix();
                if (back) { x += d.getXOffset() * .5f; z += d.getZOffset() * .5f; }
            }
            if (moves) { GlStateManager.matrixMode(5890); GlStateManager.popMatrix(); GlStateManager.matrixMode(5888); }
            GlStateManager.color(1, 1, 1, 1);
        }
        @Override protected void extras(FactoryGauge.Tile t, IBlockState s, double x, double y, double z, float partial) { com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient.drawItems(t, x, y, z); }
    }
}
