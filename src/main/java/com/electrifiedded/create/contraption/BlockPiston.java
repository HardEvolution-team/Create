/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import java.util.*;

/** Mechanical piston, its poles and its head. */
public class BlockPiston extends BlockKineticDual {
    public enum State implements IStringSerializable { RETRACTED, MOVING, EXTENDED; @Override public String getName() { return name().toLowerCase(Locale.ROOT); } }
    /** 36 states are too many for 1.12: kept in the tile */
    public static final PropertyEnum<State> STATE = PropertyEnum.create("state", State.class);
    private static final AxisAlignedBB BODY = box(0, 0, 0, 16, 12, 16);
    /** the parts of one piston break together */
    private static boolean busy;
    public final boolean sticky;

    public BlockPiston(ModernSpec s, boolean sticky) { super(s, TilePiston::new, STATE); this.sticky = sticky; derived(STATE); }

    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TilePiston ? s.withProperty(STATE, ((TilePiston) t).state) : s; }
    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) { return s.getActualState(w, p).getValue(STATE) == State.RETRACTED ? FULL_BLOCK_AABB : ModernShapes.towards(BODY, s.getValue(ModernProps.FACING6)); }

    @Override public net.minecraft.block.state.BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return f == s.getValue(ModernProps.FACING6).getOpposite() || s.getActualState(w, p).getValue(STATE) == State.RETRACTED ? net.minecraft.block.state.BlockFaceShape.SOLID : net.minecraft.block.state.BlockFaceShape.UNDEFINED; }

    static boolean isPiston(IBlockState s) { return s.getBlock() instanceof BlockPiston; }
    static boolean isPole(IBlockState s, EnumFacing.Axis a) { return s.getBlock() instanceof Pole && s.getValue(ModernProps.FACING6).getAxis() == a; }
    static boolean isHead(IBlockState s, EnumFacing f) { return s.getBlock() instanceof Head && s.getValue(ModernProps.FACING6) == f; }

    /** the block beside {@code p} belongs to the same piston */
    static boolean follows(World w, BlockPos p, EnumFacing f) {
        IBlockState a = w.getBlockState(p), b = w.getBlockState(p.offset(f));
        if (isPiston(a)) { if (isPiston(b)) return false; if (f == a.getValue(ModernProps.FACING6) && stateAt(w, p) == State.RETRACTED) return false; }
        if (isPiston(b)) { EnumFacing d = b.getValue(ModernProps.FACING6); return d.getAxis() == f.getAxis() && (d == f || stateAt(w, p.offset(f)) != State.RETRACTED); }
        return isPole(b, f.getAxis()) && !isHead(a, f) || isHead(b, f) && !(a.getBlock() instanceof Head);
    }
    static State stateAt(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TilePiston ? ((TilePiston) t).state : State.RETRACTED; }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack i = p.getHeldItem(hand);
        TileEntity t = w.getTileEntity(pos);
        if (!p.capabilities.allowEdit || p.isSneaking() || !(t instanceof TilePiston)) return false;
        if (i.isEmpty()) { if (!w.isRemote) ((TilePiston) t).toggle(); return true; }
        if (i.getItem() != Items.SLIME_BALL || sticky || f != s.getValue(ModernProps.FACING6) || ((TilePiston) t).state != State.RETRACTED) return false;
        if (w.isRemote) return true;
        w.playSound(null, pos, SoundEvents.BLOCK_SLIME_PLACE, SoundCategory.BLOCKS, .5f, 1);
        if (!p.capabilities.isCreativeMode) i.shrink(1);
        busy = true;
        try { TileKinetic.switchState(w, pos, AllContent.STICKY_MECHANICAL_PISTON.getDefaultState().withProperty(ModernProps.FACING6, f).withProperty(ModernProps.ALONG_FIRST, s.getValue(ModernProps.ALONG_FIRST))); }
        finally { busy = false; }
        return true;
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        super.breakBlock(w, pos, s);
        if (w.isRemote || busy) return;
        EnumFacing f = s.getValue(ModernProps.FACING6);
        List<BlockPos> l = new ArrayList<>();
        BlockPos p = pos.offset(f);
        while (isPole(w.getBlockState(p), f.getAxis())) { l.add(p); p = p.offset(f); }
        if (isHead(w.getBlockState(p), f)) l.add(p); else l.clear();
        for (p = pos.offset(f.getOpposite()); isPole(w.getBlockState(p), f.getAxis()); p = p.offset(f.getOpposite())) l.add(p);
        smash(w, l);
    }
    private static void smash(World w, List<BlockPos> l) { busy = true; try { for (BlockPos p : l) w.destroyBlock(p, true); } finally { busy = false; } }

    /** pole or head of a piston that is out: everything between head and body goes */
    private static void cut(World w, BlockPos pos, IBlockState s) {
        if (w.isRemote || busy) return;
        EnumFacing.Axis a = s.getValue(ModernProps.FACING6).getAxis();
        for (EnumFacing out : EnumFacing.VALUES) {
            if (out.getAxis() != a || s.getBlock() instanceof Head && s.getValue(ModernProps.FACING6) != out) continue;
            List<BlockPos> l = new ArrayList<>();
            BlockPos p = pos;
            if (!(s.getBlock() instanceof Head)) {
                for (p = pos.offset(out); isPole(w.getBlockState(p), a); p = p.offset(out)) l.add(p);
                if (!isHead(w.getBlockState(p), out)) continue;
                l.add(p);
            }
            for (p = pos.offset(out.getOpposite()); isPole(w.getBlockState(p), a); p = p.offset(out.getOpposite())) l.add(p);
            IBlockState body = w.getBlockState(p);
            if (!isPiston(body) || body.getValue(ModernProps.FACING6) != out) continue;
            smash(w, l);
            TileEntity t = w.getTileEntity(p);
            if (t instanceof TilePiston) ((TilePiston) t).cutOff();
            return;
        }
    }

    public static class Pole extends ModernBlock {
        private static final AxisAlignedBB SHAPE = box(6, 0, 6, 10, 16, 10);
        public Pole(ModernSpec s) { super(s, ModernProps.FACING6); shape(b -> ModernShapes.along(SHAPE, b.getValue(ModernProps.FACING6).getAxis())); }
        @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.FACING6, side.getOpposite()); }
        @Override public void breakBlock(World w, BlockPos p, IBlockState s) { super.breakBlock(w, p, s); cut(w, p, s); }
    }

    public static class Head extends ModernBlock {
        public enum Type implements IStringSerializable { NORMAL, STICKY; @Override public String getName() { return name().toLowerCase(Locale.ROOT); } }
        public static final PropertyEnum<Type> TYPE = PropertyEnum.create("type", Type.class);
        private static final AxisAlignedBB PLATE = box(0, 12, 0, 16, 16, 16), STEM = box(6, 0, 6, 10, 12, 10);
        public Head(ModernSpec s) { super(s, ModernProps.FACING6, TYPE); }
        @Override public net.minecraft.block.state.BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return f == s.getValue(ModernProps.FACING6) ? net.minecraft.block.state.BlockFaceShape.SOLID : net.minecraft.block.state.BlockFaceShape.UNDEFINED; }
        @Override
        public void addCollisionBoxToList(IBlockState s, World w, BlockPos p, AxisAlignedBB m, List<AxisAlignedBB> l, @javax.annotation.Nullable net.minecraft.entity.Entity e, boolean actual) {
            addCollisionBoxToList(p, m, l, ModernShapes.towards(PLATE, s.getValue(ModernProps.FACING6)));
            addCollisionBoxToList(p, m, l, ModernShapes.towards(STEM, s.getValue(ModernProps.FACING6)));
        }
        @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(AllContent.PISTON_POLE); }
        @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { return new ItemStack(AllContent.PISTON_POLE); }
        @Override public void breakBlock(World w, BlockPos p, IBlockState s) { super.breakBlock(w, p, s); cut(w, p, s); }
    }
}
