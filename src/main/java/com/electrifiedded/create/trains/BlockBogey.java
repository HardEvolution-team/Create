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

/** Two wheel sets on a rail. Made from railway casing at a station that assembles. */
public class BlockBogey extends ModernBlock implements IWrenchable {
    public final boolean large;
    BlockBogey(ModernSpec s, boolean large) { super(s, ModernProps.HORIZONTAL_AXIS); this.large = large; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public Item getItemDropped(IBlockState s, Random r, int f) { return Item.getItemFromBlock(com.electrifiedded.create.decor.AllDecor.RAILWAY_CASING); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { return new ItemStack(com.electrifiedded.create.decor.AllDecor.RAILWAY_CASING); }
    void resize(World w, BlockPos p, IBlockState s) { w.setBlockState(p, (large ? AllTrains.SMALL_BOGEY : AllTrains.LARGE_BOGEY).getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, s.getValue(ModernProps.HORIZONTAL_AXIS)), 3); }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing f) { if (!w.isRemote) resize(w, p, s); return true; }
    public static final class Tile extends TileEntity {
        /** a scene rolls it, in blocks */
        public float way, wayBefore;
        public void show(float to) { wayBefore = way; way = to; }
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(2); }
    }
}
