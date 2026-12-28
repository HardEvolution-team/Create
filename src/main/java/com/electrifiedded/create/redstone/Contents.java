/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.redstone;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.redstone.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** What a tile holds, whatever side it shows it on. */
public final class Contents {
    private Contents() {}

    @Nullable
    private static <T> T any(@Nullable TileEntity t, net.minecraftforge.common.capabilities.Capability<T> c, EnumFacing side) {
        if (t == null || t.isInvalid()) return null;
        T r = t.getCapability(c, null);
        if (r != null) return r;
        r = t.getCapability(c, side);
        for (int i = 0; r == null && i < 6; i++) r = t.getCapability(c, EnumFacing.VALUES[i]);
        return r;
    }
    @Nullable public static net.minecraftforge.items.IItemHandler items(@Nullable TileEntity t, EnumFacing side) { return any(t, net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side); }
    @Nullable public static net.minecraftforge.fluids.capability.IFluidHandler fluids(@Nullable TileEntity t, EnumFacing side) { return any(t, net.minecraftforge.fluids.capability.CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side); }
    static boolean has(@Nullable TileEntity t, EnumFacing side) { return items(t, side) != null || fluids(t, side) != null; }
}
