/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.archaiclib.modern.logistics.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class TileDepot extends TileModern implements IItemCarrier, ISideInput {
    @Nullable public Carried held;
    /** what a machine has made while there was more to do */
    public final ItemStackHandler results = new ItemStackHandler(8) { @Override protected void onContentsChanged(int slot) { sync(); } };

    private ItemStack heldStack() { return held == null ? ItemStack.EMPTY : held.stack; }

    private boolean occupied() {
        if (held != null) return true;
        for (int i = 0; i < results.getSlots(); i++) if (!results.getStackInSlot(i).isEmpty()) return true;
        return false;
    }

    /** @param moving direction the item comes in; @return what does not fit */
    ItemStack put(ItemStack s, EnumFacing moving, boolean simulate) {
        if (s.isEmpty() || occupied()) return s;
        int n = Math.min(s.getCount(), s.getMaxStackSize());
        if (!simulate) {
            held = new Carried(ItemHandlerHelper.copyStackWithSize(s, n));
            held.from = moving;
            if (moving.getAxis() != EnumFacing.Axis.Y) held.position = held.prevPosition = 0;
            slideSound();
            sync();
        }
        return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - n);
    }

    @Override
    public ItemStack slideIn(Carried c, EnumFacing moving, boolean simulate) {
        ItemStack rest = put(c.stack, moving, simulate);
        if (!simulate && rest.getCount() < c.stack.getCount()) held.angle = c.angle;
        return rest;
    }

    private void slideSound() { world.playSound(null, pos, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, .125f, 1.5f); }

    void swap(EntityPlayer p, EnumHand hand) {
        ItemStack in = p.getHeldItem(hand);
        if (held != null) {
            ItemStack s = held.stack;
            held = null;
            ItemHandlerHelper.giveItemToPlayer(p, s);
        }
        for (int i = 0; i < results.getSlots(); i++) {
            ItemStack s = results.extractItem(i, 64, false);
            if (!s.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, s);
        }
        // giving may have changed the hand if it was empty
        if (!in.isEmpty()) {
            held = new Carried(in.copy());
            held.from = p.getHorizontalFacing();
            held.position = held.prevPosition = .25f;
            p.setHeldItem(hand, ItemStack.EMPTY);
            slideSound();
        }
        sync();
    }

    @Override protected void clientTick() { if (held != null) held.slide(!LyingItemRules.isUpright(held.stack)); }

    @Override
    protected void serverTick() {
        if (held == null || !held.slide(!LyingItemRules.isUpright(held.stack))) return;
        if (toFunnel()) return;
        TileEntity t = world.getTileEntity(pos.up(2));
        if (!(t instanceof IItemProcessor)) {
            if (held.locked) { held.locked = false; sync(); }
            return;
        }
        if (!held.locked && world.getBlockState(pos.up()).getCollisionBoundingBox(world, pos.up()) != null) return;
        boolean was = held.locked;
        IItemProcessor m = (IItemProcessor) t;
        IItemProcessor.Result r = was ? m.held(held, this) : m.received(held, this);
        if (held == null || r == IItemProcessor.Result.REMOVE) { held = null; sync(); return; }
        held.locked = r == IItemProcessor.Result.HOLD;
        if (held.locked != was) sync();
    }

    @Override public boolean carriesFunnel() { return true; }

    /** a funnel above takes the results first. @return whether it took something */
    private boolean toFunnel() {
        for (int i = 0; i < results.getSlots(); i++) {
            ItemStack s = results.getStackInSlot(i), rest = s.isEmpty() ? s : TileFunnel.takeOff(world, pos, s);
            if (rest == null) return false;
            if (rest.getCount() == s.getCount()) continue;
            results.setStackInSlot(i, rest);
            return true;
        }
        ItemStack rest = TileFunnel.takeOff(world, pos, held.stack);
        if (rest == null || rest.getCount() == held.stack.getCount()) return false;
        if (rest.isEmpty()) held = null; else held.stack = rest;
        sync();
        return true;
    }

    @Override
    public void replace(Carried item, List<Carried> out, @Nullable Carried left) {
        held = left == null ? null : left.centre();
        for (Carried c : out) {
            if (held == null) { held = c.centre(); continue; }
            ItemStack rest = ItemHandlerHelper.insertItemStacked(results, c.stack, false);
            if (!rest.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY() + 1, pos.getZ(), rest);
        }
        sync();
    }

    @Override public void eachCarried(java.util.function.Consumer<Carried> fn) { if (held != null) fn.accept(held); }

    int signal() {
        int n = heldStack().getCount();
        for (int i = 0; i < results.getSlots(); i++) n += results.getStackInSlot(i).getCount();
        int limit = held == null ? 64 : held.stack.getMaxStackSize();
        return MathHelper.clamp(MathHelper.floor(n * 14f / limit) + (n > 0 ? 1 : 0), 0, 15);
    }

    void dropAll() {
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), heldStack());
        for (int i = 0; i < results.getSlots(); i++) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), results.getStackInSlot(i));
        held = null;
    }

    /** slot 0 = the held stack, then the results */
    private final IItemHandler items = new IItemHandler() {
        @Override public int getSlots() { return 9; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { return slot == 0 ? heldStack() : results.getStackInSlot(slot - 1); }
        @Nonnull @Override public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) { return slot == 0 ? put(s, EnumFacing.DOWN, simulate) : s; }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int n, boolean simulate) {
            if (slot != 0) return results.extractItem(slot - 1, n, simulate);
            if (held == null || n <= 0) return ItemStack.EMPTY;
            n = Math.min(n, held.stack.getCount());
            ItemStack out = ItemHandlerHelper.copyStackWithSize(held.stack, n);
            if (simulate) return out;
            held.stack.shrink(n);
            if (held.stack.isEmpty()) held = null;
            sync();
            return out;
        }
    };

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        if (held != null) t.setTag("HeldItem", held.write());
        t.setTag("OutputBuffer", results.serializeNBT());
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        held = t.hasKey("HeldItem") ? Carried.read(t.getCompoundTag("HeldItem")) : null;
        if (held != null && held.stack.isEmpty()) held = null;
        results.deserializeNBT(t.getCompoundTag("OutputBuffer"));
    }

    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items) : super.getCapability(c, f);
    }
}
