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

public class TileNixieTube extends TileModern {
    /** null = the strength of the signal */
    @Nullable String text;
    private int number, strength;

    @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return !(b.getBlock() instanceof BlockNixieTube); }

    public void show(@Nullable String s, int number) {
        text = s;
        this.number = number;
        if (s == null) strength = world.getRedstonePowerFromNeighbors(pos);
        sync();
    }
    void measure() {
        int n = world.getRedstonePowerFromNeighbors(pos);
        if (text != null || n == strength) return;
        strength = n;
        sync();
    }

    /** the text of the row, or the signal */
    public String whole() { return text == null ? String.valueOf(strength) : text; }

    /** @param i 0 = left tube, 1 = right */
    public String sign(int i) {
        if (text == null) return i == 0 ? strength < 10 ? "0" : "1" : String.valueOf(strength % 10);
        int at = number * 2 + i;
        return at < text.length() ? text.substring(at, at + 1) : " ";
    }

    @Override public double getMaxRenderDistanceSquared() { return 128 * 128; }
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        if (text != null) { t.setString("CustomText", text); t.setInteger("CustomTextIndex", number); }
        t.setInteger("RedstoneStrength", strength);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        text = t.hasKey("CustomText") ? t.getString("CustomText") : null;
        number = Math.max(0, t.getInteger("CustomTextIndex"));
        strength = t.getInteger("RedstoneStrength");
    }
}
