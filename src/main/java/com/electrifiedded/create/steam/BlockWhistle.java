/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.steam;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.fluids.BlockTank;
import com.electrifiedded.create.fluids.TileTank;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;


/** On a hot boiler it sounds while it has a signal. Used on itself it gets longer and deeper. */
public class BlockWhistle extends ModernBlock implements IWrenchable {
    public enum Size implements IStringSerializable {
        SMALL, MEDIUM, LARGE;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final PropertyBool WALL = PropertyBool.create("wall");
    public static final PropertyEnum<Size> SIZE = PropertyEnum.create("size", Size.class);

    public BlockWhistle(ModernSpec s) {
        super(s, ModernProps.FACING4, WALL, SIZE, ModernProps.POWERED);
        derived(SIZE, ModernProps.POWERED);
        setDefaultState(getDefaultState().withProperty(SIZE, Size.MEDIUM));
        shape(b -> {
            int d = 4 - b.getValue(SIZE).ordinal();
            AxisAlignedBB a = box(d, 3, d, 16 - d, 16, 16 - d);
            return a.union(b.getValue(WALL) ? ModernShapes.towards(box(1, 0, 1, 15, 3, 15), b.getValue(ModernProps.FACING4).getOpposite()) : box(1, 0, 1, 15, 3, 15));
        });
    }
    /** to the tank */
    static EnumFacing holder(IBlockState s) { return s.getValue(WALL) ? s.getValue(ModernProps.FACING4) : EnumFacing.DOWN; }
    @Nullable static TileWhistle at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileWhistle ? (TileWhistle) t : null; }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileWhistle(); }
    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        TileWhistle t = at(w, pos);
        return t == null ? s : s.withProperty(SIZE, t.size).withProperty(ModernProps.POWERED, t.on);
    }

    @Override public boolean canPlaceBlockOnSide(World w, BlockPos pos, EnumFacing side) { return super.canPlaceBlockOnSide(w, pos, side) && w.getBlockState(pos.offset(side.getAxis() == Axis.Y ? EnumFacing.DOWN : side.getOpposite())).getBlock() instanceof BlockTank; }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        boolean wall = side.getAxis() != Axis.Y;
        return getDefaultState().withProperty(WALL, wall).withProperty(ModernProps.FACING4, wall ? side.getOpposite() : p.getHorizontalFacing());
    }
    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState s) {
        super.onBlockAdded(w, pos, s);
        BlockTank.recount(w, pos.offset(holder(s)));
        w.scheduleUpdate(pos, this, 1);
    }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        super.breakBlock(w, pos, s);
        BlockTank.recount(w, pos.offset(holder(s)));
    }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        if (w.isRemote) return;
        if (!(w.getBlockState(pos.offset(holder(s))).getBlock() instanceof BlockTank)) {
            dropBlockAsItem(w, pos, s, 0);
            w.setBlockToAir(pos);
            return;
        }
        look(w, pos);
    }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { if (!w.isRemote) look(w, pos); }
    private static void look(World w, BlockPos pos) {
        TileWhistle t = at(w, pos);
        if (t == null) return;
        int n = 0;
        while (n < 24) {
            IBlockState s = w.getBlockState(pos.up(1 + n / 2));
            if (!(s.getBlock() instanceof BlockWhistlePipe)) break;
            if (s.getValue(BlockWhistlePipe.SHAPE) == BlockWhistlePipe.Shape.SINGLE) { n++; break; }
            n += 2;
        }
        boolean on = w.isBlockPowered(pos);
        if (t.on == on && t.pitch == n) return;
        t.on = on;
        if (t.blows()) com.electrifiedded.create.AllAwards.give(t, "steam_whistle");
        t.pitch = n;
        t.sync();
    }

    static boolean grow(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand) {
        if (p.getHeldItem(hand).getItem() != Item.getItemFromBlock(AllContent.STEAM_WHISTLE)) return false;
        if (w.isRemote) return true;
        for (int i = 1; i <= 6; i++) {
            BlockPos up = pos.up(i);
            IBlockState t = w.getBlockState(up);
            boolean pipe = t.getBlock() instanceof BlockWhistlePipe, half = pipe && t.getValue(BlockWhistlePipe.SHAPE) == BlockWhistlePipe.Shape.SINGLE;
            if (pipe && !half) continue;
            if (!pipe && (w.isOutsideBuildHeight(up) || !t.getBlock().isReplaceable(w, up))) break;
            w.setBlockState(up, AllContent.STEAM_WHISTLE_EXTENSION.getDefaultState().withProperty(BlockWhistlePipe.SHAPE, half ? BlockWhistlePipe.Shape.DOUBLE : BlockWhistlePipe.Shape.SINGLE), 3);
            float pitch = (float) Math.pow(2, -(half ? i * 2 : i * 2 - 1) / 12d);
            w.playSound(null, up, SoundEvents.BLOCK_NOTE_XYLOPHONE, SoundCategory.BLOCKS, .25f, pitch);
            w.playSound(null, up, net.minecraft.block.SoundType.METAL.getHitSound(), SoundCategory.BLOCKS, 1, pitch);
            w.scheduleUpdate(pos, s.getBlock(), 1);
            break;
        }
        return true;
    }
    @Override public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) { return grow(w, pos, s, p, hand); }
    /** next size */
    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        TileWhistle t = at(w, pos);
        if (t == null) return false;
        t.size = Size.values()[(t.size.ordinal() + 1) % 3];
        t.sync();
        return true;
    }
}
