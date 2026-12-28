/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.crafter;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** One cell of a crafting grid. It hands its items on to the crafter it points to. */
public class BlockCrafter extends BlockKinetic {
    /** seen from the front */
    public enum Pointing implements IStringSerializable {
        UP(0, 0, -1), LEFT(270, 1, 0), DOWN(180, 0, 1), RIGHT(90, -1, 0);
        public final int turn;
        /** where this one lies for the crafter it points to */
        final int dx, dy;
        Pointing(int t, int x, int y) { turn = t; dx = x; dy = y; }
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final PropertyEnum<Pointing> POINTING = PropertyEnum.create("pointing", Pointing.class);

    public BlockCrafter(ModernSpec s) { super(s, TileCrafter::new, ModernProps.FACING4, POINTING); looksAround(); }

    @Override public Axis rotorAxis(IBlockState s) { return s.getValue(ModernProps.FACING4).getAxis(); }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return false; }
    @Override public Cog cog(IBlockState s) { return Cog.SMALL; }

    @Nullable public static TileCrafter at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileCrafter ? (TileCrafter) t : null; }
    public static EnumFacing target(IBlockState s) {
        EnumFacing f = s.getValue(ModernProps.FACING4);
        switch (s.getValue(POINTING)) { case UP: return EnumFacing.UP; case DOWN: return EnumFacing.DOWN; case LEFT: return f.rotateY(); default: return f.rotateYCCW(); }
    }
    /** the crafter this one hands its items to */
    @Nullable
    static TileCrafter next(IBlockAccess w, BlockPos pos, IBlockState s) {
        BlockPos p = pos.offset(target(s));
        IBlockState t = w.getBlockState(p);
        return t.getBlock() instanceof BlockCrafter && t.getValue(ModernProps.FACING4) == s.getValue(ModernProps.FACING4) ? at(w, p) : null;
    }
    public static boolean handsOn(IBlockAccess w, BlockPos pos, IBlockState s) {
        TileCrafter t = next(w, pos, s);
        return t != null && target(w.getBlockState(t.getPos())) != target(s).getOpposite();
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState on = w.getBlockState(pos.offset(side.getOpposite()));
        boolean joins = on.getBlock() == this && !p.isSneaking();
        EnumFacing f = joins ? on.getValue(ModernProps.FACING4) : p.getHorizontalFacing().getOpposite();
        IBlockState s = getDefaultState().withProperty(ModernProps.FACING4, f);
        // towards the block it was put on
        for (Pointing q : Pointing.values()) if (target(s.withProperty(POINTING, q)) == side.getOpposite()) return s.withProperty(POINTING, q);
        return s.withProperty(POINTING, Pointing.DOWN);
    }

    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileCrafter t = at(w, pos);
        if (t != null && !w.isRemote) {
            if (t.covered) spawnAsEntity(w, pos, new ItemStack(AllContent.CRAFTER_SLOT_COVER));
            t.ejectAll();
            t.leaveGroup();
        }
        super.breakBlock(w, pos, s);
    }

    /** the front turns the arrow; near an edge of the other sides the slots of two crafters become one inventory */
    @Override
    public boolean wrenchedAt(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side, Vec3d hit) {
        EnumFacing front = s.getValue(ModernProps.FACING4);
        if (side == front) { TileKinetic.switchState(w, pos, s.cycleProperty(POINTING)); return true; }
        EnumFacing to = null;
        double most = 0;
        for (EnumFacing f : EnumFacing.VALUES) {
            if (f.getAxis() == front.getAxis() || f.getAxis() == side.getAxis()) continue;
            double d = hit.x * f.getXOffset() + hit.y * f.getYOffset() + hit.z * f.getZOffset();
            if (d > most) { most = d; to = f; }
        }
        IBlockState o = to == null ? null : w.getBlockState(pos.offset(to));
        if (o == null || o.getBlock() != this || o.getValue(ModernProps.FACING4) != front) return false;
        TileCrafter a = at(w, pos), b = at(w, pos.offset(to));
        if (a == null || b == null) return false;
        a.toggle(b);
        return true;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        TileCrafter t = at(w, pos);
        ItemStack held = p.getHeldItem(hand);
        if (t == null || side != s.getValue(ModernProps.FACING4)) return false;
        if (w.isRemote) return true;
        if (!t.isIdle()) { t.ejectAll(); return true; }
        ItemStack in = t.slot.getStackInSlot(0);
        if (held.isEmpty()) {
            if (hand != EnumHand.MAIN_HAND) return true;
            if (!in.isEmpty()) { t.slot.setStackInSlot(0, ItemStack.EMPTY); net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, in); }
            else if (t.covered) { t.cover(false); if (!p.isCreative()) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(AllContent.CRAFTER_SLOT_COVER)); }
            return true;
        }
        if (held.getItem() == AllContent.CRAFTER_SLOT_COVER) {
            if (t.covered || !in.isEmpty()) return true;
            t.cover(true);
            if (!p.isCreative()) held.shrink(1);
            return true;
        }
        ItemStack rest = net.minecraftforge.items.ItemHandlerHelper.insertItem(t.items(), held.copy(), false);
        if (!p.isCreative()) p.setHeldItem(hand, rest);
        return true;
    }
}
