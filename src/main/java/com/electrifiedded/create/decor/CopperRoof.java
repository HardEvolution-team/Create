/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;

import java.util.*;

/** Copper tiles and shingles that turn green with time; an axe scrapes one stage off. */
public final class CopperRoof {
    private CopperRoof() {}

    public static final String[] AGES = {"", "exposed_", "weathered_", "oxidized_"};
    private static final Map<Block, Block> OLDER = new IdentityHashMap<>(), YOUNGER = new IdentityHashMap<>();
    private static final Map<Block, Integer> AGE = new IdentityHashMap<>();

    public static boolean is(Block b) { return AGE.containsKey(b); }
    public static int age(Block b) { return AGE.get(b); }

    static void init(ModernContent c) {
        for (String kind : new String[]{"copper_shingle", "copper_tile"}) {
            Block[] last = null;
            for (int i = 0; i < 4; i++) {
                ModernSpec s = ModernSpec.of(Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 1).randomTicks();
                Block full = c.block(AGES[i] + kind + "s", new Full(s));
                Block[] now = {full, c.block(AGES[i] + kind + "_slab", new Slab(s.copy())), c.block(AGES[i] + kind + "_stairs", new Stairs(full.getDefaultState(), s.copy()))};
                for (int j = 0; j < 3; j++) {
                    AGE.put(now[j], i);
                    if (last != null) { OLDER.put(last[j], now[j]); YOUNGER.put(now[j], last[j]); }
                }
                last = now;
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static void change(World w, BlockPos p, IBlockState s, Block to) { w.setBlockState(p, to.getStateFromMeta(s.getBlock().getMetaFromState(s)), 3); }

    static void tick(World w, BlockPos pos, IBlockState s, Random r) {
        Block next = OLDER.get(s.getBlock());
        if (w.isRemote || next == null || !CreateConfig.copperAges || r.nextFloat() >= .05688889f) return;
        int age = age(s.getBlock()), older = 0, same = 0;
        for (BlockPos p : BlockPos.getAllInBoxMutable(pos.add(-4, -4, -4), pos.add(4, 4, 4))) {
            if (Math.abs(p.getX() - pos.getX()) + Math.abs(p.getY() - pos.getY()) + Math.abs(p.getZ() - pos.getZ()) > 4 || p.equals(pos) || !w.isBlockLoaded(p)) continue;
            Integer a = AGE.get(w.getBlockState(p).getBlock());
            if (a == null) continue;
            // a younger one nearby holds it back
            if (a < age) return;
            if (a > age) older++; else same++;
        }
        float f = (older + 1f) / (older + same + 1f);
        if (r.nextFloat() < f * f * (age == 0 ? .75f : 1)) change(w, pos, s, next);
    }

    static boolean scrape(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand) {
        Block to = YOUNGER.get(s.getBlock());
        ItemStack h = p.getHeldItem(hand);
        if (to == null || !(h.getItem() instanceof ItemAxe)) return false;
        if (w.isRemote) return true;
        change(w, pos, s, to);
        w.playSound(null, pos, SoundEvents.BLOCK_GRAVEL_HIT, SoundCategory.BLOCKS, 1, 1.4f);
        h.damageItem(1, p);
        return true;
    }

    private static final class Full extends ModernBlock {
        Full(ModernSpec s) { super(s); looksAround(); }
        @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { super.updateTick(w, pos, s, r); tick(w, pos, s, r); }
        @Override public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand h, EnumFacing f, float x, float y, float z) { return scrape(w, pos, s, p, h); }
    }
    private static final class Slab extends ModernSlab {
        Slab(ModernSpec s) { super(s); setTickRandomly(true); }
        @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { tick(w, pos, s, r); }
        @Override public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand h, EnumFacing f, float x, float y, float z) { return scrape(w, pos, s, p, h); }
        @Override public IBlockState getExtendedState(IBlockState s, IBlockAccess w, BlockPos pos) { return new PlacedState(s, w, pos); }
    }
    private static final class Stairs extends ModernStairs {
        Stairs(IBlockState b, ModernSpec s) { super(b, s); setTickRandomly(true); }
        @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { tick(w, pos, s, r); }
        @Override public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand h, EnumFacing f, float x, float y, float z) { return scrape(w, pos, s, p, h); }
        @Override public IBlockState getExtendedState(IBlockState s, IBlockAccess w, BlockPos pos) { return new PlacedState(s, w, pos); }
    }
}
