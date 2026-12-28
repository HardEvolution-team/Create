package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.TileGenerator;
import com.electrifiedded.archaiclib.modern.value.ValueBoxes;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class TileCreativeMotor extends TileGenerator implements RpmBox {
    private int value = 16;

    @Override public int rpmValue() { return value; }
    @Override public void setRpm(int v) { value = MathHelper.clamp(v, -MAX, MAX); updateGenerated(); }

    @Override public String valueTitle() { return "create.kinetics.creative_motor.rotation_speed"; }
    @Override
    public Vec3d valueSpot(EnumFacing side) {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockCreativeMotor)) return null;
        EnumFacing f = s.getValue(ModernProps.FACING6);
        if (side.getAxis() == f.getAxis() || side == EnumFacing.DOWN && f.getAxis() != EnumFacing.Axis.Y) return null;
        return ValueBoxes.onSide(side, 8, 8, 12.5).add(-f.getXOffset() / 16d, -f.getYOffset() / 16d, -f.getZOffset() / 16d);
    }

    @Override
    public float generatedSpeed() {
        IBlockState s = rotorState();
        return s.getBlock() instanceof BlockCreativeMotor ? towards(value, s.getValue(ModernProps.FACING6)) : 0;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("ScrollValue", value); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { if (t.hasKey("ScrollValue")) value = MathHelper.clamp(t.getInteger("ScrollValue"), -256, 256); super.readFromNBT(t); }
}
