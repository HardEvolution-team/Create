/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.belt.TileBelt;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import java.util.*;

/** A funnel above a belt or depot. Along a belt the way it runs decides between putting on and taking off. */
public class BlockBeltFunnel extends BlockFunnelBase {
    public enum Shape implements IStringSerializable {
        RETRACTED, EXTENDED, PUSHING, PULLING;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    private static final AxisAlignedBB BACK = box(2, -2, 14, 14, 14, 18);
    private static final Map<EnumFacing, List<AxisAlignedBB>> SHORT = around(BACK, box(0, -5, 8, 16, 16, 14)),
            LONG = around(BACK, box(3, -4, 10, 13, 13, 14), box(2, -4, 6, 14, 14, 10), box(0, -5, 0, 16, 16, 6)),
            ACROSS = around(BACK, box(1, 8, 12, 15, 15, 14), box(.1, 13, 7, 15.9, 15, 11), box(.1, 9, 8, 15.9, 13, 12), box(.1, 5, 9, 15.9, 9, 13), box(.1, 1, 10, 15.9, 5, 14), box(.1, -3, 11, 15.9, 1, 15));

    private final BlockFunnel parent;

    public BlockBeltFunnel(ModernSpec s, BlockFunnel parent) {
        super(s, ModernProps.FACING4, SHAPE, ModernProps.POWERED);
        this.parent = parent;
        parent.onBelt = this;
    }

    static Shape shapeAt(World w, BlockPos pos, EnumFacing f, boolean extracting) {
        IBlockState b = w.getBlockState(pos.down());
        if (b.getBlock() instanceof BlockBelt && b.getValue(BlockBelt.FACING).getAxis() == f.getAxis()) return Shape.RETRACTED;
        return extracting ? Shape.PUSHING : Shape.PULLING;
    }

    @Override public boolean brass() { return parent.brass(); }
    @Override public EnumFacing mouth(IBlockState s) { return s.getValue(ModernProps.FACING4); }
    @Override boolean itemsEnter(IBlockState s) { return s.getValue(SHAPE) == Shape.PUSHING || s.getValue(SHAPE) == Shape.PULLING; }
    @Override
    List<AxisAlignedBB> boxes(IBlockState s) {
        Shape h = s.getValue(SHAPE);
        return (h == Shape.RETRACTED ? SHORT : h == Shape.EXTENDED ? LONG : ACROSS).get(mouth(s));
    }

    @Override
    IBlockState fitting(World w, BlockPos pos, IBlockState s) {
        Shape h = s.getValue(SHAPE);
        if (!onCarrier(w, pos)) return parent.getDefaultState().withProperty(ModernProps.FACING6, mouth(s)).withProperty(BlockFunnel.EXTRACTING, h == Shape.PUSHING);
        Shape n = shapeAt(w, pos, mouth(s), h == Shape.PUSHING);
        // extended by hand
        return n == Shape.RETRACTED && h == Shape.EXTENDED ? s : s.withProperty(SHAPE, n);
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        Shape h = s.getValue(SHAPE), n;
        if (h == Shape.PULLING) n = Shape.PUSHING;
        else if (h == Shape.PUSHING) n = Shape.PULLING;
        else {
            TileBelt b = BlockBelt.at(w, pos.down());
            n = h == Shape.EXTENDED || b != null && !b.lineFlat() ? Shape.RETRACTED : Shape.EXTENDED;
        }
        if (n != h) w.setBlockState(pos, s.withProperty(SHAPE, n), 3);
        IBlockState o = w.getBlockState(pos.offset(mouth(s)));
        if (n == Shape.EXTENDED && o.getBlock() instanceof BlockBeltFunnel && o.getValue(SHAPE) == Shape.EXTENDED && mouth(o) == mouth(s).getOpposite()) com.electrifiedded.create.AllAwards.give(p, "belt_funnel_kiss");
        return true;
    }

    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(parent); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult r, World w, BlockPos pos, EntityPlayer p) { return new ItemStack(parent); }
}
