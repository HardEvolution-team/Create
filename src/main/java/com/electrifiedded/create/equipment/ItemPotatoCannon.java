/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.enchantment.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.*;

import javax.annotation.Nullable;
import java.util.List;

/** Shoots food out of the inventory. */
public class ItemPotatoCannon extends ModernItem {
    public ItemPotatoCannon() { durability(100); }

    public static ItemStack ammo(EntityPlayer p) {
        for (EnumHand h : new EnumHand[]{EnumHand.OFF_HAND, EnumHand.MAIN_HAND}) if (PotatoAmmo.of(p.getHeldItem(h)) != null) return p.getHeldItem(h);
        for (int i = 0; i < p.inventory.getSizeInventory(); i++) if (PotatoAmmo.of(p.inventory.getStackInSlot(i)) != null) return p.inventory.getStackInSlot(i);
        return p.capabilities.isCreativeMode ? new ItemStack(net.minecraft.init.Items.POTATO) : ItemStack.EMPTY;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        ItemStack gun = p.getHeldItem(h), food = ammo(p);
        PotatoAmmo a = PotatoAmmo.of(food);
        if (a == null) return new ActionResult<>(EnumActionResult.PASS, gun);
        p.getCooldownTracker().setCooldown(this, a.reload);
        if (w.isRemote) return new ActionResult<>(EnumActionResult.SUCCESS, gun);
        Vec3d look = p.getLookVec(), side = new Vec3d(-look.z, 0, look.x);
        if (side.lengthSquared() < 1e-6) side = Vec3d.fromPitchYaw(0, p.rotationYaw + 90);
        side = side.normalize().scale((h == EnumHand.MAIN_HAND) == (p.getPrimaryHand() == EnumHandSide.RIGHT) ? .4 : -.4);
        Vec3d eye = p.getPositionEyes(1), at = eye.add(look.scale(.9)).add(side).add(0, -.15, 0);
        // not through a wall that is nearer than the barrel
        if (w.rayTraceBlocks(eye, at) != null) at = eye;
        Vec3d v = look.scale(2 * a.fast);
        Vec3d up = look.crossProduct(side).normalize(), flat = side.normalize();
        float turn = itemRand.nextFloat() * 360;
        for (int i = 0; i < a.split; i++) {
            Vec3d m = v;
            if (a.split > 1) {
                double r = Math.toRadians(turn + i * 360f / a.split + 40 * (itemRand.nextFloat() - .5f));
                m = v.add(flat.scale(.1 * Math.cos(r))).add(up.scale(.1 * Math.sin(r)));
            }
            EntityPotato e = new EntityPotato(w, p, food, gun, i == 0);
            e.setPosition(at.x, at.y, at.z);
            e.motionX = m.x; e.motionY = m.y; e.motionZ = m.z;
            w.spawnEntity(e);
        }
        w.playSound(null, at.x, at.y, at.z, AllEquipment.FWOOMP, SoundCategory.PLAYERS, 1, a.pitch + (itemRand.nextFloat() - .5f) / 4);
        ((net.minecraft.world.WorldServer) w).spawnParticle(EnumParticleTypes.CLOUD, at.x + look.x * .4, at.y + look.y * .4, at.z + look.z * .4, 3, .02, .02, .02, .03);
        if (!p.capabilities.isCreativeMode) food.shrink(1);
        if (!Air.spares(p, CreateConfig.cannonShots)) gun.damageItem(1, p);
        return new ActionResult<>(EnumActionResult.SUCCESS, gun);
    }
    @Override public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing f, float x, float y, float z) { return onItemRightClick(w, p, h).getType(); }

    @Override public boolean canDestroyBlockInCreative(World w, BlockPos p, ItemStack s, EntityPlayer e) { return false; }
    @Override public boolean onEntitySwing(EntityLivingBase e, ItemStack s) { return true; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    @Override public int getItemEnchantability() { return 1; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack s, Enchantment e) { return e == AllEquipment.RECOVERY || e == Enchantments.POWER || e == Enchantments.PUNCH || e == Enchantments.FLAME || e == Enchantments.LOOTING || super.canApplyAtEnchantingTable(s, e); }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        super.addInformation(s, w, l, f);
        EntityPlayer p = net.minecraft.client.Minecraft.getMinecraft().player;
        ItemStack food = p == null ? ItemStack.EMPTY : ammo(p);
        PotatoAmmo a = PotatoAmmo.of(food);
        if (a == null) return;
        int power = EnchantmentHelper.getEnchantmentLevel(Enchantments.POWER, s), punch = EnchantmentHelper.getEnchantmentLevel(Enchantments.PUNCH, s);
        l.add("");
        l.add(TextFormatting.GRAY + food.getDisplayName() + ":");
        line(l, "attack_damage", a.damage * (1 + power * .2f), power > 0);
        line(l, "reload_ticks", a.reload, false);
        line(l, "knockback", a.knock + punch * .5f, punch > 0);
    }
    @SideOnly(Side.CLIENT)
    private static void line(List<String> l, String key, float v, boolean more) {
        l.add(" " + TextFormatting.DARK_GREEN + net.minecraft.client.resources.I18n.format("create.potato_cannon.ammo." + key, (more ? TextFormatting.GREEN : "") + (v == (int) v ? String.valueOf((int) v) : String.valueOf(Math.round(v * 100) / 100f)) + TextFormatting.DARK_GREEN));
    }
}
