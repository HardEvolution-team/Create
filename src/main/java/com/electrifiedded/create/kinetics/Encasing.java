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

/** Casing in the hand on a shaft or a cogwheel. The casing is not used up, as in the original. */
final class Encasing {
    private Encasing() {}

    static boolean use(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, Block andesite, Block brass) {
        Block held = Block.getBlockFromItem(p.getHeldItem(hand).getItem());
        Block to = held == AllContent.ANDESITE_CASING ? andesite : held == AllContent.BRASS_CASING ? brass : null;
        if (to == null || p.isSneaking() || !p.capabilities.allowEdit) return false;
        Axis a = s.getValue(ModernProps.AXIS);
        IBlockState n = to.getDefaultState().withProperty(ModernProps.AXIS, a);
        // the ends stay open where a shaft is connected
        if (to instanceof BlockEncasedCogwheel) for (EnumFacing f : EnumFacing.VALUES) {
            BlockPos q = pos.offset(f);
            IBlockState o = w.getBlockState(q);
            if (f.getAxis() == a && o.getBlock() instanceof IRotor && ((IRotor) o.getBlock()).shaftTowards(w, q, o, f.getOpposite())) n = n.withProperty(BlockEncasedCogwheel.end(f), true);
        }
        TileKinetic.switchState(w, pos, n);
        w.playSound(p, pos, net.minecraft.block.SoundType.WOOD.getPlaceSound(), SoundCategory.BLOCKS, 1, .8f);
        return true;
    }

    static void strip(World w, BlockPos pos, IBlockState s, Block inner) {
        com.electrifiedded.archaiclib.modern.wrench.WrenchItem.breakEffect(w, pos, s);
        TileKinetic.switchState(w, pos, inner.getDefaultState().withProperty(ModernProps.AXIS, s.getValue(ModernProps.AXIS)));
    }
}
