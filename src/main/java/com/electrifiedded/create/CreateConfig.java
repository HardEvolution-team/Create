package com.electrifiedded.create;

import com.electrifiedded.archaiclib.modern.kinetics.KineticConfig;
import net.minecraftforge.common.config.Configuration;

import java.io.File;

public final class CreateConfig {
    private CreateConfig() {}
    public static int displayLinkRange, toolboxRange, wandRange, maxSchematics, maxSchematicSize, cannonDelay, shotsPerGunpowder;
    public static boolean printsAir;
    public static int crushingDamage = 4, fanPush = 20, fanPull = 20, fanArgmax = 256;
    public static boolean bulkCutting;
    public static int maxBeltLength = 20, extractionTimer = 8, brassTunnelTimer = 10, tankCapacity = 8, tankHeight = 32, armRange = 5;
    public static int windmillSails = 8, chassisRange = 16, pistonPoles = 64, ropeLength = 384, rollerDepth = 12;
    public static int tankAir = 900, tankAirPerLevel = 300, gripUses = 1000, cannonShots = 200;
    public static boolean harvestPartial, harvesterReplants = true;
    public static boolean zincOre, copperOre, palettes, stoneDeposits, copperAges, bulkPressing, shapelessInMixer, squareInPress, craftingInCrafter;

    public static int portRange = 5, chainCapacity = 20, gaugeTimer = 100, chainLength = 32, chainWays = 4;
    public static int trackLength = 32, assemblyLength = 128, bogeyCount = 20;
    public static double trainSpeed = 28, trainTurnSpeed = 14, trainAcceleration = 3, poweredSpeed = 40, poweredTurnSpeed = 20, poweredAcceleration = 3, manualSpeed = .75;
    /** loudness of machines from near; 0 = off */
    public static float ambientSounds = .1f;
    public static boolean trainsHurt = true;
    static void load(File f) {
        Configuration c = new Configuration(f);
        KineticConfig.stress = !c.getBoolean("disableStress", "kinetics", false, "Rotation networks never get overstressed.");
        KineticConfig.maxRpm = c.getInt("maxRotationSpeed", "kinetics", 256, 64, 65535, "In rpm; faster parts break.");
        KineticConfig.mediumRpm = c.getFloat("mediumSpeed", "kinetics", 30, 0, 4096, "In rpm; from here on a speed counts as medium.");
        KineticConfig.fastRpm = c.getFloat("fastSpeed", "kinetics", 100, 0, 65535, "In rpm; from here on a speed counts as fast.");
        KineticConfig.validationTicks = c.getInt("kineticValidationFrequency", "kinetics", 60, 5, 12000, "Ticks between checks that the source of a part still turns.");
        ambientSounds = c.getFloat("ambientSounds", "client", .1f, 0, 1, "How loud turning parts are from near; 0 = silent.");
        crushingDamage = c.getInt("crushingDamage", "kinetics", 4, 0, 10000, "Of crushing wheels to mobs.");
        fanPush = c.getInt("fanPushDistance", "kinetics", 20, 5, 1000, "Blocks a fan blows at most.");
        fanPull = c.getInt("fanPullDistance", "kinetics", 20, 5, 1000, "Blocks a fan draws from at most.");
        fanArgmax = c.getInt("fanRotationArgmax", "kinetics", 256, 64, 65535, "Rpm at which a fan reaches farthest.");
        com.electrifiedded.archaiclib.modern.air.AirProcess.time = c.getInt("fanProcessingTime", "kinetics", 150, 1, 72000, "Ticks a fan works on 16 items.");
        maxBeltLength = c.getInt("maxBeltLength", "kinetics", 20, 5, 1000, "In blocks.");
        brassTunnelTimer = c.getInt("brassTunnelTimer", "logistics", 10, 1, 10, "Ticks between two attempts of a brass tunnel to deal out what it holds.");
        armRange = c.getInt("mechanicalArmRange", "logistics", 5, 1, 32, "Blocks a mechanical arm reaches.");
        extractionTimer = c.getInt("defaultExtractionTimer", "logistics", 8, 1, 1200, "Ticks between two items that a funnel takes out of an inventory.");
        com.electrifiedded.archaiclib.modern.redstone.LinkNetwork.range = c.getInt("linkRange", "logistics", 256, 1, 100000, "Blocks between two redstone links that still hear each other.");
        tankCapacity = c.getInt("fluidTankCapacity", "fluids", 8, 1, 1000, "Buckets that a tank holds per block.");
        tankHeight = c.getInt("fluidTankMaxHeight", "fluids", 32, 1, 256, "Blocks a tank can be high.");
        com.electrifiedded.archaiclib.modern.fluid.pipe.PipeGraph.range = c.getInt("mechanicalPumpRange", "fluids", 16, 1, 1000, "Pipes that a pump reaches on each side.");
        com.electrifiedded.archaiclib.modern.fluid.pipe.OpenEnd.placesSources = com.electrifiedded.archaiclib.modern.fluid.FluidArea.placesSources = c.getBoolean("pipesPlaceFluidSourceBlocks", "fluids", true, "Open pipes and hoses put source blocks into the world.");
        com.electrifiedded.archaiclib.modern.fluid.FluidArea.range = c.getInt("hosePulleyRange", "fluids", 128, 1, 1000, "Blocks a hose pulley reaches around it.");
        com.electrifiedded.archaiclib.modern.fluid.FluidArea.endlessFrom = c.getInt("hosePulleyBlockThreshold", "fluids", 10000, -1, 1000000, "A lake of so many blocks counts as endless; -1 = never.");
        com.electrifiedded.archaiclib.modern.fluid.FluidArea.fillsEndless = c.getBoolean("fillInfinite", "fluids", false, "Hose pulleys go on filling endless lakes.");
        bulkPressing = c.getBoolean("bulkPressing", "recipes", false, "The press works on a whole stack at once.");
        bulkCutting = c.getBoolean("bulkCutting", "recipes", false, "The saw cuts a whole stack at once.");
        shapelessInMixer = c.getBoolean("allowShapelessInMixer", "recipes", true, "The mixer makes shapeless crafting recipes too.");
        squareInPress = c.getBoolean("allowShapedSquareInPress", "recipes", true, "The press over a basin makes crafting recipes of four or nine equal items.");
        craftingInCrafter = c.getBoolean("allowRegularCraftingInCrafter", "recipes", true, "Mechanical crafters make the recipes of the crafting table too.");
        zincOre = c.getBoolean("zincOre", "worldgen", true, "Zinc ore in new chunks.");
        copperOre = c.getBoolean("copperOre", "worldgen", true, "Copper ore in new chunks, as long as no other mod has one.");
        stoneDeposits = c.getBoolean("stoneDeposits", "worldgen", true, "Layered deposits of asurine, crimsite, limestone, ochrum, scoria, scorchia and veridium in new chunks.");
        palettes = c.getBoolean("palettes", "decoration", true, "The cut stones and copper roofs (about 200 blocks). Off: their ids stay free.");
        copperAges = c.getBoolean("copperWeathers", "decoration", true, "Copper tiles and shingles turn green with time.");
        com.electrifiedded.archaiclib.modern.block.ModernSeat.hostile = c.getBoolean("seatHostileMobs", "logistics", true, "Monsters sit down on seats too.");
        com.electrifiedded.archaiclib.modern.contraption.Contraption.maxBlocks = c.getInt("maxBlocksMoved", "contraptions", 2048, 1, 100000, "Blocks that can move together.");
        windmillSails = c.getInt("windmillSailsPerRPM", "contraptions", 8, 1, 10000, "Sails a windmill needs at least, and for each rpm.");
        chassisRange = c.getInt("maxChassisRange", "contraptions", 16, 1, 1000, "Blocks a chassis reaches.");
        pistonPoles = c.getInt("maxPistonPoles", "contraptions", 64, 1, 1000, "Poles behind a mechanical piston.");
        ropeLength = c.getInt("maxRopeLength", "contraptions", 384, 1, 1000, "Blocks a rope of a pulley is long.");
        rollerDepth = c.getInt("rollerFillDepth", "contraptions", 12, 1, 1000, "Layers that a mechanical roller fills up below it.");
        com.electrifiedded.archaiclib.modern.cart.CartLinks.longest = c.getInt("maxCartCouplingLength", "contraptions", 32, 1, 1000, "Blocks between two coupled minecarts.");
        harvestPartial = c.getBoolean("harvestPartiallyGrown", "contraptions", false, "Harvesters cut crops that are not ripe too.");
        harvesterReplants = c.getBoolean("harvesterReplants", "contraptions", true, "Harvesters plant again what they cut.");
        tankAir = c.getInt("airInBacktank", "equipment", 900, 1, 1000000, "Seconds of breath in a full backtank.");
        tankAirPerLevel = c.getInt("enchantedBacktankCapacity", "equipment", 300, 1, 1000000, "More of it for each level of Capacity.");
        gripUses = c.getInt("maxExtendoGripActions", "equipment", 1000, 0, 1000000, "Uses of an extendo grip that a full backtank pays for; 0 = endless.");
        cannonShots = c.getInt("maxPotatoCannonShots", "equipment", 200, 0, 1000000, "Shots of a potato cannon that a full backtank pays for; 0 = endless.");
        displayLinkRange = c.getInt("displayLinkRange", "logistics", 64, 1, 1000, "Blocks between a display link and its target.");
        toolboxRange = c.getInt("toolboxRange", "equipment", 10, 1, 1000, "Blocks a toolbox reaches the players around it.");
        wandRange = c.getInt("maxSymmetryWandRange", "equipment", 50, 10, 1000, "Blocks around the mirror of a wand of symmetry that it copies.");
        maxSchematics = c.getInt("maxSchematics", "schematics", 10, 1, 10000, "Files a player may keep on the server; the oldest one goes first.");
        maxSchematicSize = c.getInt("maxTotalSchematicSize", "schematics", 256, 16, 100000, "Largest file of a schematic in KB.");
        cannonDelay = c.getInt("schematicannonDelay", "schematics", 10, 1, 1000, "Ticks between two shots of a schematicannon.");
        shotsPerGunpowder = c.getInt("schematicannonShotsPerGunpowder", "schematics", 400, 1, 100000, "Blocks a schematicannon shoots with one gunpowder.");
        printsAir = c.getBoolean("creativePrintIncludesAir", "schematics", false, "Printing in creative mode also clears blocks where the schematic is empty.");
        portRange = c.getInt("packagePortRange", "logistics", 5, 1, 64, "Blocks between a package port and its target.");
        chainCapacity = c.getInt("chainConveyorCapacity", "logistics", 20, 1, 1000, "Packages that a chain conveyor carries at once.");
        gaugeTimer = c.getInt("factoryGaugeTimer", "logistics", 100, 5, 72000, "Ticks between two orders of a factory gauge.");
        chainLength = c.getInt("maxChainConveyorLength", "kinetics", 32, 5, 256, "Blocks between two connected chain conveyors.");
        chainWays = c.getInt("maxChainConveyorConnections", "kinetics", 4, 1, 32, "Chains on one chain conveyor.");
        trackLength = c.getInt("maxTrackPlacementLength", "trains", 32, 16, 128, "Blocks between the two ends when tracks are laid.");
        assemblyLength = c.getInt("maxAssemblyLength", "trains", 128, 5, 1000, "Blocks of track behind a station where a train is assembled.");
        bogeyCount = c.getInt("maxBogeyCount", "trains", 20, 1, 1000, "Bogeys of one train.");
        trainsHurt = c.getBoolean("trainsCauseDamage", "trains", true, "Trains hurt whom they run over.");
        trainSpeed = c.getFloat("trainTopSpeed", "trains", 28, 0, 1000, "Blocks per second.");
        trainTurnSpeed = c.getFloat("trainTurningTopSpeed", "trains", 14, 0, 1000, "Blocks per second in bends.");
        trainAcceleration = c.getFloat("trainAcceleration", "trains", 3, 0, 1000, "Blocks per second, each second.");
        poweredSpeed = c.getFloat("poweredTrainTopSpeed", "trains", 40, 0, 1000, "Top speed with fuel.");
        poweredTurnSpeed = c.getFloat("poweredTrainTurningTopSpeed", "trains", 20, 0, 1000, "Speed in bends with fuel.");
        poweredAcceleration = c.getFloat("poweredTrainAcceleration", "trains", 3, 0, 1000, "Acceleration with fuel.");
        manualSpeed = c.getFloat("manualTrainSpeedModifier", "trains", .75f, 0, 1000, "Part of the top speed when a player drives.");
        if (c.hasChanged()) c.save();
    }
}
