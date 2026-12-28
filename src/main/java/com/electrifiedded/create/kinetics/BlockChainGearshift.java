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

public class BlockChainGearshift extends BlockChainDrive {
    public BlockChainGearshift(ModernSpec s) { super(s, TileChainDrive.Gearshift::new); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing f, float x, float y, float z, int m, EntityLivingBase e) {
        return super.getStateForPlacement(w, pos, f, x, y, z, m, e).withProperty(ModernProps.POWERED, w.isBlockPowered(pos));
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (w.isRemote) return;
        TileKinetic t = tileAt(w, pos);
        if (t instanceof TileChainDrive.Gearshift) ((TileChainDrive.Gearshift) t).look();
        if (s.getValue(ModernProps.POWERED) != w.isBlockPowered(pos)) w.setBlockState(pos, s.cycleProperty(ModernProps.POWERED), 2);
    }
}
