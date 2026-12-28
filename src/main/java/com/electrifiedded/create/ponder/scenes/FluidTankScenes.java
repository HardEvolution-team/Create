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

public class FluidTankScenes {

    public static void storage(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Random random = new Random();

        scene.title("fluid_tank_storage", "Storing Fluids in Fluid Tanks");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        BlockPos tankPos = util.grid().at(3, 1, 2);
        Selection chocolate = util.select().fromTo(1, 5, 0, 0, 8, 1);
        Selection tank = util.select().fromTo(3, 1, 2, 3, 2, 2);
        Selection largeCog1 = util.select().position(3, 0, 5);
        Selection kinetics1 = util.select().fromTo(2, 1, 5, 2, 1, 3)
            .add(util.select().position(2, 2, 4));
        Selection largeCog2 = util.select().position(6, 0, 1);
        Selection comparatorStuff = util.select().fromTo(2, 1, 1, 2, 1, 0);
        Selection pump = util.select().position(1, 1, 3);
        BlockPos pumpPos = util.grid().at(1, 1, 3);
        Selection spoutstuff = util.select().fromTo(3, 1, 0, 5, 3, 2)
            .substract(tank);
        Selection pipe = util.select().fromTo(1, 1, 2, 1, 1, 5)
            .add(util.select().position(1, 0, 5))
            .add(util.select().position(2, 1, 2));

        ElementLink<WorldSectionElement> tankLink = scene.world().showIndependentSection(tank, EnumFacing.NORTH);
        scene.world().moveSection(tankLink, util.vector().of(0, 0, -1), 0);
        scene.idle(5);
        ElementLink<WorldSectionElement> chocLink = scene.world().showIndependentSection(chocolate, EnumFacing.NORTH);
        scene.world().moveSection(chocLink, util.vector().of(2, -4, 3), 0);
        scene.idle(10);

        scene.overlay().showOutline(PonderPalette.GREEN, chocLink, util.select().fromTo(3, 1, 3, 2, 4, 4), 40);
        scene.idle(10);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(3, 1, 2), util.vector().of(2, 1, 3), 30);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(3, 3, 2), util.vector().of(2, 5, 3), 30);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(4, 3, 2), util.vector().of(4, 5, 3), 30);
        scene.overlay().showOutline(PonderPalette.GREEN, tankLink, util.select().fromTo(3, 1, 1, 3, 2, 1), 40);
        scene.idle(10);

        scene.overlay().showText(40)
            .text("Fluid Tanks can be used to store large amounts of fluid")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(3, 2, 1), EnumFacing.WEST));
        scene.idle(50);

        scene.world().hideIndependentSection(chocLink, EnumFacing.DOWN);
        scene.idle(5);
        FluidStack content = Refs.fluid(Refs.AllFluids.CHOCOLATE
            , 16000);
        scene.world().modifyBlockEntity(tankPos, BE.FluidTank, be -> be.getTankInventory()
            .fill(content, true));
        scene.idle(25);

        scene.world().moveSection(tankLink, util.vector().of(0, 0, 1), 10);
        scene.idle(5);
        scene.world().setKineticSpeed(pump, 0);
        scene.world().showSection(pipe, EnumFacing.EAST);
        scene.world().modifyBlock(pumpPos, s -> s.setValue(P.FACING, EnumFacing.SOUTH), false);
        scene.idle(10);
        scene.world().showSection(largeCog1, EnumFacing.UP);
        scene.world().showSection(kinetics1, EnumFacing.WEST);
        scene.idle(10);
        scene.world().setBlock(util.grid().at(1, -1, 5), AllBlocks.FLUID_TANK.block(), false);
        scene.world().setKineticSpeed(pump, -32);

        scene.idle(5);
        scene.world().propagatePipeChange(pumpPos);
        scene.world().modifyBlockEntity(util.grid().at(2, 0, 5), BE.FluidTank, be -> be.getTankInventory()
            .fill(content, true));
        scene.idle(20);

        for (int i = 0; i < 4; i++) {
            scene.world().modifyBlockEntity(tankPos, BE.FluidTank, be -> be.getTankInventory()
                .drain(2000, true));
            scene.idle(5);
        }

        scene.overlay().showText(60)
            .text("Pipe networks can push and pull fluids from any side")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().centerOf(1, 1, 2));
        scene.idle(40);

        scene.world().modifyBlock(pumpPos, s -> s.setValue(P.FACING, EnumFacing.NORTH), true);
        scene.world().propagatePipeChange(pumpPos);
        for (int i = 0; i < 4; i++) {
            scene.world().modifyBlockEntity(tankPos, BE.FluidTank, be -> be.getTankInventory()
                .fill(Refs.amount(content, 2000), true));
            scene.idle(5);
        }
        scene.idle(40);

        scene.world().hideSection(largeCog1, EnumFacing.DOWN);
        scene.world().hideSection(kinetics1, EnumFacing.SOUTH);
        scene.world().hideSection(pipe, EnumFacing.WEST);
        scene.idle(10);
        scene.world().showSection(comparatorStuff, EnumFacing.SOUTH);
        scene.idle(5);
        scene.world().moveSection(tankLink, util.vector().of(-1, 0, 0), 10);
        scene.idle(10);
        scene.world().toggleRedstonePower(comparatorStuff);
        scene.world().modifyBlockEntityNBT(util.select().position(2, 1, 0), BE.NixieTube,
            nbt -> nbt.setInteger("RedstoneStrength", 15));

        scene.overlay().showText(50)
            .text("The contained fluid can be measured by a Comparator")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 1, 1), EnumFacing.DOWN)
                .add(0, 1 / 8f, 0));
        scene.idle(50);

        scene.world().hideSection(comparatorStuff, EnumFacing.EAST);
        scene.idle(20);

        ItemStack bucket = Refs.stack(Items.BUCKET, 1);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH), Pointing.RIGHT, 40)
                .showing(AllIcons.I_MTD_CLOSE)
                .withItem(bucket);
        scene.idle(7);
        scene.overlay().showOutlineWithText(util.select().fromTo(2, 1, 2, 2, 2, 2), 70)
            .text("However, in Survival Mode Fluids cannot be added or taken manually")
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.WEST));
        scene.idle(80);
        scene.world().modifyBlockEntity(util.grid().at(4, 3, 0), BE.Spout,
            be -> {
                IFluidHandler handler = be.fluids();
                if (handler != null)
                    handler.fill(content, true);
            });

        scene.world().moveSection(tankLink, util.vector().of(0, 0, 1), 7);
        scene.world().multiplyKineticSpeed(spoutstuff, -1);
        scene.world().multiplyKineticSpeed(largeCog2, -1);
        scene.idle(7);
        ElementLink<WorldSectionElement> spoutLink = scene.world().showIndependentSection(spoutstuff, EnumFacing.SOUTH);
        ElementLink<WorldSectionElement> largeCogLink = scene.world().showIndependentSection(largeCog2, EnumFacing.UP);
        scene.world().moveSection(spoutLink, util.vector().of(-1, 0, 1), 0);
        scene.world().moveSection(largeCogLink, util.vector().of(-1, 0, 1), 0);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.GREEN, new Object(), util.select().position(2, 1, 1), 50);
        scene.idle(5);
        scene.overlay().showOutline(PonderPalette.GREEN, new Object(), util.select().position(3, 3, 1), 50);
        scene.idle(5);

        scene.overlay().showText(80)
            .text("You can use Basins, Item Drains and Spouts to drain or fill fluid containing items")
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 1, 1));
        scene.idle(90);

        ItemStack chocBucket = Refs.AllFluids.CHOCOLATE
            .bucket();
        scene.world().createItemOnBeltLike(util.grid().at(3, 1, 0), EnumFacing.WEST, chocBucket);
        scene.idle(40);
        scene.world().modifyBlockEntityNBT(util.select().position(util.grid().at(4, 3, 0)), BE.Spout,
            nbt -> nbt.setInteger("ProcessingTicks", 20));
        scene.idle(20);
        scene.world().removeItemsFromBelt(util.grid().at(4, 1, 0));
        scene.world().createItemOnBeltLike(util.grid().at(4, 1, 0), EnumFacing.UP, chocBucket);
        for (int i = 0; i < 10; i++) {
            scene.effects().emitParticles(util.vector().topOf(3, 1, 1)
                .add(0, 1 / 16f, 0),
                    scene.effects().simpleParticleEmitter(Refs.Bits.fluid(content),
                    Refs.near(random, .1f)),
                                          1, 1);
        }

    }

    public static void sizes(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("fluid_tank_sizes", "Dimensions of a Fluid tank");
        scene.configureBasePlate(0, 0, 6);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(5);

        Selection single = util.select().position(0, 3, 0);
        Selection single2 = util.select().fromTo(1, 2, 1, 0, 2, 0);
        Selection single3 = util.select().fromTo(2, 1, 0, 0, 1, 2);

        ElementLink<WorldSectionElement> s1 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s1, util.vector().of(2, -2, 2), 0);
        scene.idle(10);

        scene.overlay().showText(60)
            .text("Fluid Tanks can be combined to increase the total capacity")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 1, 2));
        scene.idle(40);

        ElementLink<WorldSectionElement> s2 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s2, util.vector().of(2, -2, 3), 0);
        scene.idle(5);
        ElementLink<WorldSectionElement> s3 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s3, util.vector().of(3, -2, 3), 0);
        scene.idle(5);
        ElementLink<WorldSectionElement> s4 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s4, util.vector().of(3, -2, 2), 0);
        scene.idle(10);

        scene.world().moveSection(s1, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s2, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s3, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s4, util.vector().of(0, -100, 0), 0);

        ElementLink<WorldSectionElement> d = scene.world().showIndependentSectionImmediately(single2);
        scene.world().moveSection(d, util.vector().of(2, -1, 2), 0);
        scene.effects().indicateSuccess(util.grid().at(2, 1, 2));
        scene.effects().indicateSuccess(util.grid().at(3, 1, 2));
        scene.effects().indicateSuccess(util.grid().at(2, 1, 3));
        scene.effects().indicateSuccess(util.grid().at(3, 1, 3));
        scene.world().hideIndependentSection(s1, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s2, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s3, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s4, EnumFacing.DOWN);
        scene.idle(25);

        scene.overlay().showText(60)
            .text("Their base square can be up to 3 blocks wide...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 1, 2));
        scene.idle(40);

        s1 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s1, util.vector().of(2, -2, 4), 0);
        scene.idle(3);
        s2 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s2, util.vector().of(3, -2, 4), 0);
        scene.idle(3);
        s3 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s3, util.vector().of(4, -2, 4), 0);
        scene.idle(3);
        s4 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s4, util.vector().of(4, -2, 3), 0);
        scene.idle(3);
        ElementLink<WorldSectionElement> s5 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s5, util.vector().of(4, -2, 2), 0);
        scene.idle(10);

        scene.world().moveSection(d, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s1, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s2, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s3, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s4, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s5, util.vector().of(0, -100, 0), 0);

        ElementLink<WorldSectionElement> t = scene.world().showIndependentSectionImmediately(single3);
        scene.world().moveSection(t, util.vector().of(2, 0, 2), 0);

        for (int i = 2; i < 5; i++)
            for (int j = 2; j < 5; j++)
                scene.effects().indicateSuccess(util.grid().at(i, 1, j));

        scene.world().hideIndependentSection(d, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s1, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s2, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s3, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s4, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s5, EnumFacing.DOWN);
        scene.idle(25);

        scene.world().hideIndependentSection(t, EnumFacing.DOWN);
        scene.idle(10);

        Selection full1 = util.select().fromTo(5, 1, 0, 5, 6, 0);
        Selection full2 = util.select().fromTo(4, 1, 1, 3, 6, 2);
        Selection full3 = util.select().fromTo(0, 6, 5, 2, 1, 3);

        scene.world().showSection(full1, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(full2, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(full3, EnumFacing.DOWN);
        scene.idle(10);

        Vec3d blockSurface = util.vector().blockSurface(util.grid().at(3, 3, 1), EnumFacing.WEST);
        scene.overlay().showText(60)
            .text("...and grow in height by more than 30 additional layers")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(blockSurface);
        scene.idle(70);

        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(3, 3, 1), EnumFacing.NORTH), Pointing.RIGHT, 60)
                .rightClick()
                .withItem(AllItems.WRENCH.stack());
        scene.idle(7);
        scene.world().modifyBlocks(full2, s -> s.setValue(P.TANK_SHAPE, TankShape.PLAIN), false);
        scene.idle(30);

        scene.overlay().showText(60)
            .text("Using a Wrench, a tanks' window can be toggled")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(blockSurface);
        scene.idle(50);
    }

    public static void creative(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("creative_fluid_tank", "Creative Fluid Tanks");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        Selection largeCog = util.select().position(5, 0, 2);
        Selection cTank = util.select().fromTo(3, 1, 1, 3, 2, 1);
        Selection tank = util.select().fromTo(1, 1, 3, 1, 3, 3);
        Selection pipes = util.select().fromTo(3, 1, 2, 2, 1, 3);
        Selection cog = util.select().position(4, 1, 2);
        BlockPos cTankPos = util.grid().at(3, 1, 1);
        BlockPos pumpPos = util.grid().at(3, 1, 2);

        ElementLink<WorldSectionElement> cTankLink = scene.world().showIndependentSection(cTank, EnumFacing.DOWN);
        scene.world().moveSection(cTankLink, util.vector().of(-1, 0, 1), 0);

        scene.overlay().showText(70)
            .text("Creative Fluid Tanks can be used to provide a bottomless supply of fluid")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.WEST));
        scene.idle(80);

        ItemStack bucket = Refs.stack(Items.LAVA_BUCKET);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH), Pointing.RIGHT, 40)
                .rightClick()
                .withItem(bucket);
        scene.idle(7);
        scene.world().modifyBlockEntity(cTankPos, BE.CreativeFluidTank,
            be -> be
                .setContainedFluid(Refs.fluid(Refs.Fluids.FLOWING_LAVA, 1000)));
        scene.idle(5);

        scene.overlay().showText(50)
            .text("Right-Click with a fluid containing item to configure it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.WEST));
        scene.idle(60);
        scene.world().moveSection(cTankLink, util.vector().of(1, 0, -1), 6);
        scene.idle(7);
        scene.world().showSection(tank, EnumFacing.DOWN);
        scene.idle(5);

        scene.rotateCameraY(-30);

        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.world().showSection(cog, EnumFacing.NORTH);
        scene.world().showSection(pipes, EnumFacing.NORTH);
        scene.world().modifyBlock(pumpPos, s -> s.setValue(P.FACING, EnumFacing.SOUTH), false);
        scene.world().propagatePipeChange(pumpPos);
        scene.idle(40);

        scene.overlay().showText(70)
            .text("Pipe Networks can now endlessly draw the assigned fluid from the tank")
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(3, 1, 2), EnumFacing.WEST));
        scene.idle(120);

        scene.world().modifyBlock(pumpPos, s -> s.setValue(P.FACING, EnumFacing.NORTH), true);
        scene.world().propagatePipeChange(pumpPos);
        scene.idle(40);

        scene.overlay().showText(70)
            .text("Any Fluids pushed back into a Creative Fluid Tank will be voided")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(3, 1, 2), EnumFacing.WEST));
        scene.idle(40);

    }

}
