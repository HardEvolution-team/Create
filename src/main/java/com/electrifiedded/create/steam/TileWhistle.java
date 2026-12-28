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


public class TileWhistle extends TileModern implements IGoggleInfo {
    /** client: the sound while it blows */
    public static java.util.function.Consumer<TileWhistle> audio = t -> {};
    public BlockWhistle.Size size = BlockWhistle.Size.MEDIUM;
    public int pitch;
    boolean on;
    private float open, openBefore;
    public Object sound;

    @Nullable private TileTank tank() { IBlockState s = world.getBlockState(pos); TileEntity t = s.getBlock() instanceof BlockWhistle ? world.getTileEntity(pos.offset(BlockWhistle.holder(s))) : null; return t instanceof TileTank ? ((TileTank) t).body() : null; }
    public boolean blows() { if (!on || isInvalid()) return false; TileTank t = tank(); return t != null && t.boiler.isActive() && t.boiler.isHot(); }

    @Override
    protected void clientTick() {
        boolean b = blows();
        openBefore = open;
        open = b ? open + (1 - open) * .5f : Math.max(0, open - .4f);
        audio.accept(this);
    }
    /** how far the mouth is lifted */
    public float lift(float partial) {
        float f = openBefore + (open - openBefore) * partial;
        return open > .5f && on ? f - (float) Math.sin((world.getTotalWorldTime() + partial) / 8 * 2 * Math.PI * (4 - size.ordinal())) / 16 : f;
    }
    @Override
    public boolean addGoggleLines(List<String> l, boolean sneaking) {
        String[] n = KineticText.tr("generic.notes").split(";");
        KineticText.line(l, 0, KineticText.tr("generic.pitch", n[pitch % n.length]));
        return true;
    }
    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager m, net.minecraft.network.play.server.SPacketUpdateTileEntity p) {
        super.onDataPacket(m, p);
        // the pipe shows the size of the whistle
        world.markBlockRangeForRenderUpdate(pos, pos.up(13));
    }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("Pitch", pitch); t.setInteger("Size", size.ordinal()); t.setBoolean("Powered", on); return super.writeToNBT(t); }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        pitch = t.getInteger("Pitch");
        size = t.hasKey("Size") ? BlockWhistle.Size.values()[MathHelper.clamp(t.getInteger("Size"), 0, 2)] : BlockWhistle.Size.MEDIUM;
        on = t.getBoolean("Powered");
    }
}
