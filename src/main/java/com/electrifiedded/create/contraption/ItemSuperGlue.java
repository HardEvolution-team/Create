/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.v1710.api.network.*;
import com.electrifiedded.create.AllContent;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;

import java.util.*;

/** Two clicks glue all blocks between them; a hit takes the glue off. The client chooses, see GluePreview. */
public class ItemSuperGlue extends Item {
    public static final int REACH = 24;
    private static ArchaicChannel channel;

    public ItemSuperGlue() { setMaxStackSize(1); setMaxDamage(99); }

    @SuppressWarnings("unchecked")
    public static void install() { channel = new ArchaicChannel("create_glue", Glue.class); }
    public static void glue(BlockPos a, BlockPos b) { channel.sendToServer(new Glue(a, b, -1)); }
    public static void remove(EntityGlue g) { channel.sendToServer(new Glue(BlockPos.ORIGIN, BlockPos.ORIGIN, g.getEntityId())); }

    /** blocks of the box that hang together with the first one */
    public static Set<BlockPos> reached(World w, BlockPos a, BlockPos b) {
        AxisAlignedBB box = new AxisAlignedBB(a).union(new AxisAlignedBB(b));
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> q = new ArrayDeque<>();
        q.add(a);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (!box.contains(new Vec3d(p.getX() + .5, p.getY() + .5, p.getZ() + .5)) || seen.contains(p) || !MoveRules.isNeeded(w.getBlockState(p), w, p)) continue;
            seen.add(p);
            for (EnumFacing f : EnumFacing.VALUES) q.add(p.offset(f));
        }
        return seen;
    }
    private static int most(BlockPos a, BlockPos b) { return Math.max(Math.abs(a.getX() - b.getX()), Math.max(Math.abs(a.getY() - b.getY()), Math.abs(a.getZ() - b.getZ()))); }
    public static boolean fits(World w, BlockPos a, BlockPos b) { return !a.equals(b) && most(a, b) < REACH && reached(w, a, b).contains(b); }

    public static final class Glue extends AbstractPacket {
        private long a, b;
        private int remove;
        public Glue() {}
        Glue(BlockPos a, BlockPos b, int remove) { this.a = a.toLong(); this.b = b.toLong(); this.remove = remove; }
        @Override public void writeTo(ByteBuf o, Side s) { o.writeLong(a).writeLong(b).writeInt(remove); }
        @Override public void readFrom(ByteBuf i, Side s) { a = i.readLong(); b = i.readLong(); remove = i.readInt(); }
        @Override
        public void execute(Side side, EntityPlayer p) {
            if (!side.isServer() || p.isSpectator() || !p.capabilities.allowEdit) return;
            ItemStack held = p.getHeldItemMainhand();
            if (held.getItem() != AllContent.SUPER_GLUE) return;
            World w = p.world;
            if (remove >= 0) {
                net.minecraft.entity.Entity e = w.getEntityByID(remove);
                if (!(e instanceof EntityGlue) || !e.getEntityBoundingBox().intersects(p.getEntityBoundingBox().grow(50))) return;
                w.playSound(null, p.getPosition(), SoundEvents.BLOCK_SLIME_BREAK, SoundCategory.PLAYERS, .5f, .5f);
                e.setDead();
                return;
            }
            BlockPos x = BlockPos.fromLong(a), y = BlockPos.fromLong(b);
            if (p.getDistanceSq(x) > 50 * 50 || p.getDistanceSq(y) > 50 * 50 || most(x, y) >= REACH || !w.isBlockLoaded(x) || !w.isBlockLoaded(y) || !fits(w, x, y)) return;
            w.spawnEntity(new EntityGlue(w, new AxisAlignedBB(x).union(new AxisAlignedBB(y))));
            held.damageItem(1, p);
            com.electrifiedded.create.AllAwards.give(p, "super_glue");
            w.playSound(null, y, SoundEvents.BLOCK_SLIME_PLACE, SoundCategory.BLOCKS, .5f, .95f);
        }
    }
}
