package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

public class BlockCreativeMotor extends BlockKinetic {
    public BlockCreativeMotor(ModernSpec s) { super(s, TileCreativeMotor::new, ModernProps.FACING6); }

    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == s.getValue(ModernProps.FACING6); }
}
