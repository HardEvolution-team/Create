/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Peculiar and haunted bell. The haunted one shows the dark places around on which monsters can appear. */
public class BlockBell extends ModernBlock {
    public enum Hold implements IStringSerializable { FLOOR, CEILING, SINGLE_WALL, DOUBLE_WALL; @Override public String getName() { return name().toLowerCase(Locale.ROOT); } }
    public static final PropertyEnum<Hold> HOLD = PropertyEnum.create("attachment", Hold.class);
    private static final int RANGE = 10;
    private final boolean haunted;

    public BlockBell(ModernSpec s, boolean haunted) {
        super(s, HOLD, ModernProps.FACING4, ModernProps.POWERED);
        this.haunted = haunted;
        derived(ModernProps.POWERED);
        shape(b -> {
            boolean z = b.getValue(ModernProps.FACING4).getAxis() == EnumFacing.Axis.Z;
            switch (b.getValue(HOLD)) {
                case FLOOR: return z ? box(0, 0, 3, 16, 13, 13) : box(3, 0, 0, 13, 13, 16);
                case CEILING: return z ? box(0, 1, 3, 16, 16, 13) : box(3, 1, 0, 13, 16, 16);
                default: return z ? box(3, 1, 0, 13, 13, 16) : box(0, 1, 3, 16, 13, 13);
            }
        });
    }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Nullable private static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }

    private static boolean solid(World w, BlockPos p, EnumFacing f) { return w.getBlockState(p.offset(f)).isSideSolid(w, p.offset(f), f.getOpposite()); }
    private static boolean holds(World w, BlockPos p, IBlockState s) {
        switch (s.getValue(HOLD)) { case FLOOR: return solid(w, p, EnumFacing.DOWN); case CEILING: return solid(w, p, EnumFacing.UP); default: return solid(w, p, s.getValue(ModernProps.FACING4)); }
    }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing f) { return solid(w, p, f.getOpposite()) && super.canPlaceBlockOnSide(w, p, f); }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        if (side.getAxis() == EnumFacing.Axis.Y) return getDefaultState().withProperty(HOLD, side == EnumFacing.UP ? Hold.FLOOR : Hold.CEILING).withProperty(ModernProps.FACING4, e.getHorizontalFacing());
        return getDefaultState().withProperty(HOLD, solid(w, p, side) ? Hold.DOUBLE_WALL : Hold.SINGLE_WALL).withProperty(ModernProps.FACING4, side.getOpposite());
    }
    @Override public void onBlockAdded(World w, BlockPos p, IBlockState s) { super.onBlockAdded(w, p, s); haunt(w, p, s); }
    /** 1.12 has no soul fire: any fire on soul sand does it */
    private boolean haunt(World w, BlockPos p, IBlockState s) {
        if (haunted || w.isRemote || w.getBlockState(p.down()).getBlock() != Blocks.FIRE || w.getBlockState(p.down(2)).getBlock() != Blocks.SOUL_SAND) return false;
        w.setBlockState(p, AllContent.HAUNTED_BELL.getDefaultState().withProperty(HOLD, s.getValue(HOLD)).withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4)), 3);
        w.playSound(null, p, AllContent.HAUNTED_BELL_CONVERT, SoundCategory.BLOCKS, 1, 1);
        ((WorldServer) w).spawnParticle(EnumParticleTypes.FLAME, p.getX() + .5, p.getY() + .5, p.getZ() + .5, 20, .1, .1, .1, .1);
        return true;
    }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        super.neighborChanged(s, w, p, b, from);
        if (w.isRemote) return;
        if (!holds(w, p, s)) { w.destroyBlock(p, true); return; }
        if (haunt(w, p, s)) return;
        Tile t = at(w, p);
        boolean on = w.isBlockPowered(p);
        if (t == null || t.powered == on) return;
        t.powered = on;
        t.sync();
        if (on) ring(w, p, s.getValue(HOLD).ordinal() < 2 ? s.getValue(ModernProps.FACING4) : s.getValue(ModernProps.FACING4).rotateY());
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        boolean along = f.getAxis() == s.getValue(ModernProps.FACING4).getAxis();
        if (f.getAxis() == EnumFacing.Axis.Y || hy > .8124f || along != s.getValue(HOLD).ordinal() < 2) return false;
        if (!w.isRemote) { ring(w, p, f); if (haunted) com.electrifiedded.create.AllAwards.give(e, "haunted_bell"); }
        return true;
    }
    private void ring(World w, BlockPos p, EnumFacing f) {
        Tile t = at(w, p);
        if (t == null || haunted && t.ticks > 0 && t.ticks < 65) return;
        t.ticks = 1;
        t.side = f;
        t.sync();
        w.playSound(null, p, haunted ? AllContent.HAUNTED_BELL_USE : AllContent.PECULIAR_BELL_USE, SoundCategory.BLOCKS, haunted ? 4 : 2, .94f);
    }

    public static class Tile extends TileModern {
        boolean powered;
        /** since it was rung; 0 = still */
        private int ticks;
        private EnumFacing side = EnumFacing.NORTH;
        public EnumFacing side() { return side; }
        /** degrees */
        public float swing(float partial) { if (ticks == 0) return 0; float t = (ticks + partial) / 1.5f; return (float) Math.toDegrees(1.2 * Math.sin(t / Math.PI) / (2.5 + t / 3)); }
        @Override protected void serverTick() { if (ticks > 0 && ++ticks > 74) ticks = 0; }
        @Override
        protected void clientTick() {
            if (ticks == 0) return;
            if (++ticks > 74) { ticks = 0; return; }
            // the wave goes out one block every three ticks
            if (getBlockType() != AllContent.HAUNTED_BELL || ticks % 3 != 0 || ticks / 3 > RANGE) return;
            int r = ticks / 3;
            for (BlockPos p : BlockPos.getAllInBox(pos.add(-r, -r, -r), pos.add(r, r, r))) if (Math.round(Math.sqrt(p.distanceSq(pos))) == r && dark(world, p)) {
                for (int i = 0; i < 6; i++) world.spawnParticle(EnumParticleTypes.SPELL_MOB, true, p.getX() + .2 + world.rand.nextDouble() * .6, p.getY() + .1 + i * .15, p.getZ() + .2 + world.rand.nextDouble() * .6, .3, .9, .95);
            }
        }
        private static boolean dark(World w, BlockPos p) {
            IBlockState below = w.getBlockState(p.down()), s = w.getBlockState(p);
            return w.getLightFor(EnumSkyBlock.BLOCK, p) < 8 && !s.isNormalCube() && !s.getMaterial().isLiquid() && !w.getBlockState(p.up()).isNormalCube() && s.getCollisionBoundingBox(w, p) == Block.NULL_AABB
                    && below.getBlock().canCreatureSpawn(below, w, p.down(), EntityLiving.SpawnPlacementType.ON_GROUND);
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setBoolean("Powered", powered); t.setInteger("Ringing", ticks); t.setInteger("Side", side.getIndex()); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); powered = t.getBoolean("Powered"); ticks = t.getInteger("Ringing"); side = EnumFacing.byIndex(t.getInteger("Side")); }
    }
}
