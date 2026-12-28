/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;

import javax.annotation.Nullable;
import java.util.List;

/** Two hands that show the time of day. */
public class TileClockworkBearing extends TileKinetic implements IContraptionDriver, BlockBearing.IAssembler, IValueHost {
    /** hour, minute */
    private final EntityDriven[] hands = new EntityDriven[2];
    private final float[] angle = new float[2], before = new float[2], drift = new float[2];
    private boolean running, pending;
    @Nullable private String error;
    private final ChoiceBox mode = new ChoiceBox("create.contraptions.clockwork.clock_hands", "create.contraptions.clockwork.", new String[]{"hour_first", "minute_first", "hour_first_24"}, 85,
            side -> side.getAxis() == facing().getAxis() ? null : ValueBoxes.onSide(side, 8, 8, 15.5).subtract(new Vec3d(facing().getDirectionVec()).scale(1 / 8d)), v -> sync());
    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return mode; }

    private EnumFacing facing() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockBearing ? s.getValue(ModernProps.FACING6) : EnumFacing.UP; }

    @Override public void toggle() { if (running) letGo(); else pending = true; }
    @Override public boolean isMoving() { return running; }
    @Override public void onSpeedChanged(float was) { super.onSpeedChanged(was); pending = true; }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        if (pending) { pending = false; if (running) { if (speed() == 0) letGo(); } else if (speed() != 0) assemble(); }
        turn();
        if (running && world.getTotalWorldTime() % 3 == 0) sync();
    }
    @Override protected void clientTick() { super.clientTick(); for (int i = 0; i < 2; i++) before[i] = angle[i]; turn(); for (int i = 0; i < 2; i++) drift[i] /= 2; }

    private float target(boolean minutes, boolean day) {
        int time = (int) (world.getWorldTime() * (world.provider.isSurfaceWorld() ? 1 : 24) % 24000), sign = facing().getAxisDirection().getOffset();
        if (minutes) return sign * -6f * (time % 1000 * 60 / 1000);
        int hours = (time / 1000 + 6) % 24, n = day ? 24 : 12;
        return sign * -360f / n * (hours % n);
    }

    private void turn() {
        if (!running) return;
        for (int i = 0; i < 2; i++) {
            EntityDriven e = hands[i];
            if (e != null && e.isDead) { hands[i] = e = null; }
            if (e != null && e.contraption != null && e.contraption.stalled) continue;
            float most = degreesPerTick(Math.abs(speed())) / (i == 0 ? 2 : 1);
            boolean minutes = i == 0 == (mode.value() == 1);
            float way = MathHelper.wrapDegrees(target(minutes, i == 0 && mode.value() == 2) - angle[i]);
            angle[i] = (angle[i] + MathHelper.clamp(way, -most, most) + drift[i] / 3) % 360;
            if (e != null) { e.around(facing().getAxis()); e.turnTo(angle[i]); }
        }
    }

    private void assemble() {
        error = null;
        EnumFacing f = facing();
        BearingContraption.Hand hour = new BearingContraption.Hand(f, null, 0), minute = null;
        try {
            if (!hour.assemble(world, pos)) { sync(); return; }
            int n = hour.length();
            if (n > 0) { minute = new BearingContraption.Hand(f, hour, n); if (!minute.assemble(world, pos)) minute = null; }
        } catch (AssemblyException e) { error = e.pack(); sync(); return; }
        hour.removeFrom(world, BlockPos.ORIGIN);
        if (minute != null) minute.removeFrom(world, BlockPos.ORIGIN);
        hands[0] = TileBearing.spawn(this, hour, f.getAxis());
        if (minute != null && !minute.blocks.isEmpty()) hands[1] = TileBearing.spawn(this, minute, f.getAxis());
        com.electrifiedded.create.AllAwards.give(this, "clockwork_bearing");
        com.electrifiedded.create.AllAwards.moved(this, hour);
        if (minute != null) com.electrifiedded.create.AllAwards.moved(this, minute);
        running = true;
        angle[0] = angle[1] = 0;
        world.playSound(null, pos, AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, .5f, 1);
        sync();
    }

    /** the hands always go back to noon first */
    @Override
    public void letGo() {
        for (int i = 0; i < 2; i++) { angle[i] = 0; if (hands[i] != null) { hands[i].turnTo(0); hands[i].disassemble(); hands[i] = null; } }
        if (running && !isInvalid()) { running = false; sync(); }
    }
    @Override public void invalidate() { boolean first = !isInvalid() && world != null && !world.isRemote; if (first) rotorState(); super.invalidate(); if (first) letGo(); }

    @Override public BlockPos driverPos() { return pos; }
    @Override public boolean drives(EntityContraption e) { return hands[0] == e || hands[1] == e; }
    @Override public void attachContraption(EntityDriven e) {
        if (!(e.contraption instanceof BearingContraption.Hand)) return;
        int i = ((BearingContraption.Hand) e.contraption).minute ? 1 : 0;
        hands[i] = e;
        if (!world.isRemote && !running) { running = true; angle[i] = e.angle(); sync(); }
    }
    @Override public void contraptionStalled() { if (!world.isRemote) sync(); }
    @Override public boolean driverValid() { return !isInvalid(); }
    /** a scene moves it */
    public void show(float to) { angle[0] = to; }
    public float shownAngle(float partial) { return before[0] + MathHelper.wrapDegrees(angle[0] - before[0]) * partial; }
    @Override public boolean addHoverLines(List<String> l, boolean sneaking) { return super.addHoverLines(l, sneaking) | TileBearing.errorLines(l, error); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Running", running);
        t.setFloat("HourAngle", angle[0]);
        t.setFloat("MinuteAngle", angle[1]);
        t.setInteger("ScrollValue", mode.value());
        if (error != null) t.setString("LastException", error);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        running = t.getBoolean("Running");
        angle[0] = before[0] = t.getFloat("HourAngle");
        angle[1] = before[1] = t.getFloat("MinuteAngle");
        mode.set(t.getInteger("ScrollValue"));
        error = t.hasKey("LastException") ? t.getString("LastException") : null;
        super.readFromNBT(t);
    }
    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        float[] mine = angle.clone(), shown = before.clone();
        boolean ran = running;
        super.onDataPacket(m, p);
        if (!running) { hands[0] = hands[1] = null; return; }
        if (ran) for (int i = 0; i < 2; i++) { drift[i] = MathHelper.wrapDegrees(angle[i] - mine[i]); angle[i] = mine[i]; before[i] = shown[i]; }
    }
}
