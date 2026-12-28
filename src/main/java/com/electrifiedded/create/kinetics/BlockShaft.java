package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A casing in the hand encases the shaft. */
public class BlockShaft extends BlockKinetic {
    public BlockShaft(ModernSpec s) { super(s, TileRelay::new, ModernProps.AXIS); }
    protected BlockShaft(ModernSpec s, java.util.function.Supplier<? extends TileKinetic> t) { super(s, t, ModernProps.AXIS); }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { com.electrifiedded.create.decor.Bracket.drop(w, pos); super.breakBlock(w, pos, s); }
    /** a bracket comes off first */
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return com.electrifiedded.create.decor.Bracket.takeOff(w, pos, p) || super.wrenched(w, pos, s, p, side); }
    /** an engine may stand two blocks away */
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); if (!w.isRemote) w.scheduleUpdate(pos, this, 1); }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, java.util.Random r) { com.electrifiedded.create.steam.BlockPoweredShaft.convert(w, pos, s); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        return Encasing.use(w, pos, s, p, hand, AllContent.ANDESITE_ENCASED_SHAFT, AllContent.BRASS_ENCASED_SHAFT);
    }
}
