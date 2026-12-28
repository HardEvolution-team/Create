/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.*;

public class TileElevator extends TileKinetic implements IContraptionDriver, BlockBearing.IAssembler {
    /** elevators that carry something: column of contacts (x, side, z) -> pulley */
    private static final Map<World, Map<BlockPos, TileElevator>> ACTIVE = new WeakHashMap<>();
    private static BlockPos key(BlockPos p, EnumFacing side) { return new BlockPos(p.getX(), side.getIndex(), p.getZ()); }
    @Nullable
    static TileElevator of(World w, BlockPos floor, EnumFacing side) {
        TileElevator t = ACTIVE.getOrDefault(w, Collections.emptyMap()).get(key(floor, side));
        return t == null || t.isInvalid() || !t.running ? null : t;
    }

    @Nullable private EntityDriven moved;
    private float offset, before, drift, velocity;
    private boolean running, pending, arrived = true;
    private BlockPos column = BlockPos.ORIGIN;
    /** height of the floor it goes to; its contact above the anchor */
    private int target, contact;
    @Nullable private String error;

    @Override public void toggle() { pending = true; }
    @Override public boolean isMoving() { return running; }
    public boolean isRunning() { return running; }
    /** a scene moves it */
    public void show(float to) { offset = to; }
    public float shownOffset(float partial) { return before + (offset - before) * partial; }
    private Vec3d place() { return new Vec3d(pos.getX(), pos.getY() - 1 - offset, pos.getZ()); }
    private float goal() { return pos.getY() - 1 - target + contact; }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        if (running) ACTIVE.computeIfAbsent(world, w -> new HashMap<>()).put(column, this);
        if (pending) {
            pending = false;
            if (running) letGo();
            else if (speed() != 0) {
                error = null;
                try { assemble(); } catch (AssemblyException e) { error = e.pack(); }
                sync();
            }
            return;
        }
        advance();
        if (running && !arrived && world.getTotalWorldTime() % 3 == 0) sync();
    }
    @Override protected void clientTick() { super.clientTick(); before = offset; advance(); if (running) offset += drift / 2; drift *= .5f; }

    private void advance() {
        if (moved != null && moved.isDead) { moved = null; if (!world.isRemote) { running = false; velocity = 0; sync(); return; } }
        if (!running || moved == null) return;
        boolean stalled = moved.contraption != null && moved.contraption.stalled;
        float diff = goal() - offset;
        if (Math.abs(diff) < 1 / 128f) { offset = goal(); velocity = 0; }
        else if (stalled || speed() == 0) velocity = 0;
        else {
            float most = Math.min(Math.abs(speed()) / 256, 1.99f), gain = .0075f + (.0175f - .0075f) * most, slow = (float) Math.sqrt(2 * Math.abs(diff) * gain);
            float v = MathHelper.clamp(diff, -most, most);
            v = MathHelper.clamp(v, velocity - gain, velocity + gain);
            velocity = MathHelper.clamp(v, -slow, slow);
            float to = offset + velocity;
            int cell = velocity > 0 ? MathHelper.ceil(to) : MathHelper.floor(to), was = velocity > 0 ? MathHelper.ceil(offset) : MathHelper.floor(offset);
            if (cell != was && moved.contraption != null && moved.contraption.blocked(world, pos.down(1 + cell), velocity > 0 ? EnumFacing.DOWN : EnumFacing.UP)) { offset = was; velocity = 0; }
            else offset = to;
        }
        moved.moveTo(place());
        if (!world.isRemote && Math.round(offset) != passed) { passed = Math.round(offset); pass(); }
        boolean there = Math.abs(diff) < .5f;
        if (there == arrived) return;
        arrived = there;
        if (world.isRemote || !there) return;
        BlockElevator.BlockFloor.show(world, floor(target), true, true);
        world.playSound(null, pos.down((int) offset), AllContent.CONTRAPTION_DISASSEMBLE, SoundCategory.BLOCKS, .75f, .8f);
        sync();
    }

    private int passed = Integer.MIN_VALUE;
    /** at a floor: all floors show its name */
    private void pass() {
        int y = highest() - passed;
        List<Integer> l = floors();
        if (!l.contains(y)) return;
        String s = title(y);
        for (int f : l) {
            BlockElevator.BlockFloor.Tile t = BlockElevator.BlockFloor.at(world, floor(f));
            if (t == null || s.equals(t.now)) continue;
            t.now = s;
            t.sync();
            com.electrifiedded.create.display.BlockDisplayLink.each(world, floor(f), k -> k.transfer(), "current_floor");
        }
    }

    // ---- floors ----

    private BlockPos floor(int y) { return new BlockPos(column.getX(), y, column.getZ()); }
    private EnumFacing side() { return EnumFacing.byIndex(column.getY()); }
    private int highest() { return pos.getY() - 1 + contact; }
    /** from the lowest to the highest */
    private List<Integer> floors() {
        List<Integer> l = new ArrayList<>();
        for (int y = Math.max(0, highest() - CreateConfig.ropeLength); y <= highest(); y++) {
            IBlockState s = world.getBlockState(floor(y));
            if (s.getBlock() instanceof BlockElevator.BlockFloor && s.getValue(ModernProps.FACING4) == side()) l.add(y);
        }
        return l;
    }
    /** the floor at which it stands with its doors open; null on the way */
    @Nullable BlockElevator.BlockFloor.Tile stop() { return running && arrived ? BlockElevator.BlockFloor.at(world, floor(target)) : null; }
    /** its own name, or a number that counts on from the floor below */
    private String title(int y) {
        int n = -1;
        for (int f : floors()) {
            BlockElevator.BlockFloor.Tile t = BlockElevator.BlockFloor.at(world, floor(f));
            String s = t == null ? "" : t.name;
            n++;
            if (!s.isEmpty()) try { n = Integer.parseInt(s); } catch (NumberFormatException e) { /* a word */ }
            if (f == y) return s.isEmpty() ? String.valueOf(n) : s;
        }
        return "?";
    }
    private String stopName(int y) { BlockElevator.BlockFloor.Tile t = BlockElevator.BlockFloor.at(world, floor(y)); return t == null ? "" : t.about; }
    void call(int y) {
        List<Integer> l = floors();
        if (!l.contains(y)) return;
        target = y;
        if (Math.abs(goal() - offset) >= .5f) arrived = false;
        for (int f : l) BlockElevator.BlockFloor.show(world, floor(f), f == y, f == y && arrived);
        sync();
    }
    /** from the controls inside: one floor up, or down; starts anew at the end */
    void next(EntityPlayer p, boolean down) {
        List<Integer> l = floors();
        if (l.isEmpty()) return;
        int i = l.indexOf(target);
        int y = l.get(Math.floorMod(i < 0 ? 0 : i + (down ? -1 : 1), l.size()));
        call(y);
        p.sendStatusMessage(new TextComponentTranslation("%s: %s", new TextComponentTranslation("create.elevator_contact.floor_identifier"), title(y) + (stopName(y).isEmpty() ? "" : " - " + stopName(y))), true);
    }

    // ---- start and end ----

    private void assemble() throws AssemblyException {
        int n = 0;
        while (n < CreateConfig.ropeLength && pos.getY() - n - 1 >= 0) {
            BlockPos p = pos.down(n + 1);
            IBlockState s = world.getBlockState(p);
            if (s.getCollisionBoundingBox(world, p) != Block.NULL_AABB && !s.getBlock().isReplaceable(world, p)) break;
            n++;
        }
        BlockPos at = pos.down(n + 1);
        Moved c = new Moved(n);
        c.assemble(world, at);
        if (c.blocks.isEmpty()) return;
        MovedBlock found = null;
        for (MovedBlock b : c.blocks.values()) {
            if (b.state.getBlock() != AllContent.REDSTONE_CONTACT || b.state.getValue(ModernProps.FACING6).getAxis() == EnumFacing.Axis.Y) continue;
            if (found != null) throw new AssemblyException("too_many_contacts");
            found = b;
        }
        if (found == null) throw new AssemblyException("no_contacts");
        EnumFacing f = found.state.getValue(ModernProps.FACING6);
        BlockPos to = at.add(found.pos).offset(f);
        BlockPos col = key(to, f.getOpposite());
        if (of(world, to, f.getOpposite()) != null) throw new AssemblyException("column_conflict");
        column = col;
        contact = found.pos.getY();
        offset = before = n;
        velocity = 0;
        target = to.getY();
        c.removeFrom(world, BlockPos.ORIGIN);
        for (int y = 0; y <= highest(); y++) {
            IBlockState s = world.getBlockState(floor(y));
            if (s.getBlock() == AllContent.REDSTONE_CONTACT && s.getValue(ModernProps.FACING6) == side()) world.setBlockState(floor(y), AllContent.ELEVATOR_CONTACT.getDefaultState().withProperty(ModernProps.FACING4, side()), 3);
        }
        moved = new EntityDriven(world, this, c);
        running = arrived = true;
        moved.put(place());
        world.spawnEntity(moved);
        moved.seatFirstRiders();
        ACTIVE.computeIfAbsent(world, w -> new HashMap<>()).put(column, this);
        call(target);
        world.playSound(null, pos, AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, .5f, 1);
    }

    @Override
    public void letGo() {
        if (!running && moved == null) return;
        ACTIVE.getOrDefault(world, new HashMap<>()).remove(column, this);
        offset = Math.round(offset);
        running = false;
        velocity = 0;
        EntityDriven e = moved;
        moved = null;
        if (e != null) { e.moveTo(place()); e.disassemble(); world.playSound(null, pos, AllContent.CONTRAPTION_DISASSEMBLE, SoundCategory.BLOCKS, .5f, 1); }
        for (int f : floors()) BlockElevator.BlockFloor.show(world, floor(f), false, f == target && offset == goal());
        offset = before = 0;
        if (!isInvalid()) sync();
    }
    @Override public void invalidate() { boolean first = !isInvalid() && world != null && !world.isRemote; if (first) rotorState(); super.invalidate(); if (first) letGo(); }
    @Override public void onChunkUnload() { super.onChunkUnload(); if (!world.isRemote) ACTIVE.getOrDefault(world, new HashMap<>()).remove(column, this); }

    @Override public BlockPos driverPos() { return pos; }
    @Override public boolean drives(EntityContraption e) { return moved == e; }
    @Override public void attachContraption(EntityDriven e) { moved = e; if (!world.isRemote && !running) { running = true; sync(); } }
    @Override public void contraptionStalled() { if (!world.isRemote) sync(); }
    @Override public boolean driverValid() { return !isInvalid(); }
    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).expand(0, -offset - 1, 0); }
    @Override public boolean addHoverLines(List<String> l, boolean sneaking) { return super.addHoverLines(l, sneaking) | TileBearing.errorLines(l, error); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Running", running);
        t.setBoolean("Arrived", arrived);
        t.setFloat("Offset", offset);
        t.setFloat("Velocity", velocity);
        t.setInteger("Target", target);
        t.setInteger("ContactY", contact);
        t.setLong("Column", column.toLong());
        if (error != null) t.setString("LastException", error);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        running = t.getBoolean("Running");
        arrived = t.getBoolean("Arrived");
        offset = before = t.getFloat("Offset");
        velocity = t.getFloat("Velocity");
        target = t.getInteger("Target");
        contact = t.getInteger("ContactY");
        column = BlockPos.fromLong(t.getLong("Column"));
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
        offset = mine;
        before = shown;
    }

    public static class Moved extends TilePulley.Moved {
        public Moved() {}
        Moved(int rope) { super(rope); }
        @Override public String kindId() { return "create:elevator"; }
        @Nullable TileElevator pulley() { TileEntity t = entity instanceof EntityDriven && ((EntityDriven) entity).driverTile() != null ? ((EntityDriven) entity).driverTile() : null; return t instanceof TileElevator ? (TileElevator) t : null; }
    }
}
