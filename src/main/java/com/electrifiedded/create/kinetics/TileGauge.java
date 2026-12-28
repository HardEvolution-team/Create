package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import net.minecraft.util.text.TextFormatting;

import java.util.List;

/** The dial position follows from the synced speed and stress, on both sides. */
public abstract class TileGauge extends TileKinetic {
    private float dial, before;

    /** 0..1, above 1 = beyond the scale */
    public abstract float target();
    public abstract int color();

    /** client */
    public float dial(float partial) { return before + (dial - before) * partial; }

    @Override
    protected void clientTick() {
        super.clientTick();
        before = dial;
        dial += (target() - dial) * .125f;
        if (dial > 1 && world.rand.nextBoolean()) dial -= (dial - 1) * world.rand.nextFloat();
    }

    static int mix(int a, int b, float t) {
        int c = 0;
        for (int i = 0; i < 24; i += 8) c |= Math.round((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * t) << i;
        return c;
    }

    @Override public boolean addGoggleLines(List<String> l, boolean sneaking) { KineticText.line(l, 0, KineticText.tr("gui.gauge.info_header")); return true; }

    public static class Speed extends TileGauge {
        @Override
        public float target() {
            float s = Math.abs(speed()), m = KineticConfig.mediumRpm, f = KineticConfig.fastRpm;
            return s == 0 ? 0 : s < m ? s / m * .45f : s < f ? .45f + (s - m) / (f - m) * .3f : .75f + (s - f) / Math.max(1, KineticConfig.maxRpm - f) * .375f;
        }
        @Override
        public int color() {
            float s = Math.abs(speed());
            return mix(s >= KineticConfig.fastRpm ? 0xFF55FF : s >= KineticConfig.mediumRpm ? 0x0084FF : 0x22FF22, 0xFFFFFF, .25f);
        }

        @Override
        public boolean addGoggleLines(List<String> l, boolean sneaking) {
            super.addGoggleLines(l, sneaking);
            KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr("gui.speedometer.title"));
            KineticText.line(l, 0, KineticText.speed(theoreticalSpeed(), isOverstressed()));
            return true;
        }
    }

    public static class Stress extends TileGauge {
        @Override
        public float target() {
            if (!KineticConfig.stress) return 0;
            if (isOverstressed()) return 1.125f;
            return theoreticalSpeed() == 0 || networkCapacity() == 0 ? 0 : networkStress() / networkCapacity();
        }
        @Override public int color() { float t = target(); return t < .5f ? mix(0x00FF00, 0xFFFF00, t * 2) : t < 1 ? mix(0xFFFF00, 0xFF0000, t * 2 - 1) : 0xFF0000; }

        /** the other parts do not tell the clients about each change */
        @Override protected void networkState(float cap, float str, int size) { super.networkState(cap, str, size); sync(); if (rpm != 0) { com.electrifiedded.create.AllAwards.give(this, "stressometer"); if (cap > 0 && Math.abs(str / cap - 1) < 1e-4) com.electrifiedded.create.AllAwards.give(this, "stressometer_maxed"); } }

        @Override
        public boolean addGoggleLines(List<String> l, boolean sneaking) {
            if (!KineticConfig.stress) return false;
            super.addGoggleLines(l, sneaking);
            double cap = networkCapacity(), left = cap - networkStress(), part = networkStress() / (cap == 0 ? 1 : cap);
            KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr("gui.stressometer.title"));
            if (theoreticalSpeed() == 0) { KineticText.line(l, 0, KineticText.noRotation()); return true; }
            KineticText.line(l, 0, KineticText.stress(part));
            KineticText.line(l, 0, TextFormatting.GRAY + KineticText.tr("gui.stressometer.capacity"));
            KineticText.line(l, 1, KineticText.stressColor(part) + KineticText.su(left) + (left == cap ? "" : TextFormatting.GRAY + " / " + TextFormatting.DARK_GRAY + KineticText.su(cap)));
            return true;
        }
    }
}
