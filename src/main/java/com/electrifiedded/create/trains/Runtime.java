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
import com.electrifiedded.archaiclib.modern.logistics.Addresses;
import com.electrifiedded.create.packages.Box;

/** A train on its schedule. */
public final class Runtime {
    enum State { PRE_TRANSIT, IN_TRANSIT, POST_TRANSIT }
    /** not known yet; not foreseeable */
    static final int UNKNOWN = -1, NEVER = -2;
    static final class Arrival {
        final Train train; final int ticks; final String title, station;
        Arrival(Train t, int n, String title, String s) { train = t; ticks = n; this.title = title; station = s; }
    }
    private final Train train;
    @Nullable public Schedule schedule;
    boolean auto, completed, redraw;
    public boolean paused = true;
    int entry, transit;
    private int cooldown;
    State state = State.PRE_TRANSIT;
    String title = "";
    private int[] progress = {};
    private NBTTagCompound[] notes = {};
    private int[] times = {};
    private String told = "";
    Runtime(Train t) { train = t; }

    void set(Schedule s, boolean auto) {
        clear();
        schedule = s;
        entry = MathHelper.clamp(s.progress, 0, Math.max(0, s.entries.size() - 1));
        paused = false;
        this.auto = auto;
        train.status.fresh();
        times = new int[s.entries.size()];
        Arrays.fill(times, UNKNOWN);
        redraw = true;
    }
    private void clear() {
        paused = true; completed = auto = false; entry = 0; title = ""; schedule = null; state = State.PRE_TRANSIT;
        progress = new int[0]; notes = new NBTTagCompound[0]; times = new int[0];
    }
    /** out of the train again */
    ItemStack give() {
        if (schedule == null) return ItemStack.EMPTY;
        ItemStack s = auto ? ItemStack.EMPTY : new ItemStack(AllTrains.SCHEDULE);
        schedule.progress = entry;
        if (!s.isEmpty()) s.setTagInfo("Schedule", schedule.write());
        train.navigation.cancel();
        clear();
        return s;
    }

    void arrived() {
        if (state != State.IN_TRANSIT || schedule == null) return;
        state = State.POST_TRANSIT;
        redraw = true;
        for (Carriage c : train.carriages) c.idles(true);
        if (entry >= schedule.entries.size()) { progress = new int[0]; notes = new NBTTagCompound[0]; return; }
        if (transit > 0) times[entry] = times[entry] > 0 ? (times[entry] + transit) / 2 : transit;
        int n = schedule.entries.get(entry).waits.size();
        progress = new int[n];
        notes = new NBTTagCompound[n];
        for (int i = 0; i < n; i++) notes[i] = new NBTTagCompound();
    }
    void interrupted() { if (schedule == null || state != State.IN_TRANSIT) return; state = State.PRE_TRANSIT; cooldown = 0; }
    private boolean atEnd() {
        if (entry < schedule.entries.size()) return false;
        entry = 0;
        if (!schedule.cyclic) { paused = true; completed = true; }
        return true;
    }
    void tick() {
        if (schedule == null || paused || train.derailed) return;
        if (train.navigation.to != null) { transit++; return; }
        if (atEnd() || cooldown-- > 0 || state == State.IN_TRANSIT) return;
        if (state == State.POST_TRANSIT) { waits(); return; }
        Navigation.Path p = start();
        if (p == null) return;
        train.status.way();
        if (p.to == train.station()) { state = State.IN_TRANSIT; transit = 0; arrived(); return; }
        if (train.navigation.start(p)) { state = State.IN_TRANSIT; transit = 0; }
    }
    private void next() { state = State.PRE_TRANSIT; entry++; }
    private void waits() {
        Schedule.Entry e = schedule.entries.get(entry);
        if (!e.to.waits()) { next(); return; }
        for (int i = 0; i < e.waits.size() && i < progress.length; i++) {
            List<Schedule.Step> l = e.waits.get(i);
            if (progress[i] >= l.size()) { next(); return; }
            if (done(l.get(progress[i]), notes[i])) { notes[i] = new NBTTagCompound(); progress[i]++; if (i == 0) redraw = true; }
        }
        for (Carriage c : train.carriages) c.idles(false);
        if (train.rails.time() % 10 != 0) return;
        ITextComponent s = waiting();
        String now = s == null ? "" : s.getUnformattedText();
        if (!now.equals(told)) { told = now; redraw = true; }
    }

    // ---- instructions ----

    /** carries out the next one; null = nowhere to go now */
    @Nullable
    Navigation.Path start() {
        if (schedule == null || atEnd()) return null;
        Schedule.Step s = schedule.entries.get(entry).to;
        if (s.id.equals("rename")) { title = s.text(); next(); return null; }
        if (s.id.equals("throttle")) { train.throttle = MathHelper.clamp(s.num("Value"), 5, 100) / 100.; next(); return null; }
        if (train.graph == null) return null;
        if (!train.driver(true) && !train.driver(false)) { train.status.noDriver(false); cooldown = 40; return null; }
        List<Station.Point> to = new ArrayList<>();
        Collection<Station.Point> all = train.graph.points(Station.Point.class);
        String box = null;
        java.util.regex.Pattern like = Addresses.pattern(s.id.equals("package_retrieval") && s.text().trim().isEmpty() ? "*" : s.text());
        if (s.id.equals("destination")) { for (Station.Point p : all) if (like.matcher(p.name).matches()) to.add(p); }
        else if (s.id.equals("package_delivery")) {
            for (Carriage c : train.carriages) {
                IItemHandler h = c.body.storage.items();
                for (int i = 0; i < h.getSlots(); i++) {
                    ItemStack k = h.getStackInSlot(i);
                    if (!Box.is(k)) continue;
                    if (box == null) box = Box.address(k);
                    for (Station.Point p : all) for (Station.Port q : p.ports.values()) if (Station.Point.goes(k, q.address)) { if (!to.contains(p)) to.add(p); break; }
                }
            }
            if (to.isEmpty()) { if (box != null) { train.status.noWay("no_package_target", box); cooldown = 40; } else next(); return null; }
        } else {
            for (Station.Point p : all) for (Map.Entry<BlockPos, Station.Port> q : p.ports.entrySet()) {
                ItemStackHandler h = p.items(q);
                for (int i = 0; i < h.getSlots(); i++) { ItemStack k = h.getStackInSlot(i); if (Box.is(k) && !Station.Point.goes(k, q.getValue().address) && like.matcher(Box.address(k)).matches()) { if (!to.contains(p)) to.add(p); break; } }
            }
            if (to.isEmpty()) { cooldown = 40; next(); return null; }
        }
        Navigation.Path p = train.navigation.find(to, 1e18);
        if (p != null) return p;
        if (to.isEmpty()) train.status.noWay("no_match", s.text()); else train.status.noWay("no_path");
        cooldown = 40;
        return null;
    }

    // ---- conditions ----

    private boolean done(Schedule.Step s, NBTTagCompound n) {
        switch (s.id) {
            case "delay": { int t = n.getInteger("Time"); if (t >= s.time()) return true; n.setInteger("Time", t + 1); return false; }
            case "time_of_day": {
                World w = DimensionManager.getWorld(0);
                int turn = turn(s.num("Rotation")), at = (int) (((s.num("Hour") + 18) % 24 * 1000 + Math.ceil(s.num("Minute") / 60f * 1000)) % turn), d = (int) (w.getWorldTime() % turn) - at;
                return d >= 0 && d <= 40;
            }
            case "fluid_threshold": case "item_threshold": {
                int t = n.getInteger("Ticks");
                n.setInteger("Ticks", t + 1);
                if (t % 20 != 0) return false;
                int have = count(s), want = s.threshold();
                n.setInteger("Have", s.id.equals("item_threshold") ? have : have / 1000);
                if (s.id.equals("fluid_threshold")) want *= 1000;
                int o = s.num("Operator");
                return o == 0 ? have > want : o == 1 ? have < want : have == want;
            }
            case "redstone_link": return com.electrifiedded.archaiclib.modern.redstone.LinkNetwork.powered(com.electrifiedded.archaiclib.modern.redstone.LinkNetwork.key(s.item(0), s.item(1))) != (s.num("Inverted") == 1);
            case "player_count": { int p = train.players(); return s.num("Exact") != 0 ? p >= s.num("Count") : p == s.num("Count"); }
            case "idle": { int t = Integer.MAX_VALUE; for (Carriage c : train.carriages) t = Math.min(t, c.idle); n.setInteger("Time", t); return t > s.time(); }
            case "unloaded": case "powered": {
                Station.Point p = train.station();
                World w = p == null ? null : DimensionManager.getWorld(p.dim);
                boolean here = w != null && p.tile != null && w.isBlockLoaded(p.tile);
                // where chunks fall out of memory at once: nobody near enough to see it
                if (s.id.equals("unloaded")) return p != null && !here;
                return here && w.isBlockPowered(p.tile);
            }
            default: return true;
        }
    }
    static int turn(int i) { int[] l = {24000, 12000, 6000, 4000, 3000, 2000, 1000, 750, 500, 250}; return l[MathHelper.clamp(i, 0, 9)]; }
    private int count(Schedule.Step s) {
        int n = 0;
        ItemStack f = s.item(0);
        if (s.id.equals("item_threshold")) {
            java.util.function.Predicate<ItemStack> p = com.electrifiedded.archaiclib.modern.filter.ItemFilter.compile(f);
            for (Carriage c : train.carriages) { IItemHandler h = c.body.storage.items(); for (int i = 0; i < h.getSlots(); i++) { ItemStack k = h.getStackInSlot(i); if (!k.isEmpty() && (f.isEmpty() || p.test(k))) n += s.num("Measure") == 1 ? k.getCount() == k.getMaxStackSize() ? 1 : 0 : k.getCount(); } }
        } else for (Carriage c : train.carriages) for (net.minecraftforge.fluids.capability.IFluidTankProperties t : c.body.storage.fluids().getTankProperties()) if (t.getContents() != null && Schedule.wet(f, t.getContents())) n += t.getContents().amount;
        return n;
    }

    /** for displays */
    @Nullable
    ITextComponent waiting() {
        if (schedule == null || paused || state != State.POST_TRANSIT || entry >= schedule.entries.size() || entry == schedule.entries.size() - 1 && !schedule.cyclic) return null;
        List<List<Schedule.Step>> l = schedule.entries.get(entry).waits;
        if (l.isEmpty() || progress.length == 0 || progress[0] >= l.get(0).size()) return null;
        Schedule.Step s = l.get(0).get(progress[0]);
        NBTTagCompound n = notes[0];
        String k = "create.schedule.condition." + s.id + ".status";
        switch (s.id) {
            case "delay": return new TextComponentTranslation(k, time(s.time() - n.getInteger("Time")));
            case "idle": return new TextComponentTranslation(k, time(n.getInteger("Time")));
            case "time_of_day": return new TextComponentTranslation(k).appendText(s.num("Hour") + ":" + String.format("%02d", s.num("Minute")));
            case "item_threshold": return new TextComponentTranslation("create.schedule.condition.threshold.status", n.getInteger("Have"), (s.num("Operator") == 0 ? ">" : s.num("Operator") == 1 ? "<" : "=") + s.threshold(), s.num("Measure") == 1 ? "\u25a4" : "");
            case "fluid_threshold": return new TextComponentTranslation("create.schedule.condition.threshold.status", n.getInteger("Have"), (s.num("Operator") == 0 ? ">" : s.num("Operator") == 1 ? "<" : "=") + s.threshold(), "b");
            case "player_count": return new TextComponentTranslation(k, train.players(), s.num("Count"));
            default: return new TextComponentTranslation(k);
        }
    }
    private static String time(int t) { return t > 1200 ? t / 1200 + "m" : (t + 19) / 20 / 5 * 5 + "s"; }

    // ---- foresight ----

    private int stay(int i) {
        if (i >= schedule.entries.size()) { if (!schedule.cyclic) return NEVER; i = 0; }
        Next: for (List<Schedule.Step> l : schedule.entries.get(i).waits) { int n = 0; for (Schedule.Step s : l) { if (!s.id.equals("delay")) continue Next; n += s.time(); } return n; }
        return NEVER;
    }
    private void tell(List<Arrival> l, int i, String to, String title, int time) {
        if (time == NEVER) return;
        int n = schedule.entries.size();
        if (i >= n) { if (!schedule.cyclic) { l.add(new Arrival(train, time, " ", to)); return; } i %= n; }
        String t = title;
        if (t.trim().isEmpty()) for (int k = 1; k < n; k++) { Schedule.Step s = schedule.entries.get((i + k) % n).to; if (s.id.equals("destination")) { t = s.text().replace("*", "").trim(); break; } }
        l.add(new Arrival(train, time, t, to));
    }
    private int tell(List<Arrival> l, int i, String title, int sum) {
        Schedule.Step s = schedule.entries.get(i).to;
        if (!s.id.equals("destination") || times.length <= entry) return sum;
        int stay = stay(i);
        if (sum < 0) { tell(l, i, s.text(), title, sum); return Math.min(sum, stay); }
        sum = times[i] == UNKNOWN ? UNKNOWN : sum + times[i];
        tell(l, i, s.text(), title, sum);
        if (sum != UNKNOWN) sum += stay;
        return stay == NEVER ? NEVER : sum;
    }
    private void foresee(List<Arrival> l) {
        int n = schedule.entries.size(), sum = 0;
        if (n == 0) return;
        if (state == State.POST_TRANSIT || entry >= n) {
            if (train.station() != null) tell(l, entry, train.station().name, title, 0);
            sum = stay(entry);
        } else if (train.navigation.to != null) {
            double v = Math.min(train.throttle * train.maxSpeed(), (train.maxSpeed() + train.turnSpeed()) / 2);
            int left = (int) (train.navigation.distance / v) * 2;
            if (times.length > entry && train.navigation.startedAt != 0 && times[entry] > 0) left = (left + (int) (times[entry] * MathHelper.clamp(train.navigation.distance / train.navigation.startedAt, 0, 1))) / 2;
            sum = left;
            tell(l, entry, train.navigation.to.name, title, sum);
            sum = stay(entry) == NEVER ? NEVER : sum + stay(entry);
        } else sum = tell(l, entry, title, 0);
        String t = title;
        for (int k = 1; k < n; k++) {
            int i = (k + entry) % n;
            if (i == 0 && !schedule.cyclic) break;
            if (schedule.entries.get(i).to.id.equals("rename")) { t = schedule.entries.get(i).to.text(); continue; }
            sum = tell(l, i, t, sum);
        }
    }
    /** the next trains to stations of such a name */
    static List<Arrival> arrivals(Railways r, String filter, int max) {
        List<Arrival> l = new ArrayList<>();
        for (Train t : Train.all(r)) if (t.runtime.schedule != null && !t.runtime.paused && !t.derailed && t.graph != null) t.runtime.foresee(l);
        java.util.regex.Pattern p = Addresses.pattern(filter);
        l.removeIf(a -> !p.matcher(a.station).matches() && !a.station.equals(filter));
        l.sort(Comparator.comparingInt(a -> a.ticks == UNKNOWN ? Integer.MAX_VALUE : a.ticks));
        return l.size() > max ? l.subList(0, max) : l;
    }

    NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("CurrentEntry", entry);
        t.setBoolean("AutoSchedule", auto);
        t.setBoolean("Paused", paused);
        t.setBoolean("Completed", completed);
        if (schedule != null) t.setTag("Schedule", schedule.write());
        t.setInteger("State", state.ordinal());
        t.setString("Title", title);
        t.setIntArray("ConditionProgress", progress);
        NBTTagList l = new NBTTagList();
        for (NBTTagCompound n : notes) l.appendTag(n.copy());
        t.setTag("ConditionContext", l);
        t.setIntArray("TransitTimes", times);
        return t;
    }
    void read(NBTTagCompound t) {
        clear();
        if (!t.hasKey("Schedule")) return;
        schedule = Schedule.read(t.getCompoundTag("Schedule"));
        paused = t.getBoolean("Paused");
        completed = t.getBoolean("Completed");
        auto = t.getBoolean("AutoSchedule");
        entry = Math.max(0, t.getInteger("CurrentEntry"));
        state = State.values()[MathHelper.clamp(t.getInteger("State"), 0, 2)];
        title = t.getString("Title");
        progress = t.getIntArray("ConditionProgress");
        NBTTagList l = t.getTagList("ConditionContext", 10);
        notes = new NBTTagCompound[progress.length];
        for (int i = 0; i < notes.length; i++) notes[i] = l.getCompoundTagAt(i);
        times = t.getIntArray("TransitTimes");
        if (times.length != schedule.entries.size()) { times = new int[schedule.entries.size()]; Arrays.fill(times, UNKNOWN); }
    }
}
