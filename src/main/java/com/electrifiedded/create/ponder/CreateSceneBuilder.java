/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.archaiclib.modern.world.IRelayWorld;
import com.electrifiedded.create.arm.TileArm;
import com.electrifiedded.create.belt.TileBelt;
import com.electrifiedded.create.client.TrainHat;
import com.electrifiedded.create.contraption.*;
import com.electrifiedded.create.deployer.TileDeployer;
import com.electrifiedded.create.display.*;
import com.electrifiedded.create.fluids.*;
import com.electrifiedded.create.logistics.*;
import com.electrifiedded.create.packages.StockLink;
import com.electrifiedded.create.processing.TileBlazeBurner;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraftforge.items.*;

import java.util.*;
import java.util.function.*;

/** What scenes of this mod can do beyond those of the library. */
public class CreateSceneBuilder extends SceneBuilder {
    private final Effects effects = new Effects();
    private final Worlds world = new Worlds();
    private final Specials special = new Specials();
    public CreateSceneBuilder(SceneBuilder b) { super(b.getScene()); }
    @Override public Effects effects() { return effects; }
    @Override public Worlds world() { return world; }
    @Override public Specials special() { return special; }

    private static void relay(TileEntity t) { if (t != null && t.getWorld() instanceof IRelayWorld) ((IRelayWorld) t.getWorld()).relay(t); }

    public class Effects extends EffectInstructions {
        public ParticleEmitter simpleParticleEmitter(Refs.Bits b, Vec3d m) { return (w, x, y, z) -> b.at(w, x, y, z, m.x, m.y, m.z); }
        public ParticleEmitter particleEmitterWithinBlockSpace(Refs.Bits b, Vec3d m) {
            return (w, x, y, z) -> { Random r = w.client.rand; b.at(w, Math.floor(x) + r.nextDouble(), Math.floor(y) + r.nextDouble(), Math.floor(z) + r.nextDouble(), m.x, m.y, m.z); };
        }
        public void superGlue(BlockPos p, EnumFacing side, boolean full) {
            addInstruction(s -> {
                Random r = s.world.client.rand;
                Vec3d out = new Vec3d(side.getDirectionVec()), at = new Vec3d(p).add(.5, .5, .5).add(out.scale(.5));
                Refs.Bits slime = Refs.Bits.item(new ItemStack(Items.SLIME_BALL));
                double far = Math.sqrt(2) * (full ? 1 : .25 + .25 * (r.nextFloat() - .5));
                for (int i = full ? 40 : 15; i > 0; i--) {
                    double a = r.nextDouble() * Math.PI * 2, u = Math.cos(a), v = Math.sin(a);
                    Vec3d d = side.getAxis() == EnumFacing.Axis.X ? new Vec3d(0, u, v) : side.getAxis() == EnumFacing.Axis.Y ? new Vec3d(u, 0, v) : new Vec3d(u, v, 0), o = d.scale(far);
                    if (full) o = new Vec3d(MathHelper.clamp(o.x, -.5, .5), MathHelper.clamp(o.y, -.5, .5), MathHelper.clamp(o.z, -.5, .5));
                    slime.at(s.world, at.x + o.x, at.y + o.y, at.z + o.z, d.x / 16, d.y / 16, d.z / 16);
                }
            });
        }
        private void ring(BlockPos p, boolean way) {
            addInstruction(s -> {
                TileEntity t = s.world.client.getTileEntity(p);
                if (!(t instanceof TileKinetic)) return;
                IBlockState b = ((TileKinetic) t).rotorState();
                if (!(b.getBlock() instanceof IRotor)) return;
                float v = ((TileKinetic) t).speed(), a = Math.abs(v);
                int kind = a >= KineticConfig.fastRpm ? 2 : a >= KineticConfig.mediumRpm ? 1 : 0;
                IRotor.Cog c = IRotor.cogOf(b);
                float r = c == IRotor.Cog.LARGE ? 1.125f : c == IRotor.Cog.SMALL ? .65f : .5f;
                SpinParticle.ring(s.world.client, p, ((IRotor) b.getBlock()).rotorAxis(b), way ? v > 0 ? 0xeb5e0b : 0x1687a7 : new int[]{0x22FF22, 0x0084FF, 0xFF55FF}[kind], r, r * 1.3f, (10 + 10 * kind) * Math.signum(v));
            });
        }
        public void rotationSpeedIndicator(BlockPos p) { ring(p, false); }
        public void rotationDirectionIndicator(BlockPos p) { ring(p, true); }
    }

    /** moves something by an amount in a time */
    private void slide(BlockPos p, float by, int ticks, ToDoubleFunction<TileEntity> now, BiConsumer<TileEntity, Float> set) {
        addInstruction(new PonderInstruction.Ticking(false, ticks) {
            private float at, step;
            private int done;
            @Override protected void first(PonderScene s) { TileEntity t = s.world.client.getTileEntity(p); at = t == null ? 0 : (float) now.applyAsDouble(t); step = by / ticks; done = 0; }
            @Override public void tick(PonderScene s) { super.tick(s); done++; at += step; s.world.eachTile(p, t -> set.accept(t, at)); }
        });
    }

    public class Worlds extends WorldInstructions {
        public void modifyBlockEntity(BlockPos p, TileKind k, Consumer<Machine> fn) { addInstruction(s -> { if (k.is(s.world, p)) fn.accept(new Machine(s.world, p)); }); }

        public void rotateBearing(BlockPos p, float by, int ticks) {
            slide(p, by, ticks, t -> t instanceof TileBearing ? ((TileBearing) t).shownAngle(1) : t instanceof TileClockworkBearing ? ((TileClockworkBearing) t).shownAngle(1) : 0,
                    (t, v) -> { if (t instanceof TileBearing) ((TileBearing) t).show(v); if (t instanceof TileClockworkBearing) ((TileClockworkBearing) t).show(v); });
        }
        public void movePulley(BlockPos p, float by, int ticks) {
            slide(p, by, ticks, t -> t instanceof TileLinear ? ((TileLinear) t).shownOffset(1) : t instanceof TileElevator ? ((TileElevator) t).shownOffset(1) : 0,
                    (t, v) -> { if (t instanceof TileLinear) ((TileLinear) t).show(v); if (t instanceof TileElevator) ((TileElevator) t).show(v); });
        }
        public void animateBogey(BlockPos p, float by, int ticks) {
            slide(p, by, ticks + 1, t -> t instanceof com.electrifiedded.create.trains.BlockBogey.Tile ? ((com.electrifiedded.create.trains.BlockBogey.Tile) t).way : 0,
                    (t, v) -> { if (t instanceof com.electrifiedded.create.trains.BlockBogey.Tile) ((com.electrifiedded.create.trains.BlockBogey.Tile) t).show(v); });
        }
        public void moveDeployer(BlockPos p, float by, int ticks) { slide(p, by, ticks, t -> t instanceof TileDeployer ? Math.max(0, ((TileDeployer) t).shown) : 0, (t, v) -> { if (t instanceof TileDeployer) ((TileDeployer) t).show(v); }); }

        private void put(PonderScene s, BlockPos p, EnumFacing side, ItemStack i) {
            TileEntity t = s.world.tile(p);
            if (t == null || i.isEmpty()) return;
            EnumFacing way = side.getOpposite();
            if (t instanceof ISideInput) ((ISideInput) t).slideIn(new Carried(i.copy()), way, false);
            else { IItemHandler h = t.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side); if (h != null) ItemHandlerHelper.insertItemStacked(h, i.copy(), false); }
        }
        public void createItemOnBeltLike(BlockPos p, EnumFacing side, ItemStack i) {
            addInstruction(s -> { put(s, p, side, i); relay(s.world.tile(p)); });
            flapFunnel(p.up(), true);
        }
        public ElementLink<BeltItemElement> createItemOnBelt(BlockPos p, EnumFacing side, ItemStack i) {
            ElementLink<BeltItemElement> l = new ElementLink<>(BeltItemElement.class);
            addInstruction(s -> {
                TileEntity t = s.world.tile(p);
                if (!(t instanceof TileBelt)) return;
                put(s, p, side, i);
                TileBelt c = ((TileBelt) t).controllerTile();
                if (c == null) return;
                c.line().tick();
                ((TileBelt) t).eachCarried(x -> { BeltItemElement e = new BeltItemElement(x, c); s.addElement(e); s.linkElement(e, l); });
                relay(c);
            });
            flapFunnel(p.up(), true);
            return l;
        }
        public void removeItemsFromBelt(BlockPos p) {
            addInstruction(s -> {
                TileEntity t = s.world.tile(p);
                if (t instanceof TileBelt) { TileBelt b = (TileBelt) t, c = b.controllerTile(); if (c != null) { c.line().takeNear(b.index() + .5f, .52f); c.line().tick(); relay(c); } return; }
                if (t instanceof TileEjector) ((TileEjector) t).held = ItemStack.EMPTY;
                else if (t instanceof TileDrain) ((TileDrain) t).held = null;
                else if (t instanceof IItemCarrier) { List<Carried> l = new ArrayList<>(); ((IItemCarrier) t).eachCarried(l::add); for (Carried c : l) ((IItemCarrier) t).replace(c, new ArrayList<>(), null); }
                relay(t);
            });
        }
        public void stallBeltItem(ElementLink<BeltItemElement> l, boolean on) { with(l, e -> e.change(c -> c.locked = on)); }
        public void changeBeltItemTo(ElementLink<BeltItemElement> l, ItemStack i) { with(l, e -> e.change(c -> c.stack = i.copy())); }

        public void setKineticSpeed(Selection s, float v) { modifyKineticSpeed(s, f -> v); }
        public void multiplyKineticSpeed(Selection s, float by) { modifyKineticSpeed(s, f -> f * by); }
        public void modifyKineticSpeed(Selection s, UnaryOperator<Float> fn) { modifyBlockEntityNBT(s, BE.Kinetic, n -> n.setFloat("Speed", fn.apply(n.getFloat("Speed")))); }
        public void propagatePipeChange(BlockPos p) { modifyBlockEntity(p, BE.Kinetic, b -> b.onSpeedChanged(0)); }
        public void setFilterData(Selection s, TileKind k, ItemStack f) { modifyBlockEntityNBT(s, k, n -> n.setTag("Filter", Refs.save(f))); }
        public void instructArm(BlockPos p, TileArm.Phase phase, ItemStack held, int point) {
            modifyBlockEntityNBT(scene.util().select().position(p), BE.Arm, n -> {
                n.setString("Phase", phase.name());
                n.setTag("HeldItem", Refs.save(held));
                n.setInteger("TargetPointIndex", point);
                // the same step twice starts over
                n.setFloat("MovementProgress", 0);
                n.setInteger("Step", n.getInteger("Step") + 1);
            });
        }
        public void flapFunnel(BlockPos p, boolean outward) { modifyBlockEntity(p, BE.Funnel, b -> b.flap(!outward)); }
        public void setCraftingResult(BlockPos p, ItemStack s) { modifyBlockEntity(p, BE.MechanicalCrafter, b -> b.setScriptedResult(s)); }
        public void connectCrafterInvs(BlockPos a, BlockPos b) { addInstruction(s -> { Bridge.joinCrafters(s.world, a, b); s.world.redraw(); }); }
        public void toggleControls(BlockPos p) { cycleBlockProperty(p, P.VIRTUAL); }
        public void animateTrainStation(BlockPos p, boolean train) { addInstruction(s -> s.world.eachTile(p, t -> { if (t instanceof com.electrifiedded.create.trains.Station.Tile) ((com.electrifiedded.create.trains.Station.Tile) t).raised = train; })); }
        public void conductorBlaze(BlockPos p, boolean on) { addInstruction(s -> s.world.eachTile(p, t -> { if (t instanceof TileBlazeBurner) ((TileBlazeBurner) t).hat = on; })); }
        public void changeSignalState(BlockPos p, com.electrifiedded.archaiclib.modern.rail.SignalPoint.State v) { modifyBlockEntityNBT(scene.util().select().position(p), BE.Signal, n -> n.setString("State", v.name())); }
        public void setDisplayBoardText(BlockPos p, int line, Object text) { addInstruction(s -> { TileEntity t = s.world.tile(p); if (t instanceof Board) { ((Board) t).write(line, new TextComponentString(text.toString())); relay(t); } }); }
        public void dyeDisplayBoard(BlockPos p, int line, EnumDyeColor c) { addInstruction(s -> { TileEntity t = s.world.tile(p); if (t instanceof Board) { ((Board) t).dye(line, c); relay(t); } }); }
        public void flashDisplayLink(BlockPos p) { addInstruction(s -> { TileEntity t = s.world.client.getTileEntity(p); if (t instanceof BlockDisplayLink.Tile) ((BlockDisplayLink.Tile) t).glow = 2; if (t instanceof StockLink.Tile) ((StockLink.Tile) t).glow = 2; }); }
    }

    public class Specials extends SpecialInstructions {
        public ElementLink<ParrotElement> birbOnTurntable(BlockPos p) { return createBirb(scene.util().vector().centerOf(p), () -> new Spin(p)); }
        public ElementLink<ParrotElement> birbOnSpinnyShaft(BlockPos p) { return createBirb(scene.util().vector().centerOf(p).add(0, .5, 0), () -> new Spin(p)); }
        public void conductorBirb(ElementLink<ParrotElement> l, boolean on) { with(l, e -> e.hat = on ? TrainHat::onParrot : null); }
    }
    private static final class Spin extends ParrotPose {
        private final BlockPos on;
        Spin(BlockPos p) { on = p; }
        @Override public void tick(PonderScene s, EntityParrot e, Vec3d at) { TileEntity t = s.world.client.getTileEntity(on); if (!(t instanceof TileKinetic)) return; e.prevRotationYaw = e.rotationYaw; e.rotationYaw += ((TileKinetic) t).speed() * .3f; }
    }

    /** an item on a belt that the scene keeps an eye on */
    public static final class BeltItemElement extends PonderElement.Tracked<Carried> {
        private final TileBelt on;
        BeltItemElement(Carried c, TileBelt b) { super(c); on = b; }
        void change(Consumer<Carried> fn) { ifPresent(c -> { fn.accept(c); relay(on); }); }
    }
}
