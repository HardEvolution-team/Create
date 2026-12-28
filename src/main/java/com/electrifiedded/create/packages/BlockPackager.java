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

/** Packs what is in the inventory behind it, and unpacks boxes into it. The repackager joins the boxes of one order. */
public class BlockPackager extends ModernBlock implements IWrenchable {
    public static final PropertyBool LINKED = PropertyBool.create("linked");
    public static final int CYCLE = 20;
    public static SoundEvent RUN;
    public final boolean joins;
    public BlockPackager(ModernSpec s, boolean joins) {
        super(s, joins ? new IProperty[]{ModernProps.FACING6, ModernProps.POWERED} : new IProperty[]{ModernProps.FACING6, ModernProps.POWERED, LINKED});
        this.joins = joins;
        if (!joins) derived(LINKED);
    }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { EnumFacing f = s.getValue(ModernProps.FACING6); if (f.getAxis() == side.getAxis()) return false; if (!w.isRemote) w.setBlockState(p, s.withProperty(ModernProps.FACING6, f.rotateAround(side.getAxis())), 3); return true; }
    @Nullable public static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { s = super.getActualState(s, w, p); Tile t = joins ? null : at(w, p); return t == null ? s : s.withProperty(LINKED, t.linked); }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        EnumFacing f = null, look = EnumFacing.getDirectionFromEntityLiving(p, e).getOpposite();
        List<EnumFacing> l = new ArrayList<>(Arrays.asList(side.getOpposite(), look));
        Collections.addAll(l, EnumFacing.VALUES);
        for (EnumFacing d : l) if (f == null && !(w.getTileEntity(p.offset(d)) instanceof Tile) && ItemMoves.at(w, p.offset(d), d.getOpposite()) != null) f = d.getOpposite();
        if (f == null) f = e.isSneaking() ? look : look.getOpposite();
        return getDefaultState().withProperty(ModernProps.FACING6, f).withProperty(ModernProps.POWERED, w.isBlockPowered(p));
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack h = e.getHeldItem(hand);
        Block b = Block.getBlockFromItem(h.getItem());
        Tile t = at(w, p);
        if (t == null || h.getItem() == AllContent.WRENCH || b == AllContent.FACTORY_GAUGE || b == AllContent.STOCK_LINK && !t.linked || b == AllContent.PACKAGE_FROGPORT) return false;
        if (w.isRemote || t.ticks > 0) return true;
        if (t.held.isEmpty()) {
            if (!Box.is(h) || !t.unpack(h.copy(), true)) return true;
            t.unpack(h.copy(), false);
            t.available();
            h.shrink(1);
            w.playSound(null, p, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, .25f, 1.25f);
            return true;
        }
        ItemHandlerHelper.giveItemToPlayer(e, t.held.copy());
        t.held = ItemStack.EMPTY;
        t.sync();
        return true;
    }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        if (w.isRemote) return;
        Tile t = at(w, p);
        if (t != null) t.links();
        boolean on = w.isBlockPowered(p);
        if (on == s.getValue(ModernProps.POWERED)) return;
        w.setBlockState(p, s.withProperty(ModernProps.POWERED, on), 2);
        if (on && t != null) t.activate();
    }
    @Override public boolean shouldCheckWeakPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) { return false; }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { Tile t = at(w, p); return t == null || t.held.isEmpty() && t.ticks == 0 ? 0 : 15; }
    @Override
    public void breakBlock(World w, BlockPos p, IBlockState s) {
        Tile t = at(w, p);
        if (t != null) { spawnAsEntity(w, p, t.held); for (Stock.Entry e : t.queue) for (int i = 0; i < e.count; i++) spawnAsEntity(w, p, e.stack.copy()); }
        super.breakBlock(w, p, s);
    }

    public static class Tile extends TileModern implements IItemHandlerModifiable {
        public ItemStack held = ItemStack.EMPTY, unwrapped = ItemStack.EMPTY;
        public int ticks;
        public boolean inward = true, linked;
        /** what signs next to it say */
        public String address = "";
        private int wait, lazy;
        final List<Stock.Entry> queue = new LinkedList<>();
        @Nullable private Stock before;
        private long counted = -1;

        private IBlockState state() { return world.getBlockState(pos); }
        public boolean joins() { Block b = getBlockType(); return b instanceof BlockPackager && ((BlockPackager) b).joins; }
        public EnumFacing facing() { IBlockState s = state(); return s.getBlock() instanceof BlockPackager ? s.getValue(ModernProps.FACING6) : EnumFacing.UP; }
        public BlockPos behind() { return pos.offset(facing().getOpposite()); }
        @Nullable private IItemHandler inventory() { BlockPos p = behind(); if (!world.isBlockLoaded(p)) return null; TileEntity t = world.getTileEntity(p); return t instanceof Tile || t instanceof com.electrifiedded.create.contraption.BlockInterface.Tile ? null : ItemMoves.at(world, p, facing()); }
        /** the same for all packagers on one inventory */
        @Nullable public Object inventoryKey() { BlockPos k = Inventories.key(world, behind()); return k == null ? null : world.provider.getDimension() + "/" + k.toLong(); }
        int queued() { return queue.size(); }

        /** what could be sent; new things are no longer awaited */
        public Stock available() {
            if (before != null && counted == Logistics.time) return before;
            Stock s = new Stock();
            IItemHandler h = inventory();
            if (h != null) {
                if (world.getTileEntity(behind()) instanceof com.electrifiedded.create.logistics.BlockCreativeCrate.Tile) { if (h.getSlots() > 0 && !h.getStackInSlot(0).isEmpty()) s.add(h.getStackInSlot(0), Stock.ENDLESS); }
                else s.add(h);
                arrivals(before, s);
            }
            counted = Logistics.time;
            return before = s;
        }
        private void arrivals(@Nullable Stock was, Stock now) {
            if (was == null || now.isEmpty()) return;
            List<Logistics.Promises> l = new ArrayList<>();
            for (EnumFacing d : EnumFacing.VALUES) {
                TileEntity t = world.isBlockLoaded(pos.offset(d)) ? world.getTileEntity(pos.offset(d)) : null;
                if (t instanceof FactoryGauge.Tile) ((FactoryGauge.Tile) t).awaited(d, l);
                else if (t instanceof StockLink.Tile && ((StockLink.Tile) t).out() == d) { Logistics.Promises q = Logistics.promises(((StockLink.Tile) t).net); if (q != null && !q.isEmpty()) l.add(q); }
            }
            if (l.isEmpty()) return;
            for (Stock.Entry e : now.entries()) { int n = e.count - was.count(e.stack); if (n > 0) for (Logistics.Promises q : l) q.arrived(e.stack, n); }
        }

        @Nullable
        private StockLink.Tile link() {
            for (EnumFacing d : EnumFacing.VALUES) { TileEntity t = world.isBlockLoaded(pos.offset(d)) ? world.getTileEntity(pos.offset(d)) : null; if (t instanceof StockLink.Tile && ((StockLink.Tile) t).out() == d) return (StockLink.Tile) t; }
            return null;
        }
        void links() { if (joins()) return; boolean l = link() != null; if (l != linked) { linked = l; sync(); } }
        void flash() { StockLink.Tile l = link(); if (l != null) StockLink.blink(world, l.getPos()); }
        @Override protected Object look() { return linked; }

        void activate() { links(); if (linked) return; signs(); pack(null); if (wait <= 0) wait = 40; }

        @Override
        protected void serverTick() {
            if (wait > 0) wait--;
            if (lazy-- <= 0) { lazy = 10; links(); if (!linked && state().getBlock() instanceof BlockPackager && state().getValue(ModernProps.POWERED)) { signs(); pack(null); } }
            if (ticks == 0) {
                unwrapped = ItemStack.EMPTY;
                if (queue.isEmpty() || !held.isEmpty()) return;
                Stock.Entry e = queue.get(0);
                held = e.stack.copy();
                if (--e.count <= 0) queue.remove(0);
                run(false);
                return;
            }
            if (--ticks == 0) {
                TileEntity t = world.getTileEntity(pos.up());
                if (t instanceof PackagePort.Frog) ((PackagePort.Frog) t).pull();
                markDirty();
                world.updateComparatorOutputLevel(pos, getBlockType());
            }
        }
        private void run(boolean in) { inward = in; ticks = CYCLE; sync(); world.updateComparatorOutputLevel(pos, getBlockType()); }
        @Override
        protected void clientTick() {
            if (ticks == 0) { unwrapped = ItemStack.EMPTY; return; }
            if (ticks == CYCLE - (inward ? 5 : 1)) world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, RUN, SoundCategory.BLOCKS, 1, 1, true);
            if (ticks == (inward ? 1 : 5)) world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, .25f, .75f, true);
            ticks--;
        }
        /** how far the tray is out, 0..1 */
        public float tray(float partial) { float t = (inward ? ticks : ticks - 5) - partial, p = MathHelper.clamp(t / (CYCLE - 5) * 2 - 1, -1, 1); p = 1 - p * p; return p * p; }
        public ItemStack shown() { return inward ? ticks <= CYCLE / 2 ? ItemStack.EMPTY : unwrapped : ticks >= CYCLE / 2 ? ItemStack.EMPTY : held; }
        public boolean open() { return ticks > (inward ? 1 : 5) && ticks < CYCLE - (inward ? 5 : 1); }

        private void signs() {
            address = "";
            for (EnumFacing f : EnumFacing.VALUES) {
                TileEntity t = world.getTileEntity(pos.offset(f));
                if (!(t instanceof net.minecraft.tileentity.TileEntitySign)) continue;
                StringBuilder b = new StringBuilder();
                for (ITextComponent c : ((net.minecraft.tileentity.TileEntitySign) t).signText) if (c != null && !c.getUnformattedText().trim().isEmpty()) b.append(c.getUnformattedText().trim()).append(' ');
                if (b.length() > 0) address = b.toString().trim();
            }
        }

        /** puts the contents into the inventory, all or nothing */
        boolean unpack(ItemStack box, boolean simulate) {
            if (ticks > 0) return false;
            IItemHandler h = inventory();
            if (joins()) {
                if (h == null) return false;
                boolean ok = world.getTileEntity(behind()) instanceof com.electrifiedded.create.logistics.BlockCreativeCrate.Tile;
                ItemStack one = ItemHandlerHelper.copyStackWithSize(box, 1);
                for (int i = 0; i < h.getSlots() && !ok; i++) ok = h.insertItem(i, one, simulate).isEmpty();
                if (!ok) return false;
            } else {
                List<ItemStack> l = Box.list(box);
                if (l.isEmpty()) return true;
                if (h == null) return false;
                List<ItemStack> pattern = Box.Order.pattern(Box.context(box));
                TileEntity t = world.getTileEntity(behind());
                if (pattern != null && t instanceof com.electrifiedded.create.crafter.TileCrafter) { if (!((com.electrifiedded.create.crafter.TileCrafter) t).fill(pattern, l, simulate)) return false; }
                else if (!Inventories.putAll(h, l, simulate)) return false;
            }
            if (simulate) return true;
            unwrapped = ItemHandlerHelper.copyStackWithSize(box, 1);
            run(true);
            return true;
        }

        /** makes one box; null = of whatever there is, for a redstone signal */
        void pack(@Nullable List<Logistics.Request> l) {
            if (l == null && (!held.isEmpty() || ticks != 0 || wait > 0)) return;
            IItemHandler h = inventory();
            if (h == null) { if (l != null) l.clear(); return; }
            if (joins()) { if (queue.isEmpty()) rejoin(h); return; }
            ItemStackHandler in = new ItemStackHandler(Box.SLOTS);
            ItemStack inner = ItemStack.EMPTY;
            boolean any = false, last = false;
            Logistics.Request r = l == null || l.isEmpty() ? null : l.get(0), first = r;
            int index = r == null ? 0 : r.index[0]++;
            Box.Order context = r == null ? null : r.context;
            outer:
            for (int i = 0; i < Box.SLOTS; i++) {
                boolean more = true;
                while (more) {
                    more = false;
                    for (int k = 0; k < h.getSlots(); k++) {
                        ItemStack s = h.extractItem(k, l == null ? 64 : Math.min(64, r.count), true);
                        if (s.isEmpty() || l != null && !Stock.same(s, r.item)) continue;
                        boolean bulky = Box.is(s) || Block.getBlockFromItem(s.getItem()) instanceof net.minecraft.block.BlockShulkerBox || s.getItem() == Item.getItemFromBlock(AllContent.TOOLBOXES.values().iterator().next());
                        if (bulky && any) continue;
                        int n = s.getCount() - ItemHandlerHelper.insertItemStacked(in, s.copy(), false).getCount();
                        if (n <= 0) continue;
                        any = true;
                        h.extractItem(k, n, false);
                        if (Box.is(s)) inner = s;
                        if (l == null) { if (bulky) break outer; continue; }
                        r.count -= n;
                        if (r.count > 0) { if (bulky) break outer; continue; }
                        last = true;
                        l.remove(0);
                        if (l.isEmpty()) break outer;
                        int done = r.index[0];
                        r = l.get(0);
                        if (!first.address.equals(r.address) || first.order != r.order) break outer;
                        r.index[0] = done;
                        last = false;
                        more = true;
                        if (r.context != null) context = r.context;
                        if (bulky) break outer;
                        break;
                    }
                }
            }
            if (!any) { if (l != null && !l.isEmpty()) l.remove(0); return; }
            ItemStack box = inner.isEmpty() ? Box.of(in) : inner.copy();
            Box.address(box, first != null ? first.address : address.isEmpty() ? null : address);
            if (first != null) Box.order(box, first.order, first.link, first.lastLink[0], index, last, context);
            StockLink.Tile k = link();
            if (k != null && inner.isEmpty()) Logistics.taken(k.net, in);
            counted = -1;
            if (!held.isEmpty() || ticks != 0) { queue.add(new Stock.Entry(box, 1)); markDirty(); return; }
            held = box;
            run(false);
            com.electrifiedded.create.AllAwards.give(this, "packager");
            available();
        }

        // ---- repackager ----

        private void rejoin(IItemHandler h) {
            Map<Integer, List<ItemStack>> orders = new LinkedHashMap<>();
            Integer full = null;
            signs();
            for (int i = 0; i < h.getSlots() && full == null; i++) {
                ItemStack s = h.extractItem(i, 1, true);
                if (!Box.is(s)) continue;
                if (Box.order(s) == null) {
                    held = h.extractItem(i, 1, false).copy();
                    if (!address.isEmpty()) Box.address(held, address);
                    run(false);
                    return;
                }
                int id = Box.orderId(s);
                orders.computeIfAbsent(id, k -> new ArrayList<>()).add(s.copy());
                if (complete(orders.get(id))) full = id;
            }
            if (full == null) return;
            List<Stock.Entry> out = join(full, orders.get(full));
            for (int i = 0; i < h.getSlots(); i++) { ItemStack s = h.extractItem(i, 1, true); if (Box.is(s) && Box.order(s) != null && Box.orderId(s) == full) h.extractItem(i, 1, false); }
            if (!address.isEmpty()) for (Stock.Entry e : out) Box.address(e.stack, address);
            queue.addAll(out);
            sync();
        }
        private static boolean complete(List<ItemStack> l) {
            for (int link = 0; link < 1000; link++) {
                boolean end = false, found = true;
                for (int n = 0; found && !end; n++) {
                    found = false;
                    for (ItemStack s : l) {
                        NBTTagCompound t = Box.order(s);
                        if (t.getInteger("LinkIndex") != link || t.getInteger("Index") != n) continue;
                        found = true;
                        if (!t.getBoolean("IsFinal")) break;
                        if (t.getBoolean("IsFinalLink")) return true;
                        end = true;
                        break;
                    }
                }
                if (!found) return false;
            }
            return false;
        }
        private List<Stock.Entry> join(int id, List<ItemStack> l) {
            List<Stock.Entry> out = new ArrayList<>();
            Box.Order context = null;
            Stock all = new Stock();
            String to = "";
            for (ItemStack s : l) { to = Box.address(s); Box.Order c = Box.context(s); if (c != null && !c.isEmpty()) context = c; for (ItemStack i : Box.list(s)) all.add(i); }
            List<ItemStack> slots = new ArrayList<>();
            if (context != null) {
                for (Box.Order.Craft c : context.crafts) {
                    int n = 0;
                    Stock one = new Stock();
                    for (ItemStack s : c.pattern) if (!s.isEmpty()) one.add(s, 1);
                    crafts:
                    for (; n < c.count; n++) {
                        for (Stock.Entry e : one.entries()) if (all.count(e.stack) < e.count) break crafts;
                        for (Stock.Entry e : one.entries()) all.add(e.stack, -e.count);
                    }
                    if (n == 0) continue;
                    ItemStackHandler h = new ItemStackHandler(Box.SLOTS);
                    for (int i = 0; i < Math.min(Box.SLOTS, c.pattern.size()); i++) if (!c.pattern.get(i).isEmpty()) h.setStackInSlot(i, ItemHandlerHelper.copyStackWithSize(c.pattern.get(i), 1));
                    ItemStack box = Box.of(h);
                    Box.order(box, world.rand.nextInt(), 0, true, 0, true, Box.Order.recipe(c.pattern));
                    out.add(new Stock.Entry(box, n));
                }
                // the rest in the order it was asked for
                if (out.isEmpty()) for (Stock.Entry e : context.stacks) { int n = Math.min(e.count, all.count(e.stack)); all.add(e.stack, -n); split(slots, e.stack, n); }
            }
            for (Stock.Entry e : all.entries()) split(slots, e.stack, e.count);
            for (int i = 0; i < slots.size(); i += Box.SLOTS) {
                ItemStackHandler h = new ItemStackHandler(Box.SLOTS);
                for (int k = 0; k < Box.SLOTS && i + k < slots.size(); k++) h.setStackInSlot(k, slots.get(i + k));
                out.add(new Stock.Entry(Box.of(h), 1));
            }
            for (int i = 0; i < out.size(); i++) { ItemStack s = out.get(i).stack; Box.address(s, to); if (Box.order(s) == null) Box.order(s, id, 0, true, 0, true, i == out.size() - 1 ? context : null); }
            return out;
        }
        private static void split(List<ItemStack> l, ItemStack s, int n) { while (n > 0) { int k = Math.min(n, s.getMaxStackSize()); l.add(ItemHandlerHelper.copyStackWithSize(s, k)); n -= k; } }

        // ---- the box in its window ----

        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int i) { return held; }
        @Override public void setStackInSlot(int i, ItemStack s) { held = s; sync(); world.updateComparatorOutputLevel(pos, getBlockType()); }
        @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { if (!held.isEmpty() || !queue.isEmpty() || !Box.is(s) || !unpack(s, true)) return s; if (!sim) { unpack(s, false); available(); } return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - 1); }
        @Override public ItemStack extractItem(int i, int n, boolean sim) { if (n <= 0 || ticks != 0) return ItemStack.EMPTY; ItemStack s = held; if (!sim && !s.isEmpty()) setStackInSlot(0, ItemStack.EMPTY); return s.copy(); }
        @Override public int getSlotLimit(int i) { return 1; }
        @Override public boolean hasCapability(net.minecraftforge.common.capabilities.Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
        @Override public <T> T getCapability(net.minecraftforge.common.capabilities.Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this) : super.getCapability(c, f); }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            t.setBoolean("AnimationInward", inward);
            t.setInteger("AnimationTicks", ticks);
            t.setString("SignAddress", address);
            t.setBoolean("Linked", linked);
            t.setTag("HeldBox", held.writeToNBT(new NBTTagCompound()));
            t.setTag("InsertedBox", unwrapped.writeToNBT(new NBTTagCompound()));
            t.setTag("QueuedExitingPackages", Stock.write(queue));
            return super.writeToNBT(t);
        }
        @Override public NBTTagCompound getUpdateTag() { NBTTagCompound t = super.getUpdateTag(); t.removeTag("QueuedExitingPackages"); return t; }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            inward = t.getBoolean("AnimationInward");
            ticks = t.getInteger("AnimationTicks");
            address = t.getString("SignAddress");
            linked = t.getBoolean("Linked");
            held = new ItemStack(t.getCompoundTag("HeldBox"));
            unwrapped = new ItemStack(t.getCompoundTag("InsertedBox"));
            queue.clear();
            queue.addAll(Stock.read(t.getTagList("QueuedExitingPackages", 10)));
        }
    }
}
