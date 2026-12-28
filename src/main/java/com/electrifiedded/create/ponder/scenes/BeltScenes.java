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

public class BeltScenes {

    public static void beltConnector(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("belt_connector", "Using Mechanical Belts");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().showSection(util.select().position(3, 0, 5), EnumFacing.UP);
        scene.idle(5);

        scene.world().showSection(util.select().fromTo(4, 1, 3, 4, 1, 5), EnumFacing.DOWN);
        ElementLink<WorldSectionElement> shafts =
            scene.world().showIndependentSection(util.select().fromTo(0, 1, 3, 4, 1, 3), EnumFacing.DOWN);
        scene.world().moveSection(shafts, util.vector().of(0, 0, -1), 0);
        scene.world().setKineticSpeed(util.select().position(0, 1, 3), 0);
        scene.idle(20);

        BlockPos backEnd = util.grid().at(4, 1, 2);
        BlockPos frontEnd = util.grid().at(0, 1, 2);
        ItemStack beltItem = AllItems.BELT_CONNECTOR.stack();
        Vec3d backEndCenter = util.vector().centerOf(backEnd);
        AxisAlignedBB connectBB = new AxisAlignedBB(backEndCenter, backEndCenter);
        AxisAlignedBB shaftBB = new AxisAlignedBB(5 / 16., 5 / 16., 0, 11 / 16., 11 / 16., 1);

        scene.overlay().showControls(util.vector().topOf(backEnd), Pointing.DOWN, 57).rightClick()
            .withItem(beltItem);
        scene.idle(7);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, backEnd, shaftBB.offset(backEnd), 42);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.BLACK, backEndCenter, connectBB, 50);
        scene.idle(20);

        scene.overlay().showControls(util.vector().topOf(frontEnd), Pointing.DOWN, 37).rightClick()
            .withItem(beltItem);
        scene.idle(7);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, frontEnd, shaftBB.offset(frontEnd), 17);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.BLACK, backEndCenter, connectBB.expand(-4, 0, 0),
                                                20);
        scene.idle(20);

        scene.world().moveSection(shafts, util.vector().of(0, -2, 0), 0);
        scene.world().showSection(util.select().fromTo(0, 1, 2, 4, 1, 2), EnumFacing.SOUTH);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("Right-Clicking two shafts with a belt item will connect them together")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 1, 2));
        scene.idle(90);

        Vec3d falseSelection = util.vector().topOf(backEnd.south(1));
        scene.overlay().showControls(falseSelection, Pointing.DOWN, 37).rightClick()
            .withItem(beltItem);
        scene.idle(7);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, backEnd, shaftBB.offset(backEnd.south(1)), 50);

        scene.overlay().showText(80)
            .colored(PonderPalette.RED)
            .text("Accidental selections can be canceled with Right-Click while Sneaking")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().centerOf(backEnd.south(1)));
        scene.idle(43);

        scene.overlay().showControls(falseSelection, Pointing.DOWN, 20).rightClick()
            .withItem(beltItem)
            .whileSneaking();
        scene.idle(60);

        BlockPos shaftLocation = frontEnd.east();
        scene.overlay().showControls(util.vector().topOf(shaftLocation), Pointing.DOWN, 50).rightClick()
            .withItem(AllBlocks.SHAFT.stack());
        scene.idle(7);
        scene.world().modifyBlock(shaftLocation, s -> s.setValue(P.PART, BeltPart.PULLEY), true);
        scene.idle(10);

        scene.overlay().showText(43)
            .text("Additional Shafts can be added throughout the Belt")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(shaftLocation, EnumFacing.NORTH));
        scene.idle(50);

        Selection attachedShafts = util.select().fromTo(0, 1, 1, 1, 1, 1);
        scene.world().showSection(attachedShafts, EnumFacing.SOUTH);
        scene.world().setKineticSpeed(attachedShafts, 32);
        scene.idle(10);
        scene.effects().rotationDirectionIndicator(util.grid().at(0, 1, 1));
        scene.effects().rotationDirectionIndicator(util.grid().at(1, 1, 1));
        scene.idle(20);

        scene.overlay().showText(50)
            .text("Shafts connected via Belts will rotate with Identical Speed and EnumFacing")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(0, 1, 1), EnumFacing.NORTH));
        scene.idle(60);

        scene.world().hideSection(attachedShafts, EnumFacing.NORTH);
        scene.idle(20);

        scene.overlay().showControls(util.vector().topOf(shaftLocation), Pointing.DOWN, 50).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().modifyBlock(shaftLocation, s -> s.setValue(P.PART, BeltPart.MIDDLE), true);
        scene.idle(10);
        scene.overlay().showText(50)
            .text("Added shafts can be removed using the wrench")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(shaftLocation, EnumFacing.NORTH));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(shaftLocation.east()), Pointing.DOWN, 50).rightClick()
                .withItem(Refs.stack(Items.BLUE_DYE));
        scene.idle(7);
        scene.world().modifyBlockEntityNBT(util.select().fromTo(0, 1, 2, 4, 1, 2), BE.Belt,
            nbt -> nbt.setString("Dye", "BLUE"));
        scene.idle(20);
        scene.overlay().showText(80)
            .colored(PonderPalette.BLUE)
            .text("Mechanical Belts can be dyed for aesthetic purposes")
            .placeNearTarget()
            .pointAt(util.vector().topOf(shaftLocation.east()));
        scene.idle(50);
    }

    public static void directions(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("belt_directions", "Valid Orientations for Mechanical Belts");
        scene.configureBasePlate(0, 0, 5);
        scene.setSceneOffsetY(-1);
        scene.showBasePlate();
        scene.idle(5);

        ElementLink<WorldSectionElement> leftShaft =
            scene.world().showIndependentSection(util.select().position(4, 1, 0), EnumFacing.DOWN);
        ElementLink<WorldSectionElement> rightShaft =
            scene.world().showIndependentSection(util.select().position(0, 1, 0), EnumFacing.DOWN);

        scene.world().moveSection(leftShaft, util.vector().of(0, 0, 2), 0);
        scene.world().moveSection(rightShaft, util.vector().of(0, 0, 2), 0);
        scene.idle(1);
        scene.world().moveSection(leftShaft, util.vector().of(-1, 0, 0), 10);
        scene.world().moveSection(rightShaft, util.vector().of(1, 1, 0), 10);

        scene.idle(20);

        Vec3d from = util.vector().centerOf(3, 1, 2);
        Vec3d to = util.vector().centerOf(1, 2, 2);

        scene.overlay().showLine(PonderPalette.RED, from, to, 70);
        scene.idle(10);
        scene.overlay().showLine(PonderPalette.GREEN, to.add(-1, -1, 0), from, 60);
        scene.overlay().showLine(PonderPalette.GREEN, from.add(0, 3, 0), from, 60);

        scene.idle(20);
        scene.overlay().showText(60)
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .pointAt(to)
            .text("Belts cannot connect in arbitrary directions");
        scene.idle(70);

        from = util.vector().centerOf(4, 1, 2);
        to = util.vector().centerOf(0, 1, 2);

        scene.world().moveSection(leftShaft, util.vector().of(1, 0, 0), 10);
        scene.world().moveSection(rightShaft, util.vector().of(-1, -1, 0), 10);
        scene.idle(10);
        scene.overlay().showLine(PonderPalette.GREEN, from, to, 40);
        scene.idle(10);
        scene.overlay().showText(40)
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .pointAt(to)
            .attachKeyFrame()
            .text("1. They can connect horizontally");

        scene.idle(20);
        Selection firstBelt = util.select().fromTo(4, 1, 1, 0, 1, 1);
        ElementLink<WorldSectionElement> belt = scene.world().showIndependentSection(firstBelt, EnumFacing.SOUTH);
        scene.world().moveSection(belt, util.vector().of(0, 0, 1), 0);
        scene.idle(20);
        scene.world().hideIndependentSection(belt, EnumFacing.SOUTH);
        scene.idle(15);

        from = util.vector().centerOf(3, 3, 2);
        to = util.vector().centerOf(1, 1, 2);

        scene.world().moveSection(leftShaft, util.vector().of(-1, 2, 0), 10);
        scene.world().moveSection(rightShaft, util.vector().of(1, 0, 0), 10);
        scene.idle(10);
        scene.world().rotateSection(leftShaft, 0, 0, 25, 5);
        scene.world().rotateSection(rightShaft, 0, 0, 25, 5);
        scene.overlay().showLine(PonderPalette.GREEN, from, to, 40);
        scene.idle(10);
        scene.overlay().showText(40)
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .pointAt(to)
            .attachKeyFrame()
            .text("2. They can connect diagonally");

        scene.idle(20);
        Selection secondBelt = util.select().fromTo(3, 3, 2, 1, 1, 2);
        belt = scene.world().showIndependentSection(secondBelt, EnumFacing.SOUTH);
        scene.idle(20);
        scene.world().hideIndependentSection(belt, EnumFacing.SOUTH);
        scene.idle(15);

        from = util.vector().centerOf(2, 4, 2);
        to = util.vector().centerOf(2, 1, 2);

        scene.world().moveSection(leftShaft, util.vector().of(-1, 1, 0), 10);
        scene.world().moveSection(rightShaft, util.vector().of(1, 0, 0), 10);
        scene.idle(10);
        scene.world().rotateSection(rightShaft, 0, 0, -25, 5);
        scene.overlay().showLine(PonderPalette.GREEN, from, to, 40);
        scene.idle(10);
        scene.overlay().showText(40)
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .pointAt(to)
            .attachKeyFrame()
            .text("3. They can connect vertically");

        scene.idle(20);
        Selection thirdBelt = util.select().fromTo(2, 1, 3, 2, 4, 3);
        belt = scene.world().showIndependentSection(thirdBelt, EnumFacing.SOUTH);
        scene.world().moveSection(belt, util.vector().of(0, 0, -1), 0);
        scene.idle(20);
        scene.world().hideIndependentSection(belt, EnumFacing.SOUTH);
        scene.idle(15);

        from = util.vector().centerOf(4, 1, 2);
        to = util.vector().centerOf(0, 1, 2);

        scene.world().moveSection(leftShaft, util.vector().of(2, -3, 0), 10);
        scene.world().moveSection(rightShaft, util.vector().of(-2, 0, 0), 10);
        scene.idle(10);
        scene.world().rotateSection(rightShaft, 90, 0, -25, 5);
        scene.world().rotateSection(leftShaft, 90, 0, -50, 5);
        scene.overlay().showLine(PonderPalette.GREEN, from, to, 60);
        scene.idle(10);
        scene.overlay().showText(60)
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .pointAt(to)
            .attachKeyFrame()
            .text("4. And they can connect vertical shafts horizontally");

        scene.idle(20);
        Selection fourthBelt = util.select().fromTo(4, 1, 4, 0, 1, 4);
        belt = scene.world().showIndependentSection(fourthBelt, EnumFacing.DOWN);
        scene.world().moveSection(belt, util.vector().of(0, 1 / 512f, -2), 0);
        scene.idle(40);
        scene.world().hideIndependentSection(belt, EnumFacing.UP);
        scene.idle(15);
        scene.world().hideIndependentSection(leftShaft, EnumFacing.UP);
        scene.world().hideIndependentSection(rightShaft, EnumFacing.UP);
        scene.idle(15);

        scene.world().showSection(firstBelt, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(secondBelt, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(thirdBelt, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(fourthBelt, EnumFacing.DOWN);
        scene.idle(10);

        scene.overlay().showText(160)
            .text("These are all possible directions. Belts can span any Length between 2 and 20 blocks");
        scene.markAsFinished();
    }

    public static void transport(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("belt_transport", "Using Mechanical Belts for Logistics");
        scene.configureBasePlate(0, 0, 5);
        scene.setSceneOffsetY(-1);
        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> -.6f * f);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(1, 1, 3, 2, 1, 5), EnumFacing.DOWN);
        scene.idle(20);
        scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 3, 2), EnumFacing.SOUTH);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(1, 1, 2, 0, 1, 2), EnumFacing.SOUTH);
        scene.idle(10);
        scene.special().movePointOfInterest(util.grid().at(2, 2, 0));

        ItemStack stack = Refs.stack(Items.COPPER_BLOCK);
        ElementLink<EntityElement> item =
            scene.world().createItemEntity(util.vector().centerOf(0, 4, 2), util.vector().of(0, 0, 0), stack);
        scene.idle(13);
        scene.world().modifyEntity(item, Entity::setDead);
        BlockPos beltEnd = util.grid().at(0, 1, 2);
        scene.world().createItemOnBelt(beltEnd, EnumFacing.DOWN, stack);

        scene.idle(20);

        ElementLink<ParrotElement> parrot = scene.special().createBirb(util.vector().topOf(0, 1, 2)
            .add(0, -3 / 16f, 0), ParrotPose.FacePointOfInterestPose::new);
        scene.special().moveParrot(parrot, util.vector().of(1.78, 0, 0), 40);
        scene.special().movePointOfInterest(util.grid().at(1, 1, 3));

        scene.overlay().showText(60)
            .placeNearTarget()
            .pointAt(util.vector().topOf(beltEnd))
            .text("Moving belts will transport Items and other Entities");

        scene.idle(20);
        item = scene.world().createItemEntity(util.vector().centerOf(0, 4, 2), util.vector().of(0, 0, 0), stack);
        scene.special().movePointOfInterest(util.grid().at(0, 3, 2));
        scene.idle(10);
        scene.special().movePointOfInterest(beltEnd);
        scene.idle(3);
        scene.world().modifyEntity(item, Entity::setDead);
        scene.world().createItemOnBelt(beltEnd, EnumFacing.DOWN, stack);
        scene.idle(8);

        scene.special().movePointOfInterest(util.grid().at(3, 2, 1));
        scene.special().moveParrot(parrot, util.vector().of(2.1, 2.1, 0), 60);
        scene.idle(20);
        scene.special().movePointOfInterest(util.grid().at(5, 5, 2));
        scene.idle(30);
        scene.special().movePointOfInterest(util.grid().at(2, 1, 5));
        scene.idle(10);
        scene.special().moveParrot(parrot, util.vector().of(.23, 0, 0), 5);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().everywhere(), 0f);
        scene.idle(10);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.special().movePointOfInterest(util.grid().at(2, 5, 4));

        Vec3d topOf = util.vector().topOf(util.grid().at(3, 2, 2))
            .add(-0.1, 0.3, 0);
        scene.overlay().showControls(topOf, Pointing.DOWN, 60).rightClick();
        scene.idle(10);
        scene.overlay().showText(60)
            .placeNearTarget()
            .pointAt(topOf.subtract(0, 0.1, 0))
            .attachKeyFrame()
            .text("Right-Click with an empty hand to take items off a belt");
        scene.idle(20);
        scene.world().removeItemsFromBelt(util.grid().at(3, 2, 2));
        scene.effects().indicateSuccess(util.grid().at(3, 2, 2));
        scene.idle(20);

        scene.special().changeBirbPose(parrot, ParrotPose.FaceCursorPose::new);
    }

    public static void beltsCanBeEncased(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("belt_casing", "Encasing Belts");
        scene.configureBasePlate(0, 0, 5);
        scene.setSceneOffsetY(-1);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().layersFrom(1), EnumFacing.DOWN);
        scene.idle(20);

        ItemStack brassCasingItem = AllBlocks.BRASS_CASING.stack();
        ItemStack andesiteCasingItem = AllBlocks.ANDESITE_CASING.stack();

        BlockPos beltPos = util.grid().at(3, 1, 0);
        BlockPos beltPos2 = util.grid().at(0, 2, 3);
        BlockPos beltPos3 = util.grid().at(1, 4, 4);

        scene.overlay().showControls(util.vector().topOf(beltPos), Pointing.DOWN, 20).rightClick()
            .withItem(brassCasingItem);
        scene.idle(7);
        scene.world().modifyBlock(beltPos, s -> s.setValue(P.CASING, true), true);
        scene.idle(20);

        scene.overlay().showControls(util.vector().topOf(beltPos2), Pointing.DOWN, 20).rightClick()
            .withItem(andesiteCasingItem);
        scene.idle(7);
        scene.world().modifyBlock(beltPos2, s -> s.setValue(P.CASING, true), true);
        scene.world().modifyBlockEntityNBT(util.select().position(beltPos2), BE.Belt, nbt -> {
            nbt.setString("Casing", "ANDESITE");
        });
        scene.idle(20);

        scene.overlay().showControls(util.vector().blockSurface(beltPos3, EnumFacing.EAST), Pointing.RIGHT, 20).rightClick()
                .withItem(brassCasingItem);
        scene.idle(7);
        scene.world().modifyBlock(beltPos3, s -> s.setValue(P.CASING, true), true);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("Brass or Andesite Casing can be used to decorate Mechanical Belts")
            .attachKeyFrame()
            .pointAt(util.vector().centerOf(beltPos2));

        scene.idle(40);

        List<BlockPos> brassBelts = new ArrayList<>();
        List<BlockPos> andesiteBelts = new ArrayList<>();

        for (int z = 1; z <= 3; z++)
            brassBelts.add(beltPos.south(z));
        for (int x = 1; x <= 3; x++)
            brassBelts.add(beltPos3.east(x)
                .down(x));
        for (int x = 1; x <= 3; x++)
            andesiteBelts.add(beltPos2.east(x));

        Collections.shuffle(andesiteBelts);
        Collections.shuffle(brassBelts);

        for (BlockPos pos : andesiteBelts) {
            scene.idle(4);
            scene.world().modifyBlock(pos, s -> s.setValue(P.CASING, true), true);
            scene.world().modifyBlockEntityNBT(util.select().position(pos), BE.Belt, nbt -> {
                nbt.setString("Casing", "ANDESITE");
            });
        }
        for (BlockPos pos : brassBelts) {
            scene.idle(4);
            scene.world().modifyBlock(pos, s -> s.setValue(P.CASING, true), true);
        }
        scene.idle(30);
        scene.addKeyframe();

        scene.overlay().showControls(util.vector().topOf(beltPos.south()), Pointing.DOWN, 40).rightClick()
                .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().modifyBlock(beltPos.south(), s -> s.setValue(P.CASING, false), true);
        scene.overlay().showText(80)
            .text("A wrench can be used to remove the casing")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(beltPos.south(), EnumFacing.WEST));
    }

    public static void depot(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("depot", "Using Depots");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().setBlock(util.grid().at(3, 2, 2), Blocks.WATER.block(), false);

        BlockPos depotPos = util.grid().at(2, 1, 2);
        scene.world().showSection(util.select().position(2, 1, 2), EnumFacing.DOWN);
        Vec3d topOf = util.vector().topOf(depotPos);
        scene.overlay().showText(60)
            .attachKeyFrame()
            .text("Depots can serve as 'stationary' belt elements")
            .placeNearTarget()
            .pointAt(topOf);
        scene.idle(70);

        scene.overlay().showControls(topOf, Pointing.DOWN, 20).rightClick()
            .withItem(Refs.stack(Items.COPPER_BLOCK));
        scene.idle(7);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.NORTH, Refs.stack(Items.COPPER_BLOCK));
        scene.idle(10);
        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("Right-Click to manually place or remove Items from it")
            .placeNearTarget()
            .pointAt(topOf);
        scene.idle(80);

        scene.overlay().showControls(topOf, Pointing.DOWN, 20).rightClick();
        scene.idle(7);
        scene.world().removeItemsFromBelt(depotPos);
        scene.effects().indicateSuccess(depotPos);
        scene.idle(20);

        scene.world().showSection(util.select().position(depotPos.up(2)), EnumFacing.SOUTH);
        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("Just like Mechanical Belts, it can provide items to processing")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(depotPos.up(2), EnumFacing.WEST));
        ItemStack bottle = Refs.stack(Items.BUCKET);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.NORTH, bottle);
        scene.idle(20);
        scene.world().modifyBlockEntityNBT(util.select().position(depotPos.up(2)), BE.Spout,
            nbt -> nbt.setInteger("ProcessingTicks", 20));
        scene.idle(20);
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.UP, Refs.stack(Items.WATER_BUCKET));
        scene.world().modifyBlockEntityNBT(util.select().position(depotPos.up(2)), BE.Spout,
            nbt -> nbt.setBoolean("Splash", true));
        scene.idle(30);
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().hideSection(util.select().position(depotPos.up(2)), EnumFacing.SOUTH);
        scene.idle(20);
        ElementLink<WorldSectionElement> spout =
            scene.world().showIndependentSection(util.select().position(depotPos.up(2)
                .west()), EnumFacing.SOUTH);
        scene.world().moveSection(spout, util.vector().of(1, 0, 0), 0);

        BlockPos pressPos = depotPos.up(2)
            .west();
        ItemStack copper = Refs.stack(Items.COPPER_INGOT);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.NORTH, copper);
        Vec3d depotCenter = util.vector().centerOf(depotPos);
        scene.idle(10);

        TileKind type = BE.MechanicalPress;
        scene.world().modifyBlockEntity(pressPos, type, pte -> pte.getPressingBehaviour()
            .start(Mode.BELT));
        scene.idle(15);
        scene.world().modifyBlockEntity(pressPos, type, pte -> pte.getPressingBehaviour()
            .makePressingParticleEffect(depotCenter.add(0, 8 / 16f, 0), copper));
        scene.world().removeItemsFromBelt(depotPos);
        ItemStack sheet = AllItems.COPPER_SHEET.stack();
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.UP, sheet);

        scene.idle(20);
        scene.world().hideIndependentSection(spout, EnumFacing.SOUTH);
        scene.idle(10);

        Selection fanSelect = util.select().fromTo(4, 1, 3, 5, 2, 2)
            .add(util.select().position(3, 1, 2))
            .add(util.select().position(5, 0, 2));
        scene.world().showSection(fanSelect, EnumFacing.SOUTH);
        ElementLink<WorldSectionElement> water =
            scene.world().showIndependentSection(util.select().position(3, 1, 0), EnumFacing.SOUTH);
        scene.world().moveSection(water, util.vector().of(0, 1, 2), 0);
        scene.idle(30);

        scene.world().hideSection(fanSelect, EnumFacing.SOUTH);
        scene.world().hideIndependentSection(water, EnumFacing.SOUTH);
        scene.idle(30);

        scene.world().showSection(util.select().fromTo(2, 1, 4, 2, 1, 5)
            .add(util.select().position(2, 0, 5)), EnumFacing.DOWN);
        BlockPos armPos = util.grid().at(2, 1, 4);
        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("...as well as provide Items to Mechanical Arms")
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(armPos, EnumFacing.WEST));
        scene.idle(20);

        scene.world().instructArm(armPos, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(37);
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().instructArm(armPos, Phase.SEARCH_OUTPUTS, sheet, -1);
    }

}
