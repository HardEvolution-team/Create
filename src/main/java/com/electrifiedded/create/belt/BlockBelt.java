/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.belt;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.logistics.*;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.fluids.*;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.oredict.DyeUtils;

import javax.annotation.Nullable;
import java.util.*;

/** One block of a belt. Direction and part are saved in the block, slope and casing in the tile: together they are more than 16 states. */
public class BlockBelt extends BlockKinetic {
    public enum Slope implements IStringSerializable {
        HORIZONTAL, UPWARD, DOWNWARD, VERTICAL, SIDEWAYS;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
        public boolean diagonal() { return this == UPWARD || this == DOWNWARD; }
        /** carries items and mobs */
        public boolean carries() { return this != VERTICAL && this != SIDEWAYS; }
        /** blocks up for each block forward */
        public int climb() { return this == UPWARD ? 1 : this == DOWNWARD ? -1 : 0; }
        Slope flip() { return this == UPWARD ? DOWNWARD : this == DOWNWARD ? UPWARD : this; }
    }
    public enum Part implements IStringSerializable {
        START, MIDDLE, END, PULLEY;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
        public boolean pulley() { return this != MIDDLE; }
    }
    /** the original has true and false here and the kind of casing in the tile */
    public enum Casing implements IStringSerializable {
        NONE("false"), BRASS("true"), ANDESITE("andesite");
        private final String id;
        Casing(String id) { this.id = id; }
        @Override public String getName() { return id; }
    }

    public static final PropertyDirection FACING = ModernProps.FACING4;
    public static final PropertyEnum<Slope> SLOPE = PropertyEnum.create("slope", Slope.class);
    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);
    public static final PropertyEnum<Casing> CASING = PropertyEnum.create("casing", Casing.class);
    public static final PropertyBool COVERED = PropertyBool.create("covered");

    /** a whole belt is being taken down or rebuilt: its blocks do not react one by one */
    static boolean busy;

    public BlockBelt(ModernSpec s) {
        super(s, TileBelt::new, FACING, PART, SLOPE, CASING, COVERED);
        derived(SLOPE, CASING, COVERED);
    }

    @Nullable
    public static TileBelt at(IBlockAccess w, BlockPos p) {
        if (w instanceof World && !((World) w).isBlockLoaded(p)) return null;
        TileEntity t = w.getTileEntity(p);
        return t instanceof TileBelt ? (TileBelt) t : null;
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        TileEntity t = w.getTileEntity(pos);
        return t instanceof TileBelt ? ((TileBelt) t).fill(s) : s;
    }

    // ---- rotation ----

    @Override public Axis rotorAxis(IBlockState s) { return s.getValue(SLOPE) == Slope.SIDEWAYS ? Axis.Y : s.getValue(FACING).rotateY().getAxis(); }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return s.getValue(PART).pulley() && side.getAxis() == rotorAxis(getActualState(s, w, pos)); }
    @Override public boolean sameRotation(IBlockState a, IBlockState b) { return a.getBlock() == b.getBlock() && a.getValue(FACING) == b.getValue(FACING) && a.getValue(PART) == b.getValue(PART); }

    // ---- the line ----

    /** the block before or after this one; null at the end. {@code s} with its slope */
    @Nullable
    static BlockPos next(IBlockState s, BlockPos pos, boolean forward) {
        if (s.getValue(PART) == (forward ? Part.END : Part.START)) return null;
        BlockPos v = vector(s);
        return forward ? pos.add(v) : pos.subtract(v);
    }

    /** from block to block along the belt */
    static BlockPos vector(IBlockState s) {
        EnumFacing f = s.getValue(FACING);
        Slope slope = s.getValue(SLOPE);
        if (slope == Slope.VERTICAL) return new BlockPos(0, f.getAxisDirection().getOffset(), 0);
        return new BlockPos(f.getXOffset(), slope.climb(), f.getZOffset());
    }

    /** from the start; null if a part of it is not loaded */
    @Nullable
    public static List<BlockPos> chain(World w, BlockPos start) {
        List<BlockPos> l = new ArrayList<>();
        for (BlockPos p = start; p != null && l.size() < 1000; ) {
            if (!w.isBlockLoaded(p)) return null;
            IBlockState s = w.getBlockState(p);
            if (!(s.getBlock() instanceof BlockBelt)) break;
            l.add(p);
            p = next(s.getActualState(w, p), p, true);
        }
        return l;
    }

    // ---- shape ----

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) { return ModernShapes.union(BeltShapes.outline(s.getActualState(w, pos))); }
    @Nullable @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) { return ModernShapes.union(BeltShapes.solid(s.getActualState(w, pos))); }

    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB m, List<AxisAlignedBB> l, @Nullable Entity e, boolean actual) {
        for (AxisAlignedBB b : BeltShapes.solid(s.getActualState(w, pos))) addCollisionBoxToList(pos, m, l, b);
    }

    @Nullable @Override public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos pos, Vec3d a, Vec3d b) { return ModernShapes.trace(pos, a, b, BeltShapes.outline(s.getActualState(w, pos))); }

    // ---- what lies and stands on it ----

    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        BlockPos p = new BlockPos(e);
        if (!(w.getBlockState(p).getBlock() instanceof BlockBelt)) p = p.down();
        IBlockState s = w.getBlockState(p);
        if (s.getBlock() instanceof BlockBelt) onEntityCollision(w, p, s, e);
    }

    @Override
    public void onEntityCollision(World w, BlockPos pos, IBlockState s, Entity e) {
        TileBelt t = at(w, pos);
        if (t == null || e.isDead || !t.slope.carries()) return;
        if (e instanceof EntityItem) {
            if (w.isRemote || e.motionY > 0) return;
            ItemStack in = ((EntityItem) e).getItem(), rest = t.items.insertItem(0, in.copy(), false);
            if (rest.isEmpty()) e.setDead();
            else if (rest.getCount() < in.getCount()) ((EntityItem) e).setItem(rest);
            return;
        }
        TileBelt c = t.controllerTile();
        if (c != null) c.stoodOn(e, pos);
    }

    // ---- players ----

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        TileBelt t = at(w, pos);
        if (t == null || p.isSneaking() || !p.capabilities.allowEdit) return false;
        ItemStack held = p.getHeldItem(hand);
        if (held.isEmpty()) {
            TileBelt c = hand == EnumHand.MAIN_HAND ? t.controllerTile() : null;
            if (c == null) return false;
            if (w.isRemote) return true;
            List<ItemStack> l = c.line().takeNear(t.index + .5f, .55f);
            for (ItemStack i : l) ItemHandlerHelper.giveItemToPlayer(p, i);
            if (!l.isEmpty()) w.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .2f, 1 + w.rand.nextFloat());
            return true;
        }
        if (held.getItem() == AllContent.BELT_CONNECTOR) return BeltSlicer.connect(w, pos, t, p, new Vec3d(hx - .5, hy - .5, hz - .5));
        FluidStack fluid = FluidUtil.getFluidContained(held);
        boolean water = fluid != null && fluid.getFluid() == FluidRegistry.WATER;
        EnumDyeColor dye = water ? null : DyeUtils.colorFromStack(held).orElse(null);
        if (water || dye != null) return t.paint(dye);
        Block b = Block.getBlockFromItem(held.getItem());
        if (b == AllContent.SHAFT) {
            if (s.getValue(PART) != Part.MIDDLE) return false;
            if (w.isRemote) return true;
            if (!p.isCreative()) held.shrink(1);
            TileKinetic.switchState(w, pos, s.withProperty(PART, Part.PULLEY));
            return true;
        }
        Casing c = b == AllContent.ANDESITE_CASING ? Casing.ANDESITE : b == AllContent.BRASS_CASING ? Casing.BRASS : Casing.NONE;
        if (c == Casing.NONE) return false;
        if (!w.isRemote) t.encase(c);
        w.playSound(p, pos, SoundType.WOOD.getPlaceSound(), SoundCategory.BLOCKS, 1, .8f);
        return true;
    }

    @Override
    public boolean wrenchedAt(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side, Vec3d hit) {
        TileBelt t = at(w, pos);
        if (t == null) return false;
        if (t.casing != Casing.NONE && side != EnumFacing.UP) { t.encase(Casing.NONE); return true; }
        if (s.getValue(PART) == Part.PULLEY && side.getAxis() != Axis.Y) {
            TileKinetic.switchState(w, pos, s.withProperty(PART, Part.MIDDLE));
            if (!p.isCreative()) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(AllContent.SHAFT));
            return true;
        }
        return BeltSlicer.cut(w, pos, t, p, hit);
    }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return false; }

    // ---- neighbours, breaking ----

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (from.getY() == pos.getY()) lookTunnel(w, pos);
        TileBelt t = w.isRemote || !from.equals(pos.up()) ? null : at(w, pos);
        if (t != null) t.lookAbove();
    }

    static void lookTunnel(World w, BlockPos belt) {
        Block b = w.getBlockState(belt.up()).getBlock();
        if (b instanceof BlockTunnel) ((BlockTunnel) b).look(w, belt.up());
    }

    /** a block that the casing closes up to */
    static boolean covers(World w, BlockPos pos) {
        IBlockState s = w.getBlockState(pos);
        EnumFacing funnel = BlockFunnelBase.facingOf(s);
        if (funnel != null && funnel != EnumFacing.UP || s.getBlock() instanceof BlockTunnel) return false;
        AxisAlignedBB b = w.getBlockState(pos).getCollisionBoundingBox(w, pos);
        return b != null && b.maxX - b.minX >= .5 && b.maxZ - b.minZ >= .5 && b.minY <= 0;
    }

    /** one block goes: the whole belt goes, only its shafts stay */
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileBelt t = at(w, pos);
        if (!busy && t != null) {
            busy = true;
            try {
                TileBelt c = t.controllerTile();
                if (c != null) c.line().ejectAll();
                for (int d = 0; d < 2; d++) {
                    BlockPos p = next(t.fill(s), pos, d == 0);
                    while (p != null && w.isBlockLoaded(p) && w.getBlockState(p).getBlock() == this) {
                        IBlockState o = w.getBlockState(p).getActualState(w, p);
                        BlockPos after = next(o, p, d == 0);
                        WrenchItem.breakEffect(w, p, w.getBlockState(p));
                        w.setBlockState(p, o.getValue(PART).pulley() ? AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, rotorAxis(o)) : Blocks.AIR.getDefaultState(), 3);
                        p = after;
                    }
                }
            } finally { busy = false; }
        }
        super.breakBlock(w, pos, s);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> l, IBlockAccess w, BlockPos pos, IBlockState s, int fortune) {
        l.add(new ItemStack(AllContent.BELT_CONNECTOR));
        if (s.getValue(PART).pulley()) l.add(new ItemStack(AllContent.SHAFT));
    }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult r, World w, BlockPos pos, EntityPlayer p) { return new ItemStack(AllContent.BELT_CONNECTOR); }
}
