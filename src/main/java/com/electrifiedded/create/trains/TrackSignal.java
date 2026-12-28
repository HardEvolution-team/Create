/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

/** Lets one train at a time into the rails behind it. */
public class TrackSignal extends ModernBlock implements IWrenchable {
    public enum Type implements IStringSerializable { ENTRY_SIGNAL, CROSS_SIGNAL; @Override public String getName() { return name().toLowerCase(Locale.ROOT); } }
    public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);
    TrackSignal(ModernSpec s) { super(s, TYPE, ModernProps.POWERED); }
    @Nullable static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing f, float x, float y, float z, int m, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.POWERED, w.isBlockPowered(p)); }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        super.neighborChanged(s, w, p, b, from);
        if (w.isRemote || s.getValue(ModernProps.POWERED) == w.isBlockPowered(p)) return;
        if (s.getValue(ModernProps.POWERED)) w.scheduleUpdate(p, this, 4); else w.setBlockState(p, s.cycleProperty(ModernProps.POWERED), 2);
    }
    @Override public void updateTick(World w, BlockPos p, IBlockState s, Random r) { if (s.getValue(ModernProps.POWERED) && !w.isBlockPowered(p)) w.setBlockState(p, s.cycleProperty(ModernProps.POWERED), 2); }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (t != null) t.target.gone(); super.breakBlock(w, p, s); }
    @Override
    public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing f) {
        Tile t = at(w, p);
        if (w.isRemote || t == null) return true;
        SignalPoint q = t.point();
        if (q != null) q.cycle(p);
        e.sendStatusMessage(new TextComponentTranslation(q == null ? "create.track_signal.cannot_change_mode" : "create.track_signal.mode_change." + Type.values()[q.cross[q.sideOf(p)] ? 1 : 0].getName()), true);
        return true;
    }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { Tile t = at(w, p); return t != null && t.state == SignalPoint.State.RED ? 15 : 0; }

    public static final class Tile extends TileModern implements RailTarget.Holder, SignalPoint.Lamp {
        public final RailTarget target = new RailTarget(this, SignalPoint.class, SignalPoint::new);
        public SignalPoint.State state = SignalPoint.State.INVALID;
        /** 0 drawn by another one, 1 this side, 2 both */
        public int overlay = 1;
        private int hold;
        private boolean power;
        @Override public RailTarget railTarget() { return target; }
        @Nullable SignalPoint point() { return (SignalPoint) target.point(); }
        @Override public boolean lampPowered() { return power; }
        @Override public boolean lampCross() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof TrackSignal && s.getValue(TYPE) == Type.CROSS_SIGNAL; }
        @Override
        protected void serverTick() {
            IBlockState s = world.getBlockState(pos);
            if (!(s.getBlock() instanceof TrackSignal)) return;
            boolean on = s.getValue(ModernProps.POWERED), was = power;
            power = on;
            target.tick();
            SignalPoint p = point();
            if (p == null) { enter(SignalPoint.State.INVALID, 1); return; }
            if (was != on) p.power(pos, on);
            int i = p.sideOf(pos);
            if (i < 0) return;
            Type t = Type.values()[p.cross[i] ? 1 : 0];
            if (s.getValue(TYPE) != t) world.setBlockState(pos, s.withProperty(TYPE, t), 3);
            enter(p.states[i], p.overlay(pos));
        }
        private void enter(SignalPoint.State s, int o) {
            if (hold > 0) hold--;
            boolean same = overlay == o;
            overlay = o;
            if (state != s && !(s == SignalPoint.State.RED && hold > 0)) {
                state = s;
                hold = s == SignalPoint.State.GREEN || s == SignalPoint.State.YELLOW ? 15 : 0;
                world.updateComparatorOutputLevel(pos, getBlockType());
                same = false;
            }
            if (!same) sync();
        }
        @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return a.getBlock() != b.getBlock(); }
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).union(new AxisAlignedBB(target.railPos())).grow(2); }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { target.write(t); t.setInteger("State", state.ordinal()); t.setInteger("Overlay", overlay); t.setBoolean("Power", power); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); target.read(t); state = SignalPoint.State.values()[t.getInteger("State") & 3]; overlay = t.getInteger("Overlay"); power = t.getBoolean("Power"); }
    }
}
