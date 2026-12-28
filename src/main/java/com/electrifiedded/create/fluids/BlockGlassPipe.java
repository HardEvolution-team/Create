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
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.properties.PropertyBool;

/** A straight pipe with a window. */
public class BlockGlassPipe extends BlockPipeBase {
    private static final PropertyBool ALT = PropertyBool.create("alt");

    public BlockGlassPipe(ModernSpec s) {
        super(s, ModernProps.AXIS, ALT);
        derived(ALT);
        AxisAlignedBB pole = box(4, 0, 4, 12, 16, 12);
        shape(st -> ModernShapes.along(pole, st.getValue(ModernProps.AXIS)));
    }

    @Override boolean open(IBlockState s, int mask, EnumFacing d) { return d.getAxis() == s.getValue(ModernProps.AXIS); }
    @Override public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) { return encase(w, pos, p, hand); }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        EnumFacing d = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, s.getValue(ModernProps.AXIS));
        swap(w, pos, AllContent.FLUID_PIPE.getDefaultState(), BlockPipe.connections(w, pos, 0, d, null));
        return true;
    }

    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(AllContent.FLUID_PIPE); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos p, EntityPlayer pl) { return new ItemStack(AllContent.FLUID_PIPE); }
    @Override public ItemStack getItem(World w, BlockPos p, IBlockState s) { return new ItemStack(AllContent.FLUID_PIPE); }
    @Override protected ItemStack getSilkTouchDrop(IBlockState s) { return new ItemStack(AllContent.FLUID_PIPE); }
}
