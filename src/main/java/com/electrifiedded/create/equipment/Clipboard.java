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

/** Lists to tick off, to be held or hung up; also copies the settings of a block to another one. */
public final class Clipboard {
    private Clipboard() {}
    public static final int PAGES = 51, LINES = 60;
    /** how the item looks */
    public static final int EMPTY = 0, WRITTEN = 1, EDITED = 2;

    public static final class Entry {
        public boolean checked;
        public String text;
        public ItemStack icon = ItemStack.EMPTY;
        public int amount;
        public Entry(boolean c, String t) { checked = c; text = t; }
    }

    // ---- what is written on it: Pages, Page, Type, ReadOnly, Copied ----

    public static List<List<Entry>> pages(@Nullable NBTTagCompound t) {
        List<List<Entry>> r = new ArrayList<>();
        if (t != null) for (NBTBase b : t.getTagList("Pages", 10)) {
            List<Entry> l = new ArrayList<>();
            for (NBTBase c : ((NBTTagCompound) b).getTagList("Entries", 10)) {
                NBTTagCompound e = (NBTTagCompound) c;
                Entry x = new Entry(e.getBoolean("Checked"), e.getString("Text"));
                if (e.hasKey("Icon")) { x.icon = new ItemStack(e.getCompoundTag("Icon")); x.amount = e.getInteger("Amount"); }
                l.add(x);
            }
            r.add(l);
        }
        return r;
    }
    public static NBTTagList write(List<List<Entry>> pages) {
        NBTTagList r = new NBTTagList();
        for (List<Entry> p : pages) {
            NBTTagList l = new NBTTagList();
            for (Entry e : p) {
                NBTTagCompound t = new NBTTagCompound();
                if (e.checked) t.setBoolean("Checked", true);
                t.setString("Text", e.text);
                if (!e.icon.isEmpty()) { t.setTag("Icon", e.icon.writeToNBT(new NBTTagCompound())); t.setInteger("Amount", e.amount); }
                l.appendTag(t);
            }
            NBTTagCompound t = new NBTTagCompound();
            t.setTag("Entries", l);
            r.appendTag(t);
        }
        return r;
    }
    /** a new one with these pages, for other blocks that write lists */
    public static ItemStack written(List<List<Entry>> pages, boolean readOnly) {
        ItemStack s = new ItemStack(AllContent.CLIPBOARD);
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("Pages", write(pages));
        t.setByte("Type", (byte) WRITTEN);
        if (readOnly) t.setBoolean("ReadOnly", true);
        s.setTagCompound(t);
        return s;
    }
    /** the lines of the page that was open last */
    public static List<Entry> open(ItemStack s) { List<List<Entry>> l = pages(s.getTagCompound()); return l.isEmpty() ? new ArrayList<>() : l.get(MathHelper.clamp(s.getTagCompound().getInteger("Page"), 0, l.size() - 1)); }
    public static List<String> lines(ItemStack s) { List<String> r = new ArrayList<>(); for (Entry e : open(s)) r.add(e.text); return r; }

    /** from a client: only the pages change. @return null if nothing is left */
    @Nullable
    private static NBTTagCompound edited(@Nullable NBTTagCompound old, NBTTagCompound from) {
        NBTTagCompound t = old == null ? new NBTTagCompound() : old;
        if (t.getBoolean("ReadOnly") && t.getBoolean("Shut")) return t;
        List<List<Entry>> was = pages(t), l = pages(from);
        boolean fixed = t.getBoolean("ReadOnly");
        if (l.size() > PAGES) l = l.subList(0, PAGES);
        for (int i = 0; i < l.size(); i++) {
            List<Entry> p = l.get(i), o = i < was.size() ? was.get(i) : Collections.emptyList();
            if (p.size() > LINES) p.subList(LINES, p.size()).clear();
            for (int k = 0; k < p.size(); k++) {
                Entry e = p.get(k);
                StringBuilder b = new StringBuilder();
                for (char c : e.text.toCharArray()) if (c == '\n' || ChatAllowedCharacters.isAllowedCharacter(c)) b.append(c);
                e.text = b.length() > 512 ? b.substring(0, 512) : b.toString();
                // pictures of items are not made here
                boolean known = false;
                for (Entry x : o) if (ItemStack.areItemStacksEqual(x.icon, e.icon)) known = true;
                if (!known) e.icon = ItemStack.EMPTY;
            }
        }
        if (fixed) {
            // only the ticks
            for (int i = 0; i < Math.min(was.size(), l.size()); i++) for (int k = 0; k < Math.min(was.get(i).size(), l.get(i).size()); k++) was.get(i).get(k).checked = l.get(i).get(k).checked;
            l = was;
        }
        if (l.isEmpty()) { for (String k : new String[]{"Pages", "Page", "Type"}) t.removeTag(k); return t.isEmpty() ? null : t; }
        t.setTag("Pages", write(l));
        t.setInteger("Page", MathHelper.clamp(from.getInteger("Page"), 0, l.size() - 1));
        t.setByte("Type", (byte) WRITTEN);
        return t;
    }

    // ---- hung up ----

    public static class OfBlock extends ModernBlock {
        public static final PropertyBool HAS_TEXT = PropertyBool.create("written");
        private static final AxisAlignedBB FLOOR = box(3, 0, 1, 13, 1, 15), CEILING = box(3, 15, 1, 13, 16, 15), WALL = box(3, 1, 0, 13, 15, 1);
        public OfBlock(ModernSpec s) {
            super(s, ModernProps.FACE, ModernProps.FACING4, HAS_TEXT);
            derived(HAS_TEXT);
            shape(b -> ModernShapes.fromSouth(b.getValue(ModernProps.FACE) == ModernProps.AttachFace.FLOOR ? FLOOR : b.getValue(ModernProps.FACE) == ModernProps.AttachFace.CEILING ? CEILING : WALL, b.getValue(ModernProps.FACING4)));
        }
        @Nullable static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
        @Override public boolean hasTileEntity(IBlockState s) { return true; }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
        @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { Tile t = at(w, p); return s.withProperty(HAS_TEXT, t != null && t.content != null); }
        @Override
        public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
            IBlockState s = super.getStateForPlacement(w, p, side, hx, hy, hz, meta, e);
            return s.getValue(ModernProps.FACE) == ModernProps.AttachFace.WALL ? s : s.withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4).getOpposite());
        }
        private static EnumFacing out(IBlockState s) { ModernProps.AttachFace f = s.getValue(ModernProps.FACE); return f == ModernProps.AttachFace.FLOOR ? EnumFacing.UP : f == ModernProps.AttachFace.CEILING ? EnumFacing.DOWN : s.getValue(ModernProps.FACING4); }
        private static boolean holds(World w, BlockPos p, EnumFacing out) { p = p.offset(out.getOpposite()); return !w.getBlockState(p).getBlock().isReplaceable(w, p); }
        @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing side) { return super.canPlaceBlockOnSide(w, p, side) && holds(w, p, side); }
        @Override
        public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
            if (w.isRemote || holds(w, p, out(s))) return;
            dropBlockAsItem(w, p, s, 0);
            w.setBlockToAir(p);
        }
        @Override
        public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
            Tile t = at(w, p);
            if (t != null && !w.isRemote && i.hasTagCompound()) { t.content = i.getTagCompound().copy(); if (t.content.getByte("Type") == EDITED) t.content.setByte("Type", (byte) WRITTEN); t.sync(); }
        }
        static ItemStack stack(@Nullable Tile t) { ItemStack s = new ItemStack(AllContent.CLIPBOARD); if (t != null && t.content != null) s.setTagCompound(t.content.copy()); return s; }
        @Override public void getDrops(NonNullList<ItemStack> l, IBlockAccess w, BlockPos p, IBlockState s, int fortune) { l.add(stack(at(w, p))); }
        // the tile has to be there for the drops
        @Override public boolean removedByPlayer(IBlockState s, World w, BlockPos p, EntityPlayer e, boolean harvest) { return harvest || super.removedByPlayer(s, w, p, e, false); }
        @Override public void harvestBlock(World w, EntityPlayer e, BlockPos p, IBlockState s, @Nullable TileEntity t, ItemStack tool) { super.harvestBlock(w, e, p, s, t, tool); w.setBlockToAir(p); }
        @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult r, World w, BlockPos p, EntityPlayer e) { return stack(at(w, p)); }

        /** one hit is enough, into the hand */
        private void collect(World w, BlockPos p, EntityPlayer e) {
            if (e instanceof FakePlayer || w.isRemote || !w.isBlockModifiable(e, p)) return;
            ItemStack s = stack(at(w, p));
            w.playEvent(2001, p, Block.getStateId(w.getBlockState(p)));
            w.setBlockToAir(p);
            if (e.getHeldItemMainhand().isEmpty()) e.setHeldItem(EnumHand.MAIN_HAND, s);
            else ItemHandlerHelper.giveItemToPlayer(e, s);
        }
        @Override public void onBlockClicked(World w, BlockPos p, EntityPlayer e) { collect(w, p, e); }
        @Override
        public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            if (e.isSneaking()) { collect(w, p, e); return true; }
            Tile t = at(w, p);
            if (w.isRemote && t != null) CreateMod.proxy.openClipboard(t.content, t, hand);
            return true;
        }
    }

    public static class Tile extends TileModern implements TileMessages.Receiver {
        @Nullable public NBTTagCompound content;
        /** who wrote last, to not disturb this one */
        public int writer = -1;
        @Override public void tileMessage(EntityPlayer p, NBTTagCompound t) { content = edited(content, t); writer = p.getEntityId(); sync(); }
        @Override protected Object look() { return content != null; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { if (content != null) t.setTag("Content", content.copy()); t.setInteger("Writer", writer); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); content = t.hasKey("Content") ? t.getCompoundTag("Content") : null; writer = t.getInteger("Writer"); if (world != null && world.isRemote) CreateMod.proxy.clipboardChanged(this); }
    }

    // ---- held ----

    public static class OfItem extends ItemBlock implements MenuMessages.Receiver {
        public OfItem(Block b) {
            super(b);
            addPropertyOverride(new ResourceLocation(Reference.MOD_ID, "clipboard_type"), new IItemPropertyGetter() {
                @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
                @Override public float apply(ItemStack s, @Nullable World w, @Nullable EntityLivingBase e) { return s.hasTagCompound() ? s.getTagCompound().getByte("Type") : EMPTY; }
            });
        }
        @Override public int getItemStackLimit(ItemStack s) { return s.hasTagCompound() ? 1 : 64; }
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing side, float hx, float hy, float hz) {
            return p.isSneaking() ? super.onItemUse(p, w, pos, h, side, hx, hy, hz) : onItemRightClick(w, p, h).getType();
        }
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
            ItemStack s = p.getHeldItem(h);
            if (h == EnumHand.OFF_HAND) return new ActionResult<>(EnumActionResult.PASS, s);
            p.getCooldownTracker().setCooldown(this, 10);
            if (w.isRemote) CreateMod.proxy.openClipboard(s.getTagCompound(), null, h);
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }
        @Override
        public void heldMessage(EntityPlayer p, EnumHand hand, NBTTagCompound t) {
            ItemStack s = p.getHeldItem(hand);
            // one of a stack
            ItemStack one = s.getCount() > 1 ? s.splitStack(1) : s;
            one.setTagCompound(edited(one.getTagCompound(), t));
            if (one != s) ItemHandlerHelper.giveItemToPlayer(p, one);
        }
    }

    // ---- settings of blocks ----

    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void copy(PlayerInteractEvent.RightClickBlock e) { use(e, e.getFace(), false); }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void paste(PlayerInteractEvent.LeftClickBlock e) { use(e, e.getFace(), true); }

    private static void use(PlayerInteractEvent e, @Nullable EnumFacing side, boolean paste) {
        ItemStack s = e.getItemStack();
        EntityPlayer p = e.getEntityPlayer();
        World w = e.getWorld();
        if (side == null || s.getItem() != Item.getItemFromBlock(AllContent.CLIPBOARD) || p.isSpectator() || p.isSneaking() || !p.capabilities.allowEdit) return;
        TileEntity t = w.getTileEntity(e.getPos());
        if (t instanceof Tile) {
            stop(e);
            if (!w.isRemote) take(s, (Tile) t);
            if (!w.isRemote) say(p, "copied_from_clipboard", w, e.getPos());
            return;
        }
        if (t == null || !w.isBlockModifiable(p, e.getPos())) return;
        NBTTagCompound now = com.electrifiedded.archaiclib.modern.value.ValueCopy.copy(t, side);
        if (now.isEmpty() || paste && (!s.hasTagCompound() || !s.getTagCompound().hasKey("Copied"))) return;
        stop(e);
        if (w.isRemote) return;
        if (paste) { if (com.electrifiedded.archaiclib.modern.value.ValueCopy.paste(p, t, side, s.getTagCompound().getCompoundTag("Copied"), false)) say(p, "pasted_to", w, e.getPos()); return; }
        s.setTagInfo("Copied", now);
        s.setTagInfo("Type", new NBTTagByte((byte) WRITTEN));
        say(p, "copied_from", w, e.getPos());
    }
    private static void stop(PlayerInteractEvent e) { e.setCanceled(true); if (e instanceof PlayerInteractEvent.RightClickBlock) e.setCancellationResult(EnumActionResult.SUCCESS); }
    private static void say(EntityPlayer p, String k, World w, BlockPos at) {
        ITextComponent n = new ItemStack(w.getBlockState(at).getBlock()).getTextComponent(), t = new TextComponentTranslation("create.clipboard." + k, new TextComponentTranslation(w.getBlockState(at).getBlock().getTranslationKey() + ".name"));
        t.getStyle().setColor(TextFormatting.GREEN);
        p.sendStatusMessage(t, true);
    }
    /** adds what is not on it yet */
    private static void take(ItemStack s, Tile from) {
        List<List<Entry>> to = pages(s.getTagCompound());
        Set<String> known = new HashSet<>();
        for (List<Entry> l : to) for (Entry e : l) known.add(e.text);
        for (List<Entry> l : pages(from.content)) for (Entry e : l) {
            if (!known.add(e.text)) continue;
            List<Entry> page = null;
            for (List<Entry> q : to) if (q.size() < 12) { page = q; break; }
            if (page == null) { if (to.size() >= PAGES) break; to.add(page = new ArrayList<>()); }
            page.add(new Entry(e.checked, e.text));
        }
        if (to.isEmpty()) return;
        s.setTagInfo("Pages", write(to));
        s.setTagInfo("Type", new NBTTagByte((byte) WRITTEN));
    }
}
