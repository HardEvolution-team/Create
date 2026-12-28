package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import java.util.Random;
import java.util.function.Supplier;

public class BlockEncasedShaft extends BlockKinetic {
    private final Supplier<Block> casing;

    public BlockEncasedShaft(ModernSpec s, Supplier<Block> casing) {
        super(s, TileEncasedShaft::new, ModernProps.AXIS);
        this.casing = casing;
    }

    @Override public void sneakWrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { Encasing.strip(w, pos, s, AllContent.SHAFT); }
    public Block casing() { return casing.get(); }
    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(AllContent.SHAFT); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos p, EntityPlayer pl) { return new ItemStack(t.sideHit != null && t.sideHit.getAxis() == s.getValue(ModernProps.AXIS) ? AllContent.SHAFT : casing.get()); }
}
