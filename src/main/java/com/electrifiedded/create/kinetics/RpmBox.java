package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import com.electrifiedded.archaiclib.modern.value.IValueBox;

/** Speed with a direction: two rows, 1 to 256 rpm. */
interface RpmBox extends IValueBox {
    int MAX = 256;
    int rpmValue();
    void setRpm(int v);

    @Override default int valueColumns() { return MAX; }
    @Override default String[] valueRows() { return new String[]{"\u00a7l\u27f3", "\u00a7l\u27f2"}; }
    @Override default int valueRow() { return rpmValue() < 0 ? 0 : 1; }
    @Override default int valueColumn() { return Math.abs(rpmValue()); }
    @Override default void applyValue(int row, int column) { setRpm(Math.max(1, column) * (row == 0 ? -1 : 1)); }
    @Override default String valueText(int row, int column) { return Math.max(1, column) + valueRows()[row]; }
    @Override default String valueShort() { return String.valueOf(Math.abs(rpmValue())); }
}
