package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;

public class TileValveHandle extends TileGenerator implements IValueBox {
    private static final int MAX = 180;
    private int angle = 45, inUse, cooldown, total, target;
    private boolean backwards;

    /** one turn by the set angle; nothing while something moves the shaft */
    void turn(boolean back) {
        if (theoreticalSpeed() != 0 || inUse > 0 || cooldown > 0) return;
        int a = Math.abs(angle);
        // a little too long: what is driven stops at the angle by itself
        inUse = total = (int) Math.ceil(a / degreesPerTick(BlockHandCrank.RPM)) + 2;
        target = (a > 135 ? 180 : 90) * (angle < 0 ? -1 : 1);
        backwards = back;
        cooldown = 4;
        updateGenerated();
    }

    int goal() { return Math.abs(angle); }

    void recolor(Block to) {
        World w = world;
        BlockPos p = pos;
        int a = angle;
        switchState(w, p, to.getDefaultState().withProperty(ModernProps.FACING6, rotorState().getValue(ModernProps.FACING6)));
        TileEntity t = w.getTileEntity(p);
        if (t instanceof TileValveHandle) { ((TileValveHandle) t).angle = a; ((TileValveHandle) t).sync(); }
    }

    @Override
    public float generatedSpeed() {
        IBlockState s = rotorState();
        if (inUse == 0 || !(s.getBlock() instanceof BlockValveHandle)) return 0;
        return towards(angle < 0 ^ backwards ? -BlockHandCrank.RPM : BlockHandCrank.RPM, s.getValue(ModernProps.FACING6));
    }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        if (inUse > 0) { if (--inUse == 0) updateGenerated(); }
        else if (cooldown > 0) cooldown--;
    }

    @Override protected void clientTick() { super.clientTick(); if (inUse > 0) inUse--; }

    /** client: true while the handle follows a shaft that something else turns */
    public boolean isDriven() { return inUse == 0 && hasSource() && speed() != 0; }
    public float handleAngle(float partial) {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockValveHandle)) return 0;
        float part = inUse > 0 && total > 0 ? Math.min(total, total - inUse + partial) / total : 1;
        return towards(target * part * (backwards ? -1 : 1), s.getValue(ModernProps.FACING6));
    }

    // ---- the angle ----

    @SuppressWarnings("deprecation")
    private static String degrees(int v) { return Math.max(1, Math.abs(v)) + I18n.translateToLocal("create.generic.unit.degrees"); }

    @Override public String valueTitle() { return "create.kinetics.valve_handle.rotated_angle"; }
    @Override public int valueColumns() { return MAX; }
    @Override public int valueMilestone() { return 45; }
    @Override public String[] valueRows() { return new String[]{"\u00a7l\u27f3", "\u00a7l\u27f2"}; }
    @Override public int valueRow() { return angle < 0 ? 0 : 1; }
    @Override public int valueColumn() { return Math.abs(angle); }
    @Override public void applyValue(int row, int column) { angle = Math.max(1, column) * (row == 0 ? -1 : 1); sync(); }
    @Override public String valueText(int row, int column) { return degrees(column); }
    @Override public String valueShort() { return degrees(angle); }
    @Override public double valueReach() { return 1 / 3d; }
    @Override public void valueTapped(EntityPlayer p, EnumHand hand) {
        IBlockState s = rotorState();
        s.getBlock().onBlockActivated(world, pos, s, p, hand, s.getValue(ModernProps.FACING6), .5f, .5f, .5f);
    }

    @Override
    public Vec3d valueSpot(EnumFacing side) {
        IBlockState s = rotorState();
        return inUse == 0 && s.getBlock() instanceof BlockValveHandle && side == s.getValue(ModernProps.FACING6) ? ValueBoxes.onSide(side, 8, 8, 4.5) : null;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("ScrollValue", angle);
        t.setInteger("InUse", inUse);
        t.setInteger("TotalUseTicks", total);
        t.setInteger("TargetAngle", target);
        t.setBoolean("Backwards", backwards);
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        if (t.hasKey("ScrollValue")) angle = MathHelper.clamp(t.getInteger("ScrollValue"), -MAX, MAX);
        inUse = t.getInteger("InUse");
        total = t.getInteger("TotalUseTicks");
        target = t.getInteger("TargetAngle");
        backwards = t.getBoolean("Backwards");
        super.readFromNBT(t);
    }
}
