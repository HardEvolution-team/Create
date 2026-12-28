/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.ponder.*;
import net.minecraft.item.*;
import net.minecraft.util.EnumFacing;

/** Something of a newer version, known by its name. */
public final class Ref {
    public final String id;
    Ref(String id) { this.id = id; }
    public PonderBlock block() { return PonderBlock.of(id); }
    public PonderBlock getAxisState(EnumFacing.Axis a) { PonderBlock b = block(); for (EnumFacing f : EnumFacing.VALUES) b = b.with(f.getName(), String.valueOf(f.getAxis() == a)); return b; }
    public Ref get() { return this; }
    public ItemStack stack() { return SceneBuilder.item(id); }
    public ItemStack stack(int n) { ItemStack s = stack(); s.setCount(n); return s; }

    /** the same in 16 colours */
    public static final class Dyed {
        private final String of;
        Dyed(String of) { this.of = of; }
        public Ref get(EnumDyeColor c) { return new Ref("create:" + (of.equals("nixie_tube") && c == EnumDyeColor.ORANGE ? "" : (c == EnumDyeColor.SILVER ? "light_gray" : c.getName()) + "_") + of); }
    }
}
