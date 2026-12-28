/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.KineticText;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.create.CreateConfig;
import com.electrifiedded.create.belt.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

/** Holds a stack back and deals it out to its open sides and those of the tunnels beside it, as filters and mode say. */
public class TileBrassTunnel extends TileTunnel implements IValueHost, IGoggleInfo {
    private static final int SPLIT = 0, FORCED_SPLIT = 1, ROUND_ROBIN = 2, FORCED_ROUND_ROBIN = 3, NEAREST = 4, RANDOM = 5, SYNC = 6;
    private static final String[] MODES = {"split", "forced_split", "round_robin", "forced_round_robin", "prefer_nearest", "randomize", "synchronize"};

    public final FilterSlot[] filters = new FilterSlot[4];
    public final ChoiceBox mode = new ChoiceBox("create.logistics.when_multiple_outputs_available", "create.tunnel.selection_mode.", MODES, 52,
            f -> f == EnumFacing.UP ? new Vec3d(.5, 15.5 / 16, .5) : null, v -> { for (TileBrassTunnel t : group()) { t.mode.set(v); t.sync(); } });

    private ItemStack stack = ItemStack.EMPTY;
    @Nullable private EnumFacing from;
    /** ticks until the stack is dealt out; -1 = look for ways out */
    private int wait = -1;
    private int turn;
    private boolean fresh, released, placed = true;
    private List<Way> ways = new ArrayList<>();

    /** a side of one of the tunnels */
    private static final class Way {
        final TileBrassTunnel tunnel;
        final EnumFacing side;
        Way(TileBrassTunnel t, EnumFacing s) { tunnel = t; side = s; }
    }

    public TileBrassTunnel() { for (int i = 0; i < 4; i++) filters[i] = new FilterSlot(this, f -> f.getAxis().isVertical() ? null : ValueBoxes.onSide(f, 8, 13, 15.5), this::sync); }

    @Nullable
    @Override
    public IValueBox valueOn(EnumFacing side) {
        if (side == EnumFacing.UP) return deals() ? mode : null;
        return opens(side) ? filters[side.getHorizontalIndex()] : null;
    }

    // ---- the tunnels beside it ----

    private Axis axis() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockTunnel ? s.getValue(BlockTunnel.AXIS) : Axis.X; }

    @Nullable
    private TileBrassTunnel beside(boolean left) {
        Axis a = axis();
        EnumFacing f = BlockTunnel.left(a);
        BlockPos p = pos.offset(left ? f.getOpposite() : f);
        TileEntity t = world.isBlockLoaded(p) ? world.getTileEntity(p) : null;
        return t instanceof TileBrassTunnel && ((TileBrassTunnel) t).axis() == a && ((TileBrassTunnel) t).anyFlap() ? (TileBrassTunnel) t : null;
    }
    /** itself first */
    public boolean joined(BlockPos o) { for (TileBrassTunnel t : group()) if (t.pos.equals(o)) return true; return false; }
    private List<TileBrassTunnel> group() {
        List<TileBrassTunnel> l = new ArrayList<>();
        l.add(this);
        if (anyFlap()) for (int i = 0; i < 2; i++) for (TileBrassTunnel t = beside(i == 0); t != null && l.size() < 256; t = t.beside(i == 0)) l.add(t);
        return l;
    }
    /** whether there is a choice at all */
    private boolean deals() {
        if (!anyFlap()) return false;
        if (beside(true) != null || beside(false) != null) return true;
        Axis a = axis();
        for (EnumFacing f : EnumFacing.HORIZONTALS) if (f.getAxis() != a && hasFlap(f)) return true;
        return false;
    }

    // ---- in ----

    private boolean lets(EnumFacing side, ItemStack s) {
        if (opens(side)) return filters[side.getHorizontalIndex()].test(s);
        TileEntity t = world.getTileEntity(pos.offset(side));
        return !(t instanceof TileFunnel) || ((TileFunnel) t).filter.test(s);
    }
    private boolean unfiltered(EnumFacing side) {
        if (opens(side)) return filters[side.getHorizontalIndex()].isEmpty();
        TileEntity t = world.getTileEntity(pos.offset(side));
        return !(t instanceof TileFunnel) || ((TileFunnel) t).filter.isEmpty();
    }
    private boolean free() { return stack.isEmpty() && !released; }

    private void hold(ItemStack s, @Nullable EnumFacing side) {
        stack = s;
        from = side;
        wait = -1;
        fresh = !s.isEmpty();
        sync();
    }

    @Override
    public boolean entersTunnel(Carried c, EnumFacing moving) {
        EnumFacing side = moving.getOpposite();
        if (opens(side) && !filters[side.getHorizontalIndex()].test(c.stack)) return false;
        if (!deals()) return true;
        if (world.isRemote || !stack.isEmpty() || c.stack.isEmpty()) return false;
        hold(c.stack.copy(), side);
        passedTunnel(side, true);
        c.stack = ItemStack.EMPTY;
        return false;
    }

    // ---- out ----

    @Override
    protected void serverTick() {
        super.serverTick();
        if (placed) {
            // takes on the mode of the others
            placed = false;
            for (int i = 0; i < 2; i++) { TileBrassTunnel t = beside(i == 0); if (t != null) { mode.set(t.mode.value()); sync(); break; } }
        }
        if (wait > 0) wait--;
        TileBelt b = stack.isEmpty() && !released ? null : BlockBelt.at(world, pos.down());
        if (b == null || b.speed() == 0) return;
        if (wait == -1 && !plan()) return;
        if (wait != 0) return;
        wait = -1;
        List<Way> l = ways;
        ways = new ArrayList<>();
        l.removeIf(w -> w.tunnel.isInvalid() || w.tunnel == this && w.side == from);
        List<Way> chosen = new ArrayList<>(l);
        chosen.removeIf(w -> w.tunnel.unfiltered(w.side));
        l.removeAll(chosen);
        // the ones with a filter first
        deal(chosen);
        deal(l);
    }

    /** @return false: nothing to do now */
    private boolean plan() {
        ways.clear();
        List<TileBrassTunnel> g = group();
        if (mode.value() == SYNC) {
            boolean none = true, all = true;
            for (TileBrassTunnel t : g) { none &= t.stack.isEmpty(); all &= !t.stack.isEmpty(); }
            if (none || all) for (TileBrassTunnel t : g) t.released = all;
            if (!released) return false;
        } else released = false;
        if (stack.isEmpty()) return false;
        for (TileBrassTunnel t : g) t.waysOut(t == this, ways);
        ways.removeIf(w -> w.tunnel.push(w.side, stack, true) == null);
        if (ways.isEmpty()) return false;
        wait = fresh ? 2 : CreateConfig.brassTunnelTimer;
        fresh = false;
        return true;
    }

    private void waysOut(boolean own, List<Way> l) {
        TileBelt b = BlockBelt.at(world, pos.down());
        if (b == null) return;
        EnumFacing on = b.lineMoving();
        // the stack came along the belt: to the sides first
        for (int pass = 0; pass < (own ? 2 : 1); pass++) for (EnumFacing d : EnumFacing.HORIZONTALS) {
            if (own && pass == 0 == (d.getAxis() == on.getAxis()) || d == on.getOpposite() || d == on && b.speed() == 0 || !opens(d)) continue;
            BlockPos p = pos.down().offset(d);
            if (!world.isBlockLoaded(p)) continue;
            IBlockState above = world.getBlockState(p.up());
            // it would come back at once
            if (above.getBlock() instanceof BlockBeltFunnel && above.getValue(BlockBeltFunnel.SHAPE) == BlockBeltFunnel.Shape.PULLING && BlockFunnelBase.facingOf(above) == d) continue;
            TileEntity t = world.getTileEntity(p);
            if (t instanceof ISideInput ? ((ISideInput) t).takesMoving(d) : d == on && open(p, d)) l.add(new Way(this, d));
        }
    }
    private boolean open(BlockPos p, EnumFacing d) { return world.getBlockState(p).getBlockFaceShape(world, p, d.getOpposite()) != BlockFaceShape.SOLID; }

    /** @return what stays; null = nothing gets out there */
    @Nullable
    private ItemStack push(EnumFacing side, ItemStack s, boolean simulate) {
        if (s.isEmpty()) return s;
        TileBelt b = BlockBelt.at(world, pos.down());
        if (b == null || !lets(side, s)) return null;
        BlockPos p = pos.down().offset(side);
        TileEntity t = world.isBlockLoaded(p) ? world.getTileEntity(p) : null;
        if (t instanceof ISideInput) {
            if (!((ISideInput) t).takesMoving(side)) return null;
            Carried c = Carried.loose(s.copy());
            c.position = c.prevPosition = 0;
            ItemStack rest = ((ISideInput) t).slideIn(c, side, simulate);
            if (!simulate && rest.getCount() < s.getCount()) passedTunnel(side, false);
            return rest;
        }
        if (side != b.lineMoving() || !world.isBlockLoaded(p) || !open(p, side)) return null;
        if (simulate) return ItemStack.EMPTY;
        passedTunnel(side, false);
        double v = Math.max(Math.abs(b.lineSpeed()), .125);
        EntityItem e = new EntityItem(world, pos.getX() + .5 + side.getXOffset() * .6, pos.getY() + .1, pos.getZ() + .5 + side.getZOffset() * .6, s.copy());
        e.motionX = side.getXOffset() * v;
        e.motionY = .125;
        e.motionZ = side.getZOffset() * v;
        e.setDefaultPickupDelay();
        e.velocityChanged = true;
        world.spawnEntity(e);
        return ItemStack.EMPTY;
    }

    private void deal(List<Way> l) {
        int n = l.size(), m = mode.value();
        if (n == 0 || stack.isEmpty()) return;
        boolean force = m == FORCED_SPLIT || m == FORCED_ROUND_ROBIN, split = m == SPLIT || m == FORCED_SPLIT, robin = m == ROUND_ROBIN || m == FORCED_ROUND_ROBIN;
        int start = m == RANDOM ? world.rand.nextInt(n) : m == NEAREST || m == SYNC ? 0 : turn % n, have = stack.getCount();
        // how much each one would take
        int[] room = new int[n], give = new int[n];
        int open = 0;
        for (int i = 0; i < n; i++) {
            ItemStack rest = l.get(i).tunnel.push(l.get(i).side, stack, true);
            room[i] = rest == null ? 0 : have - rest.getCount();
            if (room[i] > 0) open++; else if (force && split) return;
        }
        if (open == 0) return;
        int left = have;
        if (split) {
            // evenly; what does not fit goes to those that still have room
            for (boolean any = true; left > 0 && any; ) {
                any = false;
                int ready = 0;
                for (int i = 0; i < n; i++) if (give[i] < room[i]) ready++;
                if (ready == 0) break;
                int each = left / ready, more = left % ready;
                for (int k = 0; k < n && left > 0; k++) {
                    int i = (start + k) % n;
                    if (give[i] >= room[i]) continue;
                    int c = Math.min(each + (more-- > 0 ? 1 : 0), room[i] - give[i]);
                    give[i] += c;
                    left -= c;
                    any |= c > 0;
                }
                if (force) break;
            }
            if (force && left > 0) return;
        } else for (int k = 0; k < n && left > 0; k++) {
            int i = (start + k) % n;
            if (room[i] == 0) { if (force) return; continue; }
            give[i] = Math.min(left, room[i]);
            left -= give[i];
            // whole stacks, one way at a time
            if (robin) { turn = i; break; }
        }
        for (int i = 0; i < n; i++) {
            if (give[i] == 0) continue;
            ItemStack rest = l.get(i).tunnel.push(l.get(i).side, ItemHandlerHelper.copyStackWithSize(stack, give[i]), false);
            left += rest == null ? give[i] : rest.getCount();
        }
        stack = left == 0 ? ItemStack.EMPTY : ItemHandlerHelper.copyStackWithSize(stack, left);
        if (stack.isEmpty()) from = null;
        turn = (turn + 1) % n;
        sync();
    }

    // ---- by hand ----

    boolean giveTo(EntityPlayer p) {
        boolean any = false;
        for (TileBrassTunnel t : group()) {
            if (t.stack.isEmpty()) continue;
            any = true;
            if (world.isRemote) continue;
            ItemHandlerHelper.giveItemToPlayer(p, t.stack);
            t.hold(ItemStack.EMPTY, null);
        }
        if (any && !world.isRemote) world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .2f, 1 + world.rand.nextFloat());
        return any;
    }

    void dropAll() {
        for (FilterSlot f : filters) f.drop();
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), stack);
        stack = ItemStack.EMPTY;
    }

    @Override
    public boolean addGoggleLines(List<String> l, boolean sneaking) {
        List<ItemStack> s = new ArrayList<>();
        for (TileBrassTunnel t : group()) if (!t.stack.isEmpty()) s.add(t.stack);
        if (s.isEmpty()) return false;
        KineticText.line(l, 0, KineticText.tr("tooltip.brass_tunnel.contains"));
        for (ItemStack i : s) KineticText.line(l, 0, TextFormatting.GREEN + KineticText.tr("tooltip.brass_tunnel.contains_entry", i.getDisplayName(), i.getCount()));
        KineticText.line(l, 0, TextFormatting.DARK_GRAY + KineticText.tr("tooltip.brass_tunnel.retrieve"));
        return true;
    }

    // ---- saving, inventory ----

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setTag("StackToDistribute", stack.writeToNBT(new NBTTagCompound()));
        t.setInteger("StackEnteredFrom", from == null ? -1 : from.getIndex());
        t.setInteger("PreviousIndex", turn);
        t.setInteger("ScrollValue", mode.value());
        t.setBoolean("SyncedOutput", released);
        NBTTagCompound f = new NBTTagCompound();
        for (EnumFacing d : EnumFacing.HORIZONTALS) if (!filters[d.getHorizontalIndex()].isEmpty()) f.setTag(d.getName(), filters[d.getHorizontalIndex()].write());
        t.setTag("Filters", f);
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        placed = false;
        stack = new ItemStack(t.getCompoundTag("StackToDistribute"));
        int f = t.hasKey("StackEnteredFrom") ? t.getInteger("StackEnteredFrom") : -1;
        from = f < 0 ? null : EnumFacing.byIndex(f);
        turn = Math.max(0, t.getInteger("PreviousIndex"));
        mode.set(t.getInteger("ScrollValue"));
        released = t.getBoolean("SyncedOutput");
        for (EnumFacing d : EnumFacing.HORIZONTALS) filters[d.getHorizontalIndex()].read(t.getCompoundTag("Filters").getCompoundTag(d.getName()));
        // the plan is made anew
        ways.clear();
        wait = -1;
    }

    private final IItemHandler inventory = new IItemHandler() {
        @Nullable private IItemHandler belt() { return ItemMoves.at(world, pos.down(), EnumFacing.UP); }
        @Override public int getSlots() { return 1; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { return deals() || belt() == null ? stack : belt().getStackInSlot(0); }
        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) {
            if (!deals()) return belt() == null ? s : belt().insertItem(0, s, simulate);
            if (s.isEmpty() || !free()) return s;
            int n = Math.min(s.getCount(), s.getMaxStackSize());
            if (!simulate) hold(ItemHandlerHelper.copyStackWithSize(s, n), null);
            return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - n);
        }
        @Nonnull @Override public ItemStack extractItem(int slot, int n, boolean simulate) { return belt() == null ? ItemStack.EMPTY : belt().extractItem(0, n, simulate); }
    };
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(inventory) : super.getCapability(c, f); }
}
