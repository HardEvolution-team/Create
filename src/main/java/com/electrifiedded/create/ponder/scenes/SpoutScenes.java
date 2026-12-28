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

public class SpoutScenes {

    public static void filling(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Random random = new Random();

        scene.title("spout_filling", "Filling Items using a Spout");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        ElementLink<WorldSectionElement> depot =
            scene.world().showIndependentSection(util.select().position(2, 1, 1), EnumFacing.DOWN);
        scene.world().moveSection(depot, util.vector().of(0, 0, 1), 0);
        scene.idle(10);

        scene.world().modifyBlock(util.grid().at(2, 3, 3), s -> s.setValue(P.FACING, EnumFacing.NORTH), false);

        Selection largeCog = util.select().position(3, 0, 5);
        Selection kinetics = util.select().fromTo(2, 1, 5, 2, 2, 3);
        Selection tank = util.select().fromTo(1, 1, 4, 1, 2, 4);
        Selection pipes = util.select().fromTo(1, 3, 4, 2, 3, 3);

        Selection spoutS = util.select().position(2, 3, 2);
        BlockPos spoutPos = util.grid().at(2, 3, 2);
        BlockPos depotPos = util.grid().at(2, 1, 1);
        scene.world().showSection(spoutS, EnumFacing.DOWN);
        scene.idle(10);

        Vec3d spoutSide = util.vector().blockSurface(spoutPos, EnumFacing.WEST);
        scene.overlay().showText(60)
            .pointAt(spoutSide)
            .placeNearTarget()
            .attachKeyFrame()
            .text("The Spout can fill fluid holding items provided beneath it");

        scene.idle(50);

        scene.world().showSection(tank, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.world().showSection(kinetics, EnumFacing.NORTH);
        scene.world().showSection(pipes, EnumFacing.NORTH);

        scene.idle(20);
        FluidStack honey = Refs.fluid(Refs.AllFluids.HONEY, 1000);
        ItemStack bucket = Refs.AllFluids.HONEY
            .bucket();
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.NORTH), Pointing.RIGHT, 40)
                .showing(AllIcons.I_MTD_CLOSE)
                .withItem(bucket);
        scene.idle(7);
        scene.overlay().showOutlineWithText(util.select().position(2, 3, 2), 50)
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 2), EnumFacing.WEST))
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .text("The content of a Spout cannot be accessed manually");
        scene.idle(60);
        scene.overlay().showText(70)
            .pointAt(util.vector().blockSurface(util.grid().at(2, 3, 3), EnumFacing.WEST))
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .text("Instead, Pipes can be used to supply it with fluids");

        scene.idle(90);
        scene.overlay().showText(60)
            .pointAt(spoutSide.subtract(0, 2, 0))
            .attachKeyFrame()
            .placeNearTarget()
            .text("The Input items can be placed on a Depot under the Spout");
        scene.idle(50);
        ItemStack bottle = Refs.stack(Items.GLASS_BOTTLE);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.NORTH, bottle);
        Vec3d depotCenter = util.vector().centerOf(depotPos.south());
        scene.overlay().showControls(depotCenter, Pointing.UP, 30).withItem(bottle);
        scene.idle(10);

        scene.idle(20);
        scene.world().modifyBlockEntityNBT(spoutS, BE.Spout, nbt -> nbt.setInteger("ProcessingTicks", 20));
        scene.idle(20);
        scene.world().removeItemsFromBelt(depotPos);
        ItemStack potion = Refs.stack(Items.HONEY_BOTTLE);
        scene.world().createItemOnBeltLike(depotPos, EnumFacing.UP, potion);
        Refs.Bits fluidParticle = Refs.Bits.fluid(Refs.fluid(Refs.AllFluids.HONEY, 1000));
        for (int i = 0; i < 10; i++) {
            scene.effects().emitParticles(util.vector().topOf(depotPos.south())
                .add(0, 1 / 16f, 0),
                    scene.effects().simpleParticleEmitter(fluidParticle, Refs.near(random, .1f)), 1, 1);
        }
        scene.idle(10);
        scene.overlay().showControls(depotCenter, Pointing.UP, 50).withItem(potion);
        scene.idle(60);

        scene.world().hideIndependentSection(depot, EnumFacing.NORTH);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(0, 1, 3, 0, 2, 3), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(4, 1, 2, 0, 2, 2), EnumFacing.SOUTH);
        scene.idle(20);
        BlockPos beltPos = util.grid().at(0, 1, 2);
        scene.overlay().showText(40)
            .pointAt(util.vector().blockSurface(beltPos, EnumFacing.WEST))
            .placeNearTarget()
            .attachKeyFrame()
            .text("When items are provided on a belt...");
        scene.idle(30);

        ElementLink<BeltItemElement> ingot = scene.world().createItemOnBelt(beltPos, EnumFacing.SOUTH, bottle);
        scene.idle(15);
        ElementLink<BeltItemElement> ingot2 = scene.world().createItemOnBelt(beltPos, EnumFacing.SOUTH, bottle);
        scene.idle(15);
        scene.world().stallBeltItem(ingot, true);
        scene.world().modifyBlockEntityNBT(spoutS, BE.Spout, nbt -> nbt.setInteger("ProcessingTicks", 20));

        scene.overlay().showText(50)
            .pointAt(spoutSide)
            .placeNearTarget()
            .attachKeyFrame()
            .text("The Spout will hold and process them automatically");

        scene.idle(20);
        for (int i = 0; i < 10; i++) {
            scene.effects().emitParticles(util.vector().topOf(depotPos.south())
                .add(0, 1 / 16f, 0),
                    scene.effects().simpleParticleEmitter(fluidParticle, Refs.near(random, .1f)), 1, 1);
        }
        scene.world().removeItemsFromBelt(spoutPos.down(2));
        ingot = scene.world().createItemOnBelt(spoutPos.down(2), EnumFacing.UP, potion);
        scene.world().stallBeltItem(ingot, true);
        scene.idle(5);
        scene.world().stallBeltItem(ingot, false);
        scene.idle(15);
        scene.world().stallBeltItem(ingot2, true);
        scene.world().modifyBlockEntityNBT(spoutS, BE.Spout, nbt -> nbt.setInteger("ProcessingTicks", 20));
        scene.idle(20);
        for (int i = 0; i < 10; i++) {
            scene.effects().emitParticles(util.vector().topOf(depotPos.south())
                .add(0, 1 / 16f, 0),
                    scene.effects().simpleParticleEmitter(fluidParticle, Refs.near(random, .1f)), 1, 1);
        }
        scene.world().removeItemsFromBelt(spoutPos.down(2));
        ingot2 = scene.world().createItemOnBelt(spoutPos.down(2), EnumFacing.UP, potion);
        scene.world().stallBeltItem(ingot2, true);
        scene.idle(5);
        scene.world().stallBeltItem(ingot2, false);

    }

}
