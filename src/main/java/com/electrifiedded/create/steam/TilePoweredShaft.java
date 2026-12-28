/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.steam;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.fluids.BlockTank;
import com.electrifiedded.create.fluids.TileTank;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;


public class TilePoweredShaft extends TileGenerator {
    /** the first of several engines keeps it */
    @Nullable private BlockPos engine;
    private float power;
    private int dir = 1;

    boolean takes(BlockPos p) { return engine == null || engine.equals(p); }
    public boolean isDrivenBy(BlockPos p) { return p.equals(engine); }
    public float power() { return power; }
    void drive(BlockPos from, int d, float p) {
        engine = from.toImmutable();
        if (power == p && dir == d) return;
        power = p;
        dir = d;
        updateGenerated();
    }
    void release(BlockPos from) {
        if (!isDrivenBy(from)) return;
        engine = null;
        power = 0;
        dir = 0;
        updateGenerated();
    }
    private int gear() { return power >= 1 ? 4 : 1 + Math.min(2, (int) (power * 4)); }
    @Override public float generatedSpeed() { return power > 0 ? dir * 16 * gear() : 0; }
    @Override protected float ownCapacity() { return power * StressValues.capacityOf(AllContent.STEAM_ENGINE) / gear(); }

    @Override public boolean addGoggleLines(List<String> l, boolean sneaking) { return false; }
    boolean engineLines(List<String> l, boolean sneaking) { return super.addGoggleLines(l, sneaking); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("Direction", dir);
        if (engine != null) { t.setLong("Engine", engine.toLong()); t.setFloat("EnginePower", power); }
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        dir = t.getInteger("Direction");
        engine = t.hasKey("Engine") ? BlockPos.fromLong(t.getLong("Engine")) : null;
        power = engine == null ? 0 : t.getFloat("EnginePower");
        super.readFromNBT(t);
    }
}
