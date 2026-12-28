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

import com.electrifiedded.archaiclib.modern.build.Brushes;
import com.electrifiedded.archaiclib.modern.item.ModernItem;

/** Shapes the land from afar. */
public class Worldshaper extends ModernItem implements MenuMessages.Receiver {
    public static SoundEvent ZAP;
    private static final int REACH = 128;
    public Worldshaper() { stacksTo(1); rarity(EnumRarity.EPIC); }

    /** Brush, A, B, C, Tool, Pattern, Where, Block, Swap */
    public static NBTTagCompound tag(ItemStack s) { if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound()); return s.getTagCompound(); }
    private static <T> T pick(T[] l, int i) { return l[MathHelper.clamp(i, 0, l.length - 1)]; }
    public static Brushes brush(NBTTagCompound t) { return pick(Brushes.values(), t.getInteger("Brush")); }
    public static Brushes.Tool tool(NBTTagCompound t) { return pick(Brushes.Tool.values(), t.getInteger("Tool")); }
    @Nullable public static IBlockState block(ItemStack s) { if (!s.hasTagCompound() || !s.getTagCompound().hasKey("Block")) return null; IBlockState b = NBTUtil.readBlockState(s.getTagCompound().getCompoundTag("Block")); return b.getBlock() == Blocks.AIR ? null : b; }
    private static boolean ready(ItemStack s) { return s.hasTagCompound() && s.getTagCompound().hasKey("Brush"); }

    @Nullable public static RayTraceResult aim(EntityPlayer p) { Vec3d a = p.getPositionEyes(1); RayTraceResult r = p.world.rayTraceBlocks(a, a.add(p.getLookVec().scale(REACH)), false, false, false); return r == null || r.typeOfHit != RayTraceResult.Type.BLOCK ? null : r; }
    /** what it would change now */
    public static List<BlockPos> covered(EntityPlayer p, ItemStack s, @Nullable RayTraceResult r) {
        if (r == null || !ready(s)) return new ArrayList<>();
        NBTTagCompound t = s.getTagCompound();
        int a = t.getInteger("A"), b = t.getInteger("B"), c = t.getInteger("C");
        Brushes q = brush(t);
        return q.cover(p.world, r.getBlockPos().add(q.offset(a, b, c, r.sideHit, pick(Brushes.Where.values(), t.getInteger("Where")))), r.sideHit, a, b, c, tool(t));
    }
    /** the one of two whose turn it is */
    @Nullable
    public static ItemStack active(EntityPlayer p) {
        ItemStack m = p.getHeldItemMainhand(), o = p.getHeldItemOffhand();
        boolean two = o.getItem() instanceof Worldshaper;
        if (m.getItem() instanceof Worldshaper && !(two && m.hasTagCompound() && m.getTagCompound().getBoolean("Swap"))) return m;
        return two ? o : null;
    }

    @Override public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing side, float hx, float hy, float hz) { return onItemRightClick(w, p, h).getType(); }
    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        ItemStack s = p.getHeldItem(h);
        if (p.isSneaking()) { if (w.isRemote) CreateMod.proxy.openShaper(s, h); p.getCooldownTracker().setCooldown(this, 10); return new ActionResult<>(EnumActionResult.SUCCESS, s); }
        boolean main = h == EnumHand.MAIN_HAND, two = p.getHeldItem(main ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND).getItem() instanceof Worldshaper;
        if (main && two && tag(s).getBoolean("Swap")) return new ActionResult<>(EnumActionResult.PASS, s);
        if (two) tag(p.getHeldItemMainhand()).setBoolean("Swap", main);
        String no = !ready(s) ? "shiftRightClickToSet" : tool(tag(s)).needsBlock() && block(s) == null ? "leftClickToSet" : null;
        if (no != null) {
            if (!w.isRemote) { TextComponentTranslation t = new TextComponentTranslation("create.terrainzapper." + no); t.getStyle().setColor(TextFormatting.RED); p.sendStatusMessage(t, true); w.playSound(null, p.getPosition(), AllEquipment.DENY, SoundCategory.PLAYERS, 1, 1); }
            return new ActionResult<>(EnumActionResult.FAIL, s);
        }
        p.getCooldownTracker().setCooldown(this, 2);
        RayTraceResult r = aim(p);
        if (w.isRemote || r == null || !p.capabilities.allowEdit) return new ActionResult<>(EnumActionResult.SUCCESS, s);
        List<BlockPos> l = covered(p, s, r);
        Brushes.thin(l, pick(Brushes.Pattern.values(), tag(s).getInteger("Pattern")), w.rand);
        brush(tag(s)).run(w, l, r.sideHit, tool(tag(s)), block(s), q -> w.isBlockModifiable(p, q), q -> {});
        w.playSound(null, p.posX, p.posY, p.posZ, ZAP, SoundCategory.PLAYERS, .3f, .9f + w.rand.nextFloat() * .2f);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("By", p.getEntityId());
        t.setBoolean("Main", main);
        t.setDouble("X", r.hitVec.x); t.setDouble("Y", r.hitVec.y); t.setDouble("Z", r.hitVec.z);
        CreateNet.around(w, p.posX, p.posY, p.posZ, 64, "zap", t);
        return new ActionResult<>(EnumActionResult.SUCCESS, s);
    }

    /** a left click takes the block */
    @SubscribeEvent
    public static void select(PlayerInteractEvent.LeftClickBlock e) {
        ItemStack s = e.getItemStack();
        if (!(s.getItem() instanceof Worldshaper) || e.getEntityPlayer().isSneaking()) return;
        e.setCanceled(true);
        World w = e.getWorld();
        IBlockState b = w.getBlockState(e.getPos());
        if (w.isRemote || b.getBlock().hasTileEntity(b) || b == block(s) || com.electrifiedded.archaiclib.modern.build.ItemCost.of(w, e.getPos(), b) == null) return;
        tag(s).setTag("Block", NBTUtil.writeBlockState(new NBTTagCompound(), b));
        w.playSound(null, e.getEntityPlayer().getPosition(), AllEquipment.CONFIRM, SoundCategory.PLAYERS, .5f, .8f);
    }

    @Override
    public void heldMessage(EntityPlayer p, EnumHand hand, NBTTagCompound t) {
        NBTTagCompound to = tag(p.getHeldItem(hand));
        Brushes b = brush(t);
        to.setInteger("Brush", b.ordinal());
        String[] k = {"A", "B", "C"};
        for (int i = 0; i < 3; i++) to.setInteger(k[i], b.spreads() && i > 0 ? MathHelper.clamp(t.getInteger(k[i]), 0, 1) : MathHelper.clamp(t.getInteger(k[i]), b.min(i), b.max(i)));
        to.setInteger("Tool", Arrays.asList(b.tools()).contains(tool(t)) ? tool(t).ordinal() : b.tools()[0].ordinal());
        to.setInteger("Pattern", MathHelper.clamp(t.getInteger("Pattern"), 0, 5));
        to.setInteger("Where", MathHelper.clamp(t.getInteger("Where"), 0, 2));
    }
    @Override public boolean canDestroyBlockInCreative(World w, BlockPos p, ItemStack s, EntityPlayer e) { return false; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        super.addInformation(s, w, l, f);
        IBlockState b = block(s);
        if (b != null) l.add(TextFormatting.DARK_GRAY + net.minecraft.util.text.translation.I18n.translateToLocalFormatted("create.terrainzapper.usingBlock", TextFormatting.GRAY + b.getBlock().getLocalizedName()));
    }
}
