package com.electrifiedded.create;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.archaiclib.modern.kinetics.ItemKinetic;
import com.electrifiedded.archaiclib.modern.kinetics.StressValues;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.belt.*;
import com.electrifiedded.create.fluids.*;
import com.electrifiedded.create.kinetics.*;
import com.electrifiedded.create.logistics.*;
import com.electrifiedded.create.material.AllMaterials;
import com.electrifiedded.create.processing.*;
import com.electrifiedded.create.redstone.*;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.*;

/** Blocks, items and tiles under their original ids. */
public final class AllContent {
    private AllContent() {}

    public static final CreativeTabs TAB = new CreativeTabs("create.base") {
        @Override public ItemStack createIcon() { return new ItemStack(COGWHEEL); }
    };

    public static BlockKinetic SHAFT, COGWHEEL, LARGE_COGWHEEL, GEARBOX, CLUTCH, GEARSHIFT, CREATIVE_MOTOR, HAND_CRANK, ANDESITE_ENCASED_SHAFT, BRASS_ENCASED_SHAFT,
            ANDESITE_ENCASED_COGWHEEL, BRASS_ENCASED_COGWHEEL, ANDESITE_ENCASED_LARGE_COGWHEEL, BRASS_ENCASED_LARGE_COGWHEEL,
            CHAIN_DRIVE, CHAIN_GEARSHIFT, SPEEDOMETER, STRESSOMETER, SPEED_CONTROLLER, WATER_WHEEL, LARGE_WATER_WHEEL, COPPER_VALVE_HANDLE, MILLSTONE, MECHANICAL_PRESS, MECHANICAL_MIXER, BELT, ENCASED_FAN, CRUSHING_WHEEL, MECHANICAL_DRILL, MECHANICAL_SAW;
    public static final Map<EnumDyeColor, BlockKinetic> VALVE_HANDLES = new EnumMap<>(EnumDyeColor.class);
    public static BlockKinetic FLUID_VALVE, MECHANICAL_PUMP, HOSE_PULLEY;
    public static BlockKinetic COPPER_BACKTANK;
    public static Block COPYCAT_PANEL, COPYCAT_STEP;
    public static Item BACKTANK_ITEM, CARDBOARD_SWORD, POTATO_CANNON;
    public static Block ANDESITE_CASING, BRASS_CASING, COPPER_CASING, FLUID_PIPE, GLASS_FLUID_PIPE, ENCASED_FLUID_PIPE, SMART_FLUID_PIPE, FLUID_TANK, CREATIVE_FLUID_TANK, SPOUT, ITEM_DRAIN, WATER_WHEEL_STRUCTURE, BASIN, BLAZE_BURNER, DEPOT, CHUTE, ANDESITE_FUNNEL, ANDESITE_BELT_FUNNEL, ANDESITE_TUNNEL, BRASS_FUNNEL, BRASS_BELT_FUNNEL, BRASS_TUNNEL, SMART_CHUTE, CRUSHER,
            PULSE_REPEATER, PULSE_EXTENDER, PULSE_TIMER, POWERED_LATCH, POWERED_TOGGLE_LATCH, ROSE_QUARTZ_LAMP, ANALOG_LEVER, REDSTONE_CONTACT, DESK_BELL, REDSTONE_LINK, NIXIE_TUBE, SMART_OBSERVER, THRESHOLD_SWITCH, ITEM_VAULT, STEAM_ENGINE, STEAM_WHISTLE, STEAM_WHISTLE_EXTENSION;
    public static BlockKinetic POWERED_SHAFT, FLYWHEEL, TURNTABLE, MECHANICAL_CRAFTER, DEPLOYER, MECHANICAL_ARM, SEQUENCED_GEARSHIFT;
    public static net.minecraft.util.SoundEvent COGS;
    public static Block CREATIVE_CRATE, ITEM_HATCH, SAIL_FRAME, LINEAR_CHASSIS, SECONDARY_LINEAR_CHASSIS, RADIAL_CHASSIS, STICKER, HARVESTER, PLOUGH, MECHANICAL_ROLLER, WOODEN_BRACKET, METAL_BRACKET, PISTON_POLE, PISTON_HEAD, ROPE, PULLEY_MAGNET, STORAGE_INTERFACE, FLUID_INTERFACE, CONTRAPTION_CONTROLS, CONTROLLER_RAIL, CART_ASSEMBLER, MINECART_ANCHOR, GIRDER, GIRDER_SHAFT, PLACARD, NOZZLE, ELEVATOR_PULLEY, ELEVATOR_CONTACT, WEIGHTED_EJECTOR, CUCKOO_CLOCK, MYSTERIOUS_CUCKOO_CLOCK, PECULIAR_BELL, HAUNTED_BELL;
    public static net.minecraft.util.SoundEvent PECULIAR_BELL_USE, HAUNTED_BELL_USE, HAUNTED_BELL_CONVERT;
    public static net.minecraft.item.Item MINECART_CONTRAPTION, FURNACE_MINECART_CONTRAPTION, CHEST_MINECART_CONTRAPTION;
    public static BlockKinetic MECHANICAL_BEARING, WINDMILL_BEARING, CLOCKWORK_BEARING, MECHANICAL_PISTON, STICKY_MECHANICAL_PISTON, ROPE_PULLEY, GANTRY_SHAFT, GANTRY_CARRIAGE;
    public static final Map<EnumDyeColor, Block> SAILS = new EnumMap<>(EnumDyeColor.class);
    public static net.minecraft.util.SoundEvent CONTRAPTION_ASSEMBLE, CONTRAPTION_DISASSEMBLE;
    public static Item SUPER_GLUE, MINECART_COUPLING, LINKED_CONTROLLER, WAND_OF_SYMMETRY, WORLDSHAPER, BLUEPRINT;
    public static Block DISPLAY_BOARD, DISPLAY_LINK, CLIPBOARD, SCHEMATIC_TABLE, SCHEMATICANNON;
    public static Block PACKAGER, REPACKAGER, PACKAGE_FROGPORT, CHAIN_CONVEYOR, STOCK_LINK, STOCK_TICKER, REDSTONE_REQUESTER, FACTORY_GAUGE;
    public static final java.util.Map<EnumDyeColor, Block> POSTBOXES = new java.util.EnumMap<>(EnumDyeColor.class);
    public static final java.util.List<Block> TABLE_CLOTHS = new java.util.ArrayList<>();
    public static Item PACKAGE_FILTER, SHOPPING_LIST;
    public static Item EMPTY_SCHEMATIC, SCHEMATIC, SCHEMATIC_AND_QUILL;
    public static final Map<EnumDyeColor, Block> TOOLBOXES = new EnumMap<>(EnumDyeColor.class);
    public static net.minecraft.util.SoundEvent CONTROLLER_CLICK;
    public static net.minecraft.util.SoundEvent DESK_BELL_USE, SPOUTING, STEAM, WHISTLE, WHISTLE_HIGH, WHISTLE_LOW;
    public static Item CRAFTER_SLOT_COVER, VERTICAL_GEARBOX, WRENCH, GOGGLES, EMPTY_BLAZE_BURNER, BLAZE_CAKE, CREATIVE_BLAZE_CAKE, BELT_CONNECTOR, SAND_PAPER, RED_SAND_PAPER, FILTER, ATTRIBUTE_FILTER;

    private static final AxisAlignedBB POLE = ModernBlock.box(5, 0, 5, 11, 16, 11), MOTOR = ModernBlock.box(3, 0, 3, 13, 14, 13), CRANK = ModernBlock.box(1, 0, 1, 15, 8, 15);

    private static ModernSpec stone() { return ModernSpec.stone().noOcclusion(); }
    private static ModernSpec metal() { return ModernSpec.of(Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0).noOcclusion(); }
    private static ModernSpec diode() { return ModernSpec.of(Material.CIRCUITS, SoundType.WOOD).strength(0).noOcclusion(); }
    private static ModernSpec gear() { return stone().sound(SoundType.WOOD).tool("axe", 0); }

    static void init(Object mod) {
        ModernContent c = new ModernContent(Reference.MOD_ID, TAB);
        SHAFT = c.block("shaft", new BlockShaft(stone()));
        SHAFT.turning().shape(s -> ModernShapes.along(POLE, s.getValue(ModernProps.AXIS)));
        COGWHEEL = c.block("cogwheel", new BlockCogwheel(gear(), false), b -> new ItemCogwheel(b, false));
        LARGE_COGWHEEL = c.block("large_cogwheel", new BlockCogwheel(gear(), true), b -> new ItemCogwheel(b, true));
        GEARBOX = c.block("gearbox", new BlockGearbox(stone()));
        VERTICAL_GEARBOX = c.item("vertical_gearbox", new ItemVerticalGearbox());
        CLUTCH = c.block("clutch", new BlockGearshift(stone(), true));
        GEARSHIFT = c.block("gearshift", new BlockGearshift(stone(), false));
        CREATIVE_MOTOR = c.block("creative_motor", new BlockCreativeMotor(stone()));
        CREATIVE_MOTOR.shape(s -> ModernShapes.towards(MOTOR, s.getValue(ModernProps.FACING6)));
        HAND_CRANK = c.block("hand_crank", new BlockHandCrank(ModernSpec.wood().noOcclusion()));
        HAND_CRANK.turning().shape(s -> ModernShapes.towards(CRANK, s.getValue(ModernProps.FACING6)));
        ANDESITE_CASING = c.block("andesite_casing", new ModernBlock(ModernSpec.wood()).looksAround());
        BRASS_CASING = c.block("brass_casing", new ModernBlock(ModernSpec.wood()).looksAround());
        ANDESITE_ENCASED_SHAFT = c.blockOnly("andesite_encased_shaft", new BlockEncasedShaft(stone(), () -> ANDESITE_CASING));
        BRASS_ENCASED_SHAFT = c.blockOnly("brass_encased_shaft", new BlockEncasedShaft(stone(), () -> BRASS_CASING));

        ANDESITE_ENCASED_COGWHEEL = c.blockOnly("andesite_encased_cogwheel", new BlockEncasedCogwheel(stone(), false, () -> ANDESITE_CASING));
        BRASS_ENCASED_COGWHEEL = c.blockOnly("brass_encased_cogwheel", new BlockEncasedCogwheel(stone(), false, () -> BRASS_CASING));
        ANDESITE_ENCASED_LARGE_COGWHEEL = c.blockOnly("andesite_encased_large_cogwheel", new BlockEncasedCogwheel(stone(), true, () -> ANDESITE_CASING));
        BRASS_ENCASED_LARGE_COGWHEEL = c.blockOnly("brass_encased_large_cogwheel", new BlockEncasedCogwheel(stone(), true, () -> BRASS_CASING));
        CHAIN_DRIVE = c.block("encased_chain_drive", new BlockChainDrive(stone()));
        CHAIN_GEARSHIFT = c.block("adjustable_chain_gearshift", new BlockChainGearshift(stone()));
        SPEEDOMETER = c.block("speedometer", new BlockGauge(ModernSpec.wood().noOcclusion(), false));
        STRESSOMETER = c.block("stressometer", new BlockGauge(ModernSpec.wood().noOcclusion(), true));
        SPEED_CONTROLLER = c.block("rotation_speed_controller", new BlockSpeedController(stone()));
        WATER_WHEEL = c.block("water_wheel", new BlockWaterWheel(ModernSpec.wood().noOcclusion()), ItemKinetic::new);
        LARGE_WATER_WHEEL = c.block("large_water_wheel", new BlockLargeWaterWheel(ModernSpec.wood().noOcclusion()), ItemLargeWaterWheel::new);
        WATER_WHEEL_STRUCTURE = c.blockOnly("water_wheel_structure", new BlockWaterWheelPart(ModernSpec.wood().noOcclusion()));
        COPPER_VALVE_HANDLE = valve(c, "copper", null);
        for (EnumDyeColor d : EnumDyeColor.values()) VALVE_HANDLES.put(d, valve(c, d == EnumDyeColor.SILVER ? "light_gray" : d.getName(), d));
        MILLSTONE = c.block("millstone", new BlockMillstone(stone()));
        MECHANICAL_PRESS = c.block("mechanical_press", new BlockMechanicalPress(stone()), ItemOperator::new);
        MECHANICAL_PRESS.shape(ModernBlock.box(0, 2, 0, 16, 16, 16));
        MECHANICAL_MIXER = c.block("mechanical_mixer", new BlockMechanicalMixer(stone()), ItemOperator::new);
        MECHANICAL_MIXER.shape(ModernBlock.box(0, 2, 0, 16, 16, 16));
        ENCASED_FAN = c.block("encased_fan", new BlockEncasedFan(stone()));
        CRUSHING_WHEEL = c.block("crushing_wheel", new BlockCrushingWheel(ModernSpec.of(Material.ROCK, SoundType.METAL).strength(1.5f, 6).tool("pickaxe", 0).noOcclusion()), ItemKinetic::new);
        CRUSHING_WHEEL.turning();
        CRUSHER = c.blockOnly("crushing_wheel_controller", new BlockCrusher(ModernSpec.of(Material.ROCK, SoundType.STONE).strength(-1, 3600000).noOcclusion()));
        MECHANICAL_DRILL = c.block("mechanical_drill", new BlockMechanicalDrill(stone()));
        MECHANICAL_SAW = c.block("mechanical_saw", new BlockMechanicalSaw(stone()));
        SAND_PAPER = c.item("sand_paper", new ItemSandPaper());
        RED_SAND_PAPER = c.item("red_sand_paper", new ItemSandPaper());
        BELT = c.blockOnly("belt", new BlockBelt(ModernSpec.of(Material.CLOTH, SoundType.CLOTH).strength(.8f).tool("axe", 0).noOcclusion()));
        BELT_CONNECTOR = c.item("belt_connector", new ItemBeltConnector());
        BASIN = c.block("basin", new BlockBasin(ModernSpec.of(Material.ROCK, SoundType.METAL).strength(1.5f, 6).tool("pickaxe", 0).noOcclusion()));
        DEPOT = c.block("depot", new BlockDepot(stone()));
        CHUTE = c.block("chute", new BlockChute(ModernSpec.of(Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0).noOcclusion()), ItemChute::new);
        BlockFunnel funnel = c.block("andesite_funnel", new BlockFunnel(stone(), false), ItemFunnel::new);
        ANDESITE_FUNNEL = funnel;
        ANDESITE_BELT_FUNNEL = c.blockOnly("andesite_belt_funnel", new BlockBeltFunnel(stone(), funnel));
        ANDESITE_TUNNEL = c.block("andesite_tunnel", new BlockTunnel(stone(), false), b -> new ItemTunnel(b, BlockBelt.Casing.ANDESITE));
        BlockFunnel brass = c.block("brass_funnel", new BlockFunnel(metal(), true), ItemFunnel::new);
        BRASS_FUNNEL = brass;
        BRASS_BELT_FUNNEL = c.blockOnly("brass_belt_funnel", new BlockBeltFunnel(metal(), brass));
        BRASS_TUNNEL = c.block("brass_tunnel", new BlockTunnel(stone(), true), b -> new ItemTunnel(b, BlockBelt.Casing.BRASS));
        SMART_CHUTE = c.block("smart_chute", new BlockSmartChute(metal()));
        FILTER = c.item("filter", new com.electrifiedded.archaiclib.modern.filter.ItemFilter(false));
        ATTRIBUTE_FILTER = c.item("attribute_filter", new com.electrifiedded.archaiclib.modern.filter.ItemFilter(true));
        BLAZE_BURNER = c.block("blaze_burner", new BlockBlazeBurner(ModernSpec.of(Material.IRON, SoundType.METAL).strength(5, 6).tool("pickaxe", 0).noOcclusion()));
        EMPTY_BLAZE_BURNER = c.item("empty_blaze_burner", new ItemEmptyBlazeBurner());
        Item base = c.item("blaze_cake_base", new Item());
        BLAZE_CAKE = c.item("blaze_cake", new Item() { @Override public int getItemBurnTime(ItemStack s) { return 6400; } });
        CREATIVE_BLAZE_CAKE = c.item("creative_blaze_cake", new Item());
        com.electrifiedded.archaiclib.modern.logistics.LyingItemRules.upright(base, BLAZE_CAKE, CREATIVE_BLAZE_CAKE);
        WRENCH = c.item("wrench", new WrenchItem());
        GOGGLES = c.item("goggles", new ItemGoggles());
        AllMaterials.init(c);

        PULSE_REPEATER = c.block("pulse_repeater", new BlockTimedDiode(diode(), BlockTimedDiode.Kind.REPEATER));
        PULSE_EXTENDER = c.block("pulse_extender", new BlockTimedDiode(diode(), BlockTimedDiode.Kind.EXTENDER));
        PULSE_TIMER = c.block("pulse_timer", new BlockTimedDiode(diode(), BlockTimedDiode.Kind.TIMER));
        POWERED_LATCH = c.block("powered_latch", new BlockLatch.Powered(diode()));
        POWERED_TOGGLE_LATCH = c.block("powered_toggle_latch", new BlockLatch(diode()));
        ROSE_QUARTZ_LAMP = c.block("rose_quartz_lamp", new BlockLamp(ModernSpec.of(Material.REDSTONE_LIGHT, SoundType.GLASS).strength(.3f)));
        ANALOG_LEVER = c.block("analog_lever", new BlockAnalogLever(ModernSpec.of(Material.CIRCUITS, SoundType.WOOD).strength(.5f).noCollision().cutout()));
        REDSTONE_CONTACT = c.block("redstone_contact", new BlockContact(ModernSpec.stone()));
        DESK_BELL = c.block("desk_bell", new BlockDeskBell(ModernSpec.of(Material.CIRCUITS, SoundType.METAL).strength(.5f).noOcclusion()));
        DESK_BELL_USE = c.sound("desk_bell");
        REDSTONE_LINK = c.block("redstone_link", new BlockLink(ModernSpec.wood().noOcclusion()));
        for (EnumDyeColor d : EnumDyeColor.values()) {
            BlockNixieTube b = new BlockNixieTube(metal().strength(2, 6).light(5).translucent(), d);
            if (d == EnumDyeColor.ORANGE) NIXIE_TUBE = c.block("nixie_tube", b);
            else c.blockOnly((d == EnumDyeColor.SILVER ? "light_gray" : d.getName()) + "_nixie_tube", b);
        }
        SMART_OBSERVER = c.block("content_observer", new BlockObserver(stone()));
        THRESHOLD_SWITCH = c.block("stockpile_switch", new BlockThreshold(stone()));

        ITEM_VAULT = c.block("item_vault", new BlockVault(metal()));
        tile(TileVault.class, "item_vault");
        com.electrifiedded.create.decor.AllDecor.init();
        AllFluids.init(c);
        STEAM_ENGINE = c.block("steam_engine", new com.electrifiedded.create.steam.BlockSteamEngine(metal()));
        POWERED_SHAFT = c.blockOnly("powered_shaft", new com.electrifiedded.create.steam.BlockPoweredShaft(metal()));
        STEAM_WHISTLE = c.block("steam_whistle", new com.electrifiedded.create.steam.BlockWhistle(metal()));
        STEAM_WHISTLE_EXTENSION = c.blockOnly("steam_whistle_extension", new com.electrifiedded.create.steam.BlockWhistlePipe(metal()));
        FLYWHEEL = c.block("flywheel", new com.electrifiedded.create.steam.BlockFlywheel(metal()), ItemKinetic::new);
        TURNTABLE = c.block("turntable", new com.electrifiedded.create.steam.BlockTurntable(ModernSpec.wood().noOcclusion()));
        MECHANICAL_CRAFTER = c.block("mechanical_crafter", new com.electrifiedded.create.crafter.BlockCrafter(metal()));
        CRAFTER_SLOT_COVER = c.item("crafter_slot_cover", new Item());
        DEPLOYER = c.block("deployer", new com.electrifiedded.create.deployer.BlockDeployer(stone()), ItemOperator::new);
        MECHANICAL_ARM = c.block("mechanical_arm", new com.electrifiedded.create.arm.BlockArm(stone()));
        SEQUENCED_GEARSHIFT = c.block("sequenced_gearshift", new BlockSequencer(stone()));
        CREATIVE_CRATE = c.block("creative_crate", new BlockCreativeCrate(stone()));
        ITEM_HATCH = c.block("item_hatch", new BlockItemHatch(metal()));
        StressValues.impact(DEPLOYER, 4);
        StressValues.impact(MECHANICAL_ARM, 2);
        tile(com.electrifiedded.create.deployer.TileDeployer.class, "deployer");
        tile(com.electrifiedded.create.arm.TileArm.class, "mechanical_arm");
        tile(TileSequencer.class, "sequenced_gearshift");
        tile(BlockCreativeCrate.Tile.class, "creative_crate");
        tile(BlockItemHatch.Tile.class, "item_hatch");
        COGS = c.sound("cogs");
        STEAM = c.sound("steam");
        WHISTLE = c.sound("whistle");
        WHISTLE_HIGH = c.sound("whistle_high");
        WHISTLE_LOW = c.sound("whistle_low");
        StressValues.capacity(STEAM_ENGINE, 1024);
        StressValues.impact(TURNTABLE, 4);
        StressValues.impact(MECHANICAL_CRAFTER, 2);
        tile(com.electrifiedded.create.steam.TileSteamEngine.class, "steam_engine");
        tile(com.electrifiedded.create.steam.TilePoweredShaft.class, "powered_shaft");
        tile(com.electrifiedded.create.steam.TileWhistle.class, "steam_whistle");
        tile(com.electrifiedded.create.steam.BlockFlywheel.TileFlywheel.class, "flywheel");
        tile(com.electrifiedded.create.steam.BlockTurntable.TileRelayLike.class, "turntable");
        tile(com.electrifiedded.create.crafter.TileCrafter.class, "mechanical_crafter");
        COPPER_CASING = c.block("copper_casing", new ModernBlock(metal().strength(3, 6)).looksAround());
        FLUID_PIPE = c.block("fluid_pipe", new BlockPipe(metal().cutout()));
        ENCASED_FLUID_PIPE = c.blockOnly("encased_fluid_pipe", new BlockEncasedPipe(metal().cutout()));
        GLASS_FLUID_PIPE = c.blockOnly("glass_fluid_pipe", new BlockGlassPipe(metal().cutout()));
        MECHANICAL_PUMP = c.block("mechanical_pump", new BlockPump(metal().cutout()));
        SMART_FLUID_PIPE = c.block("smart_fluid_pipe", new BlockSmartPipe(metal().cutout()));
        FLUID_VALVE = c.block("fluid_valve", new BlockValve(metal().cutout()));
        FLUID_TANK = c.block("fluid_tank", new BlockTank(metal().cutout(), false), ItemTank::new);
        CREATIVE_FLUID_TANK = c.block("creative_fluid_tank", new BlockTank(metal().cutout(), true), ItemTank::new);
        HOSE_PULLEY = c.block("hose_pulley", new BlockHosePulley(metal()));
        ITEM_DRAIN = c.block("item_drain", new BlockDrain(metal().cutout()));
        SPOUT = c.block("spout", new BlockSpout(metal().cutout()), ItemOperator::new);
        SPOUTING = c.sound("spout");
        c.item("bar_of_chocolate", new ItemFood(6, .3f, false));
        c.item("sweet_roll", new ItemFood(6, .8f, false));
        c.item("honeyed_apple", new ItemFood(8, .8f, false));
        com.electrifiedded.archaiclib.modern.logistics.LyingItemRules.upright(c.item("builders_tea", new ItemTea()));

        StressValues.impact(MECHANICAL_PUMP, 4);
        StressValues.impact(HOSE_PULLEY, 4);
        tile(TilePipe.class, "fluid_pipe");
        tile(TileSmartPipe.class, "smart_fluid_pipe");
        tile(TilePump.class, "mechanical_pump");
        tile(TileValve.class, "fluid_valve");
        tile(TileTank.class, "fluid_tank");
        tile(TileTank.Creative.class, "creative_fluid_tank");
        tile(TileHosePulley.class, "hose_pulley");
        tile(TileDrain.class, "item_drain");
        tile(TileSpout.class, "spout");

        StressValues.capacity(CREATIVE_MOTOR, 16384);
        StressValues.capacity(HAND_CRANK, 8);
        StressValues.capacity(WATER_WHEEL, 32);
        StressValues.capacity(LARGE_WATER_WHEEL, 128);

        StressValues.impact(MILLSTONE, 4);
        StressValues.impact(MECHANICAL_PRESS, 8);
        StressValues.impact(MECHANICAL_MIXER, 4);

        StressValues.impact(ENCASED_FAN, 2);
        StressValues.impact(CRUSHING_WHEEL, 8);
        StressValues.impact(MECHANICAL_DRILL, 4);
        StressValues.impact(MECHANICAL_SAW, 4);
        tile(TileEncasedFan.class, "encased_fan");
        tile(TileCrushingWheel.class, "crushing_wheel");
        tile(TileCrusher.class, "crushing_wheel_controller");
        tile(BlockMechanicalDrill.TileDrill.class, "drill");
        tile(TileSaw.class, "saw");
        tile(TileBelt.class, "belt");
        tile(TileMillstone.class, "millstone");
        tile(TileMechanicalPress.class, "mechanical_press");
        tile(TileMechanicalMixer.class, "mechanical_mixer");
        tile(TileBasin.class, "basin");
        tile(TileBlazeBurner.class, "blaze_heater");
        tile(TileDepot.class, "depot");
        tile(TileChute.class, "chute");
        tile(TileFunnel.class, "funnel");
        tile(TileTunnel.class, "andesite_tunnel");
        tile(TileBrassTunnel.class, "brass_tunnel");
        tile(TileTimedDiode.class, "pulse_repeater");
        tile(TileTimedDiode.Extender.class, "pulse_extender");
        tile(TileTimedDiode.Timer.class, "pulse_timer");
        tile(BlockLatch.Powered.Tile.class, "powered_latch");
        tile(TileAnalogLever.class, "analog_lever");
        tile(BlockDeskBell.Tile.class, "desk_bell");
        tile(TileLink.class, "redstone_link");
        tile(TileNixieTube.class, "nixie_tube");
        tile(TileObserver.class, "content_observer");
        tile(TileThreshold.class, "stockpile_switch");
        tile(TileRelay.class, "simple_kinetic");
        tile(TileEncasedShaft.class, "encased_shaft");
        tile(TileGearbox.class, "gearbox");
        tile(TileClutch.class, "clutch");
        tile(TileClutch.Gearshift.class, "gearshift");
        tile(TileCreativeMotor.class, "motor");
        tile(TileHandCrank.class, "hand_crank");
        tile(TileWaterWheel.class, "water_wheel");
        tile(TileWaterWheel.Large.class, "large_water_wheel");
        tile(TileValveHandle.class, "valve_handle");
        tile(TileEncasedCogwheel.class, "encased_cogwheel");
        tile(TileChainDrive.class, "encased_chain_drive");
        tile(TileChainDrive.Gearshift.class, "adjustable_chain_gearshift");
        tile(TileGauge.Speed.class, "speedometer");
        tile(TileGauge.Stress.class, "stressometer");
        tile(TileSpeedController.class, "rotation_speed_controller");
        com.electrifiedded.create.contraption.AllContraptions.init(c);
        com.electrifiedded.create.equipment.AllEquipment.init(c, mod);
        com.electrifiedded.create.display.Displays.init(c);
        com.electrifiedded.create.schematic.AllSchematics.init(c);
        com.electrifiedded.create.packages.AllPackages.init(c, mod);
        com.electrifiedded.create.trains.AllTrains.init(c, mod);
        CONTROLLER_CLICK = c.sound("controller_click");
        LINKED_CONTROLLER = c.itemNoModel("linked_controller", new LinkedController());
    }

    private static BlockKinetic valve(ModernContent c, String color, EnumDyeColor dye) {
        BlockKinetic b = c.block(color + "_valve_handle", new BlockValveHandle(stone(), dye));
        b.turning().shape(s -> ModernShapes.towards(CRANK, s.getValue(ModernProps.FACING6)));
        StressValues.capacity(b, 8);
        return b;
    }

    private static void tile(Class<? extends TileEntity> k, String id) { GameRegistry.registerTileEntity(k, new ResourceLocation(Reference.MOD_ID, id)); }
}
