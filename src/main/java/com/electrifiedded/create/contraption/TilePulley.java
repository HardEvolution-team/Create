/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.value.ValueBoxes;
import com.electrifiedded.create.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class TilePulley extends TileLinear {
    private int start;
    /** only the hook goes down until it meets something */
    private boolean bare;

    @Override protected EnumFacing way() { return EnumFacing.DOWN; }
    @Override protected int range() { return Math.max(0, Math.min(CreateConfig.ropeLength, pos.getY() - 1)); }
    @Override protected int startOffset() { return start; }
    @Override protected boolean emptyMoves() { return bare; }
    @Override protected Vec3d place(float o) { return new Vec3d(pos.getX(), pos.getY() - 1 - o, pos.getZ()); }
    @Nullable @Override protected Vec3d spot(EnumFacing side) { return side == EnumFacing.UP ? ValueBoxes.onSide(side, 8, 8, 15.5) : null; }
    void cutOff() { if (running) return; offset = 0; start = 0; sync(); }

    @Override
    protected void assemble() throws AssemblyException {
        if (!(world.getBlockState(pos).getBlock() instanceof BlockPulley)) return;
        int n = 0;
        while (n < CreateConfig.ropeLength && world.getBlockState(pos.down(n + 1)).getBlock() instanceof BlockRope) n++;
        offset = before = n;
        if (n >= range() && speed() > 0 || n <= 0 && speed() < 0) return;
        BlockPos at = pos.down(n + 1);
        Moved c = new Moved(n);
        c.assemble(world, at);
        EnumFacing go = speed() > 0 ? EnumFacing.DOWN : EnumFacing.UP;
        boolean can = !c.blocks.isEmpty() && !c.blocked(world, at.offset(go), go);
        if (!c.blocks.isEmpty() && !can && speed() > 0) return;
        start = n;
        RawBlocks raw = new RawBlocks(world);
        for (int i = 1; i <= n; i++) raw.set(pos.down(i), Blocks.AIR.getDefaultState());
        raw.finish();
        bare = !can;
        if (can) { c.removeFrom(world, BlockPos.ORIGIN); launch(c, at); }
        else running = true;
    }

    /** meets a block: takes it along from here */
    @Override
    protected void entering(int cell) {
        if (cell >= 199 && !world.isRemote) com.electrifiedded.create.AllAwards.give(this, "pulley_maxed");
        if (moved != null || speed() <= 0) return;
        BlockPos p = pos.down(cell + 1);
        IBlockState s = world.getBlockState(p);
        if (!MoveRules.isNeeded(s, world, p) || MoveRules.isBrittle(s)) return;
        offset = cell;
        letGo();
        pending = true;
    }

    @Override
    protected void putBack() {
        bare = false;
        start = 0;
        if (isInvalid() || offset < 1) return;
        RawBlocks raw = new RawBlocks(world);
        for (int i = 1; i <= (int) offset; i++) {
            BlockPos p = pos.down(i);
            IBlockState s = world.getBlockState(p);
            if (s.getBlockHardness(world, p) < 0) continue;
            if (!s.getBlock().isAir(s, world, p) && !s.getMaterial().isLiquid()) world.destroyBlock(p, true);
            raw.set(p, (i == (int) offset ? AllContent.PULLEY_MAGNET : AllContent.ROPE).getDefaultState());
        }
        raw.finish();
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).expand(0, -offset - 1, 0); }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("InitialOffset", start); t.setBoolean("Bare", bare); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { start = t.getInteger("InitialOffset"); bare = t.getBoolean("Bare"); super.readFromNBT(t); }

    public static class Moved extends Contraption {
        private int rope;
        public Moved() {}
        Moved(int rope) { this.rope = rope; }
        @Override public String kindId() { return "create:pulley"; }
        @Override public boolean translates() { return true; }
        /** its own hook goes away first */
        @Override protected boolean passes(World w, BlockPos l, IBlockState there, EnumFacing to) { return to == EnumFacing.UP && l.equals(BlockPos.ORIGIN) && there.getBlock() == AllContent.PULLEY_MAGNET; }
        void assemble(World w, BlockPos p) throws AssemblyException { search(w, p, null); }
        @Override protected boolean isAnchor(BlockPos p) { return p.getX() == anchor.getX() && p.getZ() == anchor.getZ() && p.getY() > anchor.getY() && p.getY() <= anchor.getY() + rope + 1; }
        @Override protected void writeMore(NBTTagCompound t) { t.setInteger("InitialOffset", rope); }
        @Override protected void readMore(NBTTagCompound t) { rope = t.getInteger("InitialOffset"); }
    }
}
