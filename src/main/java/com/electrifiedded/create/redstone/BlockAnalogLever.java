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

/** Sixteen strengths: use for more, sneak and use for less. */
public class BlockAnalogLever extends ModernBlock {
    private static final AxisAlignedBB ALONG_Z = box(5, 0, 4, 11, 6, 12), ALONG_X = box(4, 0, 5, 12, 6, 11), WALL = box(5, 4, 0, 11, 12, 6);

    public BlockAnalogLever(ModernSpec s) {
        super(s, ModernProps.FACE, ModernProps.FACING4);
        shape(b -> {
            EnumFacing f = b.getValue(ModernProps.FACING4), on = out(b);
            return on.getAxis().isHorizontal() ? ModernShapes.fromSouth(WALL, f) : ModernShapes.towards(f.getAxis() == EnumFacing.Axis.Z ? ALONG_Z : ALONG_X, on);
        });
    }

    /** away from the block it is fixed to */
    static EnumFacing out(IBlockState s) { return s.getValue(ModernProps.FACE) == ModernProps.AttachFace.FLOOR ? EnumFacing.UP : s.getValue(ModernProps.FACE) == ModernProps.AttachFace.CEILING ? EnumFacing.DOWN : s.getValue(ModernProps.FACING4); }
    private static boolean holds(World w, BlockPos pos, EnumFacing out) { return w.isSideSolid(pos.offset(out.getOpposite()), out); }

    @Nullable static TileAnalogLever at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileAnalogLever ? (TileAnalogLever) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileAnalogLever(); }

    @Override public boolean canPlaceBlockOnSide(World w, BlockPos pos, EnumFacing side) { return super.canPlaceBlockOnSide(w, pos, side) && holds(w, pos, side); }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        if (w.isRemote || holds(w, pos, out(s))) return;
        dropBlockAsItem(w, pos, s, 0);
        w.setBlockToAir(pos);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileAnalogLever t = at(w, pos);
        if (w.isRemote || t == null) return true;
        t.move(p.isSneaking() ? -1 : 1);
        w.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, .2f, .25f + (t.strength + 5) / 15f * .5f);
        return true;
    }

    static void tell(World w, BlockPos pos, IBlockState s) {
        w.notifyNeighborsOfStateChange(pos, s.getBlock(), false);
        w.notifyNeighborsOfStateChange(pos.offset(out(s).getOpposite()), s.getBlock(), false);
    }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileAnalogLever t = at(w, pos);
        super.breakBlock(w, pos, s);
        if (t != null && t.strength > 0) tell(w, pos, s);
    }

    @Override public boolean canProvidePower(IBlockState s) { return true; }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { TileAnalogLever t = at(w, pos); return t == null ? 0 : t.strength; }
    @Override public int getStrongPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side == out(s) ? getWeakPower(s, w, pos, side) : 0; }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState s, World w, BlockPos pos, Random r) {
        TileAnalogLever t = at(w, pos);
        if (t == null || t.strength == 0 || r.nextFloat() >= .25f) return;
        EnumFacing a = s.getValue(ModernProps.FACING4), b = out(s);
        w.spawnParticle(EnumParticleTypes.REDSTONE, pos.getX() + .5 - .1 * a.getXOffset() - .2 * b.getXOffset(), pos.getY() + .5 - .2 * b.getYOffset(), pos.getZ() + .5 - .1 * a.getZOffset() - .2 * b.getZOffset(), 0, 0, 0);
    }
}
