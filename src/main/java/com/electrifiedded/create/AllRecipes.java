package com.electrifiedded.create;

import com.electrifiedded.archaiclib.jei.ArchaicJei;
import com.electrifiedded.archaiclib.modern.recipe.*;
import com.electrifiedded.create.material.AllMaterials;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.*;

/** The recipes of the original jar. */
public final class AllRecipes {
    private AllRecipes() {}

    public static final String MILLING = "create:milling", PRESSING = "create:pressing", APPLICATION = "create:item_application", MIXING = "create:mixing", COMPACTING = "create:compacting",
            CRUSHING = "create:crushing", CUTTING = "create:cutting", SPLASHING = "create:splashing", HAUNTING = "create:haunting", POLISHING = "create:sandpaper_polishing", FILLING = "create:filling", EMPTYING = "create:emptying", STONECUTTING = "minecraft:stonecutting", MECHANICAL_CRAFTING = "create:mechanical_crafting", DEPLOYING = "create:deploying", ASSEMBLY = "create:sequenced_assembly";
    // no stripped logs in 1.12: casings are made on any log
    public static final ModernRecipes ALL = new ModernRecipes(Reference.MOD_ID, "create").grid(MECHANICAL_CRAFTING).machine(MILLING, PRESSING, APPLICATION, MIXING, COMPACTING, CRUSHING, CUTTING, SPLASHING, HAUNTING, POLISHING, FILLING, EMPTYING, STONECUTTING, DEPLOYING).sequences(ASSEMBLY).tag("minecraft:axes", AllRecipes::axes)
            .tag("c:stripped_logs", "logWood").tag("c:barrels/wooden", "chestWood").tag("c:ores/copper", "oreCopper")
            // 1.12 has no kelp: belts are made of leather
            .item("minecraft:dried_kelp", () -> new ItemStack(net.minecraft.init.Items.LEATHER))
            .item("minecraft:dried_kelp_block", () -> new ItemStack(net.minecraft.init.Items.LEATHER))
            .item("minecraft:copper_ingot", () -> new ItemStack(AllMaterials.COPPER_INGOT))
            // 1.12 has no amethyst
            .item("minecraft:amethyst_shard", () -> new ItemStack(net.minecraft.init.Items.QUARTZ));

    /** besides their own recipes: shapeless crafting for the mixer, four or nine of the same for the press */
    public static final RecipeIndex MIXER = new RecipeIndex(() -> with(MIXING, mixes())),
            PRESS = new RecipeIndex(() -> with(COMPACTING, CreateConfig.squareInPress ? RecipeIndex.compressing(COMPACTING) : Collections.emptyList()));

    private static List<ModernRecipes.Processing> mixes() {
        List<ModernRecipes.Processing> l = new ArrayList<>(com.electrifiedded.archaiclib.modern.recipe.PotionMixing.all(MIXING, com.electrifiedded.archaiclib.modern.recipe.IHeater.HEATED));
        if (CreateConfig.shapelessInMixer) l.addAll(RecipeIndex.shapeless(MIXING));
        return l;
    }
    private static List<ModernRecipes.Processing> with(String type, List<ModernRecipes.Processing> more) {
        List<ModernRecipes.Processing> l = new ArrayList<>(ALL.all(type));
        l.addAll(more);
        return l;
    }

    private static net.minecraft.item.crafting.Ingredient axes() {
        List<ItemStack> l = new ArrayList<>();
        for (net.minecraft.item.Item i : net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS) if (i instanceof net.minecraft.item.ItemAxe) l.add(new ItemStack(i, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        return net.minecraft.item.crafting.Ingredient.fromStacks(l.toArray(new ItemStack[0]));
    }
    /** what a deployer does with the item in its hand; assemblies come first */
    public static List<List<ModernRecipes.Processing>> deploying() { return Arrays.asList(ALL.steps(DEPLOYING), ALL.all(DEPLOYING), ALL.all(APPLICATION)); }
    @SuppressWarnings("deprecation")
    public static String describe(com.electrifiedded.archaiclib.modern.recipe.Assembly.Step s) {
        String k = "create.recipe.assembly.";
        if (s.type.equals(PRESSING)) return net.minecraft.util.text.translation.I18n.translateToLocal(k + "pressing");
        if (s.type.equals(CUTTING)) return net.minecraft.util.text.translation.I18n.translateToLocal(k + "cutting");
        if (s.type.equals(FILLING)) return net.minecraft.util.text.translation.I18n.translateToLocalFormatted(k + "spout_filling_fluid", s.fluids.get(0).getLocalizedName());
        ItemStack[] m = s.inputs.size() < 2 ? new ItemStack[0] : s.inputs.get(1).getMatchingStacks();
        return net.minecraft.util.text.translation.I18n.translateToLocalFormatted(k + "deploying_item", m.length == 0 ? "?" : m[0].getDisplayName());
    }
    /** one page for each assembly: everything that goes in, and what may come out */
    private static List<ModernRecipes.Processing> assemblies() {
        List<ModernRecipes.Processing> l = new ArrayList<>();
        for (com.electrifiedded.archaiclib.modern.recipe.Assembly a : ALL.assemblies()) {
            List<net.minecraft.item.crafting.Ingredient> in = new ArrayList<>(Collections.singletonList(a.input));
            List<net.minecraftforge.fluids.FluidStack> fluids = new ArrayList<>();
            for (com.electrifiedded.archaiclib.modern.recipe.Assembly.Step s : a.steps) { if (s.inputs.size() > 1) in.addAll(s.inputs.subList(1, s.inputs.size())); fluids.addAll(s.fluids); }
            float all = 0;
            for (ModernRecipes.Output o : a.results) all += o.chance;
            List<ModernRecipes.Output> out = new ArrayList<>();
            for (ModernRecipes.Output o : a.results) out.add(new ModernRecipes.Output(o.stack, o.chance / all));
            l.add(new ModernRecipes.Processing(a.id, ASSEMBLY, in, out, 0, fluids, Collections.emptyList(), 0));
        }
        return l;
    }
    private static List<ModernRecipes.Processing> cutting;
    /** the recipes of the saw; 1.12 has no stripped logs in between: a log gives six planks at once */
    public static List<ModernRecipes.Processing> cutting() {
        if (cutting != null) return cutting;
        List<ModernRecipes.Processing> l = new ArrayList<>(ALL.all(CUTTING));
        for (net.minecraft.item.crafting.IRecipe r : net.minecraft.item.crafting.CraftingManager.REGISTRY) {
            List<net.minecraft.item.crafting.Ingredient> in = new ArrayList<>(r.getIngredients());
            in.removeIf(i -> i == net.minecraft.item.crafting.Ingredient.EMPTY);
            ItemStack out = r.getRecipeOutput();
            if (in.size() != 1 || r.isDynamic() || out.isEmpty() || out.getCount() != 4 || !ore(out, "plankWood")) continue;
            ItemStack[] m = in.get(0).getMatchingStacks();
            if (m.length == 0 || !ore(m[0], "logWood")) continue;
            l.add(new ModernRecipes.Processing(r.getRegistryName() + "_sawing", CUTTING, in, Collections.singletonList(new ModernRecipes.Output(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(out, 6), 1)), 50));
        }
        l.addAll(ALL.all(STONECUTTING));
        l.addAll(ALL.steps(CUTTING));
        return cutting = l;
    }
    private static boolean ore(ItemStack s, String name) {
        for (int i : net.minecraftforge.oredict.OreDictionary.getOreIDs(s)) if (net.minecraftforge.oredict.OreDictionary.getOreName(i).equals(name)) return true;
        return false;
    }

    /** for mechanical crafters: the crafting table's recipes and their own */
    @javax.annotation.Nullable
    public static net.minecraft.item.crafting.IRecipe crafting(net.minecraft.inventory.InventoryCrafting v, net.minecraft.world.World w) {
        if (CreateConfig.craftingInCrafter) { net.minecraft.item.crafting.IRecipe r = net.minecraft.item.crafting.CraftingManager.findMatchingRecipe(v, w); if (r != null) return r; }
        for (net.minecraft.item.crafting.IRecipe r : ALL.gridRecipes(MECHANICAL_CRAFTING)) if (r.matches(v, w)) return r;
        return null;
    }
    private static List<ArchaicJei.GridRecipe> grids() {
        List<ArchaicJei.GridRecipe> l = new ArrayList<>();
        for (net.minecraft.item.crafting.IRecipe r : ALL.gridRecipes(MECHANICAL_CRAFTING)) {
            net.minecraftforge.common.crafting.IShapedRecipe s = (net.minecraftforge.common.crafting.IShapedRecipe) r;
            List<List<ItemStack>> in = new ArrayList<>();
            for (net.minecraft.item.crafting.Ingredient i : r.getIngredients()) in.add(Arrays.asList(i.getMatchingStacks()));
            l.add(new ArchaicJei.GridRecipe(s.getRecipeWidth(), s.getRecipeHeight(), in, r.getRecipeOutput(), false));
        }
        return l;
    }
    private static com.electrifiedded.archaiclib.modern.air.AirProcesses.Recipes air(String type) {
        return (s, r) -> { ModernRecipes.Processing p = ALL.find(type, s); return p == null ? null : p.roll(r); };
    }

    /** furnace recipes as the fan makes them */
    private static List<ModernRecipes.Processing> smelting(boolean food) {
        List<ModernRecipes.Processing> l = new ArrayList<>();
        net.minecraft.item.crafting.FurnaceRecipes.instance().getSmeltingList().forEach((in, out) -> {
            if (!in.isEmpty() && !out.isEmpty() && com.electrifiedded.archaiclib.modern.air.AirProcesses.isFood(in) == food)
                l.add(new ModernRecipes.Processing("smelting/" + l.size(), "", Collections.singletonList(net.minecraft.item.crafting.Ingredient.fromStacks(in)), Collections.singletonList(new ModernRecipes.Output(out, 1)), 0));
        });
        return l;
    }

    private static void attributes() {
        com.electrifiedded.archaiclib.modern.filter.ItemAttributes.add("washable", s -> ALL.find(SPLASHING, s) != null);
        com.electrifiedded.archaiclib.modern.filter.ItemAttributes.add("hauntable", s -> ALL.find(HAUNTING, s) != null);
        com.electrifiedded.archaiclib.modern.filter.ItemAttributes.add("crushable", s -> ALL.find(CRUSHING, s) != null || ALL.find(MILLING, s) != null);
    }

    static void init() {
        attributes();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(AllRecipes.class);
        ALL.install();
        ItemApplication.install(ALL, APPLICATION);
        category(MILLING, "milling", AllContent.MILLSTONE);
        category(PRESSING, "pressing", AllContent.MECHANICAL_PRESS);
        category(MIXING, "mixing", AllContent.MECHANICAL_MIXER).heat(HEAT).from(() -> new ItemStack(AllContent.BASIN));
        category(COMPACTING, "packing", AllContent.MECHANICAL_PRESS).heat(HEAT).from(() -> new ItemStack(AllContent.BASIN));
        com.electrifiedded.archaiclib.modern.air.AirProcesses.install(air(SPLASHING), air(HAUNTING));
        category(CRUSHING, "crushing", AllContent.CRUSHING_WHEEL);
        category(CUTTING, "sawing", () -> { List<ModernRecipes.Processing> l = new ArrayList<>(cutting()); l.removeAll(ALL.all(STONECUTTING)); l.removeAll(ALL.steps(CUTTING)); return l; }, () -> new ItemStack(AllContent.MECHANICAL_SAW));
        category(STONECUTTING, "block_cutting", AllContent.MECHANICAL_SAW);
        ArchaicJei.registerGridCategory(new ArchaicJei.GridCategory(MECHANICAL_CRAFTING, Reference.MOD_NAME, "create.recipe.mechanical_crafting", 5, 5, ItemStack.EMPTY, AllRecipes::grids).from(AllContent.MECHANICAL_CRAFTER));
        category(SPLASHING, "fan_washing", AllContent.ENCASED_FAN);
        category(HAUNTING, "fan_haunting", AllContent.ENCASED_FAN);
        category("create:fan_smoking", "fan_smoking", () -> smelting(true), () -> new ItemStack(AllContent.ENCASED_FAN));
        category("create:fan_blasting", "fan_blasting", () -> smelting(false), () -> new ItemStack(AllContent.ENCASED_FAN));
        category(POLISHING, "sandpaper_polishing", () -> ALL.all(POLISHING), () -> new ItemStack(AllContent.SAND_PAPER));
        category(FILLING, "spout_filling", AllContent.SPOUT);
        category(EMPTYING, "draining", AllContent.ITEM_DRAIN);
        com.electrifiedded.archaiclib.modern.fluid.FluidItems.recipes(() -> ALL.all(EMPTYING), () -> ALL.steps(FILLING));
        com.electrifiedded.archaiclib.modern.fluid.FluidItems.recipes(Collections::emptyList, () -> ALL.all(FILLING));
        category(DEPLOYING, "deploying", AllContent.DEPLOYER);
        category(ASSEMBLY, "sequenced_assembly", AllRecipes::assemblies, () -> new ItemStack(AllContent.DEPLOYER));
        category(APPLICATION, "item_application", AllContent.ANDESITE_CASING);
    }

    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public static void copper(net.minecraftforge.event.RegistryEvent.Register<net.minecraft.item.crafting.IRecipe> e) {
        net.minecraftforge.oredict.OreDictionary.registerOre("ingotCopper", AllMaterials.COPPER_INGOT);
        net.minecraftforge.oredict.OreDictionary.registerOre("oreCopper", AllMaterials.COPPER_ORE);
        GameRegistry.addSmelting(AllMaterials.COPPER_ORE, new ItemStack(AllMaterials.COPPER_INGOT), .7f);
    }

    private static final String HEAT = "create.recipe.heat_requirement.";

    private static ArchaicJei.MachineCategory category(String type, String name, Block icon) { return category(type, name, () -> ALL.all(type), () -> new ItemStack(icon)); }
    private static ArchaicJei.MachineCategory category(String type, String name, java.util.function.Supplier<List<ModernRecipes.Processing>> all, java.util.function.Supplier<ItemStack> icon) {
        ArchaicJei.MachineCategory c = new ArchaicJei.MachineCategory(type, Reference.MOD_NAME, "create.recipe." + name, all, icon);
        ArchaicJei.registerMachineCategory(c);
        return c;
    }
}
