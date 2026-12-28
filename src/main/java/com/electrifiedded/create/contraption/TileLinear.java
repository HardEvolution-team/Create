/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;

import javax.annotation.Nullable;
import java.util.List;

/** Moves blocks along a line: piston and pulley. {@link #offset} = blocks from the drawn-in position. */
public abstract class TileLinear extends TileKinetic implements IContraptionDriver, BlockBearing.IAssembler, IValueHost {
    @Nullable protected EntityDriven moved;
    protected float offset, before, drift;
    protected boolean running, pending;
    /** stands still with its blocks still in the air */
    private boolean waiting;
    /** blocks that a sequence still allows; -1 = no limit */
    private double limit = -1;
    @Nullable private String error;
    private final ChoiceBox mode = new ChoiceBox("create.contraptions.movement_mode", "create.contraptions.movement_mode.", new String[]{"move_place", "move_place_returned", "move_never_place"}, 25, this::spot, v -> { waiting = false; sync(); });
    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return mode; }

    @Nullable protected abstract Vec3d spot(EnumFacing side);
    protected abstract void assemble() throws AssemblyException;
    protected abstract int range();
    protected abstract int startOffset();
    /** of the entity at an offset */
    protected abstract Vec3d place(float offset);
    /** where the offset grows to */
    protected abstract EnumFacing way();
    /** blocks per tick, positive = out */
    protected float velocity() { return MathHelper.clamp(speed() / 512, -.49f, .49f); }
    /** nothing hangs on it */
    protected boolean emptyMoves() { return false; }
    protected void entering(int cell) {}
    protected void putBack() {}

    @Override public void toggle() { pending = true; }
    @Override public boolean isMoving() { return running; }
    protected boolean isStalled() { return moved != null && moved.contraption != null && moved.contraption.stalled; }
    private int grid(float o) { return MathHelper.clamp(Math.round(o), 0, range()); }

    @Override
    public void onSpeedChanged(float was) {
        super.onSpeedChanged(was);
        pending = true;
        waiting = false;
        if (moved != null && moved.contraption != null && was != 0 && Math.signum(was) != Math.signum(speed())) {
            if (!isStalled()) offset = Math.round(offset * 16) / 16f;
            moved.contraption.stop(world);
        }
    }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        if (pending && !waiting) {
            pending = false;
            limit = speed() == 0 ? -1 : com.electrifiedded.create.kinetics.TileSequencer.limit(this, com.electrifiedded.create.kinetics.TileSequencer.Kind.TURN_DISTANCE);
            if (running) { if (speed() == 0) rest(); }
            else if (speed() != 0) {
                error = null;
                try { assemble(); } catch (AssemblyException e) { error = e.pack(); }
                sync();
                return;
            }
        }
        advance();
        if (running && world.getTotalWorldTime() % 3 == 0) sync();
    }
    @Override protected void clientTick() { super.clientTick(); before = offset; advance(); drift *= .5f; }

    private void advance() {
        if (moved != null && moved.isDead) { moved = null; if (!world.isRemote && !emptyMoves()) { running = false; sync(); return; } }
        if (!running || moved == null && !emptyMoves()) return;
        if (!waiting && !isStalled()) {
            float v = velocity();
            if (limit >= 0) { v = (float) MathHelper.clamp(v, -limit, limit); limit = Math.max(0, limit - Math.abs(v)); }
            float to = MathHelper.clamp(offset + v + (world.isRemote ? drift / 2 : 0), 0, range());
            // the cell that its front is about to enter
            int cell = v > 0 ? MathHelper.ceil(to) : MathHelper.floor(to), was = v > 0 ? MathHelper.ceil(offset) : MathHelper.floor(offset);
            if (cell != was && v != 0) {
                if (moved != null && moved.contraption != null && moved.contraption.blocked(world, new BlockPos(place(cell)), v > 0 ? way() : way().getOpposite())) {
                    offset = was;
                    if (!world.isRemote) { moved.moveTo(place(offset)); rest(); }
                    return;
                }
                if (!world.isRemote) { entering(cell); if (!running) return; }
            }
            offset = to;
        }
        if (moved != null) moved.moveTo(place(offset));
        if (!world.isRemote && !waiting && (offset <= 0 && velocity() < 0 || offset >= range() && velocity() > 0)) rest();
    }

    /** puts the blocks down if the mode allows it */
    private void rest() {
        if (mode.value() == 2 || mode.value() == 1 && grid(offset) != startOffset()) { waiting = true; sync(); return; }
        letGo();
    }

    @Override
    public void letGo() {
        if (!running && moved == null) return;
        offset = grid(offset);
        running = waiting = false;
        EntityDriven e = moved;
        moved = null;
        putBack();
        if (e != null) { e.moveTo(place(e, offset)); e.disassemble(); world.playSound(null, pos, AllContent.CONTRAPTION_DISASSEMBLE, SoundCategory.BLOCKS, .5f, 1); }
        if (!isInvalid()) sync();
    }
    private Vec3d place(EntityDriven e, float o) { moved = e; Vec3d v = place(o); moved = null; return v; }

    protected void launch(Contraption c, BlockPos from) {
        com.electrifiedded.create.AllAwards.moved(this, c);
        moved = new EntityDriven(world, this, c);
        running = true;
        moved.put(place(offset));
        world.spawnEntity(moved);
        moved.seatFirstRiders();
        world.playSound(null, pos, AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, .5f, 1);
    }

    @Override public void invalidate() { boolean first = !isInvalid() && world != null && !world.isRemote; if (first) rotorState(); super.invalidate(); if (first) letGo(); }

    @Override public BlockPos driverPos() { return pos; }
    @Override public boolean drives(EntityContraption e) { return moved == e; }
    @Override public void attachContraption(EntityDriven e) { moved = e; if (!world.isRemote && !running) { running = true; sync(); } }
    @Override public void contraptionStalled() { if (!world.isRemote) sync(); }
    @Override public boolean driverValid() { return !isInvalid(); }

    public boolean isRunning() { return running; }
    /** a scene moves it */
    public void show(float to) { offset = to; }
    public float shownOffset(float partial) { return before + (offset - before) * partial; }
    @Override public boolean addHoverLines(List<String> l, boolean sneaking) { return super.addHoverLines(l, sneaking) | TileBearing.errorLines(l, error); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Running", running);
        t.setBoolean("Waiting", waiting);
        t.setDouble("SequencedOffsetLimit", limit);
        t.setFloat("Offset", offset);
        t.setInteger("ScrollValue", mode.value());
        if (error != null) t.setString("LastException", error);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        running = t.getBoolean("Running");
        waiting = t.getBoolean("Waiting");
        limit = t.hasKey("SequencedOffsetLimit") ? t.getDouble("SequencedOffsetLimit") : -1;
        offset = before = t.getFloat("Offset");
        mode.set(t.getInteger("ScrollValue"));
        error = t.hasKey("LastException") ? t.getString("LastException") : null;
        super.readFromNBT(t);
    }
    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        float mine = offset, shown = before;
        boolean ran = running;
        super.onDataPacket(m, p);
        if (!running) { moved = null; return; }
        if (!ran || Math.abs(offset - mine) > 2) return;
        drift = offset - mine;
        offset = waiting ? offset : mine;
        before = shown;
    }
}
