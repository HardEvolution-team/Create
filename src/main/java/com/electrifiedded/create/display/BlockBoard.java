/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.display;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.display.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** The split-flap board: any rectangle of them is one board with two lines to a block. Meshes like a small cogwheel. */
public class BlockBoard extends BlockKinetic {
    public static final PropertyBool UP = PropertyBool.create("up"), DOWN = PropertyBool.create("down");
    private static final AxisAlignedBB BOX = box(0, 0, 3, 16, 16, 13);

    public BlockBoard(ModernSpec s) {
        super(s, Board::new, ModernProps.FACING4, UP, DOWN);
        derived(UP, DOWN);
        shape(b -> ModernShapes.fromSouth(BOX, b.getValue(ModernProps.FACING4)));
    }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos p, IBlockState s, EnumFacing side) { return false; }
    @Override public Cog cog(IBlockState s) { return Cog.SMALL; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        IBlockState on = w.getBlockState(p.offset(side.getOpposite()));
        return getDefaultState().withProperty(ModernProps.FACING4, on.getBlock() == this && !e.isSneaking() ? on.getValue(ModernProps.FACING4) : e.getHorizontalFacing().getOpposite());
    }

    static boolean alike(IBlockAccess w, BlockPos p, IBlockState s) { IBlockState o = w.getBlockState(p); return o.getBlock() == s.getBlock() && o.getValue(ModernProps.FACING4) == s.getValue(ModernProps.FACING4); }
    /** the row above or below is as long as this one */
    static boolean joins(IBlockAccess w, BlockPos p, IBlockState s, EnumFacing to) {
        if (!alike(w, p.offset(to), s)) return false;
        EnumFacing left = s.getValue(ModernProps.FACING4).rotateY();
        for (EnumFacing d : new EnumFacing[]{left, left.getOpposite()})
            for (int i = 1; i < 64; i++) {
                boolean a = alike(w, p.offset(d, i), s), b = alike(w, p.offset(d, i).offset(to), s);
                if (a != b) return false;
                if (!a) break;
            }
        return true;
    }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { return s.withProperty(UP, joins(w, p, s, EnumFacing.UP)).withProperty(DOWN, joins(w, p, s, EnumFacing.DOWN)); }

    @Nullable public static Board at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Board ? (Board) t : null; }

    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack h = e.getHeldItem(hand);
        Board t = at(w, p), b = t == null ? null : t.main();
        if (e.isSneaking() || b == null || !e.capabilities.allowEdit || hand != EnumHand.MAIN_HAND && h.isEmpty()) return false;
        int line = MathHelper.clamp((int) Math.floor(2 * (b.getPos().getY() - p.getY() - hy + 1)), 0, b.high * 2 - 1);
        if (h.isEmpty()) { if (!b.fastEnough() || b.speed() == 0) return false; if (!w.isRemote) b.write(line, null); return true; }
        Optional<EnumDyeColor> dye = net.minecraftforge.oredict.DyeUtils.colorFromStack(h);
        boolean clip = h.getItem() == Item.getItemFromBlock(AllContent.CLIPBOARD), name = h.getItem() == Items.NAME_TAG && h.hasDisplayName();
        if (h.getItem() == Items.GLOWSTONE_DUST) { if (!w.isRemote) b.glow(line); return true; }
        if (!clip && !name && !dye.isPresent() || !dye.isPresent() && (!b.fastEnough() || b.speed() == 0)) return false;
        if (w.isRemote) return true;
        if (dye.isPresent()) b.dye(line, dye.get());
        else if (name) b.write(line, new TextComponentString(h.getDisplayName()));
        else for (String l : com.electrifiedded.create.equipment.Clipboard.lines(h)) b.write(line++, new TextComponentString(l));
        return true;
    }
}
