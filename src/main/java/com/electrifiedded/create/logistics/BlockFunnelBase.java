/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.logistics.ISideInput;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** A funnel, on its own or above a belt. "facing" = where its mouth is, the inventory is behind it. "powered" is in the tile. */
public abstract class BlockFunnelBase extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB PLATE = box(0, 0, 0, 16, 4, 16);

    protected BlockFunnelBase(ModernSpec s, IProperty<?>... p) {
        super(s, p);
        derived(ModernProps.POWERED);
    }

    public abstract boolean brass();
    public abstract EnumFacing mouth(IBlockState s);
    /** null if it is no funnel */
    @Nullable public static EnumFacing facingOf(IBlockState s) { return s.getBlock() instanceof BlockFunnelBase ? ((BlockFunnelBase) s.getBlock()).mouth(s) : null; }

    @Nullable static TileFunnel at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileFunnel ? (TileFunnel) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileFunnel(); }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) { TileFunnel t = at(w, pos); return t == null ? s : s.withProperty(ModernProps.POWERED, t.powered); }
    @Override public boolean eventReceived(IBlockState s, World w, BlockPos pos, int id, int param) { return TileBlockEvents.receive(s, w, pos, id, param); }

    /** something below that a belt funnel stands on */
    static boolean onCarrier(World w, BlockPos pos) {
        TileEntity t = w.isBlockLoaded(pos.down()) ? w.getTileEntity(pos.down()) : null;
        return t instanceof ISideInput && ((ISideInput) t).carriesFunnel();
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); power(w, pos); }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (w.isRemote) return;
        power(w, pos);
        TileFunnel t = at(w, pos);
        if (t != null) t.lookAgain();
        IBlockState n = from.equals(pos.down()) ? fitting(w, pos, s) : s;
        if (n != s) w.setBlockState(pos, n, 3);
    }

    private static void power(World w, BlockPos pos) { TileFunnel t = w.isRemote ? null : at(w, pos); if (t != null) t.power(w.isBlockPowered(pos)); }

    /** the other kind of funnel when the belt below comes or goes */
    abstract IBlockState fitting(World w, BlockPos pos, IBlockState s);

    /** the tile stays when one kind becomes the other */
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) {
        if (w.getBlockState(pos).getBlock() instanceof BlockFunnelBase) return;
        TileFunnel t = at(w, pos);
        if (t != null) t.filter.drop();
        super.breakBlock(w, pos, s);
    }

    abstract List<AxisAlignedBB> boxes(IBlockState s);
    /** items get further in than anything else */
    abstract boolean itemsEnter(IBlockState s);

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) { return ModernShapes.union(boxes(s)); }
    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) { return ModernShapes.union(boxes(s)); }
    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB m, List<AxisAlignedBB> l, @Nullable Entity e, boolean actual) {
        if (e instanceof EntityItem && itemsEnter(s)) addCollisionBoxToList(pos, m, l, ModernShapes.towards(PLATE, mouth(s)));
        else for (AxisAlignedBB b : boxes(s)) addCollisionBoxToList(pos, m, l, b);
    }
    @Nullable @Override public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos pos, Vec3d a, Vec3d b) { return ModernShapes.trace(pos, a, b, boxes(s)); }

    static Map<EnumFacing, List<AxisAlignedBB>> around(AxisAlignedBB... north) {
        Map<EnumFacing, List<AxisAlignedBB>> m = new EnumMap<>(EnumFacing.class);
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            List<AxisAlignedBB> l = new ArrayList<>();
            for (AxisAlignedBB b : north) l.add(ModernShapes.fromNorth(b, f));
            m.put(f, l);
        }
        return m;
    }
}
