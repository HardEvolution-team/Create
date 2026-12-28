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
import com.electrifiedded.archaiclib.modern.filter.ItemFilter;

/** Carriages on rails. It lives in the save data of the rails and goes on where nothing is loaded; its entities come and go. */
public final class Train implements Rider {
    public final Railways rails;
    public final UUID id;
    @Nullable public UUID owner;
    @Nullable RailGraph graph;
    public String name = "", icon = "traditional";
    public int color;
    public double speed, target, throttle = 1;
    @Nullable Double beforeStall;
    @Nullable Carriage waiting;
    public final Navigation navigation = new Navigation(this);
    public final Runtime runtime = new Runtime(this);
    public final TrainStatus status = new TrainStatus(this);
    public final List<Carriage> carriages;
    public final List<Integer> gaps;
    private final double[] strain;
    public final boolean doubleEnded;
    int steer;
    boolean manual, backwards, regroup, invalid;
    public boolean derailed;
    @Nullable UUID station;
    /** signal blocks it is in, and through which signal it came */
    final Map<UUID, UUID> taken = new HashMap<>();
    final Set<UUID> reserved = new HashSet<>(), watched = new HashSet<>();
    private final Map<UUID, Object[]> seen = new HashMap<>();
    private List<RailPoint.Lost> lost = new ArrayList<>();
    private int lostWait, mail;
    public int fuel;

    Train(Railways r, UUID id, @Nullable UUID owner, @Nullable RailGraph g, List<Carriage> c, List<Integer> gaps, boolean doubleEnded) {
        rails = r; this.id = id; this.owner = owner; graph = g; carriages = c; this.gaps = gaps; this.doubleEnded = doubleEnded;
        strain = new double[gaps.size()];
        for (Carriage k : c) k.train = this;
    }
    public ITextComponent title() { return name.isEmpty() ? new TextComponentTranslation("create.train.unnamed") : new TextComponentString(name); }
    Carriage first() { return carriages.get(0); }
    Carriage last() { return carriages.get(carriages.size() - 1); }
    /** the foremost wheel, or the last */
    RailPoint end(boolean front) { return front ? first().lead() : last().trail(); }
    public Iterable<RailPoint> points() { List<RailPoint> l = new ArrayList<>(); for (Carriage c : carriages) for (Carriage.Bogey b : c.bogeys()) { l.add(b.lead); l.add(b.trail); } return l; }
    @Nullable public static Train of(World w, UUID id) { Railways r = Railways.of(w); Rider t = r == null ? null : r.riders.get(id); return t instanceof Train ? (Train) t : null; }
    static List<Train> all(Railways r) { List<Train> l = new ArrayList<>(); for (Rider x : r.riders.values()) if (x instanceof Train) l.add((Train) x); return l; }

    // ---- rails ----

    @Override public UUID riderId() { return id; }
    @Nullable @Override public RailGraph graph() { return graph; }
    @Override public void graph(RailGraph g) { graph = g; }
    @Override public boolean isOn(RailGraph.Node n) { for (RailPoint p : points()) if (p.a == n || p.b == n) return true; return false; }
    @Override public void changed(RailGraph.Edge e) { for (RailPoint p : points()) if (p.edge != null && (p.a == e.from && p.b == e.to || p.a == e.to && p.b == e.from)) regroup = true; }
    @Override public void lose() { lost.clear(); navigation.cancel(); for (RailPoint p : points()) lost.add(new RailPoint.Lost(p)); graph = null; }
    @Override public boolean waits() { return navigation.waitSignal != null; }
    @Override public boolean gone() { return invalid; }
    private void find() {
        if (lostWait > 0) { lostWait--; return; }
        for (RailGraph g : rails.graphs.values()) {
            List<RailPoint> l = new ArrayList<>();
            for (RailPoint.Lost o : lost) { RailPoint p = o.find(g); if (p == null) break; l.add(p); }
            if (l.size() != lost.size()) continue;
            graph = g;
            Iterator<RailPoint> i = l.iterator();
            for (RailPoint p : points()) if (i.hasNext()) p.set(i.next());
            lost.clear();
            if (derailed) status.back();
            derailed = false;
            if (runtime.schedule != null && runtime.state == Runtime.State.IN_TRANSIT) runtime.state = Runtime.State.PRE_TRANSIT;
            Station.Point s = station();
            if (s != null) s.reserve(this);
            regroup = true;
            lostWait = 0;
            return;
        }
        lostWait = 40;
        status.trouble("track_missing");
        derailed = true;
    }

    // ---- once per tick ----

    @Override
    public void before() {
        status.tick();
        if (graph == null && !lost.isEmpty()) find();
        if (graph != null && regroup) { regroup = false; regroup(); }
        group(taken.keySet());
        if (graph == null) return;
        group(reserved);
        for (UUID u : new ArrayList<>(watched)) watch(u);
    }
    private void group(Collection<UUID> l) { for (Iterator<UUID> i = l.iterator(); i.hasNext(); ) { SignalGroup g = rails.groups.get(i.next()); if (g == null) i.remove(); else g.riders.add(this); } }
    private void watch(UUID u) {
        TrackObserver.Point o = graph.point(TrackObserver.Point.class, u);
        if (o == null) return;
        if (o.filter.isEmpty()) { o.keep(this); return; }
        long now = 0;
        for (Carriage c : carriages) now = now * 31 + c.cargo();
        Object[] k = seen.get(u);
        if (k == null || (Long) k[0] != now) {
            boolean yes = false;
            for (Carriage c : carriages) yes |= c.holds(ItemFilter.compile(o.filter), o.filter);
            seen.put(u, k = new Object[]{now, yes});
        }
        if ((Boolean) k[1]) o.keep(this);
    }

    @Override
    public void drive() {
        if (graph == null) { for (Carriage c : carriages) { c.manage(); c.conductors(); } return; }
        Station.Point at = station();
        if (at != null && ++mail > 20) { at.mail(); mail = 0; }
        for (Carriage c : carriages) c.conductors();
        runtime.tick();
        navigation.tick();
        if (!manual && navigation.to == null && speed != 0) speed = speed > 0 ? Math.max(speed - acceleration(), 0) : Math.min(speed + acceleration(), 0);
        manual = false;
        if (derailed) { speed /= 3; if (Math.abs(speed) < 1e-5) speed = 0; }
        double way = waiting == null ? speed : 0, most = 0;
        boolean stalled = false;
        for (int i = 0; i < carriages.size(); i++) {
            Carriage c = carriages.get(i);
            if (i > 0) { double d = c.distance(carriages.get(i - 1)); strain[i - 1] = d < 0 ? 0 : gaps.get(i - 1) - d; most = Math.max(most, Math.abs(strain[i - 1])); }
            if (c.stalled) { if (beforeStall == null) beforeStall = speed; way = 0; speed = 0; stalled = true; }
        }
        if (!stalled && beforeStall != null) { speed = MathHelper.clamp(beforeStall, -1, 1); beforeStall = null; }
        // positive: apart; negative: closer
        boolean near = navigation.distance < 5, back = speed < 0, blocked = false;
        double lead = near ? .75 : .5, trail = near ? 0 : .125;
        for (int k = 0, n = carriages.size(); k < n; k++) {
            int i = back ? n - 1 - k : k;
            double a = i == 0 ? 0 : strain[i - 1] * -(back ? trail : lead), b = i == strain.length ? 0 : strain[i] * (back ? lead : trail);
            Carriage c = carriages.get(i);
            double went = c.travel(way + (derailed ? 0 : a + b), i == 0 ? null : carriages.get(i - 1).trail(), i == n - 1 ? null : carriages.get(i + 1).lead(), i == 0, i == n - 1);
            blocked |= c.blocked;
            if (c.b != null) most = Math.max(most, c.spacing - c.gap());
            for (Carriage.Bogey g : c.bogeys()) most = Math.max(most, g.strain());
            if (k == 0) { way = went; collide(c); }
            if (graph == null) return;
        }
        if (blocked) { speed = 0; navigation.cancel(); runtime.tick(); status.trouble("end_of_track"); }
        else if (most > 4) { speed = 0; navigation.cancel(); runtime.tick(); derailed = true; status.trouble("coupling_stress"); }
        else if (speed != 0) status.track = false;
        look(way);
    }

    /** what the foremost wheel meets */
    boolean meetsFront(EdgePoint p, RailGraph.Node to) {
        if (p instanceof Station.Point) {
            Station.Point s = (Station.Point) p;
            if (!s.stops(to) || navigation.to != s) return false;
            speed = 0;
            navigation.distance = 0;
            navigation.path.clear();
            arrive(s);
            navigation.to = null;
            return true;
        }
        if (p instanceof TrackObserver.Point) { watched.add(p.id); return false; }
        if (!(p instanceof SignalPoint)) return false;
        SignalPoint s = (SignalPoint) p;
        if (s.id.equals(navigation.waitSignal)) { speed = 0; navigation.toSignal = 0; return true; }
        UUID u = s.groupOf(to);
        SignalGroup g = rails.groups.get(u);
        if (g == null) return false;
        g.reserved = s;
        reserved.remove(u);
        taken.put(u, s.id);
        return false;
    }
    boolean meetsBack(EdgePoint p, RailGraph.Node from) {
        if (p instanceof TrackObserver.Point) { watched.remove(p.id); seen.remove(p.id); }
        if (p instanceof SignalPoint) taken.remove(((SignalPoint) p).groupOf(from));
        return false;
    }
    /** which blocks it stands in, found anew */
    void regroup() {
        RailPoint t = last().trail();
        if (t.edge == null || graph == null) return;
        taken.clear(); reserved.clear(); watched.clear(); seen.clear();
        RailPoint s = new RailPoint(t.a, t.b, t.edge, t.position);
        UUID[] was = {null};
        SignalPoint n = t.edge.next(SignalPoint.class, t.position), prev = null;
        UUID g;
        if (n != null) g = n.groupOf(t.a);
        else { for (EdgePoint p : t.edge.points) if (p instanceof SignalPoint) prev = (SignalPoint) p; g = prev != null ? prev.groupOf(t.b) : t.edge.group(graph); }
        if (rails.groups.containsKey(g)) { taken.put(g, null); was[0] = g; }
        backwards((o, d) -> s.travel(graph, d, RailPoint.follow(o), (x, p, a, b) -> {
            if (p instanceof TrackObserver.Point) watched.add(p.id);
            if (p instanceof SignalPoint) for (RailGraph.Node m : new RailGraph.Node[]{a, b}) { UUID u = ((SignalPoint) p).groupOf(m); if (!rails.groups.containsKey(u) || u.equals(was[0])) continue; taken.put(u, null); was[0] = u; }
            return false;
        }, null, null));
    }
    /** all wheels from the last to the first, with the way from the one before */
    void backwards(java.util.function.BiConsumer<RailPoint, Double> f) {
        for (int i = carriages.size() - 1; i >= 0; i--) {
            Carriage c = carriages.get(i);
            Carriage.Bogey t = c.back();
            f.accept(t.trail, i == carriages.size() - 1 ? 0. : gaps.get(i) - 2.);
            f.accept(t.lead, 2.);
            if (c.b == null) continue;
            f.accept(c.a.trail, c.spacing - 2.);
            f.accept(c.a.lead, 2.);
        }
    }

    private void look(double way) {
        Navigation n = navigation;
        if (n.to == null) return;
        UUID signal = n.waitSignal;
        boolean all = n.distance > 100 && n.distance % 100 > 20, sig = signal != null && n.toSignal % 50 > 5, part = n.distance < 100 && n.distance % 50 > 5;
        double by = n.behind ? -way : way;
        n.distance -= by;
        if (signal != null) { n.toSignal -= by; sig &= n.toSignal % 50 < 5; }
        all &= n.distance % 100 <= 20;
        part &= n.distance % 50 <= 5;
        if (signal != null && n.waited % 100 == 50) { SignalPoint s = graph.point(SignalPoint.class, signal); all |= s != null && s.cross[n.waitSide]; }
        if (sig) n.waitSignal = null;
        if (!all && !part || !reserved.isEmpty() || runtime.paused || !all) return;
        Navigation.Path p = runtime.start();
        if (p != null) n.start(p);
    }

    private void collide(Carriage c) {
        if (derailed || c.lead().edge == null || c.trail().edge == null || c.lead().a.spot.dim != c.trail().a.spot.dim) return;
        int dim = c.lead().a.spot.dim;
        Object[] hit = hits((speed < 0 ? c.trail() : c.lead()).at(graph), (speed < 0 ? c.lead() : c.trail()).at(graph), dim);
        if (hit == null) return;
        Train o = (Train) hit[0];
        Vec3d v = (Vec3d) hit[1];
        double fast = Math.abs(speed) + Math.abs(o.speed);
        World w = DimensionManager.getWorld(dim);
        if (fast > .2 && w != null) w.createExplosion(null, v.x, v.y, v.z, (float) Math.min(3 * fast, 5), false);
        crash();
        o.crash();
    }
    /** {train, place} of another one in the way */
    @Nullable
    Object[] hits(Vec3d a, Vec3d b, int dim) {
        Vec3d d = b.subtract(a), u = d.normalize();
        double far = (double) CreateConfig.assemblyLength * CreateConfig.assemblyLength;
        Trains: for (Train t : all(rails)) {
            if (t == this || t.graph != null && t.graph != graph) continue;
            Vec3d before = null;
            for (Carriage c : t.carriages) for (int k = 0; k < 2; k++) {
                if (k == 0 && before == null) continue;
                RailPoint x = c.lead(), y = c.trail();
                if (x.edge == null || y.edge == null || x.a.spot.dim != y.a.spot.dim || x.a.spot.dim != dim || t.graph == null) continue;
                Vec3d p = x.at(t.graph), q = y.at(t.graph);
                if (Math.min(p.squareDistanceTo(a), q.squareDistanceTo(a)) > far) continue Trains;
                if (k == 0) { q = p; p = before; } else before = q;
                if (b.y < q.y - 3 && a.y < p.y - 3 || q.y < b.y - 3 && p.y < a.y - 3) continue;
                Vec3d e = q.subtract(p), v = e.normalize();
                double[] m = RailMath.meet(a, p, u, v, EnumFacing.Axis.Y);
                if (m == null) {
                    // on one line: does the other one reach over the start of this?
                    double s = a.subtract(p).dotProduct(v), o = p.subtract(a).dotProduct(u);
                    if (p.add(v.scale(s)).squareDistanceTo(a) > .125 * .125) continue;
                    m = s >= 0 && s <= e.length() ? new double[]{0, s} : new double[]{o, 0};
                }
                if (m[0] > d.length() || m[1] > e.length() || m[0] < 0 || m[1] < 0) continue;
                return new Object[]{t, a.add(u.scale(m[0]))};
            }
        }
        return null;
    }
    void crash() {
        navigation.cancel();
        if (derailed) return;
        speed = -MathHelper.clamp(speed, -.5, .5);
        derailed = true;
        graph = null;
        status.crash();
        for (Carriage c : carriages) for (EntityCarriage e : c.entities()) for (net.minecraft.entity.Entity r : e.getPassengers()) if (r instanceof net.minecraft.entity.player.EntityPlayer) {
            boolean drives = TrainControls.drives((net.minecraft.entity.player.EntityPlayer) r);
            if (!drives) com.electrifiedded.create.AllAwards.give((net.minecraft.entity.player.EntityPlayer) r, "train_crash");
            else if (speed > 0) com.electrifiedded.create.AllAwards.give((net.minecraft.entity.player.EntityPlayer) r, "train_crash_backwards");
        }
    }

    // ---- driving ----

    public double maxSpeed() { return (fuel > 0 ? CreateConfig.poweredSpeed : CreateConfig.trainSpeed) / 20; }
    double turnSpeed() { return (fuel > 0 ? CreateConfig.poweredTurnSpeed : CreateConfig.trainTurnSpeed) / 20; }
    double acceleration() { return (fuel > 0 ? CreateConfig.poweredAcceleration : CreateConfig.trainAcceleration) / 400; }
    void approach(double by) {
        if (RailMath.same(target, speed)) return;
        if (manual) leave();
        double a = acceleration() * by;
        speed = speed < target ? Math.min(speed + a, target) : Math.max(speed - a, target);
    }
    void burn() {
        if (fuel > 0) { fuel--; return; }
        for (int k = 0, n = carriages.size(); k < n; k++) {
            IItemHandler h = carriages.get(speed < 0 ? n - 1 - k : k).body.storage.items();
            for (int i = 0; i < h.getSlots(); i++) {
                int t = TileEntityFurnaceFuel.of(h.extractItem(i, 1, true));
                if (t <= 0) continue;
                ItemStack s = h.extractItem(i, 1, false);
                fuel += t;
                ItemStack left = s.getItem().getContainerItem(s);
                if (!left.isEmpty()) ItemHandlerHelper.insertItemStacked(h, left, false);
                return;
            }
        }
    }
    private static final class TileEntityFurnaceFuel { static int of(ItemStack s) { return s.isEmpty() ? 0 : net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(s); } }
    void unstall() { beforeStall = null; for (Carriage c : carriages) { c.stalled = false; c.body.stalled = false; for (MovingContext m : c.body.parts.values()) m.stall = false; } }
    boolean driver(boolean front) { for (Carriage c : carriages) if (front ? c.front : c.rear) return true; return false; }
    int players() { int n = 0; for (Carriage c : carriages) for (EntityCarriage e : c.entities()) for (Entity p : e.getPassengers()) if (p instanceof EntityPlayer) n++; return n; }
    int penalty() {
        if (manual) return 200;
        if (runtime.schedule == null || runtime.paused) return 700;
        if (navigation.waitSignal != null && navigation.waited > 0) return 50 + Math.min(navigation.waited / 20, 1000);
        return navigation.to != null && navigation.distance < 50 || navigation.toSignal < 20 ? 50 : 25;
    }

    // ---- stations ----

    @Nullable public Station.Point station() { return station == null || graph == null ? null : graph.point(Station.Point.class, station); }
    void leave() { Station.Point s = station(); if (s != null) s.forget(this); station = null; }
    void arrive(Station.Point s) { station = s.id; reserved.clear(); runtime.arrived(); s.mail(); mail = 0; }
    boolean canDisassemble() {
        for (Carriage c : carriages) {
            EntityCarriage e = c.entity();
            if (c.parts.size() > 1 || e == null || Math.abs(e.pitch) > 1e-3 || Math.abs(MathHelper.wrapDegrees(e.yaw * 4) / 4) > 1e-2) return false;
        }
        return true;
    }
    boolean disassemble(EnumFacing to, BlockPos at) {
        if (!canDisassemble()) return false;
        int off = 1, n = carriages.size();
        boolean back = backwards;
        Station.Point s = station();
        for (int i = 0; i < n; i++) {
            Carriage c = carriages.get(back ? n - 1 - i : i);
            EntityCarriage e = c.entity();
            e.put(new Vec3d(at.offset(to, back ? off + c.spacing : off)));
            c.body.fixed = null;
            c.restore(e);
            e.disassemble();
            off += c.spacing;
            if (i < gaps.size()) off += gaps.get(back ? gaps.size() - 1 - i : i);
        }
        if (s != null) {
            s.forget(this);
            TileEntity t = s.tile();
            if (t instanceof Station.Tile) { ((Station.Tile) t).lastName = name; ((Station.Tile) t).lastColor = color; ((Station.Tile) t).lastIcon = icon; }
        }
        invalid = true;
        rails.remove(id);
        return true;
    }

    /** put on rails anew by hand */
    boolean relocate(World w, BlockPos p, boolean front, @Nullable BlockPos curve, int segment, boolean only) {
        RailTarget.Place l = RailTarget.place(w, p, front, curve, segment);
        RailGraph g = l == null ? null : l.graph;
        RailGraph.Edge e = g == null ? null : g.edge(l.edge);
        if (e == null) return false;
        RailPoint probe = new RailPoint(e.from, e.to, e, l.at);
        List<RailPoint> found = new ArrayList<>();
        boolean[] no = {false};
        backwards((o, d) -> {
            if (no[0]) return;
            probe.travel(g, d, probe.steer(0), null, null, (a, b) -> no[0] = true);
            no[0] |= probe.blocked;
            RailPoint c = new RailPoint();
            c.set(probe);
            found.add(c);
        });
        if (no[0]) return false;
        RailGraph was = graph;
        graph = g;
        boolean hit = false;
        for (int i = 1; i < found.size(); i++) hit |= hits(found.get(i - 1).at(g), found.get(i).at(g), w.provider.getDimension()) != null;
        graph = was;
        if (hit) return false;
        if (only) return true;
        leave();
        derailed = false;
        navigation.waitSignal = null;
        taken.clear();
        graph = g;
        speed = 0;
        lost.clear();
        unstall();
        if (navigation.to != null) navigation.cancel();
        int[] i = {0};
        backwards((o, d) -> o.set(found.get(i[0]++)));
        for (Carriage c : carriages) c.anchors();
        status.back();
        regroup();
        rails.markDirty();
        return true;
    }

    // ---- data ----

    @Override
    public NBTTagCompound writeRider() {
        NBTTagCompound t = new NBTTagCompound();
        t.setUniqueId("Id", id);
        if (owner != null) t.setUniqueId("Owner", owner);
        if (graph != null) t.setUniqueId("Graph", graph.id);
        NBTTagList l = new NBTTagList();
        for (Carriage c : carriages) l.appendTag(c.write());
        t.setTag("Carriages", l);
        int[] g = new int[gaps.size()];
        for (int i = 0; i < g.length; i++) g[i] = gaps.get(i);
        t.setIntArray("CarriageSpacing", g);
        t.setBoolean("DoubleEnded", doubleEnded);
        t.setDouble("Speed", speed);
        t.setDouble("Throttle", throttle);
        if (beforeStall != null) t.setDouble("SpeedBeforeStall", beforeStall);
        t.setInteger("Fuel", fuel);
        t.setDouble("TargetSpeed", target);
        t.setString("IconType", icon);
        t.setInteger("MapColorIndex", color);
        t.setString("Name", name);
        if (station != null) t.setUniqueId("Station", station);
        t.setBoolean("Backwards", backwards);
        t.setBoolean("Derailed", derailed);
        l = new NBTTagList();
        for (RailPoint.Lost o : lost) l.appendTag(o.write());
        t.setTag("MigratingPoints", l);
        t.setTag("Runtime", runtime.write());
        t.setTag("Navigation", navigation.write());
        return t;
    }
    static Train read(Railways r, NBTTagCompound t) {
        RailGraph g = t.hasUniqueId("Graph") ? r.graph(t.getUniqueId("Graph")) : null;
        List<Carriage> l = new ArrayList<>();
        for (NBTBase b : t.getTagList("Carriages", 10)) l.add(Carriage.read((NBTTagCompound) b, g));
        List<Integer> gaps = new ArrayList<>();
        for (int i : t.getIntArray("CarriageSpacing")) gaps.add(i);
        Train n = new Train(r, t.getUniqueId("Id"), t.hasUniqueId("Owner") ? t.getUniqueId("Owner") : null, g, l, gaps, t.getBoolean("DoubleEnded"));
        n.speed = t.getDouble("Speed");
        n.throttle = t.getDouble("Throttle");
        if (t.hasKey("SpeedBeforeStall")) n.beforeStall = t.getDouble("SpeedBeforeStall");
        n.fuel = t.getInteger("Fuel");
        n.target = t.getDouble("TargetSpeed");
        n.icon = t.getString("IconType");
        n.color = t.getInteger("MapColorIndex");
        n.name = t.getString("Name");
        n.station = t.hasUniqueId("Station") ? t.getUniqueId("Station") : null;
        n.backwards = t.getBoolean("Backwards");
        n.derailed = t.getBoolean("Derailed");
        for (NBTBase b : t.getTagList("MigratingPoints", 10)) n.lost.add(new RailPoint.Lost((NBTTagCompound) b));
        n.runtime.read(t.getCompoundTag("Runtime"));
        n.navigation.read(t.getCompoundTag("Navigation"));
        // the blocks are found anew, they need not be kept
        n.regroup = true;
        if (n.station() != null) n.station().reserve(n);
        return n;
    }
}
