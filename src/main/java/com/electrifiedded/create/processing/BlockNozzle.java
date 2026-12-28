/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Before a fan: its wind goes to all sides, or comes from all of them. */
public class BlockNozzle extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB SHAPE = box(1, 0, 1, 15, 15, 15);
    public BlockNozzle(ModernSpec s) { super(s, ModernProps.FACING6); shape(b -> ModernShapes.towards(SHAPE, b.getValue(ModernProps.FACING6))); }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    private static boolean holds(World w, BlockPos p, EnumFacing f) { return w.getTileEntity(p.offset(f.getOpposite())) instanceof TileEncasedFan; }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing f) { return holds(w, p, f) && super.canPlaceBlockOnSide(w, p, f); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.FACING6, side); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) { super.neighborChanged(s, w, p, b, from); if (!w.isRemote && !holds(w, p, s.getValue(ModernProps.FACING6))) w.destroyBlock(p, true); }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return false; }

    public static class Tile extends TileModern {
        @Override protected void serverTick() { blow(); }
        @Override protected void clientTick() { blow(); }

        private void blow() {
            IBlockState s = world.getBlockState(pos);
            if (!(s.getBlock() instanceof BlockNozzle)) return;
            EnumFacing f = s.getValue(ModernProps.FACING6);
            TileEntity t = world.getTileEntity(pos.offset(f.getOpposite()));
            TileEncasedFan fan = t instanceof TileEncasedFan ? (TileEncasedFan) t : null;
            if (fan == null || fan.airSpeed() == 0 || fan.airSide() != f) return;
            float range = fan.airReach();
            boolean out = fan.airPushes();
            Vec3d mid = new Vec3d(pos).add(.5, .5, .5);
            if (world.isRemote && world.rand.nextInt(MathHelper.clamp(20 - (int) range, 1, 10)) == 0) {
                double r = out ? 1 : range / 2;
                Vec3d from = mid.add((world.rand.nextDouble() - .5) * 2 * r, (world.rand.nextDouble() - .5) * 2 * r, (world.rand.nextDouble() - .5) * 2 * r);
                Vec3d m = mid.subtract(from).normalize().scale(MathHelper.clamp(range * (out ? .025 : 1), 0, .5) * (out ? -1 : 1));
                world.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, from.x, from.y, from.z, m.x, m.y, m.z);
            }
            for (Entity e : world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos).grow(range / 2))) {
                // everybody moves the players that they control
                if (e instanceof EntityPlayer != world.isRemote || e.isSneaking() || e.isRiding() || e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isFlying) continue;
                Vec3d d = e.getPositionVector().subtract(mid);
                double far = d.length();
                if (far > range || far < 1e-3 || !out && far < 1.5) continue;
                RayTraceResult r = world.rayTraceBlocks(e.getPositionVector().add(0, .1, 0), mid, false, true, false);
                if (r != null && !pos.equals(r.getBlockPos())) continue;
                Vec3d v = d.normalize().scale((range - far) * (out ? 1 : -1) * (e instanceof EntityItem ? 1 / 128d : 1 / 32d));
                e.motionX += v.x; e.motionY += v.y; e.motionZ += v.z;
                e.fallDistance = 0;
                e.velocityChanged = true;
            }
        }
    }
}
