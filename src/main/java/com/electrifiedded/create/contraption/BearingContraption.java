/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.*;

/** What a bearing turns: the block before it and all that holds on to it. */
public class BearingContraption extends Contraption {
    protected EnumFacing facing = EnumFacing.UP;
    protected boolean windmill;
    private int sails;

    public BearingContraption() {}
    public BearingContraption(EnumFacing f, boolean windmill) { facing = f; this.windmill = windmill; }

    @Override public String kindId() { return "create:bearing"; }
    @Override protected boolean isAnchor(BlockPos p) { return p.equals(anchor.offset(facing.getOpposite())); }
    @Override protected void add(MovedBlock b) { int n = blocks.size(); super.add(b); if (blocks.size() > n && BlockSail.catchesWind(b.state)) sails++; }
    public int sails() { return sails; }

    public boolean assemble(World w, BlockPos bearing) throws AssemblyException {
        if (!search(w, bearing.offset(facing), null) || blocks.isEmpty()) return false;
        if (windmill && sails < CreateConfig.windmillSails) throw new AssemblyException("not_enough_sails", sails, CreateConfig.windmillSails);
        boundsAround(facing.getAxis());
        return true;
    }

    @Override protected void writeMore(NBTTagCompound t) { t.setInteger("Facing", facing.getIndex()); }
    @Override protected void readMore(NBTTagCompound t) { facing = EnumFacing.byIndex(t.getInteger("Facing")); }

    /** a hand of a clock; the second one starts behind the first */
    public static class Hand extends BearingContraption {
        public boolean minute;
        public int offset;
        private final Set<BlockPos> taken = new HashSet<>();
        public Hand() {}
        Hand(EnumFacing f, Hand first, int offset) {
            super(f, false);
            this.offset = offset;
            minute = first != null;
            if (first != null) for (BlockPos p : first.blocks.keySet()) taken.add(p.add(first.anchor));
        }
        @Override public String kindId() { return "create:clockwork"; }
        @Override protected boolean isAnchor(BlockPos p) { return p.equals(anchor.offset(facing.getOpposite(), offset + 1)) || taken.contains(p); }
        @Override public boolean assemble(World w, BlockPos bearing) throws AssemblyException {
            if (!search(w, bearing.offset(facing, offset + 1), null) || blocks.isEmpty()) return false;
            boundsAround(facing.getAxis());
            return true;
        }
        int length() { int i = 0; while (i < 16 && blocks.containsKey(BlockPos.ORIGIN.offset(facing, i))) i++; return i; }
        @Override protected void writeMore(NBTTagCompound t) { super.writeMore(t); t.setBoolean("Minute", minute); t.setInteger("Offset", offset); }
        @Override protected void readMore(NBTTagCompound t) { super.readMore(t); minute = t.getBoolean("Minute"); offset = t.getInteger("Offset"); }
    }
}
