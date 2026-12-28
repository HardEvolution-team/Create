package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.world.*;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Turned by the liquid flowing past the rim, whatever its amount. */
public class TileWaterWheel extends TileGenerator {
    private static final int LOOK = 60;
    private int flow, wait = LOOK;
    private IBlockState material = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.SPRUCE);

    protected int size() { return 1; }
    /** planks the wheel is made of */
    public IBlockState wood() { return material; }

    public static class Large extends TileWaterWheel { @Override protected int size() { return 2; } }

    static boolean useMaterial(World w, BlockPos pos, EntityPlayer p, EnumHand hand) {
        TileEntity t = w.getTileEntity(pos);
        IBlockState s = ModernWoods.planks(p.getHeldItem(hand));
        if (!(t instanceof TileWaterWheel) || s == null || s == ((TileWaterWheel) t).material || !p.capabilities.allowEdit) return false;
        if (w.isRemote) return true;
        ((TileWaterWheel) t).material = s;
        ((TileWaterWheel) t).sync();
        w.playEvent(2001, pos, Block.getStateId(s));
        return true;
    }

    static void lookAtFlow(World w, BlockPos pos) { TileEntity t = w.getTileEntity(pos); if (t instanceof TileWaterWheel) ((TileWaterWheel) t).lookAtFlow(); }

    private void lookAtFlow() {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof IRotor)) return;
        Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
        int n = 0;
        for (EnumFacing f : EnumFacing.VALUES) {
            if (f.getAxis() == a) continue;
            BlockPos p = pos.offset(f, size());
            n += push(p, a);
            if (size() == 1) continue;
            EnumFacing side = f.rotateAround(a);
            n += push(p.offset(side), a) + push(p.offset(side.getOpposite()), a);
        }
        if (n != 0) {
            boolean lava = false;
            for (EnumFacing f : EnumFacing.VALUES) if (f.getAxis() != a) lava |= world.getBlockState(pos.offset(f, size())).getMaterial() == net.minecraft.block.material.Material.LAVA;
            com.electrifiedded.create.AllAwards.give(this, lava ? "lava_wheel_00000" : "water_wheel");
        }
        if (n == flow) return;
        flow = n;
        updateGenerated();
    }

    /** -1, 0 or 1: which way the liquid here turns the wheel */
    private int push(BlockPos p, Axis a) {
        Vec3d v = ModernFluids.flow(world, p);
        v = new Vec3d(a == Axis.X ? 0 : v.x, a == Axis.Y ? 0 : v.y, a == Axis.Z ? 0 : v.z);
        if (v.lengthSquared() == 0) return 0;
        Vec3d o = new Vec3d(p.subtract(pos)).normalize();
        Vec3d turn = a == Axis.X ? new Vec3d(0, -o.z, o.y) : a == Axis.Y ? new Vec3d(o.z, 0, -o.x) : new Vec3d(-o.y, o.x, 0);
        double d = v.normalize().dotProduct(turn);
        return Math.abs(d) > .5 ? (int) Math.signum(d) : 0;
    }

    @Override public float generatedSpeed() { return MathHelper.clamp(flow, -1, 1) * 8f / size(); }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        // a flow can turn without a change of the blocks beside the wheel
        if (--wait <= 0) { wait = LOOK; lookAtFlow(); }
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(size()); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("FlowScore", flow);
        t.setTag("Material", NBTUtil.writeBlockState(new NBTTagCompound(), material));
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        flow = t.getInteger("FlowScore");
        if (t.hasKey("Material")) {
            IBlockState s = NBTUtil.readBlockState(t.getCompoundTag("Material"));
            if (s.getBlock() != Blocks.AIR) material = s;
        }
        super.readFromNBT(t);
    }
}
