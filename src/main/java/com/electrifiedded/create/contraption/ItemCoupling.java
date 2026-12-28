/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.cart.CartLinks;
import com.electrifiedded.create.AllContent;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.*;

/** Used on one cart and then on another it links them; a wrench takes the links of a cart away. */
public class ItemCoupling extends Item {
    /** the cart that was chosen first; server */
    private static final Map<EntityPlayer, EntityMinecart> FIRST = new WeakHashMap<>();

    private static void say(EntityPlayer p, String k) { p.sendStatusMessage(new TextComponentTranslation("create.minecart_coupling." + k), true); }
    private static void sparkle(EntityMinecart c, boolean much) {
        ((WorldServer) c.world).spawnParticle(much ? EnumParticleTypes.END_ROD : EnumParticleTypes.CLOUD, c.posX, c.posY + .35, c.posZ, much ? 40 : 2, .5, .1, .5, 0);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onCart(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof EntityMinecart) || e.getTarget().isDead) return;
        EntityMinecart c = (EntityMinecart) e.getTarget();
        EntityPlayer p = e.getEntityPlayer();
        ItemStack h = e.getItemStack();
        boolean link = h.getItem() instanceof ItemCoupling;
        // only the server knows whether there is anything to take away
        if (!link && (h.getItem() != AllContent.WRENCH || e.getWorld().isRemote || CartLinks.count(c) == 0)) return;
        e.setCanceled(true);
        e.setCancellationResult(EnumActionResult.SUCCESS);
        if (e.getWorld().isRemote) return;
        if (!link) {
            int n = CartLinks.unlink(c);
            say(p, "removed");
            if (!p.capabilities.isCreativeMode && n > 0) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(AllContent.MINECART_COUPLING, n));
            return;
        }
        if (CartLinks.count(c) == 2) { say(p, "two_couplings_max"); return; }
        EntityMinecart a = FIRST.get(p);
        sparkle(c, true);
        if (a == null || a == c || a.isDead || a.world != c.world) { FIRST.put(p, c); return; }
        FIRST.remove(p);
        CartLinks.Result r = CartLinks.link(a, c);
        if (r != CartLinks.Result.OK) say(p, r.name().toLowerCase(Locale.ROOT));
        else if (!p.capabilities.isCreativeMode) h.shrink(1);
    }
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote) return;
        EntityMinecart c = FIRST.get(e.player);
        if (c == null) return;
        if (c.isDead || !(e.player.getHeldItemMainhand().getItem() instanceof ItemCoupling || e.player.getHeldItemOffhand().getItem() instanceof ItemCoupling)) FIRST.remove(e.player);
        else if (e.player.ticksExisted % 4 == 0) sparkle(c, false);
    }
}
