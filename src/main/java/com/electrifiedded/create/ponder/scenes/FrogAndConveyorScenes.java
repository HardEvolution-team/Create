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

public class FrogAndConveyorScenes {

    public static void conveyor(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("chain_conveyor", "Relaying rotational force using Chain Conveyors");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(.75f);
        scene.setSceneOffsetY(-1);
        scene.world()
            .showSection(util.select()
                .layer(0), EnumFacing.UP);

        Selection pole = util.select()
            .fromTo(1, 1, 6, 1, 3, 6);
        Selection cogs = util.select()
            .position(8, 1, 2);
        Selection cogs2 = util.select()
            .fromTo(7, 1, 1, 7, 3, 1);

        BlockPos conv1 = util.grid()
            .at(7, 4, 1);
        BlockPos conv2 = util.grid()
            .at(1, 4, 7);
        BlockPos conv3 = util.grid()
            .at(1, 2, 4);
        BlockPos conv4 = util.grid()
            .at(7, 4, 7);

        connection(builder, conv1, conv2, false);
        connection(builder, conv1, conv3, false);
        connection(builder, conv1, conv4, false);

        Selection pole3 = util.select()
            .position(1, 1, 4);
        Selection pole4 = util.select()
            .fromTo(7, 1, 7, 7, 3, 7);
        Selection cogsBelow = util.select()
            .fromTo(1, 2, 7, 1, 3, 7);
        Selection cogsAbove = util.select()
            .position(1, 5, 7);

        Selection conv1S = util.select()
            .position(conv1);
        Selection conv2S = util.select()
            .position(conv2);
        Selection conv3S = util.select()
            .position(conv3);
        Selection conv4S = util.select()
            .position(conv4);

        scene.world()
            .setKineticSpeed(conv2S, 0);

        scene.idle(5);
        scene.world()
            .showSection(cogs, EnumFacing.EAST);
        scene.idle(5);
        scene.world()
            .showSection(cogs2, EnumFacing.DOWN);
        scene.idle(5);
        scene.world()
            .showSection(conv1S, EnumFacing.DOWN);
        ElementLink<WorldSectionElement> poleE = scene.world()
            .showIndependentSection(pole, EnumFacing.DOWN);
        scene.world()
            .moveSection(poleE, util.vector()
                .of(0, 0, 1), 0);
        scene.idle(5);
        scene.world()
            .showSection(conv2S, EnumFacing.DOWN);
        scene.idle(20);

        ItemStack chainItem = Refs.stack(Items.CHAIN);
        scene.overlay()
            .showControls(util.vector()
                .topOf(conv1), Pointing.DOWN, 117)
            .rightClick()
            .withItem(chainItem);

        Vec3d c1 = util.vector()
            .centerOf(conv1);
        AxisAlignedBB bb1 = new AxisAlignedBB(c1, c1);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, conv1, bb1, 10);
        scene.idle(1);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, conv1, bb1.grow(1, 0.5, 1), 117);
        scene.idle(16);

        scene.overlay()
            .showControls(util.vector()
                .topOf(conv2), Pointing.DOWN, 100)
            .rightClick()
            .withItem(chainItem);

        Vec3d c2 = util.vector()
            .centerOf(conv2);
        AxisAlignedBB bb2 = new AxisAlignedBB(c2, c2);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, conv2, bb2, 10);
        scene.idle(1);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, conv2, bb2.grow(1, 0.5, 1), 100);
        scene.idle(10);

        connection(builder, conv1, conv2, true);
        scene.world()
            .setKineticSpeed(conv2S, -32);

        scene.overlay()
            .showText(80)
            .text("Right-click two conveyors with chains to connect them")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector()
                .topOf(conv1.add(-1, 0, -1)));
        scene.idle(90);

        scene.world()
            .showSection(pole3, EnumFacing.DOWN);
        scene.idle(3);
        scene.world()
            .showSection(pole4, EnumFacing.DOWN);
        scene.idle(6);
        scene.world()
            .showSection(conv3S, EnumFacing.DOWN);
        scene.idle(3);
        scene.world()
            .showSection(conv4S, EnumFacing.DOWN);
        scene.idle(12);
        connection(builder, conv1, conv3, true);
        scene.idle(3);
        connection(builder, conv1, conv4, true);
        scene.idle(20);

        scene.overlay()
            .showText(70)
            .text("Chain conveyors relay rotational power between each other..")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector()
                .topOf(conv3.add(-1, 0, -1)));
        scene.idle(60);

        scene.world()
            .hideIndependentSection(poleE, EnumFacing.SOUTH);
        scene.idle(20);
        scene.world()
            .showSection(cogsAbove, EnumFacing.DOWN);
        scene.idle(3);
        scene.world()
            .showSection(cogsBelow, EnumFacing.UP);
        scene.idle(12);

        scene.effects()
            .rotationDirectionIndicator(conv2.up());
        scene.idle(3);
        scene.effects()
            .rotationDirectionIndicator(conv2.down(2));
        scene.idle(10);

        scene.overlay()
            .showText(60)
            .text("..and connect to shafts above or below them")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector()
                .centerOf(util.grid()
                    .at(1, 2, 7)));
        scene.idle(60);
        scene.world()
            .hideSection(cogsBelow, EnumFacing.SOUTH);
        scene.idle(15);
        ElementLink<WorldSectionElement> poleE2 = scene.world()
            .showIndependentSection(pole, EnumFacing.EAST);
        scene.world()
            .moveSection(poleE2, util.vector()
                .of(0, 0, 1), 0);
        scene.idle(10);

        scene.overlay()
            .showText(80)
            .text("Right-click holding a wrench to start travelling on the chain")
            .attachKeyFrame()
            .independent(30);

        scene.idle(40);
        ElementLink<ParrotElement> parrot = new ElementLink<>(ParrotElement.class);
        Vec3d parrotStart = util.vector()
            .centerOf(conv2)
            .add(0, -1.45, 1);
        ChainConveyorParrotElement element =
            new ChainConveyorParrotElement(parrotStart, ParrotPose.FacePointOfInterestPose::new);
        scene.addInstruction(s -> { s.addElement(element); s.linkElement(element, parrot); element.appear(); });
        scene.special()
            .movePointOfInterest(util.grid()
                .at(0, 3, 2));

        scene.idle(20);
        scene.special()
            .moveParrot(parrot, util.vector()
                .of(-1, 0, -1), 14);
        scene.idle(14);
        scene.special()
            .movePointOfInterest(util.grid()
                .at(7, 3, 0));
        scene.special()
            .moveParrot(parrot, util.vector()
                .of(5.75, 0, -5.75), 90);
        scene.idle(65);

        scene.overlay()
            .showText(60)
            .text("At a junction, face towards a chain to follow it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector()
                .topOf(conv1));

        scene.idle(25);
        scene.special()
            .movePointOfInterest(util.grid()
                .at(9, 3, 1));
        scene.special()
            .moveParrot(parrot, util.vector()
                .of(1, 0, -1), 14);
        scene.idle(14);
        scene.special()
            .movePointOfInterest(util.grid()
                .at(9, 3, 3));
        scene.special()
            .moveParrot(parrot, util.vector()
                .of(0.5, 0, 0), 6);
        scene.idle(6);
        scene.special()
            .movePointOfInterest(util.grid()
                .at(8, 3, 10));
        scene.special()
            .moveParrot(parrot, util.vector()
                .of(0.5, 0, 0.5), 14);
        scene.idle(14);
        scene.special()
            .moveParrot(parrot, util.vector()
                .of(0, 0, 7), 78);
        scene.idle(78);
        scene.special()
            .hideElement(parrot, EnumFacing.SOUTH);
    }

    private static void connection(SceneBuilder builder, BlockPos p1, BlockPos p2, boolean connect) {
        new CreateSceneBuilder(builder).world()
            .modifyBlockEntity(p1, BE.ChainConveyor, be -> {
                if (connect)
                    be.chain(p2.subtract(p1), true);
                else
                    be.chain(p2.subtract(p1), false);
            });
        new CreateSceneBuilder(builder).world()
            .modifyBlockEntity(p2, BE.ChainConveyor, be -> {
                if (connect)
                    be.chain(p1.subtract(p2), true);
                else
                    be.chain(p1.subtract(p2), false);
            });
    }



    public static void frogPort(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("package_frogport", "Transporting packages between Frogports");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(.75f);
        scene.setSceneOffsetY(-1);

        BlockPos conv1 = util.grid()
            .at(1, 4, 7);
        BlockPos conv2 = util.grid()
            .at(7, 4, 7);
        BlockPos conv3 = util.grid()
            .at(7, 4, 1);
        Selection conv1S = util.select()
            .position(conv1);
        Selection conv2S = util.select()
            .position(conv2);
        Selection conv3S = util.select()
            .position(conv3);
        Selection largeCog = util.select()
            .position(2, 1, 8);
        Selection shaftPole = util.select()
            .fromTo(1, 1, 7, 1, 3, 7);
        Selection pole2 = util.select()
            .fromTo(7, 1, 7, 7, 3, 7);
        Selection pole3 = util.select()
            .fromTo(7, 1, 1, 7, 3, 1);
        Selection largeCog2 = util.select()
            .position(9, 0, 1);
        Selection fromBelt = util.select()
            .fromTo(9, 1, 0, 6, 1, 0)
            .add(util.select()
                .fromTo(5, 1, 0, 5, 1, 1));
        BlockPos fromFunnel = util.grid()
            .at(5, 2, 1);
        Selection logistics = util.select()
            .fromTo(2, 1, 2, 1, 1, 2);
        Selection toBelt = util.select()
            .fromTo(1, 1, 9, 0, 1, 9)
            .add(util.select()
                .fromTo(0, 1, 8, 0, 1, 6))
            .add(util.select()
                .fromTo(1, 1, 5, 0, 1, 5));
        BlockPos toFunnel = util.grid()
            .at(1, 2, 5);

        BlockPos fromFrog = util.grid()
            .at(5, 2, 2);
        BlockPos toFrog = util.grid()
            .at(2, 2, 5);
        Selection fromFrogS = util.select()
            .position(fromFrog);
        Selection toFrogS = util.select()
            .position(toFrog);

        Selection casing = util.select()
            .position(5, 1, 4);
        Selection fromBarrel = util.select()
            .position(5, 1, 3);
        Selection toBarrel = util.select()
            .position(3, 1, 5);
        Selection fromPackager = util.select()
            .fromTo(7, 1, 2, 5, 1, 2);
        Selection sign = util.select()
            .position(4, 1, 2);
        BlockPos lever = util.grid()
            .at(6, 1, 1);
        Selection toPackager = util.select()
            .fromTo(2, 1, 4, 0, 1, 4);

        scene.world()
            .showSection(util.select()
                .layer(0)
                .substract(largeCog2), EnumFacing.UP);
        scene.idle(10);
        scene.world()
            .showSection(largeCog, EnumFacing.SOUTH);
        scene.idle(2);
        scene.world()
            .showSection(shaftPole, EnumFacing.DOWN);
        scene.idle(2);
        scene.world()
            .showSection(pole2, EnumFacing.DOWN);
        scene.idle(2);
        scene.world()
            .showSection(pole3, EnumFacing.DOWN);
        scene.idle(5);
        scene.world()
            .showSection(conv1S, EnumFacing.DOWN);
        scene.world()
            .showSection(conv2S, EnumFacing.DOWN);
        scene.world()
            .showSection(conv3S, EnumFacing.DOWN);
        scene.idle(25);

        Vec3d fromTarget = util.vector()
            .of(6.78, 4.37, 3.5);

        ItemStack frogItem = AllBlocks.PACKAGE_FROGPORT.stack();
        scene.overlay()
            .showControls(fromTarget, Pointing.UP, 50)
            .rightClick()
            .withItem(frogItem);
        scene.idle(5);

        AxisAlignedBB bb1 = new AxisAlignedBB(fromTarget, fromTarget);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.WHITE, conv1, bb1, 10);
        scene.idle(1);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.WHITE, conv1, bb1.grow(0.025, 0.025, 0.025), 50);
        scene.idle(26);

        scene.overlay()
            .showText(80)
            .text("Right-click a Chain Conveyor and place the Frogport nearby")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(fromTarget);

        scene.idle(40);

        ElementLink<WorldSectionElement> fromFrogE = scene.world()
            .showIndependentSection(fromFrogS, EnumFacing.DOWN);
        scene.world()
            .moveSection(fromFrogE, util.vector()
                .of(0, -1, 0), 0);

        scene.idle(15);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, conv1, bb1.grow(0.025, 0.025, 0.025), 50);

        AxisAlignedBB bb2 = new AxisAlignedBB(fromFrog.down()).contract(0, 0.75, 0);

        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, conv2, bb2, 50);
        scene.idle(10);
        scene.overlay()
            .showLine(PonderPalette.GREEN, util.vector()
                .topOf(fromFrog.down()), fromTarget, 40);
        scene.idle(45);

        scene.overlay()
            .showControls(util.vector()
                .topOf(fromFrog.down()), Pointing.DOWN, 40)
            .rightClick();
        scene.idle(7);
        scene.overlay()
            .showOutlineWithText(util.select()
                .position(fromFrog.down()), 70)
            .attachKeyFrame()
            .colored(PonderPalette.BLUE)
            .text("Assign it an address in the inventory UI")
            .pointAt(util.vector()
                .topOf(fromFrog.down()))
            .placeNearTarget();
        scene.idle(80);

        scene.world()
            .moveSection(fromFrogE, util.vector()
                .of(0, 1, 0), 10);
        scene.idle(10);
        ElementLink<WorldSectionElement> casingE = scene.world()
            .showIndependentSection(casing, EnumFacing.NORTH);
        scene.world()
            .moveSection(casingE, util.vector()
                .of(0, 0, -2), 0);
        scene.idle(5);
        scene.world()
            .showSection(largeCog2, EnumFacing.UP);
        scene.world()
            .showSection(fromBelt, EnumFacing.SOUTH);
        scene.idle(5);
        scene.world()
            .showSection(util.select()
                .position(fromFunnel), EnumFacing.DOWN);
        scene.idle(10);

        ItemStack box = Box.plain();
        Box.address(box, "Peter");

        scene.world()
            .createItemOnBelt(util.grid()
                .at(5, 1, 0), EnumFacing.NORTH, box);
        scene.idle(5);

        scene.world()
            .multiplyKineticSpeed(util.select()
                .fromTo(9, 0, 1, 5, 1, 0), 1 / 32f);

        scene.overlay()
            .showText(60)
            .attachKeyFrame()
            .text("If the address of an inserted package does not match it..")
            .pointAt(util.vector()
                .topOf(5, 0, 3))
            .placeNearTarget();

        scene.idle(70);

        scene.overlay()
            .showText(40)
            .colored(PonderPalette.BLUE)
            .text("Albert")
            .pointAt(util.vector()
                .topOf(fromFrog))
            .placeNearTarget();
        scene.idle(5);
        scene.overlay()
            .showText(40)
            .colored(PonderPalette.OUTPUT)
            .text("\u2192 Peter")
            .pointAt(util.vector()
                .centerOf(util.grid()
                    .at(5, 2, 0)))
            .placeNearTarget();

        scene.idle(50);

        scene.world()
            .multiplyKineticSpeed(util.select()
                .fromTo(9, 0, 1, 5, 1, 0), 32f);
        scene.idle(13);
        scene.world()
            .removeItemsFromBelt(util.grid()
                .at(5, 1, 1));
        scene.world()
            .flapFunnel(fromFunnel, false);
        scene.idle(15);
        scene.world()
            .modifyBlockEntity(fromFrog, BE.Frogport, be -> be.startAnimation(box, true));
        scene.idle(15);

        scene.overlay()
            .showText(60)
            .text("..the Frogport will place the package on the conveyor")
            .pointAt(fromTarget.add(0, 0, 1.5))
            .placeNearTarget();
        scene.idle(95);

        scene.overlay()
            .showText(60)
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .text("Packages spin in place if they have no valid destination")
            .pointAt(util.vector()
                .of(6.5, 4.25, 7.5))
            .placeNearTarget();
        scene.idle(60);

        scene.world()
            .showSection(util.select()
                .position(toFrog.down()), EnumFacing.SOUTH);
        scene.idle(5);
        scene.world()
            .showSection(toFrogS, EnumFacing.DOWN);
        scene.idle(15);

        Vec3d toTarget = util.vector()
            .of(3.5, 4.37, 6.78);
        AxisAlignedBB bb3 = new AxisAlignedBB(toTarget, toTarget);
        AxisAlignedBB bb4 = new AxisAlignedBB(toFrog).contract(0, 0.75, 0);

        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, conv3, bb3.grow(0.025, 0.025, 0.025), 80);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, lever, bb4, 80);
        scene.overlay()
            .showLine(PonderPalette.GREEN, util.vector()
                .topOf(toFrog), toTarget, 80);

        scene.idle(10);

        scene.overlay()
            .showText(70)
            .text("More Frogports can be added anywhere on the chain network")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(toTarget);

        scene.idle(75);

        scene.overlay()
            .showText(70)
            .colored(PonderPalette.BLUE)
            .text("Peter")
            .pointAt(util.vector()
                .topOf(toFrog))
            .placeNearTarget();
        scene.idle(30);

        scene.world()
            .modifyBlockEntity(conv2, BE.ChainConveyor, be -> boxTransfer(conv1, conv2, be));

        scene.idle(50);
        scene.overlay()
            .showText(70)
            .attachKeyFrame()
            .text("Packages find their path to a matching frog on the chain network")
            .pointAt(util.vector()
                .topOf(toFrog))
            .placeNearTarget();
        scene.idle(40);

        scene.world()
            .showSection(toBelt, EnumFacing.SOUTH);
        scene.idle(10);
        scene.world()
            .showSection(util.select()
                .position(toFunnel), EnumFacing.DOWN);
        scene.idle(15);

        scene.world()
            .createItemOnBelt(util.grid()
                .at(1, 1, 5), EnumFacing.EAST, box);
        scene.idle(20);
        scene.world()
            .hideSection(util.select()
                    .fromTo(0, 1, 6, 0, 1, 9)
                    .add(util.select()
                        .position(1, 1, 9)),
                EnumFacing.SOUTH);
        scene.world()
            .setKineticSpeed(util.select()
                .fromTo(1, 1, 5, 0, 1, 5), 0);

        scene.overlay()
            .showText(50)
            .colored(PonderPalette.BLUE)
            .text("Peter")
            .pointAt(util.vector()
                .topOf(toFrog))
            .placeNearTarget();
        scene.idle(5);
        scene.overlay()
            .showText(55)
            .colored(PonderPalette.OUTPUT)
            .text("\u2192 Peter")
            .pointAt(util.vector()
                .centerOf(util.grid()
                    .at(0, 2, 5)))
            .placeNearTarget();

        scene.idle(60);

        scene.world()
            .hideSection(util.select()
                .fromTo(1, 2, 5, 0, 1, 5), EnumFacing.WEST);
        scene.world()
            .hideSection(util.select()
                    .fromTo(5, 2, 1, 5, 1, 0)
                    .add(util.select()
                        .fromTo(6, 1, 0, 9, 1, 0)),
                EnumFacing.NORTH);
        scene.world()
            .hideSection(util.select()
                .position(9, 0, 1), EnumFacing.DOWN);

        scene.idle(15);

        scene.world()
            .hideIndependentSection(casingE, EnumFacing.WEST);
        scene.world()
            .hideSection(util.select()
                .position(2, 1, 5), EnumFacing.WEST);
        scene.idle(15);
        ElementLink<WorldSectionElement> fromBarrelE = scene.world()
            .showIndependentSection(fromBarrel, EnumFacing.WEST);
        scene.world()
            .moveSection(fromBarrelE, util.vector()
                .of(0, 0, -1), 0);
        ElementLink<WorldSectionElement> toBarrelE = scene.world()
            .showIndependentSection(toBarrel, EnumFacing.WEST);
        scene.world()
            .moveSection(toBarrelE, util.vector()
                .of(-1, 0, 0), 0);
        scene.idle(20);

        scene.overlay()
            .showOutlineWithText(util.select()
                .position(fromFrog.down())
                .add(fromFrogS), 70)
            .attachKeyFrame()
            .colored(PonderPalette.BLUE)
            .text("Frogports can directly interface with inventories below them")
            .pointAt(util.vector()
                .topOf(fromFrog.down()))
            .placeNearTarget();

        scene.idle(70);

        scene.world()
            .hideIndependentSection(fromBarrelE, EnumFacing.WEST);
        scene.world()
            .hideIndependentSection(toBarrelE, EnumFacing.EAST);
        scene.idle(15);

        scene.world()
            .showIndependentSection(fromPackager, EnumFacing.WEST);
        ElementLink<WorldSectionElement> toPackagerE = scene.world()
            .showIndependentSection(toPackager, EnumFacing.EAST);
        scene.world()
            .moveSection(toPackagerE, util.vector()
                .of(0, 0, 1), 0);
        ElementLink<WorldSectionElement> leverE = scene.world()
            .showIndependentSection(util.select()
                .position(lever), EnumFacing.DOWN);
        scene.world()
            .moveSection(leverE, util.vector()
                .of(-1, 0, 0), 0);
        scene.idle(15);

        scene.overlay()
            .showText(90)
            .attachKeyFrame()
            .text("This also works with packagers. Items can be packed and shipped directly")
            .pointAt(util.vector()
                .blockSurface(fromFrog.down(), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(100);

        scene.world()
            .showSection(sign, EnumFacing.EAST);
        scene.idle(10);

        scene.overlay()
            .showText(80)
            .colored(PonderPalette.BLUE)
            .text("Albert")
            .pointAt(util.vector()
                .topOf(fromFrog))
            .placeNearTarget();
        scene.overlay()
            .showText(80)
            .colored(PonderPalette.BLUE)
            .text("Peter")
            .pointAt(util.vector()
                .topOf(toFrog))
            .placeNearTarget();
        scene.idle(20);

        scene.overlay()
            .showOutlineWithText(util.select()
                    .position(fromFrog.down())
                    .add(util.select()
                        .position(fromFrog.down()
                            .west())),
                70)
            .colored(PonderPalette.OUTPUT)
            .text("Addresses packages to 'Peter'")
            .pointAt(util.vector()
                .blockSurface(fromFrog.down()
                    .west(), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(80);

        scene.overlay()
            .showControls(util.vector()
                .blockSurface(util.grid()
                    .at(6, 1, 2), EnumFacing.UP)
                .add(0.5, 0, 0), Pointing.DOWN, 40)
            .withItem(Refs.stack(Items.DIAMOND));
        scene.idle(25);

        scene.addKeyframe();

        scene.effects()
            .indicateRedstone(util.grid()
                .at(5, 1, 1));
        scene.world()
            .toggleRedstonePower(util.select()
                .fromTo(5, 1, 2, 6, 1, 1));
        scene.idle(5);

        PonderHilo.packagerCreate(scene, util.grid()
            .at(5, 1, 2), box);
        scene.idle(30);

        scene.world()
            .modifyBlockEntity(util.grid()
                .at(5, 1, 2), BE.Packager, be -> {
                be.hold(ItemStack.EMPTY);
            });
        scene.world()
            .modifyBlockEntity(fromFrog, BE.Frogport, be -> be.startAnimation(box, true));

        scene.idle(40);

        scene.world()
            .modifyBlockEntity(conv2, BE.ChainConveyor, be -> boxTransfer(conv1, conv2, be));
        scene.idle(50);

        PonderHilo.packagerUnpack(scene, util.grid()
            .at(2, 1, 4), box);
        scene.idle(20);

        scene.overlay()
            .showControls(util.vector()
                .blockSurface(util.grid()
                    .at(0, 1, 5), EnumFacing.UP)
                .add(0.5, 0, 0), Pointing.DOWN, 40)
            .withItem(Refs.stack(Items.DIAMOND));
        scene.idle(60);

        scene.overlay()
            .showControls(util.vector()
                    .centerOf(util.grid()
                        .at(2, 2, 5)),
                Pointing.RIGHT, 40)
            .rightClick()
            .withItem(AllBlocks.CLIPBOARD.stack());
        scene.idle(10);

        scene.overlay()
            .showText(90)
            .attachKeyFrame()
            .text("Right-click Frogports with a clipboard to collect their address")
            .pointAt(util.vector()
                .blockSurface(toFrog, EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(70);

        scene.world()
            .showSection(logistics, EnumFacing.DOWN);
        scene.idle(30);

        scene.overlay()
            .showText(120)
            .text("Clipboards with collected names can help auto-complete address inputs in other UIs")
            .pointAt(util.vector()
                .topOf(util.grid()
                    .at(2, 1, 2)))
            .placeNearTarget();
        scene.idle(70);
    }

    public static void boxTransfer(BlockPos to, BlockPos from, Machine be) { be.boxTransfer(to.subtract(from)); }
}
