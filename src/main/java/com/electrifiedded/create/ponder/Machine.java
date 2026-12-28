/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.archaiclib.modern.world.IRelayWorld;
import com.electrifiedded.create.contraption.*;
import com.electrifiedded.create.crafter.TileCrafter;
import com.electrifiedded.create.display.*;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.create.fluids.*;
import com.electrifiedded.create.kinetics.TileWaterWheel;
import com.electrifiedded.create.logistics.*;
import com.electrifiedded.create.packages.*;
import com.electrifiedded.create.packages.Shop;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.items.*;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;

/** What scenes do with a machine, whatever its tile is called here. */
public final class Machine {
    private final PonderWorld w;
    private final BlockPos p;
    @Nullable private final TileEntity t;
    Machine(PonderWorld w, BlockPos p) { this.w = w; this.p = p; t = w.tile(p); }

    /** both sides */
    private <T> void each(Class<T> k, Consumer<T> fn) { w.eachTile(p, x -> { if (k.isInstance(x)) fn.accept(k.cast(x)); }); }
    /** the one that works, and what is seen of it */
    private <T> void work(Class<T> k, Consumer<T> fn) { if (k.isInstance(t)) { fn.accept(k.cast(t)); relay(); } }
    private void relay() { if (t != null && t.getWorld() instanceof IRelayWorld) ((IRelayWorld) t.getWorld()).relay(t); }
    /** by its saved data */
    void data(Consumer<NBTTagCompound> fn) { w.eachTile(p, x -> { NBTTagCompound n = x.writeToNBT(new NBTTagCompound()); fn.accept(n); x.readFromNBT(n); }); }

    // ---- crafters ----
    public Machine getInventory() { return this; }
    public void insertItem(int slot, ItemStack s, boolean simulate) { work(TileCrafter.class, c -> c.slot.insertItem(0, s, false)); }
    public void setItem(int slot, ItemStack s) { insertItem(slot, s, false); }
    /** into all crafters that are one inventory */
    public void insertStacked(ItemStack s) {
        IItemHandler h = t == null ? null : t.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        if (h == null && t != null) for (EnumFacing f : EnumFacing.VALUES) if (h == null) h = t.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, f);
        if (h != null) ItemHandlerHelper.insertItemStacked(h, s.copy(), false);
    }
    public void checkCompletedRecipe(boolean now) { work(TileCrafter.class, c -> c.tryStart(now)); }
    public void ejectWholeGrid() { work(TileCrafter.class, TileCrafter::ejectAll); }
    void setScriptedResult(ItemStack s) { each(TileCrafter.class, c -> c.scripted = s.copy()); }

    // ---- machines ----
    public enum Mode { WORLD, BELT, BASIN }
    public Machine getPressingBehaviour() { return this; }
    public void start(Mode m) { data(n -> { n.setBoolean("Running", true); n.setInteger("Ticks", 0); n.setInteger("Mode", m.ordinal()); }); }
    public void startProcessingBasin() { data(n -> { n.setBoolean("Running", true); n.setInteger("Ticks", 0); }); }
    public void makePressingParticleEffect(Vec3d at, ItemStack s) { crumbs(at, s, .125, .125, 15); }
    public void makeCompactingParticleEffect(Vec3d at, ItemStack s) { crumbs(at, s, .175, .25, 20); }
    private void crumbs(Vec3d at, ItemStack s, double wide, double up, int n) {
        Refs.Bits b = Refs.Bits.item(s);
        Random r = w.client.rand;
        for (int i = 0; i < n; i++) b.at(w, at.x, at.y, at.z, (r.nextDouble() - .5) * 2 * wide, up, (r.nextDouble() - .5) * 2 * wide);
    }
    public void setMillInput(ItemStack s) { data(n -> { ItemStackHandler h = new ItemStackHandler(1); h.setStackInSlot(0, s.copy()); n.setTag("InputInventory", h.serializeNBT()); }); }
    /** the original counts twentieths of a degree */
    public void setAnimatedSpeed(float v) { each(BlockAttachedActor.Tile.class, a -> a.speed = v / 20); each(BlockRoller.Tile.class, a -> a.speed = v / 20); }
    public void setDisabled(boolean on) { data(n -> n.setBoolean("Disabled", on)); }
    public void applyMaterialIfValid(ItemStack s) {
        IBlockState b = com.electrifiedded.archaiclib.modern.world.ModernWoods.planks(s);
        if (b != null) data(n -> n.setTag("Material", NBTUtil.writeBlockState(new NBTTagCompound(), b)));
    }
    public void activateDeferred() { data(n -> n.setInteger("State", 1)); }
    public void onSpeedChanged(float was) { work(TileKinetic.class, k -> k.onSpeedChanged(was)); }
    public void flap(boolean inward) { TileEntity c = w.client.getTileEntity(p); if (c instanceof TileFunnel) c.receiveClientEvent(0, inward ? 1 : 0); }

    // ---- liquids ----
    public IFluidHandler fluids() {
        if (t instanceof TileTank) { TileTank b = ((TileTank) t).body(); return b == null ? EMPTY : b.tank; }
        if (t instanceof TileDrain) return ((TileDrain) t).tank;
        if (t instanceof com.electrifiedded.create.processing.TileBasin) return ((com.electrifiedded.create.processing.TileBasin) t).fluidIn;
        if (t != null) for (int i = 0; i < 7; i++) { IFluidHandler h = t.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, i == 0 ? null : EnumFacing.VALUES[i - 1]); if (h != null) return h; }
        return EMPTY;
    }
    private static final IFluidHandler EMPTY = net.minecraftforge.fluids.capability.templates.EmptyFluidHandler.INSTANCE;
    public Machine getTankInventory() { return this; }
    public void fill(FluidStack f, boolean really) { fluids().fill(f.copy(), true); relay(); }
    public void drain(int n, boolean really) { fluids().drain(n, true); relay(); }
    public void setContainedFluid(FluidStack f) { work(TileTank.class, k -> { TileTank b = k.body(); if (b != null) b.setEndless(f); }); }

    // ---- choices ----
    public void setFilter(EnumFacing side, ItemStack s) { each(TileBrassTunnel.class, b -> { FilterSlot f = b.filters[side.getHorizontalIndex()]; NBTTagCompound n = f.write(); n.setTag("Filter", s.writeToNBT(new NBTTagCompound())); f.read(n); }); }
    public void setChoice(int n) { each(TileBrassTunnel.class, b -> b.mode.set(n)); }

    // ---- packages ----
    public void hold(ItemStack box) { each(BlockPackager.Tile.class, b -> b.held = box); }
    public void pack(ItemStack box) { each(BlockPackager.Tile.class, b -> { b.ticks = 20; b.inward = false; b.held = box; }); }
    public void unpack(ItemStack box) { each(BlockPackager.Tile.class, b -> { b.ticks = 20; b.inward = true; b.unwrapped = box; }); }
    public void startAnimation(ItemStack box, boolean send) { work(PackagePort.Frog.class, f -> f.start(box.copy(), send)); }
    public void raise(boolean on) { each(PackagePort.Mail.class, m -> m.raised = on); }
    public void chain(BlockPos by, boolean on) {
        NBTTagCompound pos = NBTUtil.createPosTag(by);
        data(n -> {
            NBTTagList l = n.getTagList("Connections", 10), r = new NBTTagList();
            for (NBTBase b : l) if (!NBTUtil.getPosFromTag((NBTTagCompound) b).equals(by)) r.appendTag(b);
            if (on) r.appendTag(pos);
            n.setTag("Connections", r);
        });
    }
    /** boxes that go round a wheel leave on a chain */
    public void boxTransfer(BlockPos way) {
        work(ChainConveyor.Tile.class, c -> {
            for (ChainConveyor.Load l : c.loop) { l.at = 0; c.moving.computeIfAbsent(way, k -> new ArrayList<>()).add(l); }
            c.loop.clear();
        });
    }
    public void show(ItemStack s) { each(Shop.ClothTile.class, c -> c.items.add(s.copy())); }
    public void sell(ItemStack what, ItemStack price, EnumFacing front) {
        each(Shop.ClothTile.class, c -> {
            c.order = new Box.Order(new ArrayList<>(Collections.singletonList(new com.electrifiedded.archaiclib.modern.logistics.Stock.Entry(what.copy(), 1))));
            c.price = price.copy();
            c.amount = 1;
            c.facing = front;
        });
    }
    public void panel(int slot, Consumer<FactoryGauge.Panel> fn) { each(FactoryGauge.Tile.class, g -> fn.accept(g.panels[slot])); }
}
