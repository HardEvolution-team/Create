package com.electrifiedded.create;

import com.electrifiedded.archaiclib.modern.data.ModernLang;
import com.electrifiedded.archaiclib.modern.goggles.Goggles;
import com.electrifiedded.archaiclib.modern.value.ValueBoxes;
import com.electrifiedded.archaiclib.original.OriginalModAssets;
import com.electrifiedded.create.kinetics.PlacementRules;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/** Unofficial 1.12.2 port of Create. Code: MIT (see LICENSE.md). No asset is shipped, all come from the original jar. */
@Mod(modid = Reference.MOD_ID, name = Reference.MOD_NAME, version = Reference.VERSION, dependencies = "required-after:archaiclib@[3.49,)")
public class CreateMod {
    @SidedProxy(clientSide = "com.electrifiedded.create.client.ClientProxy", serverSide = "com.electrifiedded.create.CommonProxy")
    public static CommonProxy proxy;
    public static final org.apache.logging.log4j.Logger LOG = org.apache.logging.log4j.LogManager.getLogger(Reference.MOD_NAME);

    static { net.minecraftforge.fluids.FluidRegistry.enableUniversalBucket(); }

    public CreateMod() {
        ModernLang.install(Reference.MOD_ID);
        OriginalModAssets.require(Reference.MOD_ID, "create", "create-1.21.1-6.0.10.jar - Create 6.0.10 for 1.21.1",
                "https://www.curseforge.com/minecraft/mc-mods/create/files/7963363", "create");
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        CreateConfig.load(e.getSuggestedConfigurationFile());
        ValueBoxes.install();
        com.electrifiedded.archaiclib.modern.net.TileMessages.install();
        com.electrifiedded.archaiclib.modern.gui.MenuMessages.install();
        CreateNet.install();
        PlacementRules.init();
        AllContent.init(this);
        com.electrifiedded.create.schematic.AllSchematics.late();
        net.minecraftforge.fml.common.registry.EntityRegistry.registerModEntity(new net.minecraft.util.ResourceLocation(Reference.MOD_ID, "gantry_contraption"), com.electrifiedded.create.contraption.EntityGantry.class, Reference.MOD_ID + ".gantry_contraption", 1, this, 160, 3, false);
        net.minecraftforge.fml.common.registry.EntityRegistry.registerModEntity(new net.minecraft.util.ResourceLocation(Reference.MOD_ID, "contraption"), com.electrifiedded.create.contraption.EntityCart.class, Reference.MOD_ID + ".contraption", 2, this, 160, 3, false);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(com.electrifiedded.create.contraption.EntityCart.class);
        com.electrifiedded.create.contraption.ItemSuperGlue.install();
        AllRecipes.init();
        AllAwards.init();
        proxy.preInit();
        Goggles.install(new ItemStack(AllContent.GOGGLES), ItemGoggles::worn);
    }

    @Mod.EventHandler
    public void stopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent e) { com.electrifiedded.create.packages.Logistics.stopped(); com.electrifiedded.create.trains.AllTrains.stopped(); }
    @Mod.EventHandler
    public void init(net.minecraftforge.fml.common.event.FMLInitializationEvent e) { com.electrifiedded.create.schematic.NewerFiles.init(); proxy.init(); }
}
