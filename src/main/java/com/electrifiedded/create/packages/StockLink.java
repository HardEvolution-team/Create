/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.packages;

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

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.logistics.*;

import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;

/** Tells its net what the packager under it can send. */
public class StockLink extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB BOX = box(1, 0, 1, 15, 5, 15);
    public static SoundEvent BLINK;
    public StockLink(ModernSpec s) {
        super(s, ModernProps.FACE, ModernProps.FACING4, ModernProps.POWERED);
        derived(ModernProps.POWERED);
        shape(b -> ModernShapes.towards(BOX, out(b)));
    }
    public static EnumFacing out(IBlockState s) { ModernProps.AttachFace f = s.getValue(ModernProps.FACE); return f == ModernProps.AttachFace.FLOOR ? EnumFacing.UP : f == ModernProps.AttachFace.CEILING ? EnumFacing.DOWN : s.getValue(ModernProps.FACING4); }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return false; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { s = super.getActualState(s, w, p); TileEntity t = w.getTileEntity(p); return t instanceof Tile ? s.withProperty(ModernProps.POWERED, ((Tile) t).power > 0) : s; }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        IBlockState s = getDefaultState().withProperty(ModernProps.FACE, side == EnumFacing.UP ? ModernProps.AttachFace.FLOOR : side == EnumFacing.DOWN ? ModernProps.AttachFace.CEILING : ModernProps.AttachFace.WALL);
        return s.withProperty(ModernProps.FACING4, side.getAxis().isHorizontal() ? side : side == EnumFacing.DOWN ? e.getHorizontalFacing().getOpposite() : e.getHorizontalFacing());
    }
    @Override
    public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
        super.onBlockPlacedBy(w, p, s, e, i);
        TileEntity t = w.getTileEntity(p);
        if (!w.isRemote && t instanceof Tile) { if (e instanceof EntityPlayer) ((Tile) t).placedBy = e.getUniqueID(); ((Tile) t).signal(); }
    }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) { TileEntity t = w.getTileEntity(p); if (!w.isRemote && t instanceof Tile) ((Tile) t).signal(); }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { TileEntity t = w.getTileEntity(p); if (!w.isRemote && t instanceof Tile && ((Tile) t).added) Logistics.removed(((Tile) t).net, w, p); super.breakBlock(w, p, s); }
    /** its lamp flashes */
    static void blink(World w, BlockPos p) { NBTTagCompound t = new NBTTagCompound(); t.setLong("Pos", p.toLong()); CreateNet.around(w, p.getX(), p.getY(), p.getZ(), 32, "link_blink", t); }

    public static class Tile extends Logistics.Linked {
        @Nullable UUID placedBy;
        private boolean added;
        public float glow, glowBefore;
        public EnumFacing out() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof StockLink ? StockLink.out(s) : EnumFacing.UP; }
        void signal() { int n = 0; for (EnumFacing d : EnumFacing.VALUES) if (d.getOpposite() != out()) n = Math.max(n, world.getRedstonePower(pos.offset(d), d)); if (n != power) { power = n; sync(); } }
        @Nullable
        public BlockPackager.Tile packager() {
            BlockPos p = pos.offset(out().getOpposite());
            BlockPackager.Tile t = power == 15 || !world.isBlockLoaded(p) ? null : BlockPackager.at(world, p);
            return t == null || t.joins() ? null : t;
        }
        @Override protected void serverTick() { if (added) return; added = true; Logistics.added(net, world, pos, placedBy); signal(); markDirty(); }
        @Override public void tune(UUID n) { if (added) Logistics.removed(net, world, pos); added = false; super.tune(n); }
        @Override protected void clientTick() { glowBefore = glow; glow *= .85f; if (glow < .01f) glow = 0; }
        @Override protected Object look() { return power > 0; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { if (placedBy != null) t.setUniqueId("PlacedBy", placedBy); t.setBoolean("Added", added); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); placedBy = t.hasUniqueId("PlacedBy") ? t.getUniqueId("PlacedBy") : null; added = t.getBoolean("Added"); }
    }

    /** Blocks of a net: a click on one tunes the item to its net. */
    public static class OfItem extends ItemBlock {
        public OfItem(Block b) { super(b); }
        @Nullable public static UUID net(ItemStack s) { return s.hasTagCompound() && s.getTagCompound().hasUniqueId("Freq") ? s.getTagCompound().getUniqueId("Freq") : null; }
        static void say(EntityPlayer p, String k) { p.sendStatusMessage(new TextComponentTranslation("create.logistically_linked." + k), true); }
        public static void tune(ItemStack s, EntityPlayer p, UUID n) { if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound()); s.getTagCompound().setUniqueId("Freq", n); say(p, "tuned"); }
        @Override public boolean hasEffect(ItemStack s) { return net(s) != null || super.hasEffect(s); }
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
            super.addInformation(s, w, l, f);
            if (net(s) == null) return;
            l.add(TextFormatting.GOLD + net.minecraft.util.text.translation.I18n.translateToLocal("create.logistically_linked.tooltip"));
            l.add(TextFormatting.GRAY + net.minecraft.util.text.translation.I18n.translateToLocal("create.logistically_linked.tooltip_clear"));
        }
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
            ItemStack s = p.getHeldItem(h);
            if (net(s) == null) return super.onItemRightClick(w, p, h);
            if (w.isRemote) w.playSound(p, p.getPosition(), SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM, SoundCategory.BLOCKS, .75f, 1);
            else { say(p, "cleared"); s.getTagCompound().removeTag("FreqMost"); s.getTagCompound().removeTag("FreqLeast"); if (s.getTagCompound().getSize() == 0) s.setTagCompound(null); }
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }
        /** the net of a clicked block, before the block opens */
        @Override
        public EnumActionResult onItemUseFirst(EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, EnumHand h) {
            TileEntity t = w.getTileEntity(pos);
            if (p.isSneaking() || !(t instanceof Logistics.Linked)) return EnumActionResult.PASS;
            if (!w.isRemote && ((Logistics.Linked) t).mayUse(p)) tune(p.getHeldItem(h), p, ((Logistics.Linked) t).net);
            return EnumActionResult.SUCCESS;
        }
        @Override
        public boolean placeBlockAt(ItemStack s, EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, IBlockState st) {
            if (!super.placeBlockAt(s, p, w, pos, side, hx, hy, hz, st)) return false;
            TileEntity t = w.getTileEntity(pos);
            if (w.isRemote) return true;
            if (t instanceof Logistics.Linked && net(s) != null) ((Logistics.Linked) t).tune(net(s));
            placed(s, t);
            say(p, net(s) != null ? "connected" : "new_network_started");
            return true;
        }
        protected void placed(ItemStack s, @Nullable TileEntity t) {}
    }
}
