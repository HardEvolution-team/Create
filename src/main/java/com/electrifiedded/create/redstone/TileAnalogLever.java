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

public class TileAnalogLever extends TileModern implements com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo {
    int strength;
    /** the neighbours hear of a change when the hand rests */
    private int wait;
    private float shown, before;

    void move(int by) {
        int n = MathHelper.clamp(strength + by, 0, 15);
        if (n == strength) return;
        strength = n;
        wait = 15;
        sync();
    }

    @Override protected void serverTick() { if (wait > 0 && --wait == 0) BlockAnalogLever.tell(world, pos, world.getBlockState(pos)); }
    @Override protected void clientTick() { before = shown; shown += (strength - shown) * .2f; if (Math.abs(strength - shown) < 1 / 512f) shown = strength; }
    /** 0..15 */
    public float shown(float partial) { return before + (shown - before) * partial; }

    @Override
    public boolean addGoggleLines(List<String> l, boolean sneaking) {
        com.electrifiedded.archaiclib.modern.kinetics.KineticText.line(l, 0, com.electrifiedded.archaiclib.modern.kinetics.KineticText.tr("tooltip.analogStrength", strength));
        return true;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("State", strength); t.setInteger("ChangeTimer", wait); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); strength = MathHelper.clamp(t.getInteger("State"), 0, 15); wait = t.getInteger("ChangeTimer"); }
}
