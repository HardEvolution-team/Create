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

public class TunnelScenes {

    public static void andesite(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("andesite_tunnel", "Using Andesite Tunnels");
        scene.configureBasePlate(0, 0, 5);

        scene.world().cycleBlockProperty(util.grid().at(2, 1, 2), P.CASING);

        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(4, 1, 5, 4, 1, 3), EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(4, 1, 2, 0, 1, 2), EnumFacing.SOUTH);
        scene.idle(10);

        List<ElementLink<WorldSectionElement>> tunnels = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            tunnels.add(scene.world().showIndependentSection(util.select().position(1 + i, 2, 4), EnumFacing.DOWN));
            scene.world().moveSection(tunnels.get(i), util.vector().of(0, 0, -2), 0);
            scene.idle(4);
        }

        for (int i = 0; i < 3; i++) {
            scene.world().cycleBlockProperty(util.grid().at(1 + i, 1, 2), P.CASING);
            scene.world().modifyBlockEntityNBT(util.select().position(1 + i, 1, 2), BE.Belt,
                nbt -> nbt.setString("Casing", "ANDESITE"), true);
            scene.idle(4);
        }

        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(util.grid().at(1, 2, 2)))
            .placeNearTarget()
            .text("Andesite Tunnels can be used to cover up your belts");
        scene.idle(70);

        for (int i = 0; i < 3; i++) {
            scene.world().cycleBlockProperty(util.grid().at(1 + i, 1, 2), P.CASING);
            scene.world().hideIndependentSection(tunnels.get(i), EnumFacing.UP);
            scene.idle(4);
        }
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(2, 1, 0, 0, 1, 1), EnumFacing.SOUTH);
        scene.idle(10);
        scene.world().showSection(util.select().position(2, 2, 2), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().cycleBlockProperty(util.grid().at(2, 1, 2), P.CASING);

        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH))
            .placeNearTarget()
            .text("Whenever an Andesite Tunnel has connections to the sides...");
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(util.grid().at(4, 1, 2)), Pointing.DOWN, 20)
            .withItem(Refs.stack(Items.COPPER_INGOT));
        scene.idle(7);
        scene.world().createItemOnBelt(util.grid().at(4, 1, 2), EnumFacing.UP, Refs.stack(Items.COPPER_INGOT, 64));
        scene.idle(40);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 1 / 16f);
        scene.overlay().showText(80)
            .attachKeyFrame()
            .text("...they will split exactly one item off of any passing stacks")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 1, 0), EnumFacing.WEST))
            .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(80)
            .text("The remainder will continue on its path")
            .pointAt(util.vector().blockSurface(util.grid().at(0, 1, 2), EnumFacing.UP))
            .placeNearTarget();
        scene.idle(90);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 16f);
    }

    public static void brass(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("brass_tunnel", "Using Brass Tunnels");
        scene.configureBasePlate(1, 0, 5);
        scene.world().cycleBlockProperty(util.grid().at(3, 1, 2), P.CASING);

        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(5, 1, 5, 5, 1, 3), EnumFacing.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(5, 1, 2, 1, 1, 2), EnumFacing.SOUTH);
        scene.idle(10);

        List<ElementLink<WorldSectionElement>> tunnels = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            tunnels.add(scene.world().showIndependentSection(util.select().position(2 + i, 2, 4), EnumFacing.DOWN));
            scene.world().moveSection(tunnels.get(i), util.vector().of(0, 0, -2), 0);
            scene.idle(4);
        }

        for (int i = 0; i < 3; i++) {
            scene.world().cycleBlockProperty(util.grid().at(2 + i, 1, 2), P.CASING);
            scene.world().modifyBlockEntityNBT(util.select().position(2 + i, 1, 2), BE.Belt,
                nbt -> nbt.setString("Casing", "BRASS"), true);
            scene.idle(4);
        }

        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(util.vector().topOf(util.grid().at(2, 2, 2)))
            .placeNearTarget()
            .text("Brass Tunnels can be used to cover up your belts");
        scene.idle(70);

        for (int i = 0; i < 3; i++) {
            scene.world().cycleBlockProperty(util.grid().at(2 + i, 1, 2), P.CASING);
            scene.world().hideIndependentSection(tunnels.get(i), EnumFacing.UP);
            scene.idle(4);
        }
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(3, 1, 0, 1, 1, 1), EnumFacing.SOUTH);
        scene.idle(10);
        scene.world().showSection(util.select().position(3, 2, 2), EnumFacing.DOWN);
        scene.idle(10);
        scene.world().cycleBlockProperty(util.grid().at(3, 1, 2), P.CASING);
        scene.idle(10);

        BlockPos tunnelPos = util.grid().at(3, 2, 2);
        for (EnumFacing d : Refs.Iterate.horizontalDirections) {
            if (d == EnumFacing.SOUTH)
                continue;
            Vec3d filter = getTunnelFilterVec(tunnelPos, d);
            scene.overlay().showFilterSlotInput(filter, d, 40);
            scene.idle(3);
        }

        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(getTunnelFilterVec(tunnelPos, EnumFacing.WEST))
            .placeNearTarget()
            .text("Brass Tunnels have filter slots on each open side");
        scene.idle(70);

        scene.rotateCameraY(70);

        scene.idle(20);
        Vec3d tunnelFilterVec = getTunnelFilterVec(tunnelPos, EnumFacing.EAST);
        scene.overlay().showFilterSlotInput(tunnelFilterVec, EnumFacing.EAST, 10);
        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(tunnelFilterVec)
            .placeNearTarget()
            .text("Filters on inbound connections simply block non-matching items");
        ItemStack copper = Refs.stack(Items.COPPER_INGOT);
        TileKind tunnelClass = BE.BrassTunnel;
        scene.world().modifyBlockEntity(tunnelPos, tunnelClass, be -> be
            .setFilter(EnumFacing.EAST, copper));
        scene.overlay().showControls(tunnelFilterVec, Pointing.DOWN, 30).withItem(copper);
        ItemStack zinc = AllItems.ZINC_INGOT.stack();
        scene.world().createItemOnBelt(util.grid().at(5, 1, 2), EnumFacing.EAST, zinc);
        scene.idle(70);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), -2);
        scene.idle(20);
        scene.rotateCameraY(-70);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), -.5f);
        scene.idle(20);
        scene.world().modifyBlockEntity(tunnelPos, tunnelClass, be -> be
            .setFilter(EnumFacing.EAST, ItemStack.EMPTY));

        tunnelFilterVec = getTunnelFilterVec(tunnelPos, EnumFacing.NORTH);
        scene.overlay().showFilterSlotInput(tunnelFilterVec, EnumFacing.NORTH, 40);
        tunnelFilterVec = getTunnelFilterVec(tunnelPos, EnumFacing.WEST);
        scene.overlay().showFilterSlotInput(tunnelFilterVec, EnumFacing.WEST, 40);
        scene.overlay().showText(60)
            .attachKeyFrame()
            .pointAt(tunnelFilterVec)
            .placeNearTarget()
            .text("Filters on outbound connections can be used to sort items by type");
        scene.idle(70);

        scene.overlay().showControls(tunnelFilterVec, Pointing.LEFT, 30).withItem(copper);
        scene.world().modifyBlockEntity(tunnelPos, tunnelClass, be -> be
            .setFilter(EnumFacing.WEST, copper));
        scene.idle(4);
        tunnelFilterVec = getTunnelFilterVec(tunnelPos, EnumFacing.NORTH);
        scene.overlay().showControls(tunnelFilterVec, Pointing.RIGHT, 30).withItem(zinc);
        scene.world().modifyBlockEntity(tunnelPos, tunnelClass, be -> be
            .setFilter(EnumFacing.NORTH, zinc));

        scene.world().multiplyKineticSpeed(util.select().everywhere(), 1.5f);
        for (int i = 0; i < 6; i++) {
            scene.world().createItemOnBelt(util.grid().at(5, 1, 2), EnumFacing.EAST, i % 2 == 0 ? zinc : copper);
            scene.idle(12);
        }

        scene.idle(30);
        scene.world().modifyBlockEntity(tunnelPos, tunnelClass, be -> be
            .setFilter(EnumFacing.NORTH, ItemStack.EMPTY));
        scene.world().modifyBlockEntity(tunnelPos, tunnelClass, be -> be
            .setFilter(EnumFacing.WEST, ItemStack.EMPTY));
        scene.idle(10);

        Vec3d tunnelTop = util.vector().topOf(tunnelPos);
        scene.overlay().showCenteredScrollInput(tunnelPos, EnumFacing.UP, 120);
        scene.overlay().showText(120)
            .attachKeyFrame()
            .pointAt(tunnelTop)
            .placeNearTarget()
            .text(
                "Whenever a passing item has multiple valid exits, the distribution mode will decide how to handle it");
        for (int i = 0; i < 3; i++) {
            scene.idle(40);
            scene.world().createItemOnBelt(util.grid().at(5, 1, 2), EnumFacing.EAST, AllItems.BRASS_INGOT.stack(63));
        }
        scene.idle(30);

        scene.world().hideSection(util.select().position(3, 2, 2), EnumFacing.UP);
        scene.idle(5);
        scene.world().hideSection(util.select().fromTo(5, 1, 2, 1, 1, 0), EnumFacing.UP);
        scene.idle(15);

        ElementLink<WorldSectionElement> newBelt =
            scene.world().showIndependentSection(util.select().fromTo(3, 3, 2, 0, 3, 4)
                .add(util.select().fromTo(5, 3, 3, 4, 3, 3)), EnumFacing.DOWN);
        scene.world().moveSection(newBelt, util.vector().of(0, -2, -1), 0);
        scene.idle(15);
        for (int i = 0; i < 3; i++) {
            scene.idle(4);
            scene.world().showSectionAndMerge(util.select().position(3, 4, 2 + i), EnumFacing.DOWN, newBelt);
        }

        scene.overlay().showOutlineWithText(util.select().fromTo(3, 1, 1, 3, 2, 3), 80)
            .attachKeyFrame()
            .placeNearTarget()
            .text("Brass Tunnels on parallel belts will form a group");
        scene.idle(90);

        ItemStack item1 = Refs.stack(Items.CARROT);
        ItemStack item2 = Refs.stack(Items.HONEY_BOTTLE);
        ItemStack item3 = Refs.stack(Items.SWEET_BERRIES);

        tunnelFilterVec = getTunnelFilterVec(tunnelPos, EnumFacing.WEST);
        BlockPos newTunnelPos = tunnelPos.up(2)
            .south();
        scene.overlay().showControls(tunnelFilterVec.add(0, 0, -1), Pointing.RIGHT, 20).withItem(item1);
        scene.world().modifyBlockEntity(newTunnelPos.north(), tunnelClass,
            be -> be
                .setFilter(EnumFacing.WEST, item1));
        scene.idle(4);
        scene.overlay().showControls(tunnelFilterVec, Pointing.DOWN, 20).withItem(item2);
        scene.world().modifyBlockEntity(newTunnelPos, tunnelClass, be -> be
            .setFilter(EnumFacing.WEST, item2));
        scene.idle(4);
        scene.overlay().showControls(tunnelFilterVec.add(0, 0, 1), Pointing.LEFT, 20).withItem(item3);
        scene.world().modifyBlockEntity(newTunnelPos.south(), tunnelClass,
            be -> be
                .setFilter(EnumFacing.WEST, item3));
        scene.idle(30);

        scene.overlay().showText(80)
            .pointAt(tunnelTop)
            .placeNearTarget()
            .text("Incoming Items will now be distributed across all connected exits");
        scene.idle(90);

        BlockPos beltPos = util.grid().at(5, 3, 3);
        Vec3d m = util.vector().of(0, 0.1, 0);
        Vec3d spawn = util.vector().centerOf(util.grid().at(5, 3, 2));
        scene.world().createItemEntity(spawn, m, item1);
        scene.idle(12);
        scene.world().createItemOnBelt(beltPos, EnumFacing.UP, item1);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.world().createItemEntity(spawn, m, item2);
        scene.idle(12);
        scene.world().createItemOnBelt(beltPos, EnumFacing.UP, item2);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.world().createItemEntity(spawn, m, item3);
        scene.idle(12);
        scene.world().createItemOnBelt(beltPos, EnumFacing.UP, item3);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.idle(50);

        scene.world().showSectionAndMerge(util.select().position(3, 5, 2), EnumFacing.DOWN, newBelt);

        scene.overlay().showText(80)
            .pointAt(util.vector().blockSurface(tunnelPos.up()
                .north(), EnumFacing.WEST))
            .placeNearTarget()
            .text("For this, items can also be inserted into the Tunnel block directly");
        scene.idle(20);

        beltPos = util.grid().at(3, 3, 3);
        spawn = util.vector().centerOf(util.grid().at(3, 5, 1));
        scene.world().createItemEntity(spawn, m, item1);
        scene.idle(12);
        scene.world().createItemOnBelt(beltPos, EnumFacing.EAST, item1);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.world().createItemEntity(spawn, m, item2);
        scene.idle(12);
        scene.world().createItemOnBelt(beltPos, EnumFacing.EAST, item2);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.world().createItemEntity(spawn, m, item3);
        scene.idle(12);
        scene.world().createItemOnBelt(beltPos, EnumFacing.EAST, item3);
        scene.world().modifyEntities(EntityItem.class, Entity::setDead);
        scene.idle(30);

    }

    protected static Vec3d getTunnelFilterVec(BlockPos pos, EnumFacing d) {
        return new Vec3d(pos).add(.5, .5, .5)
            .add(new Vec3d(d.getDirectionVec())
                .scale(.5))
            .add(0, 0.3, 0);
    }

    public static void brassModes(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("brass_tunnel_modes", "Distribution Modes of the Brass Tunnel");
        scene.configureBasePlate(0, 1, 5);
        PonderBlock barrier = Blocks.BARRIER.block();
        scene.world().setBlock(util.grid().at(1, 1, 0), barrier, false);
        scene.world().showSection(util.select().layer(0), EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(1, 1, 1, 5, 1, 5)
            .add(util.select().fromTo(3, 2, 5, 1, 2, 5)), EnumFacing.DOWN);
        scene.idle(10);
        for (int i = 0; i < 3; i++) {
            scene.world().showSection(util.select().position(3 - i, 2, 3), EnumFacing.DOWN);
            scene.idle(4);
        }

        Vec3d tunnelTop = util.vector().topOf(util.grid().at(2, 2, 3));
        scene.overlay().showControls(tunnelTop, Pointing.DOWN, 80).rightClick();
        scene.idle(7);
        scene.overlay().showCenteredScrollInput(util.grid().at(2, 2, 3), EnumFacing.UP, 120);
        scene.overlay().showText(120)
            .attachKeyFrame()
            .pointAt(tunnelTop)
            .placeNearTarget()
            .text("The distribution behaviour of Brass Tunnels can be configured");
        scene.idle(130);

        TileKind tunnelClass = BE.BrassTunnel;
        ElementLink<WorldSectionElement> blockage =
            scene.world().showIndependentSection(util.select().position(4, 1, 0), EnumFacing.UP);
        scene.world().moveSection(blockage, util.vector().of(-3, 0, 0), 0);

        Vec3d modeVec = util.vector().of(4, 2.5, 3);
        scene.overlay().showControls(modeVec, Pointing.RIGHT, 140).showing(AllIcons.I_TUNNEL_SPLIT);

        ElementLink<WorldSectionElement> blockage2 = null;

        for (int i = 0; i < 32; i++) {
            if (i < 30)
                scene.world().createItemOnBelt(util.grid().at(1, 1, 5), EnumFacing.EAST, Refs.stack(Items.SNOWBALL, 12));
            scene.idle(i > 8 ? 30 : 40);

            if (i == 0) {
                scene.overlay().showText(80)
                    .attachKeyFrame()
                    .pointAt(tunnelTop)
                    .placeNearTarget()
                    .text("'Split' will attempt to distribute the stack evenly between available outputs");
            }

            if (i == 2) {
                scene.overlay().showText(60)
                    .text("If an output is unable to take more items, it will be skipped")
                    .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.UP))
                    .placeNearTarget()
                    .colored(PonderPalette.GREEN);
            }

            if (i == 4) {
                scene.overlay().showControls(modeVec, Pointing.RIGHT, 140).showing(AllIcons.I_TUNNEL_FORCED_SPLIT);
                scene.world().modifyBlockEntity(util.grid().at(1, 2, 3), tunnelClass,
                    be -> be.setChoice(P.SelectionMode.FORCED_SPLIT.ordinal()));
            }

            if (i == 5) {
                scene.overlay().showText(80)
                    .attachKeyFrame()
                    .text("'Forced Split' will never skip outputs, and instead wait until they are free")
                    .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.UP))
                    .placeNearTarget()
                    .colored(PonderPalette.RED);
                scene.idle(60);
                scene.world().moveSection(blockage, util.vector().of(-1, 0, 0), 10);
                scene.world().setBlock(util.grid().at(1, 1, 0), Blocks.AIR.block(), false);
                scene.world().multiplyKineticSpeed(util.select().everywhere(), 1.5f);
            }

            if (i == 7) {
                scene.world().modifyBlockEntity(util.grid().at(1, 2, 3), tunnelClass,
                    be -> be.setChoice(P.SelectionMode.ROUND_ROBIN.ordinal()));
                scene.overlay().showControls(modeVec, Pointing.RIGHT, 140).showing(AllIcons.I_TUNNEL_ROUND_ROBIN);
                scene.overlay().showText(80)
                    .attachKeyFrame()
                    .pointAt(tunnelTop)
                    .placeNearTarget()
                    .text("'Round Robin' keeps stacks whole, and cycles through outputs iteratively");
            }

            if (i == 7) {
                scene.world().moveSection(blockage, util.vector().of(1, 0, 0), 10);
                scene.world().setBlock(util.grid().at(1, 1, 0), barrier, false);
            }

            if (i == 13) {
                scene.overlay().showText(60)
                    .text("Once Again, if an output is unable to take more items, it will be skipped")
                    .placeNearTarget()
                    .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.UP))
                    .colored(PonderPalette.GREEN);
            }

            if (i == 15) {
                scene.overlay().showControls(modeVec, Pointing.RIGHT, 140).showing(AllIcons.I_TUNNEL_FORCED_ROUND_ROBIN);
                scene.world().modifyBlockEntity(util.grid().at(1, 2, 3), tunnelClass,
                    be -> be.setChoice(P.SelectionMode.FORCED_ROUND_ROBIN.ordinal()));
            }

            if (i == 16) {
                scene.overlay().showText(50)
                    .attachKeyFrame()
                    .placeNearTarget()
                    .text("'Forced Round Robin' never skips outputs")
                    .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.UP))
                    .colored(PonderPalette.RED);
                scene.idle(30);
                scene.world().moveSection(blockage, util.vector().of(-1, 0, 0), 10);
                scene.world().setBlock(util.grid().at(1, 1, 0), Blocks.AIR.block(), false);
            }

            if (i == 19) {
                scene.overlay().showControls(modeVec, Pointing.RIGHT, 140).showing(AllIcons.I_TUNNEL_PREFER_NEAREST);
                scene.world().modifyBlockEntity(util.grid().at(1, 2, 3), tunnelClass,
                    be -> be.setChoice(P.SelectionMode.PREFER_NEAREST.ordinal()));
                scene.world().moveSection(blockage, util.vector().of(1, 0, 0), 10);
                scene.world().setBlock(util.grid().at(1, 1, 0), barrier, false);
                scene.overlay().showText(70)
                    .attachKeyFrame()
                    .text("'Prefer Nearest' prioritizes the outputs closest to the items' input location")
                    .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 2), EnumFacing.UP))
                    .placeNearTarget()
                    .colored(PonderPalette.GREEN);
            }

            if (i == 21) {
                scene.world().setBlock(util.grid().at(2, 1, 0), Blocks.BARRIER.block(), false);
                blockage2 = scene.world().showIndependentSection(util.select().position(4, 1, 0), EnumFacing.UP);
                scene.world().moveSection(blockage2, util.vector().of(-2, 0, 0), 0);
            }

            if (i == 25) {
                scene.world().hideIndependentSection(blockage, EnumFacing.DOWN);
                scene.world().setBlock(util.grid().at(1, 1, 0), Blocks.AIR.block(), false);
                scene.world().hideIndependentSection(blockage2, EnumFacing.DOWN);
                scene.world().setBlock(util.grid().at(2, 1, 0), Blocks.AIR.block(), false);
            }

            if (i == 26) {
                scene.overlay().showControls(modeVec, Pointing.RIGHT, 140).showing(AllIcons.I_TUNNEL_RANDOMIZE);
                scene.world().modifyBlockEntity(util.grid().at(1, 2, 3), tunnelClass,
                    be -> be.setChoice(P.SelectionMode.RANDOMIZE.ordinal()));
            }

            if (i == 27) {
                scene.overlay().showText(70)
                    .attachKeyFrame()
                    .text("'Randomize' will distribute whole stacks to randomly picked outputs")
                    .pointAt(tunnelTop)
                    .placeNearTarget();
            }
        }

        scene.world().hideSection(util.select().fromTo(3, 2, 5, 1, 2, 5), EnumFacing.UP);
        scene.idle(10);
        scene.overlay().showControls(modeVec, Pointing.RIGHT, 140).showing(AllIcons.I_TUNNEL_SYNCHRONIZE);
        scene.world().modifyBlockEntity(util.grid().at(1, 2, 3), tunnelClass,
            be -> be.setChoice(P.SelectionMode.SYNCHRONIZE.ordinal()));
        scene.idle(30);
        scene.overlay().showText(70)
            .attachKeyFrame()
            .text("'Synchronize Inputs' is a unique setting for Brass Tunnels")
            .pointAt(tunnelTop)
            .placeNearTarget();

        ItemStack item1 = Refs.stack(Items.CARROT);
        ItemStack item2 = Refs.stack(Items.HONEY_BOTTLE);
        ItemStack item3 = AllItems.POLISHED_ROSE_QUARTZ.stack();

        scene.world().createItemOnBelt(util.grid().at(3, 1, 4), EnumFacing.UP, item1);
        scene.world().createItemOnBelt(util.grid().at(2, 1, 4), EnumFacing.UP, item2);
        scene.world().createItemOnBelt(util.grid().at(3, 1, 5), EnumFacing.SOUTH, item1);
        scene.world().createItemOnBelt(util.grid().at(2, 1, 5), EnumFacing.SOUTH, item2);

        scene.idle(80);
        scene.world().createItemOnBelt(util.grid().at(2, 1, 5), EnumFacing.SOUTH, item2);
        scene.rotateCameraY(-90);
        scene.idle(20);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), .5f);

        scene.overlay().showText(70)
            .text("Items are only allowed past if every tunnel in the group has one waiting")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 1, 4), EnumFacing.UP))
            .placeNearTarget()
            .colored(PonderPalette.OUTPUT);
        scene.idle(60);
        scene.world().createItemOnBelt(util.grid().at(1, 1, 5), EnumFacing.SOUTH, item3);
        scene.idle(90);
        scene.rotateCameraY(90);

        scene.overlay().showText(100)
            .text("This ensures that all affected belts supply items at the same rate")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 3), EnumFacing.WEST))
            .placeNearTarget()
            .colored(PonderPalette.GREEN);
    }

}
