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


public class TileSteamEngine extends TileModern implements IValueHost, IGoggleInfo {
    /** called on the client when the piston starts its way down */
    public static java.util.function.Consumer<TileSteamEngine> puff = t -> {};
    private static final String[] WAYS = {"clockwise", "counter_clockwise"};
    private final ChoiceBox way = new ChoiceBox("create.contraptions.windmill.rotation_direction", "create.generic.", WAYS, 19, this::spot, v -> sync()) {
        @Override public int valueIcon() { return value() == 0 ? 19 : 84; }
    };
    /** client: where the piston was, in turns */
    public double turnBefore;

    @Nullable private IBlockState engine() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockSteamEngine ? s : null; }
    @Nullable
    public TilePoweredShaft shaft() {
        IBlockState s = engine();
        TileEntity t = s == null ? null : world.getTileEntity(BlockSteamEngine.shaftOf(s, pos));
        return t instanceof TilePoweredShaft && ((TilePoweredShaft) t).takes(pos) ? (TilePoweredShaft) t : null;
    }
    @Nullable
    TileTank tank() {
        IBlockState s = engine();
        TileEntity t = s == null ? null : world.getTileEntity(pos.offset(BlockSteamEngine.out(s).getOpposite()));
        return t instanceof TileTank ? ((TileTank) t).body() : null;
    }
    void stop() { if (world.isRemote) return; TilePoweredShaft p = shaft(); if (p != null) p.release(pos); }

    @Override
    protected void serverTick() {
        IBlockState s = engine();
        TilePoweredShaft p = shaft();
        if (s == null || p == null) return;
        TileTank t = tank();
        EnumFacing out = BlockSteamEngine.out(s);
        if (t == null) {
            if (p.isDrivenBy(pos) && world.isBlockLoaded(pos.offset(out.getOpposite()))) p.drive(pos, 0, 0);
            return;
        }
        Axis a = p.rotorState().getValue(ModernProps.AXIS);
        if (a == out.getAxis()) return;
        EnumFacing f = out.getAxis() == Axis.Y ? s.getValue(ModernProps.FACING4) : out;
        float e = MathHelper.clamp(t.boiler.efficiency(t), 0, 1);
        int dir = e == 0 || a == Axis.Y ? 1 : f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? 1 : -1;
        if (a == Axis.Z) dir = -dir;
        if (way.value() == 1) dir = -dir;
        // something else turns the shaft already: with it, not against it
        if (p.hasSource() && p.theoreticalSpeed() != 0 && p.theoreticalSpeed() > 0 != dir > 0) { way.set(1 - way.value()); dir = -dir; sync(); }
        p.drive(pos, dir, e);
        if (e > 0 && world.getTotalWorldTime() % 40 == 0) com.electrifiedded.create.AllAwards.give(this, "steam_engine");
    }
    @Override protected void clientTick() { puff.accept(this); }

    // ---- value, goggles ----

    @Nullable
    private Vec3d spot(EnumFacing side) {
        IBlockState s = engine();
        if (s == null) return null;
        EnumFacing out = BlockSteamEngine.out(s);
        if (side.getAxis() == out.getAxis() || (out.getAxis() == Axis.Y ? side.getAxis() == s.getValue(ModernProps.FACING4).getAxis() : side.getAxis() == Axis.Y)) return null;
        return new Vec3d(.5, .5, .5).add(new Vec3d(side.getDirectionVec()).scale(6.5 / 16)).add(new Vec3d(out.getDirectionVec()).scale(1 / 16d));
    }
    @Override public IValueBox valueOn(EnumFacing side) { TilePoweredShaft p = shaft(); return p == null || !p.hasSource() ? way : null; }
    @Override public boolean addGoggleLines(List<String> l, boolean sneaking) { TilePoweredShaft p = shaft(); return p != null && p.isDrivenBy(pos) && p.engineLines(l, sneaking); }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(2); }
    @Override public double getMaxRenderDistanceSquared() { return 128 * 128; }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("ScrollValue", way.value()); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); way.set(t.getInteger("ScrollValue")); }
}
