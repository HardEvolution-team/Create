/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.belt;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.belt.BlockBelt.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

/** Part of a belt. The first block is the controller: it has the items and moves what stands on the belt. */
public class TileBelt extends TileKinetic implements ItemLine.Host, ISideInput {
    Slope slope = Slope.HORIZONTAL;
    Casing casing = Casing.NONE;
    boolean covered;
    @Nullable public EnumDyeColor color;
    @Nullable BlockPos controller;
    /** 0 = not yet connected */
    int length, index;
    private ItemLine line;
    private IBlockState last;
    /** {@link #fill} of {@link #last} and what it was made from */
    private IBlockState filled, filledFrom;
    private Slope filledSlope;
    private Casing filledCasing;
    private boolean filledCovered;
    private final Map<Entity, Rider> riders = new HashMap<>();

    private static final class Rider {
        BlockPos on;
        int since;
        Rider(BlockPos p) { on = p; }
    }

    // ---- state ----

    IBlockState fill(IBlockState s) { return s.withProperty(BlockBelt.SLOPE, slope).withProperty(BlockBelt.CASING, casing).withProperty(BlockBelt.COVERED, covered); }

    @Override
    public IBlockState rotorState() {
        IBlockState s = super.rotorState();
        if (s.getBlock() instanceof BlockBelt) last = s;
        if (last == null) return s;
        // asked several times in each frame
        if (last != filledFrom || filledSlope != slope || filledCasing != casing || filledCovered != covered) {
            filled = fill(last);
            filledFrom = last; filledSlope = slope; filledCasing = casing; filledCovered = covered;
        }
        return filled;
    }

    private boolean isBelt() { return rotorState().getBlock() instanceof BlockBelt; }
    private EnumFacing facing() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockBelt ? s.getValue(BlockBelt.FACING) : EnumFacing.NORTH; }

    @Nullable public BlockPos firstBlock() { return controller; }
    public boolean isController() { return pos.equals(controller); }
    @Nullable public TileBelt controllerTile() { return controller == null ? null : isController() ? this : BlockBelt.at(world, controller); }
    /** only of the controller */
    public ItemLine line() { return line == null ? line = new ItemLine(this) : line; }
    public int index() { return index; }

    // ---- rotation ----

    @Override
    protected float customRatio(TileKinetic to, BlockPos d, boolean shafts) {
        return !shafts && to instanceof TileBelt && controller != null && controller.equals(((TileBelt) to).controller) ? 1 : 0;
    }

    @Override
    protected void addConnectionPlaces(List<BlockPos> l) {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockBelt) || !slope.diagonal()) return;
        for (int i = 0; i < 2; i++) { BlockPos p = BlockBelt.next(s, pos, i == 0); if (p != null) l.add(p); }
    }

    // ---- building ----

    /** finds the whole belt and connects it; one with a missing part breaks */
    public static void init(World w, BlockPos pos) {
        BlockPos p = pos;
        for (int i = 0; ; i++) {
            IBlockState s = w.getBlockState(p);
            if (!(s.getBlock() instanceof BlockBelt) || i > 1000) { w.destroyBlock(pos, true); return; }
            BlockPos before = BlockBelt.next(s.getActualState(w, p), p, false);
            if (before == null) break;
            if (!w.isBlockLoaded(before)) return;
            p = before;
        }
        List<BlockPos> chain = BlockBelt.chain(w, p);
        if (chain == null) return;
        if (chain.size() < 2) { w.destroyBlock(p, true); return; }
        List<TileBelt> parts = new ArrayList<>();
        for (BlockPos q : chain) { TileBelt t = BlockBelt.at(w, q); if (t == null) return; parts.add(t); }
        for (int i = 0; i < parts.size(); i++) {
            TileBelt t = parts.get(i);
            t.controller = p;
            t.length = parts.size();
            t.index = i;
        }
        for (TileBelt t : parts) if (!t.isInvalid()) { t.attach(); t.sync(); }
        TileBelt c = parts.get(0);
        if (!c.isInvalid() && !c.slope.carries()) c.line().ejectAll();
    }

    /** takes the connection apart, the blocks stay. @return the items, at their places */
    static List<Carried> dissolve(World w, List<BlockPos> chain) {
        TileBelt c = BlockBelt.at(w, chain.get(0));
        List<Carried> l = c == null ? new ArrayList<>() : c.line().takeAll();
        for (BlockPos p : chain) { TileBelt t = BlockBelt.at(w, p); if (t != null) t.detach(); }
        for (BlockPos p : chain) {
            TileBelt t = BlockBelt.at(w, p);
            if (t == null) continue;
            t.controller = null;
            t.length = t.index = 0;
            t.line = null;
            t.riders.clear();
            t.sync();
        }
        return l;
    }

    // ---- ticking ----

    @Override
    protected void kineticTick() {
        if (length == 0) init(world, pos);
        if (isInvalid() || !isController() || !isBelt()) return;
        line().tick();
        // positions change without a packet
        if (!line().isEmpty() && speed() != 0) world.markChunkDirty(pos, this);
        carry();
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        if (length == 0 || !isController() || !isBelt()) return;
        line().tick();
        carry();
    }

    void stoodOn(Entity e, BlockPos on) {
        if (!EntityCarrier.movesHere(e) || !EntityCarrier.canCarry(e)) return;
        // the game gives a position that it changes afterwards
        on = on.toImmutable();
        Rider r = riders.get(e);
        if (r == null) { riders.put(e, new Rider(on)); e.onGround = true; }
        else if (r.since != 0 || on.equals(new BlockPos(e))) { r.on = on; r.since = 0; }
    }

    private void carry() {
        if (riders.isEmpty()) return;
        if (speed() == 0) { riders.clear(); return; }
        int patience = slope == Slope.HORIZONTAL ? 1 : 3;
        for (Iterator<Map.Entry<Entity, Rider>> i = riders.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<Entity, Rider> n = i.next();
            Entity e = n.getKey();
            Rider r = n.getValue();
            if (r.since > patience || e.world != world || !EntityCarrier.canCarry(e)) { i.remove(); continue; }
            r.since++;
            if (Math.abs(speed()) < 1) continue;
            TileBelt on = BlockBelt.at(world, r.on), below = BlockBelt.at(world, new BlockPos(e));
            // another belt has it already
            if (on == null || below != null && below != on) continue;
            if (!EntityCarrier.carry(e, r.on, facing(), lineSpeed(), climbUnder(on, e), p -> world.isBlockLoaded(p) && world.getBlockState(p).getBlock() instanceof BlockBelt)) r.since--;
        }
    }

    /** the two ends of a slope are half level */
    private int climbUnder(TileBelt t, Entity e) {
        if (!slope.diagonal()) return 0;
        Part p = t.rotorState().getValue(BlockBelt.PART);
        if (p == Part.MIDDLE || p == Part.PULLEY) return slope.climb();
        boolean high = p == (slope == Slope.UPWARD ? Part.END : Part.START), above = e.posY - t.getPos().getY() > 13 / 16f;
        return high != above ? slope.climb() : 0;
    }

    // ---- the line ----

    @Override public World lineWorld() { return world; }
    @Override public int lineLength() { return length; }
    @Override public float lineSpeed() {
        EnumFacing f = facing();
        return speed() / 480 * f.getAxisDirection().getOffset() * (f.getAxis() == Axis.X ? -1 : 1);
    }
    @Override public boolean lineFlat() { return slope == Slope.HORIZONTAL; }
    @Override public EnumFacing lineMoving() { return lineSpeed() < 0 ? facing().getOpposite() : facing(); }
    @Override public BlockPos linePlace(int i) { return pos.offset(facing(), i).up(MathHelper.clamp(i, 0, length - 1) * slope.climb()); }

    @Override
    public Vec3d linePoint(float at) {
        EnumFacing f = facing();
        double up = at < .5f ? 0 : slope.climb() * (Math.min(at, length - .5) - .5), on = slope == Slope.VERTICAL ? 0 : at - .5;
        return new Vec3d(pos.getX() + .5 + f.getXOffset() * on, pos.getY() + .5 + up, pos.getZ() + .5 + f.getZOffset() * on);
    }

    @Override
    public Vec3d lineThrow() {
        float s = Math.signum(lineSpeed());
        EnumFacing f = facing();
        return new Vec3d(f.getXOffset() * s, slope.climb() * s, f.getZOffset() * s);
    }

    @Override public void lineChanged() { sync(); }

    @Override
    public void replace(Carried item, List<Carried> results, @Nullable Carried left) {
        TileBelt c = controllerTile();
        if (c != null) c.line().replace(item, results, left);
    }

    @Override
    public void eachCarried(java.util.function.Consumer<Carried> fn) {
        TileBelt c = slope.carries() ? controllerTile() : null;
        if (c != null) c.line().each(index, fn);
    }

    // ---- items from outside ----

    /** what lies on this segment */
    @Nullable public Carried lying() { TileBelt c = controllerTile(); return c == null ? null : c.line().on(index); }
    @Override public boolean carriesFunnel() { return slope.carries(); }
    @Override public boolean takesMoving(EnumFacing moving) { return slope.carries() && speed() != 0 && lineMoving() != moving.getOpposite(); }

    @Override
    public ItemStack slideIn(Carried i, EnumFacing moving, boolean simulate) {
        TileBelt c = controllerTile();
        if (c == null || !takesMoving(moving)) return i.stack;
        // from belt to belt without a jump; a funnel puts it down at 0
        float lead = moving.getAxis() != Axis.Y && i.prevPosition != 0 && BlockBelt.at(world, pos.offset(moving.getOpposite())) != null ? .26f : 0;
        return c.line().slide(index, i, moving, lead, simulate) ? ItemStack.EMPTY : i.stack;
    }

    /** the place on this block of the belt */
    final IItemHandler items = new IItemHandler() {
        private ItemLine all() { TileBelt c = slope.carries() ? controllerTile() : null; return c == null ? null : c.line(); }
        @Override public int getSlots() { return 1; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { ItemLine l = all(); Carried c = l == null ? null : l.on(index); return c == null ? ItemStack.EMPTY : c.stack; }
        @Nonnull @Override public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) { ItemLine l = all(); return l == null ? s : l.drop(index, s, simulate); }
        @Nonnull @Override public ItemStack extractItem(int slot, int n, boolean simulate) { ItemLine l = all(); return l == null ? ItemStack.EMPTY : l.extract(index, n, simulate); }
    };

    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? slope.carries() : super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        if (c != CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return super.getCapability(c, f);
        return slope.carries() ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items) : null;
    }

    // ---- looks ----

    /** @param to null = washed. Both sides. @return whether it changes */
    boolean paint(@Nullable EnumDyeColor to) {
        if (color == to) return false;
        List<BlockPos> chain = world.isRemote || controller == null ? null : BlockBelt.chain(world, controller);
        if (chain != null) for (BlockPos p : chain) { TileBelt t = BlockBelt.at(world, p); if (t != null) { t.color = to; t.sync(); } }
        return true;
    }

    public boolean encased() { return casing != Casing.NONE; }

    public void encase(Casing c) {
        if (casing == c) return;
        if (casing != Casing.NONE) WrenchItem.breakEffect(world, pos, (casing == Casing.ANDESITE ? AllContent.ANDESITE_CASING : AllContent.BRASS_CASING).getDefaultState());
        casing = c;
        lookAbove();
        sync();
        BlockBelt.lookTunnel(world, pos);
    }

    void lookAbove() {
        boolean c = casing != Casing.NONE && slope == Slope.HORIZONTAL && BlockBelt.covers(world, pos.up());
        if (c == covered) return;
        covered = c;
        sync();
    }

    // ---- saving ----

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setByte("Slope", (byte) slope.ordinal());
        t.setByte("Casing", (byte) casing.ordinal());
        t.setBoolean("Covered", covered);
        if (color != null) t.setByte("Dye", (byte) color.getMetadata());
        if (controller != null) t.setLong("Controller", controller.toLong());
        t.setInteger("Length", length);
        t.setInteger("Index", index);
        if (isController()) t.setTag("Inventory", line().write());
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        slope = Slope.values()[MathHelper.clamp(t.getByte("Slope"), 0, 4)];
        casing = Casing.values()[MathHelper.clamp(t.getByte("Casing"), 0, 2)];
        covered = t.getBoolean("Covered");
        color = t.hasKey("Dye") ? EnumDyeColor.byMetadata(t.getByte("Dye")) : null;
        controller = t.hasKey("Controller") ? BlockPos.fromLong(t.getLong("Controller")) : null;
        length = t.getInteger("Length");
        index = t.getInteger("Index");
        if (isController()) line().read(t.getCompoundTag("Inventory"));
        else line = null;
    }

    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        Slope s = slope;
        Casing c = casing;
        boolean o = covered;
        super.onDataPacket(m, p);
        if (s != slope || c != casing || o != covered) world.markBlockRangeForRenderUpdate(pos, pos);
    }
}
