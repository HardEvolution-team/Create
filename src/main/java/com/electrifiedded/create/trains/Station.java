/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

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
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;
import com.electrifiedded.create.contraption.SlidingDoors;
import com.electrifiedded.create.packages.*;

/** Where trains stop, are built and taken apart. */
public class Station extends ModernBlock implements IWrenchable {
    public static final PropertyBool ASSEMBLING = PropertyBool.create("assembling");
    private static final AxisAlignedBB[] BOX = {box(0, 0, 0, 16, 2, 16), box(1, 0, 1, 15, 13, 15)};
    Station(ModernSpec s) { super(s, ASSEMBLING); boxes(x -> BOX); }
    static final String MARK = "create:station";
    /** on maps it is where its rail is */
    @Nullable
    static com.electrifiedded.archaiclib.modern.map.MapMarks.Mark mark(World w, BlockPos p) {
        Tile t = at(w, p);
        Point s = t == null ? null : t.point();
        if (s == null) return null;
        Curve c = t.target.curve();
        return new com.electrifiedded.archaiclib.modern.map.MapMarks.Mark(p, c == null ? t.target.railPos() : new BlockPos(c.at(MathHelper.clamp((t.target.segment + 1) / (double) MathHelper.floor(c.length() * 2), 0, 1))), s.name);
    }
    @Nullable public static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { Tile t = at(w, p); return t != null && t.present ? 15 : 0; }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (t != null) { t.target.gone(); t.areaGone(); InventoryHelper.spawnItemStack(w, p.getX(), p.getY(), p.getZ(), t.schedule); } super.breakBlock(w, p, s); }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing f) { return false; }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand h, EnumFacing f, float hx, float hy, float hz) {
        Tile t = at(w, p);
        if (t == null || e.isSneaking() || h != EnumHand.MAIN_HAND || e.getHeldItem(h).getItem() instanceof com.electrifiedded.archaiclib.modern.wrench.WrenchItem) return false;
        if (e.getHeldItem(h).getItem() == Items.FILLED_MAP) {
            if (!w.isRemote && !com.electrifiedded.archaiclib.modern.map.MapMarks.toggle(w, e.getHeldItem(h), MARK, p)) w.playSound(null, p, TrainSounds.DENY, SoundCategory.BLOCKS, .5f, 1);
            return true;
        }
        if (!t.schedule.isEmpty()) {
            if (!w.isRemote) { ItemHandlerHelper.giveItemToPlayer(e, t.schedule); t.schedule = ItemStack.EMPTY; t.sync(); }
            return true;
        }
        if (w.isRemote && t.known) CreateMod.proxy.stationScreen(t);
        return true;
    }

    // ---- on the rails ----

    /** a postbox as the station knows it, also while it is not loaded */
    static final class Port {
        String address = "";
        ItemStackHandler kept = new ItemStackHandler(18);
        boolean primed;
    }
    public static final class Point extends EdgePoint.Single {
        static { register("station", Point.class, Point::new); }
        static void init() {}
        public String name = "Track Station";
        boolean assembling;
        @Nullable private Train nearest;
        final Map<BlockPos, Port> ports = new LinkedHashMap<>();
        boolean stops(RailGraph.Node to) { return primary(to) && !assembling; }
        @Override public boolean passable(RailGraph.Node to) { return !assembling; }
        void reserve(Train t) { if (nearest() == null || nearest.navigation.distance > t.navigation.distance) nearest = t; }
        void forget(Train t) { if (nearest == t) nearest = null; }
        @Nullable Train nearest() { if (nearest != null && nearest.invalid) nearest = null; return nearest; }
        @Nullable public Train present() { Train t = nearest(); return t == null || t.station() != this ? null : t; }
        @Nullable public Train imminent() { Train t = nearest(); return t == null || t.station() == this ? t : t.navigation.to == null || t.navigation.distance > 30 ? null : t; }
        @Override public void tileAdded(TileEntity t, boolean front) { super.tileAdded(t, front); assembling = ((Tile) t).assembling(); }
        /** the postbox itself, if it is there */
        @Nullable PackagePort.Mail box(BlockPos p) { World w = DimensionManager.getWorld(dim); TileEntity t = w == null || !w.isBlockLoaded(p) ? null : w.getTileEntity(p); return t instanceof PackagePort.Mail ? (PackagePort.Mail) t : null; }
        ItemStackHandler items(Map.Entry<BlockPos, Port> e) { PackagePort.Mail m = box(e.getKey()); return m == null ? e.getValue().kept : m.items; }
        static boolean goes(ItemStack s, @Nullable String to) { return to != null && Box.fits(s, to); }
        void mail() {
            Train t = present();
            if (t == null || ports.isEmpty()) return;
            for (Carriage c : t.carriages) {
                IItemHandler in = c.body.storage.items();
                if (in.getSlots() == 0) continue;
                for (Map.Entry<BlockPos, Port> e : ports.entrySet()) {
                    ItemStackHandler h = items(e);
                    for (int i = 0; i < h.getSlots(); i++) {
                        ItemStack s = h.getStackInSlot(i);
                        if (!Box.is(s) || goes(s, e.getValue().address) || !ItemHandlerHelper.insertItemStacked(in, s.copy(), true).isEmpty()) continue;
                        ItemHandlerHelper.insertItemStacked(in, s.copy(), false);
                        h.setStackInSlot(i, ItemStack.EMPTY);
                        moved(e);
                    }
                }
                for (int i = 0; i < in.getSlots(); i++) {
                    ItemStack s = in.getStackInSlot(i);
                    if (!Box.is(s)) continue;
                    for (Map.Entry<BlockPos, Port> e : ports.entrySet()) {
                        if (!goes(s, e.getValue().address)) continue;
                        ItemStackHandler h = items(e);
                        if (!ItemHandlerHelper.insertItemStacked(h, s.copy(), true).isEmpty()) continue;
                        ItemHandlerHelper.insertItemStacked(h, in.extractItem(i, 64, false), false);
                        moved(e);
                        break;
                    }
                }
            }
        }
        private void moved(Map.Entry<BlockPos, Port> e) {
            rails.markDirty();
            PackagePort.Mail m = box(e.getKey());
            if (m == null) { e.getValue().primed = true; return; }
            BlockPos p = e.getKey();
            ((WorldServer) m.getWorld()).spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, p.getX() + .5, p.getY() + 1, p.getZ() + .5, 6, .3, .2, .3, 0);
        }
        @Override
        protected void readKept(NBTTagCompound t) {
            name = t.getString("Name");
            assembling = t.getBoolean("Assembling");
            for (NBTBase b : t.getTagList("Ports", 10)) { NBTTagCompound c = (NBTTagCompound) b; Port q = new Port(); q.address = c.hasKey("Address") ? c.getString("Address") : null; q.kept.deserializeNBT(c.getCompoundTag("OfflineBuffer")); q.primed = c.getBoolean("Primed"); ports.put(BlockPos.fromLong(c.getLong("Pos")), q); }
        }
        @Override
        protected void write(NBTTagCompound t) {
            super.write(t);
            t.setString("Name", name);
            t.setBoolean("Assembling", assembling);
            NBTTagList l = new NBTTagList();
            ports.forEach((p, q) -> { NBTTagCompound c = new NBTTagCompound(); if (q.address != null) c.setString("Address", q.address); c.setTag("OfflineBuffer", q.kept.serializeNBT()); c.setBoolean("Primed", q.primed); c.setLong("Pos", p.toLong()); l.appendTag(c); });
            t.setTag("Ports", l);
        }
    }

    // ---- where trains are built ----

    static final Map<World, Map<BlockPos, AxisAlignedBB>> AREAS = new WeakHashMap<>();
    static boolean railClicked(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand h) {
        if (h != EnumHand.MAIN_HAND || e.isSneaking()) return false;
        if (w.isRemote) return e.getHeldItem(h).getItem() == Item.getItemFromBlock(com.electrifiedded.create.decor.AllDecor.RAILWAY_CASING);
        Vec3d m = new Vec3d(p).add(.5, .5, .5);
        for (Map.Entry<BlockPos, AxisAlignedBB> a : new ArrayList<>(AREAS.getOrDefault(w, Collections.emptyMap()).entrySet())) {
            Tile t = a.getValue().contains(m) ? at(w, a.getKey()) : null;
            if (t != null && t.clicked(e, h, s, p)) return true;
        }
        return false;
    }

    public static final class Tile extends TileModern implements RailTarget.Holder, TileMessages.Receiver, PackagePort.Station {
        public final RailTarget target = new RailTarget(this, Point.class, Point::new);
        ItemStack schedule = ItemStack.EMPTY;
        /** of the last train that was taken apart here */
        String lastName = "", lastIcon = "traditional";
        int lastColor;
        public SlidingDoors.Side doors = SlidingDoors.Side.ALL;
        /** packed */
        @Nullable public String problem;
        public int problemAt = -1;
        // what screens show
        public String name = "";
        public boolean known, present, canDisassemble, trainBack, hasSchedule, autoSchedule;
        @Nullable public UUID imminent;
        public NBTTagCompound trainInfo = new NBTTagCompound();
        /** client: 0..1 */
        public float flag, flagBefore;
        /** a scene holds the flag up */
        public boolean raised;
        private boolean flagUp;
        // building
        public int length, bogeys;
        public final List<Integer> at = new ArrayList<>();
        private int lazy;

        @Override public RailTarget railTarget() { return target; }
        @Nullable public Point point() { return (Point) target.point(); }
        boolean assembling() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof Station && s.getValue(ASSEMBLING); }
        public boolean isAssembling() { return assembling(); }
        public ItemStack schedule() { return schedule; }
        /** from the station along the train */
        @Nullable public EnumFacing along() { RailShape s = target.shape(); if (s == null) return null; Vec3d a = s.axes.get(0).scale(target.front ? 1 : -1); return EnumFacing.getFacingFromVector((float) a.x, 0, (float) a.z); }

        @Override
        protected void clientTick() {
            flagBefore = flag;
            boolean want = raised || present || assembling();
            if (flag == 0 || flag == 1) { if (want != flagUp) { flagUp = want; if (want) world.playSound(pos.getX(), pos.getY(), pos.getZ(), AllContent.CONTRAPTION_DISASSEMBLE, SoundCategory.BLOCKS, 1, 2, true); } }
            flag = MathHelper.clamp(flag + (flagUp ? .1f : -.1f), 0, 1);
            if (!flagUp && flagBefore > .15f && flag <= .15f) world.playSound(pos.getX(), pos.getY(), pos.getZ(), AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, .75f, 1.5f, true);
            if (assembling()) refresh();
        }
        @Override
        protected void serverTick() {
            target.tick();
            boolean slow = lazy-- <= 0;
            if (slow) { lazy = 19; if (assembling()) refresh(); }
            Point s = point();
            if (s == null) { if (known) { known = false; sync(); } return; }
            Train t = s.imminent();
            boolean here = t != null && t.station() == s, fresh = here != present, dis = here && t.canDisassemble(), sch = here && t.runtime.schedule != null, auto = sch && t.runtime.auto;
            if (here && t.runtime.redraw) { t.runtime.redraw = false; com.electrifiedded.create.display.BlockDisplayLink.each(world, pos, k -> k.transfer(), "train_status", "station_summary"); }
            NBTTagCompound info = info(t);
            boolean change = fresh || !known || dis != canDisassemble || !Objects.equals(imminent, t == null ? null : t.id) || sch != hasSchedule || auto != autoSchedule || !name.equals(s.name) || !info.equals(trainInfo);
            imminent = t == null ? null : t.id;
            present = here; canDisassemble = dis; hasSchedule = sch; autoSchedule = auto; name = s.name; known = true; trainInfo = info;
            trainBack = t != null && t.backwards;
            if (fresh) { auto(); world.updateComparatorOutputLevel(pos, getBlockType()); }
            if (change) sync();
        }
        private static NBTTagCompound info(@Nullable Train t) {
            NBTTagCompound n = new NBTTagCompound();
            if (t == null) return n;
            n.setString("Name", t.name);
            n.setString("Icon", t.icon);
            n.setInteger("Color", t.color);
            int[] l = new int[t.carriages.size()];
            for (int i = 0; i < l.length; i++) l[i] = t.carriages.get(i).spacing;
            n.setIntArray("Cars", l);
            // near enough for the picture
            n.setInteger("Far", t.station() != null ? 0 : (int) t.navigation.distance);
            return n;
        }
        /** a schedule that lies on it goes to the train */
        private void auto() {
            Schedule s = Schedule.of(schedule);
            Point p = point();
            Train t = p == null || s == null || s.entries.isEmpty() ? null : p.present();
            if (t == null) return;
            t.runtime.set(s, true);
            TrainSounds.at(world, pos, TrainSounds.CONFIRM, 1, 1);
            ((WorldServer) world).spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 8, .35, .05, .35, 0);
        }

        // ---- building ----

        void refresh() {
            RailShape s = target.shape();
            if (s == null || s.junction()) { length = bogeys = 0; at.clear(); return; }
            if (!world.isRemote && (point() == null || point().present() != null)) return;
            EnumFacing f = along();
            BlockPos p = target.railPos().offset(f);
            at.clear();
            length = 0;
            for (int i = 0; i < CreateConfig.assemblyLength; i++, p = p.offset(f)) {
                IBlockState b = world.getBlockState(p);
                if (!BlockTrack.is(b) || b.getValue(BlockTrack.SHAPE) != s) { length = Math.max(0, i - 1); break; }
                length = i;
                if (at.size() < CreateConfig.bogeyCount && world.getBlockState(p.up()).getBlock() instanceof BlockBogey) at.add(i);
            }
            bogeys = at.size();
            if (world.isRemote) return;
            BlockPos a = target.railPos().offset(f), b = a.offset(f, Math.max(0, length - 1));
            AREAS.computeIfAbsent(world, k -> new HashMap<>()).put(pos, new AxisAlignedBB(a).union(new AxisAlignedBB(b)));
        }
        void areaGone() { Map<BlockPos, AxisAlignedBB> m = AREAS.get(world); if (m != null) m.remove(pos); }
        @Override public void onChunkUnload() { super.onChunkUnload(); areaGone(); }
        public boolean fits(int i) { if ((i < 3 || bogeys == 0) && i != 0) return false; for (int j : at) if (Math.abs(i - j) <= 2) return false; return true; }

        private void say(EntityPlayer e, String k, boolean bad) { ITextComponent c = new TextComponentTranslation("create.train_assembly." + k); if (bad) c.getStyle().setColor(TextFormatting.RED); e.sendStatusMessage(c, true); }
        boolean clicked(EntityPlayer e, EnumHand h, IBlockState rail, BlockPos p) {
            refresh();
            BlockPos r = target.railPos();
            int i = Math.abs(p.getX() - r.getX()) + Math.abs(p.getZ() - r.getZ()) - 1;
            if (!fits(i)) {
                for (int k = -1; k < 2; k++) {
                    BlockPos q = p.offset(along(), k).up();
                    IBlockState b = world.getBlockState(q);
                    if (!(b.getBlock() instanceof BlockBogey)) continue;
                    ((BlockBogey) b.getBlock()).resize(world, q, b);
                    world.playSound(null, q, SoundEvents.ENTITY_ITEMFRAME_ROTATE_ITEM, SoundCategory.BLOCKS, 1, 1);
                    return true;
                }
                return false;
            }
            ItemStack s = e.getHeldItem(h);
            if (!e.isCreative() && s.getItem() != Item.getItemFromBlock(com.electrifiedded.create.decor.AllDecor.RAILWAY_CASING)) { say(e, "requires_casing", false); return false; }
            BlockPos on = p.up();
            if (world.getBlockState(on).getBlockHardness(world, on) < 0) return false;
            world.destroyBlock(on, true);
            world.setBlockState(on, AllTrains.SMALL_BOGEY.getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, along().getAxis()), 3);
            say(e, "bogey_created", false);
            world.playSound(null, p, SoundEvents.BLOCK_METAL_PLACE, SoundCategory.BLOCKS, 1, .8f);
            if (!e.isCreative()) s.shrink(1);
            return true;
        }
        boolean enter(@Nullable EntityPlayer e) {
            if (assembling()) return false;
            takeApart(e);
            RailShape s = target.shape();
            if (s == null || s.junction() || point() == null) return false;
            Vec3d a = s.axes.get(0);
            if ((a.x != 0 ? 1 : 0) + (a.y != 0 ? 1 : 0) + (a.z != 0 ? 1 : 0) != 1 || world.getTileEntity(pos) != this) return false;
            world.setBlockState(pos, world.getBlockState(pos).withProperty(ASSEMBLING, true), 3);
            refresh();
            Point p = point();
            p.assembling = true;
            Railways r = Railways.of(world);
            r.markDirty();
            for (Train t : Train.all(r)) if (t.navigation.to == p) { Navigation.Path way = t.runtime.start(); t.navigation.start(way != null ? way : t.navigation.find(Collections.singletonList(p), 1e18)); }
            sync();
            return true;
        }
        void leave() {
            if (!assembling()) return;
            length = 0;
            areaGone();
            fail(null, -1);
            world.setBlockState(pos, world.getBlockState(pos).withProperty(ASSEMBLING, false), 3);
            if (point() != null) { point().assembling = false; Railways.of(world).markDirty(); }
            sync();
        }
        boolean takeApart(@Nullable EntityPlayer e) {
            Train t = point() == null ? null : point().present();
            if (t == null || !t.disassemble(along(), target.railPos().up())) return false;
            drop(e, t);
            return true;
        }
        void drop(@Nullable EntityPlayer e, Train t) {
            ItemStack s = t.runtime.give();
            if (s.isEmpty()) return;
            if (e != null) ItemHandlerHelper.giveItemToPlayer(e, s); else InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), s);
        }
        private void fail(@Nullable AssemblyException x, int car) { problem = x == null ? null : x.pack(); problemAt = car; sync(); }

        void assemble(@Nullable UUID owner) {
            refresh();
            if (at.isEmpty()) { fail(TrainError.of("no_bogeys"), -1); return; }
            if (at.get(0) != 0) { fail(TrainError.of("frontmost_bogey_at_station"), -1); return; }
            EnumFacing f = along();
            BlockPos rail = target.railPos();
            RailGraph graph = null;
            List<Carriage.Bogey> sets = new ArrayList<>();
            for (int i = 0; i < at.size(); i++) {
                if (i > 0 && at.get(i) - at.get(i - 1) < 3) { fail(TrainError.of("bogeys_too_close", i, i + 1), -1); return; }
                BlockPos p = rail.offset(f, at.get(i) + 1);
                RailTarget.Place l = RailTarget.place(world, p, target.front, null, 0);
                RailGraph.Edge e = l == null ? null : l.graph.edge(l.edge);
                if (e == null || graph != null && l.graph != graph) { CreateMod.LOG.warn("Cannot assemble a train at {}: no rails below bogey {}", pos, i); return; }
                graph = l.graph;
                RailPoint[] w = new RailPoint[2];
                for (int k = 0; k < 2; k++) { w[k] = new RailPoint(e.from, e.to, e, l.at); w[k].travel(graph, k == 0 ? 1 : -1, w[k].steer(0), null, null, null); }
                sets.add(new Carriage.Bogey(((BlockBogey) world.getBlockState(p.up()).getBlock()).large, w[0], w[1]));
            }
            List<Carriage> cars = new ArrayList<>();
            List<Integer> gaps = new ArrayList<>();
            boolean front = false, back = false;
            for (int i = 0; i < at.size(); i++) {
                if (i > 0) gaps.add(at.get(i) - at.get(i - 1));
                EntityCarriage.Body c = new EntityCarriage.Body(f);
                BlockPos p = rail.up().offset(f, at.get(i) + 1);
                try { if (!c.gather(world, p)) { fail(TrainError.of("nothing_attached", i + 1), -1); return; } }
                catch (AssemblyException x) { fail(x, cars.size() + 1); return; }
                front |= c.fore;
                back |= c.aft;
                c.bellsFrom = at.get(i) + 1;
                Carriage.Bogey a = sets.get(i), b = null;
                int space = 0;
                if (c.second != null) {
                    if (i == at.size() - 1 || !c.second.equals(rail.up().offset(f, at.get(i + 1) + 1))) { fail(TrainError.of("not_connected_in_order"), cars.size() + 1); return; }
                    space = at.get(i + 1) - at.get(i);
                    b = sets.get(++i);
                }
                cars.add(new Carriage(c, a, b, space));
            }
            if (!front) { fail(TrainError.of("no_controls"), -1); return; }
            for (Carriage c : cars) { c.body.removeFrom(world, BlockPos.ORIGIN); c.body.round(); }
            Railways r = Railways.of(world);
            Train t = new Train(r, UUID.randomUUID(), owner, graph, cars, gaps, back);
            t.name = lastName; t.color = lastColor; t.icon = lastIcon;
            lastName = ""; lastColor = 0;
            for (Carriage c : cars) { c.anchors(); c.manage(); EntityCarriage e = c.entity(); if (e != null) e.seatFirstRiders(); }
            Point s = point();
            if (s != null) { t.station = s.id; s.reserve(t); }
            t.regroup();
            r.add(t);
            com.electrifiedded.create.AllAwards.give(this, "train");
            if (cars.size() >= 6) com.electrifiedded.create.AllAwards.give(this, "long_train");
            for (Carriage c : cars) com.electrifiedded.create.AllAwards.moved(this, c.body);
            world.playSound(null, pos, AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, 1, 1);
            fail(null, -1);
        }

        // ---- from screens ----

        @Override
        public void tileMessage(EntityPlayer e, NBTTagCompound t) {
            Point p = point();
            if (t.hasKey("Doors")) { doors = SlidingDoors.Side.of(t.getString("Doors")); sync(); }
            if (p == null) return;
            String n = t.getString("Name");
            if (!n.trim().isEmpty() && n.length() <= 50) { p.name = n; Railways.of(world).markDirty(); }
            Train on = p.present();
            if (on != null && t.hasKey("TrainName") && t.getString("TrainName").length() <= 50) { on.name = t.getString("TrainName"); if (t.hasKey("Icon")) on.icon = t.getString("Icon"); Railways.of(world).markDirty(); }
            if (on != null && t.hasKey("Color")) on.color = t.getInteger("Color") & 15;
            if (t.getBoolean("DropSchedule") && on != null) drop(e, on);
            if (t.hasKey("Assembly")) { if (t.getBoolean("Assembly")) enter(e); else leave(); }
            if (t.getBoolean("Assemble") && assembling()) { assemble(e.getUniqueID()); if (problem == null) leave(); }
        }

        // ---- postboxes ----

        @Override
        public void addPort(PackagePort.Mail m) {
            Point p = point();
            if (p == null || world.isRemote) return;
            Port q = p.ports.get(m.getPos());
            if (q == null) p.ports.put(m.getPos(), q = new Port());
            else if (q.primed) { q.primed = false; for (int i = 0; i < 18; i++) m.items.setStackInSlot(i, q.kept.getStackInSlot(i)); }
            q.address = m.filter();
            // as it is when nobody is there
            for (int i = 0; i < 18; i++) q.kept.setStackInSlot(i, m.items.getStackInSlot(i).copy());
        }
        @Override public void removePort(PackagePort.Mail m) { Point p = point(); if (p != null) p.ports.remove(m.getPos()); }

        // ---- data ----

        private final IItemHandler slot = new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int i) { return schedule; }
            @Override public int getSlotLimit(int i) { return 1; }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { if (s.getItem() != AllTrains.SCHEDULE || !schedule.isEmpty()) return s; if (!sim) { schedule = ItemHandlerHelper.copyStackWithSize(s, 1); sync(); auto(); } return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - 1); }
            @Override public ItemStack extractItem(int i, int n, boolean sim) { ItemStack s = schedule; if (n <= 0) return ItemStack.EMPTY; if (!sim && !s.isEmpty()) { schedule = ItemStack.EMPTY; sync(); } return s.copy(); }
        };
        @Override public boolean hasCapability(net.minecraftforge.common.capabilities.Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
        @Override public <T> T getCapability(net.minecraftforge.common.capabilities.Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(slot) : super.getCapability(c, f); }
        @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return a.getBlock() != b.getBlock(); }
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).union(new AxisAlignedBB(target.railPos())).grow(isAssembling() ? 128 : 2); }
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            target.write(t);
            if (!schedule.isEmpty()) t.setTag("Held", schedule.writeToNBT(new NBTTagCompound()));
            t.setString("DoorControl", doors.name());
            t.setString("PrevTrainName", lastName); t.setInteger("PrevTrainColor", lastColor); t.setString("PrevTrainIcon", lastIcon);
            if (problem != null) t.setString("Problem", problem);
            t.setInteger("FailedCarriageIndex", problemAt);
            return super.writeToNBT(t);
        }
        @Override
        public NBTTagCompound getUpdateTag() {
            NBTTagCompound t = super.getUpdateTag();
            t.setBoolean("Known", known); t.setString("StationName", name);
            t.setBoolean("Present", present); t.setBoolean("CanDisassemble", canDisassemble); t.setBoolean("Backwards", trainBack); t.setBoolean("HasSchedule", hasSchedule); t.setBoolean("AutoSchedule", autoSchedule);
            if (imminent != null) t.setUniqueId("Imminent", imminent);
            t.setTag("Train", trainInfo);
            return t;
        }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            target.read(t);
            schedule = t.hasKey("Held") ? new ItemStack(t.getCompoundTag("Held")) : ItemStack.EMPTY;
            doors = SlidingDoors.Side.of(t.getString("DoorControl"));
            lastName = t.getString("PrevTrainName"); lastColor = t.getInteger("PrevTrainColor"); if (t.hasKey("PrevTrainIcon")) lastIcon = t.getString("PrevTrainIcon");
            problem = t.hasKey("Problem") ? t.getString("Problem") : null;
            problemAt = t.getInteger("FailedCarriageIndex");
            if (!t.hasKey("StationName")) return;
            known = t.getBoolean("Known"); name = t.getString("StationName");
            present = t.getBoolean("Present"); canDisassemble = t.getBoolean("CanDisassemble"); trainBack = t.getBoolean("Backwards"); hasSchedule = t.getBoolean("HasSchedule"); autoSchedule = t.getBoolean("AutoSchedule");
            imminent = t.hasUniqueId("Imminent") ? t.getUniqueId("Imminent") : null;
            trainInfo = t.getCompoundTag("Train");
        }
    }
}
