/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.redstone;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.redstone.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

public class TileObserver extends TileModern implements IValueHost {
    /** ticks of signal; an inventory is looked at less often than that */
    private static final int LASTS = 6, LOOKS = 3;
    int left;
    public final com.electrifiedded.archaiclib.modern.filter.FilterSlot filter = new com.electrifiedded.archaiclib.modern.filter.FilterSlot(this, f -> BlockTargeted.fieldSpot(world.getBlockState(pos), f, false), this::sync);
    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return filter; }

    public EnumFacing watchedSide() { return BlockTargeted.target(world.getBlockState(pos)).getOpposite(); }
    @Nullable public TileEntity watched() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockObserver ? world.getTileEntity(pos.offset(BlockTargeted.target(s))) : null; }

    private void give(int ticks) {
        boolean was = left > 0;
        left = Math.max(left, ticks);
        if (!was) turned();
    }
    private void turned() { sync(); world.notifyNeighborsOfStateChange(pos, getBlockType(), false); }

    @Override
    protected void serverTick() {
        IBlockState s = world.getBlockState(pos);
        if (!(s.getBlock() instanceof BlockObserver)) return;
        EnumFacing f = BlockTargeted.target(s);
        if (world.isBlockLoaded(pos.offset(f))) look(pos.offset(f), f.getOpposite());
        if (left > 0 && --left == 0) turned();
    }

    private void look(BlockPos p, EnumFacing side) {
        IBlockState s = world.getBlockState(p);
        if (!filter.isEmpty()) {
            Item i = Item.getItemFromBlock(s.getBlock());
            if (i != Items.AIR && filter.test(new ItemStack(i, 1, s.getBlock().damageDropped(s)))) { give(3); return; }
        }
        TileEntity t = world.getTileEntity(p);
        if (t instanceof com.electrifiedded.archaiclib.modern.logistics.IItemCarrier) {
            ((com.electrifiedded.archaiclib.modern.logistics.IItemCarrier) t).eachCarried(c -> { if (Math.abs(c.position - MathHelper.floor(c.position) - .5f) < .45f && filter.test(c.stack)) give(LASTS); });
            return;
        }
        if (t == null || (world.getTotalWorldTime() + pos.hashCode()) % LOOKS != 0) return;
        net.minecraftforge.items.IItemHandler items = Contents.items(t, side);
        if (items != null) for (int i = 0; i < items.getSlots(); i++) {
            ItemStack in = items.getStackInSlot(i);
            if (!in.isEmpty() && filter.test(in)) { give(LASTS); return; }
        }
        net.minecraftforge.fluids.capability.IFluidHandler tank = Contents.fluids(t, side);
        if (tank != null) for (net.minecraftforge.fluids.capability.IFluidTankProperties k : tank.getTankProperties())
            if (k.getContents() != null && k.getContents().amount > 0 && filter.test(k.getContents())) { give(LASTS); return; }
    }

    /** something went through a funnel */
    public static void funnelPassed(World w, BlockPos funnel, ItemStack s) {
        if (w.isRemote || s.isEmpty()) return;
        for (EnumFacing d : EnumFacing.VALUES) {
            BlockPos p = funnel.offset(d);
            IBlockState o = w.isBlockLoaded(p) ? w.getBlockState(p) : Blocks.AIR.getDefaultState();
            if (!(o.getBlock() instanceof BlockObserver) || BlockTargeted.target(o) != d.getOpposite()) continue;
            TileObserver t = BlockObserver.at(w, p);
            if (t != null && t.filter.test(s)) t.give(4);
        }
    }

    @Override protected Object look() { return left > 0; }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("TurnOff", left); t.merge(filter.write()); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); left = t.getInteger("TurnOff"); filter.read(t); }
}
