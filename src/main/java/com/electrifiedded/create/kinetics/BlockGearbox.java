package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import java.util.Random;

/** Shafts on the four sides around the axis. */
public class BlockGearbox extends BlockKinetic {
    public BlockGearbox(ModernSpec s) {
        super(s, TileGearbox::new, ModernProps.AXIS);
        setDefaultState(getDefaultState().withProperty(ModernProps.AXIS, Axis.Y));
    }

    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side.getAxis() != s.getValue(ModernProps.AXIS); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing f, float x, float y, float z, int m, EntityLivingBase e) { return getDefaultState(); }

    private static Item itemOf(IBlockState s) { return s.getValue(ModernProps.AXIS) == Axis.Y ? Item.getItemFromBlock(AllContent.GEARBOX) : AllContent.VERTICAL_GEARBOX; }
    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return itemOf(s); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos p, EntityPlayer pl) { return new ItemStack(itemOf(s)); }
}
