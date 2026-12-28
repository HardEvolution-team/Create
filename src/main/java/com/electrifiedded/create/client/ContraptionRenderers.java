/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.BatchedTiles;
import com.electrifiedded.archaiclib.modern.client.Pose;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.client.PartialModel;
import com.electrifiedded.archaiclib.modern.contraption.client.ContraptionClient;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.contraption.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.client.registry.ClientRegistry;

final class ContraptionRenderers {
    private ContraptionRenderers() {}
    private static final PartialModel SHAFT_HALF = PartialModel.of("create:block/shaft_half"), TOP = PartialModel.of("create:block/bearing/top"), TOP_WOODEN = PartialModel.of("create:block/bearing/top_wooden"),
            ROPE = PartialModel.of("create:block/rope_pulley/rope"), ROPE_HALF = PartialModel.of("create:block/rope_pulley/rope_half"), ROPE_HALF_MAGNET = PartialModel.of("create:block/rope_pulley/rope_half_magnet"),
            MAGNET = PartialModel.of("create:block/rope_pulley/pulley_magnet"), COIL = PartialModel.of("create:block/rope_pulley/rope_coil"), GANTRY_COGS = PartialModel.of("create:block/gantry_carriage/wheels"),
            ITEMS_MIDDLE = PartialModel.of("create:block/portable_storage_interface/block_middle"), ITEMS_LIT = PartialModel.of("create:block/portable_storage_interface/block_middle_powered"), ITEMS_TOP = PartialModel.of("create:block/portable_storage_interface/block_top"),
            FLUIDS_MIDDLE = PartialModel.of("create:block/portable_fluid_interface/block_middle"), FLUIDS_LIT = PartialModel.of("create:block/portable_fluid_interface/block_middle_powered"), FLUIDS_TOP = PartialModel.of("create:block/portable_fluid_interface/block_top"),
            BUTTON = PartialModel.of("create:block/contraption_controls/button"), LAMP_ON = PartialModel.of("create:block/contraption_controls/indicator_0"), LAMP_OFF = PartialModel.of("create:block/contraption_controls/indicator_4"),
            BLADE = PartialModel.of("create:block/mechanical_harvester/blade"), STICKER_HEAD = PartialModel.of("create:block/sticker/head");

    static void install() {
        ContraptionClient.install();
        ClientRegistry.bindTileEntitySpecialRenderer(TileBearing.class, new Bearing<>());
        ClientRegistry.bindTileEntitySpecialRenderer(TileClockworkBearing.class, new Bearing<>());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockAttachedActor.Tile.class, new Harvester());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockRoller.Tile.class, new Roller());
        com.electrifiedded.archaiclib.modern.cart.client.CartLinkRenderer.install(PartialModel.of("create:entity/minecart_coupling/attachment"), PartialModel.of("create:entity/minecart_coupling/ring"), PartialModel.of("create:entity/minecart_coupling/connector"));
        ClientRegistry.bindTileEntitySpecialRenderer(BlockSticker.Tile.class, new Sticker());
        ClientRegistry.bindTileEntitySpecialRenderer(TilePiston.class, new Shafted<>());
        ClientRegistry.bindTileEntitySpecialRenderer(TilePulley.class, new Pulley());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockGantryShaft.Tile.class, new KineticRenderer<>());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockGantryCarriage.Tile.class, new Carriage());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockInterface.Tile.class, new Interface());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockControls.Tile.class, new Controls());
        ClientRegistry.bindTileEntitySpecialRenderer(com.electrifiedded.create.decor.BlockPlacard.Tile.class, new Placard());
        ClientRegistry.bindTileEntitySpecialRenderer(TileElevator.class, new Elevator());
        ClientRegistry.bindTileEntitySpecialRenderer(com.electrifiedded.create.logistics.TileEjector.class, new Ejector());
        ClientRegistry.bindTileEntitySpecialRenderer(com.electrifiedded.create.kinetics.BlockCuckooClock.Tile.class, new Cuckoo());
        ClientRegistry.bindTileEntitySpecialRenderer(com.electrifiedded.create.decor.BlockBell.Tile.class, new Bell());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(GluePreview.class);
    }

    private static final class Bearing<T extends TileKinetic> extends KineticRenderer<T> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(T t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING6);
            turn(SHAFT_HALF.model(), s, f.getAxis(), angle(t, s, f.getAxis(), 1, partial), f.getOpposite(), false);
            float deg = t instanceof TileBearing ? ((TileBearing) t).shownAngle(partial) : ((TileClockworkBearing) t).shownAngle(partial);
            turn((s.getBlock() == AllContent.WINDMILL_BEARING ? TOP_WOODEN : TOP).model(), s, f.getAxis(), deg, f, true);
        }
    }

    /** a whole shaft through the block */
    private static class Shafted<T extends TileKinetic> extends KineticRenderer<T> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(T t, IBlockState s, float partial) {
            EnumFacing.Axis a = ((com.electrifiedded.archaiclib.modern.kinetics.IRotor) s.getBlock()).rotorAxis(s);
            IBlockState shaft = AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, a);
            turn(stateModel(shaft), shaft, a, angle(t, s, a, 1, partial), null, false);
        }
    }

    private static final class Pulley extends Shafted<TilePulley> {
        @Override protected boolean batched() { return true; }
        @Override public boolean isGlobalRenderer(TilePulley t) { return t.isRunning(); }
        @Override
        protected void parts(TilePulley t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            float o = t.shownOffset(partial);
            // the coil is made for a shaft along z
            turn(COIL.model(), s, EnumFacing.Axis.Y, s.getValue(ModernProps.HORIZONTAL_AXIS) == EnumFacing.Axis.X ? 90 : 0, null, false);
            if (!t.isRunning() && o != 0) return;
            down(o > .25f ? MAGNET : ROPE_HALF_MAGNET, s, o);
            float part = o - (int) o;
            if (o > .75f && (part > .75f || part < .25f)) down(ROPE_HALF, s, part > .75f ? part - 1 : part);
            for (int i = 0; i < o - 1.25f; i++) down(ROPE, s, o - i - 1);
        }
        private static void down(PartialModel m, IBlockState s, float y) { Pose.pushMatrix(); Pose.translate(0, -y, 0); RotorMesh.draw(m.model(), s); Pose.popMatrix(); }
    }

    private static final class Carriage extends Shafted<BlockGantryCarriage.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(BlockGantryCarriage.Tile t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            EnumFacing f = s.getValue(ModernProps.FACING6);
            boolean along = s.getValue(ModernProps.ALONG_FIRST);
            Pose.translate(.5f, .5f, .5f);
            Pose.rotate(f == EnumFacing.UP ? 0 : f == EnumFacing.DOWN ? 180 : -f.getHorizontalAngle(), f == EnumFacing.DOWN ? 1 : 0, f == EnumFacing.DOWN ? 0 : 1, 0);
            if (f.getAxis().isHorizontal()) Pose.rotate(90, 1, 0, 0);
            if (along != (f.getAxis() == EnumFacing.Axis.X)) Pose.rotate(90, 0, 1, 0);
            Pose.translate(0, -9 / 16f, 0);
            Pose.rotate((float) (KineticClock.time(partial) * TileKinetic.degreesPerTick(t.speed()) % 360), 1, 0, 0);
            Pose.translate(-.5f, 1 / 16f, -.5f);
            RotorMesh.draw(GANTRY_COGS.model(), s);
        }
    }

    private abstract static class Plain<T extends net.minecraft.tileentity.TileEntity> extends TileEntitySpecialRenderer<T> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        @Override
        public final void render(T t, double x, double y, double z, float partial, int stage, float alpha) {
            IBlockState s = t.getWorld().getBlockState(t.getPos());
            if (s.getBlock() != t.getBlockType()) return;
            Pose.begin(x + .5, y + .5, z + .5);
            if (!Pose.soft()) bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            Pose.color(1, 1, 1, 1);
            draw(t, s, partial);
            Pose.end();
        }
        abstract void draw(T t, IBlockState s, float partial);
    }

    private static final class Harvester extends Plain<BlockAttachedActor.Tile> {
        private static final float PIVOT_Y = 6 / 16f, PIVOT_Z = 9 / 16f;
        @Override
        void draw(BlockAttachedActor.Tile t, IBlockState s, float partial) {
            if (s.getBlock() != AllContent.HARVESTER) return;
            Pose.rotate(-s.getValue(ModernProps.FACING4).getHorizontalAngle(), 0, 1, 0);
            Pose.translate(-.5f, PIVOT_Y - .5f, PIVOT_Z - .5f);
            Pose.rotate((float) (KineticClock.time(partial) * t.speed % 360), 1, 0, 0);
            Pose.translate(0, -PIVOT_Y, -PIVOT_Z);
            RotorMesh.draw(BLADE.model(), s);
        }
    }

    private static final PartialModel ROLLER_WHEEL = PartialModel.of("create:block/mechanical_roller/wheel"), ROLLER_FRAME = PartialModel.of("create:block/mechanical_roller/frame");
    private static final class Roller extends TileEntitySpecialRenderer<BlockRoller.Tile> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        private final Plain<BlockRoller.Tile> parts = new Plain<BlockRoller.Tile>() {
            @Override
            void draw(BlockRoller.Tile t, IBlockState s, float partial) {
                Pose.rotate(-s.getValue(ModernProps.FACING4).getHorizontalAngle(), 0, 1, 0);
                Pose.pushMatrix();
                Pose.translate(-.5f, -.75f, 9 / 16f);
                Pose.rotate((float) (KineticClock.time(partial) * t.speed % 360), 1, 0, 0);
                Pose.translate(0, -.5f, .5f);
                Pose.rotate(90, 0, 1, 0);
                RotorMesh.draw(ROLLER_WHEEL.model(), s);
                Pose.popMatrix();
                Pose.rotate(180, 0, 1, 0);
                Pose.translate(-.5f, -.5f, -.5f);
                RotorMesh.draw(ROLLER_FRAME.model(), s);
            }
        };
        @Override public void setRendererDispatcher(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher d) { super.setRendererDispatcher(d); parts.setRendererDispatcher(d); }
        @Override
        public void render(BlockRoller.Tile t, double x, double y, double z, float partial, int stage, float alpha) {
            parts.render(t, x, y, z, partial, stage, alpha);
            com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient.drawItems(t, x, y, z);
        }
    }

    private static final class Interface extends Plain<BlockInterface.Tile> {
        @Override
        void draw(BlockInterface.Tile t, IBlockState s, float partial) {
            boolean f = ((BlockInterface) s.getBlock()).fluids;
            EnumFacing to = s.getValue(ModernProps.FACING6);
            if (to.getAxis().isHorizontal()) Pose.rotate(-to.getHorizontalAngle(), 0, 1, 0);
            Pose.rotate(to == EnumFacing.UP ? 0 : to == EnumFacing.DOWN ? 180 : 90, 1, 0, 0);
            float o = t.extension(partial);
            Pose.translate(-.5f, -.5f + o, -.5f);
            RotorMesh.draw((f ? FLUIDS_TOP : ITEMS_TOP).model(), s);
            Pose.translate(0, .375f - o / 2, 0);
            RotorMesh.draw((t.lit() ? f ? FLUIDS_LIT : ITEMS_LIT : f ? FLUIDS_MIDDLE : ITEMS_MIDDLE).model(), s);
        }
    }

    private static final class Controls extends TileEntitySpecialRenderer<BlockControls.Tile> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        private final Plain<BlockControls.Tile> parts = new Plain<BlockControls.Tile>() {
            @Override
            void draw(BlockControls.Tile t, IBlockState s, float partial) {
                Pose.rotate(180 - s.getValue(ModernProps.FACING4).getHorizontalAngle(), 0, 1, 0);
                Pose.translate(-.5f, -.5f, -.5f);
                RotorMesh.draw((t.isOff() ? LAMP_OFF : LAMP_ON).model(), s);
                float d = -t.button(partial) / 24;
                Pose.translate(0, d, d * .325f);
                RotorMesh.draw(BUTTON.model(), s);
            }
        };
        @Override public void setRendererDispatcher(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher d) { super.setRendererDispatcher(d); parts.setRendererDispatcher(d); }
        @Override
        public void render(BlockControls.Tile t, double x, double y, double z, float partial, int stage, float alpha) {
            parts.render(t, x, y, z, partial, stage, alpha);
            com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient.drawItems(t, x, y, z);
        }
    }

    private static PartialModel part(String s) { return PartialModel.of("create:block/" + s); }
    private static final PartialModel LIFT_COIL = part("elevator_pulley/rope_coil"), LIFT_MAGNET = part("elevator_pulley/pulley_magnet"), LIFT_BELT = part("elevator_pulley/rope"), LIFT_HALF = part("elevator_pulley/rope_half"),
            EJECTOR_TOP = part("weighted_ejector/top"), CLOCK_MINUTE = part("cuckoo_clock/minute_hand"), CLOCK_HOUR = part("cuckoo_clock/hour_hand"), CLOCK_LEFT = part("cuckoo_clock/left_door"), CLOCK_RIGHT = part("cuckoo_clock/right_door"),
            CLOCK_PIG = part("cuckoo_clock/pig"), CLOCK_CREEPER = part("cuckoo_clock/creeper"), PECULIAR = part("peculiar_bell"), HAUNTED = part("haunted_bell");

    private static final class Elevator extends Shafted<TileElevator> {
        @Override protected boolean batched() { return true; }
        @Override public boolean isGlobalRenderer(TileElevator t) { return t.isRunning(); }
        @Override
        protected void parts(TileElevator t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            float o = t.shownOffset(partial), a = -s.getValue(ModernProps.FACING4).getHorizontalAngle();
            turn(LIFT_COIL.model(), s, EnumFacing.Axis.Y, a, null, false);
            if (t.isRunning() || o == 0) down(LIFT_MAGNET, s, a, o);
            if (o == 0) return;
            float f = o - (int) o;
            if (f < .25f || f > .75f) down(LIFT_HALF, s, a, f > .75f ? f - 1 : f);
            if (t.isRunning()) for (int i = 0; i < o - .25f; i++) down(LIFT_BELT, s, a, o - i);
        }
        private static void down(PartialModel m, IBlockState s, float a, float y) { Pose.pushMatrix(); Pose.translate(0, -y, 0); turn(m.model(), s, EnumFacing.Axis.Y, 180 + a, null, false); Pose.popMatrix(); }
    }

    private static final class Ejector extends Shafted<com.electrifiedded.create.logistics.TileEjector> {
        @Override protected boolean batched() { return true; }
        private static void lid(EnumFacing f, float a) {
            Pose.translate(.5f, .5f, .5f);
            Pose.rotate(180 - f.getHorizontalAngle(), 0, 1, 0);
            Pose.translate(-.5f, -.5f + 11.25f / 16, -.5f + .75f / 16);
            Pose.rotate(-a, 1, 0, 0);
            Pose.translate(0, -11.25f / 16, -.75f / 16);
        }
        @Override
        protected void parts(com.electrifiedded.create.logistics.TileEjector t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            Pose.pushMatrix();
            lid(s.getValue(ModernProps.FACING4), t.lid(partial) * 70);
            RotorMesh.draw(EJECTOR_TOP.model(), s);
            Pose.popMatrix();
            double x = t.getPos().getX() + .5 - net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerX, z = t.getPos().getZ() + .5 - net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher.staticPlayerZ;
            Pose.shade();
            if (!t.held.isEmpty()) {
                Pose.pushMatrix();
                lid(s.getValue(ModernProps.FACING4), t.lid(partial) * 70);
                Pose.translate(.5f, 15 / 16f, .5f);
                com.electrifiedded.archaiclib.modern.client.LyingItems.draw(t.held, 0, new java.util.Random(0), x, z);
                Pose.popMatrix();
            }
            for (com.electrifiedded.create.logistics.TileEjector.Flying f : t.flying) {
                float a = f.age + partial;
                if (a > t.flightTime()) continue;
                net.minecraft.util.math.Vec3d v = t.pathAt(a).subtract(new net.minecraft.util.math.Vec3d(t.getPos()));
                Pose.pushMatrix();
                Pose.translate(v.x, v.y + 1 / 8f, v.z);
                Pose.scale(.5f, .5f, .5f);
                Pose.rotate(-t.facing().getHorizontalAngle(), 0, 1, 0);
                Pose.rotate(a * 40, 1, 0, 0);
                Pose.item(f.stack, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIXED);
                Pose.popMatrix();
            }
            if (!Pose.soft()) net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        }
    }

    private static final class Cuckoo extends KineticRenderer<com.electrifiedded.create.kinetics.BlockCuckooClock.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(com.electrifiedded.create.kinetics.BlockCuckooClock.Tile t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING4);
            turn(SHAFT_HALF.model(), s, f.getAxis(), angle(t, s, f.getAxis(), 1, partial), f.getOpposite(), false);
            Pose.translate(.5f, .5f, .5f);
            Pose.rotate(-f.rotateYCCW().getHorizontalAngle(), 0, 1, 0);
            Pose.translate(-.5f, -.5f, -.5f);
            swing(CLOCK_HOUR, s, 6, 8, t.hourBefore + net.minecraft.util.math.MathHelper.wrapDegrees(t.hour - t.hourBefore) * partial, true);
            swing(CLOCK_MINUTE, s, 6, 8, t.minuteBefore + net.minecraft.util.math.MathHelper.wrapDegrees(t.minute - t.minuteBefore) * partial, true);
            float d = t.doors(partial);
            swing(CLOCK_LEFT, s, 0, 6, -d, false);
            swing(CLOCK_RIGHT, s, 0, 10, d, false);
            if (t.showing() == 0) return;
            Pose.translate(10 / 16f - d / 270, 0, 0);
            RotorMesh.draw((t.showing() == 1 ? CLOCK_PIG : CLOCK_CREEPER).model(), s);
        }
        private static void swing(PartialModel m, IBlockState s, float y, float z, float deg, boolean hand) {
            Pose.pushMatrix();
            Pose.translate(2 / 16f, y / 16, z / 16);
            Pose.rotate(deg, hand ? 1 : 0, hand ? 0 : 1, 0);
            Pose.translate(-2 / 16f, -y / 16, -z / 16);
            RotorMesh.draw(m.model(), s);
            Pose.popMatrix();
        }
    }

    private static final class Bell extends Plain<com.electrifiedded.create.decor.BlockBell.Tile> {
        @Override
        void draw(com.electrifiedded.create.decor.BlockBell.Tile t, IBlockState s, float partial) {
            EnumFacing a = t.side().rotateYCCW();
            Pose.rotate(t.swing(partial), a.getXOffset(), 0, a.getZOffset());
            Pose.rotate((s.getValue(com.electrifiedded.create.decor.BlockBell.HOLD).ordinal() > 1 ? 90 : 0) - s.getValue(ModernProps.FACING4).getHorizontalAngle(), 0, 1, 0);
            Pose.translate(-.5f, -.5f, -.5f);
            RotorMesh.draw((s.getBlock() == AllContent.HAUNTED_BELL ? HAUNTED : PECULIAR).model(), s);
        }
    }

    private static final class Placard extends TileEntitySpecialRenderer<com.electrifiedded.create.decor.BlockPlacard.Tile> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        @Override
        public void render(com.electrifiedded.create.decor.BlockPlacard.Tile t, double x, double y, double z, float partial, int stage, float alpha) {
            IBlockState s = t.getWorld().getBlockState(t.getPos());
            if (t.item.isEmpty() || s.getBlock() != AllContent.PLACARD) return;
            ModernProps.AttachFace f = s.getValue(ModernProps.FACE);
            net.minecraft.client.renderer.RenderItem r = net.minecraft.client.Minecraft.getMinecraft().getRenderItem();
            boolean block = r.getItemModelMesher().getItemModel(t.item).isGui3d();
            Pose.begin(x + .5, y + .5, z + .5);
            Pose.rotate((f == ModernProps.AttachFace.CEILING ? 180 : 0) - s.getValue(ModernProps.FACING4).getHorizontalAngle(), 0, 1, 0);
            Pose.rotate(f == ModernProps.AttachFace.CEILING ? 90 : f == ModernProps.AttachFace.FLOOR ? -90 : 0, 1, 0, 0);
            Pose.translate(0, 0, -4.5 / 16);
            float k = block ? .5f : .375f;
            Pose.scale(k, k, k);
            Pose.shade();
            Pose.enableRescaleNormal();
            Pose.item(t.item, net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIXED);
            Pose.disableRescaleNormal();
            Pose.end();
        }
    }

    private static final class Sticker extends Plain<BlockSticker.Tile> {
        @Override
        void draw(BlockSticker.Tile t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING6);
            if (f.getAxis().isHorizontal()) Pose.rotate(-f.getHorizontalAngle(), 0, 1, 0);
            Pose.rotate(f == EnumFacing.UP ? 0 : f == EnumFacing.DOWN ? 180 : 90, 1, 0, 0);
            Pose.translate(-.5f, -.5f + t.head(partial) / 4, -.5f);
            RotorMesh.draw(STICKER_HEAD.model(), s);
        }
    }
}
