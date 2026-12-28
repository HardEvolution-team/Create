/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.item.ItemFood;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumAction;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.items.ItemHandlerHelper;

public class ItemTea extends ItemFood {
    public ItemTea() {
        super(1, .6f, false);
        setAlwaysEdible();
        setMaxStackSize(16);
        setPotionEffect(new PotionEffect(MobEffects.HASTE, 3 * 60 * 20), 1);
    }
    @Override public EnumAction getItemUseAction(ItemStack s) { return EnumAction.DRINK; }
    @Override
    public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
        ItemStack r = super.onItemUseFinish(s, w, e), glass = new ItemStack(Items.GLASS_BOTTLE);
        if (!(e instanceof EntityPlayer) || ((EntityPlayer) e).isCreative()) return r;
        if (r.isEmpty()) return glass;
        if (!w.isRemote) ItemHandlerHelper.giveItemToPlayer((EntityPlayer) e, glass);
        return r;
    }
}
