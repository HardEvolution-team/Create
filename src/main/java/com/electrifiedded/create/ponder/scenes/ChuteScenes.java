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

public class ChuteScenes {

    public static void downward(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("chute", "Transporting Items downward via Chutes");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(.9f);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);

        ElementLink<WorldSectionElement> top =
            scene.world().showIndependentSection(util.select().fromTo(3, 3, 3, 3, 4, 3), EnumFacing.DOWN);
        ElementLink<WorldSectionElement> bottom =
            scene.world().showIndependentSection(util.select().fromTo(3, 2, 3, 3, 1, 3), EnumFacing.DOWN);
        scene.world().moveSection(bottom, util.vector().of(-2, 0, -1), 0);
        scene.world().moveSection(top, util.vector().of(0, 0, -1), 0);
        scene.idle(20);

        ItemStack stack = Refs.stack(Items.COPPER_BLOCK);
        scene.world().createItemEntity(util.vector().centerOf(util.grid().at(3, 3, 2)), util.vector().of(0, -0.1, 0), stack);
        scene.idle(20);
        ElementLink<EntityElement> remove =
            scene.world().createItemEntity(util.vector().centerOf(util.grid().at(1, 5, 2)), util.vector().of(0, 0.1, 0), stack);
        scene.idle(15);
        scene.world().modifyEntity(remove, Entity::setDead);

        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(util.grid().at(1, 2, 2)))
            .placeNearTarget()
            .text("Chutes can transport items vertically from and to inventories");
        scene.idle(70);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.world().moveSection(bottom, util.vector().of(1, 0, 0), 10);
        scene.world().moveSection(top, util.vector().of(-1, 0, 0), 10);
        scene.idle(20);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH), Pointing.RIGHT, 40)
                .rightClick()
                .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().modifyBlock(util.grid().at(3, 3, 3), s -> s.setValue(P.CHUTE_SHAPE, ChuteShape.WINDOW),
                                  false);
        scene.overlay().showText(50)
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.WEST))
            .placeNearTarget()
            .text("Using the Wrench, a window can be created");

        scene.idle(60);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH), Pointing.RIGHT, 40)
                .rightClick()
                .withItem(AllBlocks.INDUSTRIAL_IRON_BLOCK.stack());
        scene.idle(7);
        scene.world().modifyBlock(util.grid().at(3, 2, 3), s -> s.setValue(P.CHUTE_SHAPE, ChuteShape.ENCASED),
                                  false);
        scene.overlay().showText(50)
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.WEST))
            .placeNearTarget()
            .text("Using Industrial Iron Blocks, chutes can be encased");

        scene.idle(10);

        for (int i = 0; i < 8; i++) {
            scene.idle(10);
            scene.world().createItemOnBeltLike(util.grid().at(3, 3, 3), EnumFacing.UP, stack);
        }
        scene.idle(20);
        scene.world().hideIndependentSection(bottom, EnumFacing.EAST);
        scene.world().hideIndependentSection(top, EnumFacing.EAST);
        scene.idle(15);
        scene.addKeyframe();

        scene.rotateCameraY(-90);
        scene.world().modifyBlock(util.grid().at(2, 2, 1), s -> s.setValue(P.CHUTE_SHAPE, ChuteShape.NORMAL), false);
        scene.world().modifyBlock(util.grid().at(2, 3, 2), s -> s.setValue(P.CHUTE_SHAPE, ChuteShape.INTERSECTION), false);
        scene.world().showSection(util.select().fromTo(2, 1, 1, 2, 2, 1), EnumFacing.DOWN);
        scene.idle(30);
        ItemStack chuteItem = AllBlocks.CHUTE.stack();
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 2, 1), EnumFacing.SOUTH), Pointing.LEFT, 30)
                .rightClick()
                .withItem(chuteItem);
        scene.idle(7);
        scene.world().showSection(util.select().position(2, 3, 2), EnumFacing.NORTH);
        scene.world().restoreBlocks(util.select().position(2, 2, 1));
        scene.idle(15);
        scene.idle(20);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.SOUTH), Pointing.LEFT, 30)
                .rightClick()
                .withItem(chuteItem);
        scene.idle(7);
        scene.world().showSection(util.select().position(2, 4, 3), EnumFacing.NORTH);
        scene.idle(10);
        scene.world().restoreBlocks(util.select().position(2, 3, 2));
        scene.idle(25);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 4, 3), EnumFacing.WEST))
            .placeNearTarget()
            .text("Placing chutes targeting the side faces of another will make it diagonal");
        scene.idle(15);
        scene.rotateCameraY(90);

        scene.idle(35);

        EnumFacing offset = EnumFacing.NORTH;
        for (int i = 0; i < 3; i++) {
            remove = scene.world().createItemEntity(util.vector().centerOf(util.grid().at(2, 6, 3)
                .offset(offset)), util.vector().of(0, 0.1, 0)
                    .add(new Vec3d(offset.getDirectionVec())
                        .scale(-.1)),
                                                    stack);
            scene.idle(12);
            scene.world().createItemOnBeltLike(util.grid().at(2, 4, 3), EnumFacing.UP, stack);
            scene.world().modifyEntity(remove, Entity::setDead);
            scene.idle(3);
            offset = offset.rotateY();
        }

        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 1, 1), EnumFacing.NORTH), Pointing.RIGHT, 50)
                .withItem(stack);
        scene.markAsFinished();
    }

    public static void upward(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("chute_upward", "Transporting Items upward via Chutes");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(.9f);
        scene.showBasePlate();
        Selection chute = util.select().fromTo(1, 2, 2, 1, 4, 2);
        scene.world().setBlocks(chute, Blocks.AIR.block(), false);
        scene.world().showSection(util.select().position(1, 1, 2), EnumFacing.UP);
        scene.idle(20);

        scene.world().restoreBlocks(chute);
        scene.world().showSection(chute, EnumFacing.DOWN);
        scene.idle(20);
        scene.world().setKineticSpeed(util.select().position(1, 1, 2), 0);
        Vec3d surface = util.vector().blockSurface(util.grid().at(1, 2, 2), EnumFacing.WEST);
        scene.overlay().showText(70)
            .text("Using Encased Fans at the top or bottom, a Chute can move items upward")
            .attachKeyFrame()
            .pointAt(surface)
            .placeNearTarget();
        scene.idle(80);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(1, 2, 2), EnumFacing.NORTH), Pointing.RIGHT, 50)
                .withItem(AllItems.GOGGLES.stack());
        scene.overlay().showText(70)
            .text("Inspecting chutes with Engineers' Goggles reveals information about the movement direction")
            .attachKeyFrame()
            .pointAt(surface)
            .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(2, 2, 2, 4, 1, 5)
            .add(util.select().position(3, 0, 5)), EnumFacing.DOWN);
        ItemStack stack = Refs.stack(Items.COPPER_BLOCK);
        scene.world().createItemOnBelt(util.grid().at(4, 1, 2), EnumFacing.EAST, stack);
        scene.idle(10);
        scene.rotateCameraY(60);
        scene.overlay().showText(70)
            .text("On the 'blocked' end, items will have to be inserted/taken from the sides")
            .attachKeyFrame()
            .pointAt(util.vector().centerOf(util.grid().at(3, 1, 2))
                .add(0, 3 / 16f, 0))
            .placeNearTarget();
        scene.idle(32);
        scene.world().flapFunnel(util.grid().at(2, 2, 2), false);
        scene.world().removeItemsFromBelt(util.grid().at(2, 1, 2));
        scene.world().createItemOnBeltLike(util.grid().at(1, 2, 2), EnumFacing.EAST, stack);
    }

    public static void smart(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("smart_chute", "Filtering Items using Smart Chutes");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(.9f);

        Selection lever = util.select().fromTo(0, 1, 2, 1, 3, 2);
        BlockPos smarty = util.grid().at(2, 3, 2);

        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 2, 2), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(2, 3, 2), EnumFacing.DOWN);

        scene.overlay().showText(60)
            .text("Smart Chutes are vertical chutes with additional control")
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(smarty, EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(70);

        Vec3d filter = util.vector().blockSurface(smarty, EnumFacing.NORTH)
            .add(0, 3 / 16f, 0);
        scene.overlay().showFilterSlotInput(filter, EnumFacing.NORTH, 70);
        scene.idle(10);
        scene.rotateCameraY(20);
        scene.overlay().showText(60)
            .text("Items in the filter slot specify what to extract or transfer")
            .attachKeyFrame()
            .pointAt(filter.add(0, 0, 0.125))
            .placeNearTarget();
        scene.idle(60);

        scene.world().showSection(util.select().position(2, 4, 2), EnumFacing.DOWN);
        scene.idle(15);

        ItemStack copper = Refs.stack(Items.IRON_INGOT);
        scene.overlay().showControls(filter.add(0, 0.125, 0), Pointing.DOWN, 40).rightClick()
            .withItem(copper);
        scene.idle(7);
        scene.world().setFilterData(util.select().position(smarty), BE.SmartChute, copper);

        for (int i = 0; i < 18; i++) {
            scene.idle(10);
            scene.world().createItemOnBeltLike(util.grid().at(2, 2, 2), EnumFacing.UP, copper);
            if (i == 8) {
                scene.rotateCameraY(-20);
                scene.overlay().showControls(filter.add(0, 0.125, 0), Pointing.DOWN, 40).rightClick();
                scene.overlay().showText(50)
                    .text("Use the value panel to specify the extracted stack size")
                    .attachKeyFrame()
                    .pointAt(filter.add(0, 0, 0.125))
                    .placeNearTarget();
            }
            if (i == 13)
                scene.world().showSection(lever, EnumFacing.NORTH);
        }

        scene.world().toggleRedstonePower(lever.add(util.select().position(smarty)));
        scene.effects().indicateRedstone(util.grid().at(0, 3, 2));
        scene.overlay().showText(50)
            .text("Redstone power will prevent Smart Chutes from acting.")
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .pointAt(util.vector().blockSurface(util.grid().at(0, 2, 2), EnumFacing.UP))
            .placeNearTarget();
        scene.idle(70);

        scene.world().toggleRedstonePower(lever.add(util.select().position(smarty)));
        scene.markAsFinished();
        for (int i = 0; i < 8; i++) {
            scene.idle(10);
            scene.world().createItemOnBeltLike(util.grid().at(2, 2, 2), EnumFacing.UP, copper);
        }

    }

}
