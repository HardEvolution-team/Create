/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.world.BlockCutter;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** On a contraption it flattens the way two blocks below it: digs it free and paves it, or fills up what lies deeper. */
public class BlockRoller extends ModernBlock {
    public BlockRoller(ModernSpec s) { super(s, ModernProps.FACING4); placement(Placement.HORIZONTAL_OPPOSITE); }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Nullable private static Tile at(World w, BlockPos p) { TileEntity t = w.isBlockLoaded(p) ? w.getTileEntity(p) : null; return t instanceof Tile ? (Tile) t : null; }
    @Override public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) { super.onBlockPlacedBy(w, p, s, e, i); Tile t = at(w, p); if (!w.isRemote && t != null) t.learn(); }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (!w.isRemote && t != null) t.filter.drop(); super.breakBlock(w, p, s); }

    /** what an item paves with; null = nothing */
    @Nullable
    static IBlockState paving(ItemStack s) {
        if (s.isEmpty() || !(s.getItem() instanceof ItemBlock)) return null;
        Block b = ((ItemBlock) s.getItem()).getBlock();
        IBlockState t = b.getStateFromMeta(s.getItem().getMetadata(s.getMetadata()));
        return b == Blocks.AIR || b.hasTileEntity(t) || b instanceof BlockStairs || !t.isFullCube() && !t.isFullBlock() ? null : t;
    }

    public static class Tile extends TileModern implements IValueHost {
        /** client, on a contraption: degrees per tick */
        public float speed;
        final FilterSlot filter = new FilterSlot(this, f -> spot(f, 3), this::share).titled("contraptions.mechanical_roller.pave_material");
        final ChoiceBox mode = new ChoiceBox("create.contraptions.roller_mode", "create.contraptions.roller_mode.", new String[]{"tunnel_pave", "straight_fill", "wide_fill"}, 96, f -> spot(f, -3), v -> share());

        private EnumFacing facing() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockRoller ? s.getValue(ModernProps.FACING4) : EnumFacing.NORTH; }
        @Nullable
        private Vec3d spot(EnumFacing side, double off) {
            if (side != EnumFacing.UP) return null;
            // made for north
            double r = Math.toRadians(-facing().getHorizontalAngle() + 180), x = off / 16, z = 3 / 16d;
            return new Vec3d(.5 + x * Math.cos(r) + z * Math.sin(r), 15.5 / 16, .5 + z * Math.cos(r) - x * Math.sin(r));
        }
        @Nullable @Override public IValueBox valueOn(EnumFacing side) { return filter; }
        @Override public IValueBox[] valuesOn(EnumFacing side) { return side == EnumFacing.UP ? new IValueBox[]{filter, mode} : NO_VALUES; }

        private void take(Tile t) { NBTTagCompound n = t.filter.write(); filter.read(n); mode.set(t.mode.value()); sync(); }
        /** a row of rollers works alike; they give their item to nobody, so it counts for all of them */
        private void share() {
            sync();
            if (world.isRemote) return;
            EnumFacing f = facing().rotateY();
            for (int way : new int[]{1, -1}) for (int i = 1; i < 100; i++) {
                BlockPos p = pos.offset(f, way * i);
                Tile t = world.isBlockLoaded(p) && world.getBlockState(p) == world.getBlockState(pos) ? at(world, p) : null;
                if (t == null) break;
                t.take(this);
            }
        }
        private void learn() {
            EnumFacing f = facing().rotateY();
            for (int way : new int[]{1, -1}) {
                Tile t = world.getBlockState(pos.offset(f, way)) == world.getBlockState(pos) ? at(world, pos.offset(f, way)) : null;
                if (t != null) { take(t); return; }
            }
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.merge(filter.write()); t.setInteger("ScrollValue", mode.value()); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); filter.read(t); mode.set(t.getInteger("ScrollValue")); }
        @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(1); }
    }

    static final class Moving extends Actors.Breaker {
        static final DamageSource ROLLER = new DamageSource("create.mechanical_roller");
        Moving() { super(ModernProps.FACING4, .45, ROLLER); }

        @Override public boolean active(MovingContext c) {
            if (!super.active(c) || c.contraption instanceof TilePulley.Moved) return false;
            Vec3d v = c.relativeMotion;
            return v.length() > 0 && v.normalize().dotProduct(new Vec3d(c.state().getValue(facing).getDirectionVec())) > .125;
        }
        @Override public Vec3d reach(MovingContext c) { return super.reach(c).subtract(0, 2, 0); }
        @Override boolean can(World w, BlockPos p, IBlockState s) {
            for (EnumFacing f : EnumFacing.VALUES) { Block b = w.getBlockState(p.offset(f)).getBlock(); if (b == Blocks.PORTAL || b == Blocks.END_PORTAL) return false; }
            return !(s.getBlock() instanceof net.minecraft.block.BlockRailBase) && !(s.getBlock() instanceof com.electrifiedded.create.trains.BlockTrack) && BlockCutter.breakable(s, s.getBlockHardness(w, p)) && s.getCollisionBoundingBox(w, p) != Block.NULL_AABB;
        }
        @Override float pace(MovingContext c) { return MathHelper.clamp(super.pace(c) * 1.5f, 1 / 128f, 16); }
        /** the rubble is worth little */
        @Override void remove(MovingContext c, BlockPos p) {
            boolean lost = c.world.getBlockState(p).getBlock().getHarvestLevel(c.world.getBlockState(p)) > 0;
            BlockCutter.destroy(c.world, p, 1, i -> { if (!lost && c.world.rand.nextBoolean()) MovingPart.collect(c, i); });
        }

        private static ItemStack material(MovingContext c) { return c.nbt().hasKey("Filter") ? new ItemStack(c.nbt().getCompoundTag("Filter")) : ItemStack.EMPTY; }
        private static ItemStack take(MovingContext c, boolean simulate) { ItemStack m = material(c); return c.contraption.storage.take(s -> ItemStack.areItemsEqual(s, m), 1, simulate); }

        /** where to pave, and whether a slab goes on top: one block, or along the rails below a train */
        private static Map<BlockPos, Boolean> way(MovingContext c, BlockPos p) {
            Map<BlockPos, Float> l = c.contraption.entity instanceof com.electrifiedded.create.trains.EntityCarriage ? ((com.electrifiedded.create.trains.EntityCarriage) c.contraption.entity).belowRails(c.local(), c.state().getValue(ModernProps.FACING4)) : null;
            if (l == null) return Collections.singletonMap(p, false);
            Map<BlockPos, Boolean> r = new LinkedHashMap<>();
            for (Map.Entry<BlockPos, Float> e : l.entrySet()) { int y = MathHelper.floor(e.getValue()); r.put(new BlockPos(e.getKey().getX(), y, e.getKey().getZ()), e.getValue() - y > .45); }
            return r;
        }
        @Nullable private static IBlockState slab(MovingContext c) { return com.electrifiedded.archaiclib.modern.world.SlabFinder.of(material(c)); }

        /** the two blocks above the way, and the way itself if there is something to pave it with */
        private List<BlockPos> rubble(MovingContext c, BlockPos p) {
            List<BlockPos> l = new ArrayList<>();
            if (c.nbt().getInteger("ScrollValue") != 0) return l;
            IBlockState pave = paving(material(c)), half = slab(c);
            int from = pave != null && !take(c, true).isEmpty() ? 0 : 1;
            for (Map.Entry<BlockPos, Boolean> e : way(c, p).entrySet()) {
                BlockPos q = e.getKey();
                for (int i = from; i <= (e.getValue() ? 3 : 2); i++) {
                    IBlockState s = c.world.getBlockState(q.up(i));
                    if (i == 0 && s.getBlock() == pave.getBlock() || i == 1 && half != null && s.getBlock() == half.getBlock()) continue;
                    if (can(c.world, q.up(i), s)) l.add(q.up(i));
                }
            }
            return l;
        }

        @Override
        public void visit(MovingContext c, BlockPos p) {
            if (!c.world.getBlockState(p).isNormalCube()) hurt(c, p);
            if (c.world.isRemote) return;
            BlockPos hardest = null;
            float most = -1;
            for (BlockPos q : rubble(c, p)) { float h = c.world.getBlockState(q).getBlockHardness(c.world, q); if (h >= most) { most = h; hardest = q; } }
            if (hardest == null) { pave(c, p); return; }
            c.data.setLong("ReferencePos", p.toLong());
            c.data.setLong("BreakingPos", hardest.toLong());
            c.stall = true;
        }
        @Override
        void broken(MovingContext c, BlockPos p, IBlockState s) {
            if (!c.data.hasKey("ReferencePos")) return;
            BlockPos r = BlockPos.fromLong(c.data.getLong("ReferencePos"));
            c.data.removeTag("ReferencePos");
            for (BlockPos q : rubble(c, r)) if (!q.equals(p)) remove(c, q);
            pave(c, r);
        }

        private void pave(MovingContext c, BlockPos p) {
            IBlockState with = paving(material(c));
            int mode = c.nbt().getInteger("ScrollValue");
            if (with == null) return;
            Map<BlockPos, Boolean> way = way(c, p);
            IBlockState half = slab(c);
            for (int down = 0; down <= CreateConfig.rollerDepth; down++) {
                int r = mode == 2 ? (down + 1) / 2 : 0;
                boolean placed = false, blocked = true;
                Map<BlockPos, Boolean> done = new LinkedHashMap<>();
                for (Map.Entry<BlockPos, Boolean> e : way.entrySet()) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++)
                    if (Math.abs(x) + Math.abs(z) <= r) done.merge(e.getKey().add(x, -down, z), e.getValue(), Boolean::logicalOr);
                for (Map.Entry<BlockPos, Boolean> e : done.entrySet()) {
                    if (down == 0 && e.getValue() && half != null) fill(c, e.getKey().up(), half);
                    int n = fill(c, e.getKey(), with);
                    blocked &= n == 0;
                    placed |= n == 2;
                }
                if (placed && !(with.getBlock() instanceof BlockFalling)) {
                    // the next layer after a moment
                    c.data.setInteger("Falling", 2);
                    c.data.setLong("LastPos", p.toLong());
                    c.stall = true;
                    return;
                }
                if (blocked && down > 0 || mode == 0) return;
            }
        }
        /** 0 = something else is there, 1 = it is already there, 2 = placed */
        private static int fill(MovingContext c, BlockPos p, IBlockState with) {
            if (!c.world.isBlockLoaded(p) || c.world.isOutsideBuildHeight(p)) return 0;
            IBlockState s = c.world.getBlockState(p);
            if (s.getBlock() == with.getBlock()) return 1;
            if (!s.getBlock().isLeaves(s, c.world, p) && !s.getBlock().isReplaceable(c.world, p) && (s.getCollisionBoundingBox(c.world, p) != Block.NULL_AABB || s.getBlock() == Blocks.PORTAL || s.getBlock() == Blocks.END_PORTAL)) return 0;
            if (take(c, false).isEmpty()) return 0;
            c.world.setBlockState(p, with, 3);
            return 2;
        }
        @Override public void show(MovingContext c, TileEntity t, float partial) { if (t instanceof Tile) ((Tile) t).speed = c.contraption.stalled ? 0 : c.shownRpm() * .3f * (c.movesAgainst(c.state().getValue(facing)) ? -1 : 1); }
    }
}
