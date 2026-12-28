/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.IStringSerializable;
import com.electrifiedded.archaiclib.modern.multi.*;

public class BlockTank extends ModernBlock implements IWrenchable {
    public enum Shape implements IStringSerializable {
        PLAIN, WINDOW, WINDOW_NW, WINDOW_SW, WINDOW_NE, WINDOW_SE;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    static final PropertyBool TOP = PropertyBool.create("top"), BOTTOM = PropertyBool.create("bottom");
    static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    public final boolean creative;
    public BlockTank(ModernSpec s, boolean creative) {
        super(s, TOP, BOTTOM, SHAPE);
        derived(TOP, BOTTOM, SHAPE);
        this.creative = creative;
        looksAround();
        setDefaultState(getDefaultState().withProperty(TOP, true).withProperty(BOTTOM, true).withProperty(SHAPE, Shape.WINDOW));
    }

    @Nullable public static TileTank at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileTank ? (TileTank) t : null; }
    /** an engine or a whistle at this block came or went */
    public static void recount(World w, BlockPos p) { TileTank t = w.isRemote || !w.isBlockLoaded(p) ? null : at(w, p), o = t == null ? null : t.body(); if (o != null) o.boiler.recount(); }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return creative ? new TileTank.Creative() : new TileTank(); }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        TileTank t = at(w, pos), o = t == null ? null : at(w, t.multiOrigin());
        if (o == null) return s;
        BlockPos c = o.getPos();
        int x = pos.getX() - c.getX(), y = pos.getY() - c.getY(), z = pos.getZ() - c.getZ();
        Shape h = Shape.PLAIN;
        if (o.window) {
            if (o.width == 1) h = Shape.WINDOW;
            else if (o.width == 2) h = x == 0 ? z == 0 ? Shape.WINDOW_NW : Shape.WINDOW_SW : z == 0 ? Shape.WINDOW_NE : Shape.WINDOW_SE;
            else if (Math.abs(Math.abs(x) - Math.abs(z)) == 1) h = Shape.WINDOW;
        }
        return s.withProperty(BOTTOM, y == 0).withProperty(TOP, y == o.length - 1).withProperty(SHAPE, h);
    }

    @Override public int getLightValue(IBlockState s, IBlockAccess w, BlockPos pos) { TileTank t = at(w, pos); return t == null ? 0 : t.light; }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); TileTank t = at(w, pos); if (t != null) t.alone = true; }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileTank t = at(w, pos);
        if (t != null && !w.isRemote) MultiBlocks.split(t);
        super.breakBlock(w, pos, s);
    }

    /** windows on and off */
    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        TileTank t = at(w, pos), o = t == null ? null : at(w, t.multiOrigin());
        if (o == null) return false;
        if (o.boiler.isActive()) return false;
        if (!w.isRemote) { o.window = !o.window; o.sync(); }
        return true;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        ItemStack held = p.getHeldItem(hand);
        if (held.isEmpty() || !p.isCreative() && !creative) return false;
        TileTank t = at(w, pos), o = t == null ? null : at(w, t.multiOrigin());
        FluidItems.Emptied e = FluidItems.empty(held);
        if (o == null || e == null && !FluidItems.canFill(held)) return false;
        if (w.isRemote) return true;
        if (creative && e != null) { o.setEndless(e.fluid()); return true; }
        if (FluidItems.pourFrom(p, hand, o.tank) == null) FluidItems.drawInto(p, hand, o.tank);
        return true;
    }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileTank t = at(w, pos), o = t == null ? null : at(w, t.multiOrigin()); return o == null ? 0 : o.signal(); }
}
