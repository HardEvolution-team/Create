/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.item.ModernTools;
import com.electrifiedded.archaiclib.modern.kinetics.StressValues;
import com.electrifiedded.create.*;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.*;

/** Things to wear and to hold. */
public final class AllEquipment {
    private AllEquipment() {}
    public static SoundEvent FWOOMP, POTATO_HIT, BONK, DENY, CONFIRM, TICK, ERASE;

    private static final class Extra extends Enchantment {
        private final java.util.function.Supplier<Item> on;
        Extra(String id, Rarity r, EnumEnchantmentType t, EntityEquipmentSlot s, java.util.function.Supplier<Item> on) { super(r, t, new EntityEquipmentSlot[]{s}); this.on = on; setRegistryName(Reference.MOD_ID, id); setName("create." + id); }
        @Override public String getName() { return "enchantment." + name; }
        @Override public int getMaxLevel() { return 3; }
        @Override public int getMinEnchantability(int l) { return l * 10; }
        @Override public int getMaxEnchantability(int l) { return l * 10 + 15; }
        @Override public boolean canApply(ItemStack s) { return s.getItem() == on.get(); }
        @Override public boolean canApplyAtEnchantingTable(ItemStack s) { return s.getItem() == on.get(); }
    }
    public static final Enchantment CAPACITY = new Extra("capacity", Enchantment.Rarity.COMMON, EnumEnchantmentType.ARMOR_CHEST, EntityEquipmentSlot.CHEST, () -> AllContent.BACKTANK_ITEM),
            RECOVERY = new Extra("potato_recovery", Enchantment.Rarity.UNCOMMON, EnumEnchantmentType.ALL, EntityEquipmentSlot.MAINHAND, () -> AllContent.POTATO_CANNON);

    @SubscribeEvent public static void enchantments(RegistryEvent.Register<Enchantment> e) { e.getRegistry().registerAll(CAPACITY, RECOVERY); }

    public static void init(ModernContent c, Object mod) {
        SoundEvent equip = c.sound("copper_armor_equip");
        FWOOMP = c.sound("fwoomp");
        POTATO_HIT = c.sound("potato_hit");
        BONK = c.sound("cardboard_bonk");
        DENY = c.sound("deny");
        CONFIRM = c.sound("confirm");

        // feet, legs, chest, head
        ItemArmor.ArmorMaterial copper = EnumHelper.addArmorMaterial("CREATE_COPPER", "create:copper_diving", 7, new int[]{2, 4, 3, 1}, 7, equip, 0),
                paper = EnumHelper.addArmorMaterial("CREATE_CARDBOARD", "create:cardboard", 4, new int[]{1, 1, 1, 1}, 4, net.minecraft.init.SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0);
        AllContent.COPPER_BACKTANK = c.blockOnly("copper_backtank", new BlockBacktank(ModernSpec.of(Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0).noOcclusion()));
        GameRegistry.registerTileEntity(BlockBacktank.Tile.class, new ResourceLocation(Reference.MOD_ID, "backtank"));
        StressValues.impact(AllContent.COPPER_BACKTANK, 4);
        AllContent.BACKTANK_ITEM = c.item("copper_backtank", new ItemBacktank(copper));
        c.item("copper_diving_helmet", new Diving(copper, EntityEquipmentSlot.HEAD));
        c.item("copper_diving_boots", new Diving(copper, EntityEquipmentSlot.FEET));
        c.item("cardboard_helmet", new Cardboard.Armor(paper, EntityEquipmentSlot.HEAD));
        c.item("cardboard_chestplate", new Cardboard.Armor(paper, EntityEquipmentSlot.CHEST));
        c.item("cardboard_leggings", new Cardboard.Armor(paper, EntityEquipmentSlot.LEGS));
        c.item("cardboard_boots", new Cardboard.Armor(paper, EntityEquipmentSlot.FEET));
        AllContent.CARDBOARD_SWORD = c.item("cardboard_sword", new Cardboard.Sword(ModernTools.tier("create_cardboard", 0, 1, 2, 1, 1)));
        c.item("extendo_grip", new ItemExtendoGrip());
        AllContent.POTATO_CANNON = c.item("potato_cannon", new ItemPotatoCannon());
        c.item("chocolate_glazed_berries", new ItemFood(7, .8f, false));
        copper.setRepairItem(new ItemStack(com.electrifiedded.create.material.AllMaterials.COPPER_INGOT));
        paper.setRepairItem(new ItemStack(c.item("cardboard")));

        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "potato_projectile"), EntityPotato.class, Reference.MOD_ID + ".potato_projectile", 3, mod, 64, 1, true);
        AllContent.CLIPBOARD = c.block("clipboard", new Clipboard.OfBlock(ModernSpec.of(Material.WOOD, SoundType.WOOD).strength(0).noOcclusion()), Clipboard.OfItem::new);
        GameRegistry.registerTileEntity(Clipboard.Tile.class, new ResourceLocation(Reference.MOD_ID, "clipboard"));
        MinecraftForge.EVENT_BUS.register(Clipboard.class);
        TICK = c.sound("clipboard_check");
        ERASE = c.sound("clipboard_erase");
        for (net.minecraft.item.EnumDyeColor d : net.minecraft.item.EnumDyeColor.values()) {
            Toolbox.OfBlock b = c.block((d == net.minecraft.item.EnumDyeColor.SILVER ? "light_gray" : d.getName()) + "_toolbox", new Toolbox.OfBlock(ModernSpec.wood().noOcclusion(), d), q -> new net.minecraft.item.ItemBlock(q).setMaxStackSize(1));
            AllContent.TOOLBOXES.put(d, b);
        }
        GameRegistry.registerTileEntity(Toolbox.Tile.class, new ResourceLocation(Reference.MOD_ID, "toolbox"));
        Toolbox.init();
        com.electrifiedded.create.CreateNet.onServer("toolbox", Toolbox::asked);
        MinecraftForge.EVENT_BUS.register(Toolbox.class);
        AllContent.WAND_OF_SYMMETRY = c.item("wand_of_symmetry", new SymmetryWand());
        MinecraftForge.EVENT_BUS.register(SymmetryWand.class);
        Worldshaper.ZAP = c.sound("worldshaper_place");
        AllContent.WORLDSHAPER = c.item("handheld_worldshaper", new Worldshaper());
        MinecraftForge.EVENT_BUS.register(Worldshaper.class);
        AllContent.BLUEPRINT = c.item("crafting_blueprint", new Blueprint.OfItem());
        Blueprint.init();
        EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "crafting_blueprint"), Blueprint.Sheet.class, Reference.MOD_ID + ".crafting_blueprint", 4, mod, 160, Integer.MAX_VALUE, false);
        ItemExtendoGrip.install();
        MinecraftForge.EVENT_BUS.register(AllEquipment.class);
        MinecraftForge.EVENT_BUS.register(Diving.class);
        MinecraftForge.EVENT_BUS.register(Cardboard.class);
    }
}
