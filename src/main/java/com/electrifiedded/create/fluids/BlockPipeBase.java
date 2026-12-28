/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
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
import com.electrifiedded.create.AllContent;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.SoundType;
import net.minecraft.util.SoundCategory;

/** A pipe without a shaft. */
public abstract class BlockPipeBase extends ModernBlock implements IWrenchable {
    /** by index of the facing */
    static final PropertyBool[] SIDES = new PropertyBool[6];
    static { for (EnumFacing d : EnumFacing.VALUES) SIDES[d.getIndex()] = PropertyBool.create(d.getName()); }

    protected BlockPipeBase(ModernSpec s, IProperty<?>... props) { super(s, props); looksAround(); }

    abstract boolean open(IBlockState s, int mask, EnumFacing d);

    @Nullable static TilePipe at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TilePipe ? (TilePipe) t : null; }

    static int bit(EnumFacing d) { return 1 << d.getIndex(); }
    static int along(Axis a) { int m = 0; for (EnumFacing d : EnumFacing.VALUES) if (d.getAxis() == a) m |= bit(d); return m; }
    static IBlockState withSides(IBlockState s, IBlockAccess w, BlockPos pos) {
        TilePipe t = at(w, pos);
        if (t != null) for (EnumFacing d : EnumFacing.VALUES) s = s.withProperty(SIDES[d.getIndex()], (t.sides() & bit(d)) != 0);
        return s;
    }

    /** another kind of pipe in the same place; what flows goes on */
    static void swap(World w, BlockPos pos, IBlockState to, int mask) {
        if (w.isRemote) return;
        TilePipe old = at(w, pos);
        w.setBlockState(pos, to, 3);
        TilePipe t = at(w, pos);
        if (old == null || t == null) return;
        t.mask = mask;
        t.flow.takeOver(old.flow);
        t.sync();
        w.notifyNeighborsOfStateChange(pos, to.getBlock(), false);
    }

    /** copper casing in the hand; it is not used up */
    static boolean encase(World w, BlockPos pos, EntityPlayer p, EnumHand hand) {
        if (p.isSneaking() || !p.capabilities.allowEdit || Block.getBlockFromItem(p.getHeldItem(hand).getItem()) != AllContent.COPPER_CASING) return false;
        TilePipe t = at(w, pos);
        if (t == null) return false;
        IBlockState s = w.getBlockState(pos);
        int m = s.getBlock() instanceof BlockPipe ? t.sides() : along(Pipes.straight(s));
        swap(w, pos, AllContent.ENCASED_FLUID_PIPE.getDefaultState(), m);
        w.playSound(p, pos, SoundType.METAL.getPlaceSound(), SoundCategory.BLOCKS, 1, .8f);
        return true;
    }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TilePipe(); }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); Pipes.added(w, pos); }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { super.updateTick(w, pos, s, r); Pipes.ticked(w, pos, s); }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { Pipes.broken(w, pos, s); super.breakBlock(w, pos, s); }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        PipeGraph.neighbour(w, pos, s, from);
    }
}
