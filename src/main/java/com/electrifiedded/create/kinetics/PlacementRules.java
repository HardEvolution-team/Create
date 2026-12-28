package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import com.electrifiedded.archaiclib.modern.placement.PlacementHelpers;
import com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.Spot;

/** Where shafts and cogwheels go when they are used on each other. */
public final class PlacementRules {
    private PlacementRules() {}
    private static final int REACH = 12;

    public static void init() {
        PlacementHelpers.add(b -> b instanceof BlockShaft || b instanceof BlockCogwheel, s -> s.getBlock() instanceof BlockShaft, PlacementRules::line);
        PlacementHelpers.add(b -> b == AllContent.SHAFT, s -> s.getBlock() instanceof com.electrifiedded.create.steam.BlockSteamEngine, (w, pos, on, held, side, hit) -> {
            EnumFacing out = com.electrifiedded.create.steam.BlockSteamEngine.out(on);
            return spot(w, pos.offset(out, 2), held, PlacementHelpers.nearest(hit, out.getAxis()).get(0).getAxis());
        });
        PlacementHelpers.add(b -> b instanceof BlockCogwheel, s -> IRotor.cogOf(s) != IRotor.Cog.NONE, PlacementRules::mesh);
        PlacementHelpers.add(b -> b == AllContent.LARGE_COGWHEEL, s -> s.getBlock() instanceof BlockSpeedController, (w, pos, on, held, side, hit) ->
                spot(w, pos.up(), held, on.getValue(ModernProps.HORIZONTAL_AXIS) == Axis.X ? Axis.Z : Axis.X));
    }

    private static Spot spot(World w, BlockPos p, Block held, Axis a) {
        if (!PlacementHelpers.free(w, p) || held instanceof BlockCogwheel && !BlockCogwheel.fits(w, p, a, held == AllContent.LARGE_COGWHEEL)) return null;
        return new Spot(p, held.getDefaultState().withProperty(ModernProps.AXIS, a));
    }

    /** next free place of the line */
    private static Spot line(World w, BlockPos pos, IBlockState on, Block held, EnumFacing side, Vec3d hit) {
        Axis a = on.getValue(ModernProps.AXIS);
        for (EnumFacing f : PlacementHelpers.nearest(hit)) {
            if (f.getAxis() != a) continue;
            int n = 1;
            while (n <= REACH && sameLine(w.getBlockState(pos.offset(f, n)), a)) n++;
            Spot s = n > REACH ? null : spot(w, pos.offset(f, n), held, a);
            if (s != null) return s;
        }
        return null;
    }
    private static boolean sameLine(IBlockState s, Axis a) { return (s.getBlock() instanceof BlockShaft || s.getBlock() instanceof BlockCogwheel) && s.getValue(ModernProps.AXIS) == a; }

    private static Spot mesh(World w, BlockPos pos, IBlockState on, Block held, EnumFacing side, Vec3d hit) {
        Axis a = ((IRotor) on.getBlock()).rotorAxis(on);
        // on the shaft of the wheel: as usual
        double r = 3 / 16d + .001;
        if ((a == Axis.X || Math.abs(hit.x) < r) && (a == Axis.Y || Math.abs(hit.y) < r) && (a == Axis.Z || Math.abs(hit.z) < r)) return null;
        boolean big = held == AllContent.LARGE_COGWHEEL, onBig = IRotor.cogOf(on) == IRotor.Cog.LARGE;
        java.util.List<EnumFacing> l = PlacementHelpers.nearest(hit, a);
        if (big != onBig) {
            EnumFacing near = l.get(0);
            for (EnumFacing f : l) if (f.getAxis() != near.getAxis()) { Spot s = spot(w, pos.offset(near).offset(f), held, a); if (s != null) return s; }
            return null;
        }
        if (!big) { for (EnumFacing f : l) { Spot s = spot(w, pos.offset(f), held, a); if (s != null) return s; } return null; }
        // two large ones meet at a right angle
        double h = a == Axis.X ? hit.x : a == Axis.Y ? hit.y : hit.z;
        EnumFacing up = EnumFacing.getFacingFromAxis(h >= 0 ? EnumFacing.AxisDirection.POSITIVE : EnumFacing.AxisDirection.NEGATIVE, a);
        for (EnumFacing f : l) { Spot s = spot(w, pos.offset(f).offset(up), held, f.getAxis()); if (s != null) return s; }
        return null;
    }
}
