/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.KineticText;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import com.electrifiedded.create.processing.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;

import javax.annotation.Nonnull;
import java.util.List;

/** One stack on its way down. */
public class TileChute extends TileModern implements ISideInput, IGoggleInfo, IValueHost {
    private static final int TAKES = 16, RETRY = 4;
    /** rpm of fans above and below, as far as it gets here; positive = up */
    private float pull, push;

    private ItemStack item = ItemStack.EMPTY;
    /** 1 = top, 0 = bottom */
    private float at, prev;
    private boolean takes;
    private int wait;

    public ItemStack item() { return item; }

    // ---- the smart one ----

    boolean powered;
    public final FilterSlot filter = new FilterSlot(this, f -> f.getAxis().isVertical() ? null : ValueBoxes.onSide(f, 8, 11, 15.5), () -> { wait = 0; sync(); }).counted(this::extracts);

    private boolean smart() { return world != null && state().getBlock() instanceof BlockSmartChute; }
    @Override public IValueBox valueOn(EnumFacing side) { return smart() ? filter : null; }
    /** an amount only makes sense in front of an inventory */
    private boolean extracts() {
        if (world == null) return false;
        BlockPos p = pos.offset(motion() > 0 ? EnumFacing.DOWN : EnumFacing.UP);
        IBlockState s = world.getBlockState(p);
        return !(s.getBlock() instanceof BlockChute) && !s.getBlock().isReplaceable(world, p);
    }
    private int most() { return smart() ? filter.amount() : TAKES; }
    private boolean accepts(ItemStack s) { return item.isEmpty() && !powered && filter.test(s); }

    void power(boolean on) {
        if (powered == on) return;
        powered = on;
        wait = 0;
        sync();
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager m, net.minecraft.network.play.server.SPacketUpdateTileEntity p) {
        boolean was = powered;
        super.onDataPacket(m, p);
        if (was != powered) world.markBlockRangeForRenderUpdate(pos, pos);
    }
    public float height(float partial) { return prev + (at - prev) * partial; }

    private void set(ItemStack s, float height) {
        item = s;
        at = prev = height;
        wait = 0;
        sync();
        if (world != null && !s.isEmpty()) com.electrifiedded.create.AllAwards.give(this, "chute");
    }

    private IBlockState state() { return world.getBlockState(pos); }

    private void tick() {
        prev = at;
        IBlockState s = state();
        if (item.isEmpty() || !(s.getBlock() instanceof BlockChute)) return;
        float move = motion();
        if (move > 0) { rise(s, move); return; }
        float next = at + move;
        if (next < .5f) {
            if (!pass(s, true)) next = .5f;
            else if (next < 0) {
                pass(s, world.isRemote);
                return;
            }
        }
        at = next;
        // positions change without a packet
        if (!world.isRemote && at != prev) world.markChunkDirty(pos, this);
    }

    @Override protected void clientTick() { tick(); }

    @Override
    protected void serverTick() {
        IBlockState s = state();
        if (!(s.getBlock() instanceof BlockChute)) return;
        takes = !powered && BlockChute.open(s) && BlockChute.facing(world.getBlockState(pos.up())) != EnumFacing.DOWN;
        if (world.getTotalWorldTime() % 4 == 0) air(s);
        if (!item.isEmpty()) { tick(); return; }
        if (wait > 0) { wait--; return; }
        if (powered) return;
        if (motion() > 0) { suck(s); return; }
        IItemHandler from = world.getTileEntity(pos.up()) instanceof TileChute ? null : ItemMoves.at(world, pos.up(), EnumFacing.DOWN);
        ItemStack in = from == null ? ItemStack.EMPTY : ItemMoves.take(from, filter::test, most(), filter.exactly(), false);
        if (in.isEmpty()) wait = RETRY; else set(in, 1);
    }

    // ---- fans ----

    /** blocks per tick */
    private float motion() {
        float m = (push + pull) / 64;
        return (MathHelper.clamp(m, -20, 20) - (m <= 0 ? 4 : 0)) / 20;
    }

    /** the chutes that end in this one */
    private List<TileChute> inputs() {
        List<TileChute> l = new java.util.ArrayList<>();
        for (EnumFacing f : EnumFacing.VALUES) {
            if (f == EnumFacing.UP) continue;
            BlockPos p = f == EnumFacing.DOWN ? pos.up() : pos.up().offset(f);
            TileChute t = BlockChute.at(world, p);
            if (t != null && BlockChute.facing(world.getBlockState(p)) == f) l.add(t);
        }
        return l;
    }

    private float fan(BlockPos p, EnumFacing facing) {
        TileEntity t = world.isBlockLoaded(p) ? world.getTileEntity(p) : null;
        return t instanceof TileEncasedFan && ((TileEncasedFan) t).airSide() == facing ? ((TileEncasedFan) t).speed() : 0;
    }

    /** goes on from chute to chute */
    private void air(IBlockState s) {
        float l = fan(pos.up(), EnumFacing.DOWN), h = 0;
        if (l == 0) for (TileChute t : inputs()) l += t.pull;
        EnumFacing f = s.getValue(BlockChute.FACING);
        if (f == EnumFacing.DOWN) h = fan(pos.down(), EnumFacing.UP);
        TileChute below = h != 0 ? null : BlockChute.at(world, BlockChute.target(pos, f));
        if (below != null && below.push != 0) h = below.push / Math.max(1, below.inputs().size());
        if (l == pull && h == push) return;
        pull = l;
        push = h;
        wait = 0;
        sync();
    }

    private void rise(IBlockState s, float move) {
        float next = at + move;
        if (next > .5f) {
            if (!passUp(s, true)) next = Math.max(at, .5f);
            else if (next > 1) { passUp(s, world.isRemote); return; }
        }
        at = next;
        if (!world.isRemote && at != prev) world.markChunkDirty(pos, this);
    }

    /** into an inventory, a chute or out at the top */
    private boolean passUp(IBlockState s, boolean simulate) {
        if (powered) return false;
        if (wait > 0) { wait--; return false; }
        if (BlockChute.open(s) && !(world.getTileEntity(pos.up()) instanceof TileChute)) {
            IItemHandler to = ItemMoves.at(world, pos.up(), EnumFacing.DOWN);
            if (to != null) {
                if (world.isRemote) return false;
                ItemStack rest = ItemHandlerHelper.insertItemStacked(to, item, simulate);
                boolean fits = rest.getCount() != item.getCount();
                if (!simulate && fits) set(rest, at);
                if (!fits) wait = RETRY;
                return fits;
            }
        }
        List<TileChute> in = inputs();
        TileChute best = null;
        for (TileChute t : in) if (t.accepts(item) && t.motion() > 0 && (best == null || t.motion() > best.motion())) best = t;
        if (best != null) {
            if (!simulate) { best.set(item, 0); set(ItemStack.EMPTY, 0); }
            return true;
        }
        if (!in.isEmpty() || !BlockChute.open(s) || !world.isBlockLoaded(pos.up()) || BlockFunnelBase.facingOf(world.getBlockState(pos.up())) == EnumFacing.UP || world.isSideSolid(pos.up(), EnumFacing.DOWN)) return false;
        if (!simulate) {
            float v = motion();
            EntityItem e = new EntityItem(world, pos.getX() + .5, pos.getY() + 1.1, pos.getZ() + .5, item);
            e.setDefaultPickupDelay();
            e.motionX = e.motionZ = 0;
            e.motionY = v * 2;
            set(ItemStack.EMPTY, 0);
            world.spawnEntity(e);
        }
        return true;
    }

    /** from below: out of an inventory, off a belt, or what lies there */
    private void suck(IBlockState s) {
        wait = RETRY;
        if (s.getValue(BlockChute.FACING) != EnumFacing.DOWN || world.getTileEntity(pos.down()) instanceof TileChute) return;
        IItemHandler from = ItemMoves.at(world, pos.down(), EnumFacing.UP);
        if (from != null) {
            ItemStack in = ItemMoves.take(from, filter::test, most(), filter.exactly(), false);
            if (!in.isEmpty()) set(in, 0);
            return;
        }
        float v = Math.abs(push + pull), reach = v >= 128 ? 3 : v >= 64 ? 2 : v >= 32 ? 1 : v / 32;
        for (int i = 1; i <= reach; i++) if (world.isSideSolid(pos.down(i), EnumFacing.UP)) reach = i - 1;
        if (reach <= 0) return;
        AxisAlignedBB b = new AxisAlignedBB(pos.getX() + .05, pos.getY() - reach, pos.getZ() + .05, pos.getX() + .95, pos.getY(), pos.getZ() + .95);
        for (EntityItem e : world.getEntitiesWithinAABB(EntityItem.class, b)) {
            if (e.isDead || e.cannotPickup() && e.motionY > 0 || !filter.test(e.getItem())) continue;
            ItemStack in = e.getItem().copy();
            float y = (float) (e.posY - pos.getY());
            e.setDead();
            set(in, Math.min(y, 0));
            return;
        }
    }

    /** @return whether the item gets on, or part of it */
    private boolean pass(IBlockState s, boolean simulate) {
        if (powered) return false;
        if (wait > 0) { wait--; return false; }
        EnumFacing f = s.getValue(BlockChute.FACING);
        IItemHandler to = world.getTileEntity(pos.down()) instanceof TileChute ? null : ItemMoves.at(world, pos.down(), EnumFacing.UP);
        if (to != null) {
            // the server knows whether it fits
            if (world.isRemote) return false;
            ItemStack rest = ItemHandlerHelper.insertItemStacked(to, item, simulate);
            boolean fits = rest.getCount() != item.getCount();
            if (!simulate && fits) set(rest, at);
            if (fits) return true;
            if (f == EnumFacing.DOWN) { wait = RETRY; return false; }
        }
        TileChute next = BlockChute.at(world, BlockChute.target(pos, f));
        if (next != null) {
            if (!next.accepts(item)) return false;
            if (!simulate) {
                next.set(item, f == EnumFacing.DOWN ? 1 : .51f);
                set(ItemStack.EMPTY, 0);
            }
            return true;
        }
        // nothing falls out of a slanting one
        if (f != EnumFacing.DOWN || !world.isBlockLoaded(pos.down()) || BlockFunnelBase.facingOf(world.getBlockState(pos.down())) == EnumFacing.DOWN || world.isSideSolid(pos.down(), EnumFacing.UP)) return false;
        if (!simulate) {
            EntityItem e = new EntityItem(world, pos.getX() + .5, pos.getY() - .25, pos.getZ() + .5, item);
            e.setDefaultPickupDelay();
            e.motionX = e.motionZ = 0;
            e.motionY = -.25;
            set(ItemStack.EMPTY, 0);
            world.spawnEntity(e);
        }
        return true;
    }

    void dropAll() {
        filter.drop();
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), item);
        item = ItemStack.EMPTY;
    }

    @Override public boolean takesMoving(EnumFacing moving) { return takes; }

    final IItemHandler items = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { return item; }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) {
            if (s.isEmpty() || !accepts(s)) return s;
            int n = Math.min(s.getCount(), s.getMaxStackSize());
            if (!simulate) set(ItemHandlerHelper.copyStackWithSize(s, n), motion() > 0 ? 0 : 1);
            return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - n);
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int n, boolean simulate) {
            n = Math.min(n, item.getCount());
            if (n <= 0) return ItemStack.EMPTY;
            ItemStack out = ItemHandlerHelper.copyStackWithSize(item, n);
            if (!simulate) set(ItemHandlerHelper.copyStackWithSize(item, item.getCount() - n), at);
            return out;
        }
    };

    @Override
    public boolean addGoggleLines(List<String> l, boolean sneaking) {
        KineticText.line(l, 0, KineticText.tr("tooltip.chute.header"));
        if (pull != 0) KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr(pull > 0 ? "tooltip.chute.fans_pull_up" : "tooltip.chute.fans_push_down"));
        if (push != 0) KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr(push > 0 ? "tooltip.chute.fans_push_up" : "tooltip.chute.fans_pull_down"));
        if (pull == 0 && push == 0) KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr("tooltip.chute.no_fans_attached"));
        boolean up = motion() > 0;
        KineticText.line(l, 0, TextFormatting.YELLOW + "-> " + KineticText.tr(up ? "tooltip.chute.items_move_up" : "tooltip.chute.items_move_down"));
        if (!item.isEmpty()) KineticText.line(l, 0, TextFormatting.GREEN + KineticText.tr("tooltip.chute.contains", item.getDisplayName(), item.getCount()));
        return true;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setTag("Item", item.writeToNBT(new NBTTagCompound()));
        t.setFloat("ItemPosition", at);
        if (smart()) { t.setBoolean("Powered", powered); t.merge(filter.write()); }
        t.setFloat("Pull", pull);
        t.setFloat("Push", push);
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        item = new ItemStack(t.getCompoundTag("Item"));
        at = prev = t.getFloat("ItemPosition");
        powered = t.getBoolean("Powered");
        filter.read(t);
        pull = t.getFloat("Pull");
        push = t.getFloat("Push");
    }

    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items) : super.getCapability(c, f);
    }
}
