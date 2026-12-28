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

/** Gives a signal while a train passes, or one with certain cargo. */
public class TrackObserver extends ModernBlock implements IWrenchable {
    TrackObserver(ModernSpec s) { super(s, ModernProps.POWERED); }
    @Nullable static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public boolean canProvidePower(IBlockState s) { return true; }
    @Override public int getWeakPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) { return s.getValue(ModernProps.POWERED) ? 15 : 0; }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing f) { return false; }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (t != null) { t.target.gone(); t.filter.drop(); } super.breakBlock(w, p, s); }

    public static final class Point extends EdgePoint.Single {
        static { register("observer", Point.class, Point::new); }
        static void init() {}
        int on;
        ItemStack filter = ItemStack.EMPTY;
        @Nullable UUID train;
        void keep(Train t) { on = 8; train = t.id; }
        @Override protected void tick(RailGraph g, boolean before) { if (on > 0) on--; if (on == 0) train = null; }
        @Override public void tileAdded(TileEntity t, boolean front) { super.tileAdded(t, front); filter = ((Tile) t).filter.stack().copy(); }
        @Override protected void readKept(NBTTagCompound t) { on = t.getInteger("Activated"); filter = new ItemStack(t.getCompoundTag("Filter")); train = t.hasUniqueId("TrainId") ? t.getUniqueId("TrainId") : null; }
        @Override protected void write(NBTTagCompound t) { super.write(t); t.setInteger("Activated", on); t.setTag("Filter", filter.writeToNBT(new NBTTagCompound())); if (train != null) t.setUniqueId("TrainId", train); }
    }
    public static final class Tile extends TileModern implements RailTarget.Holder, com.electrifiedded.archaiclib.modern.value.IValueHost {
        public final RailTarget target = new RailTarget(this, Point.class, Point::new);
        public final com.electrifiedded.archaiclib.modern.filter.FilterSlot filter = new com.electrifiedded.archaiclib.modern.filter.FilterSlot(this, f -> new Vec3d(.5, 15.5 / 16, .5), this::changed).titled("train_observer.cargo_filter");
        /** the name of the last one */
        String passing = "";
        private void changed() { Point p = (Point) target.point(); if (p != null) p.filter = filter.stack().copy(); sync(); }
        @Nullable @Override public com.electrifiedded.archaiclib.modern.value.IValueBox valueOn(EnumFacing f) { return f == EnumFacing.UP ? filter : null; }
        @Override public RailTarget railTarget() { return target; }
        @Override
        protected void serverTick() {
            target.tick();
            Point p = (Point) target.point();
            boolean on = p != null && p.on > 0;
            IBlockState s = world.getBlockState(pos);
            if (!(s.getBlock() instanceof TrackObserver) || s.getValue(ModernProps.POWERED) == on) return;
            Train t = on && p.train != null ? Train.of(world, p.train) : null;
            passing = t == null ? "" : t.title().getUnformattedText();
            world.setBlockState(pos, s.withProperty(ModernProps.POWERED, on), 3);
            com.electrifiedded.create.display.BlockDisplayLink.each(world, pos, k -> k.transfer(), "observed_train_name");
        }
        @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return a.getBlock() != b.getBlock(); }
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).union(new AxisAlignedBB(target.railPos())).grow(2); }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { target.write(t); t.merge(filter.write()); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); target.read(t); filter.read(t); }
    }
}
