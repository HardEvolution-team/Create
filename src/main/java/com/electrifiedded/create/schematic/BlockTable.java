/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.schematic;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

/** Turns an empty schematic into one with a file of the player. */
public class BlockTable extends ModernBlock {
    private static final String MENU = "create:schematic_table";
    private static final AxisAlignedBB LEG = box(4, 0, 4, 12, 12, 12), TOP = box(0, 11, 2, 16, 14, 14);
    public BlockTable(ModernSpec s) {
        super(s, ModernProps.FACING4);
        placement(Placement.HORIZONTAL_OPPOSITE);
        boxes(b -> new AxisAlignedBB[]{LEG, ModernShapes.fromSouth(TOP, b.getValue(ModernProps.FACING4))});
        ModernMenus.container(MENU, BlockTable::menu, (p, x, y, z) -> Client.screen(menu(p, x, y, z)));
    }
    private static final class Client { static Object screen(@Nullable Menu m) { return m == null ? null : new com.electrifiedded.create.client.GuiSchematicTable(m); } }
    @Nullable private static Menu menu(EntityPlayer p, int x, int y, int z) { TileEntity t = p.world.getTileEntity(new BlockPos(x, y, z)); return t instanceof Tile ? new Menu(p, (Tile) t) : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public net.minecraft.block.material.EnumPushReaction getPushReaction(IBlockState s) { return net.minecraft.block.material.EnumPushReaction.BLOCK; }
    @Override public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) { if (!w.isRemote) ModernMenus.openContainer(e, MENU, p.getX(), p.getY(), p.getZ()); return true; }
    @Override
    public void breakBlock(World w, BlockPos p, IBlockState s) {
        TileEntity t = w.getTileEntity(p);
        if (t instanceof Tile) for (int i = 0; i < 2; i++) spawnAsEntity(w, p, ((Tile) t).items.getStackInSlot(i));
        super.breakBlock(w, p, s);
    }

    public static class Tile extends TileModern {
        public final ItemStackHandler items = new ItemStackHandler(2) { @Override protected void onContentsChanged(int i) { markDirty(); } };
        /** the file that comes in */
        @Nullable public String file;
        public float progress;
        private boolean told;
        boolean ready() { return file == null && !items.getStackInSlot(0).isEmpty() && items.getStackInSlot(1).isEmpty(); }
        void begin(String f) { items.setStackInSlot(0, ItemStack.EMPTY); uploading(f, 0); }
        void uploading(@Nullable String f, float p) { file = f; progress = p; told = true; }
        void finish(ItemStack s) { if (!Schematics.has(s) || s.getTagCompound().getIntArray("Size")[0] == 0) s = new ItemStack(AllContent.EMPTY_SCHEMATIC); items.setStackInSlot(1, s); }
        @Override protected void serverTick() { if (told) { told = false; sync(); } }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setTag("Inventory", items.serializeNBT()); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); items.deserializeNBT(t.getCompoundTag("Inventory")); file = t.hasKey("File") ? t.getString("File") : null; progress = t.getFloat("Progress"); }
        @Override public NBTTagCompound getUpdateTag() { NBTTagCompound t = super.getUpdateTag(); if (file != null) { t.setString("File", file); t.setFloat("Progress", progress); } return t; }
    }

    public static class Menu extends GhostMenu {
        public final Tile tile;
        Menu(EntityPlayer p, Tile t) {
            super(p, null, 38, 107);
            tile = t;
            addSlotToContainer(new SlotItemHandler(t.items, 0, 21, 59) { @Override public boolean isItemValid(ItemStack s) { return s.getItem() == AllContent.EMPTY_SCHEMATIC || s.getItem() == AllContent.SCHEMATIC_AND_QUILL || s.getItem() == AllContent.SCHEMATIC; } });
            addSlotToContainer(new SlotItemHandler(t.items, 1, 166, 59) { @Override public boolean isItemValid(ItemStack s) { return false; } });
        }
        public boolean canWrite() { return inventorySlots.get(FIRST).getHasStack() && !inventorySlots.get(FIRST + 1).getHasStack(); }
        @Override
        public ItemStack transferStackInSlot(EntityPlayer p, int id) {
            Slot s = inventorySlots.get(id);
            ItemStack i = s.getStack();
            if (!i.isEmpty()) { if (id < FIRST) mergeItemStack(i, FIRST, FIRST + 1, false); else mergeItemStack(i, 0, FIRST, true); if (i.isEmpty()) s.putStack(ItemStack.EMPTY); else s.onSlotChanged(); }
            return ItemStack.EMPTY;
        }
        @Override public boolean canInteractWith(EntityPlayer p) { return !tile.isInvalid() && p.getDistanceSqToCenter(tile.getPos()) < 64; }
    }
}
