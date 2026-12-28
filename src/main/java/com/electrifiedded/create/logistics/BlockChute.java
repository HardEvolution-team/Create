/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.*;

/** Items fall through it, straight down or slanting onto the chute one lower at the other side of "facing". */
public class BlockChute extends ModernBlock implements IWrenchable {
    public enum Shape implements IStringSerializable {
        INTERSECTION, WINDOW, NORMAL, ENCASED;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final PropertyDirection FACING = PropertyDirection.create("facing", f -> f != EnumFacing.UP);
    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    private static final List<AxisAlignedBB> STRAIGHT = Arrays.asList(box(1, 8, 1, 15, 16, 15), box(2, 0, 2, 14, 8, 14)), FULL = Collections.singletonList(FULL_BLOCK_AABB);
    private static final Map<EnumFacing, List<AxisAlignedBB>> SLOPE = new EnumMap<>(EnumFacing.class);
    static {
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            List<AxisAlignedBB> l = new ArrayList<>();
            for (int i = 0; i < 16; i += 2) l.add(ModernShapes.fromSouth(box(1, Math.max(0, i - 15), i, 15, Math.min(16, i + 5), i + 2), f));
            SLOPE.put(f, l);
        }
    }

    public BlockChute(ModernSpec s) { this(s, FACING, SHAPE); }
    protected BlockChute(ModernSpec s, net.minecraft.block.properties.IProperty<?>... p) {
        super(s, p);
        setDefaultState(getDefaultState().withProperty(FACING, EnumFacing.DOWN).withProperty(SHAPE, Shape.NORMAL));
    }

    // ---- state: a slanting one has no window, so 4 + 4 * 3 = 16 ----

    private static final Shape[] SLANTING = {Shape.INTERSECTION, Shape.NORMAL, Shape.ENCASED};

    @Override
    public int getMetaFromState(IBlockState s) {
        EnumFacing f = s.getValue(FACING);
        Shape h = s.getValue(SHAPE);
        if (f == EnumFacing.DOWN) return h.ordinal();
        return 4 + f.getHorizontalIndex() * 3 + (h == Shape.INTERSECTION ? 0 : h == Shape.ENCASED ? 2 : 1);
    }

    @Override
    public IBlockState getStateFromMeta(int m) {
        if (m < 4) return getDefaultState().withProperty(SHAPE, Shape.values()[m]);
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex((m - 4) / 3)).withProperty(SHAPE, SLANTING[(m - 4) % 3]);
    }

    /** null if there is no chute */
    @Nullable
    public static EnumFacing facing(IBlockState s) { return s.getBlock() instanceof BlockChute ? s.getValue(FACING) : null; }
    /** takes items from above */
    static boolean open(IBlockState s) { return s.getValue(FACING) == EnumFacing.DOWN || s.getValue(SHAPE) == Shape.INTERSECTION; }

    /** where the items of a chute go: the chute below, straight or slanting */
    static BlockPos target(BlockPos pos, EnumFacing facing) { return facing == EnumFacing.DOWN ? pos.down() : pos.down().offset(facing.getOpposite()); }

    IBlockState connected(IBlockAccess w, BlockPos pos, IBlockState s) {
        EnumFacing f = s.getValue(FACING);
        Shape h = s.getValue(SHAPE);
        if (f != EnumFacing.DOWN && facing(w.getBlockState(target(pos, f))) == null) return s.withProperty(FACING, EnumFacing.DOWN).withProperty(SHAPE, Shape.NORMAL);
        Set<EnumFacing> in = EnumSet.noneOf(EnumFacing.class);
        for (EnumFacing d : EnumFacing.HORIZONTALS) if (facing(w.getBlockState(pos.up().offset(d))) == d) in.add(d);
        if (f == EnumFacing.DOWN) return s.withProperty(SHAPE, !in.isEmpty() ? Shape.INTERSECTION : h == Shape.INTERSECTION ? Shape.NORMAL : h);
        IBlockState above = w.getBlockState(pos.up());
        boolean through = in.size() == 1 && in.contains(f) && facing(above) != EnumFacing.DOWN && BlockFunnelBase.facingOf(above) != EnumFacing.DOWN;
        return s.withProperty(SHAPE, !through ? Shape.INTERSECTION : h == Shape.ENCASED ? h : Shape.NORMAL);
    }

    /** sets the state and has the slanting neighbours look again */
    void change(World w, BlockPos pos, IBlockState from, IBlockState to) {
        if (from == to) return;
        w.setBlockState(pos, to, 3);
        look(w, target(pos, from.getValue(FACING)));
        look(w, target(pos, to.getValue(FACING)));
    }

    private static void look(World w, BlockPos p) {
        if (!w.isBlockLoaded(p)) return;
        Block b = w.getBlockState(p).getBlock();
        if (b instanceof BlockChute) w.scheduleUpdate(p, b, 1);
    }

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); look(w, target(pos, s.getValue(FACING))); }

    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { change(w, pos, s, connected(w, pos, s)); }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        if (!w.isRemote && from.equals(pos.up())) change(w, pos, s, connected(w, pos, s));
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileChute t = at(w, pos);
        if (t != null) t.dropAll();
        super.breakBlock(w, pos, s);
        look(w, target(pos, s.getValue(FACING)));
        for (EnumFacing d : EnumFacing.HORIZONTALS) look(w, pos.up().offset(d));
    }

    @Override public boolean canPlaceBlockAt(World w, BlockPos pos) { EnumFacing f = facing(w.getBlockState(pos.up())); return super.canPlaceBlockAt(w, pos) && (f == null || f == EnumFacing.DOWN); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState s = getDefaultState();
        return connected(w, pos, side.getAxis().isHorizontal() && !p.isSneaking() ? s.withProperty(FACING, side) : s);
    }

    // ---- tile, items ----

    @Nullable static TileChute at(World w, BlockPos p) { TileEntity t = w.isBlockLoaded(p) ? w.getTileEntity(p) : null; return t instanceof TileChute ? (TileChute) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileChute(); }

    @Override
    public void onLanded(World w, Entity e) {
        super.onLanded(w, e);
        if (w.isRemote || e.isDead || !(e instanceof EntityItem)) return;
        TileChute t = at(w, new BlockPos(e.posX, e.posY + .5, e.posZ).down());
        if (t == null || !t.takesMoving(EnumFacing.DOWN)) return;
        ItemStack in = ((EntityItem) e).getItem(), rest = t.items.insertItem(0, in, false);
        if (rest.isEmpty()) e.setDead();
        else if (rest.getCount() < in.getCount()) ((EntityItem) e).setItem(rest);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        // industrial iron in the hand is not used up
        Block held = Block.getBlockFromItem(p.getHeldItem(hand).getItem());
        if (held != net.minecraft.init.Blocks.AIR && "create:industrial_iron_block".equals(String.valueOf(held.getRegistryName())) && p.capabilities.allowEdit && s.getPropertyKeys().contains(SHAPE)) {
            Shape h = s.getValue(SHAPE);
            if (h == Shape.INTERSECTION || h == Shape.ENCASED) return false;
            if (!w.isRemote) { w.setBlockState(pos, s.withProperty(SHAPE, Shape.ENCASED), 3); w.playSound(null, pos, net.minecraft.block.SoundType.METAL.getHitSound(), SoundCategory.BLOCKS, .5f, 1.05f); }
            return true;
        }
        TileChute t = at(w, pos);
        if (hand != EnumHand.MAIN_HAND || !p.getHeldItem(hand).isEmpty() || t == null || t.item().isEmpty()) return false;
        if (!w.isRemote) ItemHandlerHelper.giveItemToPlayer(p, t.items.extractItem(0, 64, false));
        return true;
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        Shape h = s.getValue(SHAPE);
        if (h == Shape.INTERSECTION || h != Shape.ENCASED && s.getValue(FACING) != EnumFacing.DOWN) return false;
        w.setBlockState(pos, s.withProperty(SHAPE, h == Shape.NORMAL ? Shape.WINDOW : Shape.NORMAL), 3);
        return true;
    }

    // ---- shape ----

    private static List<AxisAlignedBB> boxes(IBlockState s) {
        Shape h = s.getValue(SHAPE);
        if (h == Shape.INTERSECTION || h == Shape.ENCASED) return FULL;
        return s.getValue(FACING) == EnumFacing.DOWN ? STRAIGHT : SLOPE.get(s.getValue(FACING));
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) { return ModernShapes.union(boxes(s)); }
    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) { return ModernShapes.union(boxes(s)); }
    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB m, List<AxisAlignedBB> l, @Nullable Entity e, boolean actual) {
        for (AxisAlignedBB b : boxes(s)) addCollisionBoxToList(pos, m, l, b);
    }
    @Nullable @Override public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos pos, Vec3d a, Vec3d b) { return ModernShapes.trace(pos, a, b, boxes(s)); }
}
