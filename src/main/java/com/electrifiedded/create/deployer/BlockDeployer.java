/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.deployer;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.block.ModernShapes;
import com.electrifiedded.archaiclib.modern.block.ModernSpec;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKineticDual;
import com.electrifiedded.archaiclib.modern.logistics.IItemCarrier;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Arrays;

/** Uses items on the block two in front of it. */
public class BlockDeployer extends BlockKineticDual {
    private static final AxisAlignedBB CASING = box(0, 0, 0, 16, 12, 16), HEAD = box(5, 0, 5, 11, 16, 11);
    public BlockDeployer(ModernSpec s) {
        super(s, TileDeployer::new);
        collision(b -> ModernShapes.towards(CASING, b.getValue(ModernProps.FACING6)));
    }
    @Nullable static TileDeployer at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileDeployer ? (TileDeployer) t : null; }

    @Nullable
    @Override
    public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos pos, Vec3d a, Vec3d b) {
        EnumFacing f = s.getValue(ModernProps.FACING6);
        return ModernShapes.trace(pos, a, b, Arrays.asList(ModernShapes.towards(CASING, f), ModernShapes.towards(HEAD, f)));
    }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        IBlockState s = super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p);
        // put on a depot or belt it stands two above and looks down, see ItemOperator
        if (side == EnumFacing.UP && w.isAirBlock(pos.down()) && w.getTileEntity(pos.down(2)) instanceof IItemCarrier && s.getValue(ModernProps.FACING6) != EnumFacing.DOWN) {
            EnumFacing shaft = shaftSide(w, pos);
            boolean along = shaft != null && shaft.getAxis().isHorizontal() ? shaft.getAxis() == EnumFacing.Axis.X : placedAlong(p);
            return s.withProperty(ModernProps.FACING6, EnumFacing.DOWN).withProperty(ModernProps.ALONG_FIRST, along);
        }
        return s;
    }

    /** on the hand, not on the casing */
    private static boolean onHand(IBlockState s, double x, double y, double z) {
        EnumFacing f = s.getValue(ModernProps.FACING6);
        return x * f.getXOffset() + y * f.getYOffset() + z * f.getZOffset() > .25 + 1e-4;
    }
    @Override
    public boolean wrenchedAt(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side, Vec3d hit) {
        TileDeployer t = at(w, pos);
        if (t == null || !onHand(s, hit.x, hit.y, hit.z)) return super.wrenchedAt(w, pos, s, p, side, hit);
        t.changeMode();
        return true;
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileDeployer t = at(w, pos);
        ItemStack held = p.getHeldItem(hand);
        if (t == null || held.getItem() instanceof WrenchItem || !onHand(s, x - .5, y - .5, z - .5)) return false;
        // the empty left hand would take back what the right one has given
        if (hand == EnumHand.OFF_HAND || w.isRemote) return true;
        ItemStack out = t.grip.held;
        if (out.isEmpty() && held.isEmpty()) return true;
        t.grip.held = held;
        p.setHeldItem(hand, out);
        t.sync();
        return true;
    }

    private static void signal(World w, BlockPos pos) { TileDeployer t = w.isRemote ? null : at(w, pos); if (t != null) t.lock(w.isBlockPowered(pos)); }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); signal(w, pos); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { super.neighborChanged(s, w, pos, b, from); signal(w, pos); }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileDeployer t = w.isRemote ? null : at(w, pos);
        if (t != null) t.dropAll();
        super.breakBlock(w, pos, s);
    }
}
