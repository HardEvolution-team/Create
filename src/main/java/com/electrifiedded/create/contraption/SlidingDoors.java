/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernSlidingDoor;
import com.electrifiedded.archaiclib.modern.contraption.*;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;

import java.util.*;
import java.util.function.Function;

/** Doors that open by themselves where the elevator (or train) stops, and the ones behind them. */
public final class SlidingDoors implements MovingPart {
    /** which doors open at a stop */
    public enum Side {
        ALL, NORTH, EAST, SOUTH, WEST, NONE;
        public boolean opens(EnumFacing f) { return this == ALL || name().equalsIgnoreCase(f.getName()); }
        public static Side of(String s) { for (Side x : values()) if (x.name().equals(s)) return x; return ALL; }
        public String key() { return "create.contraption.door_control." + name().toLowerCase(Locale.ROOT); }
    }
    /** where a contraption stands; null = on its way or no stop */
    static final List<Function<Contraption, Side>> STOPS = new ArrayList<>();
    static {
        STOPS.add(c -> {
            TileElevator t = c instanceof TileElevator.Moved ? ((TileElevator.Moved) c).pulley() : null;
            BlockElevator.BlockFloor.Tile f = t == null ? null : t.stop();
            return f == null ? null : f.doors;
        });
    }
    public static void stops(Function<Contraption, Side> f) { STOPS.add(f); }

    @Override public boolean ticksWhileOff() { return true; }
    @Override public ItemStack switchedBy(MovingContext c) { return new ItemStack(net.minecraft.item.Item.getItemFromBlock(c.state().getBlock())); }

    @Override
    public void tick(MovingContext c) {
        MovedBlock b = c.contraption.blocks.get(c.local());
        if (b == null || !(b.state.getBlock() instanceof BlockDoor) || b.state.getValue(BlockDoor.HALF) != BlockDoor.EnumDoorHalf.LOWER) return;
        if (c.world.isRemote) {
            TileEntity t = c.contraption.world().getTileEntity(c.local());
            if (t instanceof ModernSlidingDoor.Tile) ((ModernSlidingDoor.Tile) t).update();
            return;
        }
        EnumFacing out = out(c, b.state);
        boolean open = false;
        if (!c.disabled && !c.contraption.stalled) for (Function<Contraption, Side> f : STOPS) { Side s = f.apply(c.contraption); open |= s != null && s.opens(out); }
        if (c.firstMove && open) return;
        boolean known = c.data.hasKey("Open"), was = c.data.getBoolean("Open");
        c.data.setBoolean("Open", open);
        if (known && was == open || b.state.getValue(BlockDoor.OPEN) == open || c.position == null) return;
        c.contraption.entity.change(c.local(), b.state.withProperty(BlockDoor.OPEN, open));
        BlockPos there = new BlockPos(c.position).offset(out);
        IBlockState s = c.world.getBlockState(there);
        if (s.getBlock() instanceof BlockDoor) {
            IBlockState low = s.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.LOWER ? s : c.world.getBlockState(there.down());
            if (low.getBlock() == s.getBlock() && low.getValue(BlockDoor.FACING).getAxis() == out.getAxis()) ((BlockDoor) s.getBlock()).toggleDoor(c.world, there, open);
        }
        if (open) c.world.playSound(null, new BlockPos(c.position), SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, .125f, 1);
    }

    /** to the outside, as seen from the middle */
    private static EnumFacing out(MovingContext c, IBlockState s) {
        EnumFacing f = s.getValue(BlockDoor.FACING), o = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, f.getAxis());
        Vec3d d = new Vec3d(c.local()).add(.5, .5, .5).add(new Vec3d(f.getDirectionVec()).scale(-.45)).subtract(com.electrifiedded.archaiclib.modern.rail.RailMath.center(c.contraption.bounds));
        return c.turned((f.getAxis() == EnumFacing.Axis.X ? d.x : d.z) < 0 ? o.getOpposite() : o);
    }
}
