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

/** Pulse repeater, extender and timer. "powered" is in the tile. */
public class BlockTimedDiode extends BlockDiode {
    public static final PropertyBool POWERING = PropertyBool.create("powering"), INVERTED = PropertyBool.create("inverted");
    public enum Kind { REPEATER, EXTENDER, TIMER }
    private final Kind kind;

    public BlockTimedDiode(ModernSpec s, Kind kind) { super(s, POWERING, INVERTED); this.kind = kind; derived(ModernProps.POWERED); }

    @Nullable static TileTimedDiode at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileTimedDiode ? (TileTimedDiode) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return kind == Kind.REPEATER ? new TileTimedDiode() : kind == Kind.EXTENDER ? new TileTimedDiode.Extender() : new TileTimedDiode.Timer(); }

    @Override protected boolean powered(World w, BlockPos pos, IBlockState s) { TileTimedDiode t = at(w, pos); return t != null && t.powered; }
    @Override protected void power(World w, BlockPos pos, IBlockState s, boolean on) { TileTimedDiode t = at(w, pos); if (t != null && t.powered != on) { t.powered = on; t.sync(); } }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { TileTimedDiode t = at(w, pos); return t == null ? s : s.withProperty(ModernProps.POWERED, t.powered); }
    @Override protected int output(IBlockAccess w, BlockPos pos, IBlockState s) { return s.getValue(POWERING) != s.getValue(INVERTED) ? 15 : 0; }

    void set(World w, BlockPos pos, IBlockState n) { if (w.setBlockState(pos, n, 3)) tellFront(w, pos, n); }

    void toggle(World w, BlockPos pos) {
        IBlockState s = w.getBlockState(pos);
        if (s.getBlock() != this) return;
        set(w, pos, s.cycleProperty(INVERTED));
        w.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, .3f, s.getValue(INVERTED) ? .5f : .6f);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (!p.capabilities.allowEdit || p.isSneaking() || p.getHeldItem(hand).getItem() instanceof WrenchItem) return false;
        if (!w.isRemote) toggle(w, pos);
        return true;
    }
}
