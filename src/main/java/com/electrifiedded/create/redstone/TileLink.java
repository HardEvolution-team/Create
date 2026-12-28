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

public class TileLink extends TileModern implements LinkNetwork.Member, IValueHost, com.electrifiedded.create.packages.FactoryGauge.Partner {
    private final Set<com.electrifiedded.create.packages.FactoryGauge.Spot> gauges = new LinkedHashSet<>();
    private int fromWorld;
    private boolean fromGauge;
    @Override public boolean gaugeReads() { return receiver(); }
    @Override public boolean gaugePowered() { return received > 0; }
    @Override public void gaugeChanged(@Nullable Boolean ok) { if (ok == null || receiver()) return; fromGauge = ok; send(ok ? 15 : fromWorld); }
    @Override public Set<com.electrifiedded.create.packages.FactoryGauge.Spot> gauges() { return gauges; }
    @Override public boolean gaugeDisplay() { return false; }
    @Override public EnumFacing gaugeSide() { return world.getBlockState(pos).getValue(ModernProps.FACING6); }
    void signal(int s) { fromWorld = s; send(fromGauge && !gauges.isEmpty() ? 15 : s); }

    boolean powered;
    int received;
    private int sent;
    private boolean joined, changed;
    private final ItemField first = new ItemField("create.logistics.firstFrequency", f -> spot(f, true), s -> set(true, s)), last = new ItemField("create.logistics.secondFrequency", f -> spot(f, false), s -> set(false, s));

    private boolean receiver() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockLink && s.getValue(BlockLink.RECEIVER); }

    // ---- network ----

    @Override public Object linkKey() { return LinkNetwork.key(first.stack(), last.stack()); }
    @Override public int linkSends() { return receiver() ? 0 : sent; }
    @Override public boolean linkListens() { return receiver(); }
    @Override public void linkReceives(int p) { if (received != p) { received = p; changed = true; } }

    void send(int strength) {
        if (powered != strength > 0) { powered = strength > 0; sync(); }
        if (sent == strength) return;
        sent = strength;
        markDirty();
        LinkNetwork.changed(this);
    }
    void modeChanged() { sent = received = 0; powered = false; changed = true; sync(); LinkNetwork.changed(this); }

    private void set(boolean one, ItemStack s) {
        LinkNetwork.leave(this);
        (one ? first : last).put(s);
        sync();
        LinkNetwork.join(this);
    }

    @Override
    protected void serverTick() {
        if (!joined) { joined = true; LinkNetwork.join(this); }
        if (!changed) return;
        changed = false;
        if (!receiver()) return;
        powered = received > 0;
        sync();
        BlockLink.tell(world, pos, world.getBlockState(pos));
        for (com.electrifiedded.create.packages.FactoryGauge.Spot g : gauges) { com.electrifiedded.create.packages.FactoryGauge.Panel p = g.in(world); if (p != null) p.readLinks(); }
    }
    @Override public void onBlockGone() { com.electrifiedded.create.packages.FactoryGauge.partnerGone(world, this, pos); }
    private void gone() { if (joined && !world.isRemote) { joined = false; LinkNetwork.leave(this); } }
    @Override public void invalidate() { gone(); super.invalidate(); }
    @Override public void onChunkUnload() { gone(); super.onChunkUnload(); }
    @Override protected Object look() { return powered; }

    ItemStack frequency(boolean one) { return (one ? first : last).stack(); }

    // ---- fields ----

    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return first; }
    @Override public IValueBox[] valuesOn(EnumFacing side) { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockLink && s.getValue(ModernProps.FACING6) == side ? new IValueBox[]{first, last} : NO_VALUES; }
    private Vec3d spot(EnumFacing f, boolean one) { return ValueBoxes.onSide(f, 8, one != f.getAxis().isVertical() ? 10.5 : 5.5, 3.01); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("Receive", received);
        t.setInteger("FromWorld", fromWorld);
        t.setBoolean("FromGauge", fromGauge);
        t.setTag("Gauges", com.electrifiedded.create.packages.FactoryGauge.write(gauges));
        t.setInteger("Transmit", sent);
        t.setBoolean("Powered", powered);
        t.setTag("FrequencyFirst", first.stack().writeToNBT(new NBTTagCompound()));
        t.setTag("FrequencyLast", last.stack().writeToNBT(new NBTTagCompound()));
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        boolean again = joined && world != null && !world.isRemote;
        if (again) LinkNetwork.leave(this);
        super.readFromNBT(t);
        received = t.getInteger("Receive");
        fromWorld = t.getInteger("FromWorld");
        fromGauge = t.getBoolean("FromGauge");
        com.electrifiedded.create.packages.FactoryGauge.read(gauges, t.getTagList("Gauges", 10));
        sent = t.getInteger("Transmit");
        powered = t.getBoolean("Powered");
        first.put(new ItemStack(t.getCompoundTag("FrequencyFirst")));
        last.put(new ItemStack(t.getCompoundTag("FrequencyLast")));
        if (again) LinkNetwork.join(this);
    }
}
