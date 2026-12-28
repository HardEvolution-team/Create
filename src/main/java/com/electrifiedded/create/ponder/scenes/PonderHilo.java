/*
 * HAND: not written by convert.py. Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder.scenes;

import com.electrifiedded.archaiclib.modern.client.ModernParticles;
import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.create.packages.EntityBox;
import com.electrifiedded.create.ponder.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;

public class PonderHilo {
    public static void packagerCreate(CreateSceneBuilder scene, BlockPos pos, ItemStack box) { scene.world().modifyBlockEntity(pos, BE.Packager, be -> be.pack(box)); }
    public static void packagerUnpack(CreateSceneBuilder scene, BlockPos pos, ItemStack box) { scene.world().modifyBlockEntity(pos, BE.Packager, be -> be.unpack(box)); }
    public static void packagerClear(CreateSceneBuilder scene, BlockPos pos) { scene.world().modifyBlockEntity(pos, BE.Packager, be -> be.hold(ItemStack.EMPTY)); }

    public static ElementLink<EntityElement> packageHopsOffBelt(CreateSceneBuilder scene, BlockPos belt, EnumFacing side, ItemStack box) {
        scene.world().removeItemsFromBelt(belt);
        return scene.world().createEntity(w -> {
            EntityBox e = new EntityBox(w, belt.getX() + .5 + side.getXOffset() * .675, belt.getY() + .875, belt.getZ() + .5 + side.getZOffset() * .675, box);
            e.motionX = side.getXOffset() * .125;
            e.motionY = .125;
            e.motionZ = side.getZOffset() * .125;
            return e;
        });
    }
    public static void linkEffect(CreateSceneBuilder scene, BlockPos pos) {
        scene.world().flashDisplayLink(pos);
        requesterEffect(scene, pos);
    }
    public static void requesterEffect(CreateSceneBuilder scene, BlockPos pos) {
        scene.addInstruction(s -> ModernParticles.spawnAny(s.world.client, "create:wifi", pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 0, 0, 0));
    }
}
