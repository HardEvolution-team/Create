/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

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
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;
import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.gui.*;
import net.minecraft.inventory.Slot;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Written by hand, given to whoever drives. */
public class ScheduleItem extends ModernItem {
    public static final String MENU = "create:schedule";
    ScheduleItem() { setMaxStackSize(64); }
    static void install() {
        ModernMenus.container(MENU, (p, x, y, z) -> new Menu(p), (p, x, y, z) -> com.electrifiedded.create.client.TrainScreens.schedule(new Menu(p)));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ScheduleItem.class);
    }
    public static final class Menu extends GhostMenu {
        public final ItemStackHandler shown = new ItemStackHandler(2);
        public final Slot[] ghosts = new Slot[2];
        public Menu(EntityPlayer p) {
            super(p, EnumHand.MAIN_HAND, 46, 140);
            for (int i = 0; i < 2; i++) { Ghost g = new Ghost(shown, i, 54 + 20 * i, 88); g.shown = false; addSlotToContainer(g); ghosts[i] = g; }
        }
        public void show(int n) { for (int i = 0; i < 2; i++) ((Ghost) ghosts[i]).shown = i < n; }
        @Override protected boolean repeats() { return true; }
        @Override
        public void message(NBTTagCompound t) {
            ItemStack s = edited();
            if (!t.hasKey("Schedule") || s.getItem() != AllTrains.SCHEDULE) return;
            Schedule n = Schedule.read(t.getCompoundTag("Schedule"));
            n.progress = MathHelper.clamp(n.progress, 0, Math.max(0, n.entries.size() - 1));
            if (n.entries.isEmpty()) { s.removeSubCompound("Schedule"); if (s.getTagCompound() != null && s.getTagCompound().isEmpty()) s.setTagCompound(null); }
            else s.setTagInfo("Schedule", n.write());
        }
    }
    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        ItemStack s = p.getHeldItem(h);
        if (p.isSneaking() || h != EnumHand.MAIN_HAND) return new ActionResult<>(EnumActionResult.PASS, s);
        if (!w.isRemote) ModernMenus.openContainer(p, MENU, 0, 0, 0);
        return new ActionResult<>(EnumActionResult.SUCCESS, s);
    }
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, net.minecraft.client.util.ITooltipFlag f) {
        super.addInformation(s, w, l, f);
        Schedule c = Schedule.of(s);
        if (c == null) return;
        for (int i = 0; i < c.entries.size(); i++) {
            Schedule.Step t = c.entries.get(i).to;
            boolean now = i == c.progress && c.entries.size() > 1;
            if (t.id.equals("destination")) l.add(TextFormatting.GRAY + (now ? "-> " + TextFormatting.YELLOW : "> " + TextFormatting.GOLD) + t.text());
        }
    }

    private static void say(EntityPlayer p, String k, boolean good) {
        p.sendStatusMessage(new TextComponentTranslation("create.schedule." + k), true);
        TrainSounds.at(p.world, p.getPosition(), good ? TrainSounds.CONFIRM : TrainSounds.DENY, 1, 1);
    }
    /** a click on a driver; server */
    static void deal(EntityPlayer p, EnumHand h, Train t, boolean drives) {
        ItemStack s = p.getHeldItem(h);
        Schedule n = Schedule.of(s);
        if (n != null || s.getItem() == AllTrains.SCHEDULE) {
            if (!drives) say(p, "non_controlling_seat", false);
            else if (t.runtime.schedule != null) say(p, "remove_with_empty_hand", false);
            else if (n == null || n.entries.isEmpty()) say(p, "no_stops", false);
            else { t.runtime.set(n, false); say(p, "applied_to_train", true); com.electrifiedded.create.AllAwards.give(p, "conductor"); s.shrink(1); }
        } else if (t.runtime.paused && !t.runtime.completed) { t.runtime.paused = false; say(p, "continued", true); }
        else if (!s.isEmpty()) say(p, "remove_with_empty_hand", false);
        else {
            p.sendStatusMessage(new TextComponentTranslation("create.schedule." + (t.runtime.auto ? "auto_removed_from_train" : "removed_from_train")), true);
            p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .2f, 1.5f);
            ItemStack b = t.runtime.give();
            if (!b.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, b);
        }
        p.getCooldownTracker().setCooldown(AllTrains.SCHEDULE, 5);
    }
    @SubscribeEvent
    public static void clicked(PlayerInteractEvent.EntityInteractSpecific e) {
        EntityPlayer p = e.getEntityPlayer();
        Entity r = e.getTarget().getLowestRidingEntity();
        if (!(r instanceof EntityCarriage) || !(e.getTarget() instanceof EntityLivingBase) || p.isSpectator() || e.getTarget() instanceof EntityPlayer) return;
        EntityCarriage c = (EntityCarriage) r;
        boolean item = p.getHeldItem(e.getHand()).getItem() == AllTrains.SCHEDULE;
        if (p.getCooldownTracker().hasCooldown(AllTrains.SCHEDULE) || !item && e.getHand() == EnumHand.OFF_HAND || c.contraption == null) return;
        Integer n = c.contraption.riders.get(e.getTarget().getUniqueID());
        boolean drives = n != null && n < c.contraption.seats.size() && c.body().drivers.containsKey(c.contraption.seats.get(n));
        if (!item && (!drives || (p.world.isRemote ? !c.scheduled : c.carriage == null || c.carriage.train.runtime.schedule == null))) return;
        if (!p.world.isRemote && c.carriage != null) deal(p, e.getHand(), c.carriage.train, drives);
        e.setCancellationResult(EnumActionResult.SUCCESS);
        e.setCanceled(true);
    }
}
