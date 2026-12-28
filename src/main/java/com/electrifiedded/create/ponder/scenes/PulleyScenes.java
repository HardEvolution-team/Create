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

public class PulleyScenes {

    public static void movement(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("rope_pulley", "Moving Structures using Rope Pulleys");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.95f);
        scene.setSceneOffsetY(-1);

        Selection reversable = util.select().fromTo(2, 3, 4, 2, 4, 2);
        BlockPos leverPos = util.grid().at(1, 2, 4);
        BlockPos pulleyPos = util.grid().at(2, 4, 2);
        Selection redstoneStuff = util.select().fromTo(leverPos, leverPos.east());

        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        ElementLink<WorldSectionElement> plank =
            scene.world().showIndependentSection(util.select().position(2, 1, 2), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(1, 4, 3, 2, 1, 4), EnumFacing.DOWN);
        scene.idle(10);

        scene.world().showSection(util.select().position(pulleyPos), EnumFacing.SOUTH);
        scene.idle(20);

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, 2, 40);

        scene.idle(45);
        scene.overlay().showText(60)
            .pointAt(util.vector().blockSurface(pulleyPos, EnumFacing.WEST))
            .attachKeyFrame()
            .text("Rope Pulleys can move blocks vertically when given Rotational Force")
            .placeNearTarget();
        scene.idle(70);

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, -2, 40);
        scene.world().moveSection(plank, util.vector().of(0, 2, 0), 40);
        scene.idle(60);

        scene.overlay().showText(60)
            .pointAt(util.vector().blockSurface(pulleyPos, EnumFacing.SOUTH))
            .text("EnumFacing and Speed of movement depend on the Rotational Input")
            .placeNearTarget();

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, 2, 40);
        scene.world().moveSection(plank, util.vector().of(0, -2, 0), 40);
        scene.idle(50);

        scene.world().hideIndependentSection(plank, EnumFacing.NORTH);
        scene.idle(15);
        ElementLink<WorldSectionElement> chassis =
            scene.world().showIndependentSection(util.select().fromTo(2, 1, 1, 0, 2, 1), EnumFacing.SOUTH);
        scene.world().moveSection(chassis, util.vector().of(1, 0, 1), 0);
        scene.world().replaceBlocks(util.select().fromTo(0, 2, 1, 2, 1, 1), Blocks.OAK_PLANKS.block(), false);

        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(2, 1, 0), EnumFacing.SOUTH, chassis);
        scene.overlay().showOutline(PonderPalette.GREEN, "glue", util.select().position(3, 1, 1)
            .add(util.select().fromTo(1, 1, 2, 3, 1, 2))
            .add(util.select().position(1, 2, 2)), 40);
        scene.overlay().showControls(util.vector().centerOf(util.grid().at(2, 2, 0)), Pointing.RIGHT, 40)
            .withItem(AllItems.SUPER_GLUE.stack());
        scene.idle(15);
        scene.effects().superGlue(util.grid().at(3, 1, 1), EnumFacing.SOUTH, true);
        scene.overlay().showText(80)
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 2), EnumFacing.NORTH))
            .placeNearTarget()
            .attachKeyFrame()
            .sharedText("movement_anchors");
        scene.idle(90);

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, -2, 40);
        scene.world().moveSection(chassis, util.vector().of(0, 2, 0), 40);
        scene.idle(50);

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, 2, 40);
        scene.world().moveSection(chassis, util.vector().of(0, -2, 0), 40);
        scene.idle(50);
    }

    public static void movementModes(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("rope_pulley_modes", "Movement Modes of the Rope Pulley");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.95f);
        scene.setSceneOffsetY(-1);

        Selection reversable = util.select().fromTo(2, 3, 4, 2, 4, 2);
        BlockPos leverPos = util.grid().at(1, 2, 4);
        BlockPos pulleyPos = util.grid().at(2, 4, 2);
        Selection redstoneStuff = util.select().fromTo(leverPos, leverPos.east());
        BlockPos flowerPos = util.grid().at(2, 1, 2);

        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.world().showSection(util.select().position(flowerPos), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(1, 4, 3, 2, 1, 4), EnumFacing.DOWN);
        scene.idle(10);

        scene.world().showSection(util.select().position(pulleyPos), EnumFacing.SOUTH);
        ElementLink<WorldSectionElement> glass =
            scene.world().showIndependentSection(util.select().position(pulleyPos.down()), EnumFacing.UP);
        scene.idle(20);

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, 2, 40);
        scene.world().moveSection(glass, util.vector().of(0, -2, 0), 40);
        scene.idle(40);

        scene.world().destroyBlock(flowerPos);
        scene.idle(10);
        scene.overlay().showOutlineWithText(util.select().position(flowerPos), 70)
            .text("Whenever Pulleys stop moving, the moved structure reverts to blocks")
            .attachKeyFrame()
            .placeNearTarget()
            .colored(PonderPalette.RED);
        scene.idle(80);

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, -2, 40);
        scene.world().moveSection(glass, util.vector().of(0, 2, 0), 40);
        scene.world().hideSection(util.select().position(flowerPos), EnumFacing.DOWN);
        scene.idle(40);

        scene.world().setBlock(flowerPos, Blocks.BLUE_ORCHID.block(), false);
        scene.world().showSection(util.select().position(flowerPos), EnumFacing.DOWN);
        scene.overlay().showCenteredScrollInput(pulleyPos, EnumFacing.UP, 60);
        scene.overlay().showControls(util.vector().topOf(pulleyPos), Pointing.DOWN, 60).rightClick();
        scene.overlay().showText(70)
            .pointAt(util.vector().topOf(pulleyPos))
            .placeNearTarget()
            .attachKeyFrame()
            .sharedText("behaviour_modify_value_panel");
        scene.idle(80);

        scene.world().toggleRedstonePower(redstoneStuff);
        scene.effects().indicateRedstone(leverPos);
        scene.world().modifyKineticSpeed(reversable, f -> -f);
        scene.effects().rotationDirectionIndicator(pulleyPos.south());
        scene.world().movePulley(pulleyPos, 2, 40);
        scene.world().moveSection(glass, util.vector().of(0, -2, 0), 40);
        scene.idle(50);
        scene.overlay().showText(120)
            .colored(PonderPalette.GREEN)
            .pointAt(util.vector().blockSurface(flowerPos, EnumFacing.WEST))
            .placeNearTarget()
            .text("It can be configured never to revert to solid blocks, or only at the location it started at");
        scene.idle(90);
    }

    public static void attachment(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("rope_pulley_attachment", "Moving Pulleys as part of a Contraption");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.95f);
        scene.setSceneOffsetY(-1);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);

        Selection kinetics = util.select().fromTo(4, 3, 2, 4, 1, 5);
        Selection largeCog = util.select().position(3, 0, 5);

        scene.world().showSection(kinetics, EnumFacing.DOWN);
        ElementLink<WorldSectionElement> poles =
            scene.world().showIndependentSection(util.select().fromTo(4, 4, 2, 6, 4, 2), EnumFacing.DOWN);
        scene.world().moveSection(poles, util.vector().of(0, -1, 0), 0);
        scene.idle(10);

        BlockPos pulleyPos = util.grid().at(3, 3, 2);
        ElementLink<WorldSectionElement> pulley =
            scene.world().showIndependentSection(util.select().position(pulleyPos), EnumFacing.EAST);
        scene.idle(10);
        scene.world().showSectionAndMerge(util.select().fromTo(3, 1, 1, 3, 1, 2)
            .add(util.select().position(3, 2, 1)), EnumFacing.SOUTH, pulley);

        scene.idle(10);
        scene.overlay().showText(50)
            .pointAt(util.vector().blockSurface(pulleyPos, EnumFacing.WEST))
            .placeNearTarget()
            .attachKeyFrame()
            .text("Whenever Pulleys are themselves being moved by a Contraption...");
        scene.idle(60);

        scene.world().setKineticSpeed(largeCog, -16);
        scene.world().setKineticSpeed(kinetics, 32);
        scene.effects().rotationDirectionIndicator(util.grid().at(4, 1, 5));
        scene.world().moveSection(poles, util.vector().of(-2, 0, 0), 40);
        scene.world().moveSection(pulley, util.vector().of(-2, 0, 0), 40);
        scene.idle(40);

        scene.overlay().showOutlineWithText(util.select().fromTo(1, 1, 1, 1, 1, 2), 50)
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .attachKeyFrame()
            .text("...its attached structure will be dragged with it");
        scene.idle(60);
        scene.overlay().showText(80)
            .colored(PonderPalette.RED)
            .pointAt(util.vector().topOf(pulleyPos.west(2)))
            .placeNearTarget()
            .text("Mind that pulleys are only movable while stopped");
        scene.idle(50);
    }

    public static void multiRope(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("rope_pulley_multi_rope", "Synchronised Pulley Movement");
        scene.configureBasePlate(0, 0, 5);
        scene.setSceneOffsetY(-1);
        scene.scaleSceneView(.95f);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);

        Selection contraption = util.select().fromTo(3, 1, 1, 1, 1, 3);
        BlockPos crankPos = util.grid().at(3, 4, 0);
        BlockPos pulley1 = util.grid().at(3, 4, 1);
        BlockPos pulley2 = util.grid().at(3, 4, 3);
        BlockPos pulley3 = util.grid().at(1, 4, 3);
        Selection kinetics = util.select().fromTo(3, 4, 0, 3, 4, 1);

        ElementLink<WorldSectionElement> planksLink = scene.world().showIndependentSection(contraption, EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(pulley1), EnumFacing.DOWN);
        scene.idle(4);
        scene.world().showSection(util.select().position(pulley2), EnumFacing.DOWN);
        scene.idle(4);
        scene.world().showSection(util.select().position(pulley3), EnumFacing.DOWN);
        scene.idle(4);
        scene.world().showSection(util.select().position(crankPos), EnumFacing.SOUTH);
        scene.idle(15);

        scene.world().setKineticSpeed(kinetics, 32);
        scene.world().movePulley(pulley1, 2, 20);
        scene.idle(20);

        scene.world().setKineticSpeed(kinetics, 0);
        scene.overlay().showText(60)
            .pointAt(util.vector().topOf(util.grid().at(3, 1, 1)))
            .placeNearTarget()
            .text("Whenever a pulley assembles a contraption...");
        scene.idle(70);

        scene.world().movePulley(pulley2, 2, 0);
        scene.world().movePulley(pulley3, 2, 0);
        scene.idle(1);
        scene.world().setKineticSpeed(kinetics, -32);
        scene.world().movePulley(pulley1, -2, 20);
        scene.world().movePulley(pulley2, -2, 20);
        scene.world().movePulley(pulley3, -2, 20);
        scene.world().moveSection(planksLink, util.vector().of(0, 2, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);

        scene.overlay().showText(80)
            .pointAt(util.vector().blockSurface(util.grid().at(1, 4, 3), EnumFacing.WEST))
            .placeNearTarget()
            .text("...other pulleys on the same layer will connect to the structure");
        scene.idle(60);

        scene.world().setKineticSpeed(kinetics, 32);
        scene.world().movePulley(pulley1, 2, 20);
        scene.world().movePulley(pulley2, 2, 20);
        scene.world().movePulley(pulley3, 2, 20);
        scene.world().moveSection(planksLink, util.vector().of(0, -2, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);

        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 32);
        scene.world().movePulley(pulley1, -2, 20);
        scene.world().movePulley(pulley2, -2, 20);
        scene.world().movePulley(pulley3, -2, 20);
        scene.world().moveSection(planksLink, util.vector().of(0, 2, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);

        scene.overlay().showText(80)
            .pointAt(util.vector().blockSurface(util.grid().at(1, 4, 3), EnumFacing.WEST))
            .placeNearTarget()
            .text("They do not require to be powered, the effect is purely cosmetic");
        scene.idle(60);

        scene.world().setKineticSpeed(kinetics, 32);
        scene.world().movePulley(pulley1, 2, 20);
        scene.world().movePulley(pulley2, 2, 20);
        scene.world().movePulley(pulley3, 2, 20);
        scene.world().moveSection(planksLink, util.vector().of(0, -2, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);
    }

}
