/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.crafter;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.recipe.ItemGrid;
import com.electrifiedded.create.AllRecipes;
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
import net.minecraft.inventory.InventoryCrafting;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

public class TileCrafter extends TileKinetic {
    public enum Phase { IDLE, ACCEPTING, ASSEMBLING, EXPORTING, WAITING, CRAFTING, INSERTING }

    public Phase phase = Phase.IDLE;
    public int left;
    public boolean covered;
    public ItemGrid grid = new ItemGrid();
    /** client: what the result was made of */
    public ItemGrid before = new ItemGrid();
    private boolean powered = true;
    /** crafters whose slots are one inventory, this one among them; the same set in each of them */
    private Set<BlockPos> group = new LinkedHashSet<>();

    public final ItemStackHandler slot = new ItemStackHandler(1) {
        @Override public int getSlotLimit(int s) { return 1; }
        @Override public ItemStack insertItem(int s, ItemStack st, boolean simulate) {
            if (phase != Phase.IDLE || covered) return st;
            ItemStack r = super.insertItem(s, st, simulate);
            if (!simulate && r.getCount() != st.getCount()) world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, .25f, .5f);
            return r;
        }
        @Override public ItemStack extractItem(int s, int n, boolean simulate) { return ItemStack.EMPTY; }
        @Override protected void onContentsChanged(int s) {
            if (world == null || world.isRemote) return;
            sync();
            if (phase == Phase.IDLE && !getStackInSlot(0).isEmpty()) tryStart(false);
        }
    };

    public boolean isIdle() { return phase == Phase.IDLE; }
    void cover(boolean on) { covered = on; sync(); if (on) tryStart(false); }
    private void phase(Phase p, int n) { phase = p; left = n; sync(); }
    public int step() { return speed() == 0 ? 0 : MathHelper.clamp((int) Math.abs(speed()), 4, 250); }
    @Nullable private TileCrafter next() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockCrafter ? BlockCrafter.next(world, pos, s) : null; }
    private List<TileCrafter> preceding() {
        List<TileCrafter> l = new ArrayList<>();
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockCrafter)) return l;
        for (EnumFacing f : EnumFacing.VALUES) {
            TileCrafter t = f.getAxis() == s.getValue(ModernProps.FACING4).getAxis() || f == BlockCrafter.target(s) ? null : BlockCrafter.at(world, pos.offset(f));
            if (t != null && t.next() == this) l.add(t);
        }
        return l;
    }
    /** null if they run in a circle */
    @Nullable
    private List<TileCrafter> chain() {
        Map<TileCrafter, TileCrafter> from = new LinkedHashMap<>();
        Deque<TileCrafter> todo = new ArrayDeque<>();
        from.put(this, null);
        todo.add(this);
        while (!todo.isEmpty()) {
            TileCrafter t = todo.poll(), n = t.next();
            List<TileCrafter> near = t.preceding();
            if (n != null) near.add(n);
            for (TileCrafter o : near) {
                if (o == from.get(t)) continue;
                if (from.containsKey(o)) return null;
                from.put(o, t);
                todo.add(o);
            }
        }
        return new ArrayList<>(from.keySet());
    }

    /** @param signal with a signal empty slots do not matter */
    /** what a scene lets it make */
    public ItemStack scripted = ItemStack.EMPTY;
    public void tryStart(boolean signal) {
        if (speed() == 0) return;
        List<TileCrafter> l = chain();
        if (l == null) return;
        boolean any = false;
        for (TileCrafter t : l) {
            if (t.phase != Phase.IDLE) return;
            boolean item = !t.slot.getStackInSlot(0).isEmpty();
            any |= item;
            if (!item && !t.covered && !signal) return;
        }
        if (any) for (TileCrafter t : l) t.begin();
    }
    private void begin() {
        phase(Phase.ACCEPTING, 0);
        grid = new ItemGrid(slot.getStackInSlot(0));
        slot.setStackInSlot(0, ItemStack.EMPTY);
        if (preceding().isEmpty()) phase(Phase.ASSEMBLING, 1);
    }

    @Override
    protected void kineticTick() {
        if (speed() != 0 && world.getTotalWorldTime() % 40 == 0) { com.electrifiedded.create.AllAwards.give(this, "mechanical_crafter"); if (Math.abs(speed()) < 5) com.electrifiedded.create.AllAwards.give(this, "crafter_lazy_000"); }
        boolean on = world.isBlockPowered(pos);
        if (on != powered) { powered = on; if (on && phase == Phase.IDLE) tryStart(true); }
        switch (phase) {
            case IDLE: if (world.getTotalWorldTime() % 20 == 0 && !slot.getStackInSlot(0).isEmpty()) tryStart(false); return;
            case INSERTING: insert(); return;
            case ACCEPTING: case WAITING: return;
            default:
        }
        int was = left;
        left -= step();
        if (phase == Phase.CRAFTING && left < 1000 && was >= 1000) { click(1, 2); world.playSound(null, pos, SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.BLOCKS, .125f, .75f); }
        if (left >= 0) { markDirty(); return; }
        left = 0;
        if (phase == Phase.ASSEMBLING) {
            if (next() != null) { phase(Phase.EXPORTING, grid.holdsNothing() ? 0 : 1000); return; }
            craft();
        } else if (phase == Phase.EXPORTING) export();
        else insert();
    }
    private void click(float volume, float pitch) { world.playSound(null, pos, SoundEvents.BLOCK_WOODEN_TRAPDOOR_OPEN, SoundCategory.BLOCKS, .25f * volume, pitch); }

    private void export() {
        TileCrafter n = next();
        if (n == null) { ejectAll(); return; }
        BlockCrafter.Pointing p = rotorState().getValue(BlockCrafter.POINTING);
        boolean empty = grid.holdsNothing();
        grid.addTo(n.grid, p.dx, p.dy);
        grid = new ItemGrid();
        if (!empty) click(1, n.grid.cells.size() / 16f + .5f);
        phase(Phase.WAITING, 0);
        n.sync();
        for (TileCrafter t : n.preceding()) if (t.phase != Phase.WAITING) return;
        n.phase(Phase.ASSEMBLING, 1);
    }
    private void craft() {
        InventoryCrafting v = grid.crafting();
        net.minecraft.item.crafting.IRecipe r = v == null ? null : AllRecipes.crafting(v, world);
        ItemStack out = r == null ? ItemStack.EMPTY : r.getCraftingResult(v);
        if (!scripted.isEmpty()) out = scripted.copy();
        if (out.isEmpty()) { ejectAll(); return; }
        ItemGrid done = new ItemGrid(out);
        int i = 1;
        if (r != null) for (ItemStack s : r.getRemainingItems(v)) if (!s.isEmpty()) done.cells.put(new ItemGrid.Cell(i++, 0), s);
        grid = done;
        phase(Phase.CRAFTING, 2000);
    }
    private void insert() {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockCrafter)) return;
        EnumFacing to = BlockCrafter.target(s);
        BlockPos p = pos.offset(to);
        if (!world.isBlockLoaded(p)) return;
        TileEntity t = world.getTileEntity(p);
        boolean line = t instanceof ISideInput && ((ISideInput) t).takesMoving(to);
        IItemHandler h = line ? null : ItemMoves.at(world, p, to.getOpposite());
        if (!line && h == null) { if (!(t instanceof ISideInput)) ejectAll(); else if (phase != Phase.INSERTING) phase(Phase.INSERTING, 0); return; }
        boolean moved = false;
        for (Iterator<Map.Entry<ItemGrid.Cell, ItemStack>> i = grid.cells.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<ItemGrid.Cell, ItemStack> e = i.next();
            ItemStack in = e.getValue(), rest = in.isEmpty() ? in : line ? ((ISideInput) t).slideIn(new Carried(in.copy()), to, false) : ItemHandlerHelper.insertItemStacked(h, in.copy(), false);
            moved |= rest.getCount() != in.getCount();
            if (rest.isEmpty()) i.remove(); else e.setValue(rest);
        }
        if (grid.cells.isEmpty()) ejectAll();
        else if (moved || phase != Phase.INSERTING) phase(Phase.INSERTING, 0);
    }

    /** everything falls out and all crafters of the chain start over */
    public void ejectAll() {
        List<TileCrafter> l = chain();
        for (TileCrafter t : l == null ? Collections.singletonList(this) : l) t.eject();
    }
    private void eject() {
        IBlockState s = rotorState();
        EnumFacing f = s.getBlock() instanceof BlockCrafter ? s.getValue(ModernProps.FACING4) : EnumFacing.UP;
        List<ItemStack> l = new ArrayList<>(grid.cells.values());
        l.add(slot.getStackInSlot(0));
        grid = new ItemGrid();
        phase(Phase.IDLE, 0);
        slot.setStackInSlot(0, ItemStack.EMPTY);
        for (ItemStack i : l) {
            if (i.isEmpty()) continue;
            net.minecraft.entity.item.EntityItem e = new net.minecraft.entity.item.EntityItem(world, pos.getX() + .5 + f.getXOffset() * .75, pos.getY() + .5, pos.getZ() + .5 + f.getZOffset() * .75, i.copy());
            e.setDefaultPickupDelay();
            world.spawnEntity(e);
        }
    }

    // ---- one inventory out of several ----

    private Set<BlockPos> group() { if (group.isEmpty()) group.add(pos); return group; }
    public boolean joined(BlockPos o) { return !o.equals(pos) && group.contains(o); }
    void toggle(TileCrafter o) {
        if (!joined(o.pos)) {
            Set<BlockPos> all = new LinkedHashSet<>(group());
            all.addAll(o.group());
            spread(all);
            return;
        }
        // cut between the two: what hangs on the other one goes with it
        Set<BlockPos> rest = new LinkedHashSet<>(group), split = new LinkedHashSet<>();
        rest.remove(pos);
        rest.remove(o.pos);
        flood(o.pos, rest, split);
        rest.add(pos);
        spread(rest);
        o.spread(split);
    }
    private static void flood(BlockPos from, Set<BlockPos> rest, Set<BlockPos> out) {
        Deque<BlockPos> todo = new ArrayDeque<>();
        todo.add(from);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            out.add(p);
            for (EnumFacing f : EnumFacing.VALUES) if (rest.remove(p.offset(f))) todo.add(p.offset(f));
        }
    }
    void leaveGroup() {
        Set<BlockPos> rest = new LinkedHashSet<>(group);
        rest.remove(pos);
        while (!rest.isEmpty()) {
            BlockPos p = rest.iterator().next();
            Set<BlockPos> part = new LinkedHashSet<>();
            rest.remove(p);
            flood(p, rest, part);
            spread(part);
        }
        group = new LinkedHashSet<>();
    }
    private void spread(Set<BlockPos> all) {
        for (BlockPos p : all) {
            TileCrafter t = BlockCrafter.at(world, p);
            if (t == null) continue;
            t.group = new LinkedHashSet<>(all);
            t.sync();
            // whoever remembers the inventory has to ask again
            world.notifyNeighborsOfStateChange(p, t.getBlockType(), false);
        }
    }
    /** one item for each place of a pattern, from a package */
    public boolean fill(List<ItemStack> pattern, List<ItemStack> from, boolean simulate) {
        IItemHandlerModifiable h = items();
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack s : from) left.add(s.copy());
        for (int i = 0; i < Math.min(h.getSlots(), pattern.size()); i++) {
            if (pattern.get(i).isEmpty() || !h.getStackInSlot(i).isEmpty()) continue;
            for (ItemStack s : left) if (!s.isEmpty() && com.electrifiedded.archaiclib.modern.logistics.Stock.same(s, pattern.get(i)) && h.insertItem(i, net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(s, 1), simulate).isEmpty()) { s.shrink(1); break; }
        }
        for (ItemStack s : left) if (!s.isEmpty()) return false;
        if (!simulate) fillDone = true;
        return true;
    }
    private boolean fillDone;
    /** row by row from the top left, seen from the front */
    public IItemHandlerModifiable items() {
        List<BlockPos> l = new ArrayList<>(group());
        IBlockState s = rotorState();
        if (l.size() < 2 || !(s.getBlock() instanceof BlockCrafter)) return slot;
        EnumFacing right = s.getValue(ModernProps.FACING4).rotateYCCW();
        l.sort(Comparator.<BlockPos>comparingInt(p -> -p.getY()).thenComparingInt(p -> p.getX() * right.getXOffset() + p.getZ() * right.getZOffset()));
        List<IItemHandlerModifiable> h = new ArrayList<>();
        for (BlockPos p : l) { TileCrafter t = world.isBlockLoaded(p) ? BlockCrafter.at(world, p) : null; if (t != null) h.add(t.slot); }
        return new CombinedInvWrapper(h.toArray(new IItemHandlerModifiable[0]));
    }
    @Override public boolean hasCapability(Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items()) : super.getCapability(c, f); }

    // ---- client ----

    @Override
    protected void clientTick() {
        super.clientTick();
        if (phase != Phase.ASSEMBLING && phase != Phase.EXPORTING && phase != Phase.CRAFTING) return;
        left = Math.max(0, left - step());
        IBlockState s = rotorState();
        if (phase != Phase.CRAFTING || !(s.getBlock() instanceof BlockCrafter)) return;
        float p = left / 2000f;
        EnumFacing f = s.getValue(ModernProps.FACING4), side = f.rotateY();
        double a = world.rand.nextDouble() * Math.PI * 2, u = Math.cos(a), v = Math.sin(a);
        double x = pos.getX() + .5 + f.getXOffset() * .65, y = pos.getY() + .5, z = pos.getZ() + .5 + f.getZOffset() * .65;
        if (p > .5f) world.spawnParticle(EnumParticleTypes.CRIT, x + side.getXOffset() * u * p * .5, y + v * p * .5, z + side.getZOffset() * u * p * .5, 0, 0, 0);
        else if (!before.cells.isEmpty()) {
            before = new ItemGrid();
            ItemStack i = grid.first();
            if (!i.isEmpty()) for (int n = 0; n < 10; n++) {
                a = world.rand.nextDouble() * Math.PI * 2; u = Math.cos(a) * .25; v = Math.sin(a) * .25;
                world.spawnParticle(EnumParticleTypes.ITEM_CRACK, x + side.getXOffset() * u, y + v, z + side.getZOffset() * u, side.getXOffset() * u * .35, v * .35, side.getZOffset() * u * .35, Item.getIdFromItem(i.getItem()), i.getMetadata());
            }
        }
    }
    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager m, net.minecraft.network.play.server.SPacketUpdateTileEntity p) {
        Phase was = phase;
        ItemGrid g = grid;
        Set<BlockPos> with = group;
        super.onDataPacket(m, p);
        if (was != phase && phase == Phase.CRAFTING) before = g;
        if (!with.equals(group)) world.markBlockRangeForRenderUpdate(pos, pos);
    }
    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(2); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setTag("Inventory", slot.serializeNBT());
        t.setTag("Grid", grid.write());
        t.setString("Phase", phase.name());
        t.setInteger("CountDown", left);
        t.setBoolean("Cover", covered);
        if (group.size() > 1) {
            net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
            // relative, so that a copied structure keeps its groups
            for (BlockPos p : group) l.appendTag(new net.minecraft.nbt.NBTTagLong(p.subtract(pos).toLong()));
            t.setTag("Connected", l);
        }
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        slot.deserializeNBT(t.getCompoundTag("Inventory"));
        grid = ItemGrid.read(t.getTagList("Grid", 10));
        phase = Phase.IDLE;
        for (Phase p : Phase.values()) if (p.name().equals(t.getString("Phase"))) phase = p;
        left = t.getInteger("CountDown");
        covered = t.getBoolean("Cover");
        group = new LinkedHashSet<>();
        net.minecraft.nbt.NBTTagList l = t.getTagList("Connected", 4);
        for (int i = 0; i < l.tagCount(); i++) group.add(pos.add(BlockPos.fromLong(((net.minecraft.nbt.NBTTagLong) l.get(i)).getLong())));
    }
}
