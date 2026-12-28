/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.create.*;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.*;

/** Pressure in the backtank that somebody wears. */
public final class Air {
    private Air() {}

    public static ItemStack tank(EntityLivingBase e) { ItemStack s = e.getItemStackFromSlot(EntityEquipmentSlot.CHEST); return s.getItem() instanceof ItemBacktank ? s : ItemStack.EMPTY; }
    public static int max(int level) { return CreateConfig.tankAir + CreateConfig.tankAirPerLevel * level; }
    public static int max(ItemStack s) { return max(EnchantmentHelper.getEnchantmentLevel(AllEquipment.CAPACITY, s)); }
    public static int in(ItemStack s) { return s.hasTagCompound() ? Math.min(s.getTagCompound().getInteger("Air"), max(s)) : 0; }
    public static void set(ItemStack s, int air) { if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound()); s.getTagCompound().setInteger("Air", air); }

    static void use(EntityLivingBase e, ItemStack s, int n) {
        int was = in(s), now = Math.max(0, was - n), max = max(s);
        set(s, now);
        if (!(e instanceof EntityPlayerMP)) return;
        if (now <= max / 10 && was > max / 10) warn((EntityPlayerMP) e, false);
        if (now <= 1 && was > 1) warn((EntityPlayerMP) e, true);
    }
    private static void warn(EntityPlayerMP p, boolean empty) {
        p.world.playSound(null, p.getPosition(), AllEquipment.DENY, SoundCategory.PLAYERS, 1, 1.25f);
        p.world.playSound(null, p.getPosition(), AllContent.STEAM, SoundCategory.PLAYERS, .5f, .5f);
        ITextComponent t = new TextComponentString("\u26A0 ");
        t.getStyle().setColor(empty ? TextFormatting.RED : TextFormatting.GOLD);
        ITextComponent m = new TextComponentTranslation(empty ? "create.backtank.depleted" : "create.backtank.low");
        m.getStyle().setColor(TextFormatting.GRAY);
        p.connection.sendPacket(new SPacketTitle(10, 40, 10));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE, t.appendSibling(m)));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE, new TextComponentString("")));
    }

    /** air instead of wear on a tool that a full tank serves so many times */
    static boolean spares(EntityLivingBase e, int uses) {
        if (uses == 0 || e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isCreativeMode) return true;
        ItemStack s = tank(e);
        if (in(s) <= 0) return false;
        use(e, s, Math.max(CreateConfig.tankAir / uses, 1));
        return true;
    }
}
