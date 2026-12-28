/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.goggles.Goggles;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.*;
import com.electrifiedded.create.kinetics.BlockGearbox;
import com.electrifiedded.create.processing.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.SoundEvents;

/** What turning parts sound like from near, and the ring of sparks that shows which way they turn. */
final class Humming {
    private Humming() {}
    private static final SoundScapes.Kind KINETIC = new SoundScapes.Kind("kinetic").loop(SoundEvents.ENTITY_MINECART_INSIDE, .25f, 1), COGS = new SoundScapes.Kind("cogs").loop(AllContent.COGS, 1.5f, 1),
            MILLING = new SoundScapes.Kind("milling").tap(SoundEvents.BLOCK_STONE_HIT, 1.545f, .75f, 1).tap(SoundEvents.BLOCK_GRAVEL_PLACE, .425f, .75f, 2),
            CRUSHING = new SoundScapes.Kind("crushing").tap(SoundEvents.BLOCK_STONE_HIT, 1.545f, .75f, 1).tap(SoundEvents.BLOCK_GRAVEL_PLACE, .425f, .75f, 2).tap(SoundEvents.BLOCK_METAL_PLACE, 2, 1.75f, 2);

    static void install() {
        SoundScapes.loudest = CreateConfig.ambientSounds;
        TileKinetic.humming = t -> {
            if (!SoundScapes.listens()) return;
            float p = SoundScapes.pitch(t.speed());
            SoundScapes.play(KINETIC, t.getPos(), p);
            IBlockState s = t.rotorState();
            if (IRotor.cogOf(s) != IRotor.Cog.NONE || s.getBlock() instanceof BlockGearbox) SoundScapes.play(COGS, t.getPos(), p);
            if (t instanceof TileMillstone && ((TileMillstone) t).grinds()) SoundScapes.play(MILLING, t.getPos(), p);
        };
        TileCrusher.humming = t -> { if (SoundScapes.listens()) SoundScapes.play(CRUSHING, t.getPos(), 1); };
        TileKinetic.sparks = t -> {
            IBlockState s = t.rotorState();
            if (!(s.getBlock() instanceof IRotor) || !Goggles.isWearing(Minecraft.getMinecraft().player)) return;
            IRotor.Cog c = IRotor.cogOf(s);
            float v = Math.abs(t.speed()), r = c == IRotor.Cog.LARGE ? 1.125f : c == IRotor.Cog.SMALL ? .65f : .5f;
            int kind = v >= KineticConfig.fastRpm ? 2 : v >= KineticConfig.mediumRpm ? 1 : 0;
            SpinParticle.ring(t.getWorld(), t.getPos(), ((IRotor) s.getBlock()).rotorAxis(s), new int[]{0x22FF22, 0x0084FF, 0xFF55FF}[kind], r, r * 1.3f, (10 + 10 * kind) * Math.signum(t.speed()));
        };
    }
}
