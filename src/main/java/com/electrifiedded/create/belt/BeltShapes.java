/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.belt;

import com.electrifiedded.archaiclib.modern.block.ModernBlock;
import com.electrifiedded.archaiclib.modern.block.ModernShapes;
import com.electrifiedded.create.belt.BlockBelt.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.*;

/** Boxes of each belt state, made for south and turned. */
final class BeltShapes {
    private BeltShapes() {}
    private static final Map<IBlockState, List<AxisAlignedBB>> OUTLINE = new IdentityHashMap<>(), SOLID = new IdentityHashMap<>();

    static synchronized List<AxisAlignedBB> outline(IBlockState s) { return OUTLINE.computeIfAbsent(s, BeltShapes::make); }

    /** not higher than one step over the block, or nothing could walk onto a slope */
    static synchronized List<AxisAlignedBB> solid(IBlockState s) {
        return SOLID.computeIfAbsent(s, k -> {
            List<AxisAlignedBB> l = new ArrayList<>();
            for (AxisAlignedBB b : make(k)) l.add(new AxisAlignedBB(b.minX, Math.max(b.minY, 0), b.minZ, b.maxX, Math.min(b.maxY, 19 / 16d), b.maxZ));
            return l;
        });
    }

    private static List<AxisAlignedBB> make(IBlockState s) {
        EnumFacing f = s.getValue(BlockBelt.FACING);
        Slope slope = s.getValue(BlockBelt.SLOPE);
        Part part = s.getValue(BlockBelt.PART);
        boolean start = part == Part.START, end = part == Part.END, positive = f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        List<AxisAlignedBB> l = new ArrayList<>();
        switch (slope) {
            case VERTICAL: {
                boolean bottom = positive ? start : end, top = positive ? end : start;
                l.add(ModernBlock.box(1, bottom ? 1 : 0, 3, 15, top ? 15 : 16, 13));
                break;
            }
            case SIDEWAYS: l.add(ModernBlock.box(3, 1, start ? 1 : 0, 13, 15, end ? 15 : 16)); break;
            case HORIZONTAL: l.add(ModernBlock.box(1, 3, start ? 1 : 0, 15, 13, end ? 15 : 16)); break;
            default:
                // south half, north half: flat at the end of the belt
                for (int i = 0; i < 16; i++) {
                    boolean south = i < 8;
                    if (south ? end : start) continue;
                    int y = slope == Slope.UPWARD ? 10 - i : i - 5;
                    l.add(ModernBlock.box(1, y, 15 - i, 15, y + 11, 16 - i));
                }
                if (end) l.add(ModernBlock.box(1, 3, 8, 15, 13, 15));
                if (start) l.add(ModernBlock.box(1, 3, 1, 15, 13, 8));
        }
        if (s.getValue(BlockBelt.CASING) != Casing.NONE && slope != Slope.VERTICAL && slope != Slope.SIDEWAYS) {
            boolean up = slope == Slope.UPWARD;
            if (slope == Slope.HORIZONTAL || (up ? start : end)) l.add(ModernBlock.box(0, 0, 0, 16, 11, 16));
            else l.add(up ? ModernBlock.box(0, 0, 5, 16, 11, 16) : ModernBlock.box(0, 0, 0, 16, 11, 11));
        }
        List<AxisAlignedBB> r = new ArrayList<>();
        for (AxisAlignedBB b : l) r.add(ModernShapes.fromSouth(b, f));
        return r;
    }
}
