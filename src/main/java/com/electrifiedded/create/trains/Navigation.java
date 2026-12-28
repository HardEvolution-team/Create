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

/** Finds the way to a station and drives there. */
public final class Navigation {
    public static final class Path {
        final double distance, cost;
        final List<RailGraph.Node[]> turns;
        final Station.Point to;
        Path(double d, double c, List<RailGraph.Node[]> l, Station.Point s) { distance = d; cost = c; turns = l; to = s; }
    }
    private final Train train;
    @Nullable public Station.Point to;
    public double distance, startedAt;
    boolean behind, announce;
    List<RailGraph.Node[]> path = new ArrayList<>();
    @Nullable UUID waitSignal;
    int waitSide, waited;
    double toSignal;
    /** groups behind a chain signal -> the signal and its side */
    private final Map<UUID, Object[]> chain = new LinkedHashMap<>();
    Navigation(Train t) { train = t; }

    private boolean drivers() {
        if (train.runtime.paused) return true;
        boolean f = train.driver(true), b = train.driver(false);
        if (behind ? !b : !f) { train.status.noDriver(behind ? f : b); return false; }
        train.status.driver();
        return true;
    }

    void tick() {
        if (to == null) return;
        if (!drivers()) { cancel(); return; }
        to.reserve(train);
        double acc = train.acceleration(), brake = train.speed * train.speed / (2 * acc), look = train.station() != null ? 4.5 : 0;
        int way = behind ? -1 : 1;
        double[] bend = {-1};
        if (train.graph != null) {
            if (waitSignal != null && free()) {
                SignalPoint s = train.graph.point(SignalPoint.class, waitSignal);
                if (s != null && s.cross[waitSide]) chain.clear();
                waitSignal = null;
            }
            RailPoint f = train.end(!behind);
            if (waitSignal == null) { toSignal = 1e18; waited = 0; }
            if (toSignal > 1 / 16. && f.edge != null) {
                RailPoint scout = new RailPoint(f.a, f.b, f.edge, f.position);
                double calm = brake + 3 - brake % 3, scan = MathHelper.clamp(calm, look, Math.max(look, distance));
                Object[] first = {null, 0, -1.};
                chain.clear();
                scout.travel(train.graph, (distance + 50) * way, choice(new ArrayList<>(path), scout), (d, p, a, b) -> {
                    boolean on = first[0] != null;
                    if (!on && d > scan || p == to && to.stops(b)) return true;
                    if (!(p instanceof SignalPoint)) return false;
                    SignalPoint s = (SignalPoint) p;
                    UUID u = s.groupOf(b);
                    SignalGroup g = train.rails.groups.get(u);
                    if (g == null) return false;
                    int side = s.side(b);
                    boolean cross = s.cross[side], full = !train.manual && (s.forced(b) || g.taken(train));
                    if (!on) {
                        if (cross) { first[0] = s.id; first[1] = side; first[2] = d; chain.put(u, new Object[]{s, side}); }
                        if (full) { waitSignal = s.id; waitSide = side; toSignal = d; if (!cross) return true; }
                        if (!full && !cross && d < toSignal + .25 && d < calm) g.reserved = s;
                        return false;
                    }
                    chain.put(u, new Object[]{s, side});
                    if (full) { waitSignal = (UUID) first[0]; waitSide = (Integer) first[1]; toSignal = (Double) first[2]; if (!cross) return true; }
                    if (cross) return false;
                    if (d >= toSignal + .25) return true;
                    first[0] = null;
                    reserve();
                    return false;
                }, (d, e) -> {
                    Curve c = e.curve;
                    double high = Math.abs(c.starts[0].y - c.starts[1].y);
                    if (high > 1 / 16. && RailMath.flat(c.axes[0]).distanceTo(RailMath.flat(c.axes[1]).scale(-1)) < 1 / 64. && high / c.length() < .225) return;
                    if (bend[0] == -1 || d < bend[0]) bend[0] = d;
                }, null);
                if (first[0] != null && waitSignal == null) reserve();
            } else waited++;
        }
        double left = (waitSignal != null ? toSignal : distance) + .25;
        if (left > 1 / 32. && train.station() != null) {
            if (waitSignal != null && toSignal < look) { waited++; return; }
            train.leave();
        }
        train.backwards = behind;
        if (left < -10) { cancel(); return; }
        if (left - Math.abs(train.speed) < 1 / 32.) { train.speed = Math.max(left, 1 / 32.) * way; return; }
        train.burn();
        double top = train.maxSpeed();
        if (left < 10) {
            double most = top * left / 10;
            if (train.speed * way > most) { train.speed += (most - Math.abs(train.speed)) * .5 * way; return; }
        }
        top *= train.throttle;
        double turn = Math.min(top, train.turnSpeed()), want = left > brake ? top * way : 0;
        if (bend[0] != -1) { double q = (bend[0] > brake - turn * turn / (2 * acc) ? top : turn) * way; if (Math.abs(q) < Math.abs(want)) want = q; }
        train.target = want;
        train.approach(1);
    }
    private void reserve() {
        train.reserved.addAll(chain.keySet());
        chain.forEach((u, s) -> { SignalGroup g = train.rails.groups.get(u); if (g != null) g.reserved = (SignalPoint) s[0]; });
        chain.clear();
    }
    /** may it go on past the signal it waits at? */
    private boolean free() {
        if (train.manual || distance < .5) return true;
        SignalPoint s = train.graph.point(SignalPoint.class, waitSignal);
        if (s == null) return true;
        if (s.cross[waitSide]) {
            for (Map.Entry<UUID, Object[]> e : chain.entrySet()) {
                SignalGroup g = train.rails.groups.get(e.getKey());
                if (g == null) return true;
                if (((SignalPoint) e.getValue()[0]).forced((Integer) e.getValue()[1])) { train.reserved.clear(); return false; }
                if (g.taken(train)) return false;
            }
            return true;
        }
        SignalGroup g = s.group(waitSide) == null ? null : train.rails.groups.get(s.group(waitSide));
        return g == null || !g.taken(train) && !s.forced(waitSide);
    }

    RailPoint.Choice control(RailPoint p) { return to == null ? p.steer(train.steer) : choice(path, p); }
    private RailPoint.Choice choice(List<RailGraph.Node[]> l, RailPoint p) {
        if (to == null) return p.steer(train.steer);
        return (g, forward, of) -> {
            if (l.isEmpty()) return of.get(0);
            RailGraph.Edge e = g.edge(l.get(0)[0], l.get(0)[1]), back = g.edge(l.get(0)[1], l.get(0)[0]);
            for (Map.Entry<RailGraph.Node, RailGraph.Edge> x : of) if (x.getValue() == e || x.getValue() == back) { l.remove(0); return x; }
            return of.get(0);
        };
    }

    void cancel() {
        distance = 0;
        path.clear();
        if (to == null) return;
        to.forget(train);
        to = null;
        train.runtime.interrupted();
        train.reserved.clear();
    }
    /** false = does not go */
    boolean start(@Nullable Path p) {
        if (p == null) { distance = startedAt = 0; path = new ArrayList<>(); if (to != null) cancel(); return false; }
        distance = Math.abs(p.distance);
        if (distance > 100) announce = true;
        path = p.turns;
        behind = p.distance < 0;
        train.reserved.clear();
        waitSignal = null;
        if (to == null) startedAt = distance;
        if (to == p.to) return true;
        if (!drivers()) return false;
        to = p.to;
        return true;
    }

    // ---- search ----

    private static final class Front implements Comparable<Front> {
        final double distance, left; final int cost; final boolean stop; final RailGraph.Node a, b; final RailGraph.Edge edge;
        Front(double d, int c, double l, boolean s, RailGraph.Node a, RailGraph.Node b, RailGraph.Edge e) { distance = d; cost = c; left = l; stop = s; this.a = a; this.b = b; edge = e; }
        @Override public int compareTo(Front o) { return Double.compare(distance + cost + left, o.distance + o.cost + o.left); }
    }
    interface Test { boolean found(double distance, double cost, Map<RailGraph.Edge, Object[]> via, RailGraph.Node a, RailGraph.Node b, RailGraph.Edge e, Station.Point s); }

    @Nullable
    Path find(Collection<Station.Point> goals, double maxCost) {
        RailGraph g = train.graph;
        if (g == null || goals.isEmpty()) return null;
        Path[] r = new Path[2];
        for (int k = 0; k < 2; k++) {
            boolean f = k == 0;
            // on its way it does not turn round
            if (to != null && behind == f) continue;
            RailPoint p = train.end(f);
            if (p.edge == null) continue;
            RailGraph.Edge first = f ? p.edge : g.edge(p.b, p.a);
            int i = k;
            search(1e18, maxCost, f, goals, (d, cost, via, a, b, e, s) -> {
                if (!goals.contains(s)) return false;
                List<RailGraph.Node[]> l = new ArrayList<>();
                RailGraph.Node[] reach = {a, b};
                RailGraph.Edge at = e;
                for (Object[] v = via.get(e); v != null && at != first; v = via.get(at)) {
                    if ((Boolean) v[0]) l.add(0, reach);
                    reach = (RailGraph.Node[]) v[1];
                    at = g.edge(reach[0], reach[1]);
                }
                double q = d - (e.length() - s.on(e));
                r[i] = new Path(f ? q : -q, cost, l, s);
                return true;
            });
        }
        boolean canF = train.driver(true) || train.runtime.paused, canB = train.doubleEnded && train.driver(false) || train.runtime.paused;
        if (r[1] == null || !canB) return canF ? r[0] : null;
        if (r[0] == null || !canF) return r[1];
        return (maxCost == -1 ? -r[1].distance > r[0].distance : r[1].cost > r[0].cost) ? r[0] : r[1];
    }
    /** where a driver could stop */
    @Nullable
    Station.Point nearest(boolean f) {
        if (train.graph == null) return null;
        double b = train.speed * train.speed / (2 * train.acceleration()), min = .75 * b;
        Station.Point[] r = {null};
        search(Math.max(32, 1.5 * b), -1, f, Collections.emptyList(), (d, c, via, x, y, e, s) -> {
            if (d < min || d - (e.length() - s.on(e)) < min) return false;
            Train o = s.present();
            if (o != null && o != train) return false;
            r[0] = s;
            return true;
        });
        return r[0];
    }

    /** what stands on an edge: its cost, or -1 = no way through, -2 = found */
    private int cross(RailGraph.Edge e, RailGraph.Node a, RailGraph.Node b, double from, double d, double max, int cost, int[] weight, Map<RailGraph.Edge, Object[]> via, Test t, boolean[] stop, boolean only) {
        for (EdgePoint p : new ArrayList<>(e.points)) {
            if (p.on(e) < from) continue;
            if (max >= 0 && d + cost > max || !p.passable(b)) return -1;
            if (p instanceof SignalPoint) {
                SignalPoint s = (SignalPoint) p;
                if (s.forced(b)) { cost += 400; continue; }
                SignalGroup g = train.rails.groups.get(s.groupOf(b));
                if (g != null && g.taken(s)) { cost += weight[0]; weight[0] /= 2; }
            }
            if (p instanceof Station.Point) {
                Station.Point s = (Station.Point) p;
                Train o = s.present();
                if (o != null && o != train) cost += 300;
                if (s.stops(b)) {
                    if (only) { if (t.found(d, d + cost, via, a, b, e, s)) return -2; }
                    else if (goal(s, t)) { stop[0] = true; return cost; }
                }
                if (o != train) cost += 50;
            }
        }
        return max >= 0 && d + cost > max ? -1 : cost;
    }
    private Collection<Station.Point> goals = Collections.emptyList();
    private boolean goal(Station.Point s, Test t) { return goals.isEmpty() || goals.contains(s); }

    private void search(double most, double maxCost, boolean f, Collection<Station.Point> goals, Test t) {
        RailGraph g = train.graph;
        this.goals = goals;
        Map<RailGraph.Edge, Integer> busy = new IdentityHashMap<>();
        if (maxCost >= 0) for (Train o : Train.all(train.rails)) {
            if (o.graph != g || o == train) continue;
            for (RailPoint p : new RailPoint[]{o.end(true), o.end(false)}) if (p.edge != null) for (RailGraph.Edge e : new RailGraph.Edge[]{p.edge, g.edge(p.b, p.a)}) if (e != null) busy.merge(e, o.penalty() / 2, Integer::sum);
        }
        RailPoint s = train.end(f);
        if (s.edge == null) return;
        RailGraph.Node a = f ? s.a : s.b, b = f ? s.b : s.a;
        RailGraph.Edge e = g.edge(a, b);
        if (e == null) return;
        double left = f ? e.length() - s.position : s.position;
        int[] weight = {MathHelper.clamp(waited * 2, 25, 200)};
        Map<RailGraph.Edge, Object[]> via = new IdentityHashMap<>();
        Set<RailGraph.Edge> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        PriorityQueue<Front> open = new PriorityQueue<>();
        int cost = cross(e, a, b, e.length() - left, left, maxCost, maxCost >= 0 ? busy.getOrDefault(e, 0) : 0, weight, via, t, new boolean[1], true);
        if (cost < 0) return;
        open.add(new Front(left, cost, 0, false, a, b, e));
        while (!open.isEmpty()) {
            Front n = open.poll();
            if (!seen.add(n.edge) || n.distance > most) continue;
            if (n.stop) for (EdgePoint p : new ArrayList<>(n.edge.points)) if (p instanceof Station.Point && ((Station.Point) p).stops(n.b) && t.found(n.distance, n.cost, via, n.a, n.b, n.edge, (Station.Point) p)) return;
            List<Map.Entry<RailGraph.Node, RailGraph.Edge>> next = new ArrayList<>();
            for (Map.Entry<RailGraph.Node, RailGraph.Edge> x : g.from(n.b).entrySet()) if (x.getKey() != n.a && n.edge.leadsTo(x.getValue())) next.add(x);
            for (Map.Entry<RailGraph.Node, RailGraph.Edge> x : next) {
                RailGraph.Edge k = x.getValue();
                double d = n.distance + k.length();
                boolean[] stop = {false};
                int c = cross(k, n.b, x.getKey(), n.b == a ? k.length() - left : -1, d, maxCost, n.cost + (maxCost >= 0 ? busy.getOrDefault(k, 0) : 0), weight, via, t, stop, false);
                if (c < 0) continue;
                double rest = goals.isEmpty() ? 0 : 1e18;
                Vec3d at = x.getKey().spot.at();
                for (Station.Point q : goals) {
                    RailSpot z = q.edge[0];
                    Vec3d v = z.at().subtract(at);
                    double[] l = {Math.abs(v.x), Math.abs(v.y), Math.abs(v.z)};
                    Arrays.sort(l);
                    // other worlds: no idea how far
                    double h = z.dim != x.getKey().spot.dim ? 0 : .317837245195782 * l[0] + .414213562373095 * l[1] + l[2] + q.position;
                    if (n.b.spot.equals(z)) h -= k.length() * 2;
                    rest = Math.min(rest, h);
                }
                via.putIfAbsent(k, new Object[]{next.size() > 1, new RailGraph.Node[]{n.a, n.b}});
                open.add(new Front(d, c, rest, stop[0], n.b, x.getKey(), k));
            }
        }
    }

    NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        if (to == null) return t;
        t.setUniqueId("Destination", to.id);
        t.setDouble("DistanceToDestination", distance);
        t.setDouble("DistanceStartedAt", startedAt);
        t.setBoolean("BehindTrain", behind);
        t.setBoolean("AnnounceArrival", announce);
        NBTTagList l = new NBTTagList();
        for (RailGraph.Node[] n : path) { NBTTagCompound c = new NBTTagCompound(); c.setTag("A", n[0].spot.write()); c.setTag("B", n[1].spot.write()); l.appendTag(c); }
        t.setTag("Path", l);
        return t;
    }
    void read(NBTTagCompound t) {
        RailGraph g = train.graph;
        to = g != null && t.hasUniqueId("Destination") ? g.point(Station.Point.class, t.getUniqueId("Destination")) : null;
        if (to == null) return;
        distance = t.getDouble("DistanceToDestination");
        startedAt = t.getDouble("DistanceStartedAt");
        behind = t.getBoolean("BehindTrain");
        announce = t.getBoolean("AnnounceArrival");
        for (NBTBase b : t.getTagList("Path", 10)) {
            RailGraph.Node x = g.node(RailSpot.read(((NBTTagCompound) b).getCompoundTag("A"))), y = g.node(RailSpot.read(((NBTTagCompound) b).getCompoundTag("B")));
            if (x != null && y != null) path.add(new RailGraph.Node[]{x, y});
        }
    }
}
