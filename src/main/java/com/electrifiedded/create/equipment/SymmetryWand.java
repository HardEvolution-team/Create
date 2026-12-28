/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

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
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

import com.electrifiedded.archaiclib.modern.build.*;
import com.electrifiedded.archaiclib.modern.item.ModernItem;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.world.BlockEvent;

/** Repeats in its mirror what the player builds, from any slot of the hotbar. */
public class SymmetryWand extends ModernItem implements MenuMessages.Receiver {
    public SymmetryWand() { stacksTo(1); rarity(EnumRarity.UNCOMMON); }

    @Nullable public static BlockPos centre(ItemStack s) { return s.getItem() instanceof SymmetryWand && s.hasTagCompound() && s.getTagCompound().getBoolean("On") ? BlockPos.fromLong(s.getTagCompound().getLong("Centre")) : null; }
    public static Mirrors mirror(ItemStack s) { return s.hasTagCompound() ? Mirrors.values()[MathHelper.clamp(s.getTagCompound().getInteger("Mirror"), 0, 2)] : Mirrors.PLANE; }
    public static int way(ItemStack s) { return s.hasTagCompound() ? MathHelper.clamp(s.getTagCompound().getInteger("Way"), 0, mirror(s).ways.length - 1) : 0; }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing side, float hx, float hy, float hz) {
        ItemStack s = p.getHeldItem(h);
        p.getCooldownTracker().setCooldown(this, 5);
        if (p.isSneaking()) { if (w.isRemote) CreateMod.proxy.openWand(s, h); return EnumActionResult.SUCCESS; }
        if (w.isRemote || h != EnumHand.MAIN_HAND) return EnumActionResult.SUCCESS;
        int way = p.getHorizontalFacing().getAxis() == EnumFacing.Axis.Z ? 0 : 1;
        if (mirror(s) == Mirrors.CROSS) { float a = Math.abs(p.rotationYawHead % 90); way = a > 22 && a < 67 ? 1 : 0; }
        else if (mirror(s) == Mirrors.TRIPLE) way = 0;
        s.setTagInfo("On", new NBTTagByte((byte) 1));
        s.setTagInfo("Way", new NBTTagInt(way));
        s.setTagInfo("Centre", new NBTTagLong(pos.offset(side).toLong()));
        return EnumActionResult.SUCCESS;
    }
    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        ItemStack s = p.getHeldItem(h);
        if (p.isSneaking()) { if (w.isRemote) CreateMod.proxy.openWand(s, h); p.getCooldownTracker().setCooldown(this, 5); }
        else if (!w.isRemote && s.hasTagCompound()) s.setTagInfo("On", new NBTTagByte((byte) 0));
        return new ActionResult<>(EnumActionResult.SUCCESS, s);
    }
    @Override
    public void heldMessage(EntityPlayer p, EnumHand hand, NBTTagCompound t) {
        ItemStack s = p.getHeldItem(hand);
        s.setTagInfo("Mirror", new NBTTagInt(MathHelper.clamp(t.getInteger("Mirror"), 0, 2)));
        s.setTagInfo("Way", new NBTTagInt(MathHelper.clamp(t.getInteger("Way"), 0, 1)));
    }

    // ---- while building ----

    /** the copies are not copied */
    private static boolean busy;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.PlaceEvent e) {
        if (busy || e.getWorld().isRemote || e instanceof BlockEvent.MultiPlaceEvent) return;
        EntityPlayer p = e.getPlayer();
        World w = e.getWorld();
        IBlockState s = e.getPlacedBlock();
        if (p == null || Item.getItemFromBlock(s.getBlock()) == Items.AIR) return;
        for (ItemStack i : hotbar(p)) {
            BlockPos c = centre(i);
            if (c == null || c.distanceSq(e.getPos()) > (double) CreateConfig.wandRange * CreateConfig.wandRange) continue;
            List<BlockPos> done = new ArrayList<>();
            done.add(e.getPos());
            busy = true;
            try {
                for (Map.Entry<BlockPos, IBlockState> m : mirror(i).apply(c, way(i), e.getPos(), s).entrySet()) {
                    BlockPos q = m.getKey();
                    IBlockState n = m.getValue(), old = w.getBlockState(q);
                    if (!w.isBlockLoaded(q) || w.isOutsideBuildHeight(q) || !w.isBlockModifiable(p, q) || !old.getBlock().isReplaceable(w, q) || old == n) continue;
                    AxisAlignedBB b = n.getCollisionBoundingBox(w, q);
                    if (b != null && !w.checkNoEntityCollision(b.offset(q))) continue;
                    List<ItemStack> cost = p.isCreative() ? Collections.emptyList() : ItemCost.of(w, e.getPos(), s);
                    if (!has(p, cost, e.getItemInHand(), done.size())) continue;
                    BlockSnapshot snap = BlockSnapshot.getBlockSnapshot(w, q);
                    w.setBlockState(q, n, 3);
                    if (net.minecraftforge.event.ForgeEventFactory.onPlayerBlockPlace(p, snap, EnumFacing.UP, e.getHand()).isCanceled()) { snap.restore(true, false); continue; }
                    ItemCost.pay(p, cost);
                    done.add(q);
                }
            } finally { busy = false; }
            show(w, c, done);
        }
    }
    /** the block that is just being placed is still in the hand */
    private static boolean has(EntityPlayer p, @Nullable List<ItemStack> cost, ItemStack held, int placed) {
        if (p.isCreative()) return true;
        if (cost == null) return false;
        for (ItemStack c : cost) {
            int n = ItemCost.like(c, held) ? -1 : 0;
            for (int i = 0; i < p.inventory.getSizeInventory(); i++) if (ItemCost.like(c, p.inventory.getStackInSlot(i))) n += p.inventory.getStackInSlot(i).getCount();
            if (n < c.getCount()) return false;
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void broken(BlockEvent.BreakEvent e) {
        World w = e.getWorld();
        EntityPlayer p = e.getPlayer();
        if (busy || w.isRemote || p == null) return;
        for (ItemStack i : hotbar(p)) {
            BlockPos c = centre(i);
            if (c == null || c.distanceSq(e.getPos()) > (double) CreateConfig.wandRange * CreateConfig.wandRange) continue;
            List<BlockPos> done = new ArrayList<>();
            done.add(e.getPos());
            busy = true;
            try {
                for (BlockPos q : mirror(i).apply(c, way(i), e.getPos(), e.getState()).keySet()) {
                    if (!w.isBlockLoaded(q)) continue;
                    IBlockState s = w.getBlockState(q);
                    if (s.getBlock().isAir(s, w, q) || !w.isBlockModifiable(p, q) || !p.isCreative() && (s.getBlock() != e.getState().getBlock() || s.getBlockHardness(w, q) < 0)) continue;
                    if (p instanceof EntityPlayerMP && net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(w, ((EntityPlayerMP) p).interactionManager.getGameType(), (EntityPlayerMP) p, q) == -1) continue;
                    w.playEvent(2001, q, Block.getStateId(s));
                    TileEntity t = w.getTileEntity(q);
                    boolean drops = !p.isCreative() && s.getBlock().canHarvestBlock(w, q, p);
                    s.getBlock().onBlockHarvested(w, q, s, p);
                    if (!s.getBlock().removedByPlayer(s, w, q, p, drops)) continue;
                    if (!p.isCreative()) p.getHeldItemMainhand().onBlockDestroyed(w, s, q, p);
                    if (drops) s.getBlock().harvestBlock(w, p, q, s, t, p.getHeldItemMainhand());
                    done.add(q);
                }
            } finally { busy = false; }
            show(w, c, done);
        }
    }
    private static List<ItemStack> hotbar(EntityPlayer p) { List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < 9; i++) if (p.inventory.getStackInSlot(i).getItem() instanceof SymmetryWand) l.add(p.inventory.getStackInSlot(i)); return l; }
    private static void show(World w, BlockPos from, List<BlockPos> to) {
        if (to.size() < 2) return;
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        for (BlockPos p : to) l.appendTag(new NBTTagLong(p.toLong()));
        t.setLong("From", from.toLong());
        t.setTag("To", l);
        CreateNet.around(w, from.getX(), from.getY(), from.getZ(), 64, "symmetry", t);
    }
}
