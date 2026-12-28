/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.create.fluids.BlockPipe;
import com.electrifiedded.create.kinetics.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.Locale;

/** Holds a shaft, a cogwheel or a straight pipe. It is never a block of its own: the tile that it holds keeps it. */
public final class Bracket extends ModernBlock {
    public enum Kind implements IStringSerializable {
        PIPE, COG, SHAFT;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final PropertyEnum<Kind> TYPE = PropertyEnum.create("type", Kind.class);

    /** a tile that can be held */
    public interface Host { Held heldBy(); }

    /** what holds a tile */
    public static final class Held {
        @Nullable private IBlockState state;
        @Nullable public IBlockState state() { return state; }
        private ItemStack item() { return state == null ? ItemStack.EMPTY : new ItemStack(state.getBlock()); }
        public void write(NBTTagCompound t) { if (state != null) t.setTag("Bracket", NBTUtil.writeBlockState(new NBTTagCompound(), state)); }
        public void turn(com.electrifiedded.archaiclib.modern.contraption.Placing p) { if (state != null) state = looking(state, p.turn(state.getValue(ModernProps.FACING6)), p.turn(along(state))); }
        /** saved data seen in a mirror */
        public static void mirror(NBTTagCompound t, Mirror m) {
            Held h = new Held();
            h.read(t);
            if (h.state == null) return;
            h.state = looking(h.state, m.mirror(h.state.getValue(ModernProps.FACING6)), along(h.state));
            h.write(t);
        }
        public void read(NBTTagCompound t) {
            IBlockState s = t.hasKey("Bracket") ? NBTUtil.readBlockState(t.getCompoundTag("Bracket")) : null;
            state = s != null && s.getBlock() instanceof Bracket ? s : null;
        }
    }

    public Bracket(ModernSpec s) { super(s.noOcclusion(), TYPE, ModernProps.FACING6, ModernProps.ALONG_FIRST); derived(TYPE, ModernProps.FACING6, ModernProps.ALONG_FIRST); }

    @Nullable public static Held at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Host ? ((Host) t).heldBy() : null; }
    /** the block goes */
    public static void drop(World w, BlockPos p) { Held h = w.isRemote ? null : at(w, p); if (h == null || h.state == null) return; Block.spawnAsEntity(w, p, h.item()); h.state = null; }
    /** @return true if there was one; it goes back to the player */
    public static boolean takeOff(World w, BlockPos p, EntityPlayer e) {
        Held h = at(w, p);
        if (h == null || h.state == null) return false;
        if (w.isRemote) return true;
        w.playEvent(2001, p, Block.getStateId(h.state.getBlock().getDefaultState()));
        if (!e.capabilities.isCreativeMode) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(e, h.item());
        h.state = null;
        ((TileModern) w.getTileEntity(p)).sync();
        return true;
    }

    @Nullable
    private IBlockState fitting(World w, BlockPos p, IBlockState s, EnumFacing side) {
        Kind k = s.getBlock() instanceof BlockCogwheel ? Kind.COG : s.getBlock() instanceof BlockShaft ? Kind.SHAFT : s.getBlock() instanceof BlockPipe ? Kind.PIPE : null;
        Axis a = k == null ? null : k == Kind.PIPE ? BlockPipe.straightAlong(w, p) : s.getValue(ModernProps.AXIS);
        if (a == null || a == side.getAxis()) return null;
        return looking(getDefaultState().withProperty(TYPE, k), side, a);
    }
    private static IBlockState looking(IBlockState s, EnumFacing side, Axis a) { return s.withProperty(ModernProps.FACING6, side).withProperty(ModernProps.ALONG_FIRST, side.getAxis() != Axis.Z ? a != Axis.Z : a != Axis.Y); }
    /** what it holds lies this way */
    private static Axis along(IBlockState s) {
        Axis side = s.getValue(ModernProps.FACING6).getAxis();
        boolean first = !s.getValue(ModernProps.ALONG_FIRST);
        return side == Axis.Z ? first ? Axis.Y : Axis.X : first ? Axis.Z : side == Axis.X ? Axis.Y : Axis.X;
    }

    public static final class Placer extends ItemBlock {
        public Placer(Block b) { super(b); }
        @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing side, EntityPlayer e, ItemStack s) { return at(w, p) != null; }
        @Override
        public EnumActionResult onItemUse(EntityPlayer e, World w, BlockPos p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            Held h = at(w, p);
            IBlockState s = w.getBlockState(p);
            if (h == null || !e.capabilities.allowEdit) return EnumActionResult.FAIL;
            Bracket b = (Bracket) block;
            IBlockState to = b.fitting(w, p, s, side);
            if (to == null) to = b.fitting(w, p, s, ModernBlock.lookOrder(e)[0].getOpposite());
            if (to == null || to == h.state) return EnumActionResult.FAIL;
            if (w.isRemote) return EnumActionResult.SUCCESS;
            ItemStack old = h.item();
            h.state = to;
            ((TileModern) w.getTileEntity(p)).sync();
            w.playSound(null, p, b.getSoundType().getPlaceSound(), SoundCategory.BLOCKS, .75f, 1);
            if (!e.capabilities.isCreativeMode) {
                e.getHeldItem(hand).shrink(1);
                if (!old.isEmpty()) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(e, old);
            }
            return EnumActionResult.SUCCESS;
        }
    }
}
