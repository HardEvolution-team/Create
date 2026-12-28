/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.kinetics.KineticConfig;
import com.electrifiedded.archaiclib.modern.recipe.RecipeIndex;
import com.electrifiedded.create.AllRecipes;
import net.minecraft.block.Block;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fluids.FluidTank;

public class TileMechanicalMixer extends TileBasinOperator {
    /** the whisk is down at DOWN and up again at END */
    private static final int DOWN = 20, END = 40;
    private boolean running;
    private int ticks, left = -1;

    @Override protected float minimumSpeed() { return KineticConfig.mediumRpm; }
    @Override protected RecipeIndex recipes() { return AllRecipes.MIXER; }
    @Override protected boolean busy() { return running; }
    @Override public boolean stirs() { return running && ticks <= DOWN; }
    @Override protected void begin() { running = true; ticks = 0; left = -1; }
    @Override protected void again() { ticks = DOWN; }

    @Override
    protected void stopWork() {
        if (!running) return;
        running = false;
        ticks = 0;
        left = -1;
    }

    /** lets the whisk come up when the power fails */
    private void step() {
        if (speed() != 0 && fastEnough()) return;
        if (ticks < DOWN) ticks = END - ticks;
        else if (ticks == DOWN) ticks++;
    }

    @Override
    protected void work() {
        if (!running) return;
        if (ticks >= END) { stopWork(); checkBasin(); sync(); return; }
        step();
        if (ticks == DOWN) {
            if (left < 0) {
                float slowness = recipe == null || recipe.time == 0 ? 1 : recipe.time / 100f;
                left = Math.max(1, MathHelper.log2(Math.max(1, (int) (512 / Math.abs(speed())))) * MathHelper.ceil(slowness * 15) + 1);
                TileBasin b = basin();
                if (b != null && !(b.fluidIn.isEmpty() && b.fluidOut.isEmpty()))
                    world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SWIM, SoundCategory.BLOCKS, .3f, Math.abs(speed()) < 65 ? .75f : 1.5f);
            } else if (--left == 0) {
                ticks++;
                left = -1;
                applyRecipe();
                sync();
            }
        }
        if (ticks != DOWN) ticks++;
        markDirty();
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        if (!running) return;
        if (ticks >= END) { running = false; ticks = 0; return; }
        if (ticks == DOWN) stir();
        step();
        if (ticks != DOWN) ticks++;
    }

    private void stir() {
        if (Math.abs(speed()) >= 65 || (world.getTotalWorldTime() & 1) == 0)
            world.playSound(pos.getX() + .5, pos.getY() - 1, pos.getZ() + .5, SoundEvents.BLOCK_GRAVEL_BREAK, SoundCategory.BLOCKS, .09f, .5f + world.rand.nextFloat() * .1f, false);
        TileBasin b = basin();
        if (b == null) return;
        for (int i = 0; i < b.items.getSlots(); i++) {
            ItemStack s = b.items.getStackInSlot(i);
            if (!s.isEmpty()) spill(EnumParticleTypes.ITEM_CRACK, Item.getIdFromItem(s.getItem()), s.getMetadata());
        }
        for (FluidTank t : b.tanks())
            if (t.getFluidAmount() > 0 && t.getFluid().getFluid().getBlock() != null) spill(EnumParticleTypes.BLOCK_CRACK, Block.getStateId(t.getFluid().getFluid().getBlock().getDefaultState()));
    }

    private void spill(EnumParticleTypes p, int... args) {
        double a = world.rand.nextDouble() * Math.PI * 2, c = a + Math.toRadians(speed() > 0 ? 25 : -25);
        double x = Math.sin(a) * .25, z = Math.cos(a) * .25;
        world.spawnParticle(p, pos.getX() + .5 + x, pos.getY() - 1.25, pos.getZ() + .5 + z, Math.sin(c) * .25 - x, .25, Math.cos(c) * .25 - z, args);
    }

    // ---- drawing ----

    /** blocks the whisk hangs lower than its model */
    public float whisk(float partial) {
        float o = 0;
        if (running) {
            float n = ticks < DOWN ? (ticks + partial) / 20 : ticks == DOWN ? 1 : (END - ticks - partial) / 20;
            o = (2 - MathHelper.cos((float) (n * Math.PI))) / 2 - .5f;
        }
        return o + 7 / 16f;
    }

    /** speed of the whisk against the cogwheel */
    public float whiskFactor() { return !running ? 1 : ticks >= 15 && ticks <= DOWN ? 4 : 2; }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Running", running);
        t.setInteger("Ticks", ticks);
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        running = t.getBoolean("Running");
        ticks = t.getInteger("Ticks");
        super.readFromNBT(t);
    }
}
