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

import com.electrifiedded.archaiclib.modern.value.ValueBoxes;

public class TileSpeedController extends TileKinetic implements RpmBox {
    private int target = 16;

    @Override public int rpmValue() { return target; }
    @Override
    public void setRpm(int v) {
        target = MathHelper.clamp(v, -MAX, MAX);
        detach();
        removeSource();
        attach();
        sync();
        com.electrifiedded.create.AllAwards.give(this, "speed_controller");
    }

    private boolean isWheel(TileKinetic t) {
        if (!t.getPos().equals(pos.up())) return false;
        Axis a = BlockSpeedController.wheelAxis(t.rotorState());
        IBlockState s = rotorState();
        return a != null && s.getBlock() instanceof BlockSpeedController && s.getValue(ModernProps.HORIZONTAL_AXIS) != a;
    }

    @Override protected float speedTo(TileKinetic to) { return isWheel(to) ? conveyed(to, false) : Float.NaN; }
    @Override protected float speedFrom(TileKinetic from) { return isWheel(from) ? conveyed(from, true) : Float.NaN; }

    /** @param in from the wheel into the controller */
    private float conveyed(TileKinetic wheel, boolean in) {
        float want = wanted(wheel, in), now = in ? theoreticalSpeed() : wheel.theoreticalSpeed();
        return want >= 0 && now >= 0 ? Math.max(want, now) : want < 0 && now < 0 ? Math.min(want, now) : want;
    }

    private float wanted(TileKinetic wheel, boolean in) {
        if (target == 0 || in && wheel.theoreticalSpeed() == 0) return 0;
        if (!hasSource()) return in ? target : 0;
        if (source.equals(wheel.getPos())) return in ? target : wheel.theoreticalSpeed();
        return in ? theoreticalSpeed() : target;
    }

    @Override public String valueTitle() { return "create.kinetics.speed_controller.rotation_speed"; }
    @Override
    public Vec3d valueSpot(EnumFacing side) {
        IBlockState s = rotorState();
        return side.getAxis() == Axis.Y || !(s.getBlock() instanceof BlockSpeedController) || s.getValue(ModernProps.HORIZONTAL_AXIS) == side.getAxis() ? null : ValueBoxes.onSide(side, 8, 11, 15.5);
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("ScrollValue", target); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { if (t.hasKey("ScrollValue")) target = MathHelper.clamp(t.getInteger("ScrollValue"), -MAX, MAX); super.readFromNBT(t); }
}
