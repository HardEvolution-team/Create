/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.contraption.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** A gantry carriage on its way; follows the shaft beside it. */
public class EntityGantry extends EntityContraption {
    private Vec3d drift = Vec3d.ZERO;
    private float last;
    /** blocks that a sequence still allows; -1 = no limit */
    private double limit = -1;

    public EntityGantry(World w) { super(w); }
    EntityGantry(World w, Moved c) { this(w); take(c); }

    @Override
    protected void advance() {
        EnumFacing f = ((Moved) contraption).facing;
        TileEntity t = world.getTileEntity(new BlockPos(at.x + .5, at.y + .5, at.z + .5).offset(f.getOpposite()));
        BlockGantryShaft.Tile shaft = t instanceof BlockGantryShaft.Tile ? (BlockGantryShaft.Tile) t : null;
        IBlockState s = shaft == null ? null : shaft.rotorState();
        float v = shaft == null ? 0 : shaft.carries();
        if (v == 0 || s.getValue(ModernProps.POWERED)) { if (!world.isRemote) disassemble(); return; }
        if (last != 0 && Math.signum(last) != Math.signum(v)) contraption.stop(world);
        if (last != v && !world.isRemote) limit = com.electrifiedded.create.kinetics.TileSequencer.limit(shaft, com.electrifiedded.create.kinetics.TileSequencer.Kind.TURN_DISTANCE);
        last = v;
        if (contraption.stalled) return;
        if (limit >= 0) { v = (float) MathHelper.clamp(v, -limit, limit); limit = Math.max(0, limit - Math.abs(v)); if (v == 0) return; }
        EnumFacing along = s.getValue(ModernProps.FACING6), go = v < 0 ? along.getOpposite() : along;
        int i = along.getAxis().ordinal(), sign = go.getAxisDirection().getOffset();
        double here = i == 0 ? at.x : i == 1 ? at.y : at.z, next = here + sign * Math.abs(v);
        double cell = sign > 0 ? Math.ceil(next - 1e-6) : Math.floor(next + 1e-6), was = sign > 0 ? Math.ceil(here - 1e-6) : Math.floor(here + 1e-6);
        if (cell != was) {
            BlockPos to = new BlockPos(i == 0 ? cell : Math.round(at.x), i == 1 ? cell : Math.round(at.y), i == 2 ? cell : Math.round(at.z));
            // the end of the line or something in the way
            if (!BlockGantryShaft.same(world.getBlockState(to.offset(f.getOpposite())), along) || contraption.blocked(world, to, go)) {
                at = new Vec3d(i == 0 ? was : at.x, i == 1 ? was : at.y, i == 2 ? was : at.z);
                if (!world.isRemote) disassemble();
                return;
            }
        }
        at = at.add(new Vec3d(go.getDirectionVec()).scale(Math.abs(v))).add(drift.scale(.3));
        drift = drift.scale(.7);
    }

    /** the server's place, now and then */
    @Override public void setPositionAndRotationDirect(double x, double y, double z, float a, float b, int n, boolean t) { drift = new Vec3d(x - .5, y, z - .5).subtract(at); if (drift.lengthSquared() > 4) { put(at.add(drift)); drift = Vec3d.ZERO; } }
    @Override public Placing placing() { return new Placing(new BlockPos(Math.round(at.x), Math.round(at.y), Math.round(at.z)), null, 0); }

    public static class Moved extends Contraption {
        EnumFacing facing = EnumFacing.UP;
        public Moved() {}
        Moved(EnumFacing f) { facing = f; }
        @Override public String kindId() { return "create:gantry"; }
        @Override public boolean translates() { return true; }
        boolean assemble(World w, BlockPos p) throws AssemblyException { return search(w, p, null) && !blocks.isEmpty(); }
        @Override protected boolean isAnchor(BlockPos p) { return p.equals(anchor.offset(facing.getOpposite())); }
        @Override protected void writeMore(NBTTagCompound t) { t.setInteger("Facing", facing.getIndex()); }
        @Override protected void readMore(NBTTagCompound t) { facing = EnumFacing.byIndex(t.getInteger("Facing")); }
    }
}
