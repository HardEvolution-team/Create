/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.FakePlayer;

import java.util.Random;

/** The tank on the ground. */
public class BlockBacktank extends BlockKinetic {
    public BlockBacktank(ModernSpec s) { super(s, Tile::new, ModernProps.FACING4); shape(box(3, 0, 3, 13, 13, 13)); }
    @Override public EnumFacing.Axis rotorAxis(IBlockState s) { return EnumFacing.Axis.Y; }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos p, IBlockState s, EnumFacing f) { return f == EnumFacing.UP; }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.FACING4, e.getHorizontalFacing().getOpposite()); }

    private static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override
    public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack st) {
        Tile t = at(w, p);
        if (w.isRemote || t == null) return;
        t.stack = net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(st, 1);
        t.air = Air.in(st);
        t.sync();
    }

    @Override public Item getItemDropped(IBlockState s, Random r, int f) { return Items.AIR; }
    @Override public void onBlockHarvested(World w, BlockPos p, IBlockState s, EntityPlayer e) { Tile t = at(w, p); if (t != null && e.capabilities.isCreativeMode) t.gone = true; super.onBlockHarvested(w, p, s, e); }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (!w.isRemote && t != null && !t.gone) spawnAsEntity(w, p, t.item()); super.breakBlock(w, p, s); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { Tile t = at(w, p); return t == null ? new ItemStack(AllContent.BACKTANK_ITEM) : t.item(); }

    /** put on with a click */
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        Tile t = at(w, p);
        if (t == null || e instanceof FakePlayer || e.isSneaking() || e.getHeldItemMainhand().getItem() instanceof ItemBlock || !e.getItemStackFromSlot(EntityEquipmentSlot.CHEST).isEmpty()) return false;
        if (w.isRemote) return true;
        w.playSound(null, p, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .75f, 1);
        e.setItemStackToSlot(EntityEquipmentSlot.CHEST, t.item());
        t.gone = true;
        w.destroyBlock(p, false);
        return true;
    }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { Tile t = at(w, p); return t == null ? 0 : t.signal(); }

    public static class Tile extends TileKinetic {
        private ItemStack stack = ItemStack.EMPTY;
        private int air, wait;
        private boolean gone;
        ItemStack item() { ItemStack s = stack.isEmpty() ? new ItemStack(AllContent.BACKTANK_ITEM) : stack.copy(); if (air > 0 || s.hasTagCompound()) Air.set(s, air); return s; }
        private int max() { return Air.max(stack); }
        private int signal() { return air <= 0 ? 0 : MathHelper.floor(air / (float) max() * 14) + 1; }
        @Override
        protected void kineticTick() {
            super.kineticTick();
            if (speed() == 0 || wait-- > 0) return;
            int max = max(), was = signal();
            wait = 0;
            if (air >= max) return;
            float v = Math.abs(speed());
            air = Math.min(max, air + MathHelper.clamp(((int) v - 100) / 20, 1, 5));
            if (signal() != was) world.updateComparatorOutputLevel(pos, getBlockType());
            if (air == max) { sync(); com.electrifiedded.create.AllAwards.give(this, "backtank"); } else markDirty();
            wait = MathHelper.clamp((int) (128 - v / 5) - 108, 0, 20);
        }
        @Override
        protected void clientTick() {
            super.clientTick();
            if (speed() == 0 || air >= max() || world.rand.nextInt(3) != 0) return;
            Vec3d v = new Vec3d(world.rand.nextFloat() - .5, world.rand.nextFloat() - .5, world.rand.nextFloat() - .5).scale(1.3);
            world.spawnParticle(EnumParticleTypes.CLOUD, pos.getX() + .5 + v.x, pos.getY() + .5 + v.y, pos.getZ() + .5 + v.z, -v.x * .1, -v.y * .1, -v.z * .1);
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("Air", air); t.setInteger("Timer", wait); t.setTag("Tank", stack.writeToNBT(new NBTTagCompound())); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { air = t.getInteger("Air"); wait = t.getInteger("Timer"); stack = new ItemStack(t.getCompoundTag("Tank")); super.readFromNBT(t); }
        @Override
        public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
            int was = air;
            super.onDataPacket(m, p);
            if (was == air || air < max()) return;
            world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, AllEquipment.CONFIRM, SoundCategory.BLOCKS, .4f, 1, true);
            for (int i = 0; i < 360; i += 10) { double x = Math.cos(Math.toRadians(i)) * .25, z = Math.sin(Math.toRadians(i)) * .25; world.spawnParticle(EnumParticleTypes.CLOUD, pos.getX() + .5 + x, pos.getY() + .5, pos.getZ() + .5 + z, x, .1, z); }
        }
    }
}
