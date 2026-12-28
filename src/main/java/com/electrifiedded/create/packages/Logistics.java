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

import net.minecraft.world.storage.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The nets of stock links: what they have, who owns them, what is on its way, and sending orders. */
public final class Logistics {
    private Logistics() {}
    public static final int RESTOCK = 0, REDSTONE = 1, PLAYER = 2;
    private static final int[] BUSY = {10, 20, 50};
    private static final Random RANDOM = new Random();

    // ---- blocks that belong to a net ----

    public abstract static class Linked extends TileModern {
        public UUID net = UUID.randomUUID();
        private boolean known;
        /** 15 turns a link off; the weakest signal is asked first */
        public int power;
        @Override public void onLoad() { super.onLoad(); join(); }
        final void join() { if (!known && world != null) { known = true; members(world.isRemote).computeIfAbsent(net, k -> Collections.newSetFromMap(new IdentityHashMap<>())).add(this); } }
        final void leave() { if (!known || world == null) return; known = false; Set<Linked> s = members(world.isRemote).get(net); if (s != null) { s.remove(this); if (s.isEmpty()) members(world.isRemote).remove(net); } }
        @Override public void invalidate() { leave(); super.invalidate(); }
        @Override public void onChunkUnload() { leave(); super.onChunkUnload(); }
        @Override public void validate() { super.validate(); }
        public boolean mayUse(EntityPlayer p) {
            if (Logistics.mayUse(net, p)) return true;
            TextComponentTranslation t = new TextComponentTranslation("create.logistically_linked.protected");
            t.getStyle().setColor(TextFormatting.RED);
            p.sendStatusMessage(t, true);
            return false;
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setUniqueId("Freq", net); t.setByte("Power", (byte) power); return super.writeToNBT(t); }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            if (t.hasUniqueId("Freq")) { UUID n = t.getUniqueId("Freq"); if (!n.equals(net)) { boolean k = known; leave(); net = n; if (k) join(); } }
            power = t.getByte("Power");
        }
        public void tune(UUID n) { leave(); net = n; join(); sync(); }
    }
    private static final Map<UUID, Set<Linked>> HERE = new HashMap<>(), SEEN = new HashMap<>();
    private static Map<UUID, Set<Linked>> members(boolean client) { return client ? SEEN : HERE; }
    public static List<Linked> members(UUID net, boolean client) { Set<Linked> s = members(client).get(net); List<Linked> l = new ArrayList<>(); if (s != null) for (Linked t : s) if (!t.isInvalid() && t.power < 15) l.add(t); return l; }

    // ---- saved ----

    /** things that are on their way */
    public static final class Promises {
        private static final class One { int age; final Stock.Entry what; One(int a, Stock.Entry w) { age = a; what = w; } }
        private final List<One> list = new ArrayList<>();
        public void add(ItemStack s, int n) { list.add(new One(0, new Stock.Entry(ItemHandlerHelper.copyStackWithSize(s, 1), n))); }
        /** @param ticks older ones are forgotten, -1 = never */
        public int count(ItemStack s, int ticks) { list.removeIf(o -> ticks != -1 && o.age >= ticks && o.what.is(s)); int n = 0; for (One o : list) if (o.what.is(s)) n += o.what.count; return n; }
        public void clear(ItemStack s) { list.removeIf(o -> o.what.is(s)); }
        public void arrived(ItemStack s, int n) {
            for (Iterator<One> i = list.iterator(); i.hasNext() && n > 0; ) {
                One o = i.next();
                if (!o.what.is(s)) continue;
                int k = Math.min(n, o.what.count);
                n -= k;
                if ((o.what.count -= k) <= 0) i.remove();
            }
        }
        public void tick() { for (One o : list) o.age++; }
        public boolean isEmpty() { return list.isEmpty(); }
        public NBTTagList write() { NBTTagList l = new NBTTagList(); for (One o : list) { NBTTagCompound t = o.what.write(); t.setInteger("Age", o.age); l.appendTag(t); } return l; }
        public void read(NBTTagList l) { list.clear(); for (NBTBase b : l) list.add(new One(((NBTTagCompound) b).getInteger("Age"), Stock.Entry.read((NBTTagCompound) b))); }
    }
    private static final class Net { @Nullable UUID owner; boolean locked; final Promises promises = new Promises(); final Set<String> links = new HashSet<>(); }
    public static final class Data extends WorldSavedData {
        private final Map<UUID, Net> nets = new HashMap<>();
        public Data(String n) { super(n); }
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            NBTTagList l = new NBTTagList();
            for (Map.Entry<UUID, Net> e : nets.entrySet()) {
                NBTTagCompound c = new NBTTagCompound();
                c.setUniqueId("Id", e.getKey());
                if (e.getValue().owner != null) c.setUniqueId("Owner", e.getValue().owner);
                c.setBoolean("Locked", e.getValue().locked);
                c.setTag("Promises", e.getValue().promises.write());
                NBTTagList k = new NBTTagList();
                for (String s : e.getValue().links) k.appendTag(new NBTTagString(s));
                c.setTag("Links", k);
                l.appendTag(c);
            }
            t.setTag("LogisticsNetworks", l);
            return t;
        }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            nets.clear();
            for (NBTBase b : t.getTagList("LogisticsNetworks", 10)) {
                NBTTagCompound c = (NBTTagCompound) b;
                Net n = new Net();
                if (c.hasUniqueId("Owner")) n.owner = c.getUniqueId("Owner");
                n.locked = c.getBoolean("Locked");
                n.promises.read(c.getTagList("Promises", 10));
                for (NBTBase k : c.getTagList("Links", 8)) n.links.add(((NBTTagString) k).getString());
                nets.put(c.getUniqueId("Id"), n);
            }
        }
    }
    @Nullable
    private static Data data() {
        net.minecraft.server.MinecraftServer s = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        World w = s == null ? null : s.getWorld(0);
        if (w == null || w.getMapStorage() == null) return null;
        Data d = (Data) w.getMapStorage().getOrLoadData(Data.class, "create_logistics");
        if (d == null) w.getMapStorage().setData("create_logistics", d = new Data("create_logistics"));
        return d;
    }
    @Nullable private static Net known(UUID id) { Data d = data(); return d == null ? null : d.nets.get(id); }
    private static String place(World w, BlockPos p) { return w.provider.getDimension() + "/" + p.toLong(); }
    static void added(UUID id, World w, BlockPos p, @Nullable UUID owner) { Data d = data(); if (d == null) return; Net n = d.nets.computeIfAbsent(id, k -> new Net()); n.links.add(place(w, p)); if (owner != null && n.owner == null) n.owner = owner; d.markDirty(); }
    static void removed(UUID id, World w, BlockPos p) { Data d = data(); Net n = d == null ? null : d.nets.get(id); if (n == null) return; n.links.remove(place(w, p)); if (n.links.isEmpty()) d.nets.remove(id); d.markDirty(); }
    /** links that are not loaded now */
    public static int missing(UUID id) { Net n = known(id); if (n == null) return 0; int here = 0; Set<Linked> s = HERE.get(id); if (s != null) for (Linked l : s) if (l instanceof StockLink.Tile) here++; return Math.max(0, n.links.size() - here); }
    public static boolean mayUse(UUID id, EntityPlayer p) { Net n = known(id); return n == null || n.owner == null || !n.locked || n.owner.equals(p.getUniqueID()); }
    public static boolean mayLock(UUID id, EntityPlayer p) { Net n = known(id); return n == null || n.owner == null || n.owner.equals(p.getUniqueID()); }
    public static boolean exists(UUID id) { return known(id) != null; }
    public static boolean locked(UUID id) { Net n = known(id); return n != null && n.locked; }
    public static void lock(UUID id, boolean on) { Net n = known(id); if (n != null) { n.locked = on; data().markDirty(); } }
    /** null if there is no such net */
    @Nullable public static Promises promises(UUID id) { Net n = known(id); if (n != null) data().markDirty(); return n == null ? null : n.promises; }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        time++;
        Data d = data();
        if (d != null) for (Net n : d.nets.values()) n.promises.tick();
        if (time % 1200 == 0) COUNTED.values().removeIf(c -> time - c.time > 200);
    }
    public static void stopped() { HERE.clear(); COUNTED.clear(); }

    // ---- what there is ----

    private static final class Counted { long time; Stock stock; }
    private static final Map<UUID, Counted> COUNTED = new HashMap<>();
    static long time;
    /** @param exact counted in this tick, else up to a second old */
    public static Stock stock(UUID id, boolean exact) {
        Counted c = COUNTED.get(id);
        if (c != null && time - c.time < (exact ? 1 : 20)) return c.stock;
        c = new Counted();
        c.time = time;
        c.stock = new Stock();
        Set<Object> done = new HashSet<>();
        for (Linked l : members(id, false)) {
            BlockPackager.Tile p = l instanceof StockLink.Tile ? ((StockLink.Tile) l).packager() : null;
            if (p == null) continue;
            Object k = p.inventoryKey();
            if (k != null && !done.add(k)) continue;
            Stock s = p.available();
            c.stock.add(s);
            c.stock.sources++;
        }
        COUNTED.put(id, c);
        return c.stock;
    }
    static void taken(UUID id, ItemStackHandler items) { Counted c = COUNTED.get(id); if (c != null) for (int i = 0; i < items.getSlots(); i++) { ItemStack s = items.getStackInSlot(i); if (!s.isEmpty()) c.stock.add(s, -Math.min(c.stock.count(s), s.getCount())); } }
    /** without the inventory {@code but} */
    public static int stockOf(UUID id, ItemStack s, @Nullable Object but) {
        int n = 0;
        for (Linked l : members(id, false)) {
            BlockPackager.Tile p = l instanceof StockLink.Tile ? ((StockLink.Tile) l).packager() : null;
            if (p != null && (but == null || !but.equals(p.inventoryKey()))) n = (int) Math.min(Stock.ENDLESS, (long) n + p.available().count(s));
        }
        return n;
    }

    // ---- orders ----

    /** some of one item from one inventory */
    static final class Request {
        final ItemStack item; int count; final String address; final int link; final boolean[] lastLink; final int[] index = {0}; final int order; @Nullable final Box.Order context;
        Request(ItemStack i, int n, String a, int l, boolean[] last, int o, @Nullable Box.Order c) { item = i; count = n; address = a; link = l; lastLink = last; order = o; context = c; }
    }

    /** who sends what; nothing happens yet */
    public static Map<BlockPackager.Tile, List<Request>> plan(UUID id, Box.Order order, @Nullable Object but, String address) {
        Map<BlockPackager.Tile, List<Request>> r = new LinkedHashMap<>();
        List<Stock.Entry> want = new ArrayList<>();
        for (Stock.Entry e : order.stacks) if (!e.stack.isEmpty() && e.count > 0) want.add(e);
        List<Linked> all = members(id, false);
        all.sort(Comparator.comparingInt(l -> l.power));
        // of several links on one inventory any one may answer
        Map<Object, List<StockLink.Tile>> same = new LinkedHashMap<>();
        for (Linked l : all) {
            BlockPackager.Tile p = l instanceof StockLink.Tile ? ((StockLink.Tile) l).packager() : null;
            if (p == null) continue;
            Object k = p.inventoryKey();
            if (k != null && k.equals(but)) continue;
            same.computeIfAbsent(k == null ? l : k, x -> new ArrayList<>()).add((StockLink.Tile) l);
        }
        List<StockLink.Tile> links = new ArrayList<>(), used = new ArrayList<>();
        for (List<StockLink.Tile> l : same.values()) links.add(l.get(RANDOM.nextInt(l.size())));
        boolean[] last = {false};
        Box.Order context = order;
        int number = RANDOM.nextInt();
        for (int i = 0; i < want.size(); i++) {
            Stock.Entry e = want.get(i);
            int left = e.count;
            for (StockLink.Tile l : links) {
                int at = used.indexOf(l), index = at < 0 ? used.size() : at;
                boolean[] flag = index == used.size() - 1 ? last : new boolean[1];
                BlockPackager.Tile p = l.packager();
                int n = p == null ? 0 : Math.min(left, p.available().count(e.stack));
                if (n <= 0) continue;
                // flags of a link that was used before belong to its first request
                if (at >= 0 && at < used.size() - 1) flag = new boolean[1];
                r.computeIfAbsent(p, k -> new ArrayList<>()).add(new Request(e.stack, n, address, index, flag, number, context));
                if (at < 0) { context = null; used.add(l); last = flag; }
                left -= n;
                if (left > 0) continue;
                if (i == want.size() - 1) last[0] = true;
                break;
            }
        }
        return r;
    }
    /** false if a packager has too much to do */
    public static boolean send(UUID id, int kind, Box.Order order, @Nullable Object but, String address) {
        if (order.isEmpty()) return false;
        Map<BlockPackager.Tile, List<Request>> r = plan(id, order, but, address);
        for (BlockPackager.Tile p : r.keySet()) if (p.queued() >= BUSY[kind]) return false;
        send(r);
        return true;
    }
    public static boolean busy(Map<BlockPackager.Tile, List<Request>> r, int kind) { for (BlockPackager.Tile p : r.keySet()) if (p.queued() >= BUSY[kind]) return true; return false; }
    public static void send(Map<BlockPackager.Tile, List<Request>> r) {
        for (Map.Entry<BlockPackager.Tile, List<Request>> e : r.entrySet()) {
            List<Request> l = new ArrayList<>(e.getValue());
            if (!l.isEmpty()) e.getKey().flash();
            for (int i = 0; i < 100 && !l.isEmpty(); i++) e.getKey().pack(l);
            e.getKey().available();
            e.getKey().sync();
        }
    }
}
