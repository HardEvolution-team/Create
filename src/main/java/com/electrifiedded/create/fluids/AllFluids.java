/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.fluids;

import net.minecraft.block.Block;
import net.minecraft.util.math.*;
import javax.annotation.Nullable;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.archaiclib.legacy.fluid.LegacyFluids;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraft.block.material.Material;
import com.electrifiedded.create.Reference;

/** Fluids under plain names, so that those of other mods count as the same. */
public final class AllFluids {
    private AllFluids() {}
    /** in the world; null if another mod brings the block */
    @Nullable public static Block HONEY, CHOCOLATE;

    private static ResourceLocation tex(String n) { return new ResourceLocation(Reference.MOD_ID, "fluid/" + n); }
    private static Fluid make(String n) {
        boolean ours = !FluidRegistry.isFluidRegistered(n);
        Fluid f = LegacyFluids.create(n, tex(n + "_still"), tex(n + "_flow"), 0xFFFFFFFF);
        return ours ? f.setUnlocalizedName("create." + n) : f;
    }

    /** before the recipes are read */
    public static void init(ModernContent c) {
        HONEY = placed(c, make("honey"), 2000, 1400, 6);
        CHOCOLATE = placed(c, make("chocolate"), 1500, 1400, 5);
        make("milk");
        make("tea");
        PotionFluid.register(tex("potion_still"), tex("potion_flow"));
    }

    @Nullable
    private static Block placed(ModernContent c, Fluid f, int viscosity, int density, int quanta) {
        FluidRegistry.addBucketForFluid(f);
        if (f.getBlock() != null) return null;
        f.setViscosity(viscosity).setDensity(density);
        BlockFluidClassic b = new BlockFluidClassic(f, Material.WATER);
        b.setQuantaPerBlock(quanta);
        b.setTickRate(25);
        return c.blockOnly(f.getName(), b);
    }
}
