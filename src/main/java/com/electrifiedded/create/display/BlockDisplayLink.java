/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.display;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.display.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Reads the block it sits on and writes to a place that was chosen with the item before. */
public class BlockDisplayLink extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB BOX = box(1, 0, 1, 15, 9, 15);
    public BlockDisplayLink(ModernSpec s) {
        super(s, ModernProps.FACING6, ModernProps.POWERED);
        placement(Placement.CLICKED_FACE);
        shape(b -> ModernShapes.towards(BOX, b.getValue(ModernProps.FACING6)));
    }
    @Nullable static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { com.electrifiedded.create.packages.FactoryGauge.broken(w, p); super.breakBlock(w, p, s); }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }

    private static boolean signal(World w, BlockPos p, IBlockState s) {
        for (EnumFacing d : EnumFacing.VALUES) if (d.getOpposite() != s.getValue(ModernProps.FACING6) && w.getRedstonePower(p.offset(d), d) > 0) return true;
        return false;
    }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { IBlockState s = super.getStateForPlacement(w, p, side, hx, hy, hz, meta, e); return s.withProperty(ModernProps.POWERED, signal(w, p, s)); }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        Tile t = w.isRemote ? null : at(w, p);
        if (t == null) return;
        if (from.equals(t.sourceSpot()) && t.source != null && t.source.id.equals("redstone_power")) t.read();
        boolean on = signal(w, p, s);
        if (on == s.getValue(ModernProps.POWERED)) return;
        w.setBlockState(p, s.withProperty(ModernProps.POWERED, on), 2);
        if (on || t.source == null) return;
        t.source.reset(t);
        t.transfer();
    }
    /** calls the links on a block, if they read {@code id} */
    public static void each(World w, BlockPos p, java.util.function.Consumer<Tile> c, String... id) {
        for (EnumFacing f : EnumFacing.VALUES) {
            Tile t = w.isBlockLoaded(p.offset(f)) ? at(w, p.offset(f)) : null;
            if (t != null && t.towardsSource() == f.getOpposite() && t.source != null && Arrays.asList(id).contains(t.source.id) && !t.off()) c.accept(t);
        }
    }

    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return false; }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        Tile t = at(w, p);
        if (e.isSneaking() || t == null || hand != EnumHand.MAIN_HAND) return false;
        if (!w.isRemote) return true;
        if (t.to.equals(BlockPos.ORIGIN)) e.sendStatusMessage(new TextComponentTranslation("create.display_link.invalid"), true);
        else CreateMod.proxy.openDisplayLink(t);
        return true;
    }

    public static class Tile extends TileModern implements Readout, TileMessages.Receiver, com.electrifiedded.create.packages.FactoryGauge.Partner {
        private final Set<com.electrifiedded.create.packages.FactoryGauge.Spot> gauges = new LinkedHashSet<>();
        @Override public boolean gaugeReads() { return false; }
        @Override public boolean gaugePowered() { return false; }
        @Override public void gaugeChanged(@Nullable Boolean ok) { if (source != null) read(); }
        @Override public Set<com.electrifiedded.create.packages.FactoryGauge.Spot> gauges() { return gauges; }
        @Override public boolean gaugeDisplay() { return true; }
        @Override public EnumFacing gaugeSide() { return world.getBlockState(pos).getValue(ModernProps.FACING6); }
        @Override public void onBlockGone() { com.electrifiedded.create.packages.FactoryGauge.partnerGone(world, this, pos); }
        /** from this block */
        BlockPos to = BlockPos.ORIGIN;
        @Nullable public DisplaySource source;
        private NBTTagCompound config = new NBTTagCompound();
        public int line;
        private int wait, pulses, seen = -1;
        /** client */
        public float glow, glowBefore;

        @Override public World readoutWorld() { return world; }
        @Override public BlockPos readoutPos() { return pos; }
        @Override public BlockPos sourceSpot() { return gauges.isEmpty() ? pos.offset(towardsSource()) : gauges.iterator().next().pos; }
        @Override public BlockPos targetSpot() { return pos.add(to); }
        @Override public EnumFacing towardsSource() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof BlockDisplayLink ? s.getValue(ModernProps.FACING6).getOpposite() : EnumFacing.DOWN; }
        @Override public NBTTagCompound settings() { return config; }
        boolean off() { IBlockState s = world.getBlockState(pos); return !(s.getBlock() instanceof BlockDisplayLink) || s.getValue(ModernProps.POWERED); }

        @Override protected void serverTick() { if (source != null && ++wait >= source.refreshTicks()) read(); }
        void read() { wait = 0; if (!off()) transfer(); }
        public void transfer() {
            if (!world.isBlockLoaded(targetSpot()) || !world.isBlockLoaded(sourceSpot())) return;
            DisplayTarget t = targetKind();
            if (source != null && !DisplaySource.at(world, sourceSpot()).contains(source)) { source = null; config = new NBTTagCompound(); sync(); }
            if (source == null || t == null) return;
            t.accept(line, source.cells(this), this, source);
            pulses++;
            com.electrifiedded.create.AllAwards.give(this, "display_link");
            if (source instanceof com.electrifiedded.create.trains.TrainDisplays.Arrivals) com.electrifiedded.create.AllAwards.give(this, "display_board_0");
            sync();
        }
        @Override
        public void tileMessage(EntityPlayer p, NBTTagCompound t) {
            DisplaySource s = DisplaySource.byId(t.getString("Id"));
            NBTTagCompound c = new NBTTagCompound();
            if (s != null && DisplaySource.at(world, sourceSpot()).contains(s)) {
                List<DisplaySource.Option> l = new ArrayList<>();
                s.options(this, l);
                for (DisplaySource.Option o : l) if (o.choices != null || o.max > 0) c.setInteger(o.key, MathHelper.clamp(t.getInteger(o.key), 0, o.max > 0 ? o.max : o.of.length - 1)); else { String v = t.getString(o.key); c.setString(o.key, v.length() > 64 ? v.substring(0, 64) : v); }
                // what it noted down stays
                if (s == source) for (String k : config.getKeySet()) if (!c.hasKey(k)) c.setTag(k, config.getTag(k));
            } else s = null;
            source = s;
            config = c;
            line = MathHelper.clamp(t.getInteger("TargetLine"), 0, Math.max(0, rows() - 1));
            transfer();
            sync();
        }

        @Override protected void clientTick() { glowBefore = glow; glow *= .85f; if (glow < .01f) glow = 0; }
        public float glow(float partial) { return glowBefore + (glow - glowBefore) * partial; }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            t.setTag("TargetOffset", NBTUtil.createPosTag(to));
            t.setInteger("TargetLine", line);
            t.setInteger("Pulses", pulses);
            t.setTag("Gauges", com.electrifiedded.create.packages.FactoryGauge.write(gauges));
            if (source != null) { NBTTagCompound c = config.copy(); c.setString("Id", source.id); t.setTag("Source", c); }
            return super.writeToNBT(t);
        }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            to = NBTUtil.getPosFromTag(t.getCompoundTag("TargetOffset"));
            line = t.getInteger("TargetLine");
            pulses = t.getInteger("Pulses");
            com.electrifiedded.create.packages.FactoryGauge.read(gauges, t.getTagList("Gauges", 10));
            if (seen >= 0 && seen != pulses) glow = 2;
            seen = pulses;
            config = t.getCompoundTag("Source").copy();
            source = DisplaySource.byId(config.getString("Id"));
            config.removeTag("Id");
        }
    }

    /** the first use picks the target, the second one places it */
    public static class Placer extends ItemBlock {
        private final String key;
        private final java.util.function.IntSupplier range;
        public Placer(Block b, String key, java.util.function.IntSupplier range) { super(b); this.key = key; this.range = range; }
        /** null = nothing chosen */
        @Nullable public static BlockPos chosen(ItemStack s) { NBTTagCompound t = s.getTagCompound(); return t != null && t.hasKey("SelectedPos") ? NBTUtil.getPosFromTag(t.getCompoundTag("SelectedPos")) : null; }
        @Override public boolean hasEffect(ItemStack s) { return chosen(s) != null || super.hasEffect(s); }
        private void say(EntityPlayer p, String k, boolean bad) { ITextComponent c = new TextComponentTranslation("create." + key + "." + k); if (bad) c.getStyle().setColor(TextFormatting.RED); p.sendStatusMessage(c, true); }
        protected void placed(World w, BlockPos p, BlockPos target) { Tile t = at(w, p); if (t != null) { t.to = target.subtract(p); t.sync(); } }
        private static void forget(ItemStack s) { if (s.hasTagCompound()) { s.getTagCompound().removeTag("SelectedPos"); s.getTagCompound().removeTag("SelectedDimension"); if (s.getTagCompound().isEmpty()) s.setTagCompound(null); } }

        @Override
        public EnumActionResult onItemUseFirst(EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, EnumHand hand) {
            if (w.getBlockState(pos).getBlock() == block && !p.isSneaking()) return EnumActionResult.PASS;
            ItemStack s = p.getHeldItem(hand);
            BlockPos c = chosen(s);
            if (c != null && !p.isSneaking()) return EnumActionResult.PASS;
            if (w.isRemote) return EnumActionResult.PASS;
            if (c != null) { say(p, "clear", false); forget(s); return EnumActionResult.SUCCESS; }
            say(p, "set", false);
            NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
            t.setTag("SelectedPos", NBTUtil.createPosTag(pos));
            t.setInteger("SelectedDimension", w.provider.getDimension());
            s.setTagCompound(t);
            return EnumActionResult.SUCCESS;
        }
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            ItemStack s = p.getHeldItem(hand);
            BlockPos c = chosen(s), at = w.getBlockState(pos).getBlock().isReplaceable(w, pos) ? pos : pos.offset(side);
            if (c == null) return EnumActionResult.FAIL;
            if (s.getTagCompound().getInteger("SelectedDimension") != w.provider.getDimension() || c.distanceSq(at) > (double) range.getAsInt() * range.getAsInt()) { if (!w.isRemote) say(p, "too_far", true); return EnumActionResult.FAIL; }
            ItemStack left = s;
            EnumActionResult r = super.onItemUse(p, w, pos, hand, side, hx, hy, hz);
            if (r != EnumActionResult.SUCCESS || w.isRemote) return r;
            if (w.getBlockState(at).getBlock() == block) { placed(w, at, c); say(p, "success", false); }
            forget(left);
            return r;
        }
    }
}
