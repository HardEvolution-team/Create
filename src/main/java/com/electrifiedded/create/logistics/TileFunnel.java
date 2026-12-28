/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.create.CreateConfig;
import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.belt.TileBelt;
import com.electrifiedded.create.redstone.TileObserver;
import com.electrifiedded.create.logistics.BlockBeltFunnel.Shape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.items.*;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.List;

public class TileFunnel extends TileModern implements ILineTaker, ISideInput, IValueHost {
    private enum Mode { REST, EXTRACT, PUT_ON }
    /** ticks until a full or empty inventory is asked again */
    private static final int RETRY = 4;

    boolean powered;
    public boolean isPowered() { return powered; }
    private int cooldown;
    /** an inventory that took nothing is not asked before this time */
    private long full;
    /** thrown out last; the next item waits until it is gone */
    private WeakReference<EntityItem> thrown = new WeakReference<>(null);
    public final Flap flap = new Flap();

    @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return !(b.getBlock() instanceof BlockFunnelBase); }

    private IBlockState state() { return world == null ? net.minecraft.init.Blocks.AIR.getDefaultState() : world.getBlockState(pos); }
    @Nullable private IItemHandler inventory(EnumFacing mouth) { return ItemMoves.at(world, pos.offset(mouth.getOpposite()), mouth); }
    /** items in one go */
    private int amount() { return brass() ? filter.amount() : 1; }

    // ---- filter ----

    /** of the brass one */
    public final FilterSlot filter = new FilterSlot(this, this::filterSpot, this::filterChanged) {
        @Override public float valueTilt(EnumFacing side) {
            IBlockState s = state();
            return side.getAxis().isHorizontal() && BlockFunnelBase.facingOf(s) == side && !(s.getBlock() instanceof BlockBeltFunnel && s.getValue(BlockBeltFunnel.SHAPE) == Shape.RETRACTED) ? -22.5f : 0;
        }
    }.counted(() -> mode(state(), false) != Mode.REST);

    boolean brass() { IBlockState s = state(); return s.getBlock() instanceof BlockFunnelBase && ((BlockFunnelBase) s.getBlock()).brass(); }
    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return brass() ? filter : null; }

    @Nullable
    private Vec3d filterSpot(EnumFacing side) {
        IBlockState s = state();
        EnumFacing f = BlockFunnelBase.facingOf(s);
        if (f == null) return null;
        if (f.getAxis().isVertical()) return side.getAxis().isVertical() ? null : ValueBoxes.onSide(side, 8, f == EnumFacing.DOWN ? 14 : 2, 15.5);
        Shape h = s.getBlock() instanceof BlockBeltFunnel ? s.getValue(BlockBeltFunnel.SHAPE) : null;
        if (h == Shape.EXTENDED) return side == EnumFacing.UP ? ValueBoxes.onSide(f, 8, 15.5, 13) : null;
        if (side != f) return null;
        return h == null ? ValueBoxes.onSide(f, 8, 12.2, 8.55) : h == Shape.RETRACTED ? ValueBoxes.onSide(f, 8, 13, 7.5) : ValueBoxes.onSide(f, 8, 12, 8.675);
    }

    private void filterChanged() { cooldown = 0; full = 0; sync(); }

    void power(boolean on) {
        if (powered == on) return;
        powered = on;
        cooldown = 0;
        sync();
    }

    void lookAgain() { full = 0; }

    private Mode mode(IBlockState s) { return mode(s, powered); }
    private Mode mode(IBlockState s, boolean powered) {
        if (powered) return Mode.REST;
        if (s.getBlock() instanceof BlockFunnel) return s.getValue(BlockFunnel.EXTRACTING) ? Mode.EXTRACT : Mode.REST;
        if (!(s.getBlock() instanceof BlockBeltFunnel)) return Mode.REST;
        Shape h = s.getValue(BlockBeltFunnel.SHAPE);
        if (h == Shape.PULLING) return Mode.REST;
        if (h == Shape.PUSHING) return Mode.PUT_ON;
        TileBelt b = BlockBelt.at(world, pos.down());
        return b != null && b.lineMoving() == s.getValue(ModernProps.FACING4) ? Mode.PUT_ON : Mode.REST;
    }

    @Override protected void clientTick() { flap.tick(); }

    @Override
    protected void serverTick() {
        if (cooldown > 0) { cooldown--; return; }
        IBlockState s = state();
        Mode m = mode(s);
        if (m == Mode.REST) return;
        EnumFacing f = BlockFunnelBase.facingOf(s);
        IItemHandler from = inventory(f);
        cooldown = from != null && (m == Mode.PUT_ON ? putOn(from, f) : throwOut(from, f)) ? CreateConfig.extractionTimer : RETRY - 1;
    }

    private AxisAlignedBB mouthSpace(EnumFacing f) {
        AxisAlignedBB b = new AxisAlignedBB(pos);
        return f == EnumFacing.UP ? b : b.expand(0, -1, 0);
    }

    private boolean throwOut(IItemHandler from, EnumFacing f) {
        AxisAlignedBB space = mouthSpace(f);
        EntityItem last = thrown.get();
        if (last != null && !last.isDead && last.getEntityBoundingBox().intersects(space)) return false;
        if (ItemMoves.take(from, filter::test, amount(), filter.exactly(), true).isEmpty()) return false;
        // looked for only when there is something to throw
        List<EntityItem> l = world.getEntitiesWithinAABB(EntityItem.class, space);
        if (!l.isEmpty()) { thrown = new WeakReference<>(l.get(0)); return false; }
        ItemStack s = ItemMoves.take(from, filter::test, amount(), filter.exactly(), false);
        if (s.isEmpty()) return false;
        flap(false);
        TileObserver.funnelPassed(world, pos, s);
        boolean level = f.getAxis().isHorizontal();
        double out = level ? .25 : f == EnumFacing.UP ? .15 : .5;
        EntityItem e = new EntityItem(world, pos.getX() + .5 + f.getXOffset() * out, pos.getY() + (level ? .05 : .5 + f.getYOffset() * out), pos.getZ() + .5 + f.getZOffset() * out, s);
        e.setDefaultPickupDelay();
        e.motionX = e.motionZ = 0;
        e.motionY = f == EnumFacing.UP ? .25 : 0;
        world.spawnEntity(e);
        thrown = new WeakReference<>(e);
        return true;
    }

    private static Carried fresh(ItemStack s) {
        Carried c = Carried.loose(s);
        // comes from no other belt
        c.position = c.prevPosition = 0;
        return c;
    }

    private boolean putOn(IItemHandler from, EnumFacing f) {
        TileEntity t = world.getTileEntity(pos.down());
        if (!(t instanceof ISideInput) || !((ISideInput) t).takesMoving(f)) return false;
        ISideInput to = (ISideInput) t;
        ItemStack s = ItemMoves.take(from, i -> filter.test(i) && to.slideIn(fresh(i), f, true).isEmpty(), amount(), filter.exactly(), false);
        if (s.isEmpty()) return false;
        flap(false);
        TileObserver.funnelPassed(world, pos, s);
        ItemStack rest = to.slideIn(fresh(s), f, false);
        if (!rest.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), rest);
        return true;
    }

    /** into the inventory behind it. @return what does not fit */
    public ItemStack insert(ItemStack s, boolean simulate) {
        EnumFacing f = BlockFunnelBase.facingOf(state());
        IItemHandler to = f == null ? null : inventory(f);
        if (to == null || s.isEmpty() || !filter.test(s)) return s;
        ItemStack rest = ItemHandlerHelper.insertItemStacked(to, s.copy(), simulate);
        if (!simulate && rest.getCount() != s.getCount()) { flap(true); TileObserver.funnelPassed(world, pos, s); }
        return rest;
    }

    /** An item lying on the block at {@code carrier}, for a funnel that takes it off. @return what is left; null if there is no such funnel */
    @Nullable
    public static ItemStack takeOff(World w, BlockPos carrier, ItemStack s) {
        IBlockState b = w.getBlockState(carrier.up());
        TileFunnel t = b.getBlock() instanceof BlockBeltFunnel && b.getValue(BlockBeltFunnel.SHAPE) == Shape.PULLING ? BlockFunnelBase.at(w, carrier.up()) : null;
        if (t == null) return null;
        return t.powered || s.isEmpty() ? s : t.insertUnlessFull(s);
    }

    private ItemStack insertUnlessFull(ItemStack s) {
        long now = world.getTotalWorldTime();
        if (now < full) return s;
        ItemStack rest = insert(s, false);
        if (rest.getCount() == s.getCount()) full = now + RETRY;
        return rest;
    }

    // ---- above a belt ----

    @Override
    public boolean takesFromLine(EnumFacing moving) {
        IBlockState s = state();
        return s.getBlock() instanceof BlockBeltFunnel && s.getValue(ModernProps.FACING4) != moving && s.getValue(BlockBeltFunnel.SHAPE) != Shape.PUSHING;
    }
    @Override public boolean stopsLine(EnumFacing moving) { return state().getValue(ModernProps.FACING4) == moving.getOpposite(); }
    @Override public float takesAt() { return state().getValue(BlockBeltFunnel.SHAPE) == Shape.EXTENDED ? .001f : .5f; }
    @Override public ItemStack takeFromLine(ItemStack s, EnumFacing moving) { return powered ? s : stopsLine(moving) ? insertUnlessFull(s) : insert(s, false); }

    // ---- lying on its back at the end of a belt ----

    @Override
    public boolean takesMoving(EnumFacing moving) {
        IBlockState s = state();
        return s.getBlock() instanceof BlockFunnel && !s.getValue(BlockFunnel.EXTRACTING) && s.getValue(ModernProps.FACING6) == EnumFacing.UP;
    }
    @Override public ItemStack slideIn(Carried c, EnumFacing moving, boolean simulate) { return powered ? c.stack : insert(c.stack, simulate); }

    // ---- flaps ----

    private void flap(boolean inward) { com.electrifiedded.create.AllAwards.give(this, "funnel"); if (hasFlap()) TileBlockEvents.send(this, 0, inward ? 1 : 0); }
    public boolean hasFlap() { EnumFacing f = BlockFunnelBase.facingOf(state()); return f != null && f.getAxis().isHorizontal(); }

    @Override
    public boolean receiveClientEvent(int id, int param) {
        if (id != 0) return super.receiveClientEvent(id, param);
        if (!world.isRemote) return true;
        flap.push(param == 1);
        double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
        world.playSound(x, y, z, SoundEvents.ENTITY_ITEMFRAME_ROTATE_ITEM, SoundCategory.BLOCKS, .125f, 1.5f, false);
        world.playSound(x, y, z, SoundEvents.BLOCK_CLOTH_BREAK, SoundCategory.BLOCKS, .0425f, .75f, false);
        return true;
    }

    // ---- saving ----

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Powered", powered);
        t.setInteger("TransferCooldown", cooldown);
        if (brass()) t.merge(filter.write());
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        powered = t.getBoolean("Powered");
        cooldown = t.getInteger("TransferCooldown");
        filter.read(t);
    }

    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        boolean was = powered;
        super.onDataPacket(m, p);
        if (was != powered) world.markBlockRangeForRenderUpdate(pos, pos);
    }
}
