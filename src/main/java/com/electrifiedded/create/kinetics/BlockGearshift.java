package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

public class BlockGearshift extends BlockKinetic {
    public BlockGearshift(ModernSpec s, boolean clutch) {
        super(s, clutch ? TileClutch::new : TileClutch.Gearshift::new, ModernProps.AXIS, ModernProps.POWERED);
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing f, float x, float y, float z, int m, EntityLivingBase e) {
        return super.getStateForPlacement(w, pos, f, x, y, z, m, e).withProperty(ModernProps.POWERED, w.isBlockPowered(pos));
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (w.isRemote || s.getValue(ModernProps.POWERED) == w.isBlockPowered(pos)) return;
        // cut off what this part drives with the old ratio, connect again with the new one on the next tick
        TileKinetic t = tileAt(w, pos);
        if (t != null) t.detach();
        w.setBlockState(pos, s.cycleProperty(ModernProps.POWERED), 2);
        w.scheduleUpdate(pos, this, 1);
    }

    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random r) {
        super.updateTick(w, pos, s, r);
        TileKinetic t = tileAt(w, pos);
        if (t != null) t.attach();
    }
}
