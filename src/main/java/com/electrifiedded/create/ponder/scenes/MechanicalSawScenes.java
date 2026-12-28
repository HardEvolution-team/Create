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

public class MechanicalSawScenes {

    public static void processing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_saw_processing", "Processing Items on the Mechanical Saw");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);

        BlockPos shaftPos = util.grid().at(2, 1, 3);
        scene.world().setBlock(shaftPos, AllBlocks.SHAFT.block()
            .setValue(P.AXIS, EnumFacing.Axis.Z), false);

        BlockPos sawPos = util.grid().at(2, 1, 2);
        Selection sawSelect = util.select().position(sawPos);
        scene.world().modifyBlockEntityNBT(sawSelect, BE.Saw, nbt -> nbt.setInteger("RecipeIndex", 0));

        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 1, 3, 2, 1, 5), EnumFacing.DOWN);
        scene.idle(10);
        scene.effects().rotationDirectionIndicator(shaftPos);
        scene.world().showSection(sawSelect, EnumFacing.DOWN);
        scene.idle(10);
        scene.overlay().showText(50)
            .attachKeyFrame()
            .text("Upward facing Mechanical Saws can process a variety of items")
            .pointAt(util.vector().blockSurface(sawPos, EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(45);

        ItemStack log = Refs.stack(Items.OAK_LOG);
        ItemStack strippedLog = Refs.stack(Items.STRIPPED_OAK_LOG);
        ItemStack planks = Refs.stack(Items.OAK_PLANKS);

        Vec3d itemSpawn = util.vector().centerOf(sawPos.up()
            .west());
        ElementLink<EntityElement> logItem = scene.world().createItemEntity(itemSpawn, util.vector().of(0, 0, 0), log);
        scene.idle(12);

        scene.overlay().showControls(itemSpawn, Pointing.DOWN, 20).withItem(log);
        scene.idle(10);

        scene.world().modifyEntity(logItem, e -> Refs.push(e, util.vector().of(0.05, 0.2, 0)));
        scene.idle(12);

        scene.world().modifyEntity(logItem, Entity::setDead);
        scene.world().createItemOnBeltLike(sawPos, EnumFacing.WEST, log);
        scene.idle(50);

        logItem = scene.world().createItemEntity(util.vector().topOf(sawPos)
            .add(0.5, -.1, 0), util.vector().of(0.05, 0.18, 0), strippedLog);
        scene.idle(12);
        scene.overlay().showControls(itemSpawn.add(2, 0, 0), Pointing.DOWN, 20).withItem(strippedLog);
        scene.idle(30);

        scene.overlay().showText(60)
            .attachKeyFrame()
            .text("The processed item always moves against the rotational input to the saw")
            .pointAt(util.vector().blockSurface(sawPos, EnumFacing.UP))
            .placeNearTarget();
        scene.idle(70);

        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> -2 * f);
        scene.effects().rotationDirectionIndicator(shaftPos);
        scene.world().modifyEntity(logItem, e -> Refs.push(e, util.vector().of(-0.05, 0.2, 0)));
        scene.idle(12);

        scene.world().modifyEntity(logItem, Entity::setDead);
        scene.world().createItemOnBeltLike(sawPos, EnumFacing.EAST, strippedLog);
        scene.idle(25);

        logItem = scene.world().createItemEntity(util.vector().topOf(sawPos)
            .add(-0.5, -.1, 0), util.vector().of(-0.05, 0.18, 0), planks);
        scene.idle(22);

        Selection otherBelt = util.select().fromTo(3, 1, 3, 4, 1, 2);
        Selection belt = util.select().fromTo(0, 1, 2, 1, 1, 3);

        scene.world().setKineticSpeed(otherBelt, 0);
        scene.world().setKineticSpeed(belt, 0);
        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> -f);
        scene.world().modifyEntity(logItem, Entity::setDead);
        scene.world().setBlock(shaftPos, AllBlocks.COGWHEEL.block()
            .setValue(P.AXIS, EnumFacing.Axis.Z), true);
        scene.idle(3);
        scene.addKeyframe();

        scene.world().multiplyKineticSpeed(util.select().everywhere(), .5f);

        ElementLink<WorldSectionElement> beltSection = scene.world().showIndependentSection(belt, EnumFacing.EAST);
        scene.world().moveSection(beltSection, util.vector().of(0, 100, 0), 0);
        scene.idle(1);
        scene.world().removeItemsFromBelt(util.grid().at(1, 1, 2));
        scene.idle(1);
        scene.world().setKineticSpeed(belt, -64);
        scene.idle(1);
        scene.world().moveSection(beltSection, util.vector().of(0, -100, 0), 0);
        scene.idle(3);

        ElementLink<WorldSectionElement> otherBeltSection =
            scene.world().showIndependentSection(otherBelt, EnumFacing.WEST);
        scene.world().moveSection(otherBeltSection, util.vector().of(0, 100, 0), 0);
        scene.idle(1);
        scene.world().removeItemsFromBelt(util.grid().at(3, 1, 2));
        scene.idle(1);
        scene.world().setKineticSpeed(otherBelt, -64);
        scene.idle(1);
        scene.world().moveSection(otherBeltSection, util.vector().of(0, -100, 0), 0);
        scene.idle(3);

        ItemStack stone = Refs.stack(Blocks.STONE);
        BlockPos firstBelt = util.grid().at(0, 1, 2);
        scene.overlay().showText(60)
            .text("Saws can work in-line with Mechanical Belts")
            .pointAt(util.vector().blockSurface(firstBelt, EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(40);
        scene.world().createItemOnBelt(firstBelt, EnumFacing.WEST, stone);

        scene.idle(40);
        Vec3d filter = util.vector().of(2.5, 1 + 13 / 16f, 2 + 5 / 16f);
        scene.overlay().showFilterSlotInput(filter, EnumFacing.UP, 80);
        scene.overlay().showText(80)
            .attachKeyFrame()
            .text("When an ingredient has multiple possible outcomes, the filter slot can specify it")
            .pointAt(filter)
            .placeNearTarget();
        scene.idle(90);

        ItemStack bricks = Refs.stack(Blocks.STONE_BRICKS);
        scene.overlay().showControls(filter, Pointing.DOWN, 30).withItem(bricks);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.idle(7);
        scene.world().setFilterData(util.select().position(sawPos), BE.Saw, bricks);
        scene.idle(10);
        scene.world().createItemOnBelt(firstBelt, EnumFacing.WEST, stone);
        scene.idle(50);

        scene.markAsFinished();
        scene.overlay().showText(100)
            .text("Without filter, the Saw would cycle through all outcomes instead")
            .colored(PonderPalette.RED)
            .pointAt(filter)
            .placeNearTarget();
        scene.idle(65);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
    }

    public static void treeCutting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_saw_breaker", "Cutting Trees with the Mechanical Saw");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(.9f);
        scene.world().setBlock(util.grid().at(2, 0, 2), Blocks.GRASS_BLOCK.block(), false);
        scene.world().showSection(util.select().layer(0)
            .add(util.select().position(3, 1, 1))
            .add(util.select().position(1, 1, 2)), EnumFacing.UP);

        scene.world().setKineticSpeed(util.select().position(5, 0, 1), -8);
        scene.world().setKineticSpeed(util.select().fromTo(3, 1, 2, 5, 1, 2), 16);

        scene.idle(5);
        scene.world().showSection(util.select().fromTo(4, 1, 2, 5, 1, 2), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(3, 1, 2), EnumFacing.DOWN);

        scene.idle(20);
        scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 3, 2), EnumFacing.UP);
        scene.world().showSection(util.select().layersFrom(4), EnumFacing.UP);

        BlockPos breakingPos = util.grid().at(2, 1, 2);
        scene.idle(5);
        for (int i = 0; i < 10; i++) {
            scene.idle(10);
            scene.world().incrementBlockBreakingProgress(breakingPos);
            if (i == 1) {
                scene.overlay().showText(80)
                    .attachKeyFrame()
                    .placeNearTarget()
                    .pointAt(util.vector().blockSurface(breakingPos, EnumFacing.WEST))
                    .text("When given Rotational Force, a Mechanical Saw will cut trees directly in front of it");
            }
        }

        scene.world().replaceBlocks(util.select().fromTo(2, 2, 2, 2, 6, 2), Blocks.AIR.block(), true);

        scene.world().destroyBlock(util.grid().at(3, 5, 0));
        scene.world().destroyBlock(util.grid().at(0, 4, 1));
        scene.world().destroyBlock(util.grid().at(2, 6, 1));
        scene.world().destroyBlock(util.grid().at(1, 4, 0));
        scene.world().destroyBlock(util.grid().at(1, 6, 2));
        scene.world().destroyBlock(util.grid().at(1, 5, 3));
        scene.world().destroyBlock(util.grid().at(0, 4, 3));

        scene.world().replaceBlocks(util.select().layersFrom(4), Blocks.AIR.block(), false);

        for (int i = 0; i < 5; i++) {
            Vec3d dropPos = util.vector().centerOf(breakingPos.up(i));
            float distance = (float) dropPos.distanceTo(util.vector().centerOf(breakingPos));
            scene.world().createItemEntity(dropPos, util.vector().of(-distance / 20, 0, 0), Refs.stack(Items.OAK_LOG));
        }

        scene.idle(35);
        scene.world().destroyBlock(util.grid().at(1, 1, 2));
        scene.world().hideSection(util.select().layersFrom(2)
            .add(util.select().fromTo(2, 1, 2, 1, 1, 3)), EnumFacing.UP);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.idle(15);
        scene.world().setBlocks(util.select().fromTo(2, 1, 2, 1, 20, 3), Blocks.JUNGLE_LOG.block(), false);
        scene.world().showSection(util.select().layersFrom(2)
            .add(util.select().fromTo(2, 1, 2, 1, 1, 3)), EnumFacing.UP);
        scene.idle(15);

        scene.world().hideSection(util.select().fromTo(2, 1, 2, 1, 1, 3)
            .substract(util.select().position(breakingPos)), EnumFacing.WEST);
        scene.idle(10);
        scene.overlay().showOutlineWithText(util.select().position(breakingPos), 90)
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .text("In order to cut the tree fully, the Saw has to break the last block connecting it to the ground");

        scene.idle(25);
        for (int i = 0; i < 10; i++) {
            scene.idle(10);
            scene.world().incrementBlockBreakingProgress(breakingPos);
        }

        for (int i = 0; i < 30; i++) {
            scene.world().replaceBlocks(util.select().fromTo(2, i + 1, 2, 1, i + 1, 3), Blocks.AIR.block(),
                                        true);
            for (int x = 1; x <= 2; x++) {
                for (int z = 2; z <= 3; z++) {
                    Vec3d dropPos = util.vector().centerOf(x, i + 1, z);
                    float distance = (float) dropPos.distanceTo(util.vector().centerOf(breakingPos));
                    scene.world().createItemEntity(dropPos, util.vector().of(-distance / 20, 0, 0),
                                                   Refs.stack(Items.JUNGLE_LOG));
                }
            }
            scene.idle(1);
        }
    }

    public static void contraption(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_saw_contraption", "Using Mechanical Saws on Contraptions");
        scene.configureBasePlate(1, 0, 6);
        scene.scaleSceneView(.9f);
        scene.world().setBlock(util.grid().at(2, 0, 3), Blocks.GRASS_BLOCK.block(), false);
        scene.world().showSection(util.select().layer(0)
            .add(util.select().position(3, 1, 1))
            .add(util.select().position(1, 1, 2))
            .add(util.select().position(2, 1, 4)), EnumFacing.UP);

        Selection kinetics = util.select().fromTo(6, 1, 2, 6, 1, 6);

        scene.idle(5);
        ElementLink<WorldSectionElement> pistonHead =
            scene.world().showIndependentSection(util.select().fromTo(6, 1, 1, 8, 1, 1), EnumFacing.DOWN);
        scene.world().moveSection(pistonHead, util.vector().of(0, 0, 1), 0);
        scene.world().showSection(kinetics, EnumFacing.DOWN);
        scene.idle(5);
        ElementLink<WorldSectionElement> contraption =
            scene.world().showIndependentSection(util.select().fromTo(5, 1, 3, 5, 1, 2), EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(4, 1, 3), EnumFacing.EAST, contraption);
        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(4, 1, 2), EnumFacing.EAST, contraption);
        scene.idle(5);

        scene.overlay().showText(60)
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(util.grid().at(4, 1, 3)))
            .text("Whenever Saws are moved as part of an animated Contraption...");
        scene.idle(70);

        Selection saws = util.select().fromTo(4, 1, 2, 4, 1, 3);

        Selection tree = util.select().fromTo(2, 1, 3, 2, 7, 3)
            .add(util.select().layersFrom(3));
        scene.world().showSection(tree, EnumFacing.UP);
        scene.world().setKineticSpeed(util.select().position(5, 0, 6), -8);
        scene.world().setKineticSpeed(kinetics, 16);
        scene.world().setKineticSpeed(saws, 16);
        scene.world().moveSection(pistonHead, util.vector().of(-1, 0, 0), 20);
        scene.world().moveSection(contraption, util.vector().of(-1, 0, 0), 20);
        scene.idle(20);

        BlockPos breakingPos = util.grid().at(2, 1, 3);

        for (int i = 0; i < 10; i++) {
            scene.idle(3);
            scene.world().incrementBlockBreakingProgress(breakingPos);
            if (i == 2) {
                scene.overlay().showText(80)
                    .placeNearTarget()
                    .pointAt(util.vector().blockSurface(breakingPos, EnumFacing.WEST))
                    .text("...they will cut any trees the contraption runs them into");
            }
        }

        scene.world().replaceBlocks(util.select().fromTo(2, 2, 3, 2, 6, 3), Blocks.AIR.block(), true);
        scene.world().destroyBlock(util.grid().at(4, 5, 1));
        scene.world().destroyBlock(util.grid().at(1, 4, 2));
        scene.world().destroyBlock(util.grid().at(3, 6, 2));
        scene.world().destroyBlock(util.grid().at(2, 4, 1));
        scene.world().destroyBlock(util.grid().at(2, 6, 3));
        scene.world().destroyBlock(util.grid().at(2, 5, 2));
        scene.world().destroyBlock(util.grid().at(1, 4, 2));
        scene.world().replaceBlocks(util.select().layersFrom(4), Blocks.AIR.block(), false);

        for (int i = 0; i < 5; i++) {
            Vec3d dropPos = util.vector().centerOf(breakingPos.up(i));
            float distance = (float) dropPos.distanceTo(util.vector().centerOf(breakingPos));
            scene.world().createItemEntity(dropPos, util.vector().of(-distance / 20, 0, 0), Refs.stack(Items.OAK_LOG));
        }

        scene.world().moveSection(pistonHead, util.vector().of(-1, 0, 0), 20);
        scene.world().moveSection(contraption, util.vector().of(-1, 0, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(saws, 0);
        scene.idle(20);

        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> -f);
        scene.world().moveSection(pistonHead, util.vector().of(2, 0, 0), 40);
        scene.world().moveSection(contraption, util.vector().of(2, 0, 0), 40);
        scene.world().hideSection(tree, EnumFacing.UP);
        scene.idle(40);

        scene.world().restoreBlocks(tree);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.world().glueBlockOnto(util.grid().at(5, 2, 2), EnumFacing.DOWN, contraption);

        scene.overlay().showText(60)
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(5, 2, 2), EnumFacing.WEST))
            .sharedText("storage_on_contraption");
        scene.idle(70);

        scene.world().showSection(tree, EnumFacing.DOWN);
        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> -f);
        scene.world().setKineticSpeed(saws, 16);
        scene.world().moveSection(pistonHead, util.vector().of(-1, 0, 0), 20);
        scene.world().moveSection(contraption, util.vector().of(-1, 0, 0), 20);
        scene.idle(20);

        for (int i = 0; i < 10; i++) {
            scene.idle(3);
            scene.world().incrementBlockBreakingProgress(breakingPos);
        }

        scene.world().replaceBlocks(util.select().fromTo(2, 2, 3, 2, 6, 3), Blocks.AIR.block(), true);
        scene.world().destroyBlock(util.grid().at(4, 5, 1));
        scene.world().destroyBlock(util.grid().at(1, 4, 2));
        scene.world().destroyBlock(util.grid().at(3, 6, 2));
        scene.world().destroyBlock(util.grid().at(2, 4, 1));
        scene.world().destroyBlock(util.grid().at(2, 6, 3));
        scene.world().destroyBlock(util.grid().at(2, 5, 2));
        scene.world().destroyBlock(util.grid().at(1, 4, 2));
        scene.world().replaceBlocks(util.select().layersFrom(4), Blocks.AIR.block(), false);

        scene.world().moveSection(pistonHead, util.vector().of(-1, 0, 0), 20);
        scene.world().moveSection(contraption, util.vector().of(-1, 0, 0), 20);
        scene.idle(20);
        scene.world().setKineticSpeed(saws, 0);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(3, 2, 2), Pointing.DOWN, 60).withItem(Refs.stack(Blocks.OAK_LOG));
        scene.idle(20);
    }

}
