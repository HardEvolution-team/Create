/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder.scenes;

import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.create.ponder.*;
import com.electrifiedded.create.ponder.AllRefs.*;
import com.electrifiedded.archaiclib.modern.ponder.ParrotPose.*;
import com.electrifiedded.archaiclib.modern.ponder.SceneBuilder.ParticleEmitter;
import com.electrifiedded.archaiclib.modern.rail.SignalPoint;
import com.electrifiedded.create.arm.TileArm.Phase;
import com.electrifiedded.create.packages.Box;
import com.electrifiedded.create.ponder.CreateSceneBuilder.BeltItemElement;
import com.electrifiedded.create.ponder.Machine.Mode;
import com.electrifiedded.create.ponder.P.*;
import net.minecraft.entity.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.apache.commons.lang3.mutable.MutableObject;

import java.util.*;
import java.util.function.*;

public class SteamScenes {

    public static void whistle(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("steam_whistle", "Setting up Steam Whistles");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();

        Selection tank = util.select().fromTo(3, 1, 2, 3, 2, 2);
        Selection boiler = util.select().fromTo(2, 2, 2, 2, 3, 2);
        BlockPos leverPos = util.grid().at(1, 3, 2);
        Selection lever = util.select().position(leverPos);
        Selection whistleArea = util.select().fromTo(2, 3, 1, 2, 7, 1);
        BlockPos whistlePos = util.grid().at(2, 3, 1);
        Selection campfire = util.select().position(2, 1, 2);

        scene.idle(15);
        ElementLink<WorldSectionElement> tankElement = scene.world().showIndependentSection(tank, EnumFacing.DOWN);
        scene.world().moveSection(tankElement, util.vector().of(-1, 0, 0), 0);
        scene.idle(10);
        ElementLink<WorldSectionElement> whistleElement =
            scene.world().showIndependentSection(whistleArea, EnumFacing.SOUTH);
        scene.world().moveSection(whistleElement, util.vector().of(0, -1, 0), 0);
        scene.idle(15);
        scene.world().moveSection(tankElement, util.vector().of(0, -1000, 0), 0);
        scene.world().hideIndependentSection(tankElement, null);
        ElementLink<WorldSectionElement> boilerElement = scene.world().showIndependentSectionImmediately(boiler);
        scene.world().moveSection(boilerElement, util.vector().of(0, -1, 0), 0);
        scene.effects().indicateSuccess(util.grid().at(2, 1, 2));
        scene.idle(25);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("Steam Whistles can be placed on a Fluid Tank")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(60);

        scene.world().moveSection(boilerElement, util.vector().of(0, 1, 0), 15);
        scene.world().moveSection(whistleElement, util.vector().of(0, 1, 0), 15);
        scene.idle(10);
        scene.world().showSection(campfire, EnumFacing.NORTH);
        scene.idle(15);

        scene.overlay().showText(50)
            .attachKeyFrame()
            .text("If the tank receives sufficient heat...")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 1, 2), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(40);

        scene.world().showSection(lever, EnumFacing.DOWN);
        scene.idle(20);
        scene.world().toggleRedstonePower(whistleArea);
        scene.world().toggleRedstonePower(lever);
        scene.effects().indicateRedstone(leverPos);
        scene.idle(10);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("...the Whistle will play a note when activated")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH))
            .placeNearTarget();

        scene.idle(10);
        scene.world().toggleRedstonePower(whistleArea);
        scene.world().toggleRedstonePower(lever);
        scene.idle(20);
        scene.world().toggleRedstonePower(whistleArea);
        scene.world().toggleRedstonePower(lever);
        scene.effects().indicateRedstone(leverPos);
        scene.idle(20);
        scene.world().toggleRedstonePower(whistleArea);
        scene.world().toggleRedstonePower(lever);
        scene.idle(40);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.EAST), Pointing.RIGHT, 50)
            .withItem(AllBlocks.STEAM_WHISTLE.stack())
            .rightClick();
        scene.idle(6);
        PonderBlock extension = AllBlocks.STEAM_WHISTLE_EXTENSION.block();
        scene.world().setBlock(whistlePos.up(), extension, false);
        scene.idle(20);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("Use a Whistle item on the block to lower its pitch")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH))
            .placeNearTarget();

        scene.idle(40);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.EAST), Pointing.RIGHT, 2)
            .withItem(AllBlocks.STEAM_WHISTLE.stack())
            .rightClick();
        scene.idle(6);
        scene.world().cycleBlockProperty(whistlePos.up(), P.WHISTLE_SHAPE);
        scene.idle(4);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.EAST), Pointing.RIGHT, 2)
            .withItem(AllBlocks.STEAM_WHISTLE.stack())
            .rightClick();
        scene.idle(6);
        scene.world().setBlock(whistlePos.up(2), extension, false);
        scene.world().cycleBlockProperty(whistlePos.up(), P.WHISTLE_SHAPE);
        scene.idle(4);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.EAST), Pointing.RIGHT, 2)
            .withItem(AllBlocks.STEAM_WHISTLE.stack())
            .rightClick();
        scene.idle(6);
        scene.world().cycleBlockProperty(whistlePos.up(2), P.WHISTLE_SHAPE);
        scene.idle(4);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.EAST), Pointing.RIGHT, 2)
            .withItem(AllBlocks.STEAM_WHISTLE.stack())
            .rightClick();
        scene.idle(6);
        scene.world().cycleBlockProperty(whistlePos.up(2), P.WHISTLE_SHAPE);
        scene.world().setBlock(whistlePos.up(3), extension, false);
        scene.idle(20);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.EAST), Pointing.RIGHT, 50)
            .withItem(AllItems.WRENCH.stack())
            .rightClick();
        scene.idle(6);
        for (int i = 0; i < 4; i++) {
            scene.world().cycleBlockProperty(whistlePos.up(i), P.SIZE);
            scene.idle(1);
        }
        scene.idle(20);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("Cycle between three different octaves using a Wrench")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH))
            .placeNearTarget();

        scene.idle(40);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.EAST), Pointing.RIGHT, 4)
            .withItem(AllItems.WRENCH.stack())
            .rightClick();
        scene.idle(6);
        for (int i = 0; i < 4; i++) {
            scene.world().cycleBlockProperty(whistlePos.up(i), P.SIZE);
            scene.idle(1);
        }

        scene.idle(20);
        scene.world().toggleRedstonePower(whistleArea);
        scene.world().toggleRedstonePower(lever);
        scene.effects().indicateRedstone(leverPos);
        scene.idle(20);
        scene.world().toggleRedstonePower(whistleArea);
        scene.world().toggleRedstonePower(lever);
        scene.idle(20);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 1), EnumFacing.DOWN), Pointing.UP, 80)
                .withItem(AllItems.GOGGLES.stack());
        scene.idle(6);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .colored(PonderPalette.BLUE)
            .text("Engineer's Goggles can help to find out the current pitch of a Whistle")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(40);
    }

    public static void engine(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("steam_engine", "Setting up Steam Engines");
        scene.configureBasePlate(0, 0, 7);
        scene.setSceneOffsetY(-1);
        scene.scaleSceneView(.9f);
        scene.showBasePlate();

        Selection fakeGround = util.select().fromTo(4, 0, 0, 2, 0, 0);
        ElementLink<WorldSectionElement> fakeGroundElement =
            scene.world().showIndependentSection(fakeGround, EnumFacing.UP);
        scene.world().moveSection(fakeGroundElement, util.vector().of(1, 0, 1), 0);

        Selection campfires = util.select().fromTo(4, 1, 4, 5, 1, 3);
        Selection burners = util.select().fromTo(3, 1, 3, 2, 1, 4);

        Selection tank = util.select().fromTo(4, 2, 3, 5, 2, 4);
        Selection boiler1 = util.select().fromTo(5, 4, 2, 4, 4, 1);
        Selection boiler2 = util.select().fromTo(5, 7, 6, 4, 4, 5);
        Selection boiler3 = util.select().fromTo(5, 4, 3, 4, 11, 4);

        Selection engine = util.select().position(2, 2, 3);
        Selection engine1 = util.select().fromTo(3, 4, 1, 2, 4, 1);
        BlockPos engine1ShaftPos = util.grid().at(1, 4, 1);
        Selection engine1Shaft = util.select().position(1, 4, 1);

        Selection pumpCogs = util.select().fromTo(6, 1, 7, 6, 1, 2);
        Selection largeCog = util.select().position(5, 0, 7);

        Selection pump1 = util.select().fromTo(5, 2, 2, 4, 1, 1);
        Selection pump2 = util.select().fromTo(5, 2, 7, 4, 1, 6);
        Selection pump3 = util.select().fromTo(2, 3, 7, 1, 1, 6);

        scene.world().modifyBlock(util.grid().at(4, 2, 7), s -> s.setValue(P.FACING, EnumFacing.SOUTH), false);
        scene.world().modifyBlock(util.grid().at(1, 2, 7), s -> s.setValue(P.FACING, EnumFacing.SOUTH), false);
        scene.world().modifyBlock(util.grid().at(2, 3, 7), s -> s.setValue(P.FACING, EnumFacing.SOUTH), false);

        scene.idle(15);
        ElementLink<WorldSectionElement> tankElement = scene.world().showIndependentSection(tank, EnumFacing.DOWN);
        scene.world().moveSection(tankElement, util.vector().of(0, -1, 0), 0);
        scene.idle(10);
        ElementLink<WorldSectionElement> engineElement = scene.world().showIndependentSection(engine, EnumFacing.EAST);
        scene.world().moveSection(engineElement, util.vector().of(1, -1, 0), 0);
        scene.idle(15);
        scene.world().moveSection(tankElement, util.vector().of(0, -1000, 0), 0);
        scene.world().hideIndependentSection(tankElement, null);
        ElementLink<WorldSectionElement> boilerElement = scene.world().showIndependentSectionImmediately(boiler1);
        scene.world().moveSection(boilerElement, util.vector().of(0, -3, 2), 0);
        scene.effects().indicateSuccess(util.grid().at(5, 1, 3));
        scene.effects().indicateSuccess(util.grid().at(4, 1, 3));
        scene.effects().indicateSuccess(util.grid().at(5, 1, 4));
        scene.effects().indicateSuccess(util.grid().at(4, 1, 4));
        scene.idle(25);

        scene.overlay().showText(50)
            .attachKeyFrame()
            .text("Steam Engines can be placed on a Fluid Tank")
            .pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(60);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(3, 1, 3), EnumFacing.UP), Pointing.DOWN, 60)
                .withItem(AllBlocks.SHAFT.stack())
                .rightClick();
        scene.idle(10);
        scene.world().setBlock(engine1ShaftPos, AllBlocks.SHAFT.block()
            .setValue(P.AXIS, EnumFacing.Axis.Z), false);
        ElementLink<WorldSectionElement> engineShaftElement = scene.world().showIndependentSection(engine1Shaft, null);
        scene.world().moveSection(engineShaftElement, util.vector().of(0, -3, 2), 0);
        scene.idle(5);
        scene.world().moveSection(engineElement, util.vector().of(0, -1000, 0), 0);
        scene.world().hideIndependentSection(engineElement, null);
        engineElement = scene.world().showIndependentSectionImmediately(engine1);
        scene.world().moveSection(engineElement, util.vector().of(0, -3, 2), 0);
        scene.world().setBlock(engine1ShaftPos, AllBlocks.POWERED_SHAFT.block()
            .setValue(P.AXIS, EnumFacing.Axis.Z), false);
        scene.effects().indicateSuccess(util.grid().at(1, 1, 3));
        scene.idle(40);

        scene.overlay().showText(80)
            .attachKeyFrame()
            .colored(PonderPalette.BLUE)
            .text("Clicking the engine with a Shaft creates the Kinetic Output")
            .pointAt(util.vector().centerOf(util.grid().at(1, 1, 3)))
            .placeNearTarget();
        scene.idle(90);

        scene.world().multiplyKineticSpeed(largeCog, -1);
        scene.world().multiplyKineticSpeed(pumpCogs, -1);
        scene.world().multiplyKineticSpeed(pump1, -1);
        scene.world().multiplyKineticSpeed(pump2, -1);

        scene.world().moveSection(boilerElement, util.vector().of(0, 1, 0), 15);
        scene.world().moveSection(engineElement, util.vector().of(0, 1, 0), 15);
        scene.world().moveSection(engineShaftElement, util.vector().of(0, 1, 0), 15);
        scene.idle(10);
        scene.world().showSection(campfires, EnumFacing.NORTH);
        scene.idle(10);
        scene.world().hideIndependentSection(fakeGroundElement, EnumFacing.DOWN);
        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(pump1, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(pumpCogs, EnumFacing.WEST);
        scene.idle(25);

        scene.overlay().showText(60)
            .attachKeyFrame()
            .text("With sufficient Heat, Water and Boiler space...")
            .pointAt(util.vector().blockSurface(util.grid().at(4, 2, 4), EnumFacing.UP))
            .placeNearTarget();
        scene.idle(30);

        scene.world().setKineticSpeed(engine1Shaft, 16);
        scene.effects().createRedstoneParticles(util.grid().at(3, 2, 3), 0xFFFFFF, 10);
        scene.idle(40);

        scene.overlay().showText(60)
            .text("...they will generate Rotational Force")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 3), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(70);

        scene.overlay().showOutlineWithText(util.select().fromTo(5, 2, 3, 4, 2, 4), 50)
            .attachKeyFrame()
            .text("The minimal setup requires 4 Fluid Tanks")
            .pointAt(util.vector().blockSurface(util.grid().at(4, 2, 4), EnumFacing.UP))
            .placeNearTarget();
        scene.idle(60);

        scene.world().hideSection(campfires, EnumFacing.SOUTH);
        scene.idle(15);
        ElementLink<WorldSectionElement> burnersElement = scene.world().showIndependentSection(burners, EnumFacing.SOUTH);
        scene.world().moveSection(burnersElement, util.vector().of(2, 0, 0), 0);
        scene.idle(25);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(4, 1, 3), EnumFacing.EAST), Pointing.RIGHT, 60)
                .withItem(Refs.stack(Items.OAK_LOG))
                .rightClick();
        scene.idle(10);
        scene.world().setBlocks(burners, AllBlocks.BLAZE_BURNER.block()
            .setValue(P.HEAT_LEVEL, HeatLevel.KINDLED), false);
        scene.idle(5);

        scene.world().setKineticSpeed(engine1Shaft, 64);
        scene.effects().createRedstoneParticles(util.grid().at(3, 2, 3), 0xFFFFFF, 10);
        scene.idle(40);

        scene.overlay().showText(80)
            .text("With the help of Blaze Burners, the power output can be increased")
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(4, 1, 3), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(90);

        scene.world().hideSection(pump1, EnumFacing.UP);
        scene.idle(5);
        scene.world().hideIndependentSection(boilerElement, EnumFacing.SOUTH);
        scene.idle(10);
        boilerElement = scene.world().showIndependentSection(boiler2, EnumFacing.SOUTH);
        scene.world().moveSection(boilerElement, util.vector().of(0, -2, -2), 0);
        scene.idle(10);
        ElementLink<WorldSectionElement> pumpElement = scene.world().showIndependentSection(pump2, EnumFacing.DOWN);
        scene.world().moveSection(pumpElement, util.vector().of(0, 0, -5), 0);
        scene.idle(20);

        Vec3d target = util.vector().blockSurface(util.grid().at(4, 3, 3), EnumFacing.WEST);
        scene.overlay().showText(80)
            .text("Higher power levels require more Water, Size and Heat")
            .attachKeyFrame()
            .pointAt(target)
            .placeNearTarget();
        scene.idle(90);

        scene.overlay().showControls(target.add(0, 0, 0.5), Pointing.DOWN, 60).withItem(AllItems.GOGGLES.stack());
        scene.idle(6);
        scene.overlay().showText(80)
            .text("The boiler's current power level can be inspected with Engineer's Goggles")
            .attachKeyFrame()
            .colored(PonderPalette.BLUE)
            .pointAt(target.add(0, 0, 0.5))
            .placeNearTarget();
        scene.idle(90);

        scene.world().showSectionAndMerge(util.select().fromTo(3, 4, 6, 1, 4, 6), EnumFacing.EAST, boilerElement);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(1, 4, 6), 64);
        scene.world().showSectionAndMerge(util.select().fromTo(3, 5, 6, 1, 5, 6), EnumFacing.EAST, boilerElement);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(1, 5, 6), -64);
        scene.world().showSectionAndMerge(util.select().fromTo(3, 5, 5, 1, 5, 5), EnumFacing.EAST, boilerElement);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(1, 5, 5), -64);
        scene.world().showSectionAndMerge(util.select().fromTo(1, 4, 7, 1, 5, 7), EnumFacing.NORTH, boilerElement);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().position(1, 5, 7), -64);
        scene.world().setKineticSpeed(util.select().position(1, 4, 7), 64);
        scene.idle(20);

        scene.overlay().showText(100)
            .text("With each added power level, an additional Engine can output at full capacity")
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .pointAt(util.vector().blockSurface(util.grid().at(1, 3, 3), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(110);

        scene.overlay().showText(30)
            .text("Lvl 4")
            .colored(PonderPalette.BLUE)
            .pointAt(util.vector().blockSurface(util.grid().at(4, 4, 4), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(40);
        scene.overlay().showOutlineWithText(util.select().fromTo(3, 2, 3, 3, 3, 4), 30)
            .text("4 Engines")
            .colored(PonderPalette.BLUE)
            .pointAt(util.vector().blockSurface(util.grid().at(3, 3, 4), EnumFacing.UP))
            .placeNearTarget();
        scene.idle(30);

        scene.world().hideIndependentSection(pumpElement, EnumFacing.UP);
        scene.idle(5);
        scene.world().hideIndependentSection(boilerElement, EnumFacing.SOUTH);
        scene.world().hideIndependentSection(engineElement, EnumFacing.SOUTH);
        scene.world().hideIndependentSection(engineShaftElement, EnumFacing.SOUTH);
        scene.idle(20);

        scene.overlay().showControls(util.vector().of(5, 2, 4), Pointing.DOWN, 10).withItem(AllItems.BLAZE_CAKE.stack())
                .rightClick();
        scene.idle(6);
        scene.world().setBlocks(burners, AllBlocks.BLAZE_BURNER.block()
            .setValue(P.HEAT_LEVEL, HeatLevel.SEETHING), false);
        scene.idle(15);

        boilerElement = scene.world().showIndependentSection(boiler3, EnumFacing.SOUTH);
        scene.world().moveSection(boilerElement, util.vector().of(0, -2, 0), 0);
        scene.idle(10);
        pumpElement = scene.world().showIndependentSection(pump3, EnumFacing.DOWN);
        scene.world().moveSection(pumpElement, util.vector().of(3, 0, -5), 0);
        scene.idle(20);

        ElementLink<WorldSectionElement> cogsElement =
            scene.world().showIndependentSection(util.select().position(1, 1, 7), EnumFacing.NORTH);
        scene.world().moveSection(cogsElement, util.vector().of(0, -2, -2), 0);

        Selection previous = null;
        boolean previousForward = false;
        for (int y = 4; y < 9; y++) {
            if (y != 6)
                for (boolean left : Refs.Iterate.trueAndFalse) {
                    int z = (left ^ y % 2 == 0) ? 3 : 4;
                    if (previous != null)
                        scene.world().setKineticSpeed(previous, previousForward ? 64 : -64);
                    scene.world().showSectionAndMerge(previous = util.select().fromTo(3, y, z, 1, y, z), EnumFacing.EAST,
                                                      boilerElement);
                    previousForward = y % 2 == 0;
                    scene.idle(5);
                }

            scene.world().showSectionAndMerge(util.select().position(1, y, 7), EnumFacing.NORTH, cogsElement);
            scene.world().setKineticSpeed(util.select().position(1, y, 7), y % 2 == 0 ? 64 : -64);
        }

        scene.world().setKineticSpeed(previous, 64);

        scene.overlay().showText(30)
            .text("Lvl 8")
            .colored(PonderPalette.BLUE)
            .pointAt(util.vector().blockSurface(util.grid().at(4, 4, 3), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(40);
        scene.overlay().showOutlineWithText(util.select().fromTo(3, 2, 3, 3, 6, 4), 30)
            .text("8 Engines")
            .colored(PonderPalette.BLUE)
            .pointAt(util.vector().blockSurface(util.grid().at(3, 3, 4), EnumFacing.UP))
            .placeNearTarget();
        scene.idle(30);

    }

}
