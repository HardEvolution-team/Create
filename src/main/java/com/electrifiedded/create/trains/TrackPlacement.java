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
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

/** Lays rails from one end to another: straight, in a bend, up a slope. */
public final class TrackPlacement {
    @Nullable public Curve curve;
    public boolean valid;
    public int long1, long2, tracks, paving;
    public boolean enoughTracks = true, enoughPaving = true;
    @Nullable public String message;
    public Vec3d end1, end2, normal1, normal2, axis1, axis2;
    public BlockPos pos1, pos2;

    private TrackPlacement no(String m) { message = m; return this; }
    private TrackPlacement jumble() { curve = null; return this; }

    /** @param wide the largest bend that fits instead of the smallest */
    public static TrackPlacement connect(World w, EntityPlayer p, BlockPos pos2, IBlockState s2, ItemStack stack, boolean girder, boolean wide) {
        TrackPlacement i = new TrackPlacement();
        NBTTagCompound from = stack.getSubCompound("Rail");
        RailShape r2 = s2.getValue(BlockTrack.SHAPE);
        Vec3d[] n = r2.nearest(p.getLookVec());
        i.pos2 = pos2;
        i.axis2 = n[0].scale(-n[1].x);
        i.normal2 = r2.normal;
        i.end2 = IRail.bendStart(pos2, i.axis2);
        BlockPos pos1 = i.pos1 = BlockPos.fromLong(from.getLong("Pos"));
        i.axis1 = RailMath.read(from.getTagList("Axis", 6));
        i.end1 = RailMath.read(from.getTagList("End", 6));
        i.normal1 = RailMath.read(from.getTagList("Normal", 6));
        int max = CreateConfig.trackLength;
        IBlockState s1 = w.getBlockState(pos1);
        if (pos1.equals(pos2)) return i.no("second_point");
        if (pos1.distanceSq(pos2) > max * max) return i.no("too_far").jumble();
        if (!BlockTrack.is(s1)) return i.no("original_missing");
        BlockTrack.Tile t = BlockTrack.at(w, pos2);
        if (t != null && t.tilt != null) return i.no("turn_start");
        if (i.axis1.dotProduct(i.end2.subtract(i.end1)) < 0) { i.axis1 = i.axis1.scale(-1); i.end1 = IRail.bendStart(pos1, i.axis1); }
        Vec3d a1 = i.axis1.normalize(), a2 = i.axis2.normalize();
        double[] m = RailMath.meet(i.end1, i.end2, a1, a2, EnumFacing.Axis.Y);
        boolean parallel = m == null, straight = false;
        if (parallel ? a1.dotProduct(a2) > 0 : m[0] < 0 || m[1] < 0) { i.axis2 = i.axis2.scale(-1); a2 = a2.scale(-1); i.end2 = IRail.bendStart(pos2, i.axis2); }
        double l1 = i.axis1.length(), l2 = i.axis2.length(), up = i.end2.y - i.end1.y, high = Math.abs(up);
        boolean slope = i.normal1.squareDistanceTo(i.normal2) > 1e-9;
        i.curve = i.bend(girder, a1, a2);
        double dist = 0;
        if (parallel) {
            double[] q = RailMath.meet(i.end1, i.end2, a1, a2.crossProduct(RailMath.UP), EnumFacing.Axis.Y);
            if (q != null) {
                double a = Math.abs(q[0]), b = Math.abs(q[1]);
                straight = RailMath.same(b, 0);
                if (!straight && q[0] < 0) return i.no("perpendicular").jumble();
                if (straight) { dist = Math.sqrt(pos1.distanceSq(pos2)); i.long1 = (int) Math.round((dist + 1) / l1); }
                else {
                    if (!RailMath.same(up, 0) || a1.y != 0) return i.no("ascending_s_curve");
                    double fit = b <= 1 ? 3 : b * 2;
                    if (a < fit) return i.no("too_sharp");
                    if (a > fit && !wide) { int c = (int) ((a - fit) / l1); i.long1 = c / 2 + c % 2; i.long2 = c / 2; }
                }
            }
        }
        if (slope) {
            if (!straight) return i.no("slope_turn");
            if (RailMath.same(i.normal1.dotProduct(i.normal2), 0)) return i.no("opposing_slopes");
            if ((i.axis1.y < 0 || i.axis2.y > 0) && up > 0) return i.no("leave_slope_ascending");
            if ((i.axis1.y > 0 || i.axis2.y < 0) && up < 0) return i.no("leave_slope_descending");
            straight = false;
            i.long1 = i.long2 = 0;
            m = RailMath.meet(i.end1, i.end2, a1, a2, RailMath.same(i.axis1.x, 0) ? EnumFacing.Axis.X : EnumFacing.Axis.Z);
            if (m == null) return i.no("too_sharp").jumble();
            double d1 = Math.abs(m[0] / l1), d2 = Math.abs(m[1] / l2);
            if (d1 > d2) i.long1 = (int) Math.round(d1 - d2);
            if (d2 > d1) i.long2 = (int) Math.round(d2 - d1);
            double size = Math.min(d1, d2);
            if (m[0] < 0 || m[1] < 0) return i.no("too_sharp").jumble();
            if (size < 2) return i.no("too_sharp");
            if (size > 2 && !wide) { i.long1 += size - 2; i.long2 += size - 2; }
        }
        if (straight && !RailMath.same(up, 0)) {
            int far = i.long1;
            if (i.axis1.y == 0 || !RailMath.same(high + 1, dist / l1)) {
                if (i.axis1.y != 0 && i.axis1.y == -i.axis2.y) return i.no("ascending_s_curve");
                i.long1 = 0;
                double min = Math.max(high < 4 ? high * 4 : high * 3, 6) / l1;
                if (far < min) return i.no("too_steep");
                if (far > min && !wide) { int c = (int) (far - min); i.long1 = c / 2 + c % 2; i.long2 = c / 2; }
                straight = false;
            }
        }
        if (!parallel) {
            double angle = Math.abs(Math.toDegrees(Math.atan2(a2.z, a2.x) - Math.atan2(a1.z, a1.x)));
            if (angle < 60 || angle > 300) return i.no("turn_90").jumble();
            m = RailMath.meet(i.end1, i.end2, a1, a2, EnumFacing.Axis.Y);
            double d1 = Math.abs(m[0]), d2 = Math.abs(m[1]), x1 = d1 > d2 ? (d1 - d2) / l1 : 0, x2 = d2 > d1 ? (d2 - d1) / l2 : 0, size = Math.min(d1, d2) - .1;
            boolean ninety = (angle + .25) % 90 < 1;
            if (m[0] < 0 || m[1] < 0) return i.no("too_sharp").jumble();
            double min = ninety ? 7 : 3.25, fit = min + (ninety ? Math.max(0, high - 3) * 2 : Math.max(0, high - 1.5) * 1.5);
            if (size < min) return i.no("too_sharp");
            if (size < fit) return i.no("too_steep");
            if (!wide) { x1 += (size - fit) / l1; x2 += (size - fit) / l2; }
            i.long1 = MathHelper.floor(x1 + 1e-4);
            i.long2 = MathHelper.floor(x2 + 1e-4);
        }
        i.curve = straight ? null : i.bend(girder, a1, a2);
        i.valid = true;
        i.lay(w, s1, s2, true);
        ItemStack off = p.getHeldItemOffhand().copy();
        boolean pave = off.getItem() instanceof ItemBlock && !(((ItemBlock) off.getItem()).getBlock() instanceof BlockTrack);
        if (pave) i.pave(w, off, true);
        if (!p.isCreative()) {
            int have = count(p, stack), stones = pave ? count(p, off) : 0;
            i.enoughTracks = have >= i.tracks;
            i.enoughPaving = stones >= i.paving;
            if (!i.enoughTracks || !i.enoughPaving) { i.valid = false; return i.jumble().no(i.enoughTracks ? "not_enough_pavement" : "not_enough_tracks"); }
            if (!w.isRemote) { take(p, stack, i.tracks); if (pave) take(p, off, i.paving); }
        }
        if (w.isRemote) return i;
        if (pave) i.pave(w, off, false);
        i.lay(w, s1, s2, false);
        return i;
    }
    private Curve bend(boolean girder, Vec3d a1, Vec3d a2) {
        Vec3d o1 = axis1.scale(long1), o2 = axis2.scale(long2);
        return new Curve(new BlockPos[]{RailMath.plus(pos1, o1), RailMath.plus(pos2, o2)}, new Vec3d[]{end1.add(o1), end2.add(o2)}, new Vec3d[]{a1, a2}, new Vec3d[]{normal1, normal2}, true, girder);
    }
    private static boolean like(ItemStack a, ItemStack b) { return a.getItem() == b.getItem() && a.getMetadata() == b.getMetadata(); }
    private static int count(EntityPlayer p, ItemStack s) { int n = 0; for (int i = 0; i < p.inventory.getSizeInventory(); i++) { ItemStack o = p.inventory.getStackInSlot(i); if (like(o, s)) n += o.getCount(); } return n; }
    /** the held one last */
    private static void take(EntityPlayer p, ItemStack what, int n) {
        ItemStack s = what.copy();
        for (int k = 0; k < 2; k++) for (int i = 0; i < p.inventory.getSizeInventory() && n > 0; i++) {
            if ((i == p.inventory.currentItem) != (k == 1)) continue;
            ItemStack o = p.inventory.getStackInSlot(i);
            if (!like(o, s)) continue;
            int q = Math.min(n, o.getCount());
            n -= q;
            BlockTrack.ItemTrack.forget(o);
            o.shrink(q);
            if (o.isEmpty()) p.inventory.setInventorySlotContents(i, ItemStack.EMPTY);
        }
    }
    private static boolean free(World w, BlockPos p) { IBlockState s = w.getBlockState(p); return s.getBlock().isReplaceable(w, p) || s.getBlock() instanceof net.minecraft.block.BlockBush; }

    private void lay(World w, IBlockState s1, IBlockState s2, boolean only) {
        tracks = 0;
        for (int k = 0; k < 2; k++) {
            RailShape r = (k == 0 ? s1 : s2).getValue(BlockTrack.SHAPE);
            if (r.portal()) r = r == RailShape.TE || r == RailShape.TW ? RailShape.XO : RailShape.ZO;
            for (int i = 0, n = (k == 0 ? long1 : long2) + (curve != null ? 1 : 0); i < n; i++) {
                BlockPos p = RailMath.plus(k == 0 ? pos1 : pos2, (k == 0 ? axis1 : axis2).scale(i));
                boolean free = free(w, p);
                if (free) tracks++;
                if (only) continue;
                IBlockState there = w.getBlockState(p);
                if (BlockTrack.is(there)) { RailShape x = there.getValue(BlockTrack.SHAPE).with(r); if (x != null) BlockTrack.change(w, p, BlockTrack.of(x, there.getBlock() == BlockTrack.TURN)); }
                else if (free) w.setBlockState(p, BlockTrack.of(r, false), 3);
            }
        }
        if (curve == null) return;
        BlockPos a = curve.ends[0], b = curve.ends[1];
        BlockTrack.Tile t = BlockTrack.at(w, a);
        if (t == null || !t.curves.containsKey(b)) tracks += curve.cost();
        if (only) return;
        for (int k = 0; k < 2; k++) { IBlockState s = w.getBlockState(curve.ends[k]); if (!BlockTrack.is(s)) w.setBlockState(curve.ends[k], BlockTrack.of((k == 0 ? s1 : s2).getValue(BlockTrack.SHAPE), true), 3); else if (s.getBlock() == BlockTrack.PLAIN) w.setBlockState(curve.ends[k], BlockTrack.of(s.getValue(BlockTrack.SHAPE), true), 3); }
        t = BlockTrack.at(w, a);
        BlockTrack.Tile u = BlockTrack.at(w, b);
        if (t == null || u == null) return;
        t.add(curve);
        u.add(curve.other());
        t.tilt();
        u.tilt();
    }

    // ---- what lies below ----

    @SuppressWarnings("deprecation")
    private void pave(World w, ItemStack s, boolean only) {
        paving = 0;
        Block b = ((ItemBlock) s.getItem()).getBlock();
        IBlockState k = b.getStateFromMeta(s.getItem().getMetadata(s.getMetadata()));
        if (b.hasTileEntity(k) || k.getCollisionBoundingBox(w, pos1) == Block.NULL_AABB) return;
        boolean wall = b instanceof net.minecraft.block.BlockWall || b == AllContent.GIRDER, slab = b instanceof net.minecraft.block.BlockSlab;
        IBlockState full = slab ? twice(k) : k;
        Set<BlockPos> seen = new HashSet<>();
        for (int i = 0; i < 2; i++) {
            Vec3d axis = i == 0 ? axis1 : axis2, side = axis.crossProduct(RailMath.UP), ns = side.normalize().scale(.45), nd = axis.normalize().scale(.45), start = new Vec3d((i == 0 ? pos1 : pos2).down()).add(.5, .5, .5);
            IBlockState f = b == AllContent.GIRDER && (axis.x == 0 || axis.z == 0) ? k.withProperty(ModernProps.AXIS, axis.x == 0 ? EnumFacing.Axis.Z : EnumFacing.Axis.X) : full;
            Set<BlockPos> on = new LinkedHashSet<>();
            for (int j = 0, n = (i == 0 ? long1 : long2) + (curve != null ? 1 : 0); j < n; j++) {
                Vec3d m = start.add(axis.scale(j));
                on.add(new BlockPos(m.add(side)));
                on.add(new BlockPos(m.subtract(side)));
                if (wall) continue;
                on.add(new BlockPos(m));
                for (int x = -1; x < 2; x += 2) { if (j < n - 1) on.add(new BlockPos(m.add(ns.scale(x)).add(nd))); if (j > 0) on.add(new BlockPos(m.add(ns.scale(x)).subtract(nd))); }
            }
            for (BlockPos p : on) if (seen.add(p) && put(w, p, f, only)) paving += slab ? 2 : 1;
        }
        if (curve == null) return;
        if (wall) { if (b == AllContent.GIRDER) paving += curve.cost() * 2; return; }
        for (Map.Entry<BlockPos, Double> e : bed(curve).entrySet()) {
            double y = e.getValue();
            int fl = MathHelper.floor(y);
            boolean half = slab && y - fl >= .5;
            BlockPos p = new BlockPos(e.getKey().getX(), fl + (half ? 1 : 0), e.getKey().getZ());
            if (seen.add(p) && put(w, p, half ? k.withProperty(net.minecraft.block.BlockSlab.HALF, net.minecraft.block.BlockSlab.EnumBlockHalf.BOTTOM) : full, only)) paving += slab && !half ? 2 : 1;
            if (half && seen.add(p.down()) && put(w, p.down(), k.withProperty(net.minecraft.block.BlockSlab.HALF, net.minecraft.block.BlockSlab.EnumBlockHalf.TOP), only)) paving++;
        }
    }
    /** columns below a bend and the height of what carries it */
    public static Map<BlockPos, Double> bed(Curve c) {
        Map<BlockPos, Double> r = new LinkedHashMap<>();
        for (int i = 0; i < c.segments(); i++) {
            double t = (c.t(i) + c.t(i + 1)) / 2;
            Vec3d side = c.side(t), low = c.at(t).add(0, 3 / 16., 0).subtract(c.normal(t).scale(1.125));
            for (double x : new double[]{.97, -.97, 0}) { Vec3d v = low.add(side.scale(x)); r.merge(new BlockPos(MathHelper.floor(v.x), 0, MathHelper.floor(v.z)), v.y, Math::min); }
        }
        return r;
    }
    private static boolean put(World w, BlockPos p, IBlockState s, boolean only) {
        if (w.getBlockState(p).getBlock() == s.getBlock() || !w.getBlockState(p).getBlock().isReplaceable(w, p)) return false;
        if (!only) w.setBlockState(p, s, 3);
        return true;
    }
    /** the double slab of a slab */
    @SuppressWarnings("deprecation")
    public static IBlockState twice(IBlockState s) {
        net.minecraft.block.BlockSlab a = (net.minecraft.block.BlockSlab) s.getBlock();
        for (Block b : Block.REGISTRY) if (b instanceof net.minecraft.block.BlockSlab && ((net.minecraft.block.BlockSlab) b).isDouble() && (b.getClass().getSuperclass() == a.getClass().getSuperclass() || b.getClass() == a.getClass()) && b.getRegistryName().getPath().replace("double_", "").replace("_double", "").equals(a.getRegistryName().getPath())) return b.getStateFromMeta(a.getMetaFromState(s) & 7);
        return s;
    }
}
