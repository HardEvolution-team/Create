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

import net.minecraft.block.properties.PropertyBool;

import java.util.Random;
import java.util.function.Supplier;

/** Cogwheel in a casing; each shaft end is opened and closed with the wrench. */
public class BlockEncasedCogwheel extends BlockKinetic {
    public static final PropertyBool TOP = PropertyBool.create("top_shaft"), BOTTOM = PropertyBool.create("bottom_shaft");
    private final boolean large;
    private final Supplier<Block> casing;

    public BlockEncasedCogwheel(ModernSpec s, boolean large, Supplier<Block> casing) {
        super(s, TileEncasedCogwheel::new, ModernProps.AXIS, TOP, BOTTOM);
        this.large = large;
        this.casing = casing;
    }

    static PropertyBool end(EnumFacing f) { return f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? TOP : BOTTOM; }
    private Block wheel() { return large ? AllContent.LARGE_COGWHEEL : AllContent.COGWHEEL; }

    @Override public Cog cog(IBlockState s) { return large ? Cog.LARGE : Cog.SMALL; }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side.getAxis() == s.getValue(ModernProps.AXIS) && s.getValue(end(side)); }
    @Override public boolean sameRotation(IBlockState a, IBlockState b) { return super.sameRotation(a, b) && a.getValue(TOP) == b.getValue(TOP) && a.getValue(BOTTOM) == b.getValue(BOTTOM); }

    @Override
    protected IBlockState wrenchTurn(IBlockState s, EnumFacing side) {
        Axis a = s.getValue(ModernProps.AXIS), r = side.getAxis();
        if (a == r) return s.cycleProperty(end(side));
        boolean swap = r == Axis.X && a == Axis.Y || r == Axis.Y && a == Axis.Z || r == Axis.Z && a == Axis.X;
        if (swap) s = s.withProperty(TOP, s.getValue(BOTTOM)).withProperty(BOTTOM, s.getValue(TOP));
        return super.wrenchTurn(s, side);
    }

    @Override protected boolean fitsHere(World w, BlockPos pos, IBlockState s) { return BlockCogwheel.fits(w, pos, s.getValue(ModernProps.AXIS), large); }
    @Override public void sneakWrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { Encasing.strip(w, pos, s, wheel()); }

    @Override
    public boolean shouldSideBeRendered(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) {
        IBlockState n = w.getBlockState(pos.offset(side));
        return !(n.getBlock() == this && n.getValue(ModernProps.AXIS) == s.getValue(ModernProps.AXIS)) && super.shouldSideBeRendered(s, w, pos, side);
    }

    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(wheel()); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos p, EntityPlayer pl) { return new ItemStack(t.sideHit != null && t.sideHit.getAxis() == s.getValue(ModernProps.AXIS) ? casing.get() : wheel()); }
}
