/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.recipe.ModernRecipes;
import com.electrifiedded.create.AllRecipes;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;

/** Polishes what is in the other hand or lies where the player looks. */
public class ItemSandPaper extends Item {
    private static final String TAG = "Polishing";
    private static final int TIME = 32;

    public ItemSandPaper() {
        setMaxStackSize(1);
        setMaxDamage(8);
    }

    private static ModernRecipes.Processing recipe(ItemStack s) { return s.isEmpty() ? null : AllRecipes.ALL.find(AllRecipes.POLISHING, s); }
    public static ItemStack polished(ItemStack paper) { NBTTagCompound t = paper.getTagCompound(); return t == null || !t.hasKey(TAG) ? ItemStack.EMPTY : new ItemStack(t.getCompoundTag(TAG)); }
    private static void hold(ItemStack paper, ItemStack s) {
        if (!s.isEmpty()) { paper.setTagInfo(TAG, s.writeToNBT(new NBTTagCompound())); return; }
        NBTTagCompound t = paper.getTagCompound();
        if (t == null) return;
        t.removeTag(TAG);
        if (t.isEmpty()) paper.setTagCompound(null);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack paper = p.getHeldItem(hand);
        if (!polished(paper).isEmpty()) { p.setActiveHand(hand); return new ActionResult<>(EnumActionResult.FAIL, paper); }
        EnumHand other = hand == EnumHand.MAIN_HAND ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
        ItemStack in = p.getHeldItem(other);
        if (recipe(in) != null) {
            if (!w.isRemote) { hold(paper, in.splitStack(1)); p.setHeldItem(other, in); }
            p.setActiveHand(hand);
            return new ActionResult<>(EnumActionResult.SUCCESS, paper);
        }
        RayTraceResult r = rayTrace(w, p, false);
        if (r == null) return new ActionResult<>(EnumActionResult.FAIL, paper);
        EntityItem found = null;
        for (EntityItem e : w.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(r.hitVec.x, r.hitVec.y, r.hitVec.z, r.hitVec.x, r.hitVec.y, r.hitVec.z).grow(1), e -> e != null && !e.isDead && recipe(e.getItem()) != null))
            if (e.getDistance(p) <= 3 && (found == null || e.getDistanceSq(r.hitVec.x, r.hitVec.y, r.hitVec.z) < found.getDistanceSq(r.hitVec.x, r.hitVec.y, r.hitVec.z))) found = e;
        if (found == null) return new ActionResult<>(EnumActionResult.FAIL, paper);
        if (!w.isRemote) {
            ItemStack s = found.getItem().copy();
            hold(paper, s.splitStack(1));
            if (s.isEmpty()) found.setDead(); else found.setItem(s);
        }
        p.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, paper);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack paper, World w, EntityLivingBase e) {
        ItemStack in = polished(paper);
        if (!(e instanceof EntityPlayer) || in.isEmpty()) return paper;
        hold(paper, ItemStack.EMPTY);
        if (w.isRemote) return paper;
        ModernRecipes.Processing r = recipe(in);
        List<ItemStack> out = r == null ? java.util.Collections.singletonList(in) : r.roll(w.rand);
        for (ItemStack s : out) ItemHandlerHelper.giveItemToPlayer((EntityPlayer) e, s);
        paper.damageItem(1, e);
        return paper;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack paper, World w, EntityLivingBase e, int left) {
        ItemStack in = polished(paper);
        if (in.isEmpty() || !(e instanceof EntityPlayer)) return;
        hold(paper, ItemStack.EMPTY);
        if (!w.isRemote) ItemHandlerHelper.giveItemToPlayer((EntityPlayer) e, in);
    }

    @Override
    public void onUsingTick(ItemStack paper, EntityLivingBase e, int left) {
        if (left % 5 == 0 && left < TIME && !e.world.isRemote) e.world.playSound(null, e.posX, e.posY, e.posZ, SoundEvents.BLOCK_SAND_HIT, SoundCategory.PLAYERS, .5f, 1.4f + e.world.rand.nextFloat() * .3f);
    }

    @Override public EnumAction getItemUseAction(ItemStack s) { return EnumAction.BOW; }
    @Override public int getMaxItemUseDuration(ItemStack s) { return TIME; }
    @Override public int getItemEnchantability() { return 1; }
    /** the tag changes while it is used */
    @Override public boolean canContinueUsing(ItemStack a, ItemStack b) { return a.getItem() == b.getItem(); }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
}
