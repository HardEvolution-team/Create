/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Elevator pulley: brings its load to the floor that calls. The floors: {@link BlockFloor}. */
public class BlockElevator extends BlockKinetic {
    public BlockElevator(ModernSpec s) { super(s, TileElevator::new, ModernProps.FACING4); placement(Placement.HORIZONTAL_OPPOSITE); }
    @Override public EnumFacing.Axis rotorAxis(IBlockState s) { return s.getValue(ModernProps.FACING4).rotateY().getAxis(); }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing f = p == null ? EnumFacing.NORTH : p.getHorizontalFacing().getOpposite(), shaft = p != null && p.isSneaking() ? null : shaftSide(w, pos);
        return getDefaultState().withProperty(ModernProps.FACING4, shaft != null && shaft.getAxis() == f.getAxis() ? f.rotateY() : f);
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        TileEntity t = w.getTileEntity(pos);
        if (!p.capabilities.allowEdit || p.isSneaking() || !p.getHeldItem(hand).isEmpty() || !(t instanceof TileElevator)) return false;
        if (!w.isRemote) ((TileElevator) t).toggle();
        return true;
    }

    /** A floor: made out of the redstone contacts beside the shaft when the elevator starts. A signal calls it; it gives one while it is there. */
    public static class BlockFloor extends ModernBlock {
        public static final PropertyBool CALLING = PropertyBool.create("calling"), POWERING = PropertyBool.create("powering");
        public BlockFloor(ModernSpec s) { super(s, ModernProps.FACING4, CALLING, POWERING, ModernProps.POWERED); derived(ModernProps.POWERED); }
        @Override public boolean hasTileEntity(IBlockState s) { return true; }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
        @Nullable static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
        @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { Tile t = at(w, p); return t == null ? s : s.withProperty(ModernProps.POWERED, t.powered); }
        @Override public int getLightValue(IBlockState s, IBlockAccess w, BlockPos p) { return s.getBlock() == this && s.getValue(POWERING) ? 10 : 0; }
        @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(AllContent.REDSTONE_CONTACT); }
        @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { return new ItemStack(AllContent.REDSTONE_CONTACT); }

        static void show(World w, BlockPos p, boolean calling, boolean powering) {
            IBlockState s = w.getBlockState(p);
            if (!(s.getBlock() instanceof BlockFloor)) return;
            IBlockState to = s.withProperty(CALLING, calling).withProperty(POWERING, powering);
            if (to != s) w.setBlockState(p, to, 3);
        }

        @Override
        public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
            super.neighborChanged(s, w, p, b, from);
            Tile t = w.isRemote ? null : at(w, p);
            boolean on = w.isBlockPowered(p);
            if (t == null || on == t.powered) return;
            t.powered = on;
            t.sync();
            TileElevator e = on ? TileElevator.of(w, p, s.getValue(ModernProps.FACING4)) : null;
            if (e != null) e.call(p.getY());
        }
        @Override public boolean canProvidePower(IBlockState s) { return true; }
        @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing side) { return s.getValue(POWERING) && w.getBlockState(p.offset(side.getOpposite())).getBlock() != this ? 15 : 0; }
        @Override public boolean shouldCheckWeakPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing side) { return false; }

        /** a name tag names the floor, a wrench turns it back into a redstone contact */
        @Override
        public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            ItemStack h = e.getHeldItem(hand);
            Tile t = at(w, p);
            if (t == null) return false;
            if (h.getItem() == Items.NAME_TAG && h.hasDisplayName()) {
                if (w.isRemote) return true;
                t.name = h.getDisplayName();
                t.sync();
                if (!e.capabilities.isCreativeMode) h.shrink(1);
                return true;
            }
            if (h.getItem() == AllContent.WRENCH && !e.isSneaking() && TileElevator.of(w, p, s.getValue(ModernProps.FACING4)) == null) {
                if (!w.isRemote) w.setBlockState(p, AllContent.REDSTONE_CONTACT.getDefaultState().withProperty(ModernProps.FACING6, s.getValue(ModernProps.FACING4)), 3);
                return true;
            }
            if (!h.isEmpty()) return false;
            if (w.isRemote && hand == EnumHand.MAIN_HAND) com.electrifiedded.create.CreateMod.proxy.openFloor(t);
            return true;
        }

        public static class Tile extends TileModern implements com.electrifiedded.archaiclib.modern.net.TileMessages.Receiver {
            boolean powered;
            public String name = "", about = "";
            /** which doors open here */
            public SlidingDoors.Side doors = SlidingDoors.Side.ALL;
            @Override
            public void tileMessage(EntityPlayer p, NBTTagCompound t) {
                name = clean(t.getString("ShortName"), 4);
                about = clean(t.getString("LongName"), 30);
                doors = SlidingDoors.Side.of(t.getString("DoorControl"));
                sync();
            }
            /** where the cabin was last seen */
            public String now = "";
            public String current() { return now; }
            private static String clean(String s, int most) { s = ChatAllowedCharacters.filterAllowedCharacters(s).trim(); return s.length() > most ? s.substring(0, most) : s; }
            @Override protected Object look() { return powered; }
            @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setBoolean("Powered", powered); t.setString("ShortName", name); t.setString("LongName", about); t.setString("DoorControl", doors.name()); return super.writeToNBT(t); }
            @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); powered = t.getBoolean("Powered"); name = t.getString("ShortName"); about = t.getString("LongName"); doors = SlidingDoors.Side.of(t.getString("DoorControl")); }
        }
    }
}
