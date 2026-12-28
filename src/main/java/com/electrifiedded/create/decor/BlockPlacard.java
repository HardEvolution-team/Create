/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** Shows an item and gives a pulse to whoever holds the same one against it. */
public class BlockPlacard extends ModernBlock {
    private static final AxisAlignedBB SHAPE = box(2, 0, 2, 14, 3, 14);

    public BlockPlacard(ModernSpec s) {
        super(s, ModernProps.FACE, ModernProps.FACING4, ModernProps.POWERED);
        derived(ModernProps.POWERED);
        shape(b -> ModernShapes.towards(SHAPE, on(b)));
    }
    /** away from the block it hangs on */
    public static EnumFacing on(IBlockState s) { switch (s.getValue(ModernProps.FACE)) { case CEILING: return EnumFacing.DOWN; case FLOOR: return EnumFacing.UP; default: return s.getValue(ModernProps.FACING4); } }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    private static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { Tile t = at(w, p); return t == null ? s : s.withProperty(ModernProps.POWERED, t.ticks > 0); }
    private static boolean holds(World w, BlockPos p, EnumFacing f) { BlockPos n = p.offset(f.getOpposite()); IBlockState s = w.getBlockState(n); return s.isSideSolid(w, n, f) || s.getBlock() instanceof BlockGirder; }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing f) { return holds(w, p, f) && super.canPlaceBlockOnSide(w, p, f); }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        EnumFacing f = e.getHorizontalFacing();
        return getDefaultState().withProperty(ModernProps.FACE, side == EnumFacing.UP ? ModernProps.AttachFace.FLOOR : side == EnumFacing.DOWN ? ModernProps.AttachFace.CEILING : ModernProps.AttachFace.WALL)
                .withProperty(ModernProps.FACING4, side.getAxis().isHorizontal() ? side : side == EnumFacing.UP ? f.getOpposite() : f);
    }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) { super.neighborChanged(s, w, p, b, from); if (!w.isRemote && !holds(w, p, on(s))) w.destroyBlock(p, true); }

    @Override public boolean canProvidePower(IBlockState s) { return true; }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing side) { Tile t = at(w, p); return t != null && t.ticks > 0 ? 15 : 0; }
    @Override public int getStrongPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing side) { return on(s) == side ? getWeakPower(s, w, p, side) : 0; }

    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        Tile t = at(w, p);
        ItemStack h = e.getHeldItem(hand);
        if (t == null || e.isSneaking() || h.isEmpty()) return false;
        if (w.isRemote) return true;
        if (t.item.isEmpty()) {
            if (!e.capabilities.allowEdit) return false;
            t.item = net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(h, 1);
            if (!e.capabilities.isCreativeMode) h.shrink(1);
            w.playSound(null, p, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, 1, 1);
            t.sync();
            return true;
        }
        if (t.ticks > 0) return true;
        if (!t.takes(h)) { w.playSound(null, p, SoundEvents.BLOCK_NOTE_BASS, SoundCategory.BLOCKS, 1, .5f); return true; }
        w.playSound(null, p, SoundEvents.BLOCK_NOTE_BELL, SoundCategory.BLOCKS, .5f, .8f);
        t.ticks = 19;
        t.sync();
        tell(w, p, s);
        return true;
    }
    @Override
    public void onBlockClicked(World w, BlockPos p, EntityPlayer e) {
        Tile t = at(w, p);
        if (w.isRemote || t == null || t.item.isEmpty() || !e.capabilities.allowEdit) return;
        net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(e, t.item);
        t.item = ItemStack.EMPTY;
        w.playSound(null, p, SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM, SoundCategory.BLOCKS, 1, 1);
        t.sync();
    }
    private static void tell(World w, BlockPos p, IBlockState s) { w.notifyNeighborsOfStateChange(p, s.getBlock(), false); w.notifyNeighborsOfStateChange(p.offset(on(s).getOpposite()), s.getBlock(), false); }
    @Override
    public void breakBlock(World w, BlockPos p, IBlockState s) {
        Tile t = at(w, p);
        if (!w.isRemote && t != null) spawnAsEntity(w, p, t.item);
        super.breakBlock(w, p, s);
        if (t != null && t.ticks > 0) tell(w, p, s);
    }

    public static class Tile extends TileModern {
        public ItemStack item = ItemStack.EMPTY;
        int ticks;
        private boolean takes(ItemStack h) {
            // a filter shown here tests what is held
            FilterSlot f = new FilterSlot(this, x -> null, () -> {});
            NBTTagCompound t = new NBTTagCompound();
            t.setTag("Filter", item.writeToNBT(new NBTTagCompound()));
            f.read(t);
            return f.test(h);
        }
        @Override protected void serverTick() { if (ticks > 0 && --ticks == 0) { sync(); tell(world, pos, world.getBlockState(pos)); } }
        @Override protected Object look() { return ticks > 0; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("PoweredTicks", ticks); t.setTag("Item", item.writeToNBT(new NBTTagCompound())); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); ticks = t.getInteger("PoweredTicks"); item = new ItemStack(t.getCompoundTag("Item")); }
    }
}
