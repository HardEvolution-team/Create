/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.recipe.IHeater;
import net.minecraft.util.IStringSerializable;

import java.util.Locale;

public enum BlazeHeat implements IStringSerializable {
    NONE(IHeater.COLD), SMOULDERING(IHeater.WARM), FADING(IHeater.HEATED), KINDLED(IHeater.HEATED), SEETHING(IHeater.SUPERHEATED);

    public final int heat;
    BlazeHeat(int h) { heat = h; }
    @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    public boolean atLeast(BlazeHeat o) { return ordinal() >= o.ordinal(); }
    /** the next one with a blaze in it, round and round */
    BlazeHeat next() { return values()[ordinal() % 4 + 1]; }
}
