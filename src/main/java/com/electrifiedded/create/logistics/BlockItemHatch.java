/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.ModernBlock;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.block.ModernShapes;
import com.electrifiedded.archaiclib.modern.block.ModernSpec;
import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.logistics.ItemMoves;
import com.electrifiedded.archaiclib.modern.value.IValueBox;
import com.electrifiedded.archaiclib.modern.value.IValueHost;
import com.electrifiedded.archaiclib.modern.value.ValueBoxes;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** On the side of an inventory: puts the held stack into it, or everything in the bag when the player sneaks. */
public class BlockItemHatch extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB[] SOUTH = {box(1, 0, 0, 15, 16, 2), box(2, 2, 0, 14, 13, 3.8), box(2, 4, 0, 14, 11, 5.8), box(2, 6, 0, 14, 9, 7.8)};
    public BlockItemHatch(ModernSpec s) { super(s, ModernProps.FACING4, ModernProps.OPEN); shape(b -> ModernShapes.union(boxes(b))); }
    private static List<AxisAlignedBB> boxes(IBlockState s) {
        List<AxisAlignedBB> l = new ArrayList<>();
        for (AxisAlignedBB b : SOUTH) l.add(ModernShapes.fromSouth(b, s.getValue(ModernProps.FACING4).getOpposite()));
        return l;
    }
    @Nullable @Override public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos pos, Vec3d a, Vec3d b) { return ModernShapes.trace(pos, a, b, boxes(s)); }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos pos, EnumFacing side) { return side.getAxis().isHorizontal() && super.canPlaceBlockOnSide(w, pos, side); }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        return getDefaultState().withProperty(ModernProps.FACING4, side.getAxis().isVertical() ? EnumFacing.NORTH : side.getOpposite());
    }
    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        if (side.getAxis().isHorizontal()) return false;
        return w.setBlockState(pos, s.withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4).rotateY()), 3);
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileEntity t = w.getTileEntity(pos);
        if (!(t instanceof Tile)) return false;
        if (w.isRemote || hand == EnumHand.OFF_HAND || p instanceof FakePlayer) return true;
        EnumFacing f = s.getValue(ModernProps.FACING4);
        IItemHandler to = ItemMoves.at(w, pos.offset(f), null);
        if (to == null) to = ItemMoves.at(w, pos.offset(f), f.getOpposite());
        if (to == null) return true;
        boolean all = p.isSneaking(), any = false;
        for (int i = all ? 9 : p.inventory.currentItem; i < (all ? 36 : p.inventory.currentItem + 1); i++) {
            ItemStack in = p.inventory.getStackInSlot(i);
            if (in.isEmpty() || !((Tile) t).filter.test(in)) continue;
            ItemStack rest = ItemHandlerHelper.insertItemStacked(to, in.copy(), false);
            if (rest.getCount() == in.getCount()) continue;
            p.inventory.setInventorySlotContents(i, rest);
            any = true;
        }
        if (!any) return true;
        w.playSound(null, pos, SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, .5f, 1.2f);
        w.setBlockState(pos, s.withProperty(ModernProps.OPEN, true), 3);
        w.scheduleUpdate(pos, this, 10);
        p.sendStatusMessage(new TextComponentTranslation("create.item_hatch.deposit_" + (all ? "inventory" : "item")), true);
        return true;
    }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { super.updateTick(w, pos, s, r); if (!w.isRemote && s.getValue(ModernProps.OPEN)) w.setBlockState(pos, s.withProperty(ModernProps.OPEN, false), 3); }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileEntity t = w.getTileEntity(pos);
        if (t instanceof Tile) ((Tile) t).filter.drop();
        super.breakBlock(w, pos, s);
    }
    public static class Tile extends TileModern implements IValueHost {
        public final FilterSlot filter = new FilterSlot(this, this::spot, this::sync).tilted(-45);
        @Nullable private Vec3d spot(EnumFacing side) {
            IBlockState s = world == null ? null : world.getBlockState(pos);
            return s == null || !(s.getBlock() instanceof BlockItemHatch) || side != s.getValue(ModernProps.FACING4).getOpposite() ? null : ValueBoxes.onSide(side, 8, 5.15, 6.5);
        }
        @Override public IValueBox valueOn(EnumFacing side) { return filter; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.merge(filter.write()); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); filter.read(t); }
    }
}
