/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Sails of a windmill in all colours; without a colour: the bare frame. */
public class BlockSail extends ModernBlock {
    private static final AxisAlignedBB SAIL = box(0, 5, 0, 16, 10, 16), FRAME = box(0, 5, 0, 16, 9, 16);
    @Nullable public final EnumDyeColor color;

    public BlockSail(ModernSpec s, @Nullable EnumDyeColor c) {
        super(s, ModernProps.FACING6);
        color = c;
        shape(b -> ModernShapes.towards(c == null ? FRAME : SAIL, b.getValue(ModernProps.FACING6)));
    }

    /** wool does as well */
    public static boolean catchesWind(IBlockState s) { return s.getBlock() instanceof BlockSail || s.getBlock() == Blocks.WOOL; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing f = p == null ? side : EnumFacing.getDirectionFromEntityLiving(pos, p);
        return getDefaultState().withProperty(ModernProps.FACING6, p != null && p.isSneaking() ? f.getOpposite() : f);
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack i = p.getHeldItem(hand);
        if (i.getItem() instanceof ItemShears && color != null) {
            if (w.isRemote) return true;
            i.damageItem(1, p);
            w.playSound(null, pos, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS, 1, 1);
            if (!p.capabilities.isCreativeMode) spawnAsEntity(w, pos, new ItemStack(Blocks.WOOL, 1, color.getMetadata()));
            w.setBlockState(pos, AllContent.SAIL_FRAME.getDefaultState().withProperty(ModernProps.FACING6, s.getValue(ModernProps.FACING6)));
            return true;
        }
        EnumDyeColor c = net.minecraftforge.oredict.DyeUtils.colorFromStack(i).orElse(null);
        if (c == null) return false;
        if (!w.isRemote) dye(w, pos, s, c);
        return true;
    }

    /** the one that was hit; if it has the colour already, all around it */
    private static void dye(World w, BlockPos pos, IBlockState s, EnumDyeColor c) {
        if (((BlockSail) s.getBlock()).color != c) { paint(w, pos, s, c); return; }
        EnumFacing f = s.getValue(ModernProps.FACING6);
        Set<BlockPos> seen = new HashSet<>(Collections.singleton(pos));
        Deque<BlockPos> q = new ArrayDeque<>(seen);
        for (int n = 0; n < 100 && !q.isEmpty(); n++) {
            BlockPos p = q.poll();
            for (EnumFacing d : EnumFacing.VALUES) {
                BlockPos o = p.offset(d);
                if (d.getAxis() == f.getAxis() || !w.isBlockLoaded(o)) continue;
                IBlockState t = w.getBlockState(o);
                if (!(t.getBlock() instanceof BlockSail) || t.getValue(ModernProps.FACING6) != f || !seen.add(o)) continue;
                paint(w, o, t, c);
                q.add(o);
            }
        }
    }
    private static void paint(World w, BlockPos p, IBlockState s, EnumDyeColor c) { if (((BlockSail) s.getBlock()).color != c) w.setBlockState(p, AllContent.SAILS.get(c).getDefaultState().withProperty(ModernProps.FACING6, s.getValue(ModernProps.FACING6))); }

    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(color == null ? AllContent.SAIL_FRAME : AllContent.SAILS.get(EnumDyeColor.WHITE)); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { return new ItemStack(getItemDropped(s, w.rand, 0)); }
    @Override public void onFallenUpon(World w, BlockPos pos, Entity e, float d) { super.onFallenUpon(w, pos, e, color == null ? d : 0); }
    @Override
    public void onLanded(World w, Entity e) {
        if (color == null || e.isSneaking() || e.motionY >= 0) { super.onLanded(w, e); return; }
        e.motionY *= e instanceof EntityLivingBase ? -.26 : -.2;
    }
}
