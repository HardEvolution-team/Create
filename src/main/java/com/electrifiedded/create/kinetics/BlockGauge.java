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

import java.util.Random;

/** Speedometer and stressometer. */
public class BlockGauge extends BlockKineticDual {
    private static final AxisAlignedBB CORE = box(1, 0, 1, 15, 14, 15);

    public BlockGauge(ModernSpec s, boolean stress) {
        super(s, stress ? TileGauge.Stress::new : TileGauge.Speed::new);
        shape(st -> {
            AxisAlignedBB b = ModernShapes.towards(CORE, st.getValue(ModernProps.FACING6));
            Axis a = rotorAxis(st);
            return b.grow(a == Axis.X ? 1 / 16d : 0, a == Axis.Y ? 1 / 16d : 0, a == Axis.Z ? 1 / 16d : 0);
        });
    }

    @Override protected EnumFacing placedFacing(BlockPos pos, EnumFacing side, EntityLivingBase p) { return side; }
    @Override protected boolean placedAlong(EntityLivingBase p) { return p != null && p.getHorizontalFacing().getAxis() != Axis.X; }

    /** on the end of a shaft it sits across the shaft, dial towards the player */
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        if (p == null || !shaftAt(w, pos, side.getOpposite())) return super.getStateForPlacement(w, pos, side, hx, hy, hz, meta, p);
        Vec3d l = p.getLookVec();
        boolean positive = EnumFacing.getFacingFromVector((float) l.x, (float) l.y, (float) l.z).getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        EnumFacing f = side.getAxis() == Axis.X ? positive ? EnumFacing.NORTH : EnumFacing.SOUTH : side.getAxis() == Axis.Z ? positive ? EnumFacing.WEST : EnumFacing.EAST : p.getHorizontalFacing().getOpposite();
        boolean along = side.getAxis() == Axis.X || side.getAxis() == Axis.Y && p.getHorizontalFacing().getAxis() == Axis.X;
        return getDefaultState().withProperty(ModernProps.FACING6, f).withProperty(ModernProps.ALONG_FIRST, along);
    }

    public boolean dialOn(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) {
        Axis r = rotorAxis(s);
        EnumFacing f = s.getValue(ModernProps.FACING6);
        if (side.getAxis() == Axis.Y || side == f.getOpposite() || side.getAxis() == r || r == Axis.Y && side != f) return false;
        BlockPos n = pos.offset(side);
        return !w.getBlockState(n).doesSideBlockRendering(w, n, side.getOpposite());
    }

    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override
    public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) {
        TileKinetic t = tileAt(w, pos);
        return t instanceof TileGauge ? MathHelper.ceil(MathHelper.clamp(((TileGauge) t).target() * 14, 0, 15)) : 0;
    }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState s, World w, BlockPos pos, Random r) {
        TileKinetic t = tileAt(w, pos);
        float v = t instanceof TileGauge ? ((TileGauge) t).target() : 0;
        if (v == 0) return;
        int c = ((TileGauge) t).color();
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            if (!dialOn(w, pos, s, f) || v <= 1 && r.nextInt(4) != 0) continue;
            for (int i = 0; i < (v > 1 ? 4 : 1); i++) {
                double a = r.nextDouble() * Math.PI * 2, x = Math.cos(a) * .3, y = Math.sin(a) * .3;
                // red 0 would be read as "default red"
                w.spawnParticle(EnumParticleTypes.REDSTONE, pos.getX() + .5 + f.getXOffset() * .55 + (f.getAxis() == Axis.Z ? x : 0), pos.getY() + .5 + y,
                        pos.getZ() + .5 + f.getZOffset() * .55 + (f.getAxis() == Axis.X ? x : 0), Math.max(.001, (c >> 16 & 255) / 255d), (c >> 8 & 255) / 255d, (c & 255) / 255d);
            }
        }
    }
}
