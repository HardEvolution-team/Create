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
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;

import com.electrifiedded.archaiclib.modern.entity.EntitySeat;
import com.electrifiedded.archaiclib.modern.filter.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.value.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Stock tickers with their keepers, redstone requesters, table cloths that sell things, and the lists of those who buy. */
public final class Shop {
    private Shop() {}
    static final String CATEGORIES = "create:stock_keeper_category", REQUESTER = "create:redstone_requester";
    public static SoundEvent TRADE, REQUEST, CONFIRM_2;

    static void say(EntityPlayer p, String k, @Nullable TextFormatting c, Object... a) { TextComponentTranslation t = new TextComponentTranslation("create." + k, a); if (c != null) t.getStyle().setColor(c); p.sendStatusMessage(t, true); }
    private static void no(World w, BlockPos p) { w.playSound(null, p, com.electrifiedded.create.equipment.AllEquipment.DENY, SoundCategory.BLOCKS, .5f, 1); }
    public static boolean isCloth(ItemStack s) { return Block.getBlockFromItem(s.getItem()) instanceof Cloth; }

    // ---- an order on an item: AutoRequest{Order, Address, Ticker, Dim} ----

    @Nullable public static NBTTagCompound program(ItemStack s) { return s.hasTagCompound() && s.getTagCompound().hasKey("AutoRequest") ? s.getTagCompound().getCompoundTag("AutoRequest") : null; }
    static void program(ItemStack s, Box.Order o, String address, BlockPos ticker, int dim) {
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("Order", o.write());
        t.setString("Address", address);
        t.setLong("Ticker", ticker.toLong());
        t.setInteger("Dim", dim);
        s.setTagInfo("AutoRequest", t);
    }
    static void programLines(ItemStack s, List<String> l) {
        NBTTagCompound t = program(s);
        if (t == null) return;
        for (Stock.Entry e : Box.Order.read(t.getCompoundTag("Order")).stacks) l.add(TextFormatting.GRAY + e.stack.getDisplayName() + " x" + e.count);
        l.add(TextFormatting.DARK_GRAY + net.minecraft.util.text.translation.I18n.translateToLocal("create.logistically_linked.tooltip_clear"));
    }

    // ---- the ticker ----

    public static class Ticker extends ModernBlock implements IWrenchable {
        public Ticker(ModernSpec s) {
            super(s, ModernProps.FACING4);
            placement(Placement.HORIZONTAL_OPPOSITE);
            boxes(b -> new AxisAlignedBB[]{box(1, 0, 1, 15, 4, 15), box(2, 0, 2, 14, 16, 14)});
            ModernMenus.container(CATEGORIES, Shop::categories, (p, x, y, z) -> Client.categories(categories(p, x, y, z)));
            ModernMenus.container(REQUESTER, Shop::requester, (p, x, y, z) -> Client.requester(requester(p, x, y, z)));
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Shop.class);
        }
        @Override public boolean hasTileEntity(IBlockState s) { return true; }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TickerTile(); }
        @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { if (!w.isRemote) w.setBlockState(p, s.withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4).rotateY()), 3); return true; }
        @Override
        public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            TileEntity q = w.getTileEntity(p);
            ItemStack h = e.getHeldItem(hand);
            if (!(q instanceof TickerTile) || h.getItem() instanceof StockLink.OfItem || h.getItem() == AllContent.WRENCH) return false;
            if (w.isRemote) return true;
            TickerTile t = (TickerTile) q;
            if (!t.mayUse(e)) return true;
            boolean paid = false;
            for (int i = 0; i < t.till.getSlots(); i++) if (!t.till.getStackInSlot(i).isEmpty()) { ItemHandlerHelper.giveItemToPlayer(e, t.till.getStackInSlot(i).copy()); t.till.setStackInSlot(i, ItemStack.EMPTY); paid = true; }
            if (paid) return true;
            if (t.keeper()) ModernMenus.openContainer(e, CATEGORIES, p.getX(), p.getY(), p.getZ()); else say(e, "stock_ticker.keeper_missing", null);
            return true;
        }
        @Override public void breakBlock(World w, BlockPos p, IBlockState s) { TileEntity t = w.getTileEntity(p); if (t instanceof TickerTile && !w.isRemote) { for (int i = 0; i < 27; i++) spawnAsEntity(w, p, ((TickerTile) t).till.getStackInSlot(i)); for (ItemStack i : ((TickerTile) t).categories) spawnAsEntity(w, p, i); } super.breakBlock(w, p, s); }
    }
    private static final class Client {
        static Object categories(@Nullable CategoryMenu m) { return m == null ? null : new com.electrifiedded.create.client.GuiCategories(m); }
        static Object requester(@Nullable RequesterMenu m) { return m == null ? null : new com.electrifiedded.create.client.GuiRequester(m); }
    }

    public static class TickerTile extends Logistics.Linked implements IGoggleInfo {
        public String lastAddress = "";
        public final List<ItemStack> categories = new ArrayList<>();
        /** by player: categories that are folded in */
        public final Map<UUID, int[]> folded = new HashMap<>();
        public final ItemStackHandler till = new ItemStackHandler(27) { @Override protected void onContentsChanged(int s) { sync(); } };
        /** client: what the server sent last; null = nothing yet */
        @Nullable public Stock stock;
        public int age = 100, links;
        @Override protected void clientTick() { if (age < 100) age++; }
        /** the seat or burner beside it, or beside the block below */
        public boolean keeper() { return seated() != null || burner() != null; }
        @Nullable public EntityLivingBase seated() {
            for (int y = 0; y < 2; y++) for (EnumFacing f : EnumFacing.Plane.HORIZONTAL) for (EntitySeat e : world.getEntitiesWithinAABB(EntitySeat.class, new AxisAlignedBB(pos.down(y).offset(f)))) if (!e.getPassengers().isEmpty() && e.getPassengers().get(0) instanceof EntityLivingBase) return (EntityLivingBase) e.getPassengers().get(0);
            return null;
        }
        @Nullable public BlockPos burner() { for (EnumFacing f : EnumFacing.Plane.HORIZONTAL) if (hasBlaze(world, pos.offset(f))) return pos.offset(f); return null; }
        @Override
        public boolean addGoggleLines(List<String> l, boolean sneaking) { return false; }
        @Override
        public boolean addHoverLines(List<String> l, boolean sneaking) {
            Stock s = new Stock();
            s.add(till);
            if (s.isEmpty()) return false;
            l.add("    " + tr("stock_ticker.contains_payments"));
            for (Stock.Entry e : s.sorted()) l.add("    " + TextFormatting.GREEN + e.stack.getDisplayName() + " x" + e.count);
            l.add("    " + TextFormatting.GRAY + tr("stock_ticker.click_to_retrieve"));
            return true;
        }
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            t.setString("PreviousAddress", lastAddress);
            t.setTag("ReceivedPayments", till.serializeNBT());
            NBTTagList l = new NBTTagList();
            for (ItemStack s : categories) l.appendTag(s.writeToNBT(new NBTTagCompound()));
            t.setTag("Categories", l);
            l = new NBTTagList();
            for (Map.Entry<UUID, int[]> e : folded.entrySet()) { NBTTagCompound c = new NBTTagCompound(); c.setUniqueId("Id", e.getKey()); c.setIntArray("Indices", e.getValue()); l.appendTag(c); }
            t.setTag("HiddenCategories", l);
            return super.writeToNBT(t);
        }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            lastAddress = t.getString("PreviousAddress");
            till.deserializeNBT(t.getCompoundTag("ReceivedPayments"));
            categories.clear();
            for (NBTBase b : t.getTagList("Categories", 10)) categories.add(new ItemStack((NBTTagCompound) b));
            folded.clear();
            for (NBTBase b : t.getTagList("HiddenCategories", 10)) folded.put(((NBTTagCompound) b).getUniqueId("Id"), ((NBTTagCompound) b).getIntArray("Indices"));
        }
    }
    static String tr(String k) { return net.minecraft.util.text.translation.I18n.translateToLocal("create." + k); }
    private static boolean hasBlaze(World w, BlockPos p) { IBlockState s = w.getBlockState(p); return s.getBlock() == AllContent.BLAZE_BURNER && s.getBlock().hasTileEntity(s); }

    /** the ticker that this keeper stands at; null unless there is exactly one */
    @Nullable
    public static BlockPos tickerOf(World w, BlockPos keeper) {
        BlockPos r = null;
        for (EnumFacing f : EnumFacing.Plane.HORIZONTAL) for (int y = 0; y < 2; y++) if (w.getBlockState(keeper.offset(f).up(y)).getBlock() instanceof Ticker) { if (r != null) return null; r = keeper.offset(f).up(y); }
        return r;
    }
    @Nullable public static BlockPos tickerOf(Entity e) { return !(e instanceof EntityLivingBase) || !(e.getLowestRidingEntity() instanceof EntitySeat) ? null : tickerOf(e.world, new BlockPos(e.getLowestRidingEntity())); }

    @SubscribeEvent
    public static void keeper(PlayerInteractEvent.EntityInteractSpecific e) {
        BlockPos p = e.getEntityPlayer().isSpectator() ? null : tickerOf(e.getTarget());
        if (p == null) return;
        if (!e.getWorld().isRemote && e.getHand() == EnumHand.MAIN_HAND) visit(e.getEntityPlayer(), p);
        e.setCanceled(true);
        e.setCancellationResult(EnumActionResult.SUCCESS);
    }
    /** a blaze burner is a keeper too */
    @SubscribeEvent
    public static void burner(PlayerInteractEvent.RightClickBlock e) {
        ItemStack h = e.getItemStack();
        if (e.getEntityPlayer().isSneaking() || e.getEntityPlayer().isSpectator() || !hasBlaze(e.getWorld(), e.getPos()) || !(h.isEmpty() || h.getItem() == AllContent.SHOPPING_LIST || isCloth(h) || h.getItem() == Item.getItemFromBlock(AllContent.REDSTONE_REQUESTER) || h.getItem() == Item.getItemFromBlock(AllContent.CLIPBOARD))) return;
        BlockPos p = null;
        for (EnumFacing f : EnumFacing.Plane.HORIZONTAL) if (e.getWorld().getBlockState(e.getPos().offset(f)).getBlock() instanceof Ticker) { if (p != null) return; p = e.getPos().offset(f); }
        if (p == null) return;
        if (!e.getWorld().isRemote && e.getHand() == EnumHand.MAIN_HAND) visit(e.getEntityPlayer(), p);
        e.setCanceled(true);
        e.setCancellationResult(EnumActionResult.SUCCESS);
    }
    private static void visit(EntityPlayer p, BlockPos at) {
        TileEntity q = p.world.getTileEntity(at);
        if (!(q instanceof TickerTile)) return;
        TickerTile t = (TickerTile) q;
        if (p.getHeldItemMainhand().getItem() == AllContent.SHOPPING_LIST) { buy(p, t, p.getHeldItemMainhand()); return; }
        if (!Logistics.mayUse(t.net, p)) { say(p, "stock_keeper.locked", TextFormatting.RED); return; }
        NBTTagCompound n = new NBTTagCompound();
        n.setLong("Pos", at.toLong());
        n.setBoolean("Admin", Logistics.mayLock(t.net, p) && Logistics.exists(t.net));
        n.setBoolean("Locked", Logistics.locked(t.net));
        CreateNet.toPlayer(p, "keeper", n);
        stock(p, t);
    }
    private static void stock(EntityPlayer p, TickerTile t) {
        Stock s = Logistics.stock(t.net, false);
        List<Stock.Entry> l = s.sorted();
        // in parts: a packet cannot be endless
        for (int i = 0; i == 0 || i < l.size(); i += 200) {
            NBTTagCompound n = new NBTTagCompound();
            n.setLong("Pos", t.getPos().toLong());
            n.setInteger("Links", s.sources);
            n.setBoolean("First", i == 0);
            n.setBoolean("Last", i + 200 >= l.size());
            n.setTag("Items", Stock.write(l.subList(i, Math.min(l.size(), i + 200))));
            CreateNet.toPlayer(p, "stock", n);
        }
    }
    @Nullable private static TickerTile near(EntityPlayer p, NBTTagCompound t, double r) { BlockPos b = BlockPos.fromLong(t.getLong("Pos")); if (p.isSpectator() || p.getDistanceSqToCenter(b) > r * r || !p.world.isBlockLoaded(b)) return null; TileEntity q = p.world.getTileEntity(b); return q instanceof TickerTile ? (TickerTile) q : null; }

    static void install() {
        CreateNet.onServer("stock", (p, t) -> { TickerTile k = near(p, t, 32); if (k != null) stock(p, k); });
        CreateNet.onServer("keeper_lock", (p, t) -> { TickerTile k = near(p, t, 16); if (k != null && Logistics.mayLock(k.net, p)) Logistics.lock(k.net, t.getBoolean("Lock")); });
        CreateNet.onServer("keeper_fold", (p, t) -> {
            TickerTile k = near(p, t, 16);
            if (k == null || !Logistics.mayUse(k.net, p)) return;
            int[] f = t.getIntArray("Folded");
            if (f.length <= 64) { k.folded.put(p.getUniqueID(), f); k.sync(); }
        });
        CreateNet.onServer("keeper_order", (p, t) -> {
            TickerTile k = near(p, t, 16);
            if (k == null || !Logistics.mayUse(k.net, p)) return;
            String a = t.getString("Address");
            Box.Order o = Box.Order.read(t.getCompoundTag("Order"));
            if (a.length() > 25 || o.stacks.size() > 9 || o.crafts.size() > 64) return;
            o.stacks.removeIf(e -> e.stack.isEmpty() || e.count <= 0);
            if (o.isEmpty()) { if (!a.equals(k.lastAddress)) { k.lastAddress = a; k.sync(); } return; }
            if (t.getBoolean("Program")) {
                ItemStack h = p.getHeldItemMainhand();
                boolean cloth = isCloth(h);
                if (!cloth && h.getItem() != Item.getItemFromBlock(AllContent.REDSTONE_REQUESTER)) return;
                program(h, o, a, k.getPos(), p.world.provider.getDimension());
                if (!cloth) h.getTagCompound().setUniqueId("Freq", k.net);
                p.world.playSound(null, k.getPos(), REQUEST, SoundCategory.BLOCKS, 1, 1);
                return;
            }
            p.world.playSound(null, k.getPos(), REQUEST, SoundCategory.BLOCKS, 1, 1);
            StockLink.blink(p.world, k.getPos());
            Logistics.send(k.net, Logistics.PLAYER, o, null, a);
            com.electrifiedded.create.AllAwards.give(p, "stock_ticker");
            k.lastAddress = a;
            k.sync();
        });
    }

    private static void buy(EntityPlayer p, TickerTile t, ItemStack s) {
        ShoppingList l = ShoppingList.read(s);
        if (l == null) return;
        BlockPos at = p.getPosition();
        String bad = null;
        Stock pay = l.sum(p.world, true, null), get = l.sum(p.world, false, null);
        if (!t.net.equals(l.net)) bad = "wrong_network";
        List<Stock.Entry> order = get.sorted();
        if (bad == null) { Stock have = Logistics.stock(t.net, true); for (Stock.Entry e : order) if (have.count(e.stack) < e.count) bad = "stock_level_too_low"; }
        if (bad == null) {
            int n = 0;
            for (Stock.Entry e : pay.entries()) n += (e.count + e.stack.getMaxStackSize() - 1) / e.stack.getMaxStackSize();
            for (int i = 0; i < 27; i++) if (t.till.getStackInSlot(i).isEmpty()) n--;
            if (n > 0) bad = "cash_register_full";
        }
        if (bad == null) { Stock have = new Stock(); for (ItemStack i : p.inventory.mainInventory) have.add(i); for (Stock.Entry e : pay.entries()) if (have.count(e.stack) < e.count) bad = "too_broke"; }
        if (bad != null) { no(p.world, at); say(p, "stock_keeper." + bad, TextFormatting.RED); return; }
        if (order.isEmpty()) { p.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); return; }
        for (ItemStack i : p.inventory.mainInventory) {
            int n = Math.min(i.getCount(), pay.count(i));
            if (i.isEmpty() || n <= 0) continue;
            pay.add(i, -n);
            ItemHandlerHelper.insertItemStacked(t.till, i.splitStack(n), false);
        }
        Logistics.send(t.net, Logistics.PLAYER, new Box.Order(order), null, l.address);
        p.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        p.world.playSound(null, t.getPos(), TRADE, SoundCategory.BLOCKS, 1, 1);
    }

    /** the categories; the filter in slot FIRST is edited */
    @Nullable private static CategoryMenu categories(EntityPlayer p, int x, int y, int z) { TileEntity t = p.world.getTileEntity(new BlockPos(x, y, z)); return t instanceof TickerTile ? new CategoryMenu(p, (TickerTile) t) : null; }
    public static class CategoryMenu extends GhostMenu {
        public final TickerTile tile;
        public final ItemStackHandler edited = new ItemStackHandler(1);
        /** client: the slots are there only while a category is edited */
        public boolean shown;
        /** the one that is edited, -1 = a new one, -2 = none */
        private int at = -2;
        CategoryMenu(EntityPlayer p, TickerTile t) {
            super(p, null, 18, 106);
            tile = t;
            addSlotToContainer(new SlotItemHandler(edited, 0, 16, 24) { @Override public boolean isItemValid(ItemStack s) { return s.getItem() instanceof ItemFilter; } @Override public int getSlotStackLimit() { return 1; } });
        }
        public void hide() { for (Slot s : inventorySlots) { if (shown && s.xPos < -5000) s.xPos += 10000; if (!shown && s.xPos >= -5000) s.xPos -= 10000; } }
        /** everything that moves filters happens here, on the server */
        @Override
        public void message(NBTTagCompound t) {
            List<ItemStack> l = tile.categories;
            int i = t.getInteger("At"), to = t.getInteger("To");
            switch (t.getString("Do")) {
                case "edit":
                    if (at != -2 || i < -1 || i >= l.size()) return;
                    at = i;
                    edited.setStackInSlot(0, i < 0 ? ItemStack.EMPTY : l.get(i).copy());
                    if (i >= 0) l.set(i, ItemStack.EMPTY);
                    break;
                case "done":
                    if (at == -2) return;
                    done(t.getString("Name"));
                    break;
                case "delete":
                    if (at != -2 || i < 0 || i >= l.size()) return;
                    ItemHandlerHelper.giveItemToPlayer(player, l.remove(i));
                    break;
                case "move":
                    if (at != -2 || i < 0 || i >= l.size() || to < 0 || to >= l.size()) return;
                    l.add(to, l.remove(i));
                    break;
            }
            tile.sync();
            detectAndSendChanges();
        }
        private void done(@Nullable String name) {
            ItemStack s = edited.getStackInSlot(0).copy();
            edited.setStackInSlot(0, ItemStack.EMPTY);
            if (!s.isEmpty() && name != null) { if (name.trim().isEmpty()) s.clearCustomName(); else s.setStackDisplayName(name.substring(0, Math.min(28, name.length()))); }
            if (at >= 0 && at < tile.categories.size()) { if (s.isEmpty()) tile.categories.remove(at); else tile.categories.set(at, s); }
            else if (!s.isEmpty()) tile.categories.add(s);
            at = -2;
            tile.sync();
        }
        @Override public void onContainerClosed(EntityPlayer p) { super.onContainerClosed(p); if (!p.world.isRemote && at != -2) done(null); }
        @Override public ItemStack transferStackInSlot(EntityPlayer p, int id) { Slot s = inventorySlots.get(id); ItemStack i = s.getStack(); if (i.isEmpty()) return ItemStack.EMPTY; if (id >= FIRST) mergeItemStack(i, 0, FIRST, true); else if (i.getItem() instanceof ItemFilter && !inventorySlots.get(FIRST).getHasStack()) inventorySlots.get(FIRST).putStack(i.splitStack(1)); if (i.isEmpty()) s.putStack(ItemStack.EMPTY); else s.onSlotChanged(); return ItemStack.EMPTY; }
        @Override public boolean canInteractWith(EntityPlayer p) { return !tile.isInvalid() && p.getDistanceSqToCenter(tile.getPos()) < 64; }
    }

    // ---- the requester ----

    public static class Requester extends ModernBlock implements IWrenchable {
        public Requester(ModernSpec s) { super(s, ModernProps.HORIZONTAL_AXIS, ModernProps.POWERED); }
        @Override public boolean hasTileEntity(IBlockState s) { return true; }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return new RequesterTile(); }
        @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { if (!w.isRemote) w.setBlockState(p, s.cycleProperty(ModernProps.HORIZONTAL_AXIS), 3); return true; }
        @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, e.getHorizontalFacing().getAxis()).withProperty(ModernProps.POWERED, w.isBlockPowered(p)); }
        @Override
        public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
            super.onBlockPlacedBy(w, p, s, e, i);
            TileEntity t = w.getTileEntity(p);
            NBTTagCompound n = program(i);
            if (!(t instanceof RequesterTile)) return;
            ((RequesterTile) t).powered = s.getValue(ModernProps.POWERED);
            if (n != null) { ((RequesterTile) t).order = Box.Order.read(n.getCompoundTag("Order")); ((RequesterTile) t).address = n.getString("Address"); ((RequesterTile) t).sync(); }
        }
        @Override
        public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            TileEntity t = w.getTileEntity(p);
            if (e.isSneaking() || !(t instanceof RequesterTile) || e instanceof net.minecraftforge.common.util.FakePlayer || e.getHeldItem(hand).getItem() == AllContent.WRENCH) return false;
            if (!w.isRemote && ((RequesterTile) t).mayUse(e)) ModernMenus.openContainer(e, REQUESTER, p.getX(), p.getY(), p.getZ());
            return true;
        }
        @Override
        public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
            boolean on = w.isBlockPowered(p);
            if (w.isRemote) return;
            if (on != s.getValue(ModernProps.POWERED)) w.setBlockState(p, s.withProperty(ModernProps.POWERED, on), 2);
            TileEntity t = w.getTileEntity(p);
            if (t instanceof RequesterTile) ((RequesterTile) t).signal(on);
        }
        @Override public boolean shouldCheckWeakPower(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) { return false; }
        @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
        @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof RequesterTile && ((RequesterTile) t).success ? 15 : 0; }
    }
    public static class RequesterTile extends Logistics.Linked {
        public boolean partial, success;
        boolean powered;
        public Box.Order order = new Box.Order(new ArrayList<>());
        public String address = "";
        void signal(boolean on) { if (on == powered) return; powered = on; success = false; if (on) request(); sync(); world.updateComparatorOutputLevel(pos, getBlockType()); }
        private void request() {
            if (order.isEmpty()) return;
            Stock want = new Stock(), have = Logistics.stock(net, true);
            for (Stock.Entry e : order.stacks) want.add(e.stack, e.count);
            boolean any = false;
            for (Stock.Entry e : want.entries()) { if (have.count(e.stack) >= e.count) { any = true; continue; } if (!partial) { effect(false); return; } }
            Logistics.send(net, Logistics.REDSTONE, order, null, address);
            effect(any);
            success = true;
        }
        private void effect(boolean ok) { world.playSound(null, pos, ok ? com.electrifiedded.create.equipment.AllEquipment.CONFIRM : com.electrifiedded.create.equipment.AllEquipment.DENY, SoundCategory.BLOCKS, .5f, ok ? 1.5f : 1); if (ok) StockLink.blink(world, pos); }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setBoolean("Powered", powered); t.setBoolean("Success", success); t.setBoolean("AllowPartial", partial); t.setString("EncodedAddress", address); t.setTag("EncodedRequest", order.write()); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); powered = t.getBoolean("Powered"); success = t.getBoolean("Success"); partial = t.getBoolean("AllowPartial"); address = t.getString("EncodedAddress"); order = Box.Order.read(t.getCompoundTag("EncodedRequest")); }
    }
    @Nullable private static RequesterMenu requester(EntityPlayer p, int x, int y, int z) { TileEntity t = p.world.getTileEntity(new BlockPos(x, y, z)); return t instanceof RequesterTile ? new RequesterMenu(p, (RequesterTile) t) : null; }
    public static class RequesterMenu extends GhostMenu {
        public final RequesterTile tile;
        public final ItemStackHandler items = new ItemStackHandler(9);
        RequesterMenu(EntityPlayer p, RequesterTile t) {
            super(p, null, 5, 142);
            tile = t;
            for (int i = 0; i < 9; i++) { if (i < t.order.stacks.size()) items.setStackInSlot(i, t.order.stacks.get(i).stack.copy()); addSlotToContainer(new Ghost(items, i, 27 + 20 * i, 28)); }
        }
        @Override
        public void message(NBTTagCompound t) {
            String a = t.getString("Address");
            int[] n = t.getIntArray("Amounts");
            if (a.length() > 25 || n.length != 9) return;
            tile.address = a;
            tile.partial = t.getBoolean("Partial");
            List<Stock.Entry> l = new ArrayList<>();
            for (int i = 0; i < 9; i++) if (!items.getStackInSlot(i).isEmpty()) l.add(new Stock.Entry(ItemHandlerHelper.copyStackWithSize(items.getStackInSlot(i), 1), MathHelper.clamp(n[i], 1, 256)));
            // the recipes stay if nothing else is asked for now
            boolean same = l.size() == tile.order.stacks.size();
            for (int i = 0; i < l.size() && same; i++) same = l.get(i).is(tile.order.stacks.get(i).stack) && l.get(i).count == tile.order.stacks.get(i).count;
            tile.order = new Box.Order(l, same ? tile.order.crafts : new ArrayList<>());
            tile.sync();
        }
        @Override public boolean canInteractWith(EntityPlayer p) { return !tile.isInvalid() && p.getDistanceSqToCenter(tile.getPos()) < 64; }
    }
    public static class RequesterItem extends StockLink.OfItem {
        public RequesterItem(Block b) { super(b); }
        @Override @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) { if (program(s) == null) { super.addInformation(s, w, l, f); return; } l.add(TextFormatting.GOLD + tr("logistically_linked.tooltip")); programLines(s, l); }
    }

    // ---- the cloth ----

    public static class Cloth extends ModernBlock implements IWrenchable {
        public static final PropertyBool HAS = PropertyBool.create("entity");
        public Cloth(ModernSpec s) { super(s, HAS); shape(box(-1, -9, -1, 17, 1, 17)); collision(b -> box(0, 0, 0, 16, 1, 16)); looksAround(); }
        @Override public boolean hasTileEntity(IBlockState s) { return s.getValue(HAS); }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return new ClothTile(); }
        @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return false; }
        /** cloths beside each other make one */
        public static boolean hidden(IBlockAccess w, BlockPos p, EnumFacing f) { return f.getAxis().isHorizontal() && w.getBlockState(p.offset(f)).getBlock() instanceof Cloth; }
        @Override public boolean shouldSideBeRendered(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) { return f.getAxis().isHorizontal() ? !hidden(w, p, f) : super.shouldSideBeRendered(s, w, p, f); }
        @Nullable static ClothTile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof ClothTile ? (ClothTile) t : null; }
        @Override
        public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
            super.onBlockPlacedBy(w, p, s, e, i);
            NBTTagCompound n = program(i);
            if (n == null || w.isRemote || !(e instanceof EntityPlayer) || n.getInteger("Dim") != w.provider.getDimension()) return;
            w.setBlockState(p, s.withProperty(HAS, true));
            ClothTile t = at(w, p);
            if (t == null) return;
            t.order = Box.Order.read(n.getCompoundTag("Order"));
            t.address = n.getString("Address");
            t.ticker = BlockPos.fromLong(n.getLong("Ticker")).subtract(p);
            t.owner = e.getUniqueID();
            t.facing = e.getHorizontalFacing().getOpposite();
            t.sync();
            say((EntityPlayer) e, "table_cloth.shop_configured", null);
        }
        @Override
        public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            ItemStack h = e.getHeldItem(hand);
            if (f == EnumFacing.DOWN || hand != EnumHand.MAIN_HAND || !e.capabilities.allowEdit || isCloth(h) || h.getItem() == AllContent.WRENCH || (e.isSneaking() || h.isEmpty()) && !s.getValue(HAS)) return false;
            if (w.isRemote) return true;
            if (!s.getValue(HAS)) w.setBlockState(p, s.withProperty(HAS, true));
            ClothTile t = at(w, p);
            if (t != null) t.used(e, h);
            return true;
        }
        @Override
        public void getDrops(NonNullList<ItemStack> l, IBlockAccess w, BlockPos p, IBlockState s, int fortune) {
            ItemStack i = new ItemStack(this);
            ClothTile t = at(w, p);
            if (t != null && t.isShop()) program(i, t.order, t.address, p.add(t.ticker), t.getWorld().provider.getDimension());
            l.add(i);
        }
        @Override public boolean removedByPlayer(IBlockState s, World w, BlockPos p, EntityPlayer e, boolean harvest) { return harvest || super.removedByPlayer(s, w, p, e, false); }
        @Override public void harvestBlock(World w, EntityPlayer e, BlockPos p, IBlockState s, @Nullable TileEntity t, ItemStack i) { super.harvestBlock(w, e, p, s, t, i); w.setBlockToAir(p); }
        @Override public void breakBlock(World w, BlockPos p, IBlockState s) { ClothTile t = at(w, p); if (t != null && !w.isRemote && w.getBlockState(p).getBlock() != this) for (ItemStack i : t.items) spawnAsEntity(w, p, i); if (w.getBlockState(p).getBlock() != this || !w.getBlockState(p).getValue(HAS)) super.breakBlock(w, p, s); }
    }
    public static class ClothTile extends TileModern implements IValueHost {
        public final List<ItemStack> items = new ArrayList<>();
        public Box.Order order = new Box.Order(new ArrayList<>());
        public String address = "";
        BlockPos ticker = BlockPos.ORIGIN;
        @Nullable UUID owner;
        public EnumFacing facing = EnumFacing.SOUTH;
        /** the front is hidden: the price lies on top */
        public boolean flat;
        private int lazy;
        public ItemStack price = ItemStack.EMPTY;
        public int amount = 1;
        private final IValueBox tag = new IValueBox() {
            @Override public String valueTitle() { return "create.table_cloth.price_per_order"; }
            @Override public int valueColumns() { return 100; }
            @Override public int valueMilestone() { return 10; }
            @Override public String[] valueRows() { return new String[]{tr("table_cloth.amount")}; }
            @Override public int valueRow() { return 0; }
            @Override public int valueColumn() { return amount; }
            @Override public void applyValue(int r, int c) { amount = Math.max(1, c); sync(); }
            @Override public String valueText(int r, int c) { return "" + Math.max(1, c); }
            @Override public String valueShort() { return price.isEmpty() ? "" : "" + amount; }
            @Override public ItemStack valueItem() { return price; }
            @Override public boolean valueTakes(ItemStack h) { return h.getItem() != AllContent.WRENCH && h.getItem() != AllContent.SHOPPING_LIST && !(h.getItem() instanceof ItemFilter); }
            @Override public String valueHint() { return "create.logistics." + (price.isEmpty() ? "filter.click_to_set" : "filter.hold_to_set_amount"); }
            @Override public void valueTapped(EntityPlayer p, EnumHand h) { if (!mine(p)) return; price = ItemHandlerHelper.copyStackWithSize(p.getHeldItem(h), p.getHeldItem(h).isEmpty() ? 0 : 1); sync(); }
            @Override public double valueReach() { return .2; }
            @Override public float valueTilt(EnumFacing side) { return 0; }
            @Nullable
            @Override
            public Vec3d valueSpot(EnumFacing side) {
                if (side != (flat ? EnumFacing.UP : facing)) return null;
                Vec3d v = flat ? new Vec3d(0, .75 / 16, 7.25 / 16) : new Vec3d(4 / 16., -2.75 / 16, 8.75 / 16);
                double a = Math.toRadians(-facing.getHorizontalAngle());
                return new Vec3d(.5 + v.x * Math.cos(a) + v.z * Math.sin(a), v.y, .5 - v.x * Math.sin(a) + v.z * Math.cos(a));
            }
        };
        private boolean mine(EntityPlayer p) { return owner == null || owner.equals(p.getUniqueID()); }
        @Nullable @Override public IValueBox valueOn(EnumFacing side) { return isShop() ? tag : null; }
        public boolean isShop() { return !order.isEmpty(); }
        public List<ItemStack> shown() { if (!isShop()) return items; List<ItemStack> l = new ArrayList<>(); for (Stock.Entry e : order.stacks) if (l.size() < 4) l.add(e.stack); return l; }
        private void front() { BlockPos f = pos.offset(facing); flat = world.getBlockState(f).getBlock() instanceof Cloth || world.getBlockState(f.down()).isSideSolid(world, f.down(), facing.getOpposite()); }
        @Override protected void serverTick() { if (lazy-- <= 0) { lazy = 10; front(); } }
        @Override protected void clientTick() { if (lazy-- <= 0) { lazy = 10; front(); } }

        void used(EntityPlayer p, ItemStack h) {
            if (isShop()) { shop(p, h); return; }
            if (h.isEmpty()) {
                if (!items.isEmpty()) p.setHeldItem(EnumHand.MAIN_HAND, items.remove(items.size() - 1));
                world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM, SoundCategory.BLOCKS, .5f, 1);
                if (items.isEmpty()) { World w = world; BlockPos q = pos; w.setBlockState(q, w.getBlockState(q).withProperty(Cloth.HAS, false)); w.removeTileEntity(q); } else sync();
                return;
            }
            if (items.size() >= 4) return;
            world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, .5f, 1);
            items.add(h.splitStack(1));
            facing = p.getHorizontalFacing().getOpposite();
            sync();
        }
        @Nullable private TickerTile ticker() { BlockPos t = pos.add(ticker); TileEntity q = world.isBlockLoaded(t) ? world.getTileEntity(t) : null; return q instanceof TickerTile ? (TickerTile) q : null; }
        /** how many times it can still be bought */
        public int left(@Nullable ShoppingList l) {
            TickerTile t = ticker();
            if (t == null) return 0;
            Stock s = world.isRemote ? t.stock : Logistics.stock(t.net, false);
            if (world.isRemote && t.age > 15) { t.age = 0; NBTTagCompound n = new NBTTagCompound(); n.setLong("Pos", t.getPos().toLong()); CreateNet.toServer("stock", n); }
            if (s == null) return 0;
            Stock taken = l == null ? new Stock() : l.sum(world, false, pos);
            int r = Integer.MAX_VALUE;
            for (Stock.Entry e : order.stacks) if (e.count > 0) r = Math.min(r, (s.count(e.stack) - taken.count(e.stack)) / e.count);
            return Math.max(0, r);
        }
        private void shop(EntityPlayer p, ItemStack h) {
            ItemStack old = h.getItem() == AllContent.SHOPPING_LIST ? h : ItemStack.EMPTY;
            for (int i = 0; i < 9 && old.isEmpty(); i++) if (p.inventory.getStackInSlot(i).getItem() == AllContent.SHOPPING_LIST) old = p.inventory.getStackInSlot(i);
            if (!h.isEmpty() && old.isEmpty()) { say(p, "stock_keeper.shopping_list_empty_hand", null); no(world, pos); return; }
            if (price.isEmpty()) { say(p, "stock_keeper.no_price_set", null); no(world, pos); return; }
            TickerTile t = ticker();
            if (t == null || !t.keeper()) { say(p, "stock_keeper.keeper_missing", TextFormatting.RED); no(world, pos); return; }
            ShoppingList l = ShoppingList.read(old);
            if (l != null && (!l.net.equals(t.net) || !Objects.equals(l.owner, owner))) l = null;
            int left = left(l);
            if (left <= 0) { say(p, "stock_keeper.out_of_stock", TextFormatting.RED); no(world, pos); return; }
            boolean fresh = l == null;
            if (fresh) l = new ShoppingList(owner, t.net);
            int n = l.bought.getOrDefault(pos, 0);
            if (n >= left) { l.bought.put(pos, left); say(p, "stock_keeper.limited_stock", TextFormatting.RED); no(world, pos); }
            else { world.playSound(null, pos, CONFIRM_2, SoundCategory.BLOCKS, .5f, 1); l.bought.put(pos, n + 1); if (fresh) { say(p, "stock_keeper.use_list_to_add_purchases", null); world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, 1, 1.5f); } }
            l.address = address;
            old.setCount(0);
            ItemStack s = new ItemStack(AllContent.SHOPPING_LIST);
            l.write(s);
            if (p.getHeldItemMainhand().isEmpty()) p.setHeldItem(EnumHand.MAIN_HAND, s); else ItemHandlerHelper.giveItemToPlayer(p, s);
        }
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            NBTTagList l = new NBTTagList();
            for (ItemStack s : items) l.appendTag(s.writeToNBT(new NBTTagCompound()));
            t.setTag("Items", l);
            t.setInteger("Facing", facing.getHorizontalIndex());
            if (owner != null) t.setUniqueId("OwnerUUID", owner);
            t.setTag("Order", order.write());
            t.setString("Address", address);
            t.setLong("Ticker", ticker.toLong());
            t.setTag("Price", price.writeToNBT(new NBTTagCompound()));
            t.setInteger("Amount", amount);
            return super.writeToNBT(t);
        }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            items.clear();
            for (NBTBase b : t.getTagList("Items", 10)) items.add(new ItemStack((NBTTagCompound) b));
            facing = EnumFacing.byHorizontalIndex(t.getInteger("Facing"));
            owner = t.hasUniqueId("OwnerUUID") ? t.getUniqueId("OwnerUUID") : null;
            order = Box.Order.read(t.getCompoundTag("Order"));
            address = t.getString("Address");
            ticker = BlockPos.fromLong(t.getLong("Ticker"));
            price = new ItemStack(t.getCompoundTag("Price"));
            amount = Math.max(1, t.getInteger("Amount"));
        }
        @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(1); }
    }
    public static class ClothItem extends ItemBlock {
        public ClothItem(Block b) { super(b); }
        @Override public boolean hasEffect(ItemStack s) { return program(s) != null; }
        @Override @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) { super.addInformation(s, w, l, f); if (program(s) != null) { l.add(TextFormatting.GOLD + tr("table_cloth.shop_configured")); programLines(s, l); } }
    }

    // ---- the list ----

    public static final class ShoppingList {
        public final Map<BlockPos, Integer> bought = new LinkedHashMap<>();
        @Nullable final UUID owner;
        public final UUID net;
        String address = "";
        ShoppingList(@Nullable UUID o, UUID n) { owner = o; net = n; }
        @Nullable
        public static ShoppingList read(ItemStack s) {
            NBTTagCompound t = s.getItem() == AllContent.SHOPPING_LIST ? s.getTagCompound() : null;
            if (t == null || !t.hasUniqueId("Net")) return null;
            ShoppingList l = new ShoppingList(t.hasUniqueId("Owner") ? t.getUniqueId("Owner") : null, t.getUniqueId("Net"));
            l.address = t.getString("Address");
            for (NBTBase b : t.getTagList("Bought", 10)) l.bought.put(BlockPos.fromLong(((NBTTagCompound) b).getLong("Pos")), ((NBTTagCompound) b).getInteger("Count"));
            return l;
        }
        void write(ItemStack s) {
            NBTTagCompound t = new NBTTagCompound();
            t.setUniqueId("Net", net);
            if (owner != null) t.setUniqueId("Owner", owner);
            t.setString("Address", address);
            NBTTagList l = new NBTTagList();
            for (Map.Entry<BlockPos, Integer> e : bought.entrySet()) { NBTTagCompound c = new NBTTagCompound(); c.setLong("Pos", e.getKey().toLong()); c.setInteger("Count", e.getValue()); l.appendTag(c); }
            t.setTag("Bought", l);
            s.setTagCompound(t);
        }
        /** what is paid, or what is bought */
        public Stock sum(World w, boolean paid, @Nullable BlockPos but) {
            Stock s = new Stock();
            for (Map.Entry<BlockPos, Integer> e : bought.entrySet()) {
                TileEntity q = e.getKey().equals(but) || !w.isBlockLoaded(e.getKey()) ? null : w.getTileEntity(e.getKey());
                if (!(q instanceof ClothTile)) continue;
                ClothTile t = (ClothTile) q;
                if (paid) s.add(t.price, t.amount * e.getValue()); else for (Stock.Entry o : t.order.stacks) s.add(o.stack, o.count * e.getValue());
            }
            return s;
        }
    }
    public static class ListItem extends ModernItem {
        public ListItem() { stacksTo(1); }
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
            super.addInformation(s, w, l, f);
            ShoppingList q = ShoppingList.read(s);
            if (q != null && w != null) for (int i = 0; i < 2; i++) {
                if (i == 1) { l.add(""); l.add(TextFormatting.GOLD + tr("table_cloth.total_cost")); }
                for (Stock.Entry e : q.sum(w, i == 1, null).sorted()) l.add((i == 1 ? TextFormatting.YELLOW : TextFormatting.GRAY) + e.stack.getDisplayName() + " x" + e.count);
            }
            l.add(TextFormatting.GRAY + tr("table_cloth.hand_to_shop_keeper"));
            l.add(TextFormatting.DARK_GRAY + tr("table_cloth.sneak_click_discard"));
        }
        @Override public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) { if (h == EnumHand.OFF_HAND || !p.isSneaking()) return super.onItemRightClick(w, p, h); if (!w.isRemote) say(p, "table_cloth.shopping_list_discarded", null); return new ActionResult<>(EnumActionResult.SUCCESS, ItemStack.EMPTY); }
        @Override public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos b, EnumHand h, EnumFacing f, float x, float y, float z) { if (h == EnumHand.OFF_HAND || !p.isSneaking()) return EnumActionResult.PASS; if (!w.isRemote) say(p, "table_cloth.shopping_list_discarded", null); p.setHeldItem(h, ItemStack.EMPTY); return EnumActionResult.SUCCESS; }
    }

    /** matches packages by their address */
    public static class BoxFilter extends ItemFilter {
        private static final String MENU = "create:package_filter";
        public BoxFilter() { super(false); ModernMenus.container(MENU, (p, x, y, z) -> new FilterMenu(p, EnumHand.values()[x & 1]), (p, x, y, z) -> FilterClient.screen(new FilterMenu(p, EnumHand.values()[x & 1]))); }
        private static final class FilterClient { static Object screen(FilterMenu m) { return new com.electrifiedded.create.client.GuiBoxFilter(m); } }
        public static String address(ItemStack s) { return s.hasTagCompound() ? s.getTagCompound().getString("Address") : ""; }
        @Override protected java.util.function.Predicate<ItemStack> tester(ItemStack f) { String a = address(f); return s -> a.trim().isEmpty() ? Box.is(s) : Box.is(s) && Box.fits(s, a); }
        @Override public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) { if (p.isSneaking() || h != EnumHand.MAIN_HAND) return new ActionResult<>(EnumActionResult.PASS, p.getHeldItem(h)); if (!w.isRemote) ModernMenus.openContainer(p, MENU, h.ordinal(), 0, 0); return new ActionResult<>(EnumActionResult.SUCCESS, p.getHeldItem(h)); }
        @Override @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) { if (!address(s).isEmpty()) l.add(TextFormatting.GOLD + "\u2192 " + address(s)); }
    }
    public static class FilterMenu extends GhostMenu {
        FilterMenu(EntityPlayer p, EnumHand h) { super(p, h, 40, 101); }
        public String address() { return BoxFilter.address(edited()); }
        @Override public void message(NBTTagCompound t) { String a = t.getString("Address"); if (a.length() > 25 || !(edited().getItem() instanceof BoxFilter)) return; if (a.isEmpty()) edited().setTagCompound(null); else edited().setTagInfo("Address", new NBTTagString(a)); }
        @Override public ItemStack transferStackInSlot(EntityPlayer p, int id) { return ItemStack.EMPTY; }
    }
}
