package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.oredict.DyeUtils;

import javax.annotation.Nullable;

/** Turns by a set angle. */
public class BlockValveHandle extends BlockHandCrank {
    @Nullable private final EnumDyeColor color;

    /** @param color null = copper */
    public BlockValveHandle(ModernSpec s, @Nullable EnumDyeColor color) { super(s, TileValveHandle::new); this.color = color; }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float x, float y, float z) {
        if (p.isSpectator() || !p.capabilities.allowEdit) return false;
        TileEntity t = w.getTileEntity(pos);
        if (!(t instanceof TileValveHandle)) return false;
        EnumDyeColor dye = DyeUtils.colorFromStack(p.getHeldItem(hand)).orElse(null);
        if (dye != null && dye != color) { if (!w.isRemote) ((TileValveHandle) t).recolor(AllContent.VALVE_HANDLES.get(dye)); }
        else if (!w.isRemote) ((TileValveHandle) t).turn(p.isSneaking());
        return true;
    }
}
