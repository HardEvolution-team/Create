package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ItemCogwheel extends ItemBlock {
    private final boolean large;
    public ItemCogwheel(Block b, boolean large) { super(b); this.large = large; }

    @Override
    public boolean placeBlockAt(ItemStack st, EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, IBlockState s) {
        return BlockCogwheel.fits(w, pos, s.getValue(ModernProps.AXIS), large) && super.placeBlockAt(st, p, w, pos, side, hx, hy, hz, s);
    }
}
