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

/** One or two bogeys and what stands on them. Its blocks are kept here, with an entity in each world it reaches into. */
public final class Carriage {
    public static final class Bogey {
        final boolean large;
        final RailPoint lead, trail;
        Carriage of;
        Bogey(boolean l, RailPoint a, RailPoint b) { large = l; lead = a; trail = b; }
        /** null while it goes through a portal */
        @Nullable Integer dim() { return lead.edge == null || trail.edge == null || lead.edge.portal() || trail.edge.portal() || lead.a.spot.dim != trail.a.spot.dim ? null : lead.a.spot.dim; }
        double strain() { return dim() == null || of.train.derailed || of.train.graph == null ? 0 : 2 - lead.at(of.train.graph).distanceTo(trail.at(of.train.graph)); }
        @Nullable Vec3d place() { return lead.edge == null || trail.edge == null ? null : lead.at(of.train.graph).add(trail.at(of.train.graph)).scale(.5); }
        NBTTagCompound write() { NBTTagCompound t = new NBTTagCompound(); t.setBoolean("Large", large); t.setTag("Lead", lead.write()); t.setTag("Trail", trail.write()); return t; }
        static Bogey read(NBTTagCompound t, @Nullable RailGraph g) { return new Bogey(t.getBoolean("Large"), RailPoint.read(t.getCompoundTag("Lead"), g), RailPoint.read(t.getCompoundTag("Trail"), g)); }
    }
    /** its share of one world */
    final class Part {
        @Nullable EntityCarriage entity;
        /** place, and the two ends that say how it is turned */
        @Nullable Vec3d at, one, two;
        /** the portal it goes through */
        @Nullable RailSpot pivot;
        /** 0 whole, 0..1 fades out, -1..0 fades in */
        float cut;
        int leaving;

        int min() { return cut <= 0 ? Integer.MIN_VALUE : cut >= 1 ? Integer.MAX_VALUE : MathHelper.floor(-spacing - 1 + (2 + spacing) * cut); }
        int max() { return cut >= 0 ? Integer.MAX_VALUE : cut <= -1 ? Integer.MIN_VALUE : MathHelper.ceil(-spacing - 1 + (2 + spacing) * (cut + 1)); }
        void whole() { cut = 0; pivot = null; show(); }
        void show() { if (entity != null && entity.contraption != null) entity.cut(min(), max()); }
        void cut(boolean lead) {
            if (one == null || two == null) return;
            if (pivot == null) { cut = 0; show(); return; }
            Vec3d p = pivot.at().add(0, 1, 0), x = one, y = two;
            double all = 2 + spacing;
            if (b != null) { Vec3d d = y.subtract(x).normalize(); y = y.add(d); x = x.subtract(d); }
            double l = x.distanceTo(p) / all, t = y.distanceTo(p) / all;
            if (l > t && l > 1) cut = lead ? 0 : -1;
            else if (l < t && t > 1) cut = lead ? 1 : 0;
            else cut = (float) MathHelper.clamp(1 - (lead ? l : t), 0, 1) - (lead ? 0 : 1);
            show();
        }
        @Nullable
        RailSpot pivot(int dim, boolean lead) {
            if (pivot != null) return pivot;
            RailPoint s = lead ? lead() : trail(), e = lead ? trail() : lead(), q = new RailPoint(s.a, s.b, s.edge, s.position);
            q.travel(train.graph, (lead ? -1 : 1) * (spacing + 10), RailPoint.follow(e), null, null, (x, y) -> { pivot = x.dim == dim ? x : y.dim == dim ? y : null; return true; });
            return pivot;
        }
        /** something along the way back from a wheel towards the portal */
        @Nullable
        Vec3d towards(int dim, RailPoint from, double way) {
            RailSpot v = train.graph == null ? pivot : pivot(dim, from == lead());
            if (v == null) return null;
            Vec3d s = from.at(train.graph), p = v.at().add(0, 1, 0);
            double d = s.distanceTo(p);
            return d < 1e-4 ? s : RailMath.lerp(way / d, s, p);
        }
    }

    Train train;
    final Bogey a;
    @Nullable final Bogey b;
    public final int spacing;
    boolean blocked, stalled, front, rear;
    public final EntityCarriage.Body body;
    /** seat -> who sits there while there is no entity */
    private final Map<Integer, NBTTagCompound> away = new HashMap<>();
    final Map<Integer, Part> parts = new LinkedHashMap<>();
    private long cargo, cargoAt = -1;
    int idle;

    Carriage(EntityCarriage.Body c, Bogey a, @Nullable Bogey b, int spacing) {
        body = c; this.a = a; this.b = b; this.spacing = spacing;
        a.of = this;
        if (b != null) b.of = this;
        c.spacing = spacing;
        c.large = new boolean[]{a.large, b != null && b.large};
    }
    List<Bogey> bogeys() { return b == null ? Collections.singletonList(a) : Arrays.asList(a, b); }
    Bogey back() { return b == null ? a : b; }
    RailPoint lead() { return a.lead; }
    RailPoint trail() { return back().trail; }
    /** the entity with the real blocks */
    @Nullable public EntityCarriage entity() { return body.entity instanceof EntityCarriage && !body.entity.isDead ? (EntityCarriage) body.entity : null; }
    List<EntityCarriage> entities() { List<EntityCarriage> l = new ArrayList<>(); for (Part p : parts.values()) if (p.entity != null) l.add(p.entity); return l; }
    @Nullable Part partOf(EntityCarriage e) { for (Part p : parts.values()) if (p.entity == e) return p; return null; }

    /** between this one and the one before; -1 = not in one world */
    double distance(Carriage o) {
        if (lead().a == null || o.trail().a == null || lead().a.spot.dim != o.trail().a.spot.dim) return -1;
        Part p = parts.get(lead().a.spot.dim), q = o.parts.get(lead().a.spot.dim);
        Vec3d x = p == null ? null : b == null ? p.at : p.one, y = q == null ? null : o.b == null ? q.at : q.two;
        return x == null || y == null ? -1 : x.distanceTo(y);
    }
    double gap() {
        if (lead().a != null && trail().a != null && lead().a.spot.dim != trail().a.spot.dim) return spacing;
        double d = 0;
        int n = 0;
        for (Part p : parts.values()) if (p.one != null && p.two != null) { n++; d += p.one.distanceTo(p.two); }
        return n == 0 ? spacing : d / n;
    }

    double travel(double way, @Nullable RailPoint ahead, @Nullable RailPoint behind, boolean first, boolean last) {
        boolean two = b != null, rev = way < 0;
        double pull = train.derailed || !two ? 0 : spacing - gap(), moved = way;
        blocked = false;
        for (int i = 0; i < (two ? 2 : 1); i++) {
            boolean one = !two || i == 0 ^ rev;
            Bogey g = one ? a : b;
            double fix = pull * (one ? .5 : -.5), own = g.strain();
            for (int j = 0; j < 2; j++) {
                boolean fore = j == 0 ^ rev;
                RailPoint p = fore ? g.lead : g.trail, prev = !fore ? g.lead : !one ? a.trail : ahead, next = fore ? g.trail : one && two ? b.lead : behind;
                double go = moved + own * (fore ? .5 : -.5) + fix;
                RailPoint to = go > 0 ? prev : next;
                boolean atFront = first && fore && one, atBack = last && !fore && (!one || !two);
                boolean meetF = go > 0 ? atFront : atBack, meetB = go > 0 ? atBack : atFront;
                moved = p.travel(train.graph, go, to == null ? train.navigation.control(p) : RailPoint.follow(to), !meetF && !meetB ? null : (d, x, m, n) -> meetF ? train.meetsFront(x, n) : train.meetsBack(x, m), null, (x, y) -> {
                    for (Part q : parts.values()) if (q.pivot != null && (q.pivot.equals(x) || q.pivot.equals(y))) return false;
                    if (parts.size() > 1) { train.status.trouble("double_portal"); return true; }
                    return false;
                });
                blocked |= p.blocked;
            }
        }
        anchors();
        manage();
        return moved;
    }

    private Part part(int dim) { return parts.computeIfAbsent(dim, k -> new Part()); }
    void anchors() {
        for (Bogey g : bogeys()) if (g.lead.edge == null || g.trail.edge == null) return;
        if (train.graph == null) return;
        Integer da = a.dim(), db = back().dim();
        for (boolean lead : new boolean[]{true, false}) {
            RailPoint p = lead ? lead() : trail(), o = lead ? trail() : lead();
            int d = p.a.spot.dim;
            boolean same = d == o.a.spot.dim;
            if (same && lead) { part(d).whole(); continue; }
            Part q = part(d);
            q.at = da != null && da == d ? a.place() : q.towards(d, p, lead ? 1 : spacing + 1);
            if (b != null) { q.one = q.at; q.two = db != null && db == d ? b.place() : q.towards(d, p, lead ? spacing + 1 : 1); }
            else if (same) { q.one = a.lead.at(train.graph); q.two = a.trail.at(train.graph); }
            else { q.one = a.lead == p ? p.at(train.graph) : q.towards(d, p, 2); q.two = a.trail == p ? p.at(train.graph) : q.towards(d, p, 2); }
            q.cut(lead);
        }
    }

    // ---- entities ----

    private static boolean active(World w, Vec3d v) { BlockPos p = new BlockPos(v); return w.isAreaLoaded(p.add(-33, 0, -33), p.add(33, 0, 33), false); }

    void manage() {
        Set<Integer> dims = new HashSet<>();
        for (Bogey g : bogeys()) for (RailPoint p : new RailPoint[]{g.lead, g.trail}) if (p.a != null) dims.add(p.a.spot.dim);
        for (Iterator<Map.Entry<Integer, Part>> i = parts.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<Integer, Part> x = i.next();
            Part p = x.getValue();
            boolean leave = !dims.isEmpty() && !dims.contains(x.getKey());
            WorldServer w = DimensionManager.getWorld(x.getKey());
            if (p.entity == null) {
                if (leave) i.remove();
                else if (w != null && p.at != null && active(w, p.at)) spawn(p, w);
            } else {
                if (leave) leave = p.leaving++ > 3; else p.leaving = 0;
                if (p.entity.isDead || p.entity.away || w != p.entity.world || p.at != null && !active(w, p.at) || leave) {
                    unload(p, leave);
                    if (leave) i.remove();
                }
            }
            if (p.entity != null && p.at != null) { seats(p, x.getKey()); align(p); }
        }
    }
    private void spawn(Part p, WorldServer w) {
        EntityCarriage e = new EntityCarriage(w);
        e.carriage = this;
        e.train = train.id;
        e.index = train.carriages.indexOf(this);
        if (entity() == null) e.own(body);
        else { EntityCarriage.Body c = (EntityCarriage.Body) Contraption.read(w, body.write(true)); if (c == null) return; c.riders.clear(); e.own(c); }
        p.entity = e;
        p.show();
        if (p.one != null && p.two != null) e.go(p.at, p.one.subtract(p.two), true);
        w.spawnEntity(e);
    }
    /** @param portal it is on the other side now */
    private void unload(Part p, boolean portal) {
        EntityCarriage e = p.entity;
        for (Entity r : new ArrayList<>(e.getPassengers())) { Integer n = e.contraption.riders.get(r.getUniqueID()); if (n != null) pack(r, n, portal); }
        p.entity = null;
        boolean real = e.contraption == body;
        e.setDead();
        if (!real) return;
        body.stop(e.world);
        body.entity = null;
        for (Part q : parts.values()) if (q.entity != null && q != p && !q.entity.isDead) {
            body.riders.clear();
            body.riders.putAll(q.entity.contraption.riders);
            q.entity.own(body);
            q.show();
            break;
        }
    }
    private void pack(Entity r, int seat, boolean portal) {
        NBTTagCompound t = new NBTTagCompound();
        if (r instanceof EntityPlayer) {
            r.dismountRidingEntity();
            if (!portal) return;
            com.electrifiedded.create.AllAwards.give((EntityPlayer) r, "train_portal");
            t.setUniqueId("Player", r.getUniqueID());
            away.put(seat, t);
            for (Map.Entry<Integer, Part> o : parts.entrySet()) {
                Vec3d v = o.getValue().pivot != null ? o.getValue().pivot.at() : o.getValue().at;
                if (o.getKey() == r.dimension || v == null) continue;
                r.timeUntilPortal = 100;
                r.changeDimension(o.getKey(), (w, x, yaw) -> x.setLocationAndAngles(v.x, v.y, v.z, x.rotationYaw, x.rotationPitch));
                break;
            }
            return;
        }
        // what rides cannot be written as such
        r.dismountRidingEntity();
        if (r.writeToNBTOptional(t)) away.put(seat, t);
        r.setDead();
    }
    private void seats(Part p, int dim) {
        EntityCarriage e = p.entity;
        int min = p.min(), max = p.max();
        if (min != Integer.MIN_VALUE || max != Integer.MAX_VALUE) for (Entity r : new ArrayList<>(e.getPassengers())) {
            Integer n = e.contraption.riders.get(r.getUniqueID());
            if (n == null || n >= body.seats.size()) continue;
            int c = body.along(body.seats.get(n));
            if (c < min || c > max) pack(r, n, true);
        }
        for (Iterator<Map.Entry<Integer, NBTTagCompound>> i = away.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<Integer, NBTTagCompound> x = i.next();
            if (x.getKey() >= body.seats.size()) { i.remove(); continue; }
            int c = body.along(body.seats.get(x.getKey()));
            if (c < min || c > max) continue;
            Entity r;
            if (x.getValue().hasUniqueId("Player")) {
                r = e.world.getMinecraftServer().getPlayerList().getPlayerByUUID(x.getValue().getUniqueId("Player"));
                if (r == null || r.isDead) { i.remove(); continue; }
                if (r.dimension != dim) continue;
            } else {
                r = net.minecraft.world.chunk.storage.AnvilChunkLoader.readWorldEntityPos(x.getValue(), e.world, p.at.x, p.at.y, p.at.z, true);
                if (r == null) { i.remove(); continue; }
            }
            i.remove();
            e.sit(r, x.getKey());
        }
    }
    private void align(Part p) {
        if (p.one == null || p.two == null) return;
        EntityCarriage e = p.entity;
        Vec3d ahead = p.at.subtract(e.place()).normalize().scale(16).add(p.at);
        for (Entity r : e.getPassengers()) if (r instanceof EntityPlayer) {
            if (!e.world.isBlockLoaded(new BlockPos(ahead))) { train.waiting = this; return; }
            break;
        }
        if (train.waiting == this) train.waiting = null;
        e.go(p.at, p.one.subtract(p.two), false);
    }
    /** those who sit come back into the world before the blocks do */
    void restore(EntityCarriage e) { Part p = partOf(e); if (p != null && p.at != null) seats(p, e.dimension); }
    void conductors() {
        EntityCarriage e = entity();
        if (e == null || parts.size() > 1 || !away.isEmpty()) return;
        front = body.burners[0];
        rear = body.burners[1];
        for (Entity r : e.getPassengers()) {
            Integer n = r instanceof EntityPlayer ? null : body.riders.get(r.getUniqueID());
            boolean[] s = n == null || n >= body.seats.size() ? null : body.drivers.get(body.seats.get(n));
            if (s != null) { front |= s[0]; rear |= s[1]; }
        }
    }

    // ---- cargo ----

    /** changes when what it carries does */
    long cargo() {
        long now = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().getTickCounter() / 5;
        if (now == cargoAt) return cargo;
        cargoAt = now;
        long h = 7;
        IItemHandler l = body.storage.items();
        for (int i = 0; i < l.getSlots(); i++) { ItemStack s = l.getStackInSlot(i); h = h * 31 + (s.isEmpty() ? 0 : Item.getIdFromItem(s.getItem()) * 4099L + s.getMetadata() * 67L + s.getCount()); }
        for (net.minecraftforge.fluids.capability.IFluidTankProperties t : body.storage.fluids().getTankProperties()) { net.minecraftforge.fluids.FluidStack f = t.getContents(); h = h * 31 + (f == null ? 0 : f.getFluid().getName().hashCode() + f.amount); }
        return cargo = h;
    }
    private long cargoWas;
    void idles(boolean reset) { long n = cargo(); idle = reset || n != cargoWas ? 0 : idle + 1; cargoWas = n; }
    boolean holds(java.util.function.Predicate<ItemStack> f, ItemStack filter) {
        IItemHandler l = body.storage.items();
        for (int i = 0; i < l.getSlots(); i++) { ItemStack s = l.getStackInSlot(i); if (!s.isEmpty() && f.test(s)) return true; }
        for (net.minecraftforge.fluids.capability.IFluidTankProperties t : body.storage.fluids().getTankProperties()) if (t.getContents() != null && t.getContents().amount > 0 && Schedule.wet(filter, t.getContents())) return true;
        return false;
    }

    // ---- data ----

    NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("FirstBogey", a.write());
        if (b != null) t.setTag("SecondBogey", b.write());
        t.setInteger("Spacing", spacing);
        t.setBoolean("FrontConductor", front);
        t.setBoolean("BackConductor", rear);
        t.setBoolean("Stalled", stalled);
        t.setTag("Body", body.write(false));
        NBTTagCompound seats = new NBTTagCompound();
        for (EntityCarriage e : entities()) for (Entity r : e.getPassengers()) {
            Integer n = e.contraption.riders.get(r.getUniqueID());
            if (n == null || r instanceof EntityPlayer) continue;
            NBTTagCompound c = new NBTTagCompound();
            if (r.writeToNBTAtomically(c)) seats.setTag("Seat" + n, c);
        }
        away.forEach((n, c) -> { if (!c.hasUniqueId("Player")) seats.setTag("Seat" + n, c.copy()); });
        t.setTag("Passengers", seats);
        NBTTagList l = new NBTTagList();
        parts.forEach((d, p) -> {
            if (p.at == null || p.one == null || p.two == null) return;
            NBTTagCompound c = new NBTTagCompound();
            c.setInteger("Dim", d);
            c.setFloat("Cutoff", p.cut);
            if (p.pivot != null) c.setTag("Pivot", p.pivot.write());
            c.setTag("At", RailMath.write(p.at)); c.setTag("One", RailMath.write(p.one)); c.setTag("Two", RailMath.write(p.two));
            l.appendTag(c);
        });
        t.setTag("EntityPositioning", l);
        return t;
    }
    static Carriage read(NBTTagCompound t, @Nullable RailGraph g) {
        EntityCarriage.Body k = (EntityCarriage.Body) Contraption.read(DimensionManager.getWorld(0), t.getCompoundTag("Body"));
        if (k == null) k = new EntityCarriage.Body();
        k.fixed = DimensionManager.getWorld(0);
        k.riders.clear();
        Carriage c = new Carriage(k, Bogey.read(t.getCompoundTag("FirstBogey"), g), t.hasKey("SecondBogey") ? Bogey.read(t.getCompoundTag("SecondBogey"), g) : null, t.getInteger("Spacing"));
        c.front = t.getBoolean("FrontConductor");
        c.rear = t.getBoolean("BackConductor");
        c.stalled = t.getBoolean("Stalled");
        NBTTagCompound s = t.getCompoundTag("Passengers");
        for (String n : s.getKeySet()) c.away.put(Integer.parseInt(n.substring(4)), s.getCompoundTag(n));
        for (NBTBase b : t.getTagList("EntityPositioning", 10)) {
            NBTTagCompound n = (NBTTagCompound) b;
            Part p = c.part(n.getInteger("Dim"));
            p.cut = n.getFloat("Cutoff");
            if (n.hasKey("Pivot")) p.pivot = RailSpot.read(n.getCompoundTag("Pivot"));
            p.at = RailMath.read(n.getTagList("At", 6)); p.one = RailMath.read(n.getTagList("One", 6)); p.two = RailMath.read(n.getTagList("Two", 6));
        }
        return c;
    }
}
