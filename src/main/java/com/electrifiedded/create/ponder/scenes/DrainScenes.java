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

public class DrainScenes {

    public static void emptying(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("item_drain", "Emptying Fluid Containers using Item Drains");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        Selection drain = util.select().position(3, 1, 2);
        BlockPos drainPos = util.grid().at(3, 1, 2);
        Selection pipes = util.select().fromTo(3, 1, 3, 3, 1, 4)
            .add(util.select().fromTo(3, 2, 4, 2, 2, 4));
        Selection tank = util.select().fromTo(1, 1, 4, 1, 3, 4);
        Selection largeCog = util.select().position(1, 0, 5);
        Selection kinetics = util.select().fromTo(2, 1, 3, 2, 1, 5);
        Selection belt = util.select().fromTo(2, 1, 2, 1, 1, 2);
        BlockPos beltPos = util.grid().at(1, 1, 2);

        ElementLink<WorldSectionElement> drainLink = scene.world().showIndependentSection(drain, EnumFacing.DOWN);
        scene.world().moveSection(drainLink, util.vector().of(-1, 0, 0), 0);
        scene.idle(10);

        scene.overlay().showText(40)
            .text("Item Drains can extract fluids from items")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(drainPos.west(), EnumFacing.UP));
        scene.idle(50);

        ItemStack lavaBucket = Refs.stack(Items.LAVA_BUCKET);
        scene.overlay().showControls(util.vector().blockSurface(drainPos.west(), EnumFacing.UP), Pointing.DOWN, 40).rightClick()
                .withItem(lavaBucket);
        scene.idle(7);
        scene.world().modifyBlockEntity(drainPos, BE.ItemDrain, be -> {
            
            IFluidHandler fh = be.fluids();
            if (fh != null)
                fh.fill(Refs.fluid(Refs.Fluids.LAVA, 1000), true);
        });
        scene.idle(10);

        scene.overlay().showText(50)
            .text("Right-click it to pour fluids from your held item into it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(drainPos.west(), EnumFacing.WEST));
        scene.idle(60);

        scene.world().modifyBlockEntity(drainPos, BE.ItemDrain,
            be -> {
                IFluidHandler fh = be.fluids();
                if (fh != null)
                    fh.drain(500, true);
            });

        scene.world().moveSection(drainLink, util.vector().of(1, 0, 0), 7);
        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.idle(3);
        scene.world().showSection(kinetics, EnumFacing.NORTH);
        scene.idle(4);
        scene.world().showSection(belt, EnumFacing.SOUTH);
        scene.idle(10);

        scene.overlay().showText(40)
            .text("When items are inserted from the side...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(util.grid().at(2, 1, 2)));
        scene.idle(40);

        scene.overlay().showControls(util.vector().topOf(beltPos), Pointing.DOWN, 20).withItem(lavaBucket);
        scene.idle(7);
        scene.world().createItemOnBelt(beltPos, EnumFacing.NORTH, lavaBucket);
        scene.idle(30);

        scene.overlay().showText(60)
            .text("...they roll across, emptying out their contained fluid")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(drainPos));
        scene.idle(40);

        scene.world().showSection(tank, EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(pipes, EnumFacing.NORTH);
        scene.idle(20);

        scene.overlay().showText(90)
            .text("Pipe Networks can now pull the fluid from the drains' internal buffer")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(util.grid().at(3, 1, 3)));
        scene.idle(50);
        scene.markAsFinished();
        scene.idle(50);

        for (int i = 0; i < 5; i++) {
            scene.world().createItemOnBelt(beltPos, EnumFacing.NORTH, lavaBucket);
            scene.idle(30);
        }

    }

}
