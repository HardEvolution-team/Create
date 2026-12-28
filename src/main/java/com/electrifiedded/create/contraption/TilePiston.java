/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKineticDual;
import com.electrifiedded.archaiclib.modern.value.ValueBoxes;
import com.electrifiedded.create.*;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.*;

public class TilePiston extends TileLinear {
    BlockPiston.State state = BlockPiston.State.RETRACTED;
    private int length;

    @Override protected EnumFacing way() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockPiston ? s.getValue(ModernProps.FACING6) : EnumFacing.UP; }
    @Override protected int range() { return length; }
    @Override protected int startOffset() { return moved != null && moved.contraption instanceof Moved ? ((Moved) moved.contraption).front : 0; }
    @Override protected Vec3d place(float o) { return new Vec3d(pos.offset(way())).add(new Vec3d(way().getDirectionVec()).scale(o)); }
    @Override protected float velocity() { EnumFacing f = way(); return super.velocity() * (f.getAxis() == EnumFacing.Axis.Z ? 1 : -1) * f.getAxisDirection().getOffset(); }
    @Nullable @Override protected Vec3d spot(EnumFacing side) {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockPiston) || side.getAxis() == way().getAxis() || side.getAxis() == ((BlockKineticDual) s.getBlock()).rotorAxis(s)) return null;
        return ValueBoxes.onSide(side, 8, 8, 15.5).subtract(new Vec3d(way().getDirectionVec()).scale(1 / 8d));
    }

    void become(BlockPiston.State s) { if (state == s) return; state = s; sync(); }
    /** its rod was broken */
    void cutOff() { offset = 0; become(BlockPiston.State.RETRACTED); sync(); }

    @Override
    protected void assemble() throws AssemblyException {
        if (!(rotorState().getBlock() instanceof BlockPiston)) return;
        float v = velocity();
        Moved c = new Moved(way());
        if (!c.assemble(world, pos, v < 0)) return;
        float to = c.front + Math.signum(v) * .5f;
        if (to <= 0 || to >= c.length) return;
        EnumFacing go = v > 0 ? way() : way().getOpposite();
        if (c.blocked(world, c.anchor.offset(way(), c.front).offset(go), go)) return;
        length = c.length;
        offset = before = c.front;
        c.removeFrom(world, BlockPos.ORIGIN.offset(way(), c.front));
        launch(c, pos);
    }

    @Override protected void putBack() { if (!isInvalid()) become(BlockPiston.State.EXTENDED); }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("ExtensionLength", length); t.setInteger("State", state.ordinal()); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { length = t.getInteger("ExtensionLength"); state = BlockPiston.State.values()[MathHelper.clamp(t.getInteger("State"), 0, 2)]; super.readFromNBT(t); }
    @Override public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) { BlockPiston.State was = state; super.onDataPacket(m, p); if (was != state) world.markBlockRangeForRenderUpdate(pos, pos); }

    /** head and poles are its first blocks; local coordinates are those of the drawn-in piston */
    public static class Moved extends Contraption {
        private EnumFacing out = EnumFacing.UP;
        int front, length;
        private boolean back;
        private final Set<BlockPos> rod = new HashSet<>();
        public Moved() {}
        Moved(EnumFacing f) { out = f; }

        @Override public String kindId() { return "create:piston"; }
        @Override public boolean translates() { return true; }
        @Override protected boolean isAnchor(BlockPos p) { return rod.contains(p); }
        @Override public BlockPos local(BlockPos p) { return p.subtract(anchor).offset(out, -front); }

        boolean assemble(World w, BlockPos piston, boolean back) throws AssemblyException {
            this.back = back;
            IBlockState body = w.getBlockState(piston);
            Map<BlockPos, IBlockState> l = new LinkedHashMap<>();
            IBlockState pole = AllContent.PISTON_POLE.getDefaultState().withProperty(ModernProps.FACING6, out);
            if (BlockPiston.stateAt(w, piston) == BlockPiston.State.EXTENDED) {
                for (BlockPos p = piston.offset(out); ; p = p.offset(out)) {
                    IBlockState s = w.getBlockState(p);
                    boolean head = BlockPiston.isHead(s, out);
                    if (!head && !BlockPiston.isPole(s, out.getAxis())) break;
                    l.put(p, head ? s : pole);
                    if (++front > CreateConfig.pistonPoles) throw new AssemblyException("tooManyPistonPoles", CreateConfig.pistonPoles);
                    if (head) break;
                }
            }
            l.put(piston, front > 0 ? pole : AllContent.PISTON_HEAD.getDefaultState().withProperty(ModernProps.FACING6, out).withProperty(BlockPiston.Head.TYPE, ((BlockPiston) body.getBlock()).sticky ? BlockPiston.Head.Type.STICKY : BlockPiston.Head.Type.NORMAL));
            length = front;
            for (BlockPos p = piston.offset(out.getOpposite()); BlockPiston.isPole(w.getBlockState(p), out.getAxis()); p = p.offset(out.getOpposite())) {
                l.put(p, pole);
                if (++length > CreateConfig.pistonPoles) throw new AssemblyException("tooManyPistonPoles", CreateConfig.pistonPoles);
            }
            if (length == 0) throw new AssemblyException("noPistonPoles");
            anchor = piston.offset(out);
            rod.addAll(l.keySet());
            for (Map.Entry<BlockPos, IBlockState> e : l.entrySet()) add(new MovedBlock(local(e.getKey()), e.getValue(), null));
            return search(w, anchor, back ? out.getOpposite() : out);
        }

        @Override
        protected boolean firstBlocks(World w, BlockPos p, @Nullable EnumFacing forced, Search q) throws AssemblyException {
            q.clear();
            if (back && !((BlockPiston) w.getBlockState(p.offset(out.getOpposite())).getBlock()).sticky) return true;
            for (int i = 0; i <= (back ? 0 : CreateConfig.chassisRange); i++) {
                BlockPos n = p.offset(out, i + front);
                if (w.isOutsideBuildHeight(n)) return true;
                if (!w.isBlockLoaded(n)) throw AssemblyException.unloaded(n);
                IBlockState s = w.getBlockState(n);
                if (!MoveRules.isNeeded(s, w, n) || MoveRules.isBrittle(s) && !(s.getBlock() instanceof BlockCarpet)) return true;
                if (BlockPiston.isHead(s, out.getOpposite())) return true;
                if (!MoveRules.isAllowed(s, w, n)) { if (back) return true; throw AssemblyException.unmovable(n, s); }
                if (back && s.getPushReaction() == EnumPushReaction.PUSH_ONLY) return true;
                q.add(n);
                if (MoveRules.isLoose(s, out)) return true;
            }
            return true;
        }

        private BlockPos piston() { return anchor.offset(out.getOpposite()); }
        @Nullable private TilePiston body(World w, BlockPos p) { TileEntity t = p.equals(piston()) ? w.getTileEntity(p) : null; return t instanceof TilePiston ? (TilePiston) t : null; }
        @Override protected boolean removesItself(World w, BlockPos p, IBlockState s, RawBlocks raw) { TilePiston t = body(w, p); if (t == null) return false; t.become(BlockPiston.State.MOVING); return true; }
        @Override
        protected boolean placesItself(World w, BlockPos p, IBlockState s, RawBlocks raw) {
            if (!p.equals(piston())) return false;
            TilePiston t = body(w, p);
            if (t != null && s.getBlock() instanceof BlockPiston.Head) t.become(BlockPiston.State.RETRACTED);
            return true;
        }
        @Override protected boolean passes(World w, BlockPos l, IBlockState there, EnumFacing to) { return blocks.get(l).state.getBlock() instanceof BlockPiston.Pole && BlockPiston.isPiston(there); }

        @Override protected void writeMore(NBTTagCompound t) { t.setInteger("InitialLength", front); t.setInteger("ExtensionLength", length); t.setInteger("Orientation", out.getIndex()); }
        @Override protected void readMore(NBTTagCompound t) { front = t.getInteger("InitialLength"); length = t.getInteger("ExtensionLength"); out = EnumFacing.byIndex(t.getInteger("Orientation")); }
    }
}
