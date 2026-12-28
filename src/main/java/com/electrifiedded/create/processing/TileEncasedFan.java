/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.air.AirCurrent;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class TileEncasedFan extends TileKinetic implements AirCurrent.Source {
    public final AirCurrent air = new AirCurrent(this);

    @Override public World airWorld() { return world; }
    @Override public BlockPos airPlace() { return pos; }
    @Override public EnumFacing airSide() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockEncasedFan ? s.getValue(ModernProps.FACING6) : EnumFacing.NORTH; }
    @Override public float airSpeed() { return speed(); }
    @Override public boolean airPushes() { return speed() * airSide().getAxisDirection().getOffset() > 0; }
    @Override
    public float airReach() {
        float f = Math.min(Math.abs(speed()) / CreateConfig.fanArgmax, 1);
        return 3 + ((airPushes() ? CreateConfig.fanPush : CreateConfig.fanPull) - 3) * f;
    }
    @Override public boolean airGone() { return isInvalid(); }

    @Override public void onSpeedChanged(float before) { super.onSpeedChanged(before); air.rebuild(); }
    @Override protected void kineticTick() { air.tick(); if (speed() != 0 && world.getTotalWorldTime() % 40 == 0) com.electrifiedded.create.AllAwards.give(this, "encased_fan"); }
    @Override public void airWorked() { com.electrifiedded.create.AllAwards.give(this, "fan_processing"); }
    @Override protected void clientTick() { super.clientTick(); air.tick(); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); air.rebuild(); }
}
