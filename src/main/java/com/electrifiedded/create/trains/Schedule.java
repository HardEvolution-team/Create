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

/** What a train is to do, stop by stop. Steps are an id and their settings, as they are saved. */
public final class Schedule {
    public static final String[] INSTRUCTIONS = {"destination", "package_delivery", "package_retrieval", "rename", "throttle"},
            CONDITIONS = {"delay", "time_of_day", "fluid_threshold", "item_threshold", "redstone_link", "player_count", "idle", "unloaded", "powered"};
    public static final class Step {
        public final String id;
        public final NBTTagCompound data;
        public Step(String id, NBTTagCompound d) { this.id = id; data = d; }
        /** with the settings of a new one */
        public static Step of(String id) {
            NBTTagCompound t = new NBTTagCompound();
            switch (id) {
                case "throttle": t.setInteger("Value", 100); break;
                case "delay": case "idle": t.setInteger("Value", 5); t.setInteger("TimeUnit", 1); break;
                case "time_of_day": t.setInteger("Hour", 8); t.setInteger("Rotation", 5); break;
                case "fluid_threshold": case "item_threshold": t.setString("Threshold", "10"); break;
                default:
            }
            return new Step(id, t);
        }
        public String text() { return data.getString("Text"); }
        public int num(String k) { return data.getInteger(k); }
        public ItemStack item(int i) { return new ItemStack(data.getCompoundTag("Item" + i)); }
        public void item(int i, ItemStack s) { if (s.isEmpty()) data.removeTag("Item" + i); else data.setTag("Item" + i, ItemHandlerHelper.copyStackWithSize(s, 1).writeToNBT(new NBTTagCompound())); }
        /** ticks */
        public int time() { return Math.max(0, num("Value")) * (num("TimeUnit") == 0 ? 1 : num("TimeUnit") == 1 ? 20 : 1200); }
        public int threshold() { try { return Integer.parseInt(data.getString("Threshold")); } catch (NumberFormatException e) { return 0; } }
        /** is it one that a train waits at? */
        public boolean waits() { return !id.equals("rename") && !id.equals("throttle"); }
        NBTTagCompound write() { NBTTagCompound t = new NBTTagCompound(); t.setString("Id", id); t.setTag("Data", data); return t; }
        @Nullable static Step read(NBTTagCompound t, String[] known) { return Arrays.asList(known).contains(t.getString("Id")) ? new Step(t.getString("Id"), t.getCompoundTag("Data").copy()) : null; }
        public Step copy() { return new Step(id, data.copy()); }
    }
    public static final class Entry {
        public Step to;
        /** one of the columns, each from top to bottom */
        public final List<List<Step>> waits = new ArrayList<>();
        public Entry(Step s) { to = s; }
        public Entry copy() { Entry e = new Entry(to.copy()); for (List<Step> l : waits) { List<Step> n = new ArrayList<>(); for (Step s : l) n.add(s.copy()); e.waits.add(n); } return e; }
    }
    public final List<Entry> entries = new ArrayList<>();
    public boolean cyclic = true;
    public int progress;

    @Nullable public static Schedule of(ItemStack s) { NBTTagCompound t = s.getItem() == AllTrains.SCHEDULE ? s.getSubCompound("Schedule") : null; return t == null ? null : read(t); }
    public NBTTagCompound write() {
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        for (Entry e : entries) {
            NBTTagCompound c = new NBTTagCompound();
            c.setTag("Instruction", e.to.write());
            NBTTagList w = new NBTTagList();
            for (List<Step> k : e.waits) { NBTTagList m = new NBTTagList(); for (Step s : k) m.appendTag(s.write()); NBTTagCompound n = new NBTTagCompound(); n.setTag("L", m); w.appendTag(n); }
            c.setTag("Conditions", w);
            l.appendTag(c);
        }
        t.setTag("Entries", l);
        t.setBoolean("Cyclic", cyclic);
        if (progress > 0) t.setInteger("Progress", progress);
        return t;
    }
    public static Schedule read(NBTTagCompound t) {
        Schedule s = new Schedule();
        for (NBTBase b : t.getTagList("Entries", 10)) {
            NBTTagCompound c = (NBTTagCompound) b;
            Step to = Step.read(c.getCompoundTag("Instruction"), INSTRUCTIONS);
            if (to == null || s.entries.size() >= 256) continue;
            Entry e = new Entry(to);
            for (NBTBase w : c.getTagList("Conditions", 10)) {
                List<Step> l = new ArrayList<>();
                for (NBTBase k : ((NBTTagCompound) w).getTagList("L", 10)) { Step x = Step.read((NBTTagCompound) k, CONDITIONS); if (x != null) l.add(x); }
                if (!l.isEmpty()) e.waits.add(l);
            }
            s.entries.add(e);
        }
        s.cyclic = t.getBoolean("Cyclic");
        s.progress = t.getInteger("Progress");
        return s;
    }
    /** does the filter let this fluid pass? */
    static boolean wet(ItemStack filter, net.minecraftforge.fluids.FluidStack f) {
        if (filter.isEmpty()) return true;
        net.minecraftforge.fluids.FluidStack in = net.minecraftforge.fluids.FluidUtil.getFluidContained(filter);
        return in != null && in.getFluid() == f.getFluid();
    }
}
