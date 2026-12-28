/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.BatchedTiles;
import com.electrifiedded.archaiclib.modern.client.Pose;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.IRotor;
import com.electrifiedded.archaiclib.modern.kinetics.client.KineticClock;
import com.electrifiedded.archaiclib.modern.kinetics.client.KineticRenderer;
import com.electrifiedded.archaiclib.modern.kinetics.client.PartialModel;
import com.electrifiedded.archaiclib.modern.kinetics.client.RotorMesh;
import com.electrifiedded.archaiclib.modern.kinetics.client.ShaftEndsRenderer;
import com.electrifiedded.archaiclib.modern.value.IValueHost;
import com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.arm.ArmPoint;
import com.electrifiedded.create.arm.TileArm;
import com.electrifiedded.create.deployer.TileDeployer;
import com.electrifiedded.create.kinetics.TileSequencer;
import com.electrifiedded.create.logistics.BlockCreativeCrate;
import com.electrifiedded.create.logistics.BlockItemHatch;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/** Deployer, mechanical arm, sequenced gearshift and what has only a filter slot. */
final class WorkerRenderers {
    private WorkerRenderers() {}
    private static PartialModel part(String s) { return PartialModel.of("create:block/" + s); }
    private static final PartialModel POLE = part("deployer/pole"), HOLDING = part("deployer/hand_holding"), POINTING = part("deployer/hand_pointing"), PUNCHING = part("deployer/hand_punching"),
            COG = part("mechanical_arm/cog"), BASE = part("mechanical_arm/base"), LOWER = part("mechanical_arm/lower_body"), UPPER = part("mechanical_arm/upper_body"),
            CLAW = part("mechanical_arm/claw_base"), CLAW_GOGGLES = part("mechanical_arm/claw_base_goggles"), GRIP_UP = part("mechanical_arm/upper_claw_grip"), GRIP_DOWN = part("mechanical_arm/lower_claw_grip");

    static void install() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileDeployer.class, new Deployer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileArm.class, new Arm());
        ClientRegistry.bindTileEntitySpecialRenderer(TileSequencer.class, new ShaftEndsRenderer<>(part("shaft_half")));
        ClientRegistry.bindTileEntitySpecialRenderer(BlockCreativeCrate.Tile.class, new Slot<>());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockItemHatch.Tile.class, new Slot<>());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ArmSelection.IT);
    }

    private static final class Slot<T extends TileEntity & IValueHost> extends TileEntitySpecialRenderer<T> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        @Override public void render(T t, double x, double y, double z, float partial, int stage, float alpha) { ValueBoxClient.drawItems(t, x, y, z); }
    }

    private static float yaw(EnumFacing f) { return f == EnumFacing.NORTH ? 180 : f == EnumFacing.EAST ? 90 : f == EnumFacing.WEST ? -90 : 0; }
    private static boolean solid(ItemStack s) { return s.getItem() instanceof ItemBlock && Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getItemModel(s).isGui3d(); }
    private static void item(ItemStack s, TransformType t) { Pose.item(s, t); }

    private static final class Deployer extends KineticRenderer<TileDeployer> {
        @Override protected boolean batched() { return true; }
        @Override protected boolean quietExtras() { return true; }
        @Override
        protected void parts(TileDeployer t, IBlockState s, float partial) {
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            IBlockState shaft = AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, a);
            turn(stateModel(shaft), shaft, a, angle(t, s, a, 1, partial), null, false);
            EnumFacing f = s.getValue(ModernProps.FACING6);
            Vec3d o = new Vec3d(f.getDirectionVec()).scale(t.out(partial));
            Pose.translate(o.x + .5, o.y + .5, o.z + .5);
            Pose.rotate(yaw(f), 0, 1, 0);
            if (f.getAxis() == Axis.Y) Pose.rotate(f == EnumFacing.UP ? 270 : 90, 1, 0, 0);
            Pose.translate(-.5f, -.5f, -.5f);
            RotorMesh.draw((t.punching ? PUNCHING : t.grip.held.isEmpty() ? POINTING : HOLDING).model(), s);
            if (s.getValue(ModernProps.ALONG_FIRST) != (f.getAxis() == Axis.Z)) {
                Pose.translate(.5f, .5f, .5f);
                Pose.rotate(90, 0, 0, 1);
                Pose.translate(-.5f, -.5f, -.5f);
            }
            RotorMesh.draw(POLE.model(), s);
        }
        @Override
        protected void extras(TileDeployer t, IBlockState s, double x, double y, double z, float partial) {
            ValueBoxClient.drawItems(t, x, y, z);
            ItemStack h = t.grip.held;
            if (h.isEmpty()) return;
            EnumFacing f = s.getValue(ModernProps.FACING6);
            Vec3d o = new Vec3d(f.getDirectionVec()).scale(t.out(partial));
            boolean block = solid(h), shows = f == EnumFacing.UP && t.speed() == 0 && !t.punching;
            Pose.begin(x + o.x + .5, y + o.y + .5, z + o.z + .5);
            Pose.shade();
            Pose.rotate(yaw(f) + 180, 0, 1, 0);
            if (!shows) {
                if (f.getAxis() == Axis.Y) Pose.rotate(f == EnumFacing.UP ? 90 : 270, 1, 0, 0);
                Pose.translate(0, 0, -11 / 16f);
            }
            if (t.punching) Pose.translate(0, 1 / 8f, -1 / 16f);
            float k = shows ? block ? 1.25f : 1 : t.punching ? .75f : block ? .75f - 1 / 64f : .5f;
            if (shows) {
                Pose.translate(0, block ? 9 / 16f : 11 / 16f, 0);
                Pose.rotate((float) KineticClock.time(partial) % 360, 0, 1, 0);
            }
            Pose.scale(k, k, k);
            item(h, shows ? TransformType.GROUND : t.punching ? TransformType.THIRD_PERSON_RIGHT_HAND : TransformType.FIXED);
            Pose.end();
        }
    }

    private static final class Arm extends KineticRenderer<TileArm> {
        @Override protected boolean batched() { return true; }
        @Override protected boolean quietExtras() { return true; }
        private static void x(float d) { Pose.rotate(d, 1, 0, 0); }
        /** @param draw the parts too; else only the way to the claw */
        private static void pose(TileArm t, IBlockState s, float partial, boolean draw) {
            boolean ceiling = t.ceiling(), dance = t.phase == TileArm.Phase.DANCING && t.speed() != 0;
            ArmPoint.Angles j = t.joints(partial);
            float base = j.base(), lower = j.lower() - 135, upper = j.upper() - 90, head = j.head();
            if (dance) {
                float time = (float) KineticClock.time(partial) % 72000 + (t.getPos().hashCode() & 63);
                base = time * 10 % 360;
                lower = -45 + 60 * (MathHelper.sin(time / 4) + 1) / 2;
                upper = -45 + 140 * (MathHelper.sin(time / 8) + 1) / 4;
                head = -lower;
            }
            Pose.translate(.5f, .5f, .5f);
            if (ceiling) x(180);
            Pose.translate(0, 4 / 16d, 0);
            Pose.rotate(base, 0, 1, 0);
            if (draw) RotorMesh.draw(BASE.model(), s);
            if (draw && dance) { int c = MathHelper.hsvToRGB(((float) KineticClock.time(partial) % 60) / 60, .6f, 1); Pose.color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1); }
            Pose.translate(0, 2 / 16d, 0);
            x(lower + 135);
            if (draw) RotorMesh.draw(LOWER.model(), s);
            Pose.translate(0, 0, -14 / 16d);
            x(upper - 90);
            if (draw) RotorMesh.draw(UPPER.model(), s);
            if (draw && dance) Pose.color(1, 1, 1, 1);
            Pose.translate(0, 0, -15 / 16d);
            x(head - 45);
            if (!draw) return;
            boolean over = ceiling && t.goggles;
            if (over) Pose.rotate(180, 0, 0, 1);
            RotorMesh.draw((t.goggles ? CLAW_GOGGLES : CLAW).model(), s);
            if (over) Pose.rotate(180, 0, 0, 1);
            double open = t.held.isEmpty() ? 1 / 16d : solid(t.held) ? 3 / 16d : 5 / 64d;
            for (int i = -1; i < 2; i += 2) {
                Pose.pushMatrix();
                Pose.translate(0, -i * open, -6 / 16d);
                RotorMesh.draw((i > 0 ? GRIP_DOWN : GRIP_UP).model(), s);
                Pose.popMatrix();
            }
        }
        @Override
        protected void parts(TileArm t, IBlockState s, float partial) {
            turn(COG.model(), s, Axis.Y, angle(t, s, Axis.Y, 1, partial), null, false);
            pose(t, s, partial, true);
        }
        @Override
        protected void extras(TileArm t, IBlockState s, double x, double y, double z, float partial) {
            ValueBoxClient.drawItems(t, x, y, z);
            if (t.held.isEmpty()) return;
            Pose.begin(x, y, z);
            Pose.shade();
            pose(t, s, partial, false);
            boolean block = solid(t.held);
            x(90);
            Pose.translate(0, block ? -9 / 16f : -10 / 16f, 0);
            float k = block ? .5f : .625f;
            Pose.scale(k, k, k);
            item(t.held, TransformType.FIXED);
            Pose.end();
        }
    }
}
