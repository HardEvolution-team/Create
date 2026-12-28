/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;

/** Goes onto a chest without opening it, sneaking or not: that decides the direction. */
public class ItemFunnel extends ItemBlock {
    private static boolean installed;

    public ItemFunnel(Block b) {
        super(b);
        if (!installed) MinecraftForge.EVENT_BUS.register(ItemFunnel.class);
        installed = true;
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) { if (e.getItemStack().getItem() instanceof ItemFunnel) e.setUseBlock(Event.Result.DENY); }

    /** above a belt it is another block, which ItemBlock would not take for its own */
    @Override
    public boolean placeBlockAt(ItemStack st, EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, IBlockState s) {
        return s.getBlock() == block ? super.placeBlockAt(st, p, w, pos, side, hx, hy, hz, s) : w.setBlockState(pos, s, 11);
    }
}
