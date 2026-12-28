/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.recipe.IHeater;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.*;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/** Heats the basin above it, once there is a blaze inside. Where the blaze looks is kept by the tile: heat and facing do not fit in meta. */
public class BlockBlazeBurner extends ModernBlock implements IHeater, IWrenchable {
    public static final PropertyEnum<BlazeHeat> BLAZE = PropertyEnum.create("blaze", BlazeHeat.class);

    public BlockBlazeBurner(ModernSpec s) {
        super(s, BLAZE);
        shape(box(1, 0, 1, 15, 14, 15));
    }

    static TileBlazeBurner at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileBlazeBurner ? (TileBlazeBurner) t : null; }

    @Override public int heat(IBlockAccess w, BlockPos pos, IBlockState s) { return s.getValue(BLAZE).heat; }
    @SuppressWarnings("deprecation")
    @Override public int getLightValue(IBlockState s) { BlazeHeat h = s.getValue(BLAZE); return h == BlazeHeat.NONE ? 0 : h == BlazeHeat.SMOULDERING ? 8 : 15; }
    @Override public boolean hasTileEntity(IBlockState s) { return s.getValue(BLAZE) != BlazeHeat.NONE; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return hasTileEntity(s) ? new TileBlazeBurner() : null; }

    /** by the item with a blaze */
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        return getDefaultState().withProperty(BLAZE, BlazeHeat.SMOULDERING);
    }

    @Override
    public void onBlockPlacedBy(World w, BlockPos pos, IBlockState s, EntityLivingBase p, ItemStack st) {
        TileBlazeBurner t = at(w, pos);
        if (t != null) t.look(p.getHorizontalFacing().getOpposite());
    }

    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState s) {
        super.onBlockAdded(w, pos, s);
        TileBasin b = w.isRemote ? null : BlockBasin.at(w, pos.up());
        if (b != null) b.changed();
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        TileBlazeBurner t = at(w, pos);
        if (t == null || side.getAxis() != EnumFacing.Axis.Y) return false;
        t.look(t.facing().rotateY());
        return true;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        TileBlazeBurner t = at(w, pos);
        if (t == null) return false;
        ItemStack held = p.getHeldItem(hand);
        if (held.isEmpty() || held.getItem() == AllContent.GOGGLES) {
            if (t.goggles != held.isEmpty()) return false;
            if (!w.isRemote) { t.goggles = !t.goggles; t.sync(); }
            return true;
        }
        if (held.getItem() == AllContent.CREATIVE_BLAZE_CAKE) { t.feedForever(); return true; }
        if (!TileBlazeBurner.isFuel(held)) return false;
        if (w.isRemote) { t.burst(held.getItem() == AllContent.BLAZE_CAKE); return true; }
        if (!t.feed(held, !(p instanceof net.minecraftforge.common.util.FakePlayer)) || p.capabilities.isCreativeMode) return true;
        ItemStack rest = net.minecraftforge.common.ForgeHooks.getContainerItem(held);
        held.shrink(1);
        if (rest.isEmpty()) return true;
        if (held.isEmpty()) p.setHeldItem(hand, rest);
        else net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, rest);
        return true;
    }

    private static Item itemOf(IBlockState s) { return s.getValue(BLAZE) == BlazeHeat.NONE ? AllContent.EMPTY_BLAZE_BURNER : Item.getItemFromBlock(s.getBlock()); }
    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return itemOf(s); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos pos, EntityPlayer p) { return new ItemStack(itemOf(s)); }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { return Math.max(0, s.getValue(BLAZE).ordinal() - 1); }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState s, World w, BlockPos pos, Random r) {
        if (r.nextInt(10) == 0 && s.getValue(BLAZE) != BlazeHeat.NONE)
            w.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.BLOCKS, .5f + r.nextFloat(), r.nextFloat() * .7f + .6f, false);
    }
}
