/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.belt;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.placement.PlacementHelpers;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.CreateConfig;
import com.electrifiedded.create.belt.BlockBelt.*;
import com.electrifiedded.create.kinetics.BlockShaft;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.*;

/** Used on two shafts one after the other: a belt between them. */
public class ItemBeltConnector extends ModernItem {
    private static final String FIRST = "FirstPulley";

    @Nullable public static BlockPos first(ItemStack s) { return s.hasTagCompound() && s.getTagCompound().hasKey(FIRST) ? BlockPos.fromLong(s.getTagCompound().getLong(FIRST)) : null; }
    private static void forget(ItemStack s) {
        if (!s.hasTagCompound()) return;
        s.getTagCompound().removeTag(FIRST);
        if (s.getTagCompound().isEmpty()) s.setTagCompound(null);
    }

    public static boolean isShaft(World w, BlockPos p) { return w.isBlockLoaded(p) && w.getBlockState(p).getBlock() instanceof BlockShaft; }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        ItemStack s = p.getHeldItem(hand);
        if (p.isSneaking()) { forget(s); return EnumActionResult.SUCCESS; }
        boolean shaft = isShaft(w, pos) && p.canPlayerEdit(pos, side, s);
        if (w.isRemote) return shaft ? EnumActionResult.SUCCESS : EnumActionResult.FAIL;
        BlockPos first = first(s);
        if (first != null && (!isShaft(w, first) || first.distanceSq(pos) > 4d * CreateConfig.maxBeltLength * CreateConfig.maxBeltLength)) { forget(s); first = null; }
        if (!shaft) return EnumActionResult.FAIL;
        if (first == null) {
            if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
            s.getTagCompound().setLong(FIRST, pos.toLong());
        } else {
            if (!first.equals(pos)) {
                if (!canConnect(w, first, pos)) return EnumActionResult.FAIL;
                for (BlockPos q : between(first, pos)) if (!w.isBlockModifiable(p, q)) return EnumActionResult.FAIL;
                create(w, first, pos);
                com.electrifiedded.create.AllAwards.give(p, "belt");
                if (!p.isCreative()) s.shrink(1);
            }
            if (!s.isEmpty()) forget(s);
        }
        p.getCooldownTracker().setCooldown(this, 5);
        return EnumActionResult.SUCCESS;
    }

    // ---- building ----

    /** all places, both ends included; needs a straight or diagonal line */
    private static List<BlockPos> between(BlockPos a, BlockPos b) {
        BlockPos d = b.subtract(a), step = new BlockPos(Integer.signum(d.getX()), Integer.signum(d.getY()), Integer.signum(d.getZ()));
        List<BlockPos> l = new ArrayList<>();
        for (BlockPos p = a; !p.equals(b); p = p.add(step)) l.add(p);
        l.add(b);
        return l;
    }

    public static boolean canConnect(World w, BlockPos a, BlockPos b) {
        if (a.equals(b) || !isShaft(w, a) || !isShaft(w, b)) return false;
        int max = CreateConfig.maxBeltLength;
        if (a.distanceSq(b) >= max * max) return false;
        Axis axis = w.getBlockState(a).getValue(ModernProps.AXIS);
        if (w.getBlockState(b).getValue(ModernProps.AXIS) != axis) return false;
        BlockPos d = b.subtract(a);
        int x = Math.abs(d.getX()), y = Math.abs(d.getY()), z = Math.abs(d.getZ());
        if ((axis == Axis.X ? x : axis == Axis.Y ? y : z) != 0) return false;
        // straight, or 45 degrees upwards
        if ((x == y ? 1 : 0) + (y == z ? 1 : 0) + (z == x ? 1 : 0) != 1 || axis == Axis.Y && x != 0 && z != 0) return false;
        TileEntity ta = w.getTileEntity(a), tb = w.getTileEntity(b);
        if (!(ta instanceof TileKinetic) || !(tb instanceof TileKinetic)) return false;
        if (((TileKinetic) ta).theoreticalSpeed() * ((TileKinetic) tb).theoreticalSpeed() < 0) return false;
        for (BlockPos p : between(a, b)) {
            if (!w.isBlockLoaded(p)) return false;
            IBlockState s = w.getBlockState(p);
            if (!(s.getBlock() instanceof BlockShaft && s.getValue(ModernProps.AXIS) == axis) && !PlacementHelpers.free(w, p)) return false;
        }
        return true;
    }

    public static void create(World w, BlockPos a, BlockPos b) {
        w.playSound(null, a, SoundEvents.BLOCK_CLOTH_PLACE, SoundCategory.BLOCKS, .5f, 1);
        BlockPos d = b.subtract(a);
        Axis shaft = w.getBlockState(a).getValue(ModernProps.AXIS);
        boolean vertical = d.getX() == 0 && d.getZ() == 0;
        Slope slope = shaft == Axis.Y ? Slope.SIDEWAYS : vertical ? Slope.VERTICAL : d.getY() == 0 ? Slope.HORIZONTAL : d.getY() > 0 ? Slope.UPWARD : Slope.DOWNWARD;
        Axis along = vertical ? shaft == Axis.X ? Axis.Z : Axis.X : d.getX() != 0 ? Axis.X : Axis.Z;
        int sign = vertical ? d.getY() : d.getX() + d.getZ();
        EnumFacing facing = EnumFacing.getFacingFromAxis(sign > 0 ? EnumFacing.AxisDirection.POSITIVE : EnumFacing.AxisDirection.NEGATIVE, along);
        for (BlockPos p : between(a, b)) {
            Part part = p.equals(a) ? Part.START : p.equals(b) ? Part.END : w.getBlockState(p).getBlock() instanceof BlockShaft ? Part.PULLEY : Part.MIDDLE;
            TileKinetic.switchState(w, p, AllContent.BELT.getDefaultState().withProperty(BlockBelt.FACING, facing).withProperty(BlockBelt.PART, part));
            TileBelt t = BlockBelt.at(w, p);
            if (t != null) { t.slope = slope; t.sync(); }
        }
    }
}
