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

public class PistonScenes {

    public static void movement(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_piston", "Moving Structures using Mechanical Pistons");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0)
            .add(util.select().position(0, 1, 2)), EnumFacing.UP);

        Selection kinetics = util.select().fromTo(3, 1, 3, 3, 1, 2);
        BlockPos piston = util.grid().at(3, 1, 2);
        BlockPos leverPos = util.grid().at(3, 2, 4);
        BlockPos shaft = util.grid().at(3, 1, 3);

        scene.idle(5);
        scene.world().showSection(util.select().fromTo(3, 1, 3, 3, 2, 5), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(piston), EnumFacing.DOWN);
        ElementLink<WorldSectionElement> contraption =
            scene.world().showIndependentSection(util.select().position(3, 1, 1), EnumFacing.DOWN);
        scene.world().moveSection(contraption, util.vector().of(0, 0, 1), 0);
        scene.idle(20);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .east()), EnumFacing.DOWN, contraption);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .east(2)), EnumFacing.DOWN, contraption);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .west()), EnumFacing.DOWN, contraption);
        scene.idle(15);

        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(-2, 0, 0), 40);
        scene.overlay().showText(55)
            .pointAt(util.vector().topOf(piston))
            .placeNearTarget()
            .attachKeyFrame()
            .text("Mechanical Pistons can move blocks in front of them");
        scene.idle(65);

        scene.overlay().showText(45)
            .pointAt(util.vector().blockSurface(shaft, EnumFacing.SOUTH))
            .placeNearTarget()
            .text("Speed and direction of movement depend on the Rotational Input");
        scene.world().setBlock(util.grid().at(2, 1, 1), Blocks.AIR.block(), false);
        scene.world().setBlock(util.grid().at(0, 1, 2), Blocks.OAK_PLANKS.block(), false);
        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(2, 0, 0), 40);
        scene.idle(60);

        scene.overlay().showControls(util.vector().blockSurface(piston, EnumFacing.WEST), Pointing.DOWN, 30).rightClick()
                .withItem(Refs.stack(Items.SLIME_BALL));
        scene.idle(7);
        scene.world().modifyBlock(piston.north(), s -> s.setValue(P.PISTON_TYPE, PistonType.STICKY),
                                  false);
        scene.effects().superGlue(piston, EnumFacing.WEST, true);

        scene.idle(33);
        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(-2, 0, 0), 40);

        scene.idle(25);
        scene.overlay().showText(60)
            .pointAt(util.vector().topOf(piston))
            .placeNearTarget()
            .attachKeyFrame()
            .text("Sticky Mechanical Pistons can pull the attached blocks back");
        scene.idle(20);
        scene.world().setBlock(util.grid().at(2, 1, 1), Blocks.OAK_PLANKS.block(), false);
        scene.world().setBlock(util.grid().at(0, 1, 2), Blocks.AIR.block(), false);
        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(2, 0, 0), 40);

        scene.idle(50);
        scene.world().setBlock(util.grid().at(2, 1, 1), Blocks.AIR.block(), false);

        scene.world().replaceBlocks(util.select().fromTo(2, 3, 2, 2, 2, 0), Blocks.OAK_PLANKS.block(), false);
        scene.overlay().showOutline(PonderPalette.GREEN, "glue", util.select().fromTo(2, 2, 3, 2, 1, 3)
            .add(util.select().fromTo(2, 1, 3, 2, 1, 1))
            .add(util.select().position(1, 1, 1)), 40);
        scene.overlay().showControls(util.vector().centerOf(util.grid().at(2, 2, 0)), Pointing.RIGHT, 40)
            .withItem(AllItems.SUPER_GLUE.stack());

        ElementLink<WorldSectionElement> chassis =
            scene.world().showIndependentSection(util.select().fromTo(2, 2, 0, 2, 3, 2), EnumFacing.DOWN);
        scene.world().moveSection(chassis, util.vector().of(0, -1, 1), 0);
        scene.addKeyframe();
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(1, 2, 0), EnumFacing.EAST, chassis);
        scene.idle(15);
        scene.effects().superGlue(piston.west()
            .north(), EnumFacing.WEST, true);
        scene.overlay().showText(80)
            .pointAt(util.vector().topOf(piston.west()))
            .placeNearTarget()
            .sharedText("movement_anchors");

        scene.idle(90);
        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(-2, 0, 0), 40);
        scene.world().moveSection(chassis, util.vector().of(-2, 0, 0), 40);
    }

    public static void poles(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("piston_pole", "Piston Extension Poles");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> -f);

        Selection kinetics = util.select().fromTo(3, 1, 3, 3, 1, 2);
        BlockPos piston = util.grid().at(3, 1, 2);

        scene.idle(5);
        scene.world().showSection(util.select().fromTo(3, 1, 3, 3, 2, 5), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(piston), EnumFacing.DOWN);
        ElementLink<WorldSectionElement> contraption =
            scene.world().showIndependentSection(util.select().position(3, 1, 1), EnumFacing.DOWN);
        scene.world().moveSection(contraption, util.vector().of(0, 0, 1), 0);
        scene.idle(20);

        BlockPos leverPos = util.grid().at(3, 2, 4);
        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().setKineticSpeed(kinetics, 16);
        scene.idle(10);

        scene.overlay().showOutlineWithText(util.select().position(piston), 50)
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .attachKeyFrame()
            .text("Without attached Poles, a Mechanical Piston cannot move");
        scene.idle(60);

        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().setKineticSpeed(kinetics, 0);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .east()), EnumFacing.DOWN, contraption);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .east(2)), EnumFacing.DOWN, contraption);
        scene.idle(10);

        scene.overlay().showOutline(PonderPalette.RED, new Object(), util.select().fromTo(piston.east(), piston.east(2)),
                                    100);
        scene.overlay().showOutlineWithText(util.select().fromTo(piston.west(), piston.west(2)), 100)
            .text("The Length of pole added at its back determines the Extension Range")
            .attachKeyFrame()
            .placeNearTarget()
            .colored(PonderPalette.GREEN);
        scene.idle(110);

        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .west()), EnumFacing.EAST, contraption);
        scene.idle(10);
        ElementLink<ParrotElement> birb =
            scene.special().createBirb(util.vector().topOf(piston.west()), ParrotPose.FaceCursorPose::new);
        scene.idle(15);

        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().setKineticSpeed(kinetics, 16);
        scene.world().moveSection(contraption, util.vector().of(-2, 0, 0), 40);
        scene.special().moveParrot(birb, util.vector().of(-2, 0, 0), 40);

    }

    public static void movementModes(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_piston_modes", "Movement Modes of the Mechanical Piston");
        scene.configureBasePlate(0, 0, 5);
        Selection rose = util.select().fromTo(0, 2, 2, 0, 1, 2);
        scene.world().showSection(util.select().layer(0)
            .add(rose), EnumFacing.UP);

        Selection kinetics = util.select().fromTo(3, 1, 3, 3, 1, 2);
        BlockPos piston = util.grid().at(3, 1, 2);
        BlockPos leverPos = util.grid().at(3, 2, 4);
        BlockPos shaft = util.grid().at(3, 1, 3);

        scene.idle(5);
        scene.world().showSection(util.select().fromTo(3, 1, 3, 3, 2, 5), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(piston), EnumFacing.DOWN);
        ElementLink<WorldSectionElement> contraption =
            scene.world().showIndependentSection(util.select().position(3, 1, 1), EnumFacing.DOWN);
        scene.world().moveSection(contraption, util.vector().of(0, 0, 1), 0);
        scene.idle(20);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .east()), EnumFacing.DOWN, contraption);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .east(2)), EnumFacing.DOWN, contraption);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .west()), EnumFacing.DOWN, contraption);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(piston.north()
            .west()
            .up()), EnumFacing.DOWN, contraption);
        scene.idle(15);
        scene.effects().superGlue(piston.west(), EnumFacing.UP, true);
        scene.idle(10);

        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(-2, 0, 0), 40);
        scene.idle(40);

        scene.world().destroyBlock(util.grid().at(0, 1, 2));
        scene.world().destroyBlock(util.grid().at(0, 2, 2));
        scene.idle(10);
        scene.overlay().showOutlineWithText(rose, 70)
            .text("Whenever Pistons stop moving, the moved structure reverts to blocks")
            .attachKeyFrame()
            .colored(PonderPalette.RED);
        scene.idle(80);

        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(2, 0, 0), 40);
        scene.world().hideSection(rose, EnumFacing.UP);
        scene.idle(50);

        scene.world().setBlock(util.grid().at(0, 1, 2), Blocks.ROSE_BUSH.block(), false);
        scene.world().setBlock(util.grid().at(0, 2, 2), Blocks.ROSE_BUSH.block()
            .setValue(P.HALF, DoubleBlockHalf.UPPER), false);
        scene.world().showIndependentSection(rose, EnumFacing.DOWN);
        Vec3d filter = util.vector().topOf(piston)
            .add(.125, 0, 0);
        scene.overlay().showFilterSlotInput(filter, EnumFacing.UP, 60);
        scene.overlay().showControls(filter.add(0, .125, 0), Pointing.DOWN, 60).rightClick();
        scene.overlay().showText(70)
            .pointAt(filter.add(-.125, 0, 0))
            .placeNearTarget()
            .attachKeyFrame()
            .sharedText("behaviour_modify_value_panel");
        scene.idle(80);

        scene.effects().indicateRedstone(leverPos);
        scene.world().toggleRedstonePower(util.select().fromTo(leverPos, leverPos.down()));
        scene.world().modifyKineticSpeed(kinetics, f -> -f);
        scene.effects().rotationDirectionIndicator(shaft);
        scene.world().moveSection(contraption, util.vector().of(-2, 0, 0), 40);
        scene.idle(50);
        scene.overlay().showText(120)
            .colored(PonderPalette.GREEN)
            .pointAt(util.vector().blockSurface(util.grid().at(0, 1, 2), EnumFacing.WEST))
            .placeNearTarget()
            .text("It can be configured never to revert to solid blocks, or only at the location it started at");

    }

}
