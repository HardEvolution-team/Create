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

public class CrafterScenes {

    public static void setup(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_crafter", "Setting up Mechanical Crafters");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.world().modifyKineticSpeed(util.select().everywhere(), f -> 1.5f * f);

        Selection redstone = util.select().fromTo(3, 1, 0, 3, 1, 1);
        Selection kinetics = util.select().fromTo(4, 1, 2, 4, 1, 5);
        BlockPos depotPos = util.grid().at(0, 1, 2);
        Selection crafters = util.select().fromTo(1, 1, 2, 3, 3, 2);

        scene.world().modifyBlocks(crafters, s -> s.setValue(P.POINTING, Pointing.DOWN), false);
        scene.world().setKineticSpeed(crafters, 0);

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                scene.world().showSection(util.select().position(y == 1 ? x + 1 : 3 - x, y + 1, 2), EnumFacing.DOWN);
                scene.idle(2);
            }
        }

        scene.overlay().showText(70)
            .text("An array of Mechanical Crafters can be used to automate any Crafting Recipe")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 2), EnumFacing.WEST))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH), Pointing.RIGHT, 40)
                .rightClick()
                .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().cycleBlockProperty(util.grid().at(2, 3, 2), P.POINTING);
        scene.idle(10);
        scene.overlay().showText(50)
            .text("Using a Wrench, the Crafters' paths can be arranged")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(60);

        BlockPos[] positions = new BlockPos[] { util.grid().at(3, 1, 2), util.grid().at(2, 1, 2), util.grid().at(1, 1, 2) };

        for (BlockPos pos : positions) {
            scene.overlay().showControls(util.vector().blockSurface(pos, EnumFacing.NORTH), Pointing.RIGHT, 10).rightClick()
                    .withItem(AllItems.WRENCH.stack());
            scene.idle(7);
            scene.world().cycleBlockProperty(pos, P.POINTING);
            scene.idle(15);
        }

        scene.overlay().showText(100)
            .text("For a valid setup, all paths have to converge into one exit at any side")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.WEST)
                .add(0, 0, -.5f))
            .colored(PonderPalette.GREEN)
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(60);

        Collection<Refs.Couple<BlockPos>> couples =
            Arrays.asList(Refs.Couple.create(util.grid().at(3, 3, 2), util.grid().at(3, 2, 2)),
                Refs.Couple.create(util.grid().at(3, 2, 2), util.grid().at(3, 1, 2)),
                Refs.Couple.create(util.grid().at(2, 3, 2), util.grid().at(1, 3, 2)),
                Refs.Couple.create(util.grid().at(3, 1, 2), util.grid().at(2, 1, 2)),
                Refs.Couple.create(util.grid().at(1, 3, 2), util.grid().at(1, 2, 2)),
                Refs.Couple.create(util.grid().at(2, 2, 2), util.grid().at(2, 1, 2)),
                Refs.Couple.create(util.grid().at(1, 2, 2), util.grid().at(1, 1, 2)),
                Refs.Couple.create(util.grid().at(2, 1, 2), util.grid().at(1, 1, 2)),
                Refs.Couple.create(util.grid().at(1, 1, 2), util.grid().at(0, 1, 2)));

        for (Refs.Couple<BlockPos> c : couples) {
            scene.idle(5);
            Vec3d p1 = util.vector().blockSurface(c.getFirst(), EnumFacing.NORTH)
                .add(0, 0, -0.125);
            Vec3d p2 = util.vector().blockSurface(c.getSecond(), EnumFacing.NORTH)
                .add(0, 0, -0.125);
            AxisAlignedBB point = new AxisAlignedBB(p1, p1);
            AxisAlignedBB line = new AxisAlignedBB(p1, p2);
            scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, p1, point, 2);
            scene.idle(1);
            scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, p1, line, 30);
        }

        scene.world().showSection(util.select().position(depotPos), EnumFacing.EAST);
        scene.idle(20);
        scene.overlay().showText(60)
            .text("The outputs will be placed into the inventory at the exit")
            .pointAt(util.vector().blockSurface(util.grid().at(0, 1, 2), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(70);

        scene.rotateCameraY(60);
        scene.idle(20);
        scene.world().showSection(kinetics, EnumFacing.NORTH);
        scene.overlay().showText(60)
            .text("Mechanical Crafters require Rotational Force to operate")
            .pointAt(util.vector().blockSurface(util.grid().at(4, 1, 2), EnumFacing.NORTH))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(8);
        scene.world().setKineticSpeed(crafters, -48);
        scene.world().multiplyKineticSpeed(util.select().position(3, 2, 2)
            .add(util.select().position(2, 3, 2))
            .add(util.select().position(1, 2, 2))
            .add(util.select().position(2, 1, 2)), -1);
        scene.idle(55);
        scene.rotateCameraY(-60);

        scene.idle(40);
        ItemStack planks = Refs.stack(Items.OAK_PLANKS);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(1, 3, 2), EnumFacing.NORTH), Pointing.RIGHT, 40)
                .rightClick()
                .withItem(planks);
        scene.idle(7);
        TileKind type = BE.MechanicalCrafter;
        scene.world().modifyBlockEntity(util.grid().at(1, 3, 2), type, mct -> mct.getInventory()
            .insertItem(0, planks.copy(), false));

        scene.idle(10);
        scene.overlay().showText(50)
            .text("Right-Click the front to insert Items manually")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 3, 2), EnumFacing.NORTH))
            .attachKeyFrame()
            .placeNearTarget();
        scene.idle(60);

        ItemStack redstoneDust = Refs.stack(Items.REDSTONE);
        ItemStack iron = Refs.stack(Items.IRON_INGOT);
        ItemStack cobble = Refs.stack(Items.COBBLESTONE);

        scene.world().setCraftingResult(util.grid().at(1, 1, 2), Refs.stack(Items.PISTON));

        scene.world().modifyBlockEntity(util.grid().at(2, 3, 2), type, mct -> mct.getInventory()
            .insertItem(0, planks.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(3, 3, 2), type, mct -> mct.getInventory()
            .insertItem(0, planks.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(3, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, cobble.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(2, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(1, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, cobble.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(1, 1, 2), type, mct -> mct.getInventory()
            .insertItem(0, cobble.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(2, 1, 2), type, mct -> mct.getInventory()
            .insertItem(0, redstoneDust.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(3, 1, 2), type, mct -> mct.getInventory()
            .insertItem(0, cobble.copy(), false));

        scene.overlay().showText(80)
            .attachKeyFrame()
            .text("Once every slot of a path contains an Item, the crafting process will begin")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 3, 2), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(180);

        scene.world().removeItemsFromBelt(depotPos);

        ItemStack stick = Refs.stack(Items.STICK);

        scene.world().setCraftingResult(util.grid().at(1, 1, 2), Refs.stack(Items.IRON_PICKAXE));

        scene.world().modifyBlockEntity(util.grid().at(1, 3, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        scene.idle(2);
        scene.world().modifyBlockEntity(util.grid().at(2, 3, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        scene.idle(2);
        scene.world().modifyBlockEntity(util.grid().at(3, 3, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        scene.idle(2);
        scene.world().modifyBlockEntity(util.grid().at(2, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, stick.copy(), false));
        scene.idle(2);
        scene.world().modifyBlockEntity(util.grid().at(2, 1, 2), type, mct -> mct.getInventory()
            .insertItem(0, stick.copy(), false));
        scene.world().showSection(redstone, EnumFacing.SOUTH);
        scene.idle(10);

        scene.overlay().showText(90)
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .text("For recipes not fully occupying the crafter setup, the start can be forced using a Redstone Pulse")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 2), EnumFacing.NORTH))
            .placeNearTarget();
        scene.idle(100);
        scene.effects().indicateRedstone(util.grid().at(3, 1, 0));
        scene.world().toggleRedstonePower(redstone);
        scene.idle(20);
        scene.world().toggleRedstonePower(redstone);
    }

    public static void connect(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_crafter_connect", "Connecting Inventories of Crafters");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 2; x++) {
                scene.world().showSection(util.select().position(y == 1 ? x + 1 : 2 - x, y + 1, 2), EnumFacing.DOWN);
                scene.idle(2);
            }
        }

        TileKind type = BE.MechanicalCrafter;
        BlockPos depotPos = util.grid().at(0, 1, 2);
        Selection funnel = util.select().fromTo(4, 1, 5, 4, 1, 2)
            .add(util.select().fromTo(3, 2, 2, 3, 1, 2));
        Selection kinetics = util.select().position(3, 3, 2)
            .add(util.select().fromTo(3, 3, 3, 3, 1, 3));
        scene.idle(5);

        scene.world().showSection(kinetics, EnumFacing.NORTH);
        scene.idle(5);
        scene.world().showSection(util.select().position(depotPos), EnumFacing.EAST);
        scene.idle(10);
        scene.world().showSection(funnel, EnumFacing.WEST);
        scene.rotateCameraY(60);
        ItemStack planks = Refs.stack(Items.OAK_PLANKS);
        scene.world().createItemOnBelt(util.grid().at(4, 1, 2), EnumFacing.EAST, planks.copy());
        scene.idle(22);

        scene.world().modifyBlockEntity(util.grid().at(2, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, planks.copy(), false));
        scene.world().removeItemsFromBelt(util.grid().at(3, 1, 2));
        scene.world().flapFunnel(util.grid().at(3, 2, 2), false);

        scene.overlay().showOutlineWithText(util.select().position(2, 2, 2), 70)
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH))
            .text("Items can be inserted to Crafters automatically");
        scene.idle(80);

        scene.rotateCameraY(-60 - 90 - 30);
        scene.idle(40);

        Vec3d v = util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.WEST);
        AxisAlignedBB bb = new AxisAlignedBB(v, v).grow(.125f, .5, .5);
        v = v.add(0, 0, .5);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, new Object(), bb, 45);
        scene.overlay().showControls(v, Pointing.LEFT, 40).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().connectCrafterInvs(util.grid().at(2, 2, 2), util.grid().at(1, 2, 2));
        scene.idle(40);
        scene.overlay().showOutlineWithText(util.select().fromTo(2, 2, 2, 1, 2, 2), 70)
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(v)
            .text("Using the Wrench at their backs, Mechanical Crafter inputs can be combined");
        scene.idle(80);
        scene.overlay().showControls(v.add(0, 1, 0), Pointing.LEFT, 20).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().connectCrafterInvs(util.grid().at(2, 3, 2), util.grid().at(1, 3, 2));
        scene.idle(20);
        scene.overlay().showControls(v.add(0, -1, 0), Pointing.LEFT, 20).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().connectCrafterInvs(util.grid().at(2, 1, 2), util.grid().at(1, 1, 2));
        scene.idle(20);
        scene.overlay().showControls(v.add(.5, -.5, 0), Pointing.LEFT, 20).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().connectCrafterInvs(util.grid().at(2, 1, 2), util.grid().at(2, 2, 2));
        scene.idle(10);
        scene.overlay().showControls(v.add(.5, .5, 0), Pointing.LEFT, 20).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().connectCrafterInvs(util.grid().at(2, 2, 2), util.grid().at(2, 3, 2));
        scene.idle(20);

        scene.rotateCameraY(90 + 30);
        scene.idle(40);
        scene.overlay().showOutlineWithText(util.select().fromTo(1, 1, 2, 2, 3, 2), 70)
            .attachKeyFrame()
            .placeNearTarget()
            .text("All connected Crafters can now be accessed by the same input location");
        scene.idle(60);
        scene.overlay().showControls(util.vector().centerOf(util.grid().at(4, 2, 2)), Pointing.DOWN, 40).withItem(planks);
        scene.idle(7);
        scene.world().createItemOnBelt(util.grid().at(4, 1, 2), EnumFacing.EAST, Refs.stack(planks, 16));
        scene.idle(22);

        scene.world().removeItemsFromBelt(util.grid().at(3, 1, 2));
        BlockPos[] positions = new BlockPos[] { util.grid().at(2, 3, 2), util.grid().at(1, 3, 2), util.grid().at(1, 2, 2),
            util.grid().at(2, 1, 2), util.grid().at(1, 1, 2) };

        scene.world().setCraftingResult(util.grid().at(1, 1, 2), Refs.stack(Items.OAK_DOOR, 3));
        for (BlockPos pos : positions) {
            scene.world().modifyBlockEntity(pos, type, mct -> mct.getInventory()
                .insertItem(0, planks.copy(), false));
            scene.idle(1);
        }

    }

    public static void covers(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_crafter_covers", "Covering slots of Mechanical Crafters");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);

        scene.world().setBlock(util.grid().at(2, 2, 2), Blocks.AIR.block(), false);

        Selection kinetics = util.select().fromTo(3, 1, 2, 3, 1, 5);
        scene.world().setKineticSpeed(util.select().fromTo(1, 2, 2, 3, 1, 2), 0);

        scene.world().showSection(util.select().position(3, 2, 2), EnumFacing.EAST);
        scene.idle(5);
        scene.world().showSection(util.select().position(2, 1, 2), EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(1, 2, 2), EnumFacing.WEST);
        scene.idle(5);

        ItemStack iron = Refs.stack(Items.IRON_INGOT);

        TileKind type = BE.MechanicalCrafter;
        scene.world().modifyBlockEntity(util.grid().at(3, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(2, 1, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        scene.idle(5);
        scene.world().modifyBlockEntity(util.grid().at(1, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        scene.idle(5);

        Selection emptyCrafter = util.select().position(2, 2, 2);
        scene.overlay().showOutlineWithText(emptyCrafter, 90)
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .text("Some recipes will require additional Crafters to bridge gaps in the path")
            .placeNearTarget();
        scene.idle(70);
        scene.world().restoreBlocks(emptyCrafter);
        scene.world().setCraftingResult(util.grid().at(2, 2, 2), Refs.stack(Items.BUCKET));
        scene.world().showSection(emptyCrafter, EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(2, 3, 2), EnumFacing.DOWN);
        scene.world().showSection(kinetics, EnumFacing.NORTH);
        scene.idle(5);
        scene.world().setKineticSpeed(util.select().fromTo(3, 1, 2, 1, 2, 2), -32);
        scene.world().setKineticSpeed(util.select().position(3, 1, 2)
            .add(emptyCrafter), 32);

        scene.idle(20);

        scene.overlay().showText(90)
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH))
            .text("Using Slot Covers, Crafters can be set to act as an Empty Slot in the arrangement")
            .placeNearTarget();
        scene.idle(100);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH).add(0.5, 0, 0), Pointing.RIGHT, 50).withItem(AllItems.CRAFTER_SLOT_COVER.stack())
                    .rightClick();
        scene.idle(7);
        scene.world().modifyBlockEntityNBT(emptyCrafter, type, compound -> compound.setBoolean("Cover", true));
        scene.idle(130);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.WEST), Pointing.LEFT, 40)
                .withItem(Refs.stack(Items.BUCKET));
        scene.idle(50);
        scene.world().showSection(util.select().position(4, 2, 2), EnumFacing.DOWN);

        scene.world().connectCrafterInvs(util.grid().at(3, 2, 2), util.grid().at(2, 2, 2));
        scene.idle(5);
        scene.world().connectCrafterInvs(util.grid().at(2, 1, 2), util.grid().at(2, 2, 2));
        scene.idle(5);
        scene.world().connectCrafterInvs(util.grid().at(1, 2, 2), util.grid().at(2, 2, 2));
        scene.idle(10);

        scene.overlay().showOutlineWithText(util.select().fromTo(3, 2, 2, 1, 2, 2)
            .add(util.select().position(2, 1, 2)), 80)
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH))
            .text("Shared Inputs created with the Wrench at the back can also reach across covered Crafters")
            .placeNearTarget();
        scene.idle(60);

        ElementLink<EntityElement> ingot =
            scene.world().createItemEntity(util.vector().centerOf(4, 4, 2), util.vector().of(0, 0.2, 0), iron);
        scene.idle(17);
        scene.world().modifyEntity(ingot, Entity::setDead);
        scene.world().modifyBlockEntity(util.grid().at(3, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        ingot = scene.world().createItemEntity(util.vector().centerOf(4, 4, 2), util.vector().of(0, 0.2, 0), iron);
        scene.idle(17);
        scene.world().modifyEntity(ingot, Entity::setDead);
        scene.world().modifyBlockEntity(util.grid().at(2, 1, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));
        ingot = scene.world().createItemEntity(util.vector().centerOf(4, 4, 2), util.vector().of(0, 0.2, 0), iron);
        scene.idle(17);
        scene.world().modifyEntity(ingot, Entity::setDead);
        scene.world().modifyBlockEntity(util.grid().at(1, 2, 2), type, mct -> mct.getInventory()
            .insertItem(0, iron.copy(), false));

    }

}
