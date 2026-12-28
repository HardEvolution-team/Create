/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class TileCrushingWheel extends TileKinetic {
    private int wait;

    @Nullable static TileCrushingWheel at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileCrushingWheel ? (TileCrushingWheel) t : null; }

    @Override public void onSpeedChanged(float before) { super.onSpeedChanged(before); wait = 0; }

    @Override
    protected void kineticTick() {
        if (wait-- <= 0) {
            wait = 20;
            IBlockState s = rotorState();
            if (s.getBlock() instanceof BlockCrushingWheel) ((BlockCrushingWheel) s.getBlock()).look(world, pos, s);
        }
        roll();
    }
    @Override protected void clientTick() { super.clientTick(); roll(); }

    /** what lies on top is taken along */
    private void roll() {
        IBlockState s = rotorState();
        if (speed() == 0 || !(s.getBlock() instanceof BlockCrushingWheel) || s.getValue(ModernProps.AXIS) == Axis.Y) return;
        boolean x = s.getValue(ModernProps.AXIS) == Axis.X;
        double v = MathHelper.clamp(speed() / 400, -.4, .4);
        for (Entity e : world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos.getX(), pos.getY() + 1, pos.getZ(), pos.getX() + 1, pos.getY() + 1.1, pos.getZ() + 1))) {
            if (!e.onGround || e instanceof EntityPlayer && (((EntityPlayer) e).isSpectator() || ((EntityPlayer) e).capabilities.isFlying)) continue;
            if (x) { e.motionZ += (v - e.motionZ) * .3; e.motionX += (pos.getX() + .5 - e.posX) * .1; }
            else { e.motionX += (-v - e.motionX) * .3; e.motionZ += (pos.getZ() + .5 - e.posZ) * .1; }
        }
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(1.5); }
}
