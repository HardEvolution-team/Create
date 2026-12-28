/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.steam;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.fluids.BlockTank;
import com.electrifiedded.create.fluids.TileTank;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;


/** Only for show. */
public class BlockFlywheel extends BlockKinetic {
    public BlockFlywheel(ModernSpec s) {
        super(s, TileFlywheel::new, ModernProps.AXIS);
        turning();
        AxisAlignedBB b = box(0, 0, 0, 16, 16, 16);
        shape(b);
    }
    public static class TileFlywheel extends TileKinetic {
        private float shown, angle, before;
        @Override
        protected void clientTick() {
            super.clientTick();
            shown += (speed() - shown) / 64;
            if (Math.abs(speed() - shown) < 1 / 64f) shown = speed();
            before = angle;
            angle += degreesPerTick(shown);
            if (Math.abs(angle) > 360) { float whole = angle - angle % 360; angle -= whole; before -= whole; }
        }
        public float angle(float partial) { return before + (angle - before) * partial; }
        @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(2); }
    }
}
