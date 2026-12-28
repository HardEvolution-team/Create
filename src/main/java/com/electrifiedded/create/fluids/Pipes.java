/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.create.AllContent;

/** What all blocks that fluid runs through do alike, and what shows at their ends. */
public final class Pipes {
    private Pipes() {}

    static void added(World w, BlockPos pos) { PipeGraph.schedule(w, pos); }
    static void ticked(World w, BlockPos pos, IBlockState s) { PipeGraph.changed(w, pos, s); }
    static void broken(World w, BlockPos pos, IBlockState s) { PipeGraph.changed(w, pos, s); }

    /** the axis of a pipe that can only be straight; null for others */
    @Nullable
    static Axis straight(IBlockState s) {
        Block b = s.getBlock();
        return b instanceof BlockGlassPipe ? s.getValue(ModernProps.AXIS) : b instanceof BlockSmartPipe ? BlockSmartPipe.pipeAxis(s) : b instanceof BlockValve ? BlockValve.pipeAxis(s) : null;
    }

    static boolean open(IBlockAccess w, BlockPos pos, EnumFacing d) { PipeFlow f = PipeGraph.at(w, pos); return f != null && f.opens(w.getBlockState(pos), d); }

    /** what stands at the end of a pipe */
    public enum End {
        NONE, CONNECTION, CONNECTOR, RIM, WHOLE_RIM, DRAIN, WHOLE_DRAIN
    }

    public static End end(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing d) {
        if (!open(w, pos, d)) return End.NONE;
        BlockPos p = pos.offset(d);
        IBlockState n = w.getBlockState(p);
        Block b = s.getBlock(), o = n.getBlock();
        boolean meets = open(w, p, d.getOpposite());
        boolean tank = !(PipeGraph.at(w, p) != null) && o != AllContent.HOSE_PULLEY && PipeGraph.handler(w, p, d.getOpposite()) != null;
        if (b instanceof BlockPipe) {
            if (o instanceof BlockPipe) return BlockPipe.straightAlong(w, pos) == d.getAxis() ? End.CONNECTION : End.CONNECTOR;
            if (meets && !(o instanceof BlockEncasedPipe) && !(o instanceof BlockGlassPipe)) return End.CONNECTOR;
            return tank ? End.WHOLE_DRAIN : End.WHOLE_RIM;
        }
        if (b instanceof BlockEncasedPipe) return tank ? End.WHOLE_DRAIN : End.NONE;
        if (b instanceof BlockPump) return tank ? End.WHOLE_DRAIN : End.NONE;
        if (o instanceof BlockPump && meets) return End.NONE;
        if (tank) return End.DRAIN;
        if (b instanceof BlockValve || o instanceof BlockPipe || o instanceof BlockValve && meets) return End.NONE;
        if (o instanceof BlockGlassPipe && meets) return b instanceof BlockGlassPipe ? End.NONE : End.RIM;
        return straight(n) == d.getAxis() ? End.NONE : End.RIM;
    }
}
