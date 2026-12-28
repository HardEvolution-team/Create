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

public class StockLinkScenes {

    public static void stockLink(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("stock_link", "Logistics Networks and the Stock Link");
        scene.configureBasePlate(0, 0, 7);
        scene.world()
            .showSection(util.select()
                .layer(0), EnumFacing.UP);

        Selection vault = util.select()
            .fromTo(4, 1, 4, 5, 2, 5);
        Selection chest = util.select()
            .fromTo(2, 1, 4, 2, 1, 5);
        BlockPos packager1 = util.grid()
            .at(4, 1, 3);
        BlockPos packager2 = util.grid()
            .at(2, 1, 3);
        BlockPos link1 = util.grid()
            .at(4, 2, 3);
        BlockPos link2 = util.grid()
            .at(2, 2, 3);
        BlockPos lever = util.grid()
            .at(1, 2, 2);
        BlockPos analog = util.grid()
            .at(1, 2, 3);
        Selection casing = util.select()
            .position(1, 1, 3);
        Selection requester = util.select()
            .fromTo(5, 1, 1, 4, 1, 1);
        BlockPos seat = util.grid()
            .at(5, 1, 1);
        BlockPos ticker = util.grid()
            .at(4, 1, 1);
        Selection packager1S = util.select()
            .position(packager1);
        Selection packager2S = util.select()
            .position(packager2);
        Selection link1S = util.select()
            .position(link1);
        Selection link2S = util.select()
            .position(link2);

        scene.idle(10);
        ElementLink<WorldSectionElement> linkL = scene.world()
            .showIndependentSection(link2S, EnumFacing.DOWN);
        scene.world()
            .moveSection(linkL, util.vector()
                .of(0, -1, 0), 0);
        scene.idle(25);

        scene.overlay()
            .showText(70)
            .attachKeyFrame()
            .text("When placed, Stock Links create a new stock network")
            .pointAt(util.vector()
                .centerOf(link2.down()))
            .placeNearTarget();
        scene.idle(80);

        ItemStack linkItem = AllBlocks.STOCK_LINK.stack();
        scene.overlay()
            .showControls(util.vector()
                .topOf(link2.down()), Pointing.DOWN, 50)
            .rightClick()
            .withItem(linkItem);
        scene.idle(5);

        AxisAlignedBB bb1 = new AxisAlignedBB(link2.down());
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.BLUE, link2, bb1.shrink(0.45), 10);
        scene.idle(1);
        bb1 = bb1.shrink(1 / 16f)
            .contract(0, 8 / 16f, 0);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.BLUE, link2, bb1, 50);
        scene.idle(26);

        scene.overlay()
            .showText(80)
            .text("Right-click an existing link before placing it to bind them")
            .attachKeyFrame()
            .colored(PonderPalette.BLUE)
            .placeNearTarget()
            .pointAt(util.vector()
                .centerOf(link2.down()));

        scene.idle(40);

        scene.world()
            .showSectionAndMerge(link1S, EnumFacing.DOWN, linkL);
        scene.idle(20);

        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, link1, bb1.offset(util.vector()
                .of(2, 0, 0)), 40);
        scene.overlay()
            .chaseBoundingBoxOutline(PonderPalette.GREEN, link2, bb1, 40);
        scene.overlay()
            .showLine(PonderPalette.GREEN, util.vector()
                .centerOf(link1.down())
                .subtract(0, 1 / 4f, 0),
                util.vector()
                    .centerOf(link2.down())
                    .subtract(0, 1 / 4f, 0),
                40);
        scene.idle(60);

        scene.world()
            .cycleBlockProperty(packager1, P.LINKED);
        scene.world()
            .cycleBlockProperty(packager2, P.LINKED);

        scene.world()
            .moveSection(linkL, util.vector()
                .of(0, 1.25, 0), 15);
        scene.idle(10);
        scene.world()
            .showSection(packager1S, EnumFacing.NORTH);
        scene.idle(2);
        scene.world()
            .showSection(packager2S, EnumFacing.NORTH);
        scene.idle(5);
        scene.world()
            .moveSection(linkL, util.vector()
                .of(0, -.25, 0), 10);
        scene.idle(10);
        scene.world()
            .cycleBlockProperty(packager1, P.LINKED);
        scene.world()
            .cycleBlockProperty(packager2, P.LINKED);
        scene.effects()
            .indicateSuccess(packager1);
        scene.effects()
            .indicateSuccess(packager2);
        scene.idle(40);

        scene.overlay()
            .showText(100)
            .text("Stock-linked packagers make their inventory available to the network")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector()
                .of(2, 1.5, 3));
        scene.idle(40);

        scene.world()
            .showSection(chest, EnumFacing.NORTH);
        scene.idle(5);
        scene.world()
            .showSection(vault, EnumFacing.NORTH);
        scene.idle(20);

        scene.overlay()
            .showOutline(PonderPalette.BLUE, link1, chest, 120);
        scene.overlay()
            .showOutline(PonderPalette.BLUE, link2, vault, 120);
        scene.idle(30);

        scene.world()
            .showSection(requester, EnumFacing.DOWN);
        scene.idle(3);
        scene.special()
            .createBirb(util.vector()
                .centerOf(seat), FacePointOfInterestPose::new);
        scene.idle(20);

        scene.overlay()
            .showOutline(PonderPalette.BLUE, seat, util.select()
                .position(4, 1, 1), 100);

        scene.overlay()
            .showText(100)
            .text("Other components on the network can now find and request their items")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector()
                .centerOf(util.grid()
                    .at(4, 1, 1)));
        scene.idle(110);

        scene.effects()
            .indicateSuccess(ticker);
        scene.idle(5);
        PonderHilo.linkEffect(scene, link1);
        PonderHilo.packagerCreate(scene, packager1, Refs.box());
        scene.idle(3);
        PonderHilo.linkEffect(scene, link2);
        PonderHilo.packagerCreate(scene, packager2, Refs.box());
        scene.idle(30);

        scene.overlay()
            .showText(100)
            .text("On request, items from the inventories will be placed into packages")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector()
                .of(2, 1.5, 3));
        scene.idle(120);

        scene.overlay()
            .showText(100)
            .text("Stock Link signals have unlimited range, but packages require transportation")
            .attachKeyFrame()
            .colored(PonderPalette.BLUE)
            .placeNearTarget()
            .pointAt(util.vector()
                .centerOf(util.grid()
                    .at(2, 2, 3)));
        scene.idle(110);

        scene.world()
            .showSection(casing, EnumFacing.EAST);
        scene.idle(10);
        ElementLink<WorldSectionElement> leverL = scene.world()
            .showIndependentSection(util.select()
                .position(lever), EnumFacing.DOWN);
        scene.world()
            .moveSection(leverL, util.vector()
                .of(0, 0, 1), 0);
        scene.idle(20);

        scene.world()
            .toggleRedstonePower(util.select()
                .fromTo(1, 2, 2, 2, 2, 3));
        scene.effects()
            .indicateRedstone(link2.west());
        scene.idle(10);
        scene.overlay()
            .showControls(util.vector()
                .centerOf(link2), Pointing.DOWN, 40)
            .withItem(Refs.stack(Items.BARRIER));

        scene.idle(20);
        scene.overlay()
            .showText(80)
            .text("Full redstone power will stop a link from broadcasting")
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .pointAt(util.vector()
                .centerOf(util.grid()
                    .at(2, 2, 3))
                .add(-0.25, 0, 0));
        scene.idle(70);

        scene.world()
            .toggleRedstonePower(util.select()
                .fromTo(1, 2, 2, 2, 2, 3));
        scene.idle(10);
        scene.world()
            .hideIndependentSection(leverL, EnumFacing.SOUTH);

        scene.idle(10);
        Selection leverSelection = util.select()
            .position(analog);
        scene.world()
            .showSection(leverSelection, EnumFacing.DOWN);

        scene.idle(20);
        scene.effects()
            .indicateRedstone(analog);
        scene.world()
            .toggleRedstonePower(util.select()
                .position(2, 2, 3));
        for (int i = 0; i < 10; i++) {
            final int state = i + 1;
            scene.world()
                .modifyBlockEntityNBT(leverSelection, BE.AnalogLever, nbt -> nbt.setInteger("State", state));
            scene.idle(2);
        }
        scene.idle(20);

        scene.overlay()
            .showText(100)
            .text("Analog power lowers the priority of a link, causing others to act first")
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .pointAt(util.vector()
                .centerOf(util.grid()
                    .at(2, 2, 3))
                .add(-0.25, 0, 0));
        scene.idle(80);
    }

}
