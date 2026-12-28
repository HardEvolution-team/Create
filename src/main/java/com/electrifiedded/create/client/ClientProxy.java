package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.archaiclib.modern.world.ModernWoods;
import com.electrifiedded.create.*;
import com.electrifiedded.create.kinetics.*;
import com.electrifiedded.create.processing.*;
import com.electrifiedded.archaiclib.client.texture.GeneratedTexturePack;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;

import java.awt.image.BufferedImage;
import java.util.*;
import java.util.function.UnaryOperator;

public class ClientProxy extends CommonProxy {
    private static final PartialModel SHAFT_HALF = PartialModel.of("create:block/shaft_half"),
            LARGE_WHEEL = PartialModel.of("create:block/large_cogwheel_shaftless"),
            COG_SHAFT = PartialModel.of("create:block/cogwheel_shaft"),
            SMALL_WHEEL = PartialModel.of("create:block/cogwheel_shaftless"),
            DIAL = PartialModel.of("create:block/gauge/dial"),
            HEAD_SPEED = PartialModel.of("create:block/gauge/speedometer/head"),
            HEAD_STRESS = PartialModel.of("create:block/gauge/stressometer/head"),
            BRACKET = PartialModel.of("create:block/rotation_speed_controller/bracket"),
            GOGGLES = PartialModel.of("create:block/goggles"),
            WRENCH_GEAR = PartialModel.of("create:item/wrench/gear"),
            WATER_WHEEL = PartialModel.of("create:block/water_wheel/wheel"),
            LARGE_WATER_WHEEL = PartialModel.of("create:block/large_water_wheel/block"),
            LARGE_WATER_WHEEL_EXTENSION = PartialModel.of("create:block/large_water_wheel/block_extension"),
            MILLSTONE_COG = PartialModel.of("create:block/millstone/inner"),
            PRESS_HEAD = PartialModel.of("create:block/mechanical_press/head"),
            MIXER_POLE = PartialModel.of("create:block/mechanical_mixer/pole"),
            MIXER_HEAD = PartialModel.of("create:block/mechanical_mixer/head"),
            PROPELLER = PartialModel.of("create:block/encased_fan/propeller"),
            DRILL_HEAD = PartialModel.of("create:block/mechanical_drill/head"),
            CRANK_HANDLE = PartialModel.of("create:block/hand_crank/handle");

    @Override public void openSequencer(com.electrifiedded.create.kinetics.TileSequencer t) { net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(new GuiSequencer(t)); }
    @Override public void armPlaced(net.minecraft.util.math.BlockPos p, net.minecraft.entity.EntityLivingBase by) { if (by == net.minecraft.client.Minecraft.getMinecraft().player) ArmSelection.IT.placed(p); }
    @Override public void armChooses(net.minecraft.util.math.BlockPos p) { ArmSelection.IT.choose(p); }
    @Override public void armForgets(net.minecraft.util.math.BlockPos p) { ArmSelection.IT.forget(p); }
    @Override public void openFloor(com.electrifiedded.create.contraption.BlockElevator.BlockFloor.Tile t) { net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(new GuiFloor(t)); }
    @Override public void openThreshold(com.electrifiedded.create.redstone.TileThreshold t) { net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(new GuiThreshold(t)); }

    private static net.minecraft.client.Minecraft mc() { return net.minecraft.client.Minecraft.getMinecraft(); }
    @Override public void openDisplayLink(com.electrifiedded.create.display.BlockDisplayLink.Tile t) { mc().displayGuiScreen(new GuiDisplayLink(t)); }
    @Override public void openClipboard(@javax.annotation.Nullable net.minecraft.nbt.NBTTagCompound t, @javax.annotation.Nullable com.electrifiedded.create.equipment.Clipboard.Tile on, net.minecraft.util.EnumHand h) { mc().displayGuiScreen(new GuiClipboard(t, on, h)); }
    @Override public void clipboardChanged(com.electrifiedded.create.equipment.Clipboard.Tile t) { if (mc().currentScreen instanceof GuiClipboard && ((GuiClipboard) mc().currentScreen).tile == t && mc().player.getEntityId() != t.writer) ((GuiClipboard) mc().currentScreen).load(t.content); }
    @Override public void openWand(net.minecraft.item.ItemStack s, net.minecraft.util.EnumHand h) { mc().displayGuiScreen(new GuiWand(s, h)); }
    @Override public void openShaper(net.minecraft.item.ItemStack s, net.minecraft.util.EnumHand h) { mc().displayGuiScreen(new GuiShaper(s, h)); }
    @Override public void controllerTurned() { ToolsClient.turned(); }
    @Override public void controllerBinds(net.minecraft.util.math.BlockPos p) { ToolsClient.binds(p); }

    @Override public void openSchematic() { if (SchematicClient.active()) mc().displayGuiScreen(new GuiSchematic()); }

    @Override public void portPlaced(net.minecraft.util.math.BlockPos p, net.minecraft.entity.EntityLivingBase by) { if (by == mc().player) PackagesClient.placed(p); }
    @Override public void chainUsed(net.minecraft.util.math.BlockPos p) { PackagesClient.chain(p); }
    @Override public void init() { EquipmentClient.late(); }
    @Override
    public void stationScreen(com.electrifiedded.create.trains.Station.Tile t) { TrainScreens.station(t); }
    @Override public void carriageTick(com.electrifiedded.create.trains.EntityCarriage e, double way) { TrainsClient.carriage(e, way); }
    @Override
    public void preInit() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileRelay.class, new Relay());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEncasedShaft.class, new Encased<>());
        ClientRegistry.bindTileEntitySpecialRenderer(TileChainDrive.class, new Encased<>());
        ClientRegistry.bindTileEntitySpecialRenderer(TileSpeedController.class, new Controller());
        ClientRegistry.bindTileEntitySpecialRenderer(TileGauge.class, new Gauge());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEncasedCogwheel.class, new EncasedCog());
        ClientRegistry.bindTileEntitySpecialRenderer(TileWaterWheel.class, new Wheel());
        ClientRegistry.bindTileEntitySpecialRenderer(TileValveHandle.class, new Valve());
        ClientRegistry.bindTileEntitySpecialRenderer(TileMillstone.class, new Millstone());
        ClientRegistry.bindTileEntitySpecialRenderer(TileMechanicalPress.class, new Press());
        ClientRegistry.bindTileEntitySpecialRenderer(TileMechanicalMixer.class, new Mixer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileBasin.class, new BasinRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileBlazeBurner.class, new BurnerRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(com.electrifiedded.create.logistics.TileDepot.class, new DepotRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(com.electrifiedded.create.belt.TileBelt.class, new BeltRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEncasedFan.class, new Fan());
        ClientRegistry.bindTileEntitySpecialRenderer(TileCrushingWheel.class, new KineticRenderer<>());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockMechanicalDrill.TileDrill.class, new Drill());
        ClientRegistry.bindTileEntitySpecialRenderer(TileSaw.class, new Saw());
        LogisticsRenderers.install();
        RedstoneRenderers.install();
        FluidRenderers.install();
        DecorModels.install();
        MachineRenderers.install();
        Humming.install();
        WorkerRenderers.install();
        ContraptionRenderers.install();
        EquipmentClient.install();
        DisplayRenderers.install();
        ToolsClient.install();
        SchematicClient.install();
        PackagesClient.install();
        TrainsClient.install();
        String[] waves = new String[16];
        for (int i = 0; i < 16; i++) waves[i] = "wifi_" + i;
        com.electrifiedded.archaiclib.modern.client.ModernParticles.type("create", "wifi", waves).size(.5f).lifetime(16);
        com.electrifiedded.archaiclib.modern.ponder.PonderIndex.plugin("create", new com.electrifiedded.create.ponder.Bridge(), com.electrifiedded.create.ponder.Bridge::register);
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(com.electrifiedded.create.schematic.BlockCannon.Tile.class, new SchematicClient.Cannon());
        for (net.minecraft.block.Block b : new net.minecraft.block.Block[]{com.electrifiedded.create.fluids.AllFluids.HONEY, com.electrifiedded.create.fluids.AllFluids.CHOCOLATE})
            if (b != null) FluidModels.add(b);
        BeltCasingModel.install();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new BeltPreview());
        GeneratedTexturePack.install("create").add("textures/block/copper_ore.png", ClientProxy::copperOre);
        // nothing to draw and no model file
        com.electrifiedded.archaiclib.modern.client.StateMappers.set(AllContent.WATER_WHEEL_STRUCTURE, b -> java.util.Collections.emptyMap());
        // 1.12 has no stonecutter: Create's own blade that runs the other way
        com.electrifiedded.archaiclib.modern.block.ModernAssetFixer.textureAlias("blocks/stonecutter_saw", "create:block/saw_reversed");
        com.electrifiedded.archaiclib.modern.client.StateMappers.set(AllContent.CRUSHER, b -> java.util.Collections.emptyMap());
        ItemModelParts.onHead(new ResourceLocation(Reference.MOD_ID, "goggles"), GOGGLES);
        ItemModelParts.add(new ResourceLocation(Reference.MOD_ID, "wrench"), WRENCH_GEAR);
        ClientRegistry.bindTileEntitySpecialRenderer(TileGearbox.class, new ShaftEndsRenderer<>(SHAFT_HALF));
        ClientRegistry.bindTileEntitySpecialRenderer(TileClutch.class, new ShaftEndsRenderer<>(SHAFT_HALF));
        ClientRegistry.bindTileEntitySpecialRenderer(TileCreativeMotor.class, new ShaftEndsRenderer<>(SHAFT_HALF));
        ClientRegistry.bindTileEntitySpecialRenderer(TileHandCrank.class, new Crank());
    }

    /** the large wheel stands off by half a tooth, its shaft does not */
    private static final class Relay extends KineticRenderer<TileRelay> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileRelay t, IBlockState s, float partial) {
            IBlockState held = t.heldBy().state();
            if (held != null) turn(stateModel(held), held, Axis.Y, 0, null, false);
            if (IRotor.cogOf(s) != IRotor.Cog.LARGE) { super.parts(t, s, partial); return; }
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            EnumFacing f = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, a);
            double deg = angle(t, s, a, 1, partial);
            turn(LARGE_WHEEL.model(), s, a, deg, f, true);
            turn(COG_SHAFT.model(), s, a, deg - offset(s, a, t.getPos()) + (shifted(a, t.getPos()) ? 22.5f : 0), f, true);
        }
    }

    /** a shaft inside a block that stands still */
    private static class Encased<T extends TileKinetic> extends KineticRenderer<T> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(T t, IBlockState s, float partial) {
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            IBlockState shaft = AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, a);
            turn(stateModel(shaft), shaft, a, angle(t, s, a, 1, partial), null, false);
        }
    }

    private static final class Controller extends Encased<TileSpeedController> {
        @Override
        protected void parts(TileSpeedController t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            IBlockState above = t.getWorld().getBlockState(t.getPos().up());
            if (!(above.getBlock() instanceof BlockCogwheel) || IRotor.cogOf(above) != IRotor.Cog.LARGE || above.getValue(ModernProps.AXIS) == Axis.Y) return;
            shift(0, 1, 0);
            turn(BRACKET.model(), s, Axis.Y, s.getValue(ModernProps.HORIZONTAL_AXIS) == Axis.X ? 180 : 90, null, false);
        }
    }

    private static final class Gauge extends Encased<TileGauge> {
        private static final double PIVOT = 5.75 / 16;

        @Override
        protected void parts(TileGauge t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            for (EnumFacing f : EnumFacing.HORIZONTALS) {
                if (!((BlockGauge) s.getBlock()).dialOn(t.getWorld(), t.getPos(), s, f)) continue;
                float yaw = -f.getHorizontalAngle() - 90;
                turn((t instanceof TileGauge.Speed ? HEAD_SPEED : HEAD_STRESS).model(), s, Axis.Y, yaw, null, false);
                Pose.pushMatrix();
                Pose.translate(.5, .5, .5);
                Pose.rotate(yaw, 0, 1, 0);
                Pose.translate(-.5, PIVOT - .5, PIVOT - .5);
                Pose.rotate(-90 * t.dial(partial), 1, 0, 0);
                Pose.translate(0, -PIVOT, -PIVOT);
                RotorMesh.draw(DIAL.model(), s);
                Pose.popMatrix();
            }
        }
    }

    private static final class EncasedCog extends KineticRenderer<TileEncasedCogwheel> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileEncasedCogwheel t, IBlockState s, float partial) {
            Axis a = s.getValue(ModernProps.AXIS);
            boolean large = IRotor.cogOf(s) == IRotor.Cog.LARGE;
            double deg = angle(t, s, a, 1, partial);
            turn((large ? LARGE_WHEEL : SMALL_WHEEL).model(), s, a, deg, EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, a), true);
            if (large) deg += (shifted(a, t.getPos()) ? 22.5f : 0) - offset(s, a, t.getPos());
            for (EnumFacing f : EnumFacing.VALUES)
                if (((IRotor) s.getBlock()).shaftTowards(t.getWorld(), t.getPos(), s, f)) turn(SHAFT_HALF.model(), s, a, deg, f, false);
        }
    }

    /** the wheel in the wood it was made of */
    private static final class Wheel extends KineticRenderer<TileWaterWheel> {
        @Override protected boolean batched() { return true; }
        private static UnaryOperator<TextureAtlasSprite> wood(IBlockState planks) {
            IBlockState log = ModernWoods.logOf(planks);
            Map<TextureAtlasSprite, TextureAtlasSprite> m = new IdentityHashMap<>();
            m.put(ModelSprites.sprite("minecraft:blocks/planks_oak"), ModelSprites.of(planks, EnumFacing.UP));
            m.put(ModelSprites.sprite("minecraft:blocks/log_oak"), ModelSprites.of(log, EnumFacing.SOUTH));
            m.put(ModelSprites.sprite("minecraft:blocks/log_oak_top"), ModelSprites.of(log, EnumFacing.UP));
            return m::get;
        }

        @Override
        protected void parts(TileWaterWheel t, IBlockState s, float partial) {
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            EnumFacing up = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, a);
            PartialModel m = WATER_WHEEL;
            if (!(t instanceof TileWaterWheel.Large)) up = s.getValue(ModernProps.FACING6);
            // the end of the shaft is left out where another wheel follows
            else m = t.getWorld().getBlockState(t.getPos().offset(up.getOpposite())).getBlock() == s.getBlock() ? LARGE_WATER_WHEEL_EXTENSION : LARGE_WATER_WHEEL;
            turn(m.variant(t.wood(), () -> wood(t.wood())), s, a, angle(t, s, a, 1, partial), up, true);
        }
    }

    /** vanilla iron ore with copper-coloured spots */
    private static BufferedImage copperOre() {
        BufferedImage ore = GeneratedTexturePack.read(new ResourceLocation("textures/blocks/iron_ore.png"));
        if (ore == null) return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage out = new BufferedImage(ore.getWidth(), ore.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < out.getWidth(); x++) for (int y = 0; y < out.getHeight(); y++) {
            int c = ore.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            // the spots are the pixels that are not grey
            if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 12) {
                float l = (r + g + b) / 765f;
                c = 0xFF000000 | (int) Math.min(255, l * 330) << 16 | (int) (l * 165) << 8 | (int) (l * 115);
            }
            out.setRGB(x, y, c);
        }
        return out;
    }

    private static final class Millstone extends KineticRenderer<TileMillstone> {
        @Override protected boolean batched() { return true; }
        @Override protected void parts(TileMillstone t, IBlockState s, float partial) { turn(MILLSTONE_COG.model(), s, Axis.Y, angle(t, s, Axis.Y, 1, partial), null, false); }
    }

    private static final class Press extends Encased<TileMechanicalPress> {
        @Override
        protected void parts(TileMechanicalPress t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            shift(0, -t.head(partial), 0);
            turn(PRESS_HEAD.model(), s, Axis.Y, 180 - s.getValue(ModernProps.FACING4).getHorizontalAngle(), null, false);
        }
        @Override public boolean isGlobalRenderer(TileMechanicalPress t) { return false; }
    }

    private static final class Mixer extends KineticRenderer<TileMechanicalMixer> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileMechanicalMixer t, IBlockState s, float partial) {
            turn(SMALL_WHEEL.model(), s, Axis.Y, angle(t, s, Axis.Y, 1, partial), null, false);
            shift(0, -t.whisk(partial), 0);
            turn(MIXER_POLE.model(), s, Axis.Y, 0, null, false);
            turn(MIXER_HEAD.model(), s, Axis.Y, KineticClock.time(partial) * TileKinetic.degreesPerTick(t.speed()) * t.whiskFactor() % 360, null, false);
        }
    }

    private static final class Fan extends KineticRenderer<TileEncasedFan> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileEncasedFan t, IBlockState s, float partial) {
            EnumFacing back = s.getValue(ModernProps.FACING6).getOpposite();
            Axis a = back.getAxis();
            turn(SHAFT_HALF.model(), s, a, angle(t, s, a, 1, partial), back, false);
            float v = t.speed();
            if (v != 0) v = Math.signum(v) * Math.min(1280, Math.max(80, Math.abs(v) * 5));
            turn(PROPELLER.model(), s, a, KineticClock.time(partial) * TileKinetic.degreesPerTick(v) % 360, back, false);
        }
    }

    private static final class Drill extends KineticRenderer<BlockMechanicalDrill.TileDrill> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(BlockMechanicalDrill.TileDrill t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING6);
            double a = angle(t, s, f.getAxis(), 1, partial);
            turn(DRILL_HEAD.model(), s, f.getAxis(), a, f, false);
        }
    }

    private static final class Saw extends KineticRenderer<TileSaw> {
        @Override protected boolean quietExtras() { return true; }
        @Override protected boolean batched() { return true; }
        private static final PartialModel[][] BLADES = new PartialModel[2][];
        static { for (int i = 0; i < 2; i++) { String k = "create:block/mechanical_saw/blade_" + (i == 0 ? "horizontal_" : "vertical_"); BLADES[i] = new PartialModel[]{PartialModel.of(k + "inactive"), PartialModel.of(k + "active"), PartialModel.of(k + "reversed")}; } }

        @Override
        protected void parts(TileSaw t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING6);
            boolean level = f.getAxis().isHorizontal(), first = s.getValue(ModernProps.ALONG_FIRST);
            float v = t.speed();
            turn(BLADES[level ? 0 : 1][v == 0 ? 0 : v > 0 ? 1 : 2].model(), s, Axis.Y, !level && first ? 90 : 0, f, false);
            if (level) { turn(SHAFT_HALF.model(), s, f.getAxis(), angle(t, s, f.getAxis(), 1, partial), f.getOpposite(), false); return; }
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            IBlockState shaft = AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, a);
            turn(stateModel(shaft), shaft, a, angle(t, s, a, 1, partial), null, false);
        }

        @Override
        protected void extras(TileSaw t, IBlockState s, double x, double y, double z, float partial) {
            com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient.drawItems(t, x, y, z);
            if (t.piece.isEmpty() || s.getValue(ModernProps.FACING6) != EnumFacing.UP) return;
            EnumFacing m = t.moving(), side = m.rotateY();
            double at = t.offset(partial);
            List<net.minecraft.item.ItemStack> l = t.piece.all();
            for (int i = 0; i < l.size(); i++) {
                double d = l.size() < 2 ? 0 : (i / (l.size() - 1d) - .5) * .5;
                double px = x + .5 + m.getXOffset() * at + side.getXOffset() * d, pz = z + .5 + m.getZOffset() * at + side.getZOffset() * d;
                Pose.begin(px, y + 14 / 16d, pz);
                Pose.shade();
                LyingItems.draw(l.get(i), m.getAxis() == Axis.X ? 90 : 0, new Random(0), px, pz);
                Pose.end();
            }
        }
    }

    private static final class Valve extends KineticRenderer<TileValveHandle> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileValveHandle t, IBlockState s, float partial) {
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            turn(stateModel(s), s, a, t.isDriven() ? angle(t, s, a, 1, partial) : t.handleAngle(partial), null, false);
        }
    }

    private static final class Crank extends KineticRenderer<TileHandCrank> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileHandCrank t, IBlockState s, float partial) {
            super.parts(t, s, partial);
            EnumFacing f = s.getValue(ModernProps.FACING6);
            turn(CRANK_HANDLE.model(), s, f.getAxis(), t.handleAngle(partial), f.getOpposite(), false);
        }
    }
}
