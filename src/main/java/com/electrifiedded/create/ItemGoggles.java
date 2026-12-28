package com.electrifiedded.create;

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.world.World;

/** Worn on the head; "use" swaps it with what is there. */
public class ItemGoggles extends ModernItem {
    public ItemGoggles() { stacksTo(1); }

    public static boolean worn(EntityPlayer p) { return p.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() instanceof ItemGoggles; }

    @Override public EntityEquipmentSlot getEquipmentSlot(ItemStack s) { return EntityEquipmentSlot.HEAD; }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        ItemStack st = p.getHeldItem(h), on = p.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        if (on.getItem() == this || net.minecraft.enchantment.EnchantmentHelper.hasBindingCurse(on)) return new ActionResult<>(EnumActionResult.FAIL, st);
        p.setItemStackToSlot(EntityEquipmentSlot.HEAD, st.copy());
        p.playSound(SoundEvents.ITEM_ARMOR_EQUIP_GENERIC, 1, 1);
        return new ActionResult<>(EnumActionResult.SUCCESS, on.copy());
    }
}
