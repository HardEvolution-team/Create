/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.recipe.ModernRecipes;
import com.electrifiedded.archaiclib.modern.recipe.RecipeIndex;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;

/** A machine that works on the basin two blocks below. */
public abstract class TileBasinOperator extends TileKinetic {
    private boolean check = true, gone;
    /** not saved: found again after loading */
    protected ModernRecipes.Processing recipe;

    protected TileBasin basin() { return BlockBasin.at(world, pos.down(2)); }

    /** what is in the basin has changed */
    void checkBasin() { check = true; }
    void basinGone() { gone = true; }

    protected abstract RecipeIndex recipes();
    protected abstract boolean busy();
    protected abstract void begin();
    /** the basin is away or was emptied */
    protected abstract void stopWork();
    /** the same recipe fits once more */
    protected void again() {}
    protected abstract void work();
    /** client: the contents of the basin are being turned */
    public boolean stirs() { return false; }

    @Override
    public void onSpeedChanged(float before) {
        super.onSpeedChanged(before);
        check = true;
    }

    @Override
    protected final void kineticTick() {
        if (gone) { gone = false; stopWork(); sync(); return; }
        if (check) { check = false; look(); }
        work();
    }

    private void look() {
        if (speed() == 0 || !fastEnough() || busy()) return;
        TileBasin b = basin();
        if (b == null || !b.ready() || b.isEmpty()) return;
        ModernRecipes.Processing best = null;
        // the one with the most ingredients
        for (ModernRecipes.Processing r : recipes().candidates(b.items))
            if ((best == null || r.inputs.size() > best.inputs.size()) && b.make(r, true)) best = r;
        if (best == null) return;
        recipe = best;
        begin();
        sync();
    }

    protected final boolean stillFits() {
        TileBasin b = basin();
        return recipe != null && b != null && b.ready() && b.make(recipe, true);
    }

    protected final void applyRecipe() {
        TileBasin b = basin();
        if (recipe == null || b == null || !b.make(recipe, false)) return;
        com.electrifiedded.create.AllAwards.give(this, this instanceof TileMechanicalMixer ? "mechanical_mixer" : "compacting");
        if (stillFits()) again();
        b.changed();
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).expand(0, -1.5, 0).expand(0, 1, 0); }
}
