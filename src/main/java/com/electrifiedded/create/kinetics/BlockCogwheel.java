package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

public class BlockCogwheel extends BlockKinetic {
    private static final AxisAlignedBB POLE = box(5, 0, 5, 11, 16, 11);
    private final boolean large;
    private final AxisAlignedBB wheel;

    public BlockCogwheel(ModernSpec s, boolean large) {
        super(s, TileRelay::new, ModernProps.AXIS);
        this.large = large;
        wheel = large ? box(0, 6, 0, 16, 10, 16) : box(2, 6, 2, 14, 10, 14);
        AxisAlignedBB outline = wheel.union(POLE);
        turning();
        shape(st -> ModernShapes.along(outline, st.getValue(ModernProps.AXIS)));
    }

    @Override protected boolean fitsHere(World w, BlockPos pos, IBlockState s) { return fits(w, pos, s.getValue(ModernProps.AXIS), large); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        return large ? Encasing.use(w, pos, s, p, hand, AllContent.ANDESITE_ENCASED_LARGE_COGWHEEL, AllContent.BRASS_ENCASED_LARGE_COGWHEEL)
                : Encasing.use(w, pos, s, p, hand, AllContent.ANDESITE_ENCASED_COGWHEEL, AllContent.BRASS_ENCASED_COGWHEEL);
    }

    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { com.electrifiedded.create.decor.Bracket.drop(w, pos); super.breakBlock(w, pos, s); }
    /** a bracket comes off first */
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return com.electrifiedded.create.decor.Bracket.takeOff(w, pos, p) || super.wrenched(w, pos, s, p, side); }
    @Override public Cog cog(IBlockState s) { return large ? Cog.LARGE : Cog.SMALL; }

    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos pos, AxisAlignedBB area, List<AxisAlignedBB> out, @Nullable Entity e, boolean actual) {
        addCollisionBoxToList(pos, area, out, ModernShapes.along(POLE, s.getValue(ModernProps.AXIS)));
        addCollisionBoxToList(pos, area, out, ModernShapes.along(wheel, s.getValue(ModernProps.AXIS)));
    }

    /** wheels in neighbouring blocks must not cut into each other */
    public static boolean fits(World w, BlockPos pos, Axis axis, boolean large) {
        for (EnumFacing f : EnumFacing.VALUES) {
            if (f.getAxis() == axis) continue;
            IBlockState n = w.getBlockState(pos.offset(f));
            Cog c = IRotor.cogOf(n);
            if (c == Cog.NONE || ((IRotor) n.getBlock()).rotorAxis(n) == f.getAxis()) continue;
            if (c == Cog.LARGE || large) return false;
        }
        return true;
    }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase placer) {
        IBlockState d = getDefaultState();
        if (placer == null || !placer.isSneaking()) {
            IBlockState on = w.getBlockState(pos.offset(side.getOpposite()));
            if (IRotor.cogOf(on) == Cog.SMALL) return d.withProperty(ModernProps.AXIS, ((IRotor) on.getBlock()).rotorAxis(on));
            EnumFacing shaft = shaftSide(w, pos);
            if (shaft != null) return d.withProperty(ModernProps.AXIS, shaft.getAxis());
        }
        return d.withProperty(ModernProps.AXIS, side.getAxis());
    }
}
