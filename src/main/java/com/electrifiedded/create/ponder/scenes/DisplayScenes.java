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

public class DisplayScenes {

    public static void link(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("display_link", "Setting up Display Links");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();

        BlockPos depotPos = util.grid().at(3, 1, 1);
        Selection depot = util.select().position(3, 1, 1);
        BlockPos linkPos = util.grid().at(2, 1, 1);
        Selection link = util.select().position(linkPos);
        BlockPos board = util.grid().at(3, 2, 3);
        Selection fullBoard = util.select().fromTo(3, 2, 3, 1, 1, 3);
        Selection largeCog = util.select().position(3, 0, 5);
        Selection smallCog = util.select().fromTo(4, 1, 5, 4, 1, 3);

        Selection cuckoo = util.select().position(3, 2, 1);
        Selection stresso = util.select().position(3, 3, 1);
        Selection content = util.select().fromTo(4, 4, 1, 3, 4, 1);
        Selection dirt = util.select().position(3, 5, 1);

        Selection lectern = util.select().position(2, 2, 4);
        Selection sign = util.select().position(2, 1, 4);
        Selection nixies = util.select().fromTo(3, 3, 4, 1, 3, 4);

        scene.idle(15);

        scene.world().showSection(util.select().position(2, 1, 2), EnumFacing.DOWN);

        scene.idle(10);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("Display Links can be used to visualise dynamic information")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 1, 2), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(60);

        scene.world().hideSection(util.select().position(2, 1, 2), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.world().showSection(smallCog, EnumFacing.WEST);
        scene.idle(5);
        scene.world().showSection(fullBoard, EnumFacing.NORTH);
        scene.idle(25);

        Vec3d target = util.vector().of(3.5, 2.75, 3.25);
        scene.overlay().showControls(target, Pointing.RIGHT, 60).withItem(AllBlocks.DISPLAY_LINK.stack())
            .rightClick();
        scene.idle(6);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, link, new AxisAlignedBB(board).expand(-2, -1, 0)
            .grow(-0, -0, -3 / 16f), 60);
        scene.idle(35);
        scene.overlay().showText(70)
            .text("First, right-click the target display...")
            .pointAt(target.add(-1, 0, 0))
            .colored(PonderPalette.OUTPUT)
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(60);

        scene.world().showSection(depot, EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(link, EnumFacing.EAST);
        scene.idle(20);
        scene.overlay().showOutlineWithText(depot, 70)
            .text("...then attach it to the block to read from")
            .pointAt(util.vector().centerOf(linkPos))
            .colored(PonderPalette.INPUT)
            .placeNearTarget();
        scene.idle(60);

        ItemStack item = AllItems.PROPELLER.stack();
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.idle(20);

        scene.overlay().showControls(util.vector().topOf(linkPos), Pointing.DOWN, 60).rightClick();
        scene.idle(20);
        scene.overlay().showText(80)
            .text("Open the Interface to select and configure what is sent")
            .pointAt(util.vector().centerOf(linkPos))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(80);
        scene.effects().indicateSuccess(linkPos);
        scene.world().setDisplayBoardText(board, 1, item.getDisplayName());
        scene.world().flashDisplayLink(linkPos);
        scene.idle(50);

        scene.world().removeItemsFromBelt(depotPos);
        item = AllItems.BLAZE_CAKE.stack();
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.world().setDisplayBoardText(board, 1, item.getDisplayName());
        scene.world().flashDisplayLink(linkPos);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("The display will now receive information from the link")
            .pointAt(target.add(-2.45f, -.5f, 0))
            .attachKeyFrame()
            .placeNearTarget();

        scene.idle(30);
        scene.world().removeItemsFromBelt(depotPos);
        item = AllBlocks.DISPLAY_BOARD.stack();
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.world().setDisplayBoardText(board, 1, item.getDisplayName());
        scene.world().flashDisplayLink(linkPos);
        scene.idle(50);

        scene.world().hideSection(depot, EnumFacing.SOUTH);
        scene.idle(5);
        scene.world().setDisplayBoardText(board, 1, "");
        scene.world().flashDisplayLink(linkPos);
        scene.idle(5);
        ElementLink<WorldSectionElement> dirtElement = scene.world().showIndependentSection(dirt, EnumFacing.SOUTH);
        scene.world().moveSection(dirtElement, util.vector().of(0, -4, 0), 0);

        scene.idle(25);
        scene.overlay().showOutlineWithText(depot, 50)
            .text("Not every block can act as a source")
            .pointAt(util.vector().topOf(depotPos))
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .placeNearTarget();
        scene.idle(60);
        scene.world().hideIndependentSection(dirtElement, EnumFacing.SOUTH);
        scene.idle(10);

        ElementLink<WorldSectionElement> stressElement = scene.world().showIndependentSection(stresso, EnumFacing.SOUTH);
        scene.world().moveSection(stressElement, util.vector().of(0, -2, 0), 0);
        scene.idle(10);
        scene.world().setDisplayBoardText(board, 1,
            Refs.Text.literal(1024 + " ").append(Refs.tr("generic.unit.stress")));
        scene.world().flashDisplayLink(linkPos);
        scene.idle(40);
        scene.world().hideIndependentSection(stressElement, EnumFacing.SOUTH);
        scene.idle(10);

        ElementLink<WorldSectionElement> chestElement = scene.world().showIndependentSection(content, EnumFacing.SOUTH);
        scene.world().moveSection(chestElement, util.vector().of(0, -3, 0), 0);
        scene.idle(10);
        scene.world().setDisplayBoardText(board, 1,
            Refs.Text.literal(418 + " ").append(Refs.stack(Items.DEEPSLATE).getDisplayName()));
        scene.world().setDisplayBoardText(board, 2, Refs.Text.literal(14 + " ").append(AllBlocks.COGWHEEL.stack()
            .getDisplayName()));
        scene.world().flashDisplayLink(linkPos);
        scene.idle(40);
        scene.world().hideIndependentSection(chestElement, EnumFacing.SOUTH);
        scene.idle(10);

        scene.overlay().showText(90)
            .text("Each compatible block provides unique information")
            .pointAt(util.vector().topOf(depotPos))
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .placeNearTarget();

        ElementLink<WorldSectionElement> cuckooElement = scene.world().showIndependentSection(cuckoo, EnumFacing.SOUTH);
        scene.world().moveSection(cuckooElement, util.vector().of(0, -1, 0), 0);
        scene.idle(10);
        scene.world().setDisplayBoardText(board, 1,
            Refs.Text.literal("6:00 ").append(Refs.tr("generic.daytime.pm")));
        scene.world().setDisplayBoardText(board, 2, "");
        scene.world().flashDisplayLink(linkPos);
        scene.idle(90);

        scene.world().hideSection(fullBoard, EnumFacing.SOUTH);
        scene.world().hideSection(largeCog, EnumFacing.DOWN);
        scene.world().hideSection(smallCog, EnumFacing.EAST);
        scene.idle(10);

        ElementLink<WorldSectionElement> signElement = scene.world().showIndependentSection(sign, EnumFacing.SOUTH);
        scene.world().moveSection(signElement, util.vector().of(0, 0, -1), 0);
        scene.idle(10);
        scene.world().flashDisplayLink(linkPos);
        scene.idle(5);
        scene.world().hideIndependentSection(signElement, EnumFacing.SOUTH);
        scene.idle(10);

        ElementLink<WorldSectionElement> lecternElement = scene.world().showIndependentSection(lectern, EnumFacing.SOUTH);
        scene.world().moveSection(lecternElement, util.vector().of(0, -1, -1), 0);
        scene.idle(10);
        scene.world().flashDisplayLink(linkPos);
        scene.idle(5);
        scene.world().hideIndependentSection(lecternElement, EnumFacing.SOUTH);
        scene.idle(10);

        scene.overlay().showText(90)
            .text("The Display Link can work with several different displays")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 3), EnumFacing.WEST))
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .placeNearTarget();

        ElementLink<WorldSectionElement> nixieElement = scene.world().showIndependentSection(nixies, EnumFacing.SOUTH);
        scene.world().moveSection(nixieElement, util.vector().of(0, -2, -1), 0);
        scene.idle(10);
        scene.world().flashDisplayLink(linkPos);
        scene.idle(60);
    }

    public static void board(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("display_board", "Using Display Boards");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();

        Selection largeCog = util.select().position(5, 0, 1);
        Selection cogs = util.select().fromTo(4, 1, 1, 4, 1, 3);
        BlockPos depotPos = util.grid().at(3, 1, 1);
        Selection depot = util.select().position(3, 1, 1);
        BlockPos linkPos = util.grid().at(2, 1, 1);
        Selection link = util.select().position(linkPos);
        BlockPos board = util.grid().at(3, 2, 3);
        Selection fullBoard = util.select().fromTo(3, 2, 3, 1, 1, 3);

        scene.world().setKineticSpeed(fullBoard, 0);
        scene.idle(15);

        for (int y = 1; y <= 2; y++) {
            for (int x = 3; x >= 1; x--) {
                scene.world().showSection(util.select().position(x, y, 3), EnumFacing.DOWN);
                scene.idle(2);
            }
            scene.idle(2);
        }

        scene.idle(10);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("Display Boards are a scalable alternative to the sign")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 3), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(80);

        scene.rotateCameraY(60);
        scene.idle(20);
        scene.world().showSection(cogs, EnumFacing.DOWN);
        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.idle(10);
        scene.world().setKineticSpeed(fullBoard, 32);
        scene.world().multiplyKineticSpeed(util.select().position(3, 1, 3), -1);
        scene.world().multiplyKineticSpeed(util.select().position(2, 2, 3), -1);
        scene.world().multiplyKineticSpeed(util.select().position(1, 1, 3), -1);

        scene.overlay().showText(50)
            .text("They require Rotational Force to operate")
            .pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), EnumFacing.EAST))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(40);
        scene.rotateCameraY(-60);
        scene.idle(20);

        Vec3d target = util.vector().of(3.95, 2.75, 3.25);
        ItemStack clipboard = AllBlocks.CLIPBOARD.stack();
        scene.overlay().showControls(target, Pointing.RIGHT, 40).withItem(clipboard)
            .rightClick();
        scene.idle(6);
        scene.world().setDisplayBoardText(board, 0, Refs.Text.literal("Create"));
        scene.idle(25);

        scene.overlay().showText(50)
            .text("Static text can be applied using written Clipboards")
            .pointAt(target.add(-2, 0, 0))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(depot, EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(link, EnumFacing.EAST);
        scene.idle(15);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, depot, new AxisAlignedBB(linkPos).contract(-.5f, 0, 0), 60);
        scene.idle(5);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, link, new AxisAlignedBB(board).expand(-2, -1, 0)
            .grow(-0, -0, -3 / 16f), 60);
        scene.idle(20);

        scene.overlay().showText(70)
            .text("And dynamic text through the use of Display Links")
            .pointAt(target.add(-2, 0, 0))
            .attachKeyFrame()
            .colored(PonderPalette.OUTPUT)
            .placeNearTarget();
        scene.idle(50);

        ItemStack item = AllItems.PROPELLER.stack();
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.world().setDisplayBoardText(board, 1, item.getDisplayName());
        scene.world().flashDisplayLink(linkPos);
        scene.idle(50);

        scene.world().removeItemsFromBelt(depotPos);
        item = AllItems.BLAZE_CAKE.stack();
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.world().setDisplayBoardText(board, 1, item.getDisplayName());
        scene.world().flashDisplayLink(linkPos);
        scene.idle(50);

        scene.world().removeItemsFromBelt(depotPos);
        item = AllBlocks.DISPLAY_BOARD.stack();
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.world().setDisplayBoardText(board, 1, item.getDisplayName());
        scene.world().flashDisplayLink(linkPos);
        scene.idle(50);

        scene.overlay().showControls(target, Pointing.RIGHT, 40).withItem(Refs.stack(Items.PINK_DYE))
            .rightClick();
        scene.idle(6);
        scene.world().dyeDisplayBoard(board, 0, EnumDyeColor.PINK);
        scene.idle(25);

        scene.overlay().showText(70)
            .text("Dyes can be applied to individual lines of the board")
            .pointAt(target.add(-2, 0, 0))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(25);

        scene.overlay().showControls(target.add(0, -.5f, 0), Pointing.RIGHT, 40).withItem(Refs.stack(Items.LIME_DYE))
            .rightClick();
        scene.idle(6);
        scene.world().dyeDisplayBoard(board, 1, EnumDyeColor.LIME);
        scene.idle(55);

        scene.overlay().showControls(target, Pointing.RIGHT, 40).rightClick();
        scene.idle(6);
        scene.world().setDisplayBoardText(board, 0, "");
        scene.idle(25);

        scene.overlay().showText(70)
            .text("Lines can be reset by clicking them with an empty hand")
            .pointAt(target.add(-2, 0, 0))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(40);

    }

    public static void redstone(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("display_link_redstone", "Redstone Control");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();

        BlockPos depotPos = util.grid().at(3, 1, 1);
        Selection depot = util.select().position(3, 1, 1);
        BlockPos linkPos = util.grid().at(2, 1, 1);
        Selection link = util.select().position(linkPos);
        BlockPos board = util.grid().at(3, 2, 3);
        Selection fullBoard = util.select().fromTo(3, 2, 3, 1, 1, 3);
        Selection largeCog = util.select().position(3, 0, 5);
        Selection smallCog = util.select().fromTo(4, 1, 5, 4, 1, 3);
        Selection redstone = util.select().fromTo(1, 1, 1, 0, 1, 1);
        BlockPos leverPos = util.grid().at(0, 1, 1);

        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.world().showSection(smallCog, EnumFacing.WEST);
        scene.idle(5);
        scene.world().showSection(fullBoard, EnumFacing.NORTH);
        scene.idle(25);

        Vec3d target = util.vector().of(3.5, 2.75, 3.25);
        scene.world().showSection(depot, EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(link, EnumFacing.EAST);
        scene.idle(10);
        scene.world().flashDisplayLink(linkPos);
        scene.world().setDisplayBoardText(board, 1, Refs.stack(Items.CALCITE).getDisplayName());
        scene.idle(10);
        scene.world().showSection(redstone, EnumFacing.EAST);
        scene.idle(20);
        scene.world().toggleRedstonePower(redstone);
        scene.world().toggleRedstonePower(link);
        scene.effects().indicateRedstone(leverPos);

        scene.idle(20);
        scene.overlay().showText(80)
            .colored(PonderPalette.RED)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(linkPos))
            .placeNearTarget()
            .text("When powered by Redstone, Display Links stop sending updates");

        scene.idle(50);
        scene.world().removeItemsFromBelt(depotPos);
        ItemStack item = Refs.stack(Items.AMETHYST_BLOCK);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.idle(20);

        scene.idle(30);
        scene.world().removeItemsFromBelt(depotPos);
        item = Refs.stack(Items.GOLD_BLOCK);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.SOUTH, item);
        scene.idle(50);

        scene.world().toggleRedstonePower(redstone);
        scene.world().toggleRedstonePower(link);
        scene.effects().indicateRedstone(leverPos);
        scene.idle(1);
        scene.world().flashDisplayLink(linkPos);
        scene.world().setDisplayBoardText(board, 1, item.getDisplayName());

        scene.idle(15);
        scene.overlay().showText(100)
            .colored(PonderPalette.GREEN)
            .attachKeyFrame()
            .pointAt(target.add(-2.45, -0.5, 0))
            .placeNearTarget()
            .text("Once unpowered, the Timer is reset and new info is sent immediately");
        scene.idle(100);

        scene.world().hideSection(depot, EnumFacing.SOUTH);
        scene.world().setBlock(util.grid().at(4, 1, 0), Blocks.REDSTONE_BLOCK.block(), false);
        scene.idle(10);
        ElementLink<WorldSectionElement> redstoneBlock =
            scene.world().showIndependentSection(util.select().position(4, 1, 0), EnumFacing.SOUTH);
        scene.world().moveSection(redstoneBlock, util.vector().of(-1, 0, 1), 0);
        scene.idle(10);
        scene.world().flashDisplayLink(linkPos);
        scene.world().setDisplayBoardText(board, 1, "");
        scene.idle(25);

        scene.overlay().showOutlineWithText(depot, 80)
            .colored(PonderPalette.RED)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(linkPos))
            .placeNearTarget()
            .text("Signals emitted from the source do not affect the Link");
        scene.idle(70);

    }

}
