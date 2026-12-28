/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.create.arm.TileArm;
import com.electrifiedded.create.belt.TileBelt;
import com.electrifiedded.create.contraption.*;
import com.electrifiedded.create.crafter.TileCrafter;
import com.electrifiedded.create.deployer.TileDeployer;
import com.electrifiedded.create.display.*;
import com.electrifiedded.create.fluids.*;
import com.electrifiedded.create.kinetics.*;
import com.electrifiedded.create.logistics.*;
import com.electrifiedded.create.packages.*;
import com.electrifiedded.create.packages.Shop;
import com.electrifiedded.create.processing.*;
import com.electrifiedded.create.redstone.*;
import com.electrifiedded.create.trains.*;
import net.minecraft.tileentity.TileEntity;

/** Kinds of tiles by the names of the original. */
public final class BE {
    private BE() {}
    private static TileKind of(Class<?>... k) { return (w, p) -> { TileEntity t = w.client.getTileEntity(p); for (Class<?> c : k) if (c.isInstance(t)) return true; return false; }; }
    public static final TileKind Any = (w, p) -> w.client.getTileEntity(p) != null, Kinetic = of(TileKinetic.class), SpeedGauge = of(TileGauge.class), StressGauge = SpeedGauge,
            AnalogLever = of(TileAnalogLever.class), Arm = of(TileArm.class), Basin = of(TileBasin.class), Belt = of(TileBelt.class), BlazeBurner = of(TileBlazeBurner.class),
            BrassTunnel = of(TileBrassTunnel.class), ChainConveyor = of(com.electrifiedded.create.packages.ChainConveyor.Tile.class),
            ContraptionControls = of(BlockControls.Tile.class), CreativeFluidTank = of(TileTank.Creative.class), Deployer = of(TileDeployer.class), Depot = of(TileDepot.class),
            Ejector = of(TileEjector.class), FactoryPanel = of(FactoryGauge.Tile.class), FluidTank = of(TileTank.class), FluidValve = of(TileValve.class), Frogport = of(PackagePort.Frog.class),
            Funnel = of(TileFunnel.class), Harvester = of(BlockAttachedActor.Tile.class), HosePulley = of(TileHosePulley.class), ItemDrain = of(TileDrain.class),
            MechanicalCrafter = of(TileCrafter.class), MechanicalMixer = of(TileMechanicalMixer.class), MechanicalPress = of(TileMechanicalPress.class), Millstone = of(TileMillstone.class),
            NixieTube = of(TileNixieTube.class), Packager = of(BlockPackager.Tile.class), PortableFluidInterface = of(BlockInterface.Tile.class),
            PortableItemInterface = PortableFluidInterface, PortableStorageInterface = PortableFluidInterface, Postbox = of(PackagePort.Mail.class),
            PulseExtender = of(TileTimedDiode.class), PulseRepeater = PulseExtender, PulseTimer = PulseExtender, RedstoneLink = of(TileLink.class), Roller = of(BlockRoller.Tile.class),
            Saw = of(TileSaw.class), Signal = of(TrackSignal.Tile.class), SmartChute = of(TileChute.class), SmartFluidPipe = of(TileSmartPipe.class), SmartObserver = of(TileObserver.class),
            Spout = of(TileSpout.class), Station = of(com.electrifiedded.create.trains.Station.Tile.class), Sticker = of(BlockSticker.Tile.class), TableCloth = of(Shop.ClothTile.class),
            TrackObserver = of(com.electrifiedded.create.trains.TrackObserver.Tile.class), WaterWheel = of(TileWaterWheel.class);
}
