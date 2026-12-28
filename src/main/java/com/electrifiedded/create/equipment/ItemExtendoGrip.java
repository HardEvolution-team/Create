/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.v1710.api.network.*;
import com.electrifiedded.create.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.UUID;

/** Longer arms; two of them reach farther still. */
public class ItemExtendoGrip extends ModernItem {
    private static final UUID REACH = UUID.fromString("7f7dbdb2-0d0d-458a-aa40-ac7633691f66");
    private static ArchaicChannel channel;
    public ItemExtendoGrip() { durability(200).rarity(EnumRarity.UNCOMMON); }

    @SuppressWarnings("unchecked")
    static void install() { channel = new ArchaicChannel("create_reach", Far.class); net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ItemExtendoGrip.class); }

    public static boolean is(ItemStack s) { return s.getItem() instanceof ItemExtendoGrip; }
    public static boolean held(EntityPlayer p) { return is(p.getHeldItemMainhand()) || is(p.getHeldItemOffhand()); }

    @SubscribeEvent
    public static void reach(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        IAttributeInstance a = e.player.getEntityAttribute(EntityPlayer.REACH_DISTANCE);
        int more = is(e.player.getHeldItemMainhand()) ? is(e.player.getHeldItemOffhand()) ? 5 : 3 : is(e.player.getHeldItemOffhand()) ? 3 : 0;
        AttributeModifier m = a.getModifier(REACH);
        if ((m == null ? 0 : m.getAmount()) == more) return;
        if (m != null) a.removeModifier(m);
        if (more > 0) a.applyModifier(new AttributeModifier(REACH, "Extendo grip", more, 0).setSaved(false));
    }

    private static void wear(EntityPlayer p) {
        if (p == null || p.world.isRemote || !held(p) || Air.spares(p, CreateConfig.gripUses)) return;
        EnumHand h = is(p.getHeldItemMainhand()) ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        p.getHeldItem(h).damageItem(1, p);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void broke(BlockEvent.BreakEvent e) { wear(e.getPlayer()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void placed(BlockEvent.EntityPlaceEvent e) { if (e.getEntity() instanceof EntityPlayer) wear((EntityPlayer) e.getEntity()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void hit(AttackEntityEvent e) { wear(e.getEntityPlayer()); }
    @SubscribeEvent public static void push(LivingKnockBackEvent e) { if (e.getAttacker() instanceof EntityPlayer && held((EntityPlayer) e.getAttacker())) e.setStrength(e.getStrength() + 2); }

    /** beyond what vanilla lets through */
    public static void far(Entity e, boolean attack) { channel.sendToServer(new Far(e, attack)); }
    public static final class Far extends AbstractPacket {
        private int id;
        private boolean attack;
        public Far() {}
        Far(Entity e, boolean attack) { id = e.getEntityId(); this.attack = attack; }
        @Override public void writeTo(ByteBuf b, Side s) { b.writeInt(id).writeBoolean(attack); }
        @Override public void readFrom(ByteBuf b, Side s) { id = b.readInt(); attack = b.readBoolean(); }
        @Override
        public void execute(Side from, EntityPlayer p) {
            Entity e = from.isServer() && !p.isSpectator() && held(p) ? p.world.getEntityByID(id) : null;
            double r = p.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 1;
            if (e == null || e == p || !p.canEntityBeSeen(e) || p.getDistanceSq(e) > r * r) return;
            if (!attack) { for (EnumHand h : EnumHand.values()) if (p.interactOn(e, h) == EnumActionResult.SUCCESS) return; return; }
            // as vanilla: whoever hits these is thrown out
            if (e instanceof net.minecraft.entity.item.EntityItem || e instanceof net.minecraft.entity.item.EntityXPOrb || e instanceof net.minecraft.entity.projectile.EntityArrow) return;
            p.attackTargetEntityWithCurrentItem(e);
        }
    }
}
