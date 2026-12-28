/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.steam;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.fluids.BlockTank;
import com.electrifiedded.create.fluids.TileTank;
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


/** Turns what stands on it. */
public class BlockTurntable extends BlockKinetic {
    public BlockTurntable(ModernSpec s) { super(s, TileRelayLike::new); turning(); shape(box(1, 0, 1, 15, 8, 15)); }
    public static class TileRelayLike extends TileKinetic {}

    @Override public Axis rotorAxis(IBlockState s) { return Axis.Y; }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return side == EnumFacing.DOWN; }

    @Override
    public void onEntityCollision(World w, BlockPos pos, IBlockState s, Entity e) {
        if (!e.onGround || e.motionY > 0 || e.posY < pos.getY() + .5) return;
        TileKinetic t = tileAt(w, pos);
        float v = t == null ? 0 : TileKinetic.degreesPerTick(t.speed());
        if (v == 0) return;
        if (e instanceof EntityPlayer) {
            // each player moves on their own client
            if (!w.isRemote || !((EntityPlayer) e).isUser()) return;
            double x = e.posX - pos.getX() - .5, z = e.posZ - pos.getZ() - .5, a = Math.toRadians(MathHelper.clamp(v, -16, 16));
            e.motionX += x * Math.cos(a) + z * Math.sin(a) - x;
            e.motionZ += z * Math.cos(a) - x * Math.sin(a) - z;
            return;
        }
        if (w.isRemote) return;
        if (e instanceof EntityLivingBase) {
            float yaw = e.getRotationYawHead() - v;
            ((EntityLivingBase) e).setRenderYawOffset(yaw);
            e.setRotationYawHead(yaw);
            e.onGround = false;
            e.velocityChanged = true;
        }
        e.rotationYaw -= v;
    }
}
