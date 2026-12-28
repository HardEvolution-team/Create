/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraftforge.fluids.FluidStack;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.create.fluids.*;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import com.electrifiedded.archaiclib.modern.fluid.pipe.client.PipeFx;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient;

final class FluidRenderers {
    private FluidRenderers() {}
    private static final PartialModel PUMP_COG = PartialModel.of("create:block/mechanical_pump/cog"), POINTER = PartialModel.of("create:block/fluid_valve/pointer"), SHAFT_HALF = PartialModel.of("create:block/shaft_half"),
            COIL = hose("hose_coil"), ROPE = hose("rope"), ROPE_HALF = hose("rope_half"), MAGNET = hose("pulley_magnet"), MAGNET_HALF = hose("rope_half_magnet");
    private static final PartialModel[] NOZZLE = {PartialModel.of("create:block/spout/top"), PartialModel.of("create:block/spout/middle"), PartialModel.of("create:block/spout/bottom")};
    private static PartialModel hose(String n) { return PartialModel.of("create:block/hose_pulley/" + n); }
    private static final String COIL_STILL = "create:block/hose_pulley_coil", COIL_SCROLL = "create:block/hose_pulley_coil_scroll";

    static void install() {
        ModelSprites.stitchTall(COIL_SCROLL);
        ClientRegistry.bindTileEntitySpecialRenderer(TilePipe.class, new Pipe());
        ClientRegistry.bindTileEntitySpecialRenderer(TilePump.class, new Pump());
        ClientRegistry.bindTileEntitySpecialRenderer(TileValve.class, new Valve());
        ClientRegistry.bindTileEntitySpecialRenderer(TileTank.class, new Tank());
        ClientRegistry.bindTileEntitySpecialRenderer(TileSpout.class, new Spout());
        ClientRegistry.bindTileEntitySpecialRenderer(TileDrain.class, new Drain());
        ClientRegistry.bindTileEntitySpecialRenderer(TileHosePulley.class, new Hose());
        PipeModel.install();
        TankModel.install();
    }

    private static final class Pipe extends PartRenderer<TilePipe> {
        @Override protected boolean batched() { return true; }
        @Override protected void parts(TilePipe t, IBlockState s, float partial) { if (s.getBlock() instanceof BlockGlassPipe) Pose.direct(() -> PipeFx.streams(t.pipeFlow(), 3 / 16d, partial)); }
        @Override protected void extras(TilePipe t, IBlockState s, double x, double y, double z, float partial) { if (t instanceof TileSmartPipe) ValueBoxClient.drawItems((TileSmartPipe) t, x, y, z); }
    }

    private static final class Pump extends KineticRenderer<TilePump> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TilePump t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING6);
            turn(PUMP_COG.model(), s, f.getAxis(), angle(t, s, f.getAxis(), 1, partial), f, false);
        }
    }

    private static final class Valve extends KineticRenderer<TileValve> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileValve t, IBlockState s, float partial) {
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            IBlockState shaft = AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, a);
            turn(stateModel(shaft), shaft, a, angle(t, s, a, 1, partial), null, false);
            EnumFacing f = s.getValue(ModernProps.FACING6);
            boolean level = f.getAxis().isHorizontal();
            float yaw = !level ? 0 : f.getAxis() == Axis.X ? -f.getHorizontalAngle() : f.getHorizontalAngle();
            Axis pipe = Axis.Y;
            for (Axis x : Axis.values()) if (x != a && x != f.getAxis()) pipe = x;
            Pose.translate(.5, .5, .5);
            Pose.rotate(yaw, 0, 1, 0);
            Pose.rotate(f == EnumFacing.UP ? 0 : f == EnumFacing.DOWN ? 180 : 90, 1, 0, 0);
            Pose.rotate((pipe != Axis.Y && a == Axis.X || pipe == Axis.Y ? 90 : 0) - 90 * t.pointer(partial), 0, 1, 0);
            Pose.translate(-.5, -.5, -.5);
            RotorMesh.draw(POINTER.model(), s);
        }
    }

    private static final class Tank extends PartRenderer<TileTank> {
        @Override protected boolean batched() { return true; }
        private static final double CAP = 1 / 4d, HULL = 1 / 16d + 1 / 128d, PUDDLE = 1 / 16d;
        @Override
        protected void parts(TileTank t, IBlockState s, float partial) {
            if (t.isOrigin() && t.boiler.isActive()) { MachineRenderers.boiler(t, s, partial); return; }
            FluidStack f = t.tank.getFluid();
            if (!t.isOrigin() || !t.window || f == null) return;
            double all = t.length - 2 * CAP - PUDDLE, h = MathHelper.clamp(t.level(partial) * all, 0, all);
            if (h < 1 / 512d) return;
            double low = f.getFluid().isGaseous(f) ? CAP + PUDDLE + all - h : CAP + PUDDLE;
            // a thin layer at least
            Pose.direct(() -> FluidBox.draw(f, HULL, low - PUDDLE, HULL, t.width - HULL, low + h, t.width - HULL, true, false));
        }
        @Override public boolean isGlobalRenderer(TileTank t) { return t.isOrigin() && t.length > 8; }
    }

    private static final class Spout extends PartRenderer<TileSpout> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileSpout t, IBlockState s, float partial) {
            int n = t.ticks;
            float left = n - partial, progress = MathHelper.clamp(1 - (left - 5) / 10, 0, 1), radius = n == -1 ? 0 : (float) Math.pow(2 * progress - 1, 2) - 1;
            float squeeze = left < 0 ? 0 : left < 2 ? -left / 2 : left < 10 ? -1 : radius;
            Pose.pushMatrix();
            for (PartialModel m : NOZZLE) { draw(m, s); Pose.translate(0, -3 * squeeze / 32, 0); }
            Pose.popMatrix();
            FluidStack f = t.tank.getFluid();
            if (f == null) return;
            double min = 2.5 / 16, size = 11 / 16d, h = size * Math.max(t.level(partial), .175);
            Pose.direct(() -> FluidBox.draw(f, min, min, min, min + size, min + h, min + size, true, false));
            double r = Math.abs(radius) / 32;
            if (n != -1 && r > 0) Pose.direct(() -> FluidBox.draw(f, .5 - r, -1.2, .5 - r, .5 + r, .2, .5 + r, true, true));
        }
    }

    private static final class Drain extends PartRenderer<TileDrain> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileDrain t, IBlockState s, float partial) {
            FluidStack f = t.tank.getFluid();
            float n = t.level(partial);
            if (f != null && n > 0) Pose.direct(() -> FluidBox.draw(f, 2 / 16d, 5 / 16d, 2 / 16d, 14 / 16d, 5 / 16d + 7 / 16d * n, 14 / 16d, false, false));
        }

        @Override
        protected void extras(TileDrain t, IBlockState s, double x, double y, double z, float partial) {
            Carried c = t.held;
            if (c == null) return;
            EnumFacing d = c.from;
            double at = c.prevPosition + (c.position - c.prevPosition) * partial, off = at - .5;
            boolean up = LyingItemRules.isUpright(c.stack);
            Pose.begin(x + .5 + d.getXOffset() * off, y + 15 / 16d, z + .5 + d.getZOffset() * off);
            Pose.shade();
            if (!up) {
                // rolls over the grate
                Pose.translate(0, 4 / 16d, 0);
                Pose.rotate((float) at * 360, d.getZOffset(), 0, -d.getXOffset());
                Pose.rotate(90, d.getXOffset(), 0, d.getZOffset());
            }
            LyingItems.draw(c.stack, 0, new Random(0), x + .5, z + .5);
            Pose.end();
        }
    }

    private static final class Hose extends KineticRenderer<TileHosePulley> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileHosePulley t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING4), shaft = f.rotateY();
            turn(SHAFT_HALF.model(), s, shaft.getAxis(), angle(t, s, shaft.getAxis(), 1, partial), shaft, false);
            float o = t.offset(partial);
            double scroll = -o - Math.floor(o * -2) / 2;
            ModelSprites.moved(ModelSprites.sprite(COIL_STILL), ModelSprites.sprite(COIL_SCROLL), 0, scroll, () -> turn(COIL.model(), s, Axis.Y, 0, f, false));
            hang(o > .25f ? MAGNET : MAGNET_HALF, s, o);
            float r = o % 1;
            if (o > .75f && (r < .25f || r > .75f)) hang(ROPE_HALF, s, r > .75f ? r - 1 : r);
            for (int i = 0; i < o - 1.25f; i++) hang(ROPE, s, o - i - 1);
        }
        private static void hang(PartialModel m, IBlockState s, float down) {
            Pose.pushMatrix();
            Pose.translate(0, -down, 0);
            RotorMesh.draw(m.model(), s);
            Pose.popMatrix();
        }
        @Override public boolean isGlobalRenderer(TileHosePulley t) { return true; }
    }
}
