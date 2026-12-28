package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import com.electrifiedded.create.kinetics.BlockChainDrive.Part;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;

public class TileChainDrive extends TileKinetic {
    Part part = Part.NONE;
    boolean along;

    protected float modifier() { return 1; }

    private Axis axis() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockChainDrive ? s.getValue(ModernProps.AXIS) : Axis.Y; }
    Axis chainAxis() { Axis a = axis(); return along ? a == Axis.X ? Axis.Y : Axis.X : a == Axis.Z ? Axis.Y : Axis.Z; }

    void relink() {
        part = Part.NONE;
        along = false;
        for (EnumFacing f : EnumFacing.VALUES) link(f);
        sync();
    }

    /** looks at the neighbour on one side: the chain gets longer or shorter there */
    void link(EnumFacing f) {
        Axis axis = axis();
        if (f.getAxis() == axis) return;
        Part p = part;
        boolean a = along, positive = f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        boolean first = axis == Axis.X ? f.getAxis() == Axis.Y : f.getAxis() == Axis.X;
        BlockPos q = pos.offset(f);
        if (!world.isBlockLoaded(q)) return;
        net.minecraft.tileentity.TileEntity t = world.getBlockState(q).getBlock() instanceof BlockChainDrive ? world.getTileEntity(q) : null;
        if (!(t instanceof TileChainDrive)) {
            if (first != a || p == Part.NONE) return;
            if (p == Part.MIDDLE) p = positive ? Part.END : Part.START;
            else if ((p == Part.START) == positive) p = Part.NONE;
        } else {
            TileChainDrive o = (TileChainDrive) t;
            if (o.axis() == f.getAxis() || o.part != Part.NONE && o.chainAxis() != f.getAxis()) return;
            if (p == Part.NONE) { p = positive ? Part.START : Part.END; a = first; }
            else if (chainAxis() != f.getAxis()) return;
            if ((p == Part.START) != positive) p = Part.MIDDLE;
        }
        if (p == part && a == along) return;
        part = p;
        along = a;
        sync();
    }

    void turnTo(IBlockState to) {
        detach();
        removeSource();
        world.setBlockState(pos, to, 2);
        relink();
        world.notifyNeighborsOfStateChange(pos, to.getBlock(), false);
        restart();
    }

    @Override
    protected float customRatio(TileKinetic to, BlockPos d, boolean shafts) {
        if (shafts || !(to instanceof TileChainDrive) || d.distanceSq(BlockPos.ORIGIN) != 1) return 0;
        TileChainDrive o = (TileChainDrive) to;
        EnumFacing f = EnumFacing.getFacingFromVector(d.getX(), d.getY(), d.getZ());
        if (f.getAxis() != chainAxis() || o.chainAxis() != chainAxis()) return 0;
        boolean positive = f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        return part == Part.MIDDLE || part == (positive ? Part.START : Part.END) ? modifier() / o.modifier() : 0;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setByte("Chain", (byte) (part.ordinal() * 2 + (along ? 1 : 0))); return super.writeToNBT(t); }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        int c = t.hasKey("Chain") ? t.getByte("Chain") & 7 : Part.NONE.ordinal() * 2;
        part = Part.values()[c >> 1];
        along = (c & 1) == 1;
        super.readFromNBT(t);
    }

    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        Part before = part;
        boolean was = along;
        super.onDataPacket(m, p);
        if (before != part || was != along) world.markBlockRangeForRenderUpdate(pos, pos);
    }

    /** the stronger the redstone signal, the faster the rest of the chain */
    public static class Gearshift extends TileChainDrive {
        private int signal, wait;
        private boolean changed;

        @Override protected float modifier() { return signal == 0 ? 1 : 1 + (signal + 1) / 16f; }

        void look() { if (world.getRedstonePowerFromNeighbors(pos) != signal) changed = true; }

        @Override
        protected void kineticTick() {
            super.kineticTick();
            if (wait-- <= 0) { wait = 40; look(); }
            if (!changed) return;
            changed = false;
            detach();
            removeSource();
            signal = world.getRedstonePowerFromNeighbors(pos);
            attach();
            sync();
        }

        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("Signal", signal); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { signal = t.getInteger("Signal"); super.readFromNBT(t); }
    }
}
