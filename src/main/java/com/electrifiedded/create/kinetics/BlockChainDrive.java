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

import net.minecraft.block.properties.PropertyEnum;

/**
 * Encased chain drives in a row turn together. Axis, part and direction of the chain are more states than 1.12 can
 * save in a block, so the chain is kept in the tile.
 */
public class BlockChainDrive extends BlockKinetic {
    public enum Part implements IStringSerializable {
        START, MIDDLE, END, NONE;
        @Override public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);

    public BlockChainDrive(ModernSpec s) {
        super(s, TileChainDrive::new, ModernProps.AXIS, PART, ModernProps.ALONG_FIRST);
        init();
    }
    protected BlockChainDrive(ModernSpec s, java.util.function.Supplier<? extends TileChainDrive> t) {
        super(s, t, ModernProps.AXIS, PART, ModernProps.ALONG_FIRST, ModernProps.POWERED);
        init();
    }
    private void init() {
        setDefaultState(getDefaultState().withProperty(PART, Part.NONE));
        derived(PART, ModernProps.ALONG_FIRST);
    }

    @Override
    public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
        net.minecraft.tileentity.TileEntity t = w.getTileEntity(pos);
        return t instanceof TileChainDrive ? s.withProperty(PART, ((TileChainDrive) t).part).withProperty(ModernProps.ALONG_FIRST, ((TileChainDrive) t).along) : s;
    }

    @Override public boolean shouldCheckWeakPower(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return false; }

    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState s) {
        super.onBlockAdded(w, pos, s);
        TileKinetic t = tileAt(w, pos);
        if (!w.isRemote && t instanceof TileChainDrive) ((TileChainDrive) t).relink();
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) {
        super.neighborChanged(s, w, pos, b, from);
        if (w.isRemote || pos.distanceSq(from) != 1) return;
        TileKinetic t = tileAt(w, pos);
        BlockPos d = from.subtract(pos);
        if (t instanceof TileChainDrive) ((TileChainDrive) t).link(EnumFacing.getFacingFromVector(d.getX(), d.getY(), d.getZ()));
    }

    @Override
    public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) {
        TileKinetic t = tileAt(w, pos);
        if (!(t instanceof TileChainDrive)) return false;
        TileChainDrive c = (TileChainDrive) t;
        // a linked part turns around its chain
        if (c.part != Part.NONE) side = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, c.chainAxis());
        IBlockState to = wrenchTurn(s, side);
        if (to == s) return false;
        c.turnTo(to);
        return true;
    }
}
