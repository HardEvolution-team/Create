/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;
import com.electrifiedded.create.steam.BlockWhistle;

/** What rings when a train arrives, and its horn. */
public final class TrainSounds {
    private TrainSounds() {}
    public static SoundEvent HIGH, LOW, WHISTLE_HIGH, WHISTLE_LOW, STEAM, CHUGGA, CONFIRM, DENY, TRAIN;
    static boolean rings(Block b) { return b instanceof net.minecraft.block.BlockNote || b instanceof BlockWhistle || b == AllContent.PECULIAR_BELL || b == AllContent.HAUNTED_BELL; }
    static void play(EntityCarriage e, @Nullable MovedBlock b) {
        if (b == null) return;
        Block k = b.state.getBlock();
        SoundEvent s;
        float pitch = 1;
        if (k instanceof net.minecraft.block.BlockNote) { s = SoundEvents.BLOCK_NOTE_HARP; pitch = (float) Math.pow(2, ((b.nbt == null ? 0 : b.nbt.getByte("note")) - 12) / 12.); }
        else if (k instanceof BlockWhistle) { int z = b.nbt == null ? 1 : b.nbt.getInteger("Size"), n = b.nbt == null ? 0 : b.nbt.getInteger("Pitch"); s = z == BlockWhistle.Size.LARGE.ordinal() ? LOW : HIGH; pitch = pitch(z, n); }
        else s = k == AllContent.HAUNTED_BELL ? AllContent.HAUNTED_BELL_USE : AllContent.PECULIAR_BELL_USE;
        Vec3d v = e.place();
        e.world.playSound(null, v.x, v.y, v.z, s, SoundCategory.NEUTRAL, 5, pitch);
    }
    private static float pitch(int size, int n) { return (float) Math.pow(2, ((size == BlockWhistle.Size.SMALL.ordinal() ? 12 : 0) - n) / 12.); }
    /** by its first whistle */
    static void honk(EntityCarriage e, boolean on) {
        for (Carriage c : e.carriage.train.carriages) for (List<BlockPos> l : c.body.bells.values()) for (BlockPos p : l) {
            MovedBlock b = c.body.blocks.get(p);
            if (b == null || !(b.state.getBlock() instanceof BlockWhistle) || b.nbt == null) continue;
            Vec3d v = e.place();
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("E", e.getEntityId());
            t.setBoolean("On", on);
            t.setBoolean("Low", b.nbt.getInteger("Size") == BlockWhistle.Size.LARGE.ordinal());
            t.setFloat("Pitch", pitch(b.nbt.getInteger("Size"), b.nbt.getInteger("Pitch")));
            CreateNet.around(e.world, v.x, v.y, v.z, 128, "honk", t);
            return;
        }
    }
    static void at(World w, BlockPos p, SoundEvent s, float volume, float pitch) { w.playSound(null, p, s, SoundCategory.PLAYERS, volume, pitch); }
}
