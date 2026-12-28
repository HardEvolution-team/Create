/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.belt;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.logistics.Carried;
import com.electrifiedded.archaiclib.modern.placement.PlacementHelpers;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.CreateConfig;
import com.electrifiedded.create.belt.BlockBelt.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.*;

/** The wrench shortens and cuts belts, the belt item makes them longer and joins them. */
final class BeltSlicer {
    private BeltSlicer() {}

    private static double along(Vec3d hit, BlockPos v) { return hit.x * v.getX() + hit.y * v.getY() + hit.z * v.getZ(); }

    /** on the outer half of the first or last block */
    private static boolean atEnd(IBlockState s, Vec3d hit) {
        Part p = s.getValue(BlockBelt.PART);
        return (p == Part.START || p == Part.END) && along(hit, BlockBelt.vector(s)) > 0 == (p == Part.END);
    }

    private static void sound(World w, BlockPos pos, net.minecraft.util.SoundEvent e, float pitch) { w.playSound(null, pos, e, SoundCategory.PLAYERS, .5f, pitch); }

    private static void setPart(World w, BlockPos pos, Part p) { TileKinetic.switchState(w, pos, w.getBlockState(pos).withProperty(BlockBelt.PART, p)); }

    /** connects the belt at this place again and puts items on it */
    private static void restore(World w, BlockPos pos, List<Carried> items) {
        TileBelt.init(w, pos);
        TileBelt t = BlockBelt.at(w, pos), c = t == null ? null : t.controllerTile();
        if (c == null) return;
        for (Carried i : items) { i.prevPosition = i.position; i.segment = -1; c.line().add(i); }
        c.sync();
    }

    /** server side */
    static boolean cut(World w, BlockPos pos, TileBelt t, EntityPlayer p, Vec3d hit) {
        TileBelt c = t.controllerTile();
        if (c == null || c.length == 2) return false;
        List<BlockPos> chain = BlockBelt.chain(w, c.getPos());
        if (chain == null || chain.size() != c.length) return false;
        IBlockState s = t.rotorState();
        BlockPos v = BlockBelt.vector(s);
        return atEnd(s, hit) ? shorten(w, pos, s, v, chain, p) : split(w, pos, t, along(hit, v) > 0, v, chain, p);
    }

    private static boolean shorten(World w, BlockPos pos, IBlockState s, BlockPos v, List<BlockPos> chain, EntityPlayer p) {
        Part part = s.getValue(BlockBelt.PART);
        boolean end = part == Part.END;
        BlockPos next = end ? pos.subtract(v) : pos.add(v);
        TileBelt c = BlockBelt.at(w, chain.get(0));
        // what lies on the lost block falls off
        List<Carried> all = TileBelt.dissolve(w, chain), stay = new ArrayList<>();
        for (Carried i : all) {
            if (end ? i.position > chain.size() - 1 : i.position <= 1) { net.minecraft.inventory.InventoryHelper.spawnItemStack(w, pos.getX(), pos.getY() + 1, pos.getZ(), i.stack); continue; }
            if (!end) i.position--;
            stay.add(i);
        }
        boolean pulley = w.getBlockState(next).getValue(BlockBelt.PART) == Part.PULLEY;
        BlockBelt.busy = true;
        try {
            WrenchItem.breakEffect(w, pos, w.getBlockState(pos));
            w.setBlockToAir(pos);
        } finally { BlockBelt.busy = false; }
        setPart(w, next, part);
        restore(w, next, stay);
        if (pulley && !p.isCreative()) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(AllContent.SHAFT));
        return true;
    }

    private static boolean split(World w, BlockPos pos, TileBelt t, boolean after, BlockPos v, List<BlockPos> chain, EntityPlayer p) {
        // number of blocks that stay with the start
        int first = t.index + (after ? 1 : 0);
        if (first < 2 || chain.size() - first < 2) return false;
        BlockPos a = chain.get(first - 1), b = chain.get(first);
        if (!p.isCreative()) {
            int shafts = 0;
            for (BlockPos q : new BlockPos[]{a, b}) if (w.getBlockState(q).getValue(BlockBelt.PART) == Part.MIDDLE) shafts++;
            Item shaft = Item.getItemFromBlock(AllContent.SHAFT);
            if (p.inventory.clearMatchingItems(AllContent.BELT_CONNECTOR, -1, 0, null) < 1 || shafts > 0 && p.inventory.clearMatchingItems(shaft, -1, 0, null) < shafts) return false;
            p.inventory.clearMatchingItems(AllContent.BELT_CONNECTOR, -1, 1, null);
            if (shafts > 0) p.inventory.clearMatchingItems(shaft, -1, shafts, null);
        }
        List<Carried> all = TileBelt.dissolve(w, chain), one = new ArrayList<>(), two = new ArrayList<>();
        for (Carried i : all) if (i.position <= first) one.add(i); else { i.position -= first; two.add(i); }
        setPart(w, a, Part.END);
        setPart(w, b, Part.START);
        sound(w, pos, SoundEvents.BLOCK_CLOTH_HIT, 2.3f);
        restore(w, a, one);
        restore(w, b, two);
        return true;
    }

    /** Both sides. @return false = not at an end */
    static boolean connect(World w, BlockPos pos, TileBelt t, EntityPlayer p, Vec3d hit) {
        IBlockState s = t.rotorState();
        TileBelt c = t.controllerTile();
        if (c == null || !atEnd(s, hit)) return false;
        if (w.isRemote) return true;
        BlockPos v = BlockBelt.vector(s);
        boolean end = s.getValue(BlockBelt.PART) == Part.END;
        BlockPos next = end ? pos.add(v) : pos.subtract(v);
        List<BlockPos> chain = BlockBelt.chain(w, c.getPos());
        if (chain == null || chain.size() != c.length || c.length >= CreateConfig.maxBeltLength || !w.isBlockModifiable(p, next)) return true;
        if (PlacementHelpers.free(w, next)) extend(w, pos, next, t, end, chain);
        else join(w, pos, next, t, end, v, chain, p);
        return true;
    }

    private static void extend(World w, BlockPos pos, BlockPos next, TileBelt t, boolean end, List<BlockPos> chain) {
        List<Carried> items = TileBelt.dissolve(w, chain);
        if (!end) for (Carried i : items) i.position++;
        w.setBlockState(next, w.getBlockState(pos), 3);
        TileBelt n = BlockBelt.at(w, next);
        if (n != null) { n.slope = t.slope; n.color = t.color; n.sync(); }
        setPart(w, pos, Part.MIDDLE);
        sound(w, pos, SoundEvents.BLOCK_CLOTH_PLACE, 1);
        restore(w, pos, items);
    }

    private static void join(World w, BlockPos pos, BlockPos next, TileBelt t, boolean end, BlockPos v, List<BlockPos> chain, EntityPlayer p) {
        TileBelt o = BlockBelt.at(w, next), oc = o == null ? null : o.controllerTile();
        if (oc == null || oc == t.controllerTile()) return;
        BlockPos ov = BlockBelt.vector(o.rotorState());
        boolean flip = ov.equals(BlockPos.ORIGIN.subtract(v));
        boolean sideways = t.slope == Slope.SIDEWAYS, otherSideways = o.slope == Slope.SIDEWAYS;
        if (!flip && !ov.equals(v) || sideways != otherSideways) return;
        // vertical belts of different shaft directions
        if (t.rotorState().getValue(BlockBelt.FACING).getAxis() != o.rotorState().getValue(BlockBelt.FACING).getAxis()) return;
        // it must be the near end of the other belt
        Part near = o.rotorState().getValue(BlockBelt.PART);
        if (near != (end != flip ? Part.START : Part.END)) return;
        List<BlockPos> other = BlockBelt.chain(w, oc.getPos());
        if (other == null || other.size() != oc.length || other.size() + chain.size() > CreateConfig.maxBeltLength) return;

        List<Carried> mine = TileBelt.dissolve(w, chain), its = TileBelt.dissolve(w, other);
        if (flip) for (Carried i : its) i.position = other.size() - i.position;
        for (Carried i : end ? its : mine) i.position += end ? chain.size() : other.size();
        for (BlockPos q : other) {
            TileBelt b = BlockBelt.at(w, q);
            if (b == null) continue;
            b.color = t.color;
            if (!flip) continue;
            b.slope = b.slope.flip();
            IBlockState s = w.getBlockState(q);
            Part part = s.getValue(BlockBelt.PART);
            TileKinetic.switchState(w, q, s.withProperty(BlockBelt.FACING, s.getValue(BlockBelt.FACING).getOpposite())
                    .withProperty(BlockBelt.PART, part == Part.START ? Part.END : part == Part.END ? Part.START : part));
        }
        setPart(w, pos, Part.MIDDLE);
        setPart(w, next, Part.MIDDLE);
        sound(w, pos, SoundEvents.BLOCK_CLOTH_HIT, 1.3f);
        if (!p.isCreative()) {
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(AllContent.SHAFT, 2));
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(AllContent.BELT_CONNECTOR));
        }
        mine.addAll(its);
        restore(w, pos, mine);
    }
}
