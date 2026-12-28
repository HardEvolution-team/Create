/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.create.CreateConfig;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.electrifiedded.archaiclib.modern.multi.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;

/** A block of a tank up to 3x3 wide; the one in the corner holds all. */
public class TileTank extends TileModern implements IMultiTile, IGoggleInfo {
    /** ticks between two messages about the contents */
    private static final int RATE = 8;
    @Nullable private BlockPos origin;
    public int width = 1, length = 1;
    public boolean window = true;
    int light;
    /** has to look for others to join */
    boolean alone;
    private boolean dirty;
    private int cool, lastSignal, lastLevel = -1;
    private float level = -1, levelBefore;

    public final FluidTank tank = makeTank();
    /** in the tile of the corner */
    public final com.electrifiedded.create.steam.Boiler boiler = new com.electrifiedded.create.steam.Boiler();

    protected FluidTank makeTank() {
        return new FluidTank(perBlock()) { @Override protected void onContentsChanged() { contentsChanged(); } };
    }
    private static int perBlock() { return CreateConfig.tankCapacity * 1000; }

    protected void contentsChanged() { if (world != null && !world.isRemote) { dirty = true; markDirty(); } }
    public void setEndless(FluidStack f) {}

    public boolean isOrigin() { return origin == null || origin.equals(pos); }
    @Nullable public TileTank body() { return isOrigin() ? this : BlockTank.at(world, origin); }
    public float fill() { return tank.getCapacity() == 0 ? 0 : (float) tank.getFluidAmount() / tank.getCapacity(); }
    int signal() { return tank.getFluidAmount() == 0 ? 0 : MathHelper.floor(fill() * 14) + 1; }

    // ---- body ----

    @Override public BlockPos multiOrigin() { return origin == null ? pos : origin; }
    @Override public int multiWidth() { return width; }
    @Override public int multiLength() { return length; }
    @Override public int multiMaxWidth() { return 3; }
    @Override public int multiMaxLength() { return CreateConfig.tankHeight; }
    @Override public void multiJoin(BlockPos o, int w, int l) { origin = o.equals(pos) ? null : o; width = w; length = l; if (origin != null) tank.setFluid(null); sync(); }
    @Override public void multiLeave() { origin = null; width = length = 1; alone = true; boiler.clear(); setLight(0); lastLevel = -1; sync(); }
    @Override public void multiDone() { dirty = true; boiler.recount(); }
    @Override public void multiCopy(IMultiTile o) { window |= ((TileTank) o).window; }
    @Override public void multiRoom(int n) { tank.setCapacity(n * perBlock()); }
    @Nullable @Override public FluidStack multiFluid() { return isOrigin() ? tank.getFluid() : null; }
    @Override public int multiPerBlock() { return perBlock(); }
    @Override public void multiFill(FluidStack f) { tank.fill(f, true); }
    @Override public void multiClear() { tank.setFluid(null); }

    private void setLight(int n) {
        if (light == n) return;
        light = n;
        if (world != null) world.checkLight(pos);
        sync();
    }

    @Override
    protected void serverTick() {
        if (alone) {
            alone = false;
            if (isOrigin() && width == 1 && length == 1) MultiBlocks.form(this);
        }
        if (isOrigin() && boiler.serverTick(this)) sync();
        if (cool > 0) cool--;
        if (!dirty || cool > 0) return;
        dirty = false;
        cool = RATE;
        if (!isOrigin()) return;
        sync();
        FluidStack f = tank.getFluid();
        int n = f == null ? 0 : (int) (f.getFluid().getLuminosity(f) / 1.2f), high = f == null ? 0 : (int) (fill() * length) + 1, s = signal();
        if (s == lastSignal && lastLevel == n * 64 + high) return;
        boolean bright = lastLevel != n * 64 + high;
        lastSignal = s;
        lastLevel = n * 64 + high;
        for (BlockPos p : BlockPos.getAllInBox(pos, pos.add(width - 1, length - 1, width - 1))) {
            TileTank t = BlockTank.at(world, p);
            if (t == null) continue;
            if (bright) t.setLight(p.getY() - pos.getY() < high ? n : 0);
            world.updateComparatorOutputLevel(p, getBlockType());
        }
    }

    @Override
    protected void clientTick() {
        if (!isOrigin()) return;
        if (boiler.isActive()) boiler.clientTick(this);
        float to = fill();
        if (level < 0) level = to;
        levelBefore = level;
        level += (to - level) * .5f;
        if (Math.abs(to - level) < 1 / 512f) level = to;
    }
    public float level(float partial) { return level < 0 ? fill() : levelBefore + (level - levelBefore) * partial; }

    // ---- access ----

    /** what pipes see: always the tank of the corner */
    private final IFluidHandler access = new IFluidHandler() {
        private FluidTank t() { TileTank b = body(); return b == null ? EMPTY : b.tank; }
        @Override public net.minecraftforge.fluids.capability.IFluidTankProperties[] getTankProperties() { return t().getTankProperties(); }
        @Override public int fill(FluidStack f, boolean really) { TileTank b = body(); return b != null && b.boiler.isActive() ? b.boiler.pour(f, really) : t().fill(f, really); }
        @Override public FluidStack drain(FluidStack f, boolean really) { return boils() ? null : t().drain(f, really); }
        @Override public FluidStack drain(int n, boolean really) { return boils() ? null : t().drain(n, really); }
        private boolean boils() { TileTank b = body(); return b != null && b.boiler.isActive(); }
    };
    private static final FluidTank EMPTY = new FluidTank(0);

    @Override public boolean hasCapability(Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(Capability<T> c, @Nullable EnumFacing f) {
        if (c != CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return super.getCapability(c, f);
        TileTank b = body();
        // the same object for all blocks, so that a pipe with two ends at it counts it once
        return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(b == null ? access : b.access);
    }

    @Override public boolean addGoggleLines(List<String> l, boolean sneaking) { TileTank b = body(); if (b != null && b.boiler.isActive()) { b.boiler.goggles(b, l); return true; } return b != null && FluidText.contents(l, b.tank); }

    // ---- data ----

    @Override protected Object look() { return Arrays.asList(origin, width, length, window, light); }
    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        Object was = look();
        int l = light;
        super.onDataPacket(m, p);
        if (l != light) world.checkLight(pos);
        // the others show the windows of this one
        if (isOrigin() && !was.equals(look())) world.markBlockRangeForRenderUpdate(pos, pos.add(width - 1, length - 1, width - 1));
    }
    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos, pos.add(width, length, width)); }
    @Override public double getMaxRenderDistanceSquared() { return 128 * 128; }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        if (origin != null) t.setLong("Controller", origin.toLong());
        t.setInteger("Size", width);
        t.setInteger("Height", length);
        t.setBoolean("Window", window);
        t.setInteger("Luminosity", light);
        t.setBoolean("Uninitialized", alone);
        if (isOrigin()) t.setTag("Boiler", boiler.write());
        if (isOrigin()) t.setTag("TankContent", tank.writeToNBT(new NBTTagCompound()));
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        origin = t.hasKey("Controller") ? BlockPos.fromLong(t.getLong("Controller")) : null;
        width = MathHelper.clamp(t.getInteger("Size"), 1, 3);
        length = Math.max(1, t.getInteger("Height"));
        window = t.getBoolean("Window");
        light = t.getInteger("Luminosity");
        alone = t.getBoolean("Uninitialized");
        boiler.read(t.getCompoundTag("Boiler"));
        tank.setCapacity(origin == null ? width * width * length * perBlock() : perBlock());
        tank.setFluid(origin == null ? FluidStack.loadFluidStackFromNBT(t.getCompoundTag("TankContent")) : null);
    }

    /** gives without end and swallows everything */
    public static class Creative extends TileTank {
        @Override
        protected FluidTank makeTank() {
            return new FluidTank(perBlock()) {
                @Override protected void onContentsChanged() { contentsChanged(); }
                @Override public int fill(FluidStack f, boolean really) { return f == null ? 0 : f.amount; }
                @Override public FluidStack drain(FluidStack f, boolean really) { return super.drain(f, false); }
                @Override public FluidStack drain(int n, boolean really) { return super.drain(n, false); }
            };
        }
        @Override public void setEndless(FluidStack f) { tank.setFluid(new FluidStack(f, tank.getCapacity())); contentsChanged(); }
        @Override public void multiFill(FluidStack f) { setEndless(f); }
    }
}
