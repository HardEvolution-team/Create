package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.*;
import net.minecraft.world.World;

/** One block further away if the wheel does not fit against the clicked side. */
public class ItemLargeWaterWheel extends ItemKinetic {
    public ItemLargeWaterWheel(Block b) { super(b); }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        BlockPos at = w.getBlockState(pos).getBlock().isReplaceable(w, pos) ? pos : pos.offset(side);
        BlockLargeWaterWheel b = (BlockLargeWaterWheel) block;
        IBlockState s = b.getStateForPlacement(w, at, side, hx, hy, hz, 0, p);
        if (!b.fitsHere(w, at, s) && b.rotorAxis(s) != side.getAxis()) {
            BlockPos far = at.offset(side);
            s = b.getStateForPlacement(w, far, side, hx, hy, hz, 0, p);
            // ItemBlock places into a replaceable block itself, or beside the block it is given
            if (w.getBlockState(far).getBlock().isReplaceable(w, far) && b.fitsHere(w, far, s)) return super.onItemUse(p, w, far, hand, side, hx, hy, hz);
        } else if (b.fitsHere(w, at, s)) return super.onItemUse(p, w, pos, hand, side, hx, hy, hz);
        if (w.isRemote) p.sendStatusMessage(new TextComponentTranslation("create.large_water_wheel.not_enough_space").setStyle(new Style().setColor(TextFormatting.RED)), true);
        return EnumActionResult.FAIL;
    }
}
