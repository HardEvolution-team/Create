/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.create.*;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.*;

/** Moves blocks in a row (linear) or all around it (radial) on its sticky sides. */
public class BlockChassis extends ModernBlock {
    public static final PropertyBool TOP = PropertyBool.create("sticky_top"), BOTTOM = PropertyBool.create("sticky_bottom"),
            NORTH = PropertyBool.create("sticky_north"), SOUTH = PropertyBool.create("sticky_south"), EAST = PropertyBool.create("sticky_east"), WEST = PropertyBool.create("sticky_west");
    private final boolean radial;

    /** linear: 3 x 4 states; radial: the sides are kept in the tile, 48 are too many */
    public BlockChassis(ModernSpec s, boolean radial) {
        super(s, radial ? new IProperty<?>[]{ModernProps.AXIS, NORTH, SOUTH, EAST, WEST} : new IProperty<?>[]{ModernProps.AXIS, TOP, BOTTOM});
        this.radial = radial;
        if (radial) derived(NORTH, SOUTH, EAST, WEST);
    }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override
    public IBlockState getActualState(IBlockState s, net.minecraft.world.IBlockAccess w, BlockPos pos) {
        TileEntity t = radial ? w.getTileEntity(pos) : null;
        if (!(t instanceof Tile)) return s;
        int m = ((Tile) t).sides;
        return s.withProperty(NORTH, (m & 1) != 0).withProperty(SOUTH, (m & 2) != 0).withProperty(EAST, (m & 4) != 0).withProperty(WEST, (m & 8) != 0);
    }

    /** which of the names of a round chassis a side has */
    private static int bit(Axis a, EnumFacing f) {
        switch (a) {
            case X: return f == EnumFacing.NORTH ? 1 : f == EnumFacing.SOUTH ? 2 : f == EnumFacing.UP ? 4 : f == EnumFacing.DOWN ? 8 : 0;
            case Y: return f == EnumFacing.NORTH ? 1 : f == EnumFacing.SOUTH ? 2 : f == EnumFacing.EAST ? 4 : f == EnumFacing.WEST ? 8 : 0;
            default: return f == EnumFacing.UP ? 1 : f == EnumFacing.DOWN ? 2 : f == EnumFacing.EAST ? 4 : f == EnumFacing.WEST ? 8 : 0;
        }
    }
    private static boolean sticky(World w, BlockPos p, IBlockState s, EnumFacing f) {
        Axis a = s.getValue(ModernProps.AXIS);
        if (!((BlockChassis) s.getBlock()).radial) return f.getAxis() == a && s.getValue(f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? TOP : BOTTOM);
        TileEntity t = w.getTileEntity(p);
        return t instanceof Tile && (((Tile) t).sides & bit(a, f)) != 0;
    }
    private boolean glueable(IBlockState s, EnumFacing f) { return f.getAxis() == s.getValue(ModernProps.AXIS) != radial; }
    private void stick(World w, BlockPos p, IBlockState s, EnumFacing f, boolean on) {
        if (!radial) { w.setBlockState(p, s.withProperty(f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? TOP : BOTTOM, on)); return; }
        TileEntity t = w.getTileEntity(p);
        if (!(t instanceof Tile)) return;
        int b = bit(s.getValue(ModernProps.AXIS), f);
        ((Tile) t).sides = on ? ((Tile) t).sides | b : ((Tile) t).sides & ~b;
        ((Tile) t).sync();
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack i = p.getHeldItem(hand);
        if (!p.capabilities.allowEdit || !glueable(s, f)) return false;
        boolean slime = i.getItem() == Items.SLIME_BALL || i.getItem() == AllContent.SUPER_GLUE, on = sticky(w, pos, s, f);
        // an empty hand takes the slime off while sneaking
        if (!(slime && !on) && !(i.isEmpty() && p.isSneaking() && on)) return false;
        if (w.isRemote) return true;
        w.playSound(null, pos, SoundEvents.BLOCK_SLIME_PLACE, SoundCategory.BLOCKS, .5f, 1);
        // with glue: the whole group
        if (slime && p.isSneaking()) {
            TileEntity t = w.getTileEntity(pos);
            if (t instanceof Tile) for (Tile c : ((Tile) t).group()) stick(w, c.getPos(), w.getBlockState(c.getPos()), f, true);
        } else stick(w, pos, s, f, slime);
        return true;
    }

    private static boolean sameKind(IBlockState a, IBlockState b) { return a.getBlock() == b.getBlock() && a.getValue(ModernProps.AXIS) == b.getValue(ModernProps.AXIS); }

    /** the others of its group and what they hold; see {@link MoveRules#drag} */
    static void drag(Contraption c, World w, BlockPos p, IBlockState s, @Nullable EnumFacing forced, Contraption.Search q) throws AssemblyException {
        TileEntity t = w.getTileEntity(p);
        if (!(t instanceof Tile)) return;
        for (BlockPos n : ((Tile) t).neighbours()) q.add(n);
        for (BlockPos n : ((Tile) t).held(forced)) q.add(n);
    }

    public static class Tile extends TileModern implements IValueBox {
        int sides;
        private int range = CreateConfig.chassisRange / 2;

        private IBlockState state() { return world.getBlockState(pos); }
        List<BlockPos> neighbours() {
            List<BlockPos> l = new ArrayList<>();
            IBlockState s = state();
            if (!(s.getBlock() instanceof BlockChassis)) return l;
            for (EnumFacing f : EnumFacing.VALUES) {
                if (((BlockChassis) s.getBlock()).radial && f.getAxis() != s.getValue(ModernProps.AXIS)) continue;
                BlockPos n = pos.offset(f);
                if (world.isBlockLoaded(n) && sameKind(s, world.getBlockState(n))) l.add(n);
            }
            return l;
        }
        List<Tile> group() {
            List<Tile> l = new ArrayList<>();
            Set<BlockPos> seen = new HashSet<>(Collections.singleton(pos));
            Deque<BlockPos> q = new ArrayDeque<>(seen);
            while (!q.isEmpty() && l.size() < Contraption.maxBlocks) {
                TileEntity t = world.getTileEntity(q.poll());
                if (!(t instanceof Tile)) continue;
                l.add((Tile) t);
                for (BlockPos n : ((Tile) t).neighbours()) if (seen.add(n)) q.add(n);
            }
            return l;
        }
        private boolean solid(BlockPos p, IBlockState s) { return world.isBlockLoaded(p) && MoveRules.isNeeded(s, world, p) && !MoveRules.isBrittle(s); }

        List<BlockPos> held(@Nullable EnumFacing forced) {
            List<BlockPos> l = new ArrayList<>();
            IBlockState s = state();
            if (!(s.getBlock() instanceof BlockChassis)) return l;
            Axis a = s.getValue(ModernProps.AXIS);
            boolean radial = ((BlockChassis) s.getBlock()).radial;
            for (EnumFacing f : EnumFacing.VALUES) {
                if (f.getAxis() == a == radial || !sticky(world, pos, s, f) && (radial || forced != f)) continue;
                if (radial) { around(a, f, l); continue; }
                for (int i = 1; i <= range; i++) {
                    BlockPos p = pos.offset(f, i);
                    IBlockState o = world.getBlockState(p);
                    if (!solid(p, o)) break;
                    l.add(p);
                    if (MoveRules.isLoose(o, f)) break;
                }
            }
            return l;
        }
        private void around(Axis a, EnumFacing first, List<BlockPos> l) {
            Set<BlockPos> seen = new HashSet<>();
            Deque<BlockPos> q = new ArrayDeque<>();
            q.add(pos.offset(first));
            while (!q.isEmpty()) {
                BlockPos p = q.poll();
                if (p.distanceSq(pos) >= (range + .5) * (range + .5)) continue;
                IBlockState o = world.getBlockState(p);
                if (!solid(p, o) || !seen.add(p)) continue;
                if (!p.equals(pos)) l.add(p);
                for (EnumFacing f : EnumFacing.VALUES) if (f.getAxis() != a && !(p.equals(pos) && f != first) && !MoveRules.isLoose(o, f)) q.add(p.offset(f));
            }
        }

        // ---- range ----

        private boolean radial() { return state().getBlock() instanceof BlockChassis && ((BlockChassis) state().getBlock()).radial; }
        @Override public String valueTitle() { return radial() ? "create.contraptions.chassis.radius" : "create.contraptions.chassis.range"; }
        @Override public int valueColumns() { return CreateConfig.chassisRange - 1; }
        @Override public int valueMilestone() { return 1; }
        @SuppressWarnings("deprecation") @Override public String[] valueRows() { return new String[]{net.minecraft.util.text.translation.I18n.translateToLocal("create.contraptions.chassis.distance")}; }
        @Override public int valueRow() { return 0; }
        @Override public int valueColumn() { return range - 1; }
        @Override public void applyValue(int row, int column) { for (Tile t : group()) { t.range = MathHelper.clamp(column + 1, 1, CreateConfig.chassisRange); t.sync(); } }
        @Override public String valueText(int row, int column) { return String.valueOf(column + 1); }
        @Override public String valueShort() { return String.valueOf(range); }
        @Nullable @Override public Vec3d valueSpot(EnumFacing side) {
            IBlockState s = state();
            return s.getBlock() instanceof BlockChassis && !((BlockChassis) s.getBlock()).glueable(s, side) ? ValueBoxes.onSide(side, 8, 8, 15.5) : null;
        }

        @Override protected Object look() { return sides; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("ScrollValue", range); t.setInteger("Sticky", sides); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); if (t.hasKey("ScrollValue")) range = MathHelper.clamp(t.getInteger("ScrollValue"), 1, CreateConfig.chassisRange); sides = t.getInteger("Sticky"); }
    }
}
