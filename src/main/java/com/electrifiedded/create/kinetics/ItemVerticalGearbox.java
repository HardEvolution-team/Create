package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.IRotor;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Places the gearbox with a horizontal axis, lined up with the shafts around. Not an ItemBlock: that would replace the gearbox item. */
public class ItemVerticalGearbox extends Item {
    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (!w.getBlockState(pos).getBlock().isReplaceable(w, pos)) pos = pos.offset(side);
        ItemStack st = p.getHeldItem(hand);
        if (st.isEmpty() || !p.canPlayerEdit(pos, side, st) || !w.mayPlace(AllContent.GEARBOX, pos, false, side, p)) return EnumActionResult.FAIL;
        IBlockState s = AllContent.GEARBOX.getDefaultState().withProperty(ModernProps.AXIS, axisFor(p, w, pos));
        if (!w.setBlockState(pos, s, 11)) return EnumActionResult.FAIL;
        w.playSound(p, pos, SoundType.STONE.getPlaceSound(), SoundCategory.BLOCKS, 1, .8f);
        st.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    private static Axis axisFor(EntityPlayer p, World w, BlockPos pos) {
        Axis shaft = null;
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            BlockPos n = pos.offset(f);
            IBlockState s = w.getBlockState(n);
            if (!(s.getBlock() instanceof IRotor) || !((IRotor) s.getBlock()).shaftTowards(w, n, s, f.getOpposite())) continue;
            if (shaft != null && shaft != f.getAxis()) { shaft = null; break; }
            shaft = f.getAxis();
        }
        return shaft == null ? p.getHorizontalFacing().rotateY().getAxis() : shaft == Axis.X ? Axis.Z : Axis.X;
    }
}
