/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.create.logistics.BlockTunnel.Shape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;

import javax.annotation.*;

public class TileTunnel extends TileModern implements ILineTunnel {
    /** bits by horizontal index */
    private int flapSides;
    /** also those without a flap, like towards the next tunnel */
    private int openSides;
    /** client side, by horizontal index */
    private final Flap[] flaps = {new Flap(), new Flap(), new Flap(), new Flap()};

    /** null if this side has none */
    @Nullable public Flap flap(EnumFacing f) { return hasFlap(f) ? flaps[f.getHorizontalIndex()] : null; }
    protected boolean opens(EnumFacing f) { return f.getAxis().isHorizontal() && (openSides >> f.getHorizontalIndex() & 1) != 0; }
    protected boolean anyFlap() { return flapSides != 0; }
    protected boolean hasFlap(EnumFacing f) { return f.getAxis().isHorizontal() && (flapSides >> f.getHorizontalIndex() & 1) != 0; }

    void look(IBlockState s) {
        Shape h = s.getValue(BlockTunnel.SHAPE);
        EnumFacing left = BlockTunnel.left(s.getValue(BlockTunnel.AXIS));
        int n = 0, o = 0;
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            boolean open = f == left ? h.left() : f == left.getOpposite() ? h.right() : true;
            if (open) o |= 1 << f.getHorizontalIndex();
            if (open && !BlockTunnel.closedBy(world.getBlockState(pos.offset(f)), f)) n |= 1 << f.getHorizontalIndex();
        }
        if (n == flapSides && o == openSides) return;
        flapSides = n;
        openSides = o;
        sync();
    }

    @Override public void countedTunnel(int n) { com.electrifiedded.create.display.Displays.passed(world, pos, n); }
    @Override protected void clientTick() { for (Flap f : flaps) f.tick(); }

    @Override
    public boolean entersTunnel(Carried c, EnumFacing moving) {
        IBlockState s = world.getBlockState(pos);
        if (c.stack.getCount() <= 1 || !(s.getBlock() instanceof BlockTunnel) || !s.getValue(BlockTunnel.SHAPE).junction() || moving.getAxis() != s.getValue(BlockTunnel.AXIS)) return true;
        for (EnumFacing d : EnumFacing.HORIZONTALS) {
            if (d.getAxis() == moving.getAxis() || !hasFlap(d)) continue;
            BlockPos p = pos.down().offset(d);
            if (!world.isBlockLoaded(p)) return false;
            TileEntity t = world.getTileEntity(p);
            if (!(t instanceof ISideInput) || !((ISideInput) t).takesMoving(d)) continue;
            Carried one = Carried.loose(ItemHandlerHelper.copyStackWithSize(c.stack, 1));
            one.position = one.prevPosition = 0;
            // the client waits for the server to divide the stack
            if (!((ISideInput) t).slideIn(one, d, world.isRemote).isEmpty()) return false;
            if (world.isRemote) continue;
            passedTunnel(d, false);
            c.stack.shrink(1);
            if (c.stack.getCount() <= 1) break;
        }
        return true;
    }

    @Override public void passedTunnel(EnumFacing side, boolean inward) { if (hasFlap(side)) TileBlockEvents.send(this, side.getHorizontalIndex(), inward ? 1 : 0); }

    @Override
    public boolean receiveClientEvent(int id, int param) {
        if (id < 0 || id > 3) return super.receiveClientEvent(id, param);
        if (world.isRemote) flaps[id].push(param == 1);
        return true;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setByte("Flaps", (byte) flapSides); t.setByte("Sides", (byte) openSides); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); flapSides = t.getByte("Flaps"); openSides = t.getByte("Sides"); }

    /** what is on the belt below */
    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? ItemMoves.at(world, pos.down(), EnumFacing.UP) != null : super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(ItemMoves.at(world, pos.down(), EnumFacing.UP)) : super.getCapability(c, f);
    }
}
