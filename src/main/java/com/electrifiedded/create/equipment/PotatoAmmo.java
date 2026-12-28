/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.create.Reference;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.*;

/** What the cannon shoots, with the numbers of the original. */
public final class PotatoAmmo {
    interface Ground { boolean land(World w, BlockPos p, EnumFacing side); }
    float damage, knock = 1, fast = 1, pitch = 1;
    int reload = 10, split = 1, fire;
    boolean sticky;
    /** tumbles, or flies nose first */
    public boolean straight;
    Consumer<EntityLivingBase> effect = e -> {};
    @Nullable Ground ground;

    private static final Map<Item, List<Object[]>> ALL = new HashMap<>();
    private static PotatoAmmo add(float damage, int reload, float fast, float knock, float pitch, Object... items) {
        PotatoAmmo a = new PotatoAmmo();
        a.damage = damage; a.reload = reload; a.fast = fast; a.knock = knock; a.pitch = pitch;
        for (Object o : items) {
            ItemStack s = o instanceof ItemStack ? (ItemStack) o : new ItemStack((Item) o, 1, 32767);
            ALL.computeIfAbsent(s.getItem(), k -> new ArrayList<>()).add(new Object[]{s.getMetadata(), a});
        }
        return a;
    }
    private PotatoAmmo split(int n) { split = n; return this; }
    private PotatoAmmo sticky() { sticky = true; return this; }
    private PotatoAmmo straight() { straight = true; return this; }
    private PotatoAmmo fire(int s) { fire = s; return this; }
    private PotatoAmmo hit(Consumer<EntityLivingBase> e) { effect = e; return this; }
    private PotatoAmmo ground(Ground g) { ground = g; return this; }
    private static Consumer<EntityLivingBase> potion(Potion p, int level, int ticks) { return e -> e.addPotionEffect(new PotionEffect(p, ticks, level - 1)); }
    private static Ground crop(IBlockState s) { return (w, p, f) -> {
        if (f != EnumFacing.UP || w.getBlockState(p).getBlock() != Blocks.FARMLAND || !w.isAirBlock(p.up())) return false;
        return w.setBlockState(p.up(), s, 3);
    }; }
    private static Ground block(IBlockState s) { return (w, p, f) -> { BlockPos o = p.offset(f); if (!w.getBlockState(o).getBlock().isReplaceable(w, o) || !w.checkNoEntityCollision(new AxisAlignedBB(o))) return false; return w.setBlockState(o, s, 3); }; }
    private static Item own(String id) { return Item.REGISTRY.getObject(new ResourceLocation(Reference.MOD_ID, id)); }

    @Nullable
    public static PotatoAmmo of(ItemStack s) {
        if (ALL.isEmpty()) fill();
        for (Object[] o : ALL.getOrDefault(s.getItem(), Collections.emptyList())) if ((int) o[0] == 32767 || (int) o[0] == s.getMetadata()) return (PotatoAmmo) o[1];
        return null;
    }
    private static synchronized void fill() {
        if (!ALL.isEmpty()) return;
        add(5, 15, 1.25f, 1.5f, 1, Items.POTATO).ground(crop(Blocks.POTATOES.getDefaultState()));
        add(5, 15, 1.25f, .5f, 1, Items.BAKED_POTATO).fire(3);
        add(4, 12, 1.45f, .3f, 1.5f, Items.CARROT).straight().ground(crop(Blocks.CARROTS.getDefaultState()));
        add(12, 15, 1.45f, .5f, 1.5f, Items.GOLDEN_CARROT).straight();
        add(4, 10, 1.05f, .2f, 1.25f, own("chocolate_glazed_berries")).split(3);
        add(5, 15, 1.25f, .05f, 1, Items.POISONOUS_POTATO).hit(potion(MobEffects.POISON, 1, 160));
        add(3, 15, 1.2f, .05f, 1, Items.CHORUS_FRUIT).hit(PotatoAmmo::teleport);
        add(5, 10, 1.45f, .5f, 1.1f, Items.APPLE);
        add(6, 15, 1.35f, .1f, 1.1f, own("honeyed_apple")).hit(potion(MobEffects.SLOWNESS, 2, 160));
        add(1, 100, 1.45f, .05f, 1.1f, new ItemStack(Items.GOLDEN_APPLE)).hit(PotatoAmmo::cure);
        add(1, 100, 1.45f, .05f, 1.1f, new ItemStack(Items.GOLDEN_APPLE, 1, 1)).hit(e -> {
            e.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 400, 1)); e.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 6000));
            e.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 6000)); e.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 2400, 3));
        });
        add(2, 5, 1.6f, .1f, 1.6f, Items.BEETROOT).straight();
        add(3, 8, 1.45f, .1f, 1.5f, Items.MELON);
        add(5, 8, 1.45f, .1f, 1.5f, Items.SPECKLED_MELON).hit(potion(MobEffects.GLOWING, 1, 100));
        add(8, 20, .95f, 2, .9f, Item.getItemFromBlock(Blocks.MELON_BLOCK)).ground(block(Blocks.MELON_BLOCK.getDefaultState()));
        add(6, 15, .95f, 2, .9f, Item.getItemFromBlock(Blocks.PUMPKIN)).ground(block(Blocks.PUMPKIN.getDefaultState()));
        add(7, 15, 1.1f, .05f, 1.1f, Items.PUMPKIN_PIE).sticky();
        add(8, 15, 1.1f, .1f, 1, Items.CAKE).sticky();
        add(15, 20, 1.1f, .3f, 1, own("blaze_cake")).sticky().fire(12);
        add(4, 10, 1.3f, .6f, 1.3f, new ItemStack(Items.FISH), new ItemStack(Items.FISH, 1, 1), new ItemStack(Items.FISH, 1, 2), Items.COOKED_FISH).sticky().straight();
        add(4, 10, 1.1f, .4f, 1.1f, new ItemStack(Items.FISH, 1, 3)).sticky().straight().hit(e -> {
            e.addPotionEffect(new PotionEffect(MobEffects.POISON, 1200, 3)); e.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 300, 2)); e.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 300, 1));
        });
    }

    private static void teleport(EntityLivingBase e) {
        for (int i = 0; i < 16; i++) {
            Random r = e.getRNG();
            if (e.isRiding()) e.dismountRidingEntity();
            if (!e.attemptTeleport(e.posX + (r.nextDouble() - .5) * 20, MathHelper.clamp(e.posY + r.nextInt(20) - 10, 0, e.world.getActualHeight() - 1), e.posZ + (r.nextDouble() - .5) * 20)) continue;
            e.world.playSound(null, e.prevPosX, e.prevPosY, e.prevPosZ, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.PLAYERS, 1, 1);
            return;
        }
    }
    /** a weak zombie villager, as with the apple in the hand */
    private static void cure(EntityLivingBase e) {
        if (!(e instanceof EntityZombieVillager) || !e.isPotionActive(MobEffects.WEAKNESS)) return;
        net.minecraft.entity.player.EntityPlayer p = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft((net.minecraft.world.WorldServer) e.world);
        p.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE));
        ((EntityZombieVillager) e).processInteract(p, EnumHand.MAIN_HAND);
        p.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
