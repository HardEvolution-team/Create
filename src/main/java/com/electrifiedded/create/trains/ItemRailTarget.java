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

/** Stations, signals and observers: first a rail is chosen, then the block is set near it. */
public class ItemRailTarget extends ItemBlock {
    private final Class<? extends EdgePoint> kind;
    ItemRailTarget(Block b, Class<? extends EdgePoint> k) { super(b); kind = k; }
    public Class<? extends EdgePoint> kind() { return kind; }
    @Nullable public static NBTTagCompound chosen(ItemStack s) { return s.getItem() instanceof ItemRailTarget ? s.getSubCompound("Rail") : null; }
    private static void forget(ItemStack s) { s.removeSubCompound("Rail"); if (s.getTagCompound() != null && s.getTagCompound().isEmpty()) s.setTagCompound(null); }
    @Override public boolean hasEffect(ItemStack s) { return chosen(s) != null; }
    private static void say(EntityPlayer p, String k, @Nullable TextFormatting c) { if (p.world.isRemote) return; ITextComponent t = new TextComponentTranslation("create.track_target." + k); if (c != null) t.getStyle().setColor(c); p.sendStatusMessage(t, true); }

    boolean choose(EntityPlayer p, ItemStack s, BlockPos rail, boolean front, @Nullable BlockPos curve, int segment) {
        String no = RailTarget.problem(p.world, rail, front, curve, segment, kind);
        if (no != null) { say(p, no, TextFormatting.RED); TrainSounds.at(p.world, rail, TrainSounds.DENY, .5f, 1); return false; }
        NBTTagCompound t = s.getOrCreateSubCompound("Rail");
        t.setLong("Pos", rail.toLong());
        t.setBoolean("Front", front);
        if (curve == null) t.removeTag("Curve"); else { t.setLong("Curve", curve.toLong()); t.setInteger("Segment", segment); }
        say(p, "set", null);
        TrainSounds.at(p.world, rail, AllContent.CONTROLLER_CLICK, 1, 1);
        return true;
    }
    static void install() {
        CreateNet.onServer("track_wide", (p, t) -> BlockTrack.ItemTrack.WIDE.put(p.getUniqueID(), t.getBoolean("On")));
        // a bend is broken as a block is
        CreateNet.onServer("curve_break", (p, t) -> {
            BlockPos r = BlockPos.fromLong(t.getLong("Pos")), to = BlockPos.fromLong(t.getLong("Curve"));
            if (!p.world.isBlockLoaded(r) || p.isSpectator() || !p.capabilities.allowEdit || p.getDistanceSq(r) > (CreateConfig.trackLength + 16) * (CreateConfig.trackLength + 16)) return;
            BlockTrack.Tile a = BlockTrack.at(p.world, r);
            Curve c = a == null ? null : a.curves.get(to);
            if (c == null || c.bounds().grow(8).contains(p.getPositionVector()) == false) return;
            BlockTrack.Tile b = BlockTrack.at(p.world, to);
            a.remove(to);
            if (b != null) b.remove(r);
            BlockPos at = new BlockPos(c.at(.5));
            p.world.playEvent(2001, at, Block.getStateId(BlockTrack.PLAIN.getDefaultState()));
            if (p.isCreative()) return;
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(BlockTrack.PLAIN, c.cost()));
            if (c.girder) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(AllContent.GIRDER, c.cost() * 2));
        });
        CreateNet.onServer("station_names", (p, t) -> {
            Railways q = Railways.of(p.world);
            if (q == null) return;
            Set<String> l = new TreeSet<>();
            for (RailGraph g : q.graphs.values()) for (EdgePoint e : g.points.values()) if (e instanceof Station.Point && l.size() < 200) l.add(((Station.Point) e).name);
            NBTTagCompound n = new NBTTagCompound();
            NBTTagList k = new NBTTagList();
            for (String s : l) k.appendTag(new NBTTagString(s));
            n.setTag("Names", k);
            CreateNet.toPlayer(p, "station_names", n);
        });
        // a click on a bend, which is no block
        CreateNet.onServer("rail_choose", (p, t) -> {
            ItemStack s = p.getHeldItemMainhand();
            BlockPos r = BlockPos.fromLong(t.getLong("Pos"));
            if (s.getItem() instanceof ItemRailTarget && p.world.isBlockLoaded(r) && p.getDistanceSq(r) < (CreateConfig.trackLength + 16) * (CreateConfig.trackLength + 16)) ((ItemRailTarget) s.getItem()).choose(p, s, r, t.getBoolean("Front"), BlockPos.fromLong(t.getLong("Curve")), t.getInteger("Segment"));
        });
    }
    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing f, float x, float y, float z) {
        ItemStack s = p.getHeldItem(h);
        IBlockState b = w.getBlockState(pos);
        NBTTagCompound c = chosen(s);
        if (p.isSneaking() && c != null) {
            if (!w.isRemote) { say(p, "clear", null); forget(s); TrainSounds.at(w, pos, AllContent.CONTROLLER_CLICK, 1, .5f); }
            return EnumActionResult.SUCCESS;
        }
        if (BlockTrack.is(b)) return w.isRemote || choose(p, s, pos, b.getValue(BlockTrack.SHAPE).nearest(p.getLookVec())[1].x > 0, null, 0) ? EnumActionResult.SUCCESS : EnumActionResult.FAIL;
        if (c == null) { say(p, "missing", TextFormatting.RED); return EnumActionResult.FAIL; }
        BlockPos rail = BlockPos.fromLong(c.getLong("Pos")), at = b.getBlock().isReplaceable(w, pos) ? pos : pos.offset(f);
        double r = c.hasKey("Curve") ? CreateConfig.trackLength + 16 : 16;
        if (rail.distanceSq(at) >= r * r) { say(p, "too_far", TextFormatting.RED); return EnumActionResult.FAIL; }
        NBTTagCompound keep = c.copy();
        ItemStack hand = s.copy();
        EnumActionResult e = super.onItemUse(p, w, pos, h, f, x, y, z);
        if (w.isRemote || e != EnumActionResult.SUCCESS) return e;
        TileEntity t = w.getTileEntity(at);
        if (t instanceof RailTarget.Holder) {
            if (getBlock() == AllTrains.SIGNAL) com.electrifiedded.create.AllAwards.give(p, "track_signal");
            RailTarget g = ((RailTarget.Holder) t).railTarget();
            g.rail = rail.subtract(at);
            g.front = keep.getBoolean("Front");
            g.curve = keep.hasKey("Curve") ? BlockPos.fromLong(keep.getLong("Curve")).subtract(at) : null;
            g.segment = keep.getInteger("Segment");
            t.markDirty();
            if (t instanceof com.electrifiedded.archaiclib.modern.block.TileModern) ((TileModern) t).sync();
        }
        if (!s.isEmpty()) forget(s);
        say(p, "success", TextFormatting.GREEN);
        return e;
    }
}
