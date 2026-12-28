/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.steam;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.fluids.BlockTank;
import com.electrifiedded.create.fluids.TileTank;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;


/** What a tank does with steam engines or whistles on it. Held by the tile in the corner. */
public final class Boiler {
    private static final int RATE = 5, WATER_PER_LEVEL = 10, MAX = 18;
    private int gathered, untilSample, at;
    private final float[] supply = new float[10];
    public float water;
    /** blaze burners below; without any, {@link #passive} tells of fire, magma or lava */
    public int heat, engines, whistles;
    public boolean passive;
    private boolean recount = true;
    /** client */
    private float dial, dialBefore;
    public final boolean[] covered = new boolean[4];

    public boolean isActive() { return engines + whistles > 0; }
    public boolean isHot() { return passive || heat > 0; }
    /** engines, whistles or the tank itself changed */
    public void recount() { recount = true; }
    public void clear() { water = 0; heat = engines = whistles = gathered = 0; passive = false; Arrays.fill(supply, 0); recount = true; }

    private static int size(TileTank t) { return t.width * t.width * t.length; }
    private int bySize(int blocks) { return Math.min(MAX, blocks / 4); }
    private int byWater() { return Math.min(MAX, MathHelper.ceil(water) / WATER_PER_LEVEL); }
    private int level(int blocks) { return Math.min(heat, Math.min(byWater(), bySize(blocks))); }
    private boolean idles(int blocks) { return passive && bySize(blocks) > 0 && byWater() > 0; }
    /** 0..1 for each engine */
    public float efficiency(TileTank t) {
        int n = size(t);
        if (engines == 0) return 0;
        if (idles(n)) return 1 / 8f / engines;
        return Math.min(1, (float) level(n) / engines);
    }

    /** @return true if the clients have to know */
    public boolean serverTick(TileTank t) {
        boolean changed = false;
        if (recount) { recount = false; changed = count(t); }
        if (!isActive()) return changed;
        if (t.getWorld().getTotalWorldTime() % 10 == 0) changed |= warm(t);
        if (--untilSample > 0) return changed;
        untilSample = RATE;
        supply[at] = gathered / (float) RATE;
        gathered = 0;
        at = (at + 1) % supply.length;
        float now = 0;
        for (float f : supply) now = Math.max(now, f);
        if (t instanceof TileTank.Creative) now = WATER_PER_LEVEL * 20;
        changed |= now != water;
        water = now;
        if (engines > 0 && level(size(t)) >= MAX) com.electrifiedded.create.AllAwards.give(t, "steam_engine_maxed");
        return changed;
    }

    private boolean count(TileTank t) {
        World w = t.getWorld();
        int e = 0, h = 0;
        java.util.Set<Integer> tones = new java.util.HashSet<>();
        for (BlockPos p : BlockPos.getAllInBox(t.getPos(), t.getPos().add(t.width - 1, t.length - 1, t.width - 1)))
            for (EnumFacing f : EnumFacing.VALUES) {
                IBlockState s = w.getBlockState(p.offset(f));
                if (s.getBlock() instanceof BlockSteamEngine && BlockSteamEngine.out(s) == f) e++;
                if (s.getBlock() instanceof BlockWhistle && BlockWhistle.holder(s) == f.getOpposite()) { h++; net.minecraft.tileentity.TileEntity k = w.getTileEntity(p.offset(f)); if (k instanceof TileWhistle) tones.add(((TileWhistle) k).size.ordinal() * 100 + ((TileWhistle) k).pitch); }
            }
        boolean changed = e != engines || h != whistles, was = isActive();
        engines = e;
        whistles = h;
        if (tones.size() >= 12) com.electrifiedded.create.AllAwards.give(t, "pipe_organ");
        if (!was && isActive()) t.window = false;
        if (was && !isActive()) clearSupply();
        return warm(t) | changed;
    }
    private void clearSupply() { water = 0; gathered = 0; Arrays.fill(supply, 0); }

    private boolean warm(TileTank t) {
        int h = 0;
        boolean some = false;
        BlockPos low = t.getPos().down();
        for (BlockPos p : BlockPos.getAllInBox(low, low.add(t.width - 1, 0, t.width - 1))) {
            int n = heatOf(t.getWorld(), p);
            if (n == 0) some = true; else if (n > 0) h += n;
        }
        some &= h == 0;
        boolean changed = h != heat || some != passive;
        heat = h;
        passive = some;
        return changed;
    }
    /** -1 = cold, 0 = a little */
    private static int heatOf(World w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        if (s.getBlock() instanceof com.electrifiedded.archaiclib.modern.recipe.IHeater) return ((com.electrifiedded.archaiclib.modern.recipe.IHeater) s.getBlock()).heat(w, p, s) - 1;
        Block b = s.getBlock();
        return b == Blocks.FIRE || b == Blocks.MAGMA || s.getMaterial() == net.minecraft.block.material.Material.LAVA ? 0 : -1;
    }

    /** @return how much of the water it swallows: all */
    public int pour(net.minecraftforge.fluids.FluidStack f, boolean really) {
        if (f == null || f.getFluid() != net.minecraftforge.fluids.FluidRegistry.WATER) return 0;
        if (really) gathered += f.amount;
        return f.amount;
    }

    public void clientTick(TileTank t) {
        int most = bySize(size(t));
        float to = idles(size(t)) ? 1 / 8f : most == 0 ? 0 : (float) level(size(t)) / most;
        dialBefore = dial;
        dial += (to - dial) * .125f;
        World w = t.getWorld();
        if (w.getTotalWorldTime() % 10 != 0) return;
        for (EnumFacing d : EnumFacing.HORIZONTALS) {
            boolean c = false;
            // the one or two blocks before the middle of this side
            for (int i = (t.width - 1) / 2; i <= t.width / 2; i++) {
                int far = d.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? t.width : -1;
                BlockPos p = d.getAxis() == Axis.X ? t.getPos().add(far, 0, i) : t.getPos().add(i, 0, far);
                c |= w.getBlockState(p).getCollisionBoundingBox(w, p) != null;
            }
            covered[d.getHorizontalIndex()] = c;
        }
    }
    public float dial(float partial) { return dialBefore + (dial - dialBefore) * partial; }

    // ---- displays ----

    /** size, water, heat, what it gives */
    public int[] levels(TileTank t) { int n = size(t); return new int[]{bySize(n), byWater(), passive ? 1 : heat, level(n)}; }
    public String stateKey(TileTank t) { int n = size(t), now = level(n); return idles(n) ? "boiler.passive" : now == 0 ? "boiler.idle" : now == MAX ? "boiler.max_lvl" : "boiler.lvl"; }

    // ---- goggles ----

    public void goggles(TileTank t, List<String> l) {
        int n = size(t), s = bySize(n), wa = byWater(), h = passive ? 1 : heat, now = level(n);
        int low = Math.min(h, Math.min(s, wa)), high = Math.max(h, Math.max(s, wa));
        String st = idles(n) ? "boiler.passive" : now == 0 ? "boiler.idle" : now == MAX ? "boiler.max_lvl" : "boiler.lvl";
        KineticText.line(l, 0, KineticText.tr("boiler.status", TextFormatting.GREEN + KineticText.tr(st, now)));
        bar(l, "size", s, low, high);
        bar(l, "water", wa, low, high);
        bar(l, "heat", h, low, high);
        if (engines == 0) return;
        l.add("");
        if (s > 0 && wa == 0 && h > 0) {
            KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr("boiler.water_input_rate"));
            String mb = KineticText.tr("generic.unit.millibuckets");
            KineticText.line(l, 1, TextFormatting.BLUE + KineticText.number(water) + mb + TextFormatting.GRAY + " / " + TextFormatting.DARK_GRAY + KineticText.tr("boiler.per_tick", WATER_PER_LEVEL + mb));
            return;
        }
        double su = efficiency(t) * 16 * Math.max(now, engines) * StressValues.capacityOf(AllContent.STEAM_ENGINE);
        KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr("tooltip.capacityProvided"));
        KineticText.line(l, 1, TextFormatting.AQUA + KineticText.su(su) + " " + TextFormatting.DARK_GRAY + (engines == 1 ? KineticText.tr("boiler.via_one_engine") : KineticText.tr("boiler.via_engines", engines)));
    }
    private static String bars(int n, TextFormatting f) { return n <= 0 ? "" : f + String.join("", Collections.nCopies(n, "|")); }
    private static void bar(List<String> l, String what, int n, int low, int high) {
        KineticText.line(l, 1, TextFormatting.GRAY + KineticText.tr("boiler." + what) + TextFormatting.DARK_GRAY + KineticText.tr("boiler." + what + "_dots")
                + bars(low - 1, TextFormatting.DARK_GREEN) + bars(Math.min(1, low), TextFormatting.GREEN) + bars(n - low, TextFormatting.DARK_GREEN)
                + bars(high - n, TextFormatting.DARK_RED) + bars(Math.min(MAX - high, (high / 5 + 1) * 5 - high), TextFormatting.DARK_GRAY));
    }

    public NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setFloat("Supply", water);
        t.setInteger("ActiveHeat", heat);
        t.setBoolean("PassiveHeat", passive);
        t.setInteger("Engines", engines);
        t.setInteger("Whistles", whistles);
        return t;
    }
    public void read(NBTTagCompound t) {
        water = t.getFloat("Supply");
        heat = t.getInteger("ActiveHeat");
        passive = t.getBoolean("PassiveHeat");
        engines = t.getInteger("Engines");
        whistles = t.getInteger("Whistles");
        Arrays.fill(supply, water);
        recount = true;
    }
}
