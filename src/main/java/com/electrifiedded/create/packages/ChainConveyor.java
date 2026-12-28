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

import com.electrifiedded.archaiclib.modern.kinetics.*;

/** A wheel that carries packages on chains to other wheels. */
public class ChainConveyor extends BlockKinetic {
    /** degrees between the way to the other wheel and the place where the chain leaves this one */
    private static final float OFF = 35;
    public ChainConveyor(ModernSpec s) {
        super(s, Tile::new);
        shape(b -> box(-10, 0, -10, 26, 16, 26));
        collision(b -> box(0, 0, 0, 16, 16, 16));
    }
    /** what stands for a chain in 1.12 */
    public static Item chain() { return Item.getItemFromBlock(Blocks.IRON_BARS); }
    @Nullable public static Tile at(World w, BlockPos p) { TileEntity t = w.isBlockLoaded(p) ? w.getTileEntity(p) : null; return t instanceof Tile ? (Tile) t : null; }
    @Override public EnumFacing.Axis rotorAxis(IBlockState s) { return EnumFacing.Axis.Y; }
    @Override protected IBlockState wrenchTurn(IBlockState s, EnumFacing side) { return s; }
    @Override
    public boolean canPlaceBlockAt(World w, BlockPos p) { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (w.getBlockState(p.add(x, 0, z)).getBlock() == this) return false; return super.canPlaceBlockAt(w, p); }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        Item i = e.getHeldItem(hand).getItem();
        if (i == chain()) { if (w.isRemote && hand == EnumHand.MAIN_HAND) CreateMod.proxy.chainUsed(p); return true; }
        return i == Item.getItemFromBlock(AllContent.PACKAGE_FROGPORT);
    }
    @Override public void onBlockHarvested(World w, BlockPos p, IBlockState s, EntityPlayer e) { Tile t = at(w, p); if (t != null && e.isCreative()) t.noDrops = true; super.onBlockHarvested(w, p, s, e); }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (t != null && !w.isRemote) t.broken(); super.breakBlock(w, p, s); }

    public static int cost(BlockPos way) { return (int) Math.max(Math.round(Math.sqrt(way.distanceSq(BlockPos.ORIGIN)) / 2.5), 1); }
    /** null = these two can be connected; else what is wrong */
    @Nullable
    public static String problem(World w, BlockPos a, BlockPos b) {
        Tile s = at(w, a), t = at(w, b);
        if (s == null || t == null) return "blocks_invalid";
        BlockPos d = b.subtract(a);
        double l = Math.sqrt(d.distanceSq(BlockPos.ORIGIN)), flat = Math.sqrt(d.getX() * d.getX() + d.getZ() * d.getZ()) - 1.5;
        if (l >= CreateConfig.chainLength) return "too_far";
        if (l < 2.5) return "too_close";
        if (flat <= 0) return "cannot_connect_vertically";
        if (Math.abs(d.getY()) / flat > 1) return "too_steep";
        if (s.ways.size() >= CreateConfig.chainWays || t.ways.size() >= CreateConfig.chainWays) return "cannot_add_more_connections";
        return s.ways.contains(d) || t.ways.contains(BlockPos.ORIGIN.subtract(d)) ? "already_connected" : null;
    }
    /** takes chains from the player */
    public static boolean pay(EntityPlayer p, int n, boolean simulate) {
        if (p.isCreative()) return true;
        int have = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); i++) if (p.inventory.getStackInSlot(i).getItem() == chain()) have += p.inventory.getStackInSlot(i).getCount();
        if (have < n) return false;
        if (!simulate) p.inventory.clearMatchingItems(chain(), -1, n, null);
        return true;
    }
    static void install() {
        CreateNet.onServer("chain", (p, t) -> {
            BlockPos a = BlockPos.fromLong(t.getLong("A")), b = BlockPos.fromLong(t.getLong("B"));
            double r = CreateConfig.chainLength + 16;
            Tile s = p.getDistanceSqToCenter(a) < r * r && p.world.isBlockModifiable(p, a) && !p.isSpectator() && p.capabilities.allowEdit ? at(p.world, a) : null;
            Tile o = s == null ? null : at(p.world, b);
            if (s == null) return;
            if (t.getBoolean("On")) { if (o != null && problem(p.world, a, b) == null && pay(p, cost(b.subtract(a)), false)) { s.connect(b); o.connect(a); } return; }
            if (!s.ways.contains(b.subtract(a))) return;
            if (!p.isCreative()) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(chain(), cost(b.subtract(a))));
            p.world.playSound(null, p.getPosition(), SoundEvents.BLOCK_METAL_BREAK, SoundCategory.BLOCKS, 1, 1);
            s.disconnect(b);
            if (o != null) o.disconnect(a);
        });
        CreateNet.onServer("chain_box", (p, t) -> {
            BlockPos a = BlockPos.fromLong(t.getLong("Pos"));
            double r = CreateConfig.chainLength + 16;
            Tile s = p.getDistanceSqToCenter(a) < r * r && !p.isSpectator() ? at(p.world, a) : null;
            if (s == null) return;
            BlockPos way = t.hasKey("Way") ? BlockPos.fromLong(t.getLong("Way")) : null;
            if (way != null && !s.ways.contains(way)) return;
            if (!t.getBoolean("Take")) {
                ItemStack h = p.getHeldItemMainhand();
                float at = t.getFloat("At");
                if (!Box.is(h) || !s.hasRoom(way) || Float.isNaN(at)) return;
                s.put(new Load(way == null ? wrap(at) : MathHelper.clamp(at, 0, s.path(way).length), ItemHandlerHelper.copyStackWithSize(h, 1)), way);
                if (!p.isCreative()) h.shrink(1);
                return;
            }
            List<Load> l = way == null ? s.loop : s.moving.get(way);
            Load q = null;
            if (l != null) for (Load o : l) if (o.id == t.getInteger("Id")) q = o;
            if (q == null) return;
            l.remove(q);
            if (p.getHeldItemMainhand().isEmpty()) p.setHeldItem(EnumHand.MAIN_HAND, q.box.copy()); else ItemHandlerHelper.giveItemToPlayer(p, q.box.copy());
            s.sync();
        });
        CreateNet.onServer("chain_ride", (p, t) -> { Tile s = at(p.world, BlockPos.fromLong(t.getLong("Pos"))); if (s != null && p.getDistanceSqToCenter(s.pos()) < 64 * 64) { p.fallDistance = 0; hang((EntityPlayerMP) p); } });
    }
    /** the server must not kick those who hang on a chain for flying */
    private static void hang(EntityPlayerMP p) { com.electrifiedded.archaiclib.modern.contraption.ContraptionCollider.onGround(p); }

    static float wrap(float a) { a %= 360; return a < 0 ? a + 360 : a; }
    static float between(float a, float b) { return MathHelper.wrapDegrees(b - a); }

    /** a chain: where it leaves this wheel and where it ends, in the world */
    public static final class Path { public final float angle, length; public final Vec3d from, to; Path(float a, Vec3d f, Vec3d t) { angle = a; from = f; to = t; length = (float) f.distanceTo(t); } }
    /** a frogport; {@code way} null = on the wheel */
    static final class Stop { final float at; @Nullable final BlockPos way; final String address; Stop(float a, @Nullable BlockPos w, String s) { at = a; way = w; address = s; } }
    /** a package on its way */
    public static final class Load {
        private static int ids;
        public float at;
        public final ItemStack box;
        public final int id;
        boolean flipped;
        Load(float at, ItemStack s) { this(at, s, ++ids); }
        private Load(float at, ItemStack s, int id) { this.at = at; box = s; this.id = id; }
        NBTTagCompound write() { NBTTagCompound t = new NBTTagCompound(); t.setFloat("Position", at); t.setTag("Item", box.writeToNBT(new NBTTagCompound())); t.setInteger("NetID", id); return t; }
        static Load read(NBTTagCompound t, boolean client) { ItemStack s = new ItemStack(t.getCompoundTag("Item")); return client ? new Load(t.getFloat("Position"), s, t.getInteger("NetID")) : new Load(t.getFloat("Position"), s); }
        /** client: it swings behind the chain */
        public static final class Swing { public Vec3d to, toBefore, at, before; public Vec3d speed = Vec3d.ZERO; public float yaw, yawBefore; public boolean flipped; public long seen; public Tile on; @Nullable public BlockPos way; public Load load; }
    }

    /** Which way leads to which address. Wheels tell each other. */
    static final class Routes {
        private static final int KEEP = 100, KEEP_PORT = 20;
        private static final class Route { final String address; final int far; final BlockPos way; int left; final boolean end; Route(String a, int f, BlockPos w, int l, boolean e) { address = a; far = f; way = w; left = l; end = e; } }
        private final List<Route> list = new ArrayList<>();
        private int age;
        private boolean changed;
        void tick() { for (Route r : list) r.left--; changed |= list.removeIf(r -> r.left <= 0); age++; }
        boolean tells() { return changed || age > KEEP - 20; }
        void told() { changed = false; age = 0; }
        void port(String a, BlockPos way) { add(new Route(a, a.equals("*") ? 1000 : 0, way, KEEP_PORT, true)); }
        void forget(String a) { list.removeIf(r -> r.end && r.address.equals(a)); changed = true; }
        BlockPos wayFor(ItemStack box) { for (Route r : list) if (Box.fits(box, r.address)) return r.way; return BlockPos.ORIGIN; }
        void tell(BlockPos way, Routes other) {
            BlockPos back = BlockPos.ORIGIN.subtract(way);
            for (Route r : list) if (r.end || !way.equals(r.way)) other.add(new Route(r.address, r.far + 1, back, KEEP, false));
            other.list.removeIf(r -> r.left < KEEP && !r.end && back.equals(r.way));
        }
        private void add(Route n) {
            int i = 0;
            for (; i < list.size(); i++) {
                Route o = list.get(i);
                if (o.far > n.far) break;
                if (!o.address.equals(n.address)) continue;
                if (o.far == n.far && o.way.equals(n.way)) o.left = KEEP;
                return;
            }
            list.add(i, n);
            changed = true;
        }
    }

    public static class Tile extends TileKinetic {
        /** client: the ones that are there */
        public static final Set<Tile> SEEN = Collections.newSetFromMap(new WeakHashMap<>());
        /** to the other wheels, from here */
        public final Set<BlockPos> ways = new LinkedHashSet<>();
        private Map<BlockPos, Path> paths;
        private boolean backwards, check = true;
        boolean noDrops;
        final Map<BlockPos, Stop> ports = new HashMap<>();
        final Routes routes = new Routes();
        public final List<Load> loop = new ArrayList<>();
        /** what goes round here */
        public List<ItemStack> passing() { List<ItemStack> l = new ArrayList<>(); for (Load k : loop) l.add(k.box); return l; }
        public final Map<BlockPos, List<Load>> moving = new LinkedHashMap<>();
        BlockPos pos() { return pos; }

        public boolean backwards() { return backwards; }
        private void prepare() {
            if (speed() != 0 && speed() < 0 != backwards) { backwards ^= true; paths = null; }
            if (paths != null) return;
            paths = new HashMap<>();
            for (BlockPos w : ways) {
                float d = (float) Math.toDegrees(MathHelper.atan2(w.getX(), w.getZ())), a = wrap(d - (backwards ? -OFF : OFF)), b = wrap(a + 180 + (backwards ? -2 : 2) * OFF);
                paths.put(w, new Path(a, around(pos, a, 1.25), around(pos.add(w), b, 1.25)));
            }
        }
        private static Vec3d around(BlockPos p, float angle, double r) { double a = Math.toRadians(angle); return new Vec3d(p.getX() + .5 + Math.sin(a) * r, p.getY() + 6 / 16., p.getZ() + .5 + Math.cos(a) * r); }
        public Path path(BlockPos way) { prepare(); return paths.get(way); }
        public Vec3d spot(float at, @Nullable BlockPos way) {
            if (way == null) return around(pos, at, .875);
            Path p = path(way);
            return p == null ? new Vec3d(pos) : p.from.add(p.to.subtract(p.from).normalize().scale(Math.min(p.length, at)));
        }
        public float yaw(float at, @Nullable BlockPos way) {
            if (way == null) return MathHelper.wrapDegrees(at) + (backwards ? 180 : 0);
            Path p = path(way);
            return p == null ? 0 : MathHelper.wrapDegrees((float) Math.toDegrees(MathHelper.atan2(p.to.x - p.from.x, p.to.z - p.from.z)) - 90);
        }
        /** where a box that came along {@code way} gets on the other wheel */
        public float arrival(BlockPos way) { return wrap(path(way).angle + 180 + (backwards ? -2 : 2) * OFF); }
        private boolean room() { return loop.size() + moving.size() < CreateConfig.chainCapacity; }
        boolean hasRoom(@Nullable BlockPos way) { if (way == null) return room(); Tile o = ChainConveyor.at(world, pos.add(way)); return o != null && o.room(); }
        void put(Load l, @Nullable BlockPos way) { if (way == null) loop.add(l); else moving.computeIfAbsent(way, k -> new ArrayList<>()).add(l); if (!world.isRemote) sync(); }

        /** whether a box on the wheel came past {@code spot} in this tick */
        public boolean passed(float now, float before, float spot) { double a = Math.signum(between(spot, before)), b = Math.signum(between(spot, now)); return backwards ? a > b : a < b; }
        public float perTick() { return Math.abs(speed()) / 360; }
        public float degrees() { return speed() / 360 / (float) (Math.PI * 1.5) * 360; }

        private boolean give(Load l, BlockPos port) {
            TileEntity t = world.getTileEntity(pos.add(port));
            if (!(t instanceof PackagePort.Frog) || ((PackagePort.Frog) t).busy || ((PackagePort.Frog) t).full()) return false;
            ((PackagePort.Frog) t).start(l.box, false);
            return true;
        }
        private void expect(BlockPos port) { TileEntity t = world.getTileEntity(pos.add(port)); if (t instanceof PackagePort.Frog) ((PackagePort.Frog) t).expect(); }

        private void run() {
            boolean was = backwards, server = !world.isRemote, sync = false;
            prepare();
            if (speed() == 0) return;
            if (was != backwards) for (Map.Entry<BlockPos, List<Load>> e : moving.entrySet()) {
                Tile o = ChainConveyor.at(world, pos.add(e.getKey()));
                if (o == null) continue;
                Path p = path(e.getKey());
                for (Iterator<Load> i = e.getValue().iterator(); i.hasNext(); ) {
                    Load l = i.next();
                    if (l.flipped) continue;
                    l.flipped = true;
                    if (p != null) l.at = p.length - l.at;
                    i.remove();
                    if (o.ways.contains(BlockPos.ORIGIN.subtract(e.getKey()))) o.put(l, BlockPos.ORIGIN.subtract(e.getKey())); else drop(l, e.getKey());
                    sync = true;
                }
            }
            float step = perTick(), turn = degrees();
            for (Map.Entry<BlockPos, List<Load>> e : moving.entrySet()) {
                Path p = path(e.getKey());
                if (p == null) continue;
                travelling:
                for (Iterator<Load> i = e.getValue().iterator(); i.hasNext(); ) {
                    Load l = i.next();
                    l.flipped = false;
                    float before = l.at, ahead = Math.min(p.length, before + step * 5);
                    l.at = Math.min(p.length, before + step);
                    if (!server) continue;
                    for (Map.Entry<BlockPos, Stop> s : ports.entrySet()) {
                        Stop o = s.getValue();
                        if (!e.getKey().equals(o.way) || before > o.at || ahead < o.at || !Box.fits(l.box, o.address)) continue;
                        if (l.at < o.at) { expect(s.getKey()); continue; }
                        if (!give(l, s.getKey())) continue;
                        i.remove();
                        sync = true;
                        continue travelling;
                    }
                    if (l.at < p.length) continue;
                    Tile o = ChainConveyor.at(world, pos.add(e.getKey()));
                    if (o == null) continue;
                    l.at = arrival(e.getKey());
                    i.remove();
                    o.put(l, null);
                    sync = true;
                }
            }
            moving.values().removeIf(List::isEmpty);
            looping:
            for (Iterator<Load> i = loop.iterator(); i.hasNext(); ) {
                Load l = i.next();
                l.flipped = false;
                float before = l.at, ahead = wrap(before + turn * 5);
                l.at = wrap(before + turn);
                if (!server) continue;
                for (Map.Entry<BlockPos, Stop> s : ports.entrySet()) {
                    Stop o = s.getValue();
                    if (o.way != null) continue;
                    boolean here = passed(l.at, before, o.at);
                    if (!here && !passed(ahead, before, o.at) || !Box.fits(l.box, o.address)) continue;
                    if (!here) { expect(s.getKey()); continue; }
                    if (!give(l, s.getKey())) continue;
                    i.remove();
                    sync = true;
                    continue looping;
                }
                for (BlockPos w : ways) {
                    if (!passed(l.at, before, path(w).angle) || !routes.wayFor(l.box).equals(w)) continue;
                    Tile o = ChainConveyor.at(world, pos.add(w));
                    if (o != null && o.loop.size() >= CreateConfig.chainCapacity) continue;
                    l.at = 0;
                    i.remove();
                    put(l, w);
                    sync = true;
                    continue looping;
                }
            }
            if (sync) sync();
        }

        @Override
        protected void kineticTick() {
            if (check) {
                check = false;
                boolean gone = false;
                for (BlockPos w : new ArrayList<>(ways)) if (world.isBlockLoaded(pos.add(w))) { Tile o = ChainConveyor.at(world, pos.add(w)); if (o == null || !o.ways.contains(BlockPos.ORIGIN.subtract(w))) { ways.remove(w); gone = true; } }
                if (gone) { paths = null; sync(); }
            }
            routes.tick();
            if (routes.tells()) { for (BlockPos w : ways) { Tile o = ChainConveyor.at(world, pos.add(w)); if (o != null) routes.tell(w, o.routes); } routes.told(); }
            // ports report every ten ticks
            if (world.getTotalWorldTime() % 200 == 0) ports.keySet().removeIf(p -> world.isBlockLoaded(pos.add(p)) && !(world.getTileEntity(pos.add(p)) instanceof PackagePort.Frog));
            run();
        }
        /** client: called for each box in each tick */
        public static java.util.function.BiConsumer<Tile, Load.Swing> swings;
        public static final Map<Integer, Load.Swing> SWINGS = new HashMap<>();
        @Override
        protected void clientTick() {
            super.clientTick();
            SEEN.add(this);
            run();
            for (Load l : loop) swing(l, null);
            for (Map.Entry<BlockPos, List<Load>> e : moving.entrySet()) for (Load l : e.getValue()) swing(l, e.getKey());
        }
        private void swing(Load l, @Nullable BlockPos way) {
            Load.Swing s = SWINGS.computeIfAbsent(l.id, k -> new Load.Swing());
            long now = world.getTotalWorldTime();
            if (s.seen == now && s.at != null) return;
            s.seen = now;
            s.on = this; s.way = way; s.load = l;
            s.flipped = backwards;
            Vec3d v = spot(l.at, way);
            s.toBefore = s.to; s.before = s.at; s.yawBefore = s.yaw;
            s.to = v.subtract(0, 9 / 16., 0);
            if (s.at == null) { s.at = s.before = s.toBefore = s.to; s.yaw = s.yawBefore = yaw(l.at, way); return; }
            if (s.at.squareDistanceTo(v) > 2.25) s.at = v.add(s.at.subtract(v).normalize().scale(1.5));
            s.speed = s.speed.subtract(0, .25, 0).scale(.75).add(v.subtract(s.at).scale(.25));
            s.at = s.at.add(s.speed);
            s.yaw += MathHelper.wrapDegrees(yaw(l.at, way) - s.yaw) * .25f;
            if (now % 40 == 0) SWINGS.values().removeIf(o -> Math.abs(now - o.seen) > 30);
        }

        void connect(BlockPos other) { if (!ways.add(other.subtract(pos))) return; paths = null; detach(); restart(); sync(); }
        void disconnect(BlockPos other) {
            BlockPos w = other.subtract(pos);
            if (!ways.contains(w)) return;
            detach();
            List<Load> l = moving.remove(w);
            if (l != null) for (Load o : l) drop(o, w);
            ways.remove(w);
            paths = null;
            restart();
            sync();
        }
        private void drop(Load l, @Nullable BlockPos way) { Vec3d v = spot(l.at, way); world.spawnEntity(new EntityBox(world, v.x, v.y - .5, v.z, l.box)); }
        void broken() {
            for (BlockPos w : new ArrayList<>(ways)) {
                Path p = path(w);
                int n = cost(w);
                if (!noDrops) for (int i = 0; i < n; i++) { Vec3d v = p.from.add(p.to.subtract(p.from).scale((i + .5) / n)); world.spawnEntity(new net.minecraft.entity.item.EntityItem(world, v.x, v.y, v.z, new ItemStack(chain()))); }
                Tile o = ChainConveyor.at(world, pos.add(w));
                if (o != null) o.disconnect(pos);
            }
            for (Load l : loop) drop(l, null);
            for (Map.Entry<BlockPos, List<Load>> e : moving.entrySet()) for (Load l : e.getValue()) drop(l, e.getKey());
            loop.clear();
            moving.clear();
        }
        @Override protected void addConnectionPlaces(List<BlockPos> l) { super.addConnectionPlaces(l); for (BlockPos w : ways) l.add(pos.add(w)); }
        @Override protected float customRatio(TileKinetic to, BlockPos diff, boolean shafts) { return to instanceof Tile && ways.contains(diff) ? 1 : 0; }
        @Override protected boolean customConnection(TileKinetic o) { return o instanceof Tile && ways.contains(o.getPos().subtract(pos)); }
        @Override public AxisAlignedBB getRenderBoundingBox() { AxisAlignedBB b = new AxisAlignedBB(pos).grow(2); for (BlockPos w : ways) b = b.union(new AxisAlignedBB(pos.add(w)).grow(2)); return b; }
        @Override public double getMaxRenderDistanceSquared() { return 256 * 256; }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            NBTTagList l = new NBTTagList();
            for (BlockPos w : ways) l.appendTag(NBTUtil.createPosTag(w));
            t.setTag("Connections", l);
            l = new NBTTagList();
            for (Load o : loop) l.appendTag(o.write());
            t.setTag("LoopingPackages", l);
            l = new NBTTagList();
            for (Map.Entry<BlockPos, List<Load>> e : moving.entrySet()) {
                NBTTagCompound c = new NBTTagCompound();
                c.setTag("Target", NBTUtil.createPosTag(e.getKey()));
                NBTTagList k = new NBTTagList();
                for (Load o : e.getValue()) k.appendTag(o.write());
                c.setTag("Packages", k);
                l.appendTag(c);
            }
            t.setTag("TravellingPackages", l);
            return super.writeToNBT(t);
        }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            boolean client = world != null && world.isRemote;
            ways.clear();
            for (NBTBase b : t.getTagList("Connections", 10)) ways.add(NBTUtil.getPosFromTag((NBTTagCompound) b));
            loop.clear();
            for (NBTBase b : t.getTagList("LoopingPackages", 10)) loop.add(Load.read((NBTTagCompound) b, client));
            moving.clear();
            for (NBTBase b : t.getTagList("TravellingPackages", 10)) { List<Load> l = new ArrayList<>(); for (NBTBase o : ((NBTTagCompound) b).getTagList("Packages", 10)) l.add(Load.read((NBTTagCompound) o, client)); moving.put(NBTUtil.getPosFromTag(((NBTTagCompound) b).getCompoundTag("Target")), l); }
            paths = null;
        }
    }
}
