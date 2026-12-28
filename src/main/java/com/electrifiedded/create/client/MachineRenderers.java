/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.archaiclib.modern.recipe.ItemGrid;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.crafter.*;
import com.electrifiedded.create.fluids.TileTank;
import com.electrifiedded.create.steam.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.*;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/** Steam engines, whistles, flywheels, turntables, crafters. */
final class MachineRenderers {
    private MachineRenderers() {}

    private static PartialModel part(String s) { return PartialModel.of("create:block/" + s); }
    private static final PartialModel PISTON = part("steam_engine/piston"), LINKAGE = part("steam_engine/linkage"), CONNECTOR = part("steam_engine/shaft_connector"),
            GAUGE = part("steam_engine/gauge"), DIAL = part("steam_engine/gauge_dial"), COG = part("cogwheel_shaftless"),
            LID = part("mechanical_crafter/lid"), ARROW = part("mechanical_crafter/arrow"), BELT = part("mechanical_crafter/belt_animated"), FRAME = part("mechanical_crafter/belt");
    private static final PartialModel[] MOUTH = {part("steam_whistle/small_mouth"), part("steam_whistle/medium_mouth"), part("steam_whistle/large_mouth")};

    static void install() {
        ClientRegistry.bindTileEntitySpecialRenderer(TilePoweredShaft.class, new Shaft());
        ClientRegistry.bindTileEntitySpecialRenderer(TileSteamEngine.class, new Engine());
        ClientRegistry.bindTileEntitySpecialRenderer(TileWhistle.class, new Whistle());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockFlywheel.TileFlywheel.class, new Flywheel());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockTurntable.TileRelayLike.class, new KineticRenderer<>());
        ClientRegistry.bindTileEntitySpecialRenderer(TileCrafter.class, new Crafter());
        TileSteamEngine.puff = MachineRenderers::puff;
        TileWhistle.audio = MachineRenderers::whistle;
        ConnectedModel.Sheet front = sheet("brass_casing", ConnectedModel.Kind.ALL), up = sheet("crafter_side", ConnectedModel.Kind.VERTICAL), across = sheet("crafter_side", ConnectedModel.Kind.HORIZONTAL);
        ConnectedModel.Rule r = new ConnectedModel.Rule() {
            @Override public ConnectedModel.Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) {
                Axis a = s.getValue(ModernProps.FACING4).getAxis();
                return f.getAxis() == a ? front : f.getAxis().isVertical() && a != Axis.X ? across : up;
            }
            @Override public boolean joins(IBlockAccess w, BlockPos p, BlockPos o, EnumFacing f) { TileCrafter t = BlockCrafter.at(w, p); return t != null && t.joined(o); }
        };
        ModelWraps.add("create:mechanical_crafter", m -> new ConnectedModel(m, r));
    }
    private static ConnectedModel.Sheet sheet(String n, ConnectedModel.Kind k) { return new ConnectedModel.Sheet("create:block/" + n, "create:block/" + n + "_connected", k); }

    /** neighbouring powered shafts stand opposite to each other */
    private static final class Shaft extends KineticRenderer<TilePoweredShaft> {
        @Override protected boolean batched() { return true; }
        static double at(TilePoweredShaft t, float partial) {
            IBlockState s = t.rotorState();
            Axis a = s.getValue(ModernProps.AXIS);
            return angle(t, s, a, 1, partial) + (IRotor.along(a, t.getPos()) % 2 == 0 ? 180 : 0);
        }
        @Override protected void parts(TilePoweredShaft t, IBlockState s, float partial) { turn(stateModel(s), s, s.getValue(ModernProps.AXIS), at(t, partial), null, false); }
    }

    /** degrees of the crank as the engine sees it */
    private static double crank(TileSteamEngine t, IBlockState s, TilePoweredShaft p, float partial) {
        EnumFacing f = BlockSteamEngine.out(s);
        Axis a = p.rotorState().getValue(ModernProps.AXIS);
        double d = Shaft.at(p, partial);
        if (a.isHorizontal() && (f.getAxis() == Axis.X ^ f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE)) d = -d;
        return a == Axis.X && f == EnumFacing.DOWN ? -d : d;
    }
    private static float yaw(EnumFacing f) { return f == EnumFacing.NORTH ? 180 : f == EnumFacing.EAST ? 90 : f == EnumFacing.WEST ? -90 : 0; }

    private static final class Engine extends PartRenderer<TileSteamEngine> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileSteamEngine t, IBlockState s, float partial) {
            TilePoweredShaft p = t.shaft();
            if (p == null || !(p.rotorState().getBlock() instanceof BlockPoweredShaft)) return;
            EnumFacing f = BlockSteamEngine.out(s);
            Axis a = p.rotorState().getValue(ModernProps.AXIS);
            if (a == f.getAxis()) return;
            double r = Math.toRadians(crank(t, s, p, partial)), sin = Math.sin(r), cos = Math.cos(r);
            double push = 6 / 16d * sin - Math.sqrt(MathHelper.clamp(196 / 256d - 36 / 256d * cos * cos, 0, 1)), far = Math.abs(push - 6 / 16d * sin);
            double lean = Math.acos(Math.min(1, far / (14 / 16d))) * (cos >= 0 ? 1 : -1);
            Pose.translate(.5f, .5f, .5f);
            Pose.rotate(yaw(f), 0, 1, 0);
            Pose.rotate((f == EnumFacing.UP ? -90 : f == EnumFacing.DOWN ? 90 : 0) + 90, 1, 0, 0);
            if (f.getAxis().isHorizontal() ? a == Axis.Y : a == Axis.Z) Pose.rotate(-90, 0, 1, 0);
            Pose.translate(-.5f, -.5f, -.5f);
            Pose.pushMatrix();
            Pose.translate(0, push + 20 / 16d, 0);
            draw(PISTON, s);
            Pose.translate(0, 1 + 4 / 16d, .5);
            Pose.rotate((float) Math.toDegrees(lean), 1, 0, 0);
            Pose.translate(0, -4 / 16d, -.5);
            draw(LINKAGE, s);
            Pose.popMatrix();
            Pose.translate(.5, 2.5, .5);
            Pose.rotate((float) -(Math.toDegrees(r) + 90), 1, 0, 0);
            Pose.translate(-.5, -.5, -.5);
            draw(CONNECTOR, s);
        }
    }
    /** once in each turn */
    private static void puff(TileSteamEngine t) {
        TilePoweredShaft p = t.shaft();
        IBlockState s = t.getWorld().getBlockState(t.getPos());
        if (p == null || !p.isDrivenBy(t.getPos()) || p.power() == 0 || p.speed() == 0 || !(s.getBlock() instanceof BlockSteamEngine) || !(p.rotorState().getBlock() instanceof BlockPoweredShaft)) return;
        double now = Math.floorMod((long) (crank(t, s, p, 0) - 75), 360L), was = t.turnBefore;
        t.turnBefore = now;
        // it jumps from one end of the circle to the other
        if (Math.abs(now - was) < 180) return;
        EnumFacing f = BlockSteamEngine.out(s);
        java.util.Random r = t.getWorld().rand;
        double a = r.nextDouble() * Math.PI * 2;
        Vec3d v = new Vec3d(f.getDirectionVec()), side = f.getAxis() == Axis.Y ? new Vec3d(Math.cos(a), 0, Math.sin(a)) : new Vec3d(f.rotateY().getDirectionVec()).scale(Math.cos(a)).add(0, Math.sin(a), 0);
        Vec3d at = new Vec3d(t.getPos()).add(.5, .5, .5).add(v.scale(.5)).add(side.scale(.25)), go = v.scale(.05).add(side.scale(.1));
        t.getWorld().spawnParticle(EnumParticleTypes.CLOUD, at.x, at.y, at.z, go.x, go.y, go.z);
        t.getWorld().playSound(at.x, at.y, at.z, AllContent.STEAM, SoundCategory.BLOCKS, .15f, .8f + r.nextFloat() * .2f, false);
    }

    /** instead of the contents of the tank */
    static void boiler(TileTank t, IBlockState s, float partial) {
        for (EnumFacing d : EnumFacing.HORIZONTALS) {
            if (t.boiler.covered[d.getHorizontalIndex()]) continue;
            Pose.pushMatrix();
            Pose.translate(t.width / 2d, .5, t.width / 2d);
            Pose.rotate(-d.getHorizontalAngle() - 90, 0, 1, 0);
            Pose.translate(-.5 + t.width / 2d - 6 / 16d, -.5, -.5);
            RotorMesh.draw(GAUGE.model(), s);
            Pose.translate(0, 6 / 16d, 8 / 16d);
            Pose.rotate(-145 * t.boiler.dial(partial) + 90, 1, 0, 0);
            Pose.translate(0, -6 / 16d, -8 / 16d);
            RotorMesh.draw(DIAL.model(), s);
            Pose.popMatrix();
        }
    }

    private static final class Whistle extends PartRenderer<TileWhistle> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileWhistle t, IBlockState s, float partial) {
            turn(yaw(s.getValue(ModernProps.FACING4)), 0);
            Pose.translate(0, t.lift(partial) / 4, 0);
            draw(MOUTH[t.size.ordinal()], s);
        }
    }
    private static void whistle(TileWhistle t) {
        Blow b = (Blow) t.sound;
        if (!t.blows()) { t.sound = null; return; }
        if (b != null && !b.isDonePlaying() && b.size == t.size) return;
        t.sound = b = new Blow(t);
        Minecraft.getMinecraft().getSoundHandler().playSound(b);
    }
    private static final class Blow extends MovingSound {
        private final TileWhistle t;
        final BlockWhistle.Size size;
        Blow(TileWhistle t) {
            super(t.size == BlockWhistle.Size.SMALL ? AllContent.WHISTLE_HIGH : t.size == BlockWhistle.Size.MEDIUM ? AllContent.WHISTLE : AllContent.WHISTLE_LOW, SoundCategory.RECORDS);
            this.t = t;
            size = t.size;
            repeat = true;
            volume = .05f;
            xPosF = t.getPos().getX() + .5f; yPosF = t.getPos().getY() + .5f; zPosF = t.getPos().getZ() + .5f;
            pitch = (float) Math.pow(2, -t.pitch / 12d);
        }
        @Override
        public void update() {
            pitch = (float) Math.pow(2, -t.pitch / 12d);
            if (t.sound == this && t.blows() && t.getWorld() == Minecraft.getMinecraft().world) { volume = Math.min(1, volume + .25f); return; }
            volume = Math.max(0, volume - .25f);
            if (volume == 0) donePlaying = true;
        }
    }

    private static final class Flywheel extends KineticRenderer<BlockFlywheel.TileFlywheel> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(BlockFlywheel.TileFlywheel t, IBlockState s, float partial) {
            Axis a = s.getValue(ModernProps.AXIS);
            IBlockState shaft = AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, a);
            turn(stateModel(shaft), shaft, a, angle(t, s, a, 1, partial), null, false);
            turn(stateModel(s), s, a, t.angle(partial), null, false);
        }
    }

    private static final class Crafter extends KineticRenderer<TileCrafter> {
        @Override protected boolean batched() { return true; }
        @Override protected boolean quietExtras() { return true; }
        @Override
        protected void parts(TileCrafter t, IBlockState s, float partial) {
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            turn(COG.model(), s, a, angle(t, s, a, 1, partial), EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, a), true);
            Pose.translate(.5f, .5f, .5f);
            Pose.rotate(yaw(s.getValue(ModernProps.FACING4)) + 90, 0, 1, 0);
            Pose.rotate(s.getValue(BlockCrafter.POINTING).turn, 1, 0, 0);
            Pose.translate(-.5f, -.5f, -.5f);
            if ((t.covered || !t.isIdle()) && t.phase != TileCrafter.Phase.CRAFTING && t.phase != TileCrafter.Phase.INSERTING) RotorMesh.draw(LID.model(), s);
            if (BlockCrafter.handsOn(t.getWorld(), t.getPos(), s)) {
                if (t.phase == TileCrafter.Phase.EXPORTING) {
                    TextureAtlasSprite b = com.electrifiedded.archaiclib.modern.client.ModelSprites.sprite("create:block/crafter_thingies");
                    com.electrifiedded.archaiclib.modern.client.ModelSprites.moved(b, b, Math.floorMod((int) (t.step() / 128 * (t.getWorld().getTotalWorldTime() + partial)), 4) / 4d, 0, () -> RotorMesh.draw(BELT.model(), s));
                } else RotorMesh.draw(BELT.model(), s);
                RotorMesh.draw(FRAME.model(), s);
            }
            else RotorMesh.draw(ARROW.model(), s);
        }

        private static float part(float f) { return MathHelper.clamp(f, 0, 1); }
        private static void item(ItemStack s) {
            Pose.rotate(180, 0, 1, 0);
            Pose.item(s, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIXED);
        }
        @Override
        protected void extras(TileCrafter t, IBlockState s, double x, double y, double z, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING4);
            float ran = t.step() * partial;
            Vec3d at = new Vec3d(f.getDirectionVec()).scale(.58);
            if (t.phase == TileCrafter.Phase.EXPORTING) at = at.add(new Vec3d(BlockCrafter.target(s).getDirectionVec()).scale(part((1000 - t.left + ran) / 1000) * .75));
            Pose.begin(x + .5 + at.x, y + .5 + at.y, z + .5 + at.z);
            Pose.shade();
            Pose.scale(.5f, .5f, .5f);
            Pose.rotate(yaw(f), 0, 1, 0);
            if (t.isIdle()) { ItemStack i = t.slot.getStackInSlot(0); if (!i.isEmpty()) item(i); }
            else grid(t, ran);
            Pose.end();
        }
        private static void grid(TileCrafter t, float ran) {
            boolean crafting = t.phase == TileCrafter.Phase.CRAFTING;
            ItemGrid g = crafting ? t.before : t.grid;
            float gap = .5f;
            Pose.pushMatrix();
            if (crafting) {
                float p = part((2000 - t.left + ran) / 1000), late = part(p * 2 - 1);
                int[] b = g.bounds(false);
                Pose.scale(1 - late, 1 - late, 1 - late);
                if (b != null) Pose.translate(-(b[0] + b[2]) / 4f * part(p * 2), -(b[1] + b[3]) / 4f * part(p * 2), 0);
                gap += (1 - 4 * (p - .5f) * (p - .5f)) * .25f;
            }
            boolean only = t.phase == TileCrafter.Phase.INSERTING || crafting && t.left < 1000;
            for (java.util.Map.Entry<ItemGrid.Cell, ItemStack> e : g.cells.entrySet()) {
                int cx = e.getKey().x(), cy = e.getKey().y();
                if (only && (cx != 0 || cy != 0) || e.getValue().isEmpty()) continue;
                Pose.pushMatrix();
                Pose.translate(cx * gap, cy * gap, -(cx + cy * 3) / 1024f);
                item(e.getValue());
                Pose.popMatrix();
            }
            Pose.popMatrix();
            if (!crafting || t.grid.first().isEmpty()) return;
            float p = part((1000 - t.left + ran) / 1000), early = part(p * 2), size = early * 1.125f * (1 + (1 - part(p * 2 - 1)) * .125f);
            if (size == 0) return;
            Pose.rotate(early * 720, 0, 0, 1);
            Pose.scale(size, size, size);
            item(t.grid.first());
        }
    }
}
