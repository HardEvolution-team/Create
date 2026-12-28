/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.redstone;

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

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.redstone.*;

/** Six keys that send to redstone links. */
public class LinkedController extends ModernItem {
    public static final int KEYS = 6;
    private static final String MENU = "create:linked_controller";
    public LinkedController() {
        stacksTo(1);
        ItemField.IGNORED.add(this);
        ModernMenus.container(MENU, (p, x, y, z) -> menu(p, x), (p, x, y, z) -> Client.screen(menu(p, x)));
        CreateNet.onServer("controller", LinkedController::pressed);
        CreateNet.onServer("controller_bind", LinkedController::bound);
    }
    private static final class Client { static Object screen(@Nullable Menu m) { return m == null ? null : new com.electrifiedded.create.client.GuiController(m); } }
    @Nullable private static Menu menu(EntityPlayer p, int hand) { EnumHand h = EnumHand.values()[hand & 1]; return p.getHeldItem(h).getItem() instanceof LinkedController ? new Menu(p, h) : null; }

    static ItemStackHandler links(ItemStack s) {
        ItemStackHandler h = new ItemStackHandler(KEYS * 2);
        if (s.hasTagCompound() && s.getTagCompound().hasKey("Items")) { h.deserializeNBT(s.getTagCompound().getCompoundTag("Items").copy()); if (h.getSlots() != KEYS * 2) h.setSize(KEYS * 2); }
        return h;
    }
    @Nullable
    private static ItemStack held(EntityPlayer p) { for (EnumHand h : EnumHand.values()) if (p.getHeldItem(h).getItem() instanceof LinkedController) return p.getHeldItem(h); return null; }

    private static void pressed(EntityPlayer p, NBTTagCompound t) {
        ItemStack s = held(p);
        if (s == null || p.isSpectator()) return;
        ItemStackHandler h = links(s);
        for (int i = 0; i < KEYS; i++) {
            ItemStack a = h.getStackInSlot(i * 2), b = h.getStackInSlot(i * 2 + 1);
            if ((t.getInteger("Keys") >> i & 1) != 0 && !(a.isEmpty() && b.isEmpty())) HandSenders.press(p, p.getPosition(), LinkNetwork.key(a, b), t.getBoolean("On"));
            if ((t.getInteger("Keys") >> i & 1) != 0 && !(a.isEmpty() && b.isEmpty())) com.electrifiedded.create.AllAwards.give(p, "linked_controller");
        }
    }
    private static void bound(EntityPlayer p, NBTTagCompound t) {
        ItemStack s = held(p);
        BlockPos at = BlockPos.fromLong(t.getLong("Pos"));
        int k = t.getInteger("Key");
        if (s == null || p.isSpectator() || k < 0 || k >= KEYS || !p.world.isBlockLoaded(at) || p.getDistanceSqToCenter(at) > 400 || !(p.world.getTileEntity(at) instanceof TileLink)) return;
        TileLink l = (TileLink) p.world.getTileEntity(at);
        ItemStackHandler h = links(s);
        h.setStackInSlot(k * 2, l.frequency(true).copy());
        h.setStackInSlot(k * 2 + 1, l.frequency(false).copy());
        s.setTagInfo("Items", h.serializeNBT());
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, EnumHand h) {
        if (p.isSneaking() || !p.capabilities.allowEdit || !(w.getTileEntity(pos) instanceof TileLink)) return EnumActionResult.PASS;
        // a client that succeeds here does not tell the server, and there is nothing to tell
        if (w.isRemote) CreateMod.proxy.controllerBinds(pos);
        p.getCooldownTracker().setCooldown(this, 2);
        return EnumActionResult.SUCCESS;
    }
    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        ItemStack s = p.getHeldItem(h);
        if (p.isSneaking()) { if (h == EnumHand.MAIN_HAND) ModernMenus.openContainer(p, MENU, h.ordinal(), 0, 0); return new ActionResult<>(EnumActionResult.SUCCESS, s); }
        if (w.isRemote) CreateMod.proxy.controllerTurned();
        p.getCooldownTracker().setCooldown(this, 2);
        return new ActionResult<>(EnumActionResult.PASS, s);
    }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }

    public static class Menu extends GhostMenu {
        private final ItemStackHandler h;
        Menu(EntityPlayer p, EnumHand hand) {
            super(p, hand, 8, 131);
            h = links(p.getHeldItem(hand));
            for (int c = 0; c < KEYS; c++) for (int r = 0; r < 2; r++) addSlotToContainer(new Ghost(h, c * 2 + r, 12 + c * 24 + (c > 3 ? 11 : 0), 34 + r * 18));
        }
        @Override protected boolean repeats() { return true; }
        @Override protected void changed() { if (!player.world.isRemote) edited().setTagInfo("Items", h.serializeNBT()); }
        @Override public void message(NBTTagCompound t) { for (int i = 0; i < h.getSlots(); i++) h.setStackInSlot(i, ItemStack.EMPTY); changed(); }
    }
}
