package com.electrifiedded.create.material;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.world.ModernFeatures;
import com.electrifiedded.create.CreateConfig;
import com.electrifiedded.create.Reference;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.oredict.OreDictionary;

import java.util.Random;
import java.util.function.Supplier;

/** Ingots, sheets, crushed ores and other parts without a use of their own; the ores they come from. */
public final class AllMaterials {
    private AllMaterials() {}

    private static final String[] PARTS = {"andesite_alloy", "zinc_ingot", "brass_ingot", "copper_ingot", "raw_zinc", "copper_nugget", "zinc_nugget", "brass_nugget",
            "copper_sheet", "brass_sheet", "iron_sheet", "golden_sheet", "sturdy_sheet", "crushed_raw_iron", "crushed_raw_gold", "crushed_raw_copper", "crushed_raw_zinc",
            "crushed_raw_osmium", "crushed_raw_platinum", "crushed_raw_silver", "crushed_raw_tin", "crushed_raw_lead", "crushed_raw_quicksilver", "crushed_raw_aluminum",
            "crushed_raw_uranium", "crushed_raw_nickel", "wheat_flour", "dough", "cinder_flour", "powdered_obsidian", "rose_quartz", "polished_rose_quartz",
            "propeller", "whisk", "brass_hand", "crafter_slot_cover", "electron_tube", "transmitter", "precision_mechanism", "cardboard", "pulp"};

    public static Item COPPER_INGOT, RAW_ZINC;
    public static Block ZINC_ORE, COPPER_ORE;

    public static void init(ModernContent c) {
        for (String p : PARTS) c.item(p, new Item());
        for (String p : new String[]{"incomplete_precision_mechanism", "unprocessed_obsidian_sheet"}) c.item(p, new com.electrifiedded.archaiclib.modern.recipe.AssemblyItem(com.electrifiedded.create.AllRecipes.ALL, "create.recipe.", com.electrifiedded.create.AllRecipes::describe));
        COPPER_INGOT = c.item("copper_ingot");
        RAW_ZINC = c.item("raw_zinc");
        c.item("experience_nugget", new ItemExperienceNugget());
        c.item("tree_fertilizer", new ItemTreeFertilizer());
        c.item("refined_radiance", new Item());
        c.item("shadow_steel", new Item());
        ZINC_ORE = c.block("zinc_ore", new Ore(() -> RAW_ZINC, 2));
        // 1.12 has no copper of its own; the texture is painted, see ClientProxy
        COPPER_ORE = c.block("copper_ore", new Ore(null, 1));
        c.block("raw_zinc_block", new ModernBlock(ModernSpec.stone().strength(5, 6).tool("pickaxe", 2)));
        c.block("zinc_block", new ModernBlock(metal()));
        c.block("brass_block", new ModernBlock(metal()));
        c.block("andesite_alloy_block", new ModernBlock(ModernSpec.stone()));
        // 1.21 puts 8 veins between -63 and 70, half of that lies below the 1.12 world
        ModernFeatures.ore(ZINC_ORE::getDefaultState, 12, 4, 1, 70, () -> CreateConfig.zincOre);
        ModernFeatures.ore(COPPER_ORE::getDefaultState, 10, 8, 16, 90, AllMaterials::copperMissing);
    }

    private static ModernSpec metal() { return ModernSpec.of(Material.IRON, SoundType.METAL).strength(5, 6).tool("pickaxe", 2); }

    private static Boolean missing;
    /** no other mod brings a copper ore */
    private static boolean copperMissing() {
        if (!CreateConfig.copperOre) return false;
        if (missing == null) {
            missing = true;
            for (ItemStack s : OreDictionary.getOres("oreCopper", false)) if (!Reference.MOD_ID.equals(s.getItem().getRegistryName().getNamespace())) missing = false;
        }
        return missing;
    }

    private static final class Ore extends ModernBlock {
        /** null = drops itself */
        private final Supplier<Item> raw;
        Ore(Supplier<Item> raw, int level) { super(ModernSpec.stone().strength(3, 3).tool("pickaxe", level)); this.raw = raw; }

        @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return raw == null ? super.getItemDropped(s, r, fortune) : raw.get(); }
        @Override public int quantityDroppedWithBonus(int fortune, Random r) { return raw == null || fortune <= 0 ? 1 : Math.max(1, r.nextInt(fortune + 2)); }
        @Override public ItemStack getPickBlock(IBlockState s, net.minecraft.util.math.RayTraceResult t, net.minecraft.world.World w, BlockPos p, net.minecraft.entity.player.EntityPlayer pl) { return new ItemStack(this); }
        @Override public int getExpDrop(IBlockState s, IBlockAccess w, BlockPos p, int fortune) { return 0; }
    }
}
