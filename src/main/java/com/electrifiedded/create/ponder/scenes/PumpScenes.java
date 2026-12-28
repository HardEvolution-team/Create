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

public class PumpScenes {

    public static void flow(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_pump_flow", "Fluid Transportation using Mechanical Pumps");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.world().multiplyKineticSpeed(util.select().everywhere(), -1);
        scene.idle(5);

        BlockPos pumpPos = util.grid().at(2, 1, 1);
        Selection tank1 = util.select().fromTo(0, 2, 3, 0, 1, 3);
        Selection tank2 = util.select().fromTo(4, 2, 3, 4, 1, 3);
        Selection pipes = util.select().fromTo(3, 1, 3, 1, 1, 1);
        Selection largeCog = util.select().position(5, 0, 1);
        Selection kinetics = util.select().fromTo(5, 1, 0, 2, 1, 0);
        BlockPos leverPos = util.grid().at(4, 2, 0);
        Selection pump = util.select().position(pumpPos);

        scene.world().setBlock(pumpPos, AllBlocks.FLUID_PIPE.get()
            .getAxisState(EnumFacing.Axis.X), false);

        scene.world().showSection(tank1, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(tank2, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(pipes, EnumFacing.NORTH);
        scene.idle(15);

        scene.world().destroyBlock(pumpPos);
        scene.world().restoreBlocks(pump);
        scene.world().modifyBlock(pumpPos, s -> s.setValue(P.FACING, s.getValue(P.FACING).getOpposite()), false);
        scene.world().setKineticSpeed(pump, 0);

        scene.idle(15);

        scene.overlay().showText(60)
            .text("Mechanical Pumps govern the flow of their attached pipe networks")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(pumpPos));

        scene.idle(70);
        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(kinetics, EnumFacing.SOUTH);
        scene.world().showSection(util.select().position(leverPos), EnumFacing.SOUTH);
        scene.idle(10);
        scene.world().setKineticSpeed(pump, 64);
        scene.world().propagatePipeChange(pumpPos);
        scene.effects().rotationDirectionIndicator(pumpPos.north());
        scene.idle(15);

        scene.overlay().showText(60)
            .text("Their arrow indicates the direction of flow")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(pumpPos)
                .subtract(0.5f, 0.125f, 0));

        AxisAlignedBB bb1 = new AxisAlignedBB(Vec3d.ZERO, Vec3d.ZERO).grow(.25, .25, 0)
            .offset(0, 0, .25);
        AxisAlignedBB bb2 = new AxisAlignedBB(Vec3d.ZERO, Vec3d.ZERO).grow(.25, .25, 1.25);
        scene.idle(65);

        Object in = new Object();
        Object out = new Object();

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, in, bb1.offset(util.vector().centerOf(3, 1, 3)), 3);
        scene.idle(2);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, in, bb2.offset(util.vector().centerOf(3, 1, 2)), 50);
        scene.idle(10);

        scene.overlay().showText(50)
            .text("The network behind is now pulling fluids...")
            .attachKeyFrame()
            .placeNearTarget()
            .colored(PonderPalette.INPUT)
            .pointAt(util.vector().centerOf(3, 1, 2));

        scene.idle(60);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, out, bb1.offset(util.vector().centerOf(1, 1, 1)
            .add(0, 0, -.5)), 3);
        scene.idle(2);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, out, bb2.offset(util.vector().centerOf(1, 1, 2)), 50);
        scene.idle(10);

        scene.overlay().showText(50)
            .text("...while the network in front is transferring it outward")
            .placeNearTarget()
            .colored(PonderPalette.OUTPUT)
            .pointAt(util.vector().centerOf(1, 1, 2));

        scene.idle(70);
        scene.world().toggleRedstonePower(util.select().fromTo(4, 2, 0, 4, 1, 0));
        scene.effects().indicateRedstone(leverPos);
        scene.world().multiplyKineticSpeed(util.select().fromTo(3, 1, 0, 2, 1, 1), -1);
        scene.effects().rotationDirectionIndicator(pumpPos.north());
        scene.world().propagatePipeChange(pumpPos);
        scene.idle(15);

        scene.overlay().showText(60)
            .text("The pumps direction is unaffected by the input rotation")
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .attachKeyFrame()
            .pointAt(util.vector().topOf(pumpPos)
                .subtract(0.5f, 0.125f, 0));

        scene.idle(25);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, in, new AxisAlignedBB(leverPos.down()), 30);
        scene.idle(45);

        scene.overlay().showControls(util.vector().topOf(pumpPos), Pointing.DOWN, 40).rightClick()
            .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().modifyBlock(pumpPos, s -> s.setValue(P.FACING, EnumFacing.EAST), true);
        scene.overlay().showText(70)
            .attachKeyFrame()
            .pointAt(util.vector().centerOf(2, 1, 1))
            .placeNearTarget()
            .text("Instead, a Wrench can be used to reverse the direction");
        scene.world().propagatePipeChange(pumpPos);
        scene.idle(40);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, in, bb1.offset(util.vector().centerOf(3, 1, 3)), 3);
        scene.idle(2);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, in, bb2.offset(util.vector().centerOf(3, 1, 2)), 30);
        scene.idle(15);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, out, bb1.offset(util.vector().centerOf(1, 1, 1)
            .add(0, 0, -.5)), 3);
        scene.idle(2);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, out, bb2.offset(util.vector().centerOf(1, 1, 2)), 30);
        scene.idle(25);

    }

    public static void speed(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("mechanical_pump_speed", "Throughput of Mechanical Pumps");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
//        scene.world().showSection(util.select.layersFrom(1), EnumFacing.DOWN);

        Selection largeCog = util.select().position(5, 0, 3);
        Selection cogs = util.select().fromTo(5, 1, 4, 2, 1, 4)
            .add(util.select().position(2, 1, 3));
        BlockPos pumpPos = util.grid().at(2, 1, 2);
        Selection pump = util.select().position(pumpPos);
        Selection tank1 = util.select().fromTo(4, 1, 2, 4, 2, 2);
        Selection tank2 = util.select().fromTo(0, 1, 2, 0, 2, 2);
        Selection megapipe1 = util.select().fromTo(0, 3, 5, 1, 4, 2);
        Selection megapipe2 = util.select().fromTo(3, 3, 1, 5, 6, 2);

        scene.world().modifyBlock(pumpPos, s -> s.setValue(P.FACING, EnumFacing.WEST), false);
        scene.world().modifyBlockEntity(util.grid().at(0, 1, 2), BE.FluidTank, be -> be.getTankInventory()
            .drain(3000, true));
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 0.125f);

        BlockPos east = pumpPos.east();
        scene.world().setBlock(east, Blocks.AIR.block(), false);
        scene.world().setBlock(east, AllBlocks.GLASS_FLUID_PIPE.block()
            .setValue(P.AXIS, EnumFacing.Axis.X), false);

        scene.world().setBlock(pumpPos.south(), AllBlocks.COGWHEEL.block()
            .setValue(P.AXIS, EnumFacing.Axis.X), false);
        Selection southPump = util.select().position(pumpPos.south());
        scene.world().setKineticSpeed(southPump, 4);

        scene.world().setKineticSpeed(pump, 0);
        scene.world().showSection(pump, EnumFacing.DOWN);
        scene.idle(10);
        ElementLink<WorldSectionElement> mp1 = scene.world().showIndependentSection(megapipe1, EnumFacing.EAST);
        scene.world().moveSection(mp1, util.vector().of(0, -3, 0), 0);
        scene.idle(5);
        ElementLink<WorldSectionElement> mp2 = scene.world().showIndependentSection(megapipe2, EnumFacing.WEST);
        scene.world().moveSection(mp2, util.vector().of(0, -3, 0), 0);
        scene.idle(15);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(pumpPos))
            .placeNearTarget()
            .text("Regardless of speed, Mechanical Pumps affect pipes connected up to 16 blocks away");
        scene.idle(75);

        scene.world().hideIndependentSection(mp1, EnumFacing.WEST);
        scene.idle(5);
        scene.world().hideIndependentSection(mp2, EnumFacing.EAST);
        scene.idle(15);

        scene.world().showSection(tank1, EnumFacing.DOWN);
        scene.idle(2);
        scene.world().showSection(util.select().position(east), EnumFacing.DOWN);
        scene.idle(5);
        BlockPos west = pumpPos.west();
        scene.world().showSection(util.select().position(west), EnumFacing.DOWN);
        scene.idle(2);
        scene.world().showSection(tank2, EnumFacing.DOWN);
        scene.idle(5);

        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.world().showSection(cogs, EnumFacing.SOUTH);
        scene.idle(10);
        scene.world().setKineticSpeed(util.select().position(pumpPos), -4);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.world().propagatePipeChange(pumpPos);
        scene.idle(40);

        scene.world().multiplyKineticSpeed(util.select().everywhere(), 8);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.world().propagatePipeChange(pumpPos);
        scene.idle(20);

        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(pumpPos))
            .placeNearTarget()
            .text("Speeding up the input rotation changes the speed of flow propagation...");
        scene.idle(70);

        scene.overlay().showText(50)
            .pointAt(util.vector().blockSurface(util.grid().at(0, 1, 2), EnumFacing.WEST))
            .placeNearTarget()
            .text("...and the speed at which fluids are transferred");
        scene.idle(60);

        PonderBlock pipeState = AllBlocks.FLUID_PIPE.block()
            .setValue(P.DOWN, false)
            .setValue(P.UP, false);
        scene.world().setKineticSpeed(util.select().everywhere(), 0);
        scene.idle(10);

        scene.world().setBlock(east, pipeState, true);
        scene.world().setBlock(west, pipeState, true);

        scene.world().setBlock(east.north(), pipeState.setValue(P.NORTH, false)
            .setValue(P.EAST, false), false);
        scene.world().setBlock(east.south(), pipeState.setValue(P.SOUTH, false)
            .setValue(P.EAST, false), false);
        scene.world().showSection(util.select().position(east.north()), EnumFacing.DOWN);
        scene.world().showSection(util.select().position(east.south()), EnumFacing.DOWN);
        Selection northPump = util.select().position(pumpPos.north());

        scene.world().setBlock(west.north(), pipeState.setValue(P.NORTH, false)
            .setValue(P.WEST, false), false);
        scene.world().setBlock(west.south(), pipeState.setValue(P.SOUTH, false)
            .setValue(P.WEST, false), false);
        scene.world().showSection(util.select().position(west.north()), EnumFacing.DOWN);
        scene.world().showSection(util.select().position(west.south()), EnumFacing.DOWN);

        scene.world().restoreBlocks(southPump);
        scene.world().modifyBlock(pumpPos.south(), s -> s.setValue(P.FACING, EnumFacing.WEST), true);
        scene.world().setKineticSpeed(util.select().everywhere(), 0);
        scene.world().showSection(northPump, EnumFacing.DOWN);
        scene.world().modifyBlock(pumpPos.north(), s -> s.setValue(P.FACING, EnumFacing.EAST), false);
        scene.idle(4);

        scene.world().setKineticSpeed(util.select().everywhere(), -16);
        scene.world().setKineticSpeed(northPump, 16);
        scene.world().setKineticSpeed(southPump, 16);
        scene.world().setKineticSpeed(largeCog, 8);
        scene.idle(20);

        scene.overlay().showOutlineWithText(util.select().fromTo(2, 1, 1, 2, 1, 3), 60)
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .pointAt(util.vector().topOf(pumpPos))
            .placeNearTarget()
            .text("Pumps can combine their throughputs within shared pipe networks");
        scene.idle(70);

        scene.idle(30);
        scene.overlay().showControls(util.vector().topOf(pumpPos.north()), Pointing.DOWN, 30).rightClick()
                .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().modifyBlock(pumpPos.north(), s -> s.setValue(P.FACING, EnumFacing.WEST), true);
        scene.idle(30);

        scene.overlay().showText(70)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(pumpPos.north())
                .subtract(0.5f, 0.125f, 0))
            .placeNearTarget()
            .text("Ensure that all of them are facing in the same direction");
        scene.idle(40);

        scene.world().multiplyKineticSpeed(util.select().everywhere(), 4);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.effects().rotationSpeedIndicator(pumpPos.north());
        scene.effects().rotationSpeedIndicator(pumpPos.south());
        scene.world().propagatePipeChange(pumpPos);
        scene.world().propagatePipeChange(pumpPos.north());
        scene.world().propagatePipeChange(pumpPos.south());
        scene.idle(100);

        scene.world().multiplyKineticSpeed(util.select().everywhere(), -1);
        scene.effects().rotationSpeedIndicator(pumpPos);
        scene.effects().rotationSpeedIndicator(pumpPos.north());
        scene.effects().rotationSpeedIndicator(pumpPos.south());
        scene.world().propagatePipeChange(pumpPos);
        scene.world().propagatePipeChange(pumpPos.north());
        scene.world().propagatePipeChange(pumpPos.south());
    }

}
