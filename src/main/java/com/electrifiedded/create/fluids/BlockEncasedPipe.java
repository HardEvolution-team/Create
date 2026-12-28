/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.create.AllContent;

/** A pipe inside a copper casing: a full block, its open sides stay as they are. */
public class BlockEncasedPipe extends BlockPipeBase {
    public BlockEncasedPipe(ModernSpec s) { super(s, SIDES); derived(SIDES); }

    @Override boolean open(IBlockState s, int mask, EnumFacing d) { return (mask & bit(d)) != 0; }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { return withSides(s, w, pos); }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        WrenchItem.breakEffect(w, pos, s);
        TilePipe t = at(w, pos);
        swap(w, pos, AllContent.FLUID_PIPE.getDefaultState(), t == null ? 0 : BlockPipe.connections(w, pos, t.sides(), EnumFacing.UP, null));
        return true;
    }

    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(AllContent.FLUID_PIPE); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos p, EntityPlayer pl) { return new ItemStack(AllContent.FLUID_PIPE); }
    @Override public ItemStack getItem(World w, BlockPos p, IBlockState s) { return new ItemStack(AllContent.FLUID_PIPE); }
    @Override protected ItemStack getSilkTouchDrop(IBlockState s) { return new ItemStack(AllContent.FLUID_PIPE); }
}
