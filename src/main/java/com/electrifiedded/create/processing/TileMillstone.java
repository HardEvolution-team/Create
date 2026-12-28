/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.recipe.ModernRecipes;
import com.electrifiedded.create.AllRecipes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

import javax.annotation.Nonnull;

public class TileMillstone extends TileKinetic {
    private final ItemStackHandler input = handler(1), output = handler(9);
    /** slot 0 takes, the other nine give */
    public final IItemHandler items = new Slots(input, output);
    private int timer;

    private ItemStackHandler handler(int n) {
        return new ItemStackHandler(n) {
            @Override protected void onContentsChanged(int slot) { if (world != null && !world.isRemote) sync(); }
        };
    }

    private static final class Slots extends CombinedInvWrapper {
        Slots(IItemHandlerModifiable in, IItemHandlerModifiable out) { super(in, out); }
        @Override public boolean isItemValid(int slot, @Nonnull ItemStack s) { return slot == 0 && AllRecipes.ALL.find(AllRecipes.MILLING, s) != null; }
        @Nonnull @Override public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) { return isItemValid(slot, s) ? super.insertItem(slot, s, simulate) : s; }
        @Nonnull @Override public ItemStack extractItem(int slot, int n, boolean simulate) { return slot == 0 ? ItemStack.EMPTY : super.extractItem(slot, n, simulate); }
    }

    private boolean blocked() {
        for (int i = 0; i < output.getSlots(); i++) { ItemStack s = output.getStackInSlot(i); if (!s.isEmpty() && s.getCount() >= s.getMaxStackSize()) return true; }
        return false;
    }

    private int step() { return MathHelper.clamp((int) Math.abs(speed() / 16), 1, 512); }

    @Override
    protected void kineticTick() {
        if (speed() == 0 || blocked()) return;
        if (timer > 0) {
            timer -= step();
            markDirty();
            if (timer <= 0) grind();
            return;
        }
        if (input.getStackInSlot(0).isEmpty()) return;
        ModernRecipes.Processing r = AllRecipes.ALL.find(AllRecipes.MILLING, input.getStackInSlot(0));
        timer = r == null ? 100 : Math.max(1, r.time);
        sync();
    }

    public boolean grinds() { return !input.getStackInSlot(0).isEmpty(); }
    private void grind() {
        ItemStack in = input.getStackInSlot(0);
        ModernRecipes.Processing r = AllRecipes.ALL.find(AllRecipes.MILLING, in);
        if (r == null) return;
        ItemStack rest = ForgeHooks.getContainerItem(in);
        input.extractItem(0, 1, false);
        for (ItemStack s : r.roll(world.rand)) give(s);
        if (!rest.isEmpty()) give(rest);
        com.electrifiedded.create.AllAwards.give(this, "millstone");
    }

    /** nine slots hold every recipe; what still does not fit falls out */
    private void give(ItemStack s) {
        s = ItemHandlerHelper.insertItemStacked(output, s, false);
        if (!s.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY() + 1, pos.getZ(), s);
    }

    /** the results, or without any the input */
    void empty(EntityPlayer p) { if (!take(output, p)) take(input, p); }

    private static boolean take(ItemStackHandler h, EntityPlayer p) {
        boolean any = false;
        for (int i = 0; i < h.getSlots(); i++) {
            ItemStack s = h.getStackInSlot(i);
            if (s.isEmpty()) continue;
            any = true;
            h.setStackInSlot(i, ItemStack.EMPTY);
            ItemHandlerHelper.giveItemToPlayer(p, s);
        }
        return any;
    }

    void dropAll() {
        for (ItemStackHandler h : new ItemStackHandler[]{input, output})
            for (int i = 0; i < h.getSlots(); i++) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), h.getStackInSlot(i));
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        ItemStack s = input.getStackInSlot(0);
        if (speed() == 0 || s.isEmpty() || blocked()) return;
        double a = world.rand.nextDouble() * Math.PI * 2, b = a + Math.toRadians(speed() > 0 ? 25 : -25);
        double x = Math.sin(a) * .5, z = Math.cos(a) * .5;
        world.spawnParticle(EnumParticleTypes.ITEM_CRACK, pos.getX() + .5 + x, pos.getY() + .5, pos.getZ() + .5 + z,
                Math.sin(b) * .5 - x, 0, Math.cos(b) * .5 - z, Item.getIdFromItem(s.getItem()), s.getMetadata());
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("Timer", timer);
        t.setTag("InputInventory", input.serializeNBT());
        t.setTag("OutputInventory", output.serializeNBT());
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        timer = t.getInteger("Timer");
        input.deserializeNBT(t.getCompoundTag("InputInventory"));
        output.deserializeNBT(t.getCompoundTag("OutputInventory"));
        super.readFromNBT(t);
    }

    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items) : super.getCapability(c, f);
    }
}
