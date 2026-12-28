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

/** The pulse repeater: gives a short pulse some time after it got a signal. Subclasses count in other ways. */
public class TileTimedDiode extends TileModern implements IValueBox {
    boolean powered;
    /** of the interval, in ticks */
    int count, most = first();

    protected int first() { return 2; }
    /** 0..1 */
    public float progress() { return MathHelper.clamp(count, 0, Math.max(2, most)) / (float) Math.max(2, most); }
    @Override protected Object look() { return powered; }

    protected final boolean powering() { return world.getBlockState(pos).getValue(BlockTimedDiode.POWERING); }
    /** server only */
    protected final void give(boolean on) {
        IBlockState s = world.getBlockState(pos);
        if (!world.isRemote && s.getValue(BlockTimedDiode.POWERING) != on) ((BlockTimedDiode) s.getBlock()).set(world, pos, s.withProperty(BlockTimedDiode.POWERING, on));
    }

    // the client counts too, for the lamp
    @Override protected void clientTick() { run(); }
    @Override protected void serverTick() { run(); }
    private void run() {
        if (!(world.getBlockState(pos).getBlock() instanceof BlockTimedDiode)) return;
        int was = count;
        count();
        if (was != count && !world.isRemote) world.markChunkDirty(pos, this);
    }

    protected void count() {
        if (count <= 0 && !powered) return;
        if (count > most + 1) {
            if (!powered && !powering()) count = 0;
            return;
        }
        count++;
        if (count == most - 1) give(true);
        if (count == most + 1) give(false);
    }

    /** a signal lasts longer */
    public static class Extender extends TileTimedDiode {
        @Override
        protected void count() {
            if (powered) { give(true); count = most; return; }
            if (count <= 0) return;
            if (count == 1) give(false);
            count--;
        }
    }

    /** a pulse again and again; a signal stops it */
    public static class Timer extends TileTimedDiode {
        @Override protected int first() { return 20; }
        @Override
        protected void count() {
            count = powered || count >= most - 1 ? 0 : count + 1;
            give(!powered && (most == 2 ? count == 0 : count <= 1));
        }
    }

    // ---- field ----

    private static final String[] UNITS = {"ticks", "seconds", "minutes"};
    private static final int[] TICKS = {1, 20, 1200};
    @Override public String valueTitle() { return "create.logistics.redstone_interval"; }
    @Override public int valueColumns() { return 60; }
    @Override public int valueMilestone() { return 10; }
    @SuppressWarnings("deprecation") @Override public String[] valueRows() { String[] l = new String[3]; for (int i = 0; i < 3; i++) l[i] = net.minecraft.util.text.translation.I18n.translateToLocal("create.generic.unit." + UNITS[i]); return l; }
    @Override public int valueRow() { return most > 1200 ? 2 : most > 60 ? 1 : 0; }
    @Override public int valueColumn() { return most / TICKS[valueRow()]; }
    @Override public void applyValue(int row, int column) { most = Math.max(2, Math.max(1, column) * TICKS[row]); count = MathHelper.clamp(count, 0, most); sync(); }
    @Override public String valueText(int row, int column) { int v = Math.max(1, column); return row == 0 ? Math.max(2, v) + "t" : row == 1 ? "0:" + (v < 10 ? "0" : "") + v : v + ":00"; }
    @Override public String valueShort() { return most < 60 ? most + "t" : most < 1200 ? most / 20 + "s" : most / 1200 + "m"; }
    @Nullable @Override public Vec3d valueSpot(EnumFacing side) { return side == EnumFacing.UP ? new Vec3d(.5, 2.6 / 16, .5) : null; }
    @Override public boolean valueTakes(ItemStack held) { return !(held.getItem() instanceof WrenchItem); }
    @Override public void valueTapped(EntityPlayer p, EnumHand hand) { Block b = world.getBlockState(pos).getBlock(); if (b instanceof BlockTimedDiode) ((BlockTimedDiode) b).toggle(world, pos); }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("State", count); t.setInteger("ScrollValue", most); t.setBoolean("Powered", powered); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); count = t.getInteger("State"); most = t.hasKey("ScrollValue") ? MathHelper.clamp(t.getInteger("ScrollValue"), 2, 72000) : first(); powered = t.getBoolean("Powered"); }
}
