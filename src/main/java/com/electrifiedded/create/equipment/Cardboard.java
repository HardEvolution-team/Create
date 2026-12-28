/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.archaiclib.modern.item.ModernTools;
import com.electrifiedded.create.AllContent;
import net.minecraft.enchantment.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.fml.common.eventhandler.*;

/** Armour to hide in while sneaking, and a sword that hurts nobody but insects. */
public final class Cardboard {
    private Cardboard() {}
    public static final class Armor extends ItemArmor {
        Armor(ArmorMaterial m, EntityEquipmentSlot s) { super(m, 0, s); }
        @Override public int getItemBurnTime(ItemStack s) { return 1000; }
    }
    public static final class Sword extends ModernTools.Sword {
        Sword(ToolMaterial t) { super(t, 3, 1); setMaxDamage(0); }
        @Override public int getItemBurnTime(ItemStack s) { return 1000; }
        @Override public boolean canApplyAtEnchantingTable(ItemStack s, Enchantment e) { return e == Enchantments.KNOCKBACK; }
        @Override public boolean isBookEnchantable(ItemStack s, ItemStack b) { return EnchantmentHelper.getEnchantments(b).keySet().stream().allMatch(e -> e == Enchantments.KNOCKBACK); }
    }

    /** sits in the box and is nobody */
    public static boolean hidden(Entity e) {
        if (!(e instanceof EntityLivingBase) || !e.isSneaking() || e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isFlying) return false;
        for (EntityEquipmentSlot s : EntityEquipmentSlot.values()) if (s.getSlotType() == EntityEquipmentSlot.Type.ARMOR && !(((EntityLivingBase) e).getItemStackFromSlot(s).getItem() instanceof Armor)) return false;
        return true;
    }

    @SubscribeEvent
    public static void forget(LivingEvent.LivingUpdateEvent ev) {
        if (ev.getEntity().world.isRemote || ev.getEntity().ticksExisted % 16 != 0 || !(ev.getEntity() instanceof EntityLiving)) return;
        EntityLiving e = (EntityLiving) ev.getEntity();
        if (hidden(e.getAttackTarget())) e.setAttackTarget(null);
        if (hidden(e.getRevengeTarget())) e.setRevengeTarget(null);
    }
    /** nobody begins either */
    @SubscribeEvent
    public static void target(LivingSetAttackTargetEvent e) { if (e.getTarget() != null && e.getEntityLiving() instanceof EntityLiving && hidden(e.getTarget())) ((EntityLiving) e.getEntityLiving()).setAttackTarget(null); }
    @SubscribeEvent public static void seen(PlayerEvent.Visibility e) { if (hidden(e.getEntityPlayer())) e.modifyVisibility(0); }

    @SubscribeEvent
    public static void bonk(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getItemStack().getItem() == AllContent.CARDBOARD_SWORD) e.getWorld().playSound(e.getEntityPlayer(), e.getPos(), AllEquipment.BONK, SoundCategory.PLAYERS, .5f, 1.85f);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hit(AttackEntityEvent ev) {
        EntityPlayer p = ev.getEntityPlayer();
        ItemStack s = p.getHeldItemMainhand();
        if (s.getItem() != AllContent.CARDBOARD_SWORD || !(ev.getTarget() instanceof EntityLivingBase)) return;
        EntityLivingBase t = (EntityLivingBase) ev.getTarget();
        if (t.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD) return;
        ev.setCanceled(true);
        if (p.world.isRemote) return;
        p.world.playSound(null, p.posX, p.posY, p.posZ, AllEquipment.BONK, SoundCategory.PLAYERS, .75f, 1.85f);
        float k = 2 + EnchantmentHelper.getKnockbackModifier(p) + (p.isSprinting() && p.getCooledAttackStrength(.5f) > .9f ? 1 : 0);
        float yaw = p.rotationYaw * .017453292f;
        t.dismountRidingEntity();
        t.knockBack(p, k * .5f, MathHelper.sin(yaw), -MathHelper.cos(yaw));
        t.velocityChanged = true;
        if (!(t instanceof EntityPlayer) && !t.isCreatureType(EnumCreatureType.MONSTER, false)) t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 9, true, false));
        p.motionX *= .6; p.motionZ *= .6;
        p.setSprinting(false);
    }
}
