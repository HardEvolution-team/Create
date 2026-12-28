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

/** Drives the large cogwheel above it with a chosen speed. */
public class BlockSpeedController extends BlockKineticHorizontal {
    public BlockSpeedController(ModernSpec s) { super(s, TileSpeedController::new); shape(box(0, 0, 0, 16, 14, 16)); }

    /** axis of a lying large cogwheel; null for anything else */
    static Axis wheelAxis(IBlockState s) {
        if (IRotor.cogOf(s) != Cog.LARGE) return null;
        Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
        return a == Axis.Y ? null : a;
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState above = w.getBlockState(pos.up());
        Axis a = above.getBlock() instanceof BlockCogwheel ? wheelAxis(above) : null;
        return a == null ? super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p) : getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, a == Axis.X ? Axis.Z : Axis.X);
    }
}
