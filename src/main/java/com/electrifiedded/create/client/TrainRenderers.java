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
import net.minecraft.client.renderer.entity.*;

/** Rails in bends, bogeys, carriages, stations, signals. */
final class TrainRenderers {
    private TrainRenderers() {}
    private static PartialModel m(String s) { return PartialModel.of("create:block/" + s); }
    private static final PartialModel TIE = m("track/tie"), LEFT = m("track/segment_left"), RIGHT = m("track/segment_right"),
            BEAM = m("metal_girder/segment_middle"), BEAM_TOP = m("metal_girder/segment_top"), BEAM_BOTTOM = m("metal_girder/segment_bottom"),
            FRAME = m("track/bogey/bogey_frame"), WHEELS = m("track/bogey/bogey_wheel"), PIN = m("track/bogey/bogey_drive_wheel_pin"), PISTON = m("track/bogey/bogey_drive_piston"),
            DRIVE = m("track/bogey/bogey_drive"), BIG_WHEELS = m("track/bogey/bogey_drive_wheel"), DRIVE_BELT = m("track/bogey/bogey_drive_belt"), SHAFT = m("shaft"),
            HEAD = m("track/bogey/coupling_head"), CABLE = m("track/bogey/coupling_cable"), COVER = m("controls/train/cover"), LEVER = m("controls/train/lever"),
            FLAG_ON = m("track_station/flag_on"), FLAG_OFF = m("track_station/flag_off"), FLAG_ASSEMBLE = m("track_station/flag_assemble"),
            LAMP_ON = m("track_signal/indicator_on"), LAMP_OFF = m("track_signal/indicator_off"),
            AT_STATION = m("track_overlay/station"), AT_SIGNAL = m("track_overlay/signal"), AT_DUAL = m("track_overlay/signal_dual"), AT_OBSERVER = m("track_overlay/observer"), BUILDING = m("track_overlay/assembling");

    static void install() {
        ModelSprites.stitchTall("create:block/bogey/belt_scroll");
        ClientRegistry.bindTileEntitySpecialRenderer(BlockTrack.Tile.class, new Tracks());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockBogey.Tile.class, new Bogeys());
        ClientRegistry.bindTileEntitySpecialRenderer(Station.Tile.class, new Stations());
        ClientRegistry.bindTileEntitySpecialRenderer(TrackSignal.Tile.class, new Signals());
        ClientRegistry.bindTileEntitySpecialRenderer(TrackObserver.Tile.class, new Observers());
        RenderingRegistry.registerEntityRenderingHandler(EntityCarriage.class, Carriages::new);
        net.minecraft.client.renderer.block.statemap.StateMapperBase same = new net.minecraft.client.renderer.block.statemap.StateMapperBase() {
            @Override protected net.minecraft.client.renderer.block.model.ModelResourceLocation getModelResourceLocation(IBlockState s) {
                return new net.minecraft.client.renderer.block.model.ModelResourceLocation(new ResourceLocation(Reference.MOD_ID, "track"), "shape=" + s.getValue(BlockTrack.SHAPE).getName());
            }
        };
        for (Block b : new Block[]{BlockTrack.PLAIN, BlockTrack.TURN, BlockTrack.PORTAL}) com.electrifiedded.archaiclib.modern.client.StateMappers.set(b, same);
        com.electrifiedded.archaiclib.modern.client.StateMappers.set(AllTrains.FAKE_TRACK, b -> Collections.emptyMap());
        ModelWraps.add("create:track", Tilted::new);
    }

    /** a straight rail between two slopes leans with them */
    private static final class Tilted extends net.minecraftforge.client.model.BakedModelWrapper<net.minecraft.client.renderer.block.model.IBakedModel> {
        Tilted(net.minecraft.client.renderer.block.model.IBakedModel m) { super(m); }
        @Override
        public List<net.minecraft.client.renderer.block.model.BakedQuad> getQuads(@Nullable IBlockState s, @Nullable EnumFacing side, long rand) {
            List<net.minecraft.client.renderer.block.model.BakedQuad> l = super.getQuads(s, side, rand);
            if (l.isEmpty() || !(s instanceof com.electrifiedded.archaiclib.modern.block.PlacedState)) return l;
            com.electrifiedded.archaiclib.modern.block.PlacedState at = (com.electrifiedded.archaiclib.modern.block.PlacedState) s;
            BlockTrack.Tile t = BlockTrack.at(at.world, at.pos);
            if (t == null || t.tilt == null) return l;
            RailShape r = s.getValue(BlockTrack.SHAPE);
            double h = r == RailShape.PD ? 45 : r == RailShape.ZO ? 90 : r == RailShape.ND ? 135 : 0, off = r == RailShape.ND || r == RailShape.PD ? (Math.sqrt(2) - 1) / 2 : 0;
            Rot a = Rot.of(EnumFacing.Axis.Y, h), z = Rot.of(EnumFacing.Axis.Z, Math.abs(t.tilt)), b = Rot.of(EnumFacing.Axis.Y, -h + (t.tilt < 0 ? 180 : 0));
            List<net.minecraft.client.renderer.block.model.BakedQuad> n = new ArrayList<>(l.size());
            for (net.minecraft.client.renderer.block.model.BakedQuad q : l) {
                int[] d = q.getVertexData().clone();
                int w = q.getFormat().getIntegerSize();
                for (int i = 0; i < 4; i++) {
                    Vec3d v = new Vec3d(Float.intBitsToFloat(d[i * w]), Float.intBitsToFloat(d[i * w + 1]) - .25, Float.intBitsToFloat(d[i * w + 2]));
                    v = z.turn(a.turn(v.subtract(.5, .5, .5)).add(.5 + off, .5, .5)).subtract(off, 0, 0);
                    v = b.turn(v.subtract(.5, .5, .5)).add(.5, .75, .5);
                    d[i * w] = Float.floatToRawIntBits((float) v.x);
                    d[i * w + 1] = Float.floatToRawIntBits((float) v.y);
                    d[i * w + 2] = Float.floatToRawIntBits((float) v.z);
                }
                n.add(new net.minecraft.client.renderer.block.model.BakedQuad(d, q.getTintIndex(), q.getFace(), q.getSprite(), q.shouldApplyDiffuseLighting(), q.getFormat()));
            }
            return n;
        }
    }

    // ---- bends ----

    private static final class Mesh { int list = -1, light, checked = -100; Object of; }
    private static final Map<Curve, Mesh> MESHES = new IdentityHashMap<>();
    static void sweep(@Nullable net.minecraft.world.World w) {
        if (MESHES.isEmpty()) return;
        MESHES.entrySet().removeIf(e -> {
            Curve c = e.getKey();
            BlockTrack.Tile t = w == null ? null : BlockTrack.at(w, c.ends[0]);
            if (t != null && t.curves.get(c.target()) == c) return false;
            if (e.getValue().list >= 0) GLAllocation.deleteDisplayLists(e.getValue().list);
            return true;
        });
    }
    private static int now() { return Minecraft.getMinecraft().player == null ? 0 : Minecraft.getMinecraft().player.ticksExisted; }
    private static int light(net.minecraft.world.World w, Vec3d v) { return w.getCombinedLight(new BlockPos(v.x, v.y + .5, v.z), 0); }
    private static void piece(PartialModel m, IBlockState s, Vec3d from, Vec3d to, Vec3d up, double x, double y, double z, double stretch) {
        Vec3d d = to.subtract(from);
        float[] a = RailMath.angles(up, d);
        GlStateManager.pushMatrix();
        GlStateManager.translate(from.x, from.y, from.z);
        GlStateManager.rotate(a[0], 0, 1, 0);
        GlStateManager.rotate(a[1], 1, 0, 0);
        GlStateManager.rotate(a[2], 0, 0, 1);
        GlStateManager.translate(x, y, z);
        if (stretch > 0) GlStateManager.scale(1, 1, d.length() * stretch);
        RotorMesh.draw(m.model(), s);
        GlStateManager.popMatrix();
    }
    static void curve(net.minecraft.world.World w, Curve c, IBlockState s) {
        Mesh m = MESHES.computeIfAbsent(c, k -> new Mesh());
        if (Math.abs(now() - m.checked) > 20 || m.of != TIE.model()) {
            m.checked = now();
            int l = 1;
            for (int i = 0, n = c.segments(); i <= n; i++) l = l * 31 + light(w, c.at(c.t(i)));
            if (l != m.light || m.of != TIE.model()) { m.light = l; m.of = TIE.model(); compile(m, w, c, s); }
        }
        GlStateManager.callList(m.list);
    }
    private static void compile(Mesh m, net.minecraft.world.World w, Curve c, IBlockState s) {
        // their own lists must be there before this one is written
        GlStateManager.pushMatrix();
        GlStateManager.scale(0, 0, 0);
        for (PartialModel p : new PartialModel[]{TIE, LEFT, RIGHT, BEAM, BEAM_TOP, BEAM_BOTTOM}) RotorMesh.draw(p.model(), s);
        GlStateManager.popMatrix();
        if (m.list < 0) m.list = GLAllocation.generateDisplayLists(1);
        GlStateManager.glNewList(m.list, org.lwjgl.opengl.GL11.GL_COMPILE);
        Vec3d o = new Vec3d(c.ends[0]).subtract(0, 3 / 16., 0), p0 = null, side0 = null, up0 = null;
        int n = c.segments();
        for (int i = 0; i <= n; i++) {
            double t = c.t(i);
            Vec3d p = c.at(t).subtract(o), side = c.side(t), up = c.normal(t);
            if (p0 != null) {
                boolean end = i == n;
                int l = light(w, p.add(o));
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, l & 0xffff, l >> 16);
                Vec3d face = c.ahead(t).crossProduct(side);
                double y = -2 / 16. - 1 / 256.;
                piece(TIE, s, p0, p, face, -.5, y, 0, 0);
                for (int k = 1; k > -2; k -= 2) piece(k == 1 ? LEFT : RIGHT, s, p0.add(side0.scale(.965 * k)), p.add(side.scale(.965 * k)), face, 0, y, -1 / 32., end ? 2.2 : 2.1);
                if (c.girder) {
                    double g = 2 / 16. + (i % 2 == 0 ? 1 : -1) / 2048. - 1 / 1024.;
                    for (int k = 1; k > -2; k -= 2) {
                        Vec3d a = p0.add(side0.scale(k)).add(up0.scale(-.5)), b = p.add(side.scale(k)).add(up.scale(-.5)), a2 = a.add(up0.scale(-10 / 16.)), b2 = b.add(up.scale(-10 / 16.));
                        double q = end ? 2.3 : 2.2;
                        piece(BEAM, s, a.add(a2).scale(.5), b.add(b2).scale(.5), face, 0, g, -1 / 32., q);
                        piece(BEAM_TOP, s, a, b, face, 0, g, -1 / 32., q);
                        piece(BEAM_BOTTOM, s, a2, b2, face, 0, g, -1 / 32., q);
                    }
                }
            }
            p0 = p; side0 = side; up0 = up;
        }
        GlStateManager.glEndList();
    }
    private static final class Tracks extends PartRenderer<BlockTrack.Tile> {
        @Override
        protected void parts(BlockTrack.Tile t, IBlockState s, float partial) {
            float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
            for (Curve c : t.curves.values()) if (c.primary) curve(t.getWorld(), c, s);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
        }
        @Override public boolean isGlobalRenderer(BlockTrack.Tile t) { return true; }
    }

    // ---- marks on rails ----

    /** in the coordinates of the rail's block */
    static void mark(PartialModel m, net.minecraft.world.World w, BlockPos p, boolean front, @Nullable BlockPos curve, int segment, float scale) {
        IBlockState s = w.getBlockState(p);
        if (!BlockTrack.is(s)) return;
        RailShape r = s.getValue(BlockTrack.SHAPE);
        BlockTrack.Tile t = BlockTrack.at(w, p);
        Pose.pushMatrix();
        if (curve != null) {
            Curve c = t == null ? null : t.curves.get(curve);
            if (c == null) { Pose.popMatrix(); return; }
            double n = Math.floor(c.length() * 2);
            int i = segment + 1;
            Vec3d v = c.at(i / n).subtract(RailMath.floor(p));
            float[] a = RailMath.angles(c.normal(i / n), c.at(Math.min(1, (i + 1) / n)).subtract(c.at((i - 1) / n)));
            Pose.translate(v.x, v.y - .25, v.z);
            around(a[0], a[1]);
            Pose.translate(0, .25, 0);
            if (!front) around(180, 0);
        } else {
            Vec3d d = r.axes.get(0).scale(front ? 1 : -1).normalize();
            float[] a = RailMath.angles(r.normal, d);
            around(a[0], a[1]);
            if (d.y != 0) Pose.translate(0, 7 / 16., (front ? 1 : -1) * 2.5 / 16);
            if (t != null && t.tilt != null) {
                double y = 0;
                for (Curve c : t.curves.values()) y += c.starts[0].y - p.getY();
                around(0, (float) ((front ? -1 : 1) * t.tilt));
                Pose.translate(0, y / 2, 0);
            }
        }
        Pose.translate(.5, 0, .5);
        Pose.scale(scale, scale, scale);
        Pose.translate(-.5, 0, -.5);
        RotorMesh.draw(m.model(), s);
        Pose.popMatrix();
    }
    private static void around(float yaw, float pitch) {
        Pose.translate(.5, .5, .5);
        Pose.rotate(yaw, 0, 1, 0);
        Pose.rotate(pitch, 1, 0, 0);
        Pose.translate(-.5, -.5, -.5);
    }
    static PartialModel markOf(ItemStack s) { Class<?> k = ((ItemRailTarget) s.getItem()).kind(); return k == Station.Point.class ? AT_STATION : k == SignalPoint.class ? AT_SIGNAL : AT_OBSERVER; }
    private static void mark(PartialModel m, TileEntity at, RailTarget t) {
        if (!t.valid()) return;
        BlockPos r = t.railPos(), d = r.subtract(at.getPos());
        float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
        int l = at.getWorld().getCombinedLight(r, 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, l & 0xffff, l >> 16);
        Pose.pushMatrix();
        Pose.translate(d.getX(), d.getY(), d.getZ());
        mark(m, at.getWorld(), r, t.front, t.curve == null ? null : at.getPos().add(t.curve), t.segment, 1);
        Pose.popMatrix();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
    }
    private static final class Signals extends PartRenderer<TrackSignal.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TrackSignal.Tile t, IBlockState s, float partial) {
            boolean red = t.state == SignalPoint.State.RED || t.state == SignalPoint.State.INVALID && now() % 40 < 3;
            float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
            if (red) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            draw(red ? LAMP_ON : LAMP_OFF, s);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
            if (t.overlay != 0) mark(t.overlay == 2 ? AT_DUAL : AT_SIGNAL, t, t.target);
        }
        @Override public boolean isGlobalRenderer(TrackSignal.Tile t) { return true; }
    }
    private static final class Observers extends PartRenderer<TrackObserver.Tile> {
        @Override protected boolean batched() { return true; }
        @Override protected void parts(TrackObserver.Tile t, IBlockState s, float partial) { mark(AT_OBSERVER, t, t.target); }
        @Override public boolean isGlobalRenderer(TrackObserver.Tile t) { return true; }
    }

    private static final class Stations extends PartRenderer<Station.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(Station.Tile t, IBlockState s, float partial) {
            RailShape r = t.target.valid() ? t.target.shape() : null;
            if (r == null) { flag(t, s, partial, null, false); return; }
            BlockPos d = t.target.railPos().subtract(t.getPos());
            Vec3d a = r.axes.get(0).scale(t.target.front ? 1 : -1);
            EnumFacing f = EnumFacing.getFacingFromVector((float) a.x, 0, (float) a.z), side = f.rotateY();
            flag(t, s, partial, f, d.getX() * side.getXOffset() + d.getZ() * side.getZOffset() > 0);
            if (!t.isAssembling()) { mark(AT_STATION, t, t.target); return; }
            EnumFacing go = t.along();
            if (go == null || t.length < 1) return;
            float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            for (int i = 0; i < t.length; i++) {
                boolean there = t.at.contains(i);
                if (!there && !t.fits(i)) continue;
                Pose.pushMatrix();
                Pose.translate(d.getX() + go.getXOffset() * (i + 1), d.getY(), d.getZ() + go.getZOffset() * (i + 1));
                around(-go.getHorizontalAngle(), 0);
                color(there ? 0xCAFF96 : 0x96B5FF);
                draw(BUILDING, s);
                Pose.popMatrix();
            }
            color(0xFFFFFF);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
        }
        private static void flag(Station.Tile t, IBlockState s, float partial, @Nullable EnumFacing f, boolean flip) {
            if (f == null) return;
            float v = t.flagBefore + (t.flag - t.flagBefore) * partial, up = Math.min(v * 5, 1);
            up *= up;
            if (t.flag > t.flagBefore || v == 1) {
                float w = (v - .2f) / .8f;
                if (v > .2f && v < 1) up += MathHelper.sin(w * 8 * (float) Math.PI) / 8 / Math.max(1, 8 * w);
            }
            Pose.pushMatrix();
            around(-f.getHorizontalAngle() - 90, 0);
            Pose.translate(1 / 512., 9.5 / 16, flip ? 14 / 16. - 1 / 512. : 2 / 16. + 1 / 512.);
            Pose.rotate((flip ? 1 : -1) * (up * 90 + 270), 1, 0, 0);
            Pose.translate(.5 / 16, 0, 0);
            Pose.rotate(flip ? 0 : 180, 0, 1, 0);
            Pose.translate(-.5 / 16, 0, 0);
            draw(t.isAssembling() ? FLAG_ASSEMBLE : v > .75f ? FLAG_ON : FLAG_OFF, s);
            Pose.popMatrix();
        }
        @Override public boolean isGlobalRenderer(Station.Tile t) { return true; }
    }

    // ---- bogeys ----

    /** under the middle of its block, along z */
    static void bogey(boolean large, double way, IBlockState s) {
        float a = (float) (360 * way / (2 * Math.PI * (large ? 12.5 : 6.5) / 16) % 360);
        for (int i = 0; i < 2; i++) shaft(s, -.5, .25, -i, a, false);
        if (!large) {
            Pose.pushMatrix();
            Pose.scale(1 - 1 / 512., 1 - 1 / 512., 1 - 1 / 512.);
            RotorMesh.draw(FRAME.model(), s);
            Pose.popMatrix();
            for (int i = -1; i < 2; i += 2) wheel(WHEELS, s, 12 / 16., i, a, 0);
            return;
        }
        for (int i = 0; i < 2; i++) shaft(s, -.5, .25, .5 - 2 * i, a, true);
        RotorMesh.draw(DRIVE.model(), s);
        double roll = 5 / 16. * Math.toRadians(a);
        Pose.pushMatrix();
        Pose.scale(1 - 1 / 512., 1 - 1 / 512., 1 - 1 / 512.);
        ModelSprites.moved(ModelSprites.sprite("create:block/bogey/belt"), ModelSprites.sprite("create:block/bogey/belt_scroll"), 0, (roll - Math.floor(roll)) * .5, () -> RotorMesh.draw(DRIVE_BELT.model(), s));
        Pose.popMatrix();
        Pose.pushMatrix();
        Pose.translate(0, 0, Math.sin(Math.toRadians(a)) / 4);
        RotorMesh.draw(PISTON.model(), s);
        Pose.popMatrix();
        wheel(BIG_WHEELS, s, 1, 0, a, 0);
        Pose.pushMatrix();
        Pose.translate(0, 1, 0);
        Pose.rotate(a, 1, 0, 0);
        Pose.translate(0, .25, 0);
        Pose.rotate(-a, 1, 0, 0);
        RotorMesh.draw(PIN.model(), s);
        Pose.popMatrix();
    }
    private static void wheel(PartialModel m, IBlockState s, double y, double z, float a, double off) {
        Pose.pushMatrix();
        Pose.translate(0, y, z);
        Pose.rotate(a, 1, 0, 0);
        RotorMesh.draw(m.model(), s);
        Pose.popMatrix();
    }
    private static void shaft(IBlockState s, double x, double y, double z, float a, boolean across) {
        Pose.pushMatrix();
        Pose.translate(x + .5, y + .5, z + .5);
        if (across) { Pose.rotate(a, 1, 0, 0); Pose.rotate(90, 0, 0, 1); }
        else { Pose.rotate(a, 0, 0, 1); Pose.rotate(90, 1, 0, 0); }
        Pose.translate(-.5, -.5, -.5);
        RotorMesh.draw(SHAFT.model(), s);
        Pose.popMatrix();
    }
    private static final class Bogeys extends PartRenderer<BlockBogey.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(BlockBogey.Tile t, IBlockState s, float partial) {
            Pose.translate(.5, -1 - 1 / 128., .5);
            if (s.getValue(com.electrifiedded.archaiclib.modern.block.ModernProps.HORIZONTAL_AXIS) == EnumFacing.Axis.X) Pose.rotate(90, 0, 1, 0);
            bogey(((BlockBogey) s.getBlock()).large, t.wayBefore + (t.way - t.wayBefore) * partial, s);
        }
    }

    // ---- carriages ----

    static Vec3d under(EntityCarriage e, int i, float partial) {
        EntityCarriage.Body b = e.body();
        int n = i * b.spacing();
        return e.toWorld(new Vec3d(.5 + b.along.getXOffset() * n, 0, .5 + b.along.getZOffset() * n), partial);
    }
    static Vec3d axle(EntityCarriage e, int i, float partial) {
        Vec3d d = e.axlesBefore[i].lengthSquared() < 1e-6 ? e.axles[i] : RailMath.lerp(partial, e.axlesBefore[i], e.axles[i]);
        return d.lengthSquared() < 1e-6 ? new Vec3d(e.body().along.getDirectionVec()).scale(-1) : d.normalize();
    }
    static final class Carriages extends RenderContraption {
        Carriages(RenderManager m) { super(m); }
        @Override
        public boolean shouldRender(EntityContraption e, net.minecraft.client.renderer.culling.ICamera c, double x, double y, double z) { return super.shouldRender(e, c, x, y, z); }
        @Override
        public void doRender(EntityContraption c, double x, double y, double z, float yaw, float partial) {
            super.doRender(c, x, y, z, yaw, partial);
            EntityCarriage e = (EntityCarriage) c;
            if (e.contraption == null || net.minecraftforge.client.MinecraftForgeClient.getRenderPass() == 1) return;
            bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
            EntityCarriage.Body b = e.body();
            double way = e.rollBefore + (e.roll - e.rollBefore) * partial;
            for (int i = 0; i < (b.spacing() > 0 ? 2 : 1); i++) {
                MovedBlock k = b.blocks.get(BlockPos.ORIGIN.offset(b.along, i * b.spacing()));
                if (k != null && b.visible(k) != k.state) continue;
                Vec3d v = under(e, i, partial), d = axle(e, i, partial);
                GlStateManager.pushMatrix();
                GlStateManager.translate(v.x - renderManager.viewerPosX, v.y - renderManager.viewerPosY, v.z - renderManager.viewerPosZ);
                point(d);
                if (e.derailed) GlStateManager.rotate(e.askew * (i == 0 ? 1 : -.7f), 0, 1, 0);
                GlStateManager.translate(0, -1 - 1 / 128., 0);
                bogey(b.large[i], way, BlockTrack.PLAIN.getDefaultState());
                GlStateManager.popMatrix();
            }
            couple(e, partial);
            desks(e, partial);
        }
        private static void point(Vec3d d) {
            GlStateManager.rotate((float) Math.toDegrees(MathHelper.atan2(d.x, d.z)), 0, 1, 0);
            GlStateManager.rotate((float) -Math.toDegrees(Math.asin(MathHelper.clamp(d.y, -1, 1))), 1, 0, 0);
        }
        private static Vec3d end(EntityCarriage e, boolean front, float partial) {
            int i = front || e.body().spacing() == 0 ? 0 : 1;
            Vec3d d = axle(e, i, partial), side = new Vec3d(d.z, 0, -d.x).normalize(), up = d.crossProduct(side);
            return under(e, i, partial).add(up.scale(7 / 32.)).add(d.scale(front ? 1 : -1));
        }
        private void couple(EntityCarriage e, float partial) {
            EntityCarriage n = e.next();
            if (n == null || n.contraption == null) return;
            Vec3d a = end(e, false, partial), b = end(n, true, partial), d = b.subtract(a);
            double l = d.length(), margin = 3 / 16.;
            if (l > 32 || l < .1) return;
            IBlockState s = BlockTrack.PLAIN.getDefaultState();
            int pieces = Math.max(1, (int) Math.round((l - 2 * margin) * 4 - 1));
            double stretch = (l - 2 * margin - .25) * 4 / pieces;
            GlStateManager.pushMatrix();
            GlStateManager.translate(a.x - renderManager.viewerPosX, a.y - renderManager.viewerPosY, a.z - renderManager.viewerPosZ);
            // the heads look along -z
            point(d.scale(-1 / l));
            RotorMesh.draw(HEAD.model(), s);
            for (int i = 0; i < pieces; i++) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0, 0, -margin - 2 / 16. - (i + .5) * stretch / 4);
                GlStateManager.scale(1, 1, stretch);
                RotorMesh.draw(CABLE.model(), s);
                GlStateManager.popMatrix();
            }
            GlStateManager.translate(0, 0, -l);
            GlStateManager.rotate(180, 0, 1, 0);
            RotorMesh.draw(HEAD.model(), s);
            GlStateManager.popMatrix();
        }
        private static final java.nio.FloatBuffer MATRIX = GLAllocation.createDirectFloatBuffer(16);
        private void desks(EntityCarriage e, float partial) {
            for (MovedBlock b : e.contraption.blocks.values()) {
                if (b.state.getBlock() != AllTrains.CONTROLS || e.contraption.visible(b) != b.state) continue;
                Vec3d a = e.anchor(partial);
                GlStateManager.pushMatrix();
                GlStateManager.translate(a.x + .5 - renderManager.viewerPosX, a.y + .5 - renderManager.viewerPosY, a.z + .5 - renderManager.viewerPosZ);
                e.rot(partial).write(MATRIX);
                GlStateManager.multMatrix(MATRIX);
                GlStateManager.translate(b.pos.getX() - .5, b.pos.getY() - .5, b.pos.getZ() - .5);
                around(180 - b.state.getValue(com.electrifiedded.archaiclib.modern.block.ModernProps.FACING4).getHorizontalAngle(), 0);
                RotorMesh.draw(COVER.model(), b.state);
                boolean mine = TrainsClient.car == e && b.pos.equals(TrainsClient.desk);
                float in = mine ? TrainsClient.equip(partial) : 0;
                for (int i = 0; i < 2; i++) {
                    float v = MathHelper.clamp(i == 0 ? (mine ? TrainsClient.push(partial) : 0) * 70 - 25 : (mine ? TrainsClient.steer(partial) : 0) * 15, -45, 45);
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(.5, .5 + .25, .5 + .25);
                    GlStateManager.rotate(v - 45, 1, 0, 0);
                    GlStateManager.translate(0, -.15 + .2 * in * in, 0);
                    GlStateManager.rotate(45, 1, 0, 0);
                    GlStateManager.translate(-.5 + (i == 0 ? 0 : 6 / 16.), -.5 - 6 / 16., -.5 - 3 / 16.);
                    RotorMesh.draw(LEVER.model(), b.state);
                    GlStateManager.popMatrix();
                }
                GlStateManager.popMatrix();
            }
        }
    }
}
