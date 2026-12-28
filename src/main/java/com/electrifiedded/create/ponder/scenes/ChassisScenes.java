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

public class ChassisScenes {

    public static void linearGroup(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("linear_chassis_group", "Moving Linear Chassis in groups");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), EnumFacing.DOWN);
        scene.idle(10);

        BlockPos centralChassis = util.grid().at(2, 2, 2);
        ElementLink<WorldSectionElement> chassis =
            scene.world().showIndependentSection(util.select().position(centralChassis), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSectionAndMerge(util.select().position(centralChassis.west()), EnumFacing.EAST, chassis);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(centralChassis.east()), EnumFacing.WEST, chassis);
        scene.idle(4);
        scene.world().showSectionAndMerge(util.select().position(centralChassis.east()
            .north()), EnumFacing.SOUTH, chassis);
        scene.idle(3);
        scene.world().showSectionAndMerge(util.select().position(centralChassis.up()), EnumFacing.DOWN, chassis);
        scene.idle(2);
        scene.world().showSectionAndMerge(util.select().position(centralChassis.up()
            .east()), EnumFacing.DOWN, chassis);
        scene.idle(10);

        scene.overlay().showText(80)
            .attachKeyFrame()
            .placeNearTarget()
            .text("Linear Chassis connect to identical Chassis blocks next to them")
            .pointAt(util.vector().topOf(util.grid().at(2, 3, 2)));
        scene.idle(90);

        BlockPos bearingPos = util.grid().at(2, 1, 2);
        scene.world().moveSection(chassis, util.vector().of(0, -1 / 1024f, 0), 0);
        scene.world().configureCenterOfRotation(chassis, util.vector().centerOf(bearingPos));
        scene.world().rotateBearing(bearingPos, 360, 80);
        scene.world().rotateSection(chassis, 0, 360, 0, 80);

        scene.idle(20);
        scene.overlay().showText(80)
            .placeNearTarget()
            .text("When one is moved by a Contraption, the others are dragged with it")
            .pointAt(util.vector().topOf(util.grid().at(2, 3, 2)));
        scene.idle(90);

        Selection wrong1 = util.select().position(2, 4, 2);
        Selection wrong2 = util.select().position(0, 2, 2);

        scene.addKeyframe();
        scene.world().showSection(wrong2, EnumFacing.EAST);
        scene.idle(10);
        scene.world().showSection(wrong1, EnumFacing.DOWN);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.RED, wrong2, wrong2, 80);
        scene.overlay().showOutlineWithText(wrong1, 80)
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .text("Chassis of a different type or facing another direction will not attach");
        scene.idle(40);

        scene.world().rotateBearing(bearingPos, 360, 80);
        scene.world().rotateSection(chassis, 0, 360, 0, 80);
        scene.idle(50);
    }

    public static void linearAttachement(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("linear_chassis_attachment", "Attaching blocks using Linear Chassis");
        scene.configureBasePlate(0, 0, 5);
        scene.setSceneOffsetY(-1);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);

        BlockPos chassisPos = util.grid().at(2, 2, 2);
        Selection chassis = util.select().position(chassisPos);

        scene.world().showSection(util.select().layer(1), EnumFacing.DOWN);
        scene.world().showSection(chassis, EnumFacing.DOWN);
        scene.idle(10);

        scene.overlay().showControls(util.vector().blockSurface(chassisPos, EnumFacing.WEST), Pointing.LEFT, 30).rightClick()
            .withItem(Refs.stack(Items.SLIME_BALL));
        scene.idle(7);
        scene.world().modifyBlock(chassisPos, s -> s.setValue(P.STICKY_BOTTOM, true), false);
        scene.effects().superGlue(chassisPos, EnumFacing.WEST, false);
        scene.idle(30);

        scene.overlay().showText(60)
            .text("The open faces of a Linear Chassis can be made Sticky")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(chassisPos, EnumFacing.WEST));
        scene.idle(70);

        scene.overlay().showControls(util.vector().blockSurface(chassisPos, EnumFacing.WEST), Pointing.LEFT, 15).rightClick()
            .withItem(Refs.stack(Items.SLIME_BALL));
        scene.idle(7);
        scene.world().modifyBlock(chassisPos, s -> s.setValue(P.STICKY_TOP, true), false);
        scene.effects().superGlue(chassisPos, EnumFacing.EAST, false);
        scene.idle(15);

        scene.overlay().showText(60)
            .text("Click again to make the opposite side sticky")
            .placeNearTarget()
            .pointAt(util.vector().topOf(chassisPos));
        scene.idle(10);
        scene.rotateCameraY(60);
        scene.idle(35);
        scene.rotateCameraY(-60);
        scene.idle(25);

        scene.overlay().showControls(util.vector().blockSurface(chassisPos, EnumFacing.WEST), Pointing.LEFT, 30).rightClick()
                .whileSneaking();
        scene.idle(7);
        scene.world().modifyBlock(chassisPos, s -> s.setValue(P.STICKY_BOTTOM, false), false);
        scene.effects().superGlue(chassisPos, EnumFacing.WEST, false);
        scene.idle(30);

        scene.overlay().showText(60)
            .text("Sneak and Right-Click with an empty hand to remove the slime")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(chassisPos, EnumFacing.WEST));
        scene.idle(70);

        scene.world().hideSection(chassis, EnumFacing.UP);

        scene.idle(20);
        ElementLink<WorldSectionElement> glassSection =
            scene.world().showIndependentSection(util.select().position(chassisPos.up()), EnumFacing.DOWN);
        scene.world().moveSection(glassSection, util.vector().of(0, -1, 0), 0);
        scene.idle(25);
        scene.addKeyframe();
        scene.world().showSectionAndMerge(util.select().fromTo(2, 4, 2, 2, 5, 2), EnumFacing.DOWN, glassSection);
        ElementLink<WorldSectionElement> topGlassSection =
            scene.world().showIndependentSection(util.select().position(2, 6, 2), EnumFacing.DOWN);
        scene.world().moveSection(topGlassSection, util.vector().of(0, -1, 0), 0);
        scene.idle(30);

        Selection column1 = util.select().fromTo(2, 3, 2, 2, 3, 2);
        Selection column2 = util.select().fromTo(2, 3, 2, 2, 4, 2);
        Selection column3 = util.select().fromTo(2, 3, 2, 2, 5, 2);

        scene.overlay().showOutlineWithText(column3, 80)
            .colored(PonderPalette.GREEN)
            .text("Stickied faces of the Linear Chassis will attach a line of blocks in front of it")
            .placeNearTarget();
        scene.idle(90);

        BlockPos bearingPos = util.grid().at(2, 1, 2);
        scene.world().configureCenterOfRotation(glassSection, util.vector().centerOf(bearingPos));
        scene.world().rotateBearing(bearingPos, 180, 40);
        scene.world().rotateSection(glassSection, 0, 180, 0, 40);
        scene.world().rotateSection(topGlassSection, 0, 180, 0, 40);
        scene.idle(50);

        Vec3d blockSurface = util.vector().blockSurface(chassisPos, EnumFacing.NORTH);
        scene.overlay().showCenteredScrollInput(chassisPos, EnumFacing.NORTH, 50);
        scene.overlay().showControls(blockSurface, Pointing.UP, 50).rightClick()
            .withItem(AllItems.WRENCH.stack());

        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column3, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column2, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column1, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column2, 15);
        scene.idle(10);

        scene.overlay().showText(60)
            .pointAt(blockSurface)
            .text("Using a Wrench, a precise Range can be specified for this chassis")
            .placeNearTarget();
        scene.idle(70);

        scene.world().rotateBearing(bearingPos, 180, 40);
        scene.world().rotateSection(glassSection, 0, 180, 0, 40);
        scene.idle(50);

        scene.world().rotateSection(topGlassSection, 0, 180, 0, 0);
        scene.world().showSectionAndMerge(util.select().position(1, 3, 2), EnumFacing.UP, glassSection);
        scene.world().showSectionAndMerge(util.select().position(3, 3, 2), EnumFacing.UP, glassSection);
        scene.world().showSectionAndMerge(util.select().fromTo(1, 4, 2, 1, 6, 2), EnumFacing.DOWN, glassSection);
        scene.world().showSectionAndMerge(util.select().fromTo(3, 4, 2, 3, 6, 2), EnumFacing.DOWN, glassSection);
        scene.addKeyframe();
        scene.idle(20);

        scene.overlay().showCenteredScrollInput(chassisPos, EnumFacing.NORTH, 50);
        scene.overlay().showControls(blockSurface, Pointing.UP, 50).whileCTRL()
            .rightClick()
            .withItem(AllItems.WRENCH.stack());

        column1 = util.select().fromTo(1, 3, 2, 3, 3, 2);
        column2 = util.select().fromTo(1, 3, 2, 3, 4, 2);
        column3 = util.select().fromTo(1, 3, 2, 3, 5, 2);

        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column2, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column1, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column2, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, column3, 15);
        scene.idle(10);

        scene.overlay().showText(80)
            .pointAt(blockSurface)
            .text("Holding CTRL adjusts the range of all connected Chassis Blocks")
            .placeNearTarget();
        scene.idle(90);

        scene.world().rotateBearing(bearingPos, 180, 40);
        scene.world().rotateSection(glassSection, 0, 180, 0, 40);
        scene.world().rotateSection(topGlassSection, 0, 180, 0, 40);
        scene.idle(50);

        Vec3d glueSurface = util.vector().blockSurface(chassisPos.west(), EnumFacing.NORTH);
        scene.overlay().showText(80)
            .attachKeyFrame()
            .pointAt(glueSurface)
            .text("Attaching blocks to any other side requires the use of Super Glue")
            .placeNearTarget();
        scene.idle(90);
        scene.overlay().showControls(glueSurface, Pointing.DOWN, 30).rightClick()
            .withItem(AllItems.SUPER_GLUE.stack());
        scene.idle(7);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, glueSurface,
                                                new AxisAlignedBB(util.grid().at(1, 2, 2)).expand(0, 0, -1), 40);
        scene.idle(20);
        ElementLink<WorldSectionElement> gluedPlank =
            scene.world().showIndependentSection(util.select().position(3, 3, 1), EnumFacing.SOUTH);
        scene.world().moveSection(gluedPlank, util.vector().of(-2, -1, 0), 0);
        scene.idle(15);
        scene.effects().superGlue(chassisPos.west(), EnumFacing.NORTH, true);
        scene.idle(20);

        scene.world().hideIndependentSection(glassSection, EnumFacing.UP);
        scene.world().hideIndependentSection(gluedPlank, EnumFacing.UP);
        scene.world().hideIndependentSection(topGlassSection, EnumFacing.UP);
        scene.idle(15);

        scene.addKeyframe();
        ElementLink<WorldSectionElement> chain =
            scene.world().showIndependentSection(util.select().position(2, 7, 2), EnumFacing.DOWN);
        scene.world().configureCenterOfRotation(chain, util.vector().centerOf(bearingPos));
        scene.world().moveSection(chain, util.vector().of(0, -5, 0), 0);
        scene.idle(10);
        scene.world().showSectionAndMerge(util.select().fromTo(2, 8, 2, 3, 9, 2), EnumFacing.DOWN, chain);
        scene.idle(10);
        scene.world().showSectionAndMerge(util.select().fromTo(3, 9, 1, 3, 9, 0), EnumFacing.SOUTH, chain);
        scene.idle(10);
        scene.world().showSectionAndMerge(util.select().fromTo(2, 9, 0, 1, 9, 0), EnumFacing.EAST, chain);
        scene.idle(20);

        scene.overlay().showText(80)
            .pointAt(util.vector().topOf(chassisPos.up(2)))
            .text("Using these mechanics, structures of any shape can move as a Contraption")
            .placeNearTarget();
        scene.idle(30);

        scene.world().rotateBearing(bearingPos, 720, 160);
        scene.world().rotateSection(chain, 0, 720, 0, 160);
    }

    public static void radial(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("radial_chassis", "Attaching blocks using Radial Chassis");
        scene.configureBasePlate(0, 0, 5);
        scene.setSceneOffsetY(-1);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);

        util.select().position(2, 4, 2);

        BlockPos chassisPos = util.grid().at(2, 2, 2);
        Selection chassis = util.select().position(chassisPos);

        scene.world().showSection(util.select().layer(1), EnumFacing.DOWN);
        scene.idle(10);
        ElementLink<WorldSectionElement> contraption = scene.world().showIndependentSection(chassis, EnumFacing.DOWN);
        scene.idle(5);
        ElementLink<WorldSectionElement> top =
            scene.world().showIndependentSection(util.select().position(chassisPos.up()), EnumFacing.DOWN);
        scene.idle(10);

        scene.overlay().showText(50)
            .attachKeyFrame()
            .placeNearTarget()
            .text("Radial Chassis connect to identical Chassis blocks in a row")
            .pointAt(util.vector().topOf(chassisPos.up()));
        scene.idle(60);

        BlockPos bearingPos = util.grid().at(2, 1, 2);
        scene.world().moveSection(contraption, util.vector().of(0, -1 / 1024f, 0), 0);
        scene.world().configureCenterOfRotation(contraption, util.vector().centerOf(bearingPos));
        scene.world().rotateBearing(bearingPos, 360, 80);
        scene.world().rotateSection(contraption, 0, 360, 0, 80);
        scene.world().rotateSection(top, 0, 360, 0, 80);

        scene.idle(20);
        scene.overlay().showText(70)
            .placeNearTarget()
            .text("When one is moved by a Contraption, the others are dragged with it")
            .pointAt(util.vector().topOf(util.grid().at(2, 3, 2)));
        scene.idle(80);

        scene.world().hideIndependentSection(top, EnumFacing.UP);
        scene.idle(15);

        scene.addKeyframe();
        scene.overlay().showControls(util.vector().blockSurface(chassisPos, EnumFacing.WEST), Pointing.LEFT, 30).rightClick()
            .withItem(Refs.stack(Items.SLIME_BALL));
        scene.idle(7);
        scene.world().modifyBlock(chassisPos, s -> s.setValue(P.STICKY_WEST, true), false);
        scene.effects().superGlue(chassisPos, EnumFacing.WEST, false);
        scene.idle(30);

        scene.overlay().showText(60)
            .text("The side faces of a Radial Chassis can be made Sticky")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(chassisPos, EnumFacing.WEST));
        scene.idle(70);

        scene.overlay().showControls(util.vector().blockSurface(chassisPos, EnumFacing.WEST), Pointing.LEFT, 15).rightClick()
            .withItem(Refs.stack(Items.SLIME_BALL));
        scene.idle(7);
        scene.world().modifyBlock(chassisPos, s -> s.setValue(P.STICKY_EAST, true)
            .setValue(P.STICKY_NORTH, true)
            .setValue(P.STICKY_SOUTH, true), false);
        scene.effects().superGlue(chassisPos, EnumFacing.EAST, false);
        scene.effects().superGlue(chassisPos, EnumFacing.SOUTH, false);
        scene.effects().superGlue(chassisPos, EnumFacing.NORTH, false);
        scene.idle(15);

        scene.overlay().showText(60)
            .text("Click again to make all other sides sticky")
            .placeNearTarget()
            .pointAt(util.vector().topOf(chassisPos));
        scene.idle(10);
        scene.rotateCameraY(60);
        scene.idle(35);
        scene.rotateCameraY(-60);
        scene.idle(25);

        scene.overlay().showControls(util.vector().blockSurface(chassisPos, EnumFacing.WEST), Pointing.LEFT, 30).rightClick()
                .whileSneaking();
        scene.idle(7);
        scene.world().modifyBlock(chassisPos, s -> s.setValue(P.STICKY_WEST, false), false);
        scene.effects().superGlue(chassisPos, EnumFacing.WEST, false);
        scene.idle(30);

        scene.overlay().showText(60)
            .text("Sneak and Right-Click with an empty hand to remove the slime")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(chassisPos, EnumFacing.WEST));
        scene.idle(70);

        Selection s = util.select().position(chassisPos.north());
        Selection growing = s.copy();
        Selection r1 = util.select().fromTo(1, 2, 1, 3, 2, 3)
            .substract(chassis);
        Selection r2 = r1.copy()
            .add(util.select().fromTo(0, 2, 1, 0, 2, 3))
            .add(util.select().fromTo(1, 2, 0, 3, 2, 0))
            .add(util.select().fromTo(1, 2, 4, 3, 2, 4))
            .add(util.select().fromTo(4, 2, 1, 4, 2, 3));
        Selection r3 = util.select().layer(2)
            .add(util.select().fromTo(-1, 2, 1, 5, 2, 3))
            .add(util.select().fromTo(1, 2, -1, 3, 2, 5))
            .substract(chassis);

        scene.addKeyframe();
        scene.world().showSectionAndMerge(r1, EnumFacing.DOWN, contraption);
        ElementLink<WorldSectionElement> outer = scene.world().showIndependentSection(util.select().layer(2)
            .substract(chassis)
            .substract(r1), EnumFacing.DOWN);
        scene.world().showSection(util.select().fromTo(0, 3, 3, 1, 3, 4), EnumFacing.DOWN);
        scene.idle(10);
        Vec3d blockSurface = util.vector().blockSurface(chassisPos, EnumFacing.NORTH);
        AxisAlignedBB bb = new AxisAlignedBB(blockSurface, blockSurface).grow(.501, .501, 0);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, bb, bb, 60);
        scene.overlay().showOutline(PonderPalette.WHITE, s, s, 80);
        scene.overlay().showText(40)
            .text("Whenever a Block is next to a sticky face...")
            .placeNearTarget()
            .pointAt(blockSurface.add(0, .5, 0));
        scene.idle(60);

        MutableObject<Selection> obj = new MutableObject<>(growing);
        r2.forEach(pos -> {
            scene.idle(1);
            Selection add = obj.getValue()
                .copy()
                .add(util.select().position(pos));
            scene.overlay().showOutline(PonderPalette.WHITE, s, add, 3);
            obj.setValue(add);
        });

        scene.overlay().showOutlineWithText(obj.getValue(), 60)
            .colored(PonderPalette.GREEN)
            .text("...it will attach all reachable blocks within a radius on that layer");
        scene.idle(70);

        scene.world().configureCenterOfRotation(outer, util.vector().centerOf(bearingPos));
        scene.world().rotateBearing(bearingPos, 360, 80);
        scene.world().rotateSection(contraption, 0, 360, 0, 80);
        scene.world().rotateSection(outer, 0, 360, 0, 80);
        scene.idle(90);

        scene.addKeyframe();
        blockSurface = util.vector().topOf(chassisPos);
        scene.overlay().showCenteredScrollInput(chassisPos, EnumFacing.UP, 50);
        scene.overlay().showControls(blockSurface, Pointing.DOWN, 50).rightClick()
            .withItem(AllItems.WRENCH.stack());

        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, r2, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, r3, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, r2, 20);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.WHITE, chassis, r1, 15);
        scene.idle(10);

        scene.overlay().showText(60)
            .pointAt(blockSurface)
            .text("Using a Wrench, a precise Radius can be specified for this chassis")
            .placeNearTarget();
        scene.idle(70);

        scene.world().rotateBearing(bearingPos, 360, 80);
        scene.world().rotateSection(contraption, 0, 360, 0, 80);
        scene.idle(90);

        scene.world().destroyBlock(util.grid().at(1, 2, 0));
        scene.idle(1);
        scene.world().destroyBlock(util.grid().at(1, 2, 1));
        scene.idle(1);
        scene.world().destroyBlock(util.grid().at(1, 2, 3));
        scene.idle(1);
        scene.world().destroyBlock(util.grid().at(1, 2, 4));
        scene.idle(10);

        Selection ignored = util.select().fromTo(0, 2, 1, 0, 2, 3)
            .add(util.select().position(1, 2, 2));
        scene.overlay().showOutline(PonderPalette.GREEN, r2, r2.copy()
            .substract(util.select().fromTo(0, 2, 0, 1, 2, 4)), 80);
        scene.markAsFinished();
        scene.overlay().showOutlineWithText(ignored, 80)
            .colored(PonderPalette.RED)
            .text("Blocks not reachable by any sticky face will not attach");
    }

    public static void superGlue(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("super_glue", "Attaching blocks using Super Glue");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.setSceneOffsetY(-1);
        scene.idle(15);

        Selection slab = util.select().fromTo(0, 2, 2, 1, 2, 2);
        Selection pulley = util.select().fromTo(2, 2, 2, 2, 4, 2);
        BlockPos pulleyPos = util.grid().at(2, 4, 2);
        Selection kinetics = util.select().fromTo(1, 4, 2, 2, 4, 2);
        BlockPos crankPos = util.grid().at(1, 4, 2);
        Selection torch = util.select().position(1, 2, 3);
        Selection harvester = util.select().position(3, 2, 3);
        Selection lever = util.select().position(1, 1, 1);

        scene.world().setBlocks(util.select().fromTo(2, 2, 2, 2, 3, 2), Blocks.AIR.block(), false);

        scene.world().showSection(util.select().fromTo(1, 1, 2, 2, 1, 2), EnumFacing.DOWN);
        scene.world().showSection(util.select().fromTo(2, 2, 3, 2, 1, 3), EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(4, 1, 2, 3, 1, 2), EnumFacing.WEST);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("Super Glue groups blocks together into moving contraptions")
            .placeNearTarget()
            .attachKeyFrame()
            .pointAt(util.vector().topOf(util.grid().at(2, 1, 2)));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(2, 2, 3), Pointing.DOWN, 40).withItem(AllItems.SUPER_GLUE.stack())
                .rightClick();
        scene.idle(6);
        scene.effects().indicateSuccess(util.grid().at(2, 2, 3));

        scene.idle(45);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.DOWN), Pointing.UP, 40)
                .withItem(AllItems.SUPER_GLUE.stack())
                .rightClick();
        scene.idle(6);

        AxisAlignedBB bb = new AxisAlignedBB(util.grid().at(2, 2, 3));
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, lever, bb, 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, lever, bb.expand(-1, -1, -1), 285);
        scene.idle(25);

        scene.overlay().showText(70)
            .text("Clicking two endpoints creates a new 'glued' area")
            .placeNearTarget()
            .colored(PonderPalette.GREEN)
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.WEST));
        scene.idle(80);

        bb = new AxisAlignedBB(util.grid().at(3, 1, 3));
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, crankPos, bb, 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, crankPos, bb.expand(0, 0, -2), 66);
        scene.idle(20);

        scene.overlay().showText(70)
            .text("To remove a box, punch it with the glue item in hand")
            .placeNearTarget()
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(3, 1, 1), EnumFacing.WEST));
        scene.idle(40);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(3, 1, 1), EnumFacing.UP), Pointing.DOWN, 40)
                .withItem(AllItems.SUPER_GLUE.stack())
                .leftClick();
        scene.idle(50);

        Selection toMove = util.select().fromTo(1, 1, 2, 2, 1, 2)
            .add(util.select().fromTo(2, 2, 3, 2, 1, 3));
        scene.overlay().showOutlineWithText(toMove, 70)
            .text("Adjacent blocks sharing an area will pull each other along")
            .placeNearTarget()
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.WEST));
        scene.idle(50);

        scene.world().showSection(pulley, EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(crankPos), EnumFacing.EAST);
        scene.idle(20);

        scene.world().movePulley(pulleyPos, -1, 20);
        scene.world().setKineticSpeed(kinetics, -24);
        ElementLink<WorldSectionElement> contraption = scene.world().makeSectionIndependent(toMove);
        scene.world().moveSection(contraption, util.vector().of(0, 1, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);
        scene.idle(10);

        scene.world().movePulley(pulleyPos, 1, 20);
        scene.world().setKineticSpeed(kinetics, 24);
        scene.world().moveSection(contraption, util.vector().of(0, -1, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);
        scene.idle(10);

        bb = new AxisAlignedBB(util.grid().at(2, 2, 3));
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "0", bb.expand(-1, -1, -1), 70);
        scene.idle(15);
        scene.world().showSection(slab, EnumFacing.DOWN);
        bb = new AxisAlignedBB(util.grid().at(2, 1, 2));
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "1", bb, 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "1", bb.expand(2, 0, 0), 55);
        scene.idle(15);
        bb = new AxisAlignedBB(util.grid().at(1, 2, 2));
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "2", bb, 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "2", bb.expand(-1, 0, 0), 40);

        scene.overlay().showText(70)
            .text("Overlapping glue volumes will move together")
            .placeNearTarget()
            .colored(PonderPalette.GREEN)
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(0, 2, 2), EnumFacing.WEST));
        scene.idle(40);

        ElementLink<WorldSectionElement> cogs = scene.world().makeSectionIndependent(
                util.select().fromTo(4, 1, 2, 3, 1, 2)
            .add(util.select().fromTo(1, 2, 2, 0, 2, 2)));

        scene.world().movePulley(pulleyPos, -1, 20);
        scene.world().setKineticSpeed(kinetics, -24);
        scene.world().moveSection(contraption, util.vector().of(0, 1, 0), 20);
        scene.world().moveSection(cogs, util.vector().of(0, 1, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);
        scene.idle(10);

        scene.overlay().showOutline(PonderPalette.GREEN, cogs, util.select().fromTo(4, 2, 2, 1, 2, 2)
            .add(util.select().fromTo(2, 3, 3, 2, 2, 3))
            .add(util.select().fromTo(1, 3, 2, 0, 3, 2)), 70);
        ElementLink<WorldSectionElement> brittles = scene.world().showIndependentSection(lever, EnumFacing.SOUTH);
        scene.world().moveSection(brittles, util.vector().of(0, 1, 0), 0);
        scene.idle(5);
        scene.world().showSectionAndMerge(harvester, EnumFacing.WEST, brittles);
        scene.idle(5);
        scene.world().showSectionAndMerge(torch, EnumFacing.EAST, brittles);
        scene.idle(25);

        scene.overlay().showText(80)
            .text("Blocks hanging on others usually do not require glue")
            .placeNearTarget()
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 2), EnumFacing.NORTH));
        scene.idle(80);

        scene.world().movePulley(pulleyPos, 1, 20);
        scene.world().setKineticSpeed(kinetics, 24);
        scene.world().moveSection(cogs, util.vector().of(0, -1, 0), 20);
        scene.world().moveSection(brittles, util.vector().of(0, -1, 0), 20);
        scene.world().moveSection(contraption, util.vector().of(0, -1, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetics, 0);
        scene.idle(10);

    }

}
