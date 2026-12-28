/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.fluid.FluidRow;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.KineticText;
import com.electrifiedded.archaiclib.modern.logistics.ISideInput;
import com.electrifiedded.archaiclib.modern.recipe.*;
import com.electrifiedded.archaiclib.modern.value.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidHandlerConcatenate;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

import javax.annotation.Nonnull;
import java.util.*;

public class TileBasin extends TileModern implements ISideInput, IGoggleInfo, IValueHost {
    /** by the first thing that comes out */
    public final FilterSlot filter = new FilterSlot(this, f -> f.getAxis().isVertical() ? null : ValueBoxes.onSide(f, 8, 12, 16.05), () -> { contentsChanged = true; sync(); }).titled("recipe_filter");
    @Override public IValueBox valueOn(EnumFacing side) { return filter; }

    private static final int SLOW = 10, RECHECK = 200;
    /** ticks that something poured out is seen */
    public static final int POUR_TIME = 10;

    public final ItemStackHandler input = new Slots(true), output = new Slots(false);
    public final FluidRow fluidIn = new FluidRow(2, 1000, true, this::changed), fluidOut = new FluidRow(2, 1000, false, this::changed);
    /** results first when something is taken out */
    public final IFluidHandler fluids = new FluidHandlerConcatenate(fluidOut, fluidIn);
    public final IItemHandlerModifiable items = new CombinedInvWrapper(input, output);
    private final List<FluidTank> tanks = new ArrayList<>();

    /** results on their way to the block beside */
    private final List<ItemStack> pouring = new ArrayList<>();
    private final List<FluidStack> pouringFluids = new ArrayList<>();
    private final EnumSet<EnumFacing> closed = EnumSet.noneOf(EnumFacing.class);
    private EnumFacing wanted;
    private boolean contentsChanged = true;
    private int slow, recheck = RECHECK;

    /** poured out just now: sent once, then only on the client */
    private final List<ItemStack> poured = new ArrayList<>();
    public final List<Pour> pours = new ArrayList<>();
    /** client: the contents turn with the mixer */
    public float turn, turnBefore, turnSpeed;

    public static final class Pour {
        public final ItemStack stack;
        public int ticks = POUR_TIME;
        Pour(ItemStack s) { stack = s; }
    }

    public TileBasin() {
        Collections.addAll(tanks, fluidOut.tanks);
        Collections.addAll(tanks, fluidIn.tanks);
    }

    /** nine slots; the ones for ingredients hold 16, and no two of them the same item */
    private final class Slots extends ItemStackHandler {
        private final boolean open;
        Slots(boolean open) { super(9); this.open = open; }
        @Override protected void onContentsChanged(int slot) { changed(); }
        @Override public int getSlotLimit(int slot) { return open ? 16 : 64; }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) {
            if (!open || s.isEmpty()) return s;
            int free = -1;
            for (int i = 0; i < getSlots(); i++) {
                ItemStack o = getStackInSlot(i);
                if (i != slot && ItemHandlerHelper.canItemStacksStack(s, o)) return s;
                if (o.isEmpty() && free < 0) free = i;
            }
            return getStackInSlot(slot).isEmpty() && free != slot ? s : super.insertItem(slot, s, simulate);
        }

        ItemStack put(ItemStack s, boolean simulate) {
            for (int pass = 0; pass < 2; pass++)
                for (int i = 0; i < getSlots() && !s.isEmpty(); i++)
                    if (getStackInSlot(i).isEmpty() == (pass == 1)) s = super.insertItem(i, s, simulate);
            return s;
        }
    }

    public void changed() { contentsChanged = true; sync(); }

    public boolean isEmpty() {
        for (int i = 0; i < items.getSlots(); i++) if (!items.getStackInSlot(i).isEmpty()) return false;
        return fluidIn.isEmpty() && fluidOut.isEmpty();
    }

    private TileBasinOperator operator() { TileEntity t = world.getTileEntity(pos.up(2)); return t instanceof TileBasinOperator ? (TileBasinOperator) t : null; }
    private void stopOperator() { TileBasinOperator o = operator(); if (o != null) o.basinGone(); }

    private EnumFacing facing() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockBasin ? s.getValue(BlockBasin.FACING) : EnumFacing.DOWN; }

    // ---- recipes ----

    /** nothing waits to be poured out */
    boolean ready() { return pouring.isEmpty() && pouringFluids.isEmpty(); }

    /** @return whether the recipe fits what is in here; does it unless {@code test} */
    boolean make(ModernRecipes.Processing r, boolean test) {
        if (r.heat > IHeater.COLD && IHeater.below(world, pos) < r.heat) return false;
        if (!filter.isEmpty() && !(!r.results.isEmpty() ? filter.test(r.results.get(0).stack) : !r.fluidResults.isEmpty() && filter.test(r.fluidResults.get(0)))) return false;
        RecipeTake t = RecipeTake.plan(r, items, tanks);
        if (t == null) return false;
        List<ItemStack> out = r.roll(world.rand);
        out.addAll(t.containers);
        if (!accept(out, r.fluidResults, true)) return false;
        if (test) return true;
        t.take();
        accept(out, r.fluidResults, false);
        return true;
    }

    private boolean accept(List<ItemStack> l, List<FluidStack> f, boolean simulate) {
        EnumFacing side = facing();
        if (side != EnumFacing.DOWN) {
            TileEntity to = world.getTileEntity(pos.offset(side).down());
            if (!l.isEmpty() && itemsOf(to, side) == null) return false;
            boolean drains = fluidsOf(to, side) != null;
            // a depot takes no fluid, that stays here
            if (!drains && !keep(f, simulate)) return false;
            if (simulate) return true;
            for (ItemStack s : l) if (!s.isEmpty()) pouring.add(s.copy());
            if (drains) for (FluidStack s : f) pouringFluids.add(s.copy());
            return true;
        }
        if (simulate) for (ItemStack s : l) if (!((Slots) output).put(s.copy(), true).isEmpty()) return false;
        if (!keep(f, simulate)) return false;
        // several results may each fit but not all of them; the rest falls out
        if (!simulate) for (ItemStack s : l) { ItemStack rest = ((Slots) output).put(s.copy(), false); if (!rest.isEmpty()) pouring.add(rest); }
        return true;
    }

    private boolean keep(List<FluidStack> l, boolean simulate) {
        for (FluidStack f : l) if (fluidOut.put(f.copy(), !simulate) != f.amount) return false;
        return true;
    }

    private static IItemHandler itemsOf(TileEntity t, EnumFacing moving) { return t == null ? null : t.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, moving.getOpposite()); }
    private static IFluidHandler fluidsOf(TileEntity t, EnumFacing moving) { return t == null ? null : t.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, moving.getOpposite()); }

    // ---- pouring out ----

    void wrenched(EnumFacing side) {
        closed.remove(side);
        if (facing() == side) {
            if (wanted == side) wanted = null;
            closed.add(side);
        } else wanted = side;
        chooseSide();
        sync();
    }

    private void chooseSide() {
        EnumFacing now = facing(), to = EnumFacing.DOWN;
        for (EnumFacing f : EnumFacing.HORIZONTALS) if (!closed.contains(f) && BlockBasin.pours(world, pos, f)) to = f;
        if (wanted != null && BlockBasin.pours(world, pos, wanted)) to = wanted;
        if (to == now) return;
        world.setBlockState(pos, world.getBlockState(pos).withProperty(BlockBasin.FACING, to), 3);
        if (to == EnumFacing.DOWN) return;
        // what has gathered goes first
        for (int i = 0; i < output.getSlots(); i++) {
            ItemStack s = output.getStackInSlot(i);
            if (!s.isEmpty() && accept(Collections.singletonList(s), Collections.emptyList(), true))
                accept(Collections.singletonList(output.extractItem(i, 64, false)), Collections.emptyList(), false);
        }
        if (fluidsOf(world.getTileEntity(pos.offset(to).down()), to) != null)
            for (FluidTank t : fluidOut.tanks) if (t.getFluidAmount() > 0) pouringFluids.add(t.drainInternal(t.getCapacity(), true));
        changed();
    }

    private void pour() {
        EnumFacing side = facing();
        boolean any = false;
        if (side == EnumFacing.DOWN) {
            for (ItemStack s : pouring) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY() + 1, pos.getZ(), s);
            for (FluidStack f : pouringFluids) fluidOut.put(f, true);
            pouring.clear();
            pouringFluids.clear();
            changed();
            return;
        }
        TileEntity to = world.getTileEntity(pos.offset(side).down());
        IItemHandler inv = itemsOf(to, side);
        if (inv != null) for (ListIterator<ItemStack> i = pouring.listIterator(); i.hasNext(); ) {
            ItemStack s = i.next(), rest = ItemHandlerHelper.insertItemStacked(inv, s.copy(), false);
            if (rest.getCount() == s.getCount()) continue;
            if (poured.size() < 3) poured.add(ItemHandlerHelper.copyStackWithSize(s, s.getCount() - rest.getCount()));
            any = true;
            if (rest.isEmpty()) i.remove(); else i.set(rest);
        }
        IFluidHandler tank = fluidsOf(to, side);
        if (tank != null) for (Iterator<FluidStack> i = pouringFluids.iterator(); i.hasNext(); ) {
            FluidStack f = i.next();
            int n = tank.fill(f.copy(), true);
            if (n <= 0) continue;
            any = true;
            f.amount -= n;
            if (f.amount <= 0) i.remove();
        }
        if (any) changed();
    }

    @Override
    protected void serverTick() {
        if (--slow <= 0) {
            slow = SLOW;
            chooseSide();
            if ((recheck -= SLOW) <= 0) { recheck = RECHECK; if (!isEmpty()) contentsChanged = true; }
        }
        if (!ready()) pour();
        if (!contentsChanged) return;
        contentsChanged = false;
        TileBasinOperator o = operator();
        if (o != null) o.checkBasin();
        // basins that pour into this one may go on
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            BlockPos p = pos.up().offset(f);
            TileBasin b = world.isBlockLoaded(p) ? BlockBasin.at(world, p) : null;
            if (b != null && b.facing() == f.getOpposite()) b.contentsChanged = true;
        }
    }

    // ---- players ----

    /** @return whether there was something to take */
    boolean empty(EntityPlayer p) {
        boolean any = false;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.isEmpty()) continue;
            items.setStackInSlot(i, ItemStack.EMPTY);
            ItemHandlerHelper.giveItemToPlayer(p, s);
            any = true;
        }
        stopOperator();
        return any;
    }

    void drainAll() { for (FluidTank t : tanks) t.drainInternal(t.getCapacity(), true); }

    void dropAll() {
        filter.drop();
        for (int i = 0; i < items.getSlots(); i++) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), items.getStackInSlot(i));
        for (ItemStack s : pouring) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), s);
        pouring.clear();
        stopOperator();
    }

    @Override
    public boolean addGoggleLines(List<String> l, boolean sneaking) {
        if (isEmpty()) return false;
        KineticText.line(l, 0, KineticText.tr("gui.goggles.basin_contents"));
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty()) KineticText.line(l, 1, TextFormatting.GRAY + s.getDisplayName() + TextFormatting.GREEN + " x" + s.getCount());
        }
        for (FluidTank t : tanks)
            if (t.getFluidAmount() > 0) KineticText.line(l, 1, TextFormatting.GRAY + t.getFluid().getLocalizedName() + " " + TextFormatting.BLUE + t.getFluidAmount() + KineticText.tr("generic.unit.millibuckets"));
        return true;
    }

    // ---- client ----

    public List<FluidTank> tanks() { return tanks; }

    @Override
    protected void clientTick() {
        TileBasinOperator o = operator();
        turnSpeed += ((o != null && o.stirs() ? 20 : 0) - turnSpeed) * .1f;
        turnBefore = turn;
        turn += turnSpeed;
        if (turn > 360) { turn -= 360; turnBefore -= 360; }
        pours.removeIf(p -> --p.ticks <= 0);
    }

    // ---- saving ----

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setTag("InputItems", input.serializeNBT());
        t.setTag("OutputItems", output.serializeNBT());
        t.merge(filter.write());
        t.setTag("InputTanks", fluidIn.write());
        t.setTag("OutputTanks", fluidOut.write());
        if (wanted != null) t.setInteger("PreferredSpoutput", wanted.getIndex());
        int off = 0;
        for (EnumFacing f : closed) off |= 1 << f.getIndex();
        t.setInteger("DisabledSpoutput", off);
        t.setTag("Overflow", list(pouring));
        NBTTagList l = new NBTTagList();
        for (FluidStack f : pouringFluids) l.appendTag(f.writeToNBT(new NBTTagCompound()));
        t.setTag("FluidOverflow", l);
        return super.writeToNBT(t);
    }

    private static NBTTagList list(List<ItemStack> s) {
        NBTTagList l = new NBTTagList();
        for (ItemStack i : s) l.appendTag(i.writeToNBT(new NBTTagCompound()));
        return l;
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        input.deserializeNBT(t.getCompoundTag("InputItems"));
        output.deserializeNBT(t.getCompoundTag("OutputItems"));
        filter.read(t);
        fluidIn.read(t.getTagList("InputTanks", 10));
        fluidOut.read(t.getTagList("OutputTanks", 10));
        wanted = t.hasKey("PreferredSpoutput") ? EnumFacing.byIndex(t.getInteger("PreferredSpoutput")) : null;
        closed.clear();
        for (EnumFacing f : EnumFacing.VALUES) if ((t.getInteger("DisabledSpoutput") >> f.getIndex() & 1) != 0) closed.add(f);
        pouring.clear();
        for (net.minecraft.nbt.NBTBase b : t.getTagList("Overflow", 10)) pouring.add(new ItemStack((NBTTagCompound) b));
        pouringFluids.clear();
        for (net.minecraft.nbt.NBTBase b : t.getTagList("FluidOverflow", 10)) { FluidStack f = FluidStack.loadFluidStackFromNBT((NBTTagCompound) b); if (f != null) pouringFluids.add(f); }
        contentsChanged = true;
        if (world != null && world.isRemote) for (net.minecraft.nbt.NBTBase b : t.getTagList("VisualizedItems", 10)) pours.add(new Pour(new ItemStack((NBTTagCompound) b)));
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound t = super.getUpdateTag();
        if (!poured.isEmpty()) { t.setTag("VisualizedItems", list(poured)); poured.clear(); }
        return t;
    }

    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) {
        return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || c == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(c, f);
    }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        if (c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items);
        if (c == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(fluids);
        return super.getCapability(c, f);
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(1); }
}
