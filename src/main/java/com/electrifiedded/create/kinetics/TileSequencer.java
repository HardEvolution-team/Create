/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.kinetics.ISplitShaft;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

public class TileSequencer extends TileKinetic implements ISplitShaft, TileMessages.Receiver {
    public static final int MOST = 5;
    public enum Kind {
        /** degrees, blocks of a piston, ticks */
        TURN_ANGLE("angle", 360, 45, 90), TURN_DISTANCE("distance", 128, 5, 5), DELAY("duration", 600, 20, 10), AWAIT("", 0, 0, 0), END("", 0, 0, 0);
        public final String parameter;
        public final int most, shiftStep, standard;
        Kind(String p, int most, int shift, int standard) { parameter = p; this.most = most; shiftStep = shift; this.standard = standard; }
        public boolean turns() { return this == TURN_ANGLE || this == TURN_DISTANCE; }
        public String key() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public enum Pace {
        FORWARD_FAST(2, ">>"), FORWARD(1, "->"), BACK(-1, "<-"), BACK_FAST(-2, "<<");
        public final int factor;
        public final String label;
        Pace(int f, String l) { factor = f; label = l; }
    }
    public static final class Instruction {
        public Kind kind;
        public Pace pace = Pace.FORWARD;
        public int value;
        public Instruction(Kind k) { kind = k; value = Math.max(1, k.standard); }
        /** units per tick */
        float progress(float rpm) { rpm = Math.abs(rpm * pace.factor); return kind == Kind.TURN_ANGLE ? degreesPerTick(rpm) : kind == Kind.TURN_DISTANCE ? rpm / 512 : kind == Kind.DELAY ? 1 : 0; }
    }
    public final List<Instruction> list = new ArrayList<>();
    private int running = -1;
    private float done;
    /** ticks after the end: what is driven stops at its goal by itself */
    private int over;
    private boolean powered, stopped;

    public TileSequencer() { list.add(new Instruction(Kind.TURN_ANGLE)); list.add(new Instruction(Kind.END)); }
    /** index of the instruction; -1 = idle */
    public int running() { return running; }
    private int factor() { return running < 0 || running >= list.size() || !list.get(running).kind.turns() ? 0 : list.get(running).pace.factor; }
    @Override public float shaftFactor(EnumFacing side) { return !hasSource() || side == sourceSide() ? 1 : factor(); }

    void signal(boolean on) {
        boolean rises = on && !powered;
        powered = on;
        if (running >= 0) { if (rises && list.get(running).kind == Kind.AWAIT) run(running + 1); return; }
        if (rises && speed() != 0) run(0);
    }
    private void run(int i) {
        // what hangs on it is connected again with the new ratio
        if (factor() != 0) detach();
        running = i < 0 || i >= list.size() || list.get(i).kind == Kind.END ? -1 : i;
        done = 0;
        over = 0;
        restart();
        world.updateComparatorOutputLevel(pos, getBlockType());
        sync();
    }
    @Override
    protected void kineticTick() {
        if (stopped) { stopped = false; if (running >= 0) run(-1); }
        if (running < 0) return;
        Instruction n = list.get(running);
        if (n.kind == Kind.AWAIT) return;
        done += n.progress(speed());
        markDirty();
        if (done >= n.value - 1e-3f && (!n.kind.turns() || ++over > 2)) run(running + 1);
    }
    /** how far a sequence, or a turn of a valve handle, lets this part go: degrees or blocks; -1 = no limit */
    public static double limit(TileKinetic t, Kind k) {
        TileKinetic at = t;
        for (int i = 0; i < 1000 && at.source != null; i++) {
            net.minecraft.tileentity.TileEntity s = at.getWorld().isBlockLoaded(at.source) ? at.getWorld().getTileEntity(at.source) : null;
            if (!(s instanceof TileKinetic)) return -1;
            at = (TileKinetic) s;
            if (at instanceof TileSequencer) {
                TileSequencer q = (TileSequencer) at;
                if (q.factor() == 0 || q.speed() == 0) continue;
                Instruction n = q.list.get(q.running);
                return n.kind != k ? -1 : Math.max(0, n.value - q.done) * Math.abs(t.speed() / (q.speed() * q.factor()));
            }
        }
        return at instanceof TileValveHandle && k == Kind.TURN_ANGLE && at.speed() != 0 ? ((TileValveHandle) at).goal() * Math.abs(t.speed() / at.speed()) : -1;
    }
    /** without a drive the sequence ends; not while the network is being built */
    @Override public void onSpeedChanged(float before) { super.onSpeedChanged(before); if (running >= 0 && speed() == 0) stopped = true; else if (speed() != 0) stopped = false; }

    @Override
    public void tileMessage(EntityPlayer p, NBTTagCompound t) {
        if (running >= 0) run(-1);
        read(t);
        sync();
    }
    public NBTTagCompound instructions() {
        NBTTagList l = new NBTTagList();
        for (Instruction i : list) {
            NBTTagCompound n = new NBTTagCompound();
            n.setString("Type", i.kind.name());
            n.setString("Modifier", i.pace.name());
            n.setInteger("Value", i.value);
            l.appendTag(n);
        }
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("Instructions", l);
        return t;
    }
    private void read(NBTTagCompound t) {
        List<Instruction> l = new ArrayList<>();
        for (NBTBase b : t.getTagList("Instructions", 10)) {
            NBTTagCompound n = (NBTTagCompound) b;
            Instruction i = new Instruction(Kind.END);
            for (Kind k : Kind.values()) if (k.name().equals(n.getString("Type"))) i.kind = k;
            for (Pace q : Pace.values()) if (q.name().equals(n.getString("Modifier"))) i.pace = q;
            i.value = MathHelper.clamp(n.getInteger("Value"), 1, Math.max(1, i.kind.most));
            l.add(i);
            if (i.kind == Kind.END || l.size() == MOST) break;
        }
        if (l.isEmpty()) return;
        list.clear();
        list.addAll(l);
    }
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.merge(instructions());
        t.setInteger("InstructionIndex", running);
        t.setFloat("InstructionProgress", done);
        t.setBoolean("PrevPowered", powered);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        read(t);
        running = t.hasKey("InstructionIndex") ? MathHelper.clamp(t.getInteger("InstructionIndex"), -1, list.size() - 1) : -1;
        done = t.getFloat("InstructionProgress");
        powered = t.getBoolean("PrevPowered");
    }
    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        int was = running;
        super.onDataPacket(m, p);
        if (was != running) world.markBlockRangeForRenderUpdate(pos, pos);
    }
}
