/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.create.AllContent;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Worn, or put down as a block that a shaft from above fills with air. */
public class ItemBacktank extends ItemArmor {
    public ItemBacktank(ArmorMaterial m) { super(m, 0, EntityEquipmentSlot.CHEST); setMaxDamage(0); }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos at, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack h = p.getHeldItem(hand);
        BlockPos pos = w.getBlockState(at).getBlock().isReplaceable(w, at) ? at : at.offset(f);
        if (!p.canPlayerEdit(pos, f, h) || !w.mayPlace(AllContent.COPPER_BACKTANK, pos, false, f, p)) return EnumActionResult.FAIL;
        IBlockState s = AllContent.COPPER_BACKTANK.getStateForPlacement(w, pos, f, hx, hy, hz, 0, p, hand);
        if (!w.setBlockState(pos, s, 11)) return EnumActionResult.FAIL;
        AllContent.COPPER_BACKTANK.onBlockPlacedBy(w, pos, s, p, h);
        SoundType t = s.getBlock().getSoundType(s, w, pos, p);
        w.playSound(p, pos, t.getPlaceSound(), SoundCategory.BLOCKS, (t.getVolume() + 1) / 2, t.getPitch() * .8f);
        h.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    @Override public boolean showDurabilityBar(ItemStack s) { return true; }
    @Override public double getDurabilityForDisplay(ItemStack s) { return 1 - Air.in(s) / (double) Air.max(s); }
    @Override public int getRGBDurabilityForDisplay(ItemStack s) { return 0xEFEFEF; }
    @Override public boolean isEnchantable(ItemStack s) { return true; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack s, Enchantment e) { return e != net.minecraft.init.Enchantments.UNBREAKING && e != net.minecraft.init.Enchantments.MENDING && (e == AllEquipment.CAPACITY || super.canApplyAtEnchantingTable(s, e)); }
    @Override
    public void getSubItems(CreativeTabs t, NonNullList<ItemStack> l) {
        if (!isInCreativeTab(t)) return;
        l.add(new ItemStack(this));
        ItemStack full = new ItemStack(this);
        Air.set(full, Air.max(0));
        l.add(full);
    }
}
