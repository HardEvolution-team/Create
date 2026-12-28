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

public class ItemVaultScenes {

    public static void storage(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("item_vault_storage", "Storing Items in Vaults");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);

        Selection chests = util.select().fromTo(4, 3, 2, 3, 4, 3);
        Selection largeCog = util.select().position(3, 0, 5);
        Selection belt1 = util.select().fromTo(0, 2, 3, 2, 1, 5);
        Selection gearbox = util.select().position(2, 1, 2);
        Selection belt2 = util.select().fromTo(0, 1, 1, 2, 2, 1);
        Selection vault = util.select().fromTo(3, 2, 3, 4, 1, 1);

        scene.world().showSection(vault, EnumFacing.NORTH);
        scene.idle(5);
        ElementLink<WorldSectionElement> chestLink = scene.world().showIndependentSection(chests, EnumFacing.NORTH);
        scene.world().moveSection(chestLink, util.vector().of(-3, -2, 0), 0);
        scene.idle(10);

        scene.overlay().showOutline(PonderPalette.GREEN, "chestOutline", util.select().fromTo(1, 1, 2, 0, 2, 3), 40);
        scene.idle(10);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(2, 1, 2), util.vector().of(3, 1, 1), 30);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(2, 3, 2), util.vector().of(3, 3, 1), 30);
        scene.overlay().showLine(PonderPalette.GREEN, util.vector().of(2, 3, 4), util.vector().of(3, 3, 4), 30);
        scene.overlay().showOutline(PonderPalette.GREEN, "vaultOutline", vault, 40);
        scene.idle(10);

        BlockPos frontVault = util.grid().at(3, 2, 1);
        scene.overlay().showText(60)
            .text("Item Vaults can be used to store large amounts of items")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(frontVault, EnumFacing.NORTH));
        scene.idle(70);

        scene.world().hideIndependentSection(chestLink, EnumFacing.DOWN);
        scene.idle(15);

        ItemStack hand = AllItems.BRASS_HAND.stack();
        scene.overlay().showControls(util.vector().blockSurface(frontVault, EnumFacing.NORTH), Pointing.RIGHT, 40)
            .showing(AllIcons.I_MTD_CLOSE)
            .withItem(hand);
        scene.idle(7);

        scene.overlay().showText(60)
            .text("However, contents cannot be added or taken manually")
            .attachKeyFrame()
            .colored(PonderPalette.RED)
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(frontVault, EnumFacing.WEST));
        scene.idle(70);

        scene.world().showSection(largeCog, EnumFacing.UP);
        scene.idle(5);
        scene.world().showSection(belt1, EnumFacing.EAST);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("Any components for item transfer can both insert...")
            .attachKeyFrame()
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 2, 3));

        ItemStack[] junk =
            {Refs.stack(Items.APPLE), Refs.stack(Items.GOLD_INGOT, 8), Refs.stack(Items.TUFF, 32)};
        for (int i = 0; i < junk.length + 2; i++) {
            scene.idle(4);

            if (i > 1) {
                scene.world().removeItemsFromBelt(util.grid().at(2, 1, 3));
                scene.world().flapFunnel(util.grid().at(2, 2, 3), false);
            }

            scene.idle(5);
            if (i < junk.length)
                scene.world().createItemOnBeltLike(util.grid().at(0, 1, 3), EnumFacing.SOUTH, junk[i]);
            scene.idle(9);
        }

        scene.world().showSection(gearbox, EnumFacing.SOUTH);
        scene.idle(5);
        scene.world().showSection(belt2, EnumFacing.EAST);
        scene.idle(15);

        scene.overlay().showText(80)
            .text("...and take contents from this container")
            .colored(PonderPalette.GREEN)
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 1, 1));

        for (ItemStack stack : junk) {
            scene.world().createItemOnBeltLike(util.grid().at(2, 1, 1), EnumFacing.EAST, stack);
            scene.idle(18);
        }

    }

    public static void sizes(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("item_vault_sizes", "Dimensions of an Item Vault");
        scene.configureBasePlate(0, 0, 6);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(5);

        Selection single = util.select().position(2, 4, 2);
        Selection single2 = util.select().fromTo(2, 4, 3, 3, 5, 3);
        Selection single3 = util.select().fromTo(2, 4, 4, 4, 6, 4);

        ElementLink<WorldSectionElement> s1 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s1, util.vector().of(0, -3, 0), 0);
        scene.idle(10);

        scene.overlay().showText(60)
            .text("Item Vaults can be combined to increase the total capacity")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(2, 1, 2));
        scene.idle(40);

        ElementLink<WorldSectionElement> s2 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s2, util.vector().of(1, -3, 0), 0);
        scene.idle(5);
        ElementLink<WorldSectionElement> s3 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s3, util.vector().of(1, -2, 0), 0);
        scene.idle(5);
        ElementLink<WorldSectionElement> s4 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s4, util.vector().of(0, -2, 0), 0);
        scene.idle(10);

        scene.world().moveSection(s1, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s2, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s3, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s4, util.vector().of(0, -100, 0), 0);

        ElementLink<WorldSectionElement> d = scene.world().showIndependentSectionImmediately(single2);
        scene.world().moveSection(d, util.vector().of(0, -3, -1), 0);
        scene.effects().indicateSuccess(util.grid().at(2, 1, 2));
        scene.effects().indicateSuccess(util.grid().at(2, 2, 2));
        scene.effects().indicateSuccess(util.grid().at(3, 2, 2));
        scene.effects().indicateSuccess(util.grid().at(3, 1, 2));
        scene.world().hideIndependentSection(s1, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s2, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s3, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s4, EnumFacing.DOWN);
        scene.idle(25);

        scene.overlay().showText(60)
            .text("Their base square can be up to 3 blocks wide...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(util.grid().at(2, 2, 2), EnumFacing.NORTH));
        scene.idle(40);

        s1 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s1, util.vector().of(2, -3, 0), 0);
        scene.idle(3);
        s2 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s2, util.vector().of(2, -2, 0), 0);
        scene.idle(3);
        s3 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s3, util.vector().of(2, -1, 0), 0);
        scene.idle(3);
        s4 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s4, util.vector().of(1, -1, 0), 0);
        scene.idle(3);
        ElementLink<WorldSectionElement> s5 = scene.world().showIndependentSection(single, EnumFacing.DOWN);
        scene.world().moveSection(s5, util.vector().of(0, -1, 0), 0);
        scene.idle(10);

        scene.world().moveSection(d, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s1, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s2, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s3, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s4, util.vector().of(0, -100, 0), 0);
        scene.world().moveSection(s5, util.vector().of(0, -100, 0), 0);

        ElementLink<WorldSectionElement> t = scene.world().showIndependentSectionImmediately(single3);
        scene.world().moveSection(t, util.vector().of(0, -3, -2), 0);

        for (int i = 1; i < 4; i++)
            for (int j = 2; j < 5; j++)
                scene.effects().indicateSuccess(util.grid().at(j, i, 2));

        scene.world().hideIndependentSection(d, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s1, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s2, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s3, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s4, EnumFacing.DOWN);
        scene.world().hideIndependentSection(s5, EnumFacing.DOWN);
        scene.idle(25);

        scene.world().hideIndependentSection(t, EnumFacing.DOWN);
        scene.idle(15);

        Selection full1 = util.select().fromTo(2, 1, 0, 4, 1, 0);
        Selection full2 = util.select().fromTo(0, 1, 1, 3, 2, 2);
        Selection full3 = util.select().fromTo(1, 1, 5, 5, 3, 3);

        scene.world().showSection(full3, EnumFacing.WEST);
        scene.idle(5);
        scene.world().showSection(full2, EnumFacing.EAST);
        scene.idle(5);
        scene.world().showSection(full1, EnumFacing.WEST);
        scene.idle(10);

        Vec3d blockSurface = util.vector().blockSurface(util.grid().at(1, 3, 3), EnumFacing.NORTH);
        scene.overlay().showText(60)
            .text("...and grow in length up to 3x their diameter")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(blockSurface);
        scene.idle(40);
    }

}
