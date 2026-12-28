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

public class FunnelScenes {

    public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("funnel_intro", "Using funnels");
        scene.configureBasePlate(0, 1, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> f / 2f);

        scene.idle(10);

        Selection verticalFunnel = util.select().fromTo(2, -1, 4, 2, 4, 4)
            .add(util.select().fromTo(1, 1, 4, 1, 4, 4));
        Selection beltFunnels = util.select().fromTo(1, 2, 2, 3, 2, 2);
        Selection beltFunnelEnv = util.select().fromTo(0, 1, 0, 5, 2, 2)
            .substract(beltFunnels);

        scene.world().showSection(beltFunnelEnv, EnumFacing.DOWN);

        scene.idle(20);
        scene.world().showSection(beltFunnels, EnumFacing.DOWN);

        BlockPos entryBeltPos = util.grid().at(3, 1, 2);
        BlockPos exitBeltPos = util.grid().at(1, 1, 2);
        ItemStack itemStack = AllBlocks.BRASS_BLOCK.stack();

        for (int i = 0; i < 8; i++) {
            scene.idle(8);
            scene.world().removeItemsFromBelt(exitBeltPos);
            scene.world().flapFunnel(exitBeltPos.up(), false);
            if (i == 2)
                scene.rotateCameraY(70);
            if (i < 6)
                scene.world().createItemOnBelt(entryBeltPos, EnumFacing.EAST, itemStack);
        }

        scene.rotateCameraY(-70);
        scene.idle(10);

        Selection outputFunnel = util.select().position(1, 2, 4);
        scene.world().setBlocks(outputFunnel, Blocks.AIR.block(), false);
        scene.world().setBlocks(util.select().fromTo(2, -1, 4, 2, 0, 4), AllBlocks.ANDESITE_CASING.block(), true);
        ElementLink<WorldSectionElement> independentSection =
            scene.world().showIndependentSection(verticalFunnel, EnumFacing.UP);

        Vec3d topItemSpawn = util.vector().centerOf(2, 6, 4);
        Vec3d sideItemSpawn = util.vector().centerOf(1, 3, 4)
            .add(0.15f, -0.45f, 0);
        ElementLink<EntityElement> lastItemEntity = null;

        for (int i = 0; i < 4; i++) {
            if (lastItemEntity != null)
                scene.world().modifyEntity(lastItemEntity, Entity::setDead);
            if (i < 3)
                lastItemEntity = scene.world().createItemEntity(topItemSpawn, util.vector().of(0, -0.4, 0), itemStack);
            scene.idle(8);
        }

        scene.world().moveSection(independentSection, util.vector().of(0, 1, 0), 15);
        scene.idle(10);
        scene.world().setBlocks(outputFunnel, AllBlocks.ANDESITE_FUNNEL.block()
            .setValue(P.FACING, EnumFacing.WEST)
            .setValue(P.EXTRACTING, true), false);

        for (int i = 0; i < 3; i++) {
            scene.idle(8);
            scene.world().flapFunnel(util.grid().at(1, 2, 4), false);
            scene.world().createItemEntity(sideItemSpawn, util.vector().of(-.05, 0, 0), itemStack);
        }

        scene.idle(8);
        scene.overlay().showText(360)
            .text("Funnels are ideal for transferring items from and to inventories.")
            .independent();
        scene.markAsFinished();
    }

    public static void directionality(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("funnel_direction", "EnumFacing of Transfer");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> f / 2f);
        scene.world().setBlocks(util.select().position(3, 1, 1), AllBlocks.ANDESITE_CASING.block(), false);

        BlockPos topFunnel = util.grid().at(3, 3, 2);
        Selection topFunnelSelection = util.select().position(topFunnel);
        Selection firstShow = util.select().fromTo(3, 1, 2, 3, 2, 2);
        scene.idle(5);

        scene.world().showSection(firstShow, EnumFacing.DOWN);
        scene.idle(15);

        ItemStack itemStack = AllBlocks.BRASS_BLOCK.stack();
        Vec3d topCenter = util.vector().centerOf(topFunnel);
        Vec3d topSide = util.vector().blockSurface(topFunnel, EnumFacing.EAST);

        // Placing funnels without sneak
        scene.world().showSection(topFunnelSelection, EnumFacing.DOWN);
        scene.overlay().showText(80)
            .text("Placed normally, it pulls items from the inventory.")
            .attachKeyFrame()
            .pointAt(topCenter)
            .placeNearTarget();
        scene.idle(45);

        ElementLink<EntityElement> itemLink =
            scene.world().createItemEntity(topCenter, util.vector().of(0, 4 / 16f, 0), itemStack);
        scene.idle(40);

        scene.world().modifyEntity(itemLink, Entity::setDead);
        scene.world().hideSection(topFunnelSelection, EnumFacing.UP);
        scene.idle(20);

        // Placing funnels with sneak
        scene.world().modifyBlock(topFunnel, s -> s.setValue(P.EXTRACTING, false), false);
        scene.idle(5);

        scene.world().showSection(topFunnelSelection, EnumFacing.DOWN);
        scene.overlay().showControls(topCenter, Pointing.DOWN, 35).rightClick()
            .whileSneaking();
        scene.overlay().showText(80)
            .text("Placed while sneaking, it puts items into the inventory.")
            .attachKeyFrame()
            .pointAt(topCenter)
            .placeNearTarget();
        scene.idle(45);

        itemLink = scene.world().createItemEntity(topCenter.add(0, 3, 0), util.vector().of(0, -0.2, 0), itemStack);
        scene.idle(10);

        scene.world().modifyEntity(itemLink, Entity::setDead);
        scene.idle(45);

        // Wrench interaction
        scene.overlay().showControls(topSide, Pointing.RIGHT, 40).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(10);
        scene.world().modifyBlock(topFunnel, s -> s.cycle(P.EXTRACTING), true);
        scene.idle(10);
        scene.overlay().showText(80)
            .text("Using a wrench, the funnel can be flipped after placement.")
            .attachKeyFrame()
            .pointAt(topCenter)
            .placeNearTarget();

        itemLink = scene.world().createItemEntity(topCenter, util.vector().of(0, 4 / 16f, 0), itemStack);
        scene.idle(30);

        scene.overlay().showControls(topSide, Pointing.RIGHT, 40).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(10);
        scene.world().modifyBlock(topFunnel, s -> s.cycle(P.EXTRACTING), true);
        scene.idle(10);
        scene.world().modifyEntity(itemLink, Entity::setDead);

        scene.idle(20);

        // Side funnel
        BlockPos sideFunnel = util.grid().at(3, 2, 1);
        Selection sideFunnelSelection = util.select().fromTo(sideFunnel.down(), sideFunnel);
        Vec3d sideCenter = util.vector().centerOf(sideFunnel);

        scene.world().modifyBlock(sideFunnel, s -> s.cycle(P.EXTRACTING), false);
        scene.world().showSection(sideFunnelSelection, EnumFacing.DOWN);
        scene.overlay().showText(70)
            .text("Same rules will apply for most orientations.")
            .pointAt(sideCenter)
            .placeNearTarget();

        scene.idle(20);

        scene.world().flapFunnel(sideFunnel, true);
        itemLink = scene.world().createItemEntity(sideCenter.subtract(0, .45, 0), util.vector().of(0, 0, -0.1), itemStack);
        scene.idle(60);
        scene.world().hideSection(sideFunnelSelection, EnumFacing.UP);
        scene.world().hideSection(topFunnelSelection, EnumFacing.UP);
        scene.world().modifyEntity(itemLink, Entity::setDead);
        scene.idle(20);

        // Belt funnel
        Selection beltFunnelSetup = util.select().fromTo(0, 1, 0, 2, 2, 5);
        Selection gearshiftAndLever = util.select().fromTo(1, 1, 4, 1, 2, 4);
        Selection gearshiftedKinetics = util.select().fromTo(1, 1, 2, 2, 1, 4);
        Vec3d topOfBeltFunnel = util.vector().topOf(2, 2, 2);
        BlockPos beltPos = util.grid().at(2, 1, 2);
        BlockPos cogPos = util.grid().at(1, 1, 3);

        scene.world().showSection(beltFunnelSetup, EnumFacing.DOWN);
        scene.overlay().showText(140)
            .text("Funnels on belts will extract/insert depending on its movement direction.")
            .attachKeyFrame()
            .pointAt(topOfBeltFunnel);

        scene.idle(15);

        for (int i = 0; i < 2; i++) {
            scene.world().createItemOnBelt(beltPos, EnumFacing.EAST, itemStack);
            scene.effects().rotationDirectionIndicator(cogPos);
            scene.idle(50);

            scene.world().modifyBlocks(gearshiftAndLever, s -> s.cycle(P.POWERED), false);
            scene.world().modifyKineticSpeed(gearshiftedKinetics, f -> -f);
            scene.effects().indicateRedstone(util.grid().at(1, 2, 4));
            scene.effects().rotationDirectionIndicator(cogPos);
            scene.idle(35);

            scene.world().removeItemsFromBelt(beltPos);
            scene.world().flapFunnel(util.grid().at(2, 2, 2), false);

            if (i == 0) {
                scene.idle(50);
                scene.world().modifyBlocks(gearshiftAndLever, s -> s.cycle(P.POWERED), false);
                scene.world().modifyKineticSpeed(gearshiftedKinetics, f -> -f);
                scene.effects().indicateRedstone(util.grid().at(1, 2, 4));
            }
        }
    }

    public static void compat(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("funnel_compat", "Funnel compatibility");
        scene.configureBasePlate(0, 0, 5);

        BlockPos sawFunnel = util.grid().at(4, 2, 1);
        BlockPos depotFunnel = util.grid().at(2, 2, 2);
        BlockPos drainFunnel = util.grid().at(0, 2, 3);

        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        Selection firstShow = util.select().layer(1)
            .add(util.select().position(sawFunnel.south()))
            .add(util.select().position(depotFunnel.south()))
            .add(util.select().position(drainFunnel.south()));
        scene.idle(5);

        scene.world().showSection(firstShow, EnumFacing.DOWN);

        scene.idle(8);
        scene.overlay().showText(360)
            .text("Funnels should also interact nicely with a handful of other components.")
            .attachKeyFrame()
            .independent(0);
        scene.idle(40);

        scene.world().showSection(util.select().position(sawFunnel), EnumFacing.DOWN);
        scene.overlay().showText(40)
            .text("Vertical Saws")
            .colored(PonderPalette.BLUE)
            .placeNearTarget()
            .pointAt(util.vector().centerOf(sawFunnel.down()));
        scene.idle(8);
        scene.world().createItemOnBeltLike(sawFunnel.down(), EnumFacing.SOUTH, Refs.stack(Blocks.OAK_LOG));
        scene.idle(40);

        scene.world().showSection(util.select().position(depotFunnel), EnumFacing.DOWN);
        scene.overlay().showText(40)
            .text("Depots")
            .colored(PonderPalette.BLUE)
            .placeNearTarget()
            .pointAt(util.vector().centerOf(depotFunnel.down()));
        scene.idle(8);
        scene.world().createItemOnBeltLike(depotFunnel.down(), EnumFacing.SOUTH, Refs.stack(Items.GOLDEN_PICKAXE));
        scene.idle(40);

        scene.world().showSection(util.select().position(drainFunnel), EnumFacing.DOWN);
        scene.overlay().showText(40)
            .text("Item Drains")
            .colored(PonderPalette.BLUE)
            .placeNearTarget()
            .pointAt(util.vector().centerOf(drainFunnel.down()));
        scene.idle(8);
        scene.world().createItemOnBeltLike(drainFunnel.down(), EnumFacing.SOUTH, Refs.stack(Items.WATER_BUCKET));
        scene.idle(40);

        scene.markAsFinished();
    }

    public static void redstone(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("funnel_redstone", "Redstone control");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().layersFrom(1), EnumFacing.DOWN);

        ItemStack itemStack = AllBlocks.BRASS_BLOCK.stack();
        Vec3d topItemSpawn = util.vector().centerOf(3, 6, 2);
        ElementLink<EntityElement> lastItemEntity = null;

        BlockPos lever = util.grid().at(1, 2, 2);
        BlockPos redstone = util.grid().at(2, 2, 2);
        BlockPos funnel = util.grid().at(3, 2, 2);

        AxisAlignedBB redstoneBB = new AxisAlignedBB(funnel).grow(-1 / 16f, -6 / 16f, -1 / 16f)
            .offset(0, -5 / 16f, 0);

        for (int i = 0; i < 4; i++) {
            if (lastItemEntity != null)
                scene.world().modifyEntity(lastItemEntity, Entity::setDead);
            lastItemEntity = scene.world().createItemEntity(topItemSpawn, util.vector().of(0, -0.2, 0), itemStack);
            scene.idle(8);

            if (i == 3) {
                scene.world().modifyBlock(lever, s -> s.cycle(P.POWERED), false);
                scene.world().modifyBlock(redstone, s -> s.setValue(P.POWER, 15), false);
                scene.world().modifyBlock(funnel, s -> s.cycle(P.POWERED), false);
                scene.effects().indicateRedstone(lever);
                scene.idle(4);
                scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, funnel, redstoneBB, 80);
                scene.overlay().showText(80)
                    .colored(PonderPalette.RED)
                    .text("Redstone power will prevent any funnel from acting")
                    .pointAt(util.vector().blockSurface(funnel, EnumFacing.DOWN));
            } else {
                scene.idle(4);
            }
        }

        scene.idle(60);
    }

    public static void brass(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("brass_funnel", "The Brass Funnel");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);

        BlockPos firstDepot = util.grid().at(3, 1, 1);
        BlockPos secondDepot = util.grid().at(1, 1, 1);
        Selection depots = util.select().fromTo(firstDepot, secondDepot);
        Selection beltAndStuff = util.select().fromTo(0, 1, 2, 4, 1, 2)
            .add(util.select().fromTo(0, 1, 3, 0, 2, 5));
        Selection withoutBelt = util.select().layersFrom(1)
            .substract(beltAndStuff)
            .substract(depots);

        scene.world().showSection(withoutBelt, EnumFacing.DOWN);
        ElementLink<WorldSectionElement> independentSection =
            scene.world().showIndependentSection(depots, EnumFacing.DOWN);
        scene.world().moveSection(independentSection, util.vector().of(0, 0, 1), 0);

        BlockPos andesiteFunnel = util.grid().at(3, 2, 2);
        BlockPos brassFunnel = util.grid().at(1, 2, 2);
        ItemStack itemStack = AllItems.BRASS_INGOT.stack();
        scene.idle(10);

        scene.overlay().showText(60)
            .text("Andesite Funnels can only ever extract single items.")
            .attachKeyFrame()
            .pointAt(util.vector().topOf(andesiteFunnel))
            .placeNearTarget();
        scene.idle(10);
        scene.world().createItemOnBeltLike(andesiteFunnel.down()
            .north(), EnumFacing.SOUTH, itemStack);
        scene.world().flapFunnel(andesiteFunnel, true);
        scene.idle(60);

        Vec3d filter = util.vector().topOf(brassFunnel);
        scene.overlay().showText(60)
            .text("Brass Funnels can extract up to a full stack.")
            .attachKeyFrame()
            .pointAt(filter)
            .placeNearTarget();
        scene.idle(10);
        scene.world().createItemOnBeltLike(brassFunnel.down()
            .north(), EnumFacing.SOUTH, Refs.stack(itemStack, 64));
        scene.world().flapFunnel(brassFunnel, true);
        scene.idle(60);

        filter = filter.add(0, -5 / 16f, -1.5 / 16f);
        scene.overlay().showFilterSlotInput(filter, EnumFacing.NORTH, 80);
        scene.overlay().showControls(filter, Pointing.DOWN, 60).rightClick();
        scene.idle(10);
        scene.overlay().showText(80)
            .text("The value panel allows for precise control over the extracted stack size.")
            .attachKeyFrame()
            .pointAt(filter)
            .placeNearTarget();
        scene.idle(90);

        // belt
        scene.world().hideIndependentSection(independentSection, EnumFacing.NORTH);
        scene.world().hideSection(util.select().position(brassFunnel), EnumFacing.UP);
        scene.idle(20);

        scene.world().modifyBlock(brassFunnel, s -> s.cycle(P.FUNNEL_SHAPE), false);
        scene.world().showSection(util.select().position(brassFunnel), EnumFacing.DOWN);
        scene.world().showSection(beltAndStuff, EnumFacing.SOUTH);
        scene.idle(10);

        ItemStack dirt = Refs.stack(Items.DIRT);
        ItemStack gravel = Refs.stack(Items.GRAVEL);
        ItemStack emerald = Refs.stack(Items.EMERALD);

        for (int i = 0; i < 14; i++) {

            if (i < 12)
                scene.world().createItemOnBelt(andesiteFunnel.down(), EnumFacing.SOUTH,
                                               i % 3 == 0 ? dirt : i % 3 == 1 ? gravel : emerald);
            scene.idle(10);

            if (i > 0 && (i < 3 || i % 3 == 0)) {
                scene.world().removeItemsFromBelt(brassFunnel.down());
                scene.world().flapFunnel(brassFunnel, false);
            }

            scene.world().modifyEntities(EntityItem.class, e -> {
                if (e.posY < 1)
                    e.setDead();
            });

            if (i == 2) {
                scene.overlay().showFilterSlotInput(filter, EnumFacing.NORTH, 40);
                scene.overlay().showControls(filter, Pointing.DOWN, 60).rightClick()
                    .withItem(emerald);
                scene.idle(10);
                scene.overlay().showText(80)
                    .text("Using items on the filter slot will restrict the funnel to only transfer matching stacks.")
                    .attachKeyFrame()
                    .pointAt(filter)
                    .placeNearTarget();
                scene.world().setFilterData(util.select().position(brassFunnel), BE.Funnel, emerald);
            } else
                scene.idle(10);

            if (i == 8)
                scene.markAsFinished();
        }
    }

    public static void transposer(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("funnel_transfer", "Direct transfer");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);

        BlockPos funnelPos = util.grid().at(2, 2, 2);
        Selection funnelSelect = util.select().position(funnelPos);

        ElementLink<WorldSectionElement> rightChest =
            scene.world().showIndependentSection(util.select().position(0, 2, 2), EnumFacing.DOWN);
        ElementLink<WorldSectionElement> leftChest =
            scene.world().showIndependentSection(util.select().position(4, 2, 2), EnumFacing.DOWN);
        scene.world().moveSection(rightChest, util.vector().of(2, 1, 0), 0);
        scene.world().moveSection(leftChest, util.vector().of(-2, -1, 0), 0);
        scene.idle(5);

        scene.world().showSection(funnelSelect, EnumFacing.DOWN);
        scene.idle(20);

        scene.overlay().showOutlineWithText(funnelSelect, 40)
            .colored(PonderPalette.RED)
            .text("Funnels cannot ever transfer between closed inventories directly.")
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(50);

        scene.world().hideSection(funnelSelect, EnumFacing.SOUTH);
        scene.idle(20);

        scene.world().setBlocks(funnelSelect, AllBlocks.CHUTE.block(), false);
        scene.world().showSection(funnelSelect, EnumFacing.NORTH);
        scene.idle(10);

        scene.overlay().showText(40)
            .colored(PonderPalette.GREEN)
            .text("Chutes or Smart chutes might be more suitable for such purposes.")
            .attachKeyFrame()
            .pointAt(util.vector().centerOf(funnelPos))
            .placeNearTarget();
        scene.idle(50);

        scene.world().hideSection(funnelSelect, EnumFacing.UP);
        scene.world().hideIndependentSection(leftChest, EnumFacing.UP);
        scene.world().hideIndependentSection(rightChest, EnumFacing.UP);
        scene.idle(20);

        Selection belt = util.select().layer(1);
        scene.world().setBlocks(funnelSelect, Blocks.AIR.block(), false);
        scene.world().showSection(belt, EnumFacing.DOWN);
        scene.world().showSection(util.select().fromTo(0, 2, 2, 4, 2, 2), EnumFacing.DOWN);
        scene.overlay().showText(120)
            .colored(PonderPalette.GREEN)
            .text("Same applies for horizontal movement. A mechanical belt should help here.")
            .pointAt(util.vector().topOf(1, 2, 2))
            .placeNearTarget();

        scene.markAsFinished();
    }

}
