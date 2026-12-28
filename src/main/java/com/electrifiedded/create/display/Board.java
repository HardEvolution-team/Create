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

/** The upper left block of a board holds its lines. */
public class Board extends TileKinetic {
    public boolean isMain;
    public int wide = 1, high = 1;
    private EnumDyeColor[] colors = new EnumDyeColor[2];
    private boolean[] glows = new boolean[2], byHand = new boolean[2];
    @Nullable private List<FlapRow> rows;

    @Override protected float minimumSpeed() { return 30; }
    private EnumFacing left() { return rotorState().getValue(ModernProps.FACING4).rotateY(); }

    private void measure() {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockBoard)) return;
        EnumFacing left = left();
        boolean m = !BlockBoard.alike(world, pos.offset(left), s) && !BlockBoard.joins(world, pos, s, EnumFacing.UP);
        int x = 1, y = 1;
        if (m) {
            while (x < 32 && BlockBoard.alike(world, pos.offset(left.getOpposite(), x), s)) x++;
            while (y < 32 && BlockBoard.joins(world, pos.down(y - 1), s, EnumFacing.DOWN)) y++;
        }
        if (m == isMain && x == wide && y == high) return;
        isMain = m;
        if (y != high) { colors = Arrays.copyOf(colors, y * 2); glows = Arrays.copyOf(glows, y * 2); }
        byHand = new boolean[y * 2];
        wide = x;
        high = y;
        rows = null;
        sync();
    }
    @Override protected void kineticTick() { super.kineticTick(); if ((world.getTotalWorldTime() + pos.hashCode()) % 10 == 0) measure(); }
    /** the block that holds the lines */
    @Nullable
    public Board main() {
        BlockPos p = pos;
        IBlockState s = rotorState();
        for (int i = 0; i < 64 && !isMain; i++) {
            Board b = BlockBoard.at(world, p);
            if (b == null) return null;
            if (b.isMain) return b;
            if (BlockBoard.alike(world, p.offset(left()), s)) p = p.offset(left());
            else if (BlockBoard.joins(world, p, s, EnumFacing.UP)) p = p.up();
            else return null;
        }
        return isMain ? this : null;
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        if (!isMain || speed() == 0 || !fastEnough()) return;
        int n = 0;
        for (FlapRow r : rows()) for (FlapRow.Part p : r.parts) n += p.tick(Math.abs(speed()) > 128, world.rand);
        if (n == 0) return;
        BlockPos m = pos.offset(left().getOpposite(), wide / 2).down(high / 2);
        world.playSound(m.getX() + .5, m.getY() + .5, m.getZ() + .5, com.electrifiedded.create.display.Displays.FLAPS, SoundCategory.BLOCKS, MathHelper.clamp(n / 20f, .25f, 1.5f) * .3f, .56f, false);
        world.playSound(m.getX() + .5, m.getY() + .5, m.getZ() + .5, SoundEvents.BLOCK_STONE_HIT, SoundCategory.BLOCKS, .35f * MathHelper.clamp(n / 40f, .25f, 1), 1.95f, false);
    }

    public int fit(int gaps) { return (int) ((wide * 16f - 2 - 4 * gaps) / 3.5f); }
    public List<FlapRow> rows() {
        if (rows == null) { rows = new ArrayList<>(); for (int i = 0; i < high * 2; i++) rows.add(new FlapRow(fit(0))); }
        return rows;
    }
    /** null = empty it and let links write here again */
    public void write(int line, @Nullable ITextComponent t) {
        if (line < 0 || line >= rows().size()) return;
        FlapRow r = rows().get(line);
        if (!r.is("Default")) r.plain(fit(0));
        byHand[line] = t != null;
        r.parts.get(0).text(t == null ? new TextComponentString("") : t);
        sync();
    }
    boolean taken(int line) { return line < byHand.length && byHand[line]; }
    public void dye(int line, EnumDyeColor c) { colors[line] = c == EnumDyeColor.WHITE ? null : c; world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, 1, 1); sync(); }
    void glow(int line) { glows[line] = true; world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, 1, 1.2f); sync(); }
    public int color(int line) { return line >= colors.length || colors[line] == null ? 0xFFD3C6BA : 0xFF000000 | Displays.INK[colors[line].getMetadata()]; }
    public boolean glows(int line) { return line < glows.length && glows[line]; }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        if (!isMain) return super.getRenderBoundingBox();
        BlockPos o = pos.offset(left().getOpposite(), wide - 1).down(high - 1);
        return new AxisAlignedBB(pos).union(new AxisAlignedBB(o)).grow(.5);
    }
    private NBTTagCompound put(NBTTagCompound t, boolean client) {
        t.setBoolean("Controller", isMain);
        t.setInteger("XSize", wide);
        t.setInteger("YSize", high);
        for (int i = 0; i < high * 2; i++) {
            if (byHand[i]) t.setBoolean("CustomLine" + i, true);
            if (glows[i]) t.setBoolean("GlowingLine" + i, true);
            if (colors[i] != null) t.setString("Dye" + i, colors[i].getName());
            if (isMain) t.setTag("Display" + i, rows().get(i).write(client));
        }
        return t;
    }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { return put(super.writeToNBT(t), false); }
    @Override public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() { return new net.minecraft.network.play.server.SPacketUpdateTileEntity(pos, 0, put(super.writeToNBT(new NBTTagCompound()), true)); }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        int x = MathHelper.clamp(t.getInteger("XSize"), 1, 32), y = MathHelper.clamp(t.getInteger("YSize"), 1, 32);
        if (x != wide || y != high || isMain != t.getBoolean("Controller")) rows = null;
        isMain = t.getBoolean("Controller");
        wide = x;
        high = y;
        byHand = new boolean[y * 2];
        glows = new boolean[y * 2];
        colors = new EnumDyeColor[y * 2];
        for (int i = 0; i < y * 2; i++) {
            byHand[i] = t.hasKey("CustomLine" + i);
            glows[i] = t.hasKey("GlowingLine" + i);
            for (EnumDyeColor c : EnumDyeColor.values()) if (c.getName().equals(t.getString("Dye" + i))) colors[i] = c;
            if (isMain && t.hasKey("Display" + i)) rows().get(i).read(t.getCompoundTag("Display" + i));
        }
    }

    /** as the goal of a display link */
    static final class Target extends DisplayTarget {
        @Nullable private static Board of(Readout r) { TileEntity t = r.target(); return t instanceof Board ? ((Board) t).main() : null; }
        @Override public boolean flaps() { return true; }
        @Override public int rows(Readout r) { Board b = of(r); return b == null ? 1 : b.high * 2; }
        @Override public int columns(Readout r) { Board b = of(r); return b == null ? 1 : b.fit(0); }
        @Override
        public void accept(int line, List<List<ITextComponent>> text, Readout r, DisplaySource from) {
            Board b = of(r);
            if (b == null || b.speed() == 0 || !b.fastEnough()) return;
            for (int i = 0; i + line < b.rows().size(); i++) {
                int n = i + line;
                if (i == 0) reserve(n, b, r);
                else if (reserved(n, b, r)) break;
                if (b.taken(n)) { if (i > 0) break; continue; }
                FlapRow row = b.rows().get(n);
                if (i >= text.size()) { if (from.oneLine()) break; b.write(n, null); continue; }
                from.lay(r, row, b::fit, i);
                List<ITextComponent> l = text.get(i);
                for (int k = 0; k < row.parts.size() && k < l.size(); k++) row.parts.get(k).text(l.get(k));
            }
            b.sync();
        }
        @Override
        public AxisAlignedBB bounds(World w, BlockPos p) {
            Board t = BlockBoard.at(w, p), b = t == null ? null : t.main();
            if (b == null) return super.bounds(w, p);
            return super.bounds(w, b.pos).union(super.bounds(w, b.pos.offset(b.left().getOpposite(), b.wide - 1).down(b.high - 1)));
        }
    }
}
