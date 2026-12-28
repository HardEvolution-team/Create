/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.gui.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import com.electrifiedded.create.equipment.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.contraption.client.*;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.trains.*;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import com.electrifiedded.create.contraption.SlidingDoors;
import com.electrifiedded.create.packages.*;
import net.minecraft.util.math.*;

/** Screens of stations and schedules. */
public final class TrainScreens {
    private TrainScreens() {}
    static final Set<String> NAMES = new LinkedHashSet<>();
    static void station(Station.Tile t) { Minecraft.getMinecraft().displayGuiScreen(t.isAssembling() ? new Building(t) : new Stop(t)); }
    public static GuiScreen schedule(ScheduleItem.Menu m) { return new Plan(m); }
    private static ResourceLocation tex(String s) { return new ResourceLocation("create:textures/gui/" + s + ".png"); }
    private static final ResourceLocation SHEET = tex("schedule"), SHEET2 = tex("schedule_2"), BUILD = tex("assemble"), WIDGETS = tex("widgets"), LINK = tex("display_link");
    private static final int CLOSE = icon("I_PRIORITY_VERY_LOW"), DISABLE = icon("I_DISABLE"), VIEW = icon("I_VIEW_SCHEDULE"), REFRESH = icon("I_REFRESH"), FIRST = icon("I_PRIORITY_VERY_HIGH"), SKIP = icon("I_PRIORITY_LOW");
    /** places in Create's sheet of icons */
    private static int icon(String s) { switch (s) { case "I_PRIORITY_VERY_LOW": return 4; case "I_DISABLE": return 168; case "I_VIEW_SCHEDULE": return 60; case "I_REFRESH": return 19; case "I_PRIORITY_VERY_HIGH": return 7; case "I_PRIORITY_LOW": return 5;  default: return 0; } }

    /** a button wider than the others */
    private abstract static class Wide extends PanelGui {
        final Station.Tile tile;
        Wide(Station.Tile t, int h) { super(200, h); tile = t; }
        void wide(int x, int y, int u, boolean enabled, int mx, int my) {
            boolean over = mx >= p.left + x && my >= p.top + y && mx < p.left + x + 26 && my < p.top + y + 18;
            int from = !enabled ? 90 : over ? 18 : 0;
            p.sheet(WIDGETS, x, y, from, 0, 18, 18);
            p.sheet(WIDGETS, x + 8, y, from, 0, 18, 18);
            p.sheet(WIDGETS, x + 4, y, from + 2, 0, 14, 18);
            p.sheet(SHEET2, x + 1, y + 1, u, 239, 24, 16);
        }
        void send(java.util.function.Consumer<NBTTagCompound> c) { NBTTagCompound t = new NBTTagCompound(); c.accept(t); TileMessages.send(tile, t); }
        @Override protected boolean stays() { return !tile.isInvalid() && mc.player.getDistanceSqToCenter(tile.getPos()) < 100; }
        void words(String s, int x, int y, int w, int color) { fontRenderer.drawSplitString(s, p.left + x, p.top + y, w, color); }
    }

    /** a station and the train that comes */
    private static final class Stop extends Wide {
        private Panel.Text name, train;
        private boolean building;
        private float at, atBefore;
        private int leaving;
        @Nullable private NBTTagCompound shown;
        @Nullable private UUID who;
        private String typed;
        private SlidingDoors.Side doors;
        Stop(Station.Tile t) { super(t, 127); doors = t.doors; typed = t.name; }

        private boolean straight() { RailShape s = tile.target.shape(); if (s == null || tile.target.curve != null || s.junction()) return false; Vec3d a = s.axes.get(0); return (a.x != 0 ? 1 : 0) + (a.y != 0 ? 1 : 0) + (a.z != 0 ? 1 : 0) == 1; }
        @Override
        protected void parts() {
            if (name != null) typed = name.value();
            name = p.text(0, 0, 180, 14, 0, 4, 25, typed).calling(s -> typed = s);
            name.field.setTextColor(0x592424);
            String was = train != null ? train.value() : shown == null ? "" : shown.getString("Name");
            train = p.text(23, 45, 145, 13, 0, 2, 35, was);
            train.field.setTextColor(0xC6C6C6);
            train.shown = shown != null;
            Panel.Spot go = p.area(84, 65, 26, 18, b -> build());
            go.shown = shown == null;
            go.tips(() -> why("create_train"));
            Panel.Spot apart = p.area(94, 65, 26, 18, b -> { if (canTake()) build(); });
            apart.shown = shown != null;
            apart.tips(() -> why("disassemble_train"));
            Panel.Icon drop = p.icon(73, 65, VIEW, () -> send(t -> t.setBoolean("DropSchedule", true)));
            drop.shown = shown != null;
            drop.enabled = tile.hasSchedule;
            drop.tips(() -> tile.hasSchedule ? Collections.singletonList(Panel.tr(tile.autoSchedule ? "station.remove_auto_schedule" : "station.remove_schedule")) : Collections.emptyList());
            SlidingDoors.Side[] l = SlidingDoors.Side.values();
            List<String> names = new ArrayList<>();
            for (SlidingDoors.Side s : l) names.add(I18n.format(s.key()));
            Panel.Dial d = p.choice(35, 102, 53, 16, names, doors.ordinal()).titled(Panel.tr("contraption.door_control")).calling(i -> doors = l[i]);
            d.tx = -200;
            p.icon(w - 33, h - 24, Panel.CONFIRM, this::close);
        }
        private boolean canTake() { return tile.present && tile.canDisassemble && straight(); }
        private List<String> why(String k) {
            String no = tile.target.curve != null ? "no_assembly_curve" : !straight() ? "no_assembly_diagonal" : tile.present && !tile.canDisassemble ? "train_not_aligned" : null;
            return no == null ? Collections.singletonList(Panel.tr("station." + k)) : Arrays.asList(Panel.soft(Panel.tr("station." + no)), Panel.soft(Panel.tr("station." + no + "_1")));
        }
        private void build() {
            if (!straight()) return;
            building = true;
            save(true);
            tile.imminent = null;
            mc.displayGuiScreen(new Building(tile));
        }
        private void save(boolean build) {
            send(t -> {
                if (!typed.equals(tile.name)) t.setString("Name", typed);
                t.setString("Doors", doors.name());
                if (!build && shown != null && !train.value().equals(shown.getString("Name"))) t.setString("TrainName", train.value());
                if (build) t.setBoolean("Assembly", true);
            });
        }
        @Override public void onGuiClosed() { super.onGuiClosed(); if (!building && !tile.isInvalid()) save(false); }
        @Override protected void keyTyped(char c, int k) throws IOException { if ((k == Keyboard.KEY_RETURN || k == Keyboard.KEY_NUMPADENTER) && p.typing()) { name.field.setFocused(false); train.field.setFocused(false); return; } super.keyTyped(c, k); }

        private static int wide(int n) { return n < 0 ? 19 : n < 3 ? 7 : n < 9 ? 13 : 19; }
        private static int from(int n) { return n == -1 ? 62 : n == -2 ? 0 : n < 3 ? 34 : n < 9 ? 20 : 42; }
        private int length() { int r = 19; int[] c = shown.getIntArray("Cars"); for (int i = 1; i < c.length; i++) r += wide(c[i]) + 1; return r; }
        private int middle() { int l = length(); return w / 2 - l / 2 - (l > 130 ? l - 130 : 0); }
        @Override
        public void updateScreen() {
            super.updateScreen();
            atBefore = at;
            if (shown == null) {
                leaving = 0;
                if (tile.imminent == null) return;
                shown = tile.trainInfo.copy();
                who = tile.imminent;
                train = null;
                float f = tile.present ? 0 : shown.getInteger("Far") / 15f;
                at = atBefore = middle() - (middle() + 5) * f;
                again();
                return;
            }
            int m = middle();
            if (leaving > 0) {
                float f = 1 - leaving / 80f;
                at = m + f * f * f * (w - m + 5);
                if (--leaving == 0) { shown = null; train = null; again(); }
                return;
            }
            if (!Objects.equals(who, tile.imminent)) { leaving = 80; return; }
            at = m - (m + length()) * (tile.present ? 0 : tile.trainInfo.getInteger("Far") / 30f);
            for (Panel.Spot s : p.spots) if (s instanceof Panel.Icon && ((Panel.Icon) s).icon == VIEW) ((Panel.Icon) s).enabled = tile.hasSchedule;
        }
        private int centre(String s, int most) { return w / 2 - (Math.min(fontRenderer.getStringWidth(s), most) + 10) / 2; }
        @Override
        protected void behind(int mx, int my, float partial) {
            p.sheet(SHEET2, 0, 0, 0, 111, 200, 127);
            name.dx = centre(name.value(), 180);
            if (!name.field.isFocused()) p.sheet(SHEET2, name.dx + fontRenderer.getStringWidth(name.value()) + 5, 1, 0, 239, 13, 13);
            p.stack(new ItemStack(com.electrifiedded.create.decor.AllDecor.DOORS.get(1)), p.left + 14, p.top + 103);
            fontRenderer.drawStringWithShadow(I18n.format(doors.key() + ".short"), p.left + 40, p.top + 106, 0xFFFFFF);
            if (shown == null) { p.middle(Panel.tr("station.idle"), 97, 47, 0x7A7A7A); wide(84, 65, 14, straight(), mx, my); return; }
            float x = atBefore + (at - atBefore) * partial;
            int v = shown.getString("Icon").endsWith("electric") ? 216 : shown.getString("Icon").endsWith("modern") ? 227 : 205, off = 0;
            int[] c = shown.getIntArray("Cars");
            mc.getTextureManager().bindTexture(BUILD);
            GlStateManager.enableBlend();
            for (int i = c.length - 1; i >= 0; i--) {
                int n = i == 0 ? -1 : c[tile.trainBack ? c.length - i - 1 : i];
                GlStateManager.color(1, 1, 1, MathHelper.clamp(Math.min((x + off - 10) / 30, (w - 40 - x - off) / 30), 0, 1));
                if (x + off > 0 && x + off < w - 20) drawTexturedModalRect(p.left + x + off, p.top + 20f, 2 + from(n), v, wide(n), 10);
                off += wide(n) + (i == 0 ? 0 : 1);
            }
            GlStateManager.color(1, 1, 1, 1);
            p.sheet(BUILD, 21, 42, 1, 179, 150, 18);
            for (int i = 60; i < 86; i++) p.sheet(BUILD, 21, i, 1, 198, 150, 1);
            p.sheet(BUILD, 21, 86, 1, 200, 150, 4);
            p.sheet(BUILD, (int) MathHelper.clamp(x + off - 13, 25, 159), 38, 152, 179, 8, 6);
            train.dx = Math.max(2, centre(train.value(), 125) - 23);
            if (!train.field.isFocused()) p.sheet(SHEET2, Math.min(23 + train.dx + fontRenderer.getStringWidth(train.value()) + 5, 156), 44, 89, 239, 13, 13);
            wide(94, 65, 39, canTake(), mx, my);
            p.large(new ItemStack(AllTrains.STATION), w + 4, h - 60, 4);
        }
    }

    /** a station where a train is built */
    private static final class Building extends Wide {
        private int age;
        Building(Station.Tile t) { super(t, 178); }
        @Override
        protected void parts() {
            p.icon(w - 33, h - 24, CLOSE, this::close).tip(Panel.tr("station.close"));
            p.area(94, h - 24, 26, 18, b -> { if (tile.bogeys > 0) send(t -> t.setBoolean("Assemble", true)); }).tip(Panel.tr("station.assemble_train"));
            p.icon(73, h - 24, DISABLE, () -> { send(t -> t.setBoolean("Assembly", false)); back(); }).tip(Panel.tr("station.cancel"));
        }
        private void back() { mc.displayGuiScreen(new Stop(tile)); }
        @Override public void updateScreen() { super.updateScreen(); if (++age > 20 && !tile.isAssembling()) back(); }
        @Override
        protected void behind(int mx, int my, float partial) {
            p.sheet(BUILD, 0, 0, 0, 0, 200, 178);
            p.middle(Panel.tr("station.assembly_title"), w / 2, 4, 0x0E2233);
            wide(94, h - 24, 64, tile.bogeys > 0, mx, my);
            p.large(new ItemStack(AllTrains.STATION), w + 4, h - 60, 4);
            if (tile.problem != null) {
                p.middle(Panel.tr("station.failed"), 97, 47, 0x775B5B);
                int y = 67;
                if (tile.problemAt != -1) { fontRenderer.drawString(Panel.tr("station.carriage_number", tile.problemAt), p.left + 30, p.top + y, 0x7A7A7A); y += 10; }
                String s = AssemblyException.text(tile.problem);
                words(s, 30, y, 134, 0x775B5B);
                words(Panel.tr("station.retry"), 30, y + fontRenderer.listFormattedStringToWidth(s, 134).size() * 9 + 5, 134, 0x7A7A7A);
                return;
            }
            p.middle(Panel.tr(tile.bogeys == 0 ? "station.no_bogeys" : tile.bogeys == 1 ? "station.one_bogey" : "station.more_bogeys", tile.bogeys), 97, 47, 0x7A7A7A);
            words(Panel.tr("station.how_to"), 28, 62, 134, 0x7A7A7A);
            words(Panel.tr("station.how_to_1"), 28, 94, 134, 0x7A7A7A);
            words(Panel.tr("station.how_to_2"), 28, 117, 138, 0x7A7A7A);
        }
    }

    // ---- schedules ----

    private static final String[] EVERY = {"every_24", "every_12", "every_6", "every_4", "every_3", "every_2", "every_1", "every_0_45", "every_0_30", "every_0_15"}, OPS = {"greater", "less", "equal"}, SIGNS = {">", "<", "="}, UNITS = {"t", "s", "min"}, UNIT_KEYS = {"ticks", "seconds", "minutes"};
    private static String clock(int h, int m, boolean two) {
        int k = h % 12 == 0 ? 12 : h % 12;
        return Panel.tr("schedule.condition.time_of_day.digital_format", two && k < 10 ? "0" + k : "" + k, two && h < 10 ? "0" + h : "" + h, m < 10 ? "0" + m : "" + m, Panel.tr("generic.daytime." + (h > 11 ? "pm" : "am")));
    }
    private static ItemStack picture(Schedule.Step s) {
        switch (s.id) {
            case "destination": return new ItemStack(AllTrains.STATION);
            case "package_delivery": return new ItemStack(AllContent.POSTBOXES.get(EnumDyeColor.WHITE));
            case "package_retrieval": return Box.plain();
            case "rename": return new ItemStack(Items.NAME_TAG);
            case "throttle": return new ItemStack(AllTrains.CONTROLS);
            case "time_of_day": return new ItemStack(Items.CLOCK);
            case "redstone_link": return new ItemStack(AllContent.REDSTONE_LINK);
            case "player_count": return new ItemStack(com.electrifiedded.create.decor.AllDecor.SEATS.get(4));
            case "item_threshold": return s.item(0);
            case "fluid_threshold": return s.item(0);
            default: return ItemStack.EMPTY;
        }
    }
    private static String summary(Schedule.Step s) {
        String c = "schedule.condition.";
        switch (s.id) {
            case "destination": case "rename": return s.text();
            case "package_delivery": case "package_retrieval": return Panel.tr("schedule.instruction." + s.id);
            case "throttle": return s.num("Value") + "%";
            case "delay": case "idle": return Panel.tr(c + s.id + "_short", s.num("Value") + UNITS[MathHelper.clamp(s.num("TimeUnit"), 0, 2)]);
            case "time_of_day": return clock(s.num("Hour"), s.num("Minute"), false);
            case "redstone_link": return Panel.tr(c + "redstone_link_" + (s.num("Inverted") != 0 ? "off" : "on"));
            case "player_count": return Panel.tr(c + "player_count.summary" + (s.num("Count") == 1 ? "" : "_plural"), s.num("Count"));
            case "item_threshold": return SIGNS[s.num("Operator") % 3] + " " + s.threshold() + (s.num("Measure") != 0 ? "\u25A4" : "");
            case "fluid_threshold": return SIGNS[s.num("Operator") % 3] + " " + s.threshold() + "b";
            default: return Panel.tr(c + s.id);
        }
    }
    private static List<String> title(Schedule.Step s) {
        String c = "schedule.condition.", i = "schedule.instruction." + s.id, gold = TextFormatting.GOLD.toString(), aqua = TextFormatting.DARK_AQUA.toString();
        switch (s.id) {
            case "destination": case "rename": return Arrays.asList(gold + Panel.tr(i + ".summary"), Panel.tr("generic.in_quotes", s.text()));
            case "package_delivery": return Arrays.asList(gold + Panel.tr(i + ".summary"), Panel.soft(Panel.tr(i + ".summary_1")), Panel.soft(Panel.tr(i + ".summary_2")));
            case "package_retrieval": return Arrays.asList(gold + Panel.tr(i + ".summary"), Panel.tr("generic.in_quotes", s.text()), Panel.soft(Panel.tr(i + ".summary_1")), Panel.soft(Panel.tr(i + ".summary_2")));
            case "throttle": return Collections.singletonList(gold + Panel.tr(i + ".summary", TextFormatting.WHITE + summary(s)));
            case "delay": case "idle": return Arrays.asList(Panel.tr(c + s.id), aqua + Panel.tr(c + "for_x_time", s.num("Value") + " " + Panel.tr("generic.unit." + UNIT_KEYS[MathHelper.clamp(s.num("TimeUnit"), 0, 2)])));
            case "time_of_day": return Arrays.asList(Panel.tr(c + "time_of_day.scheduled", ""), aqua + clock(s.num("Hour"), s.num("Minute"), false) + TextFormatting.DARK_GRAY + " -> " + TextFormatting.GRAY + Panel.tr(c + "time_of_day.rotation." + EVERY[s.num("Rotation") % 10]));
            case "redstone_link": return Arrays.asList(Panel.tr(c + "redstone_link.frequency_" + (s.num("Inverted") != 0 ? "unpowered" : "powered")), Panel.soft(" #1 ") + aqua + s.item(0).getDisplayName(), Panel.soft(" #2 ") + aqua + s.item(1).getDisplayName());
            case "player_count": return Collections.singletonList(Panel.tr(c + "player_count.seated", aqua + summary(s)));
            case "item_threshold": case "fluid_threshold":
                ItemStack k = s.item(0);
                return Arrays.asList(Panel.tr(c + "threshold.train_holds", Panel.tr(c + "threshold." + OPS[s.num("Operator") % 3])), aqua + Panel.tr(c + "threshold.x_units_of_item", s.threshold(), Panel.tr(c + "threshold." + (s.id.startsWith("fluid") ? "buckets" : s.num("Measure") != 0 ? "stacks" : "items")),
                        k.isEmpty() ? Panel.tr(c + "threshold.anything") : k.getItem() instanceof com.electrifiedded.archaiclib.modern.filter.ItemFilter ? Panel.tr(c + "threshold.matching_content") : k.getDisplayName()));
            default: return Collections.singletonList(Panel.tr(c + s.id));
        }
    }
    private static int slots(Schedule.Step s) { return s.id.equals("redstone_link") ? 2 : s.id.endsWith("_threshold") ? 1 : 0; }

    private static final class Plan extends PanelMenuGui {
        private static final int CARD = 195, HEAD = 22;
        private final ScheduleItem.Menu menu;
        private final Schedule plan;
        private final int[][] home = new int[36][];
        private float scroll, scrollBefore;
        private int scrollTo;
        /** columns that are scrolled away, by entry */
        private final Map<Schedule.Entry, float[]> aside = new IdentityHashMap<>();
        @Nullable private Schedule.Step edit;
        private boolean instruction, deletes;
        private java.util.function.Consumer<Schedule.Step> done;
        @Nullable private Panel.Text line;

        Plan(ScheduleItem.Menu m) {
            super(m, 256, 226);
            menu = m;
            Schedule s = Schedule.of(m.player.getHeldItemMainhand());
            plan = s == null ? new Schedule() : s;
            for (int i = 0; i < 36; i++) home[i] = new int[]{m.getSlot(i).xPos, m.getSlot(i).yPos};
            CreateNet.toServer("station_names", new NBTTagCompound());
        }
        @Override
        protected void parts() {
            for (int i = 0; i < 36; i++) { Slot s = menu.getSlot(i); s.xPos = edit == null ? -9999 : home[i][0]; s.yPos = edit == null ? -9999 : home[i][1]; }
            menu.show(edit == null ? 0 : slots(edit));
            line = null;
            if (edit != null) { editor(); return; }
            p.icon(xSize - 42, ySize - 30, Panel.CONFIRM, () -> mc.player.closeScreen());
            Panel.Icon loop = p.icon(21, 196, REFRESH, () -> { plan.cyclic = !plan.cyclic; again(); });
            loop.lit = plan.cyclic;
            loop.tip(Panel.tr("schedule.loop"), plan.cyclic ? TextFormatting.DARK_GREEN + Panel.tr("gui.schematicannon.optionEnabled") : TextFormatting.RED + Panel.tr("gui.schematicannon.optionDisabled"), Panel.soft(Panel.tr("schedule.loop1")), Panel.soft(Panel.tr("schedule.loop2")));
            Panel.Icon first = p.icon(45, 196, FIRST, () -> { plan.progress = 0; again(); });
            first.enabled = plan.progress > 0;
            first.tip(Panel.tr("schedule.reset"));
            Panel.Icon next = p.icon(63, 196, SKIP, () -> { plan.progress = (plan.progress + 1) % plan.entries.size(); again(); });
            next.enabled = plan.entries.size() > 1;
            next.tip(Panel.tr("schedule.skip"));
        }

        // ---- one step ----

        private void open(Schedule.Step s, boolean to, boolean delete, java.util.function.Consumer<Schedule.Step> then) {
            edit = s.copy();
            instruction = to;
            deletes = delete;
            done = then;
            for (int i = 0; i < 2; i++) menu.shown.setStackInSlot(i, edit.item(i));
            again();
        }
        private void finish(boolean keep) {
            Schedule.Step s = edit;
            for (int i = 0; i < slots(s); i++) s.item(i, menu.shown.getStackInSlot(i));
            edit = null;
            done.accept(keep ? s : null);
            plan.progress = MathHelper.clamp(plan.progress, 0, Math.max(0, plan.entries.size() - 1));
            again();
        }
        private Panel.Dial number(int x, int w, int min, int max, String k, java.util.function.IntFunction<String> text) {
            Schedule.Step s = edit;
            s.data.setInteger(k, MathHelper.clamp(s.num(k), min, max));
            return p.number(77 + x, 88, w, 18, min, max, s.num(k), text).calling(i -> s.data.setInteger(k, i));
        }
        private Panel.Dial choice(int x, int w, String k, List<String> of) {
            Schedule.Step s = edit;
            s.data.setInteger(k, MathHelper.clamp(s.num(k), 0, of.size() - 1));
            return p.choice(77 + x, 88, w, 18, of, s.num(k)).calling(i -> s.data.setInteger(k, i));
        }
        private static List<String> texts(String pre, String... k) { List<String> l = new ArrayList<>(); for (String s : k) l.add(Panel.tr(pre + s)); return l; }
        private void editor() {
            String[] kinds = instruction ? Schedule.INSTRUCTIONS : Schedule.CONDITIONS;
            p.choice(56, 65, 143, 16, texts(instruction ? "schedule.instruction." : "schedule.condition.", kinds), Arrays.asList(kinds).indexOf(edit.id)).titled(Panel.tr(instruction ? "schedule.instruction_type" : "schedule.condition_type"))
                    .calling(i -> { if (kinds[i].equals(edit.id)) return; edit = Schedule.Step.of(kinds[i]); for (int k = 0; k < 2; k++) menu.shown.setStackInSlot(k, ItemStack.EMPTY); again(); });
            p.icon(224, 87, Panel.CONFIRM, () -> finish(true));
            if (deletes) p.icon(11, 87, Panel.TRASH, () -> finish(false));
            String c = "schedule.condition.";
            Schedule.Step s = edit;
            switch (s.id) {
                case "destination": case "rename": case "package_retrieval":
                    line = p.text(77, 88, 121, 18, 5, 5, s.id.equals("package_retrieval") ? 50 : 60, s.text()).calling(v -> s.data.setString("Text", v));
                    line.field.setFocused(true);
                    break;
                case "throttle": s.data.setInteger("Value", MathHelper.clamp(s.num("Value") / 5, 1, 20) * 5); p.number(77, 88, 50, 18, 1, 20, s.num("Value") / 5, i -> i * 5 + "%").titled(Panel.tr("schedule.instruction.throttle_edit_box")).calling(i -> s.data.setInteger("Value", i * 5)); break;
                case "delay": case "idle":
                    number(0, 31, 0, 120, "Value", String::valueOf).titled(Panel.tr("generic.duration")).big = 15;
                    choice(36, 85, "TimeUnit", texts("generic.unit.", UNIT_KEYS)).titled(Panel.tr("generic.timeUnit"));
                    break;
                case "time_of_day": {
                    Panel.Dial h = number(0, 16, 0, 23, "Hour", i -> clock(i, s.num("Minute"), true)).titled(Panel.tr("generic.daytime.hour")), m = number(18, 34, 0, 59, "Minute", String::valueOf).titled(Panel.tr("generic.daytime.minute"));
                    h.big = 6; m.big = 15;
                    h.tx = m.tx = -200;
                    choice(52, 69, "Rotation", texts(c + "time_of_day.rotation.", EVERY)).titled(Panel.tr(c + "time_of_day.rotation"));
                    break;
                }
                case "redstone_link": choice(20, 101, "Inverted", texts(c + "redstone_link.", "powered", "unpowered")).titled(Panel.tr(c + "redstone_link.frequency_state")); break;
                case "player_count":
                    number(0, 31, 0, 20, "Count", String::valueOf).titled(Panel.tr(c + "player_count.players")).big = 5;
                    choice(36, 85, "Exact", texts(c + "player_count.", "exactly", "or_above")).titled(Panel.tr(c + "player_count.condition"));
                    break;
                case "item_threshold": case "fluid_threshold": {
                    Panel.Dial o = choice(0, 24, "Operator", texts(c + "threshold.", OPS)).titled(Panel.tr(c + "threshold.train_holds", ""));
                    o.tx = -200;
                    p.text(106, 88, 41, 18, 5, 5, 6, s.data.getString("Threshold")).calling(v -> { StringBuilder b = new StringBuilder(); for (char k : v.toCharArray()) if (k >= '0' && k <= '9') b.append(k); s.data.setString("Threshold", b.length() == 0 ? "0" : b.toString()); });
                    choice(71, 50, "Measure", s.id.startsWith("item") ? texts(c + "threshold.", "items", "stacks") : texts(c + "threshold.", "buckets")).titled(s.id.startsWith("item") ? Panel.tr(c + "threshold.item_measure") : "");
                    break;
                }
                default:
            }
        }
        private List<String> about(int slot) {
            String i = "schedule.instruction.", c = "schedule.condition.threshold.";
            List<String> l = new ArrayList<>();
            String dark = TextFormatting.DARK_GRAY.toString();
            switch (edit.id) {
                case "destination": case "package_retrieval": { String k = i + (edit.id.equals("destination") ? "filter_edit_box" : "address_filter_edit_box"); l.add(Panel.tr(k)); l.add(Panel.soft(Panel.tr(k + "_1"))); l.add(dark + Panel.tr(k + "_2")); l.add(dark + Panel.tr(k + "_3")); break; }
                case "rename": l.add(Panel.tr(i + "name_edit_box")); l.add(Panel.soft(Panel.tr(i + "name_edit_box_1"))); l.add(dark + Panel.tr(i + "name_edit_box_2")); break;
                case "throttle": l.add(Panel.tr(i + "throttle_edit_box")); l.add(Panel.soft(Panel.tr(i + "throttle_edit_box_1"))); break;
                case "delay": case "idle": l.add(Panel.tr("generic.duration")); break;
                case "redstone_link": l.add(TextFormatting.RED + Panel.tr(slot == 0 ? "logistics.firstFrequency" : "logistics.secondFrequency")); break;
                case "item_threshold": case "fluid_threshold": l.add(Panel.tr(c + "place_item")); l.add(Panel.soft(Panel.tr(c + "place_item_2"))); l.add(Panel.soft(Panel.tr(c + "place_item_3"))); break;
                default:
            }
            return l;
        }
        private List<String> offers() {
            if (edit == null || line == null || !edit.id.equals("destination") || !line.field.isFocused()) return Collections.emptyList();
            List<String> l = new ArrayList<>();
            String s = line.value().toLowerCase(Locale.ROOT);
            for (String n : NAMES) if (n.toLowerCase(Locale.ROOT).contains(s) && !n.equals(line.value()) && l.size() < 7) l.add(n);
            return l;
        }
        private void field(int x, int w, boolean first) {
            for (int i = 0; i < w; i++) p.sheet(LINK, 77 + x + i, 87, 3, 163, 1, 18);
            if (first) p.sheet(LINK, 74 + x, 87, 8, 163, 5, 18); else p.sheet(LINK, 77 + x, 87, 0, 163, 2, 18);
            p.sheet(LINK, 75 + x + w, 87, 5, 163, 2, 18);
        }

        // ---- the list ----

        private static int rows(Schedule.Entry e) { int r = 0; for (List<Schedule.Step> l : e.waits) r = Math.max(r, l.size()); return r; }
        private static int height(Schedule.Entry e) { return HEAD + (e.to.waits() ? 24 + rows(e) * 18 : 4); }
        private int size(int least, Schedule.Step s) { return Math.max(fontRenderer.getStringWidth(summary(s)) + (picture(s).isEmpty() ? 0 : 20) + 16, least); }
        private int column(List<Schedule.Step> l) { int r = 0; for (Schedule.Step s : l) r = Math.max(r, size(32, s)); return r; }
        private boolean overflows(Schedule.Entry e) { int x = 26; for (List<Schedule.Step> l : e.waits) x += column(l) + 10; return x + 16 > CARD - 26; }
        private float[] shift(Schedule.Entry e) { return aside.computeIfAbsent(e, k -> new float[2]); }
        private float offset(Schedule.Entry e) { float r = 0, i = shift(e)[0]; for (List<Schedule.Step> l : e.waits) { float f = Math.min(1, i); r += (column(l) + 10) * f; i -= f; } return r; }

        private void tall(int x, int y, int w, int h, int u, int v, int tw, int th) {
            mc.getTextureManager().bindTexture(SHEET);
            GlStateManager.color(1, 1, 1, 1);
            drawScaledCustomSizeModalRect(guiLeft + x, guiTop + y, u, v, tw, th, w, h, 256, 256);
        }
        private void cut(int x, int y, int w, int h) {
            int s = new ScaledResolution(mc).getScaleFactor();
            org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
            org.lwjgl.opengl.GL11.glScissor((guiLeft + x) * s, mc.displayHeight - (guiTop + y + h) * s, Math.max(0, w) * s, Math.max(0, h) * s);
        }
        private void input(Schedule.Step s, int x, int y, boolean clean, int least) {
            ItemStack i = picture(s);
            int w = Math.min(size(least, s), 150);
            tall(x, y, w, 16, 123, 239, 1, 16);
            if (clean) p.sheet(SHEET, x, y, 147, 239, 2, 16); else p.sheet(SHEET, x - 3, y, 116, 239, 6, 16);
            p.sheet(SHEET, x + w - 2, y, 144, 239, 2, 16);
            if (!i.isEmpty()) { p.sheet(SHEET, x + 3, y, 125, 239, 18, 16); p.stack(i, guiLeft + x + 4, guiTop + y); }
            fontRenderer.drawStringWithShadow(fontRenderer.trimStringToWidth(summary(s), 120), guiLeft + x + (i.isEmpty() ? 8 : 28), guiTop + y + 4, 0xF2F2EE);
        }
        private void list(float partial) {
            tall(33, 16, 3, 173, 5, 235, 3, 1);
            int y = 25 - Math.round(scrollBefore + (scroll - scrollBefore) * partial);
            cut(16, 16, 220, 173);
            if (plan.entries.isEmpty() || y + 10 > 16) tall(33, 16, 3, Math.max(1, y - 6), 5, 237, 3, 1);
            for (int i = 0; i <= plan.entries.size(); i++) {
                if (i == plan.entries.size()) {
                    if (i > 0) y += 9;
                    p.sheet(SHEET, 29, y, 34, 239, 11, 16);
                    p.sheet(SHEET, 43, y, 79, 239, 16, 16);
                    break;
                }
                Schedule.Entry e = plan.entries.get(i);
                int h = height(e);
                if (y < 200 && y + h > 0) {
                    boolean w = e.to.waits();
                    int l = 25;
                    tall(l, y + 1, CARD, h - 2, 7, 233, 1, 1);
                    tall(l + 1, y, CARD - 2, h, 7, 233, 1, 1);
                    tall(l + 1, y + 1, CARD - 2, h - 2, 5, 233, 1, 1);
                    tall(l + 2, y + 2, CARD - 4, h - 4, 6, 233, 1, 1);
                    tall(l + 2, y + 2, CARD - 4, HEAD, w ? 7 : 6, 233, 1, 1);
                    p.sheet(SHEET, l + CARD - 14, y + 2, 51, 243, 12, 12);
                    p.sheet(SHEET, l + CARD - 14, y + h - 14, 65, 243, 12, 12);
                    if (i > 0) p.sheet(SHEET, l + CARD, y + HEAD - 14, 51, 230, 12, 12);
                    if (i < plan.entries.size() - 1) p.sheet(SHEET, l + CARD, y + HEAD, 65, 230, 12, 12);
                    tall(l + 8, y, 3, h + 10, 5, 237, 3, 1);
                    p.sheet(SHEET, l + 4, y + 6, w ? 12 : 209, 239, 11, 16);
                    if (w) p.sheet(SHEET, l + 4, y + 28, 1, 239, 11, 16);
                    input(e.to, l + 26, y + 5, false, 100);
                    if (w) {
                        int from = Math.max(16, y + 24), to = Math.min(189, y + h - 2);
                        cut(43, from, 161, to - from);
                        int x = l + 26 - Math.round(offset(e));
                        for (List<Schedule.Step> c : e.waits) {
                            int m = column(c);
                            for (int k = 0; k < c.size(); k++) input(c.get(k), x, y + 29 + k * 18, k != 0, m);
                            p.sheet(SHEET, x + (m - 10) / 2, y + 29 + c.size() * 18, 150, 245, 10, 10);
                            x += m + 10;
                        }
                        p.sheet(SHEET, x - 3, y + 29, 96, 239, 19, 16);
                        cut(16, 16, 220, 173);
                        if (overflows(e)) {
                            int c = (h - 8 + HEAD) / 2;
                            float at = shift(e)[1];
                            if (at > 0) p.sheet(SHEET, 40, y + c, 161, 247, 4, 8);
                            if (at < e.waits.size() - 1) p.sheet(SHEET, 203, y + c, 166, 247, 4, 8);
                        }
                    }
                }
                if (i == plan.progress) {
                    int a = MathHelper.clamp(y + 4, 18, 170);
                    org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
                    if (a == y + 4) p.sheet(SHEET, 0, a, 185, 239, 21, 16); else p.sheet(SHEET, 0, a, 171, 239, 13, 16);
                    cut(16, 16, 220, 173);
                }
                y += h;
                if (i + 1 < plan.entries.size()) { p.sheet(SHEET, 29, y - 3, 23, 239, 11, 16); y += 10; }
            }
            org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
            GlStateManager.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT);
            drawGradientRect(guiLeft + 16, guiTop + 16, guiLeft + 236, guiTop + 26, 0x77000000, 0);
            drawGradientRect(guiLeft + 16, guiTop + 179, guiLeft + 236, guiTop + 189, 0, 0x77000000);
            GlStateManager.color(1, 1, 1, 1);
        }
        private static List<String> tip(String k) { return Collections.singletonList(Panel.tr("gui.schedule." + k)); }
        /** what is at this place; a click does it, -1 only asks for its tooltip */
        @Nullable
        private List<String> act(int mx, int my, int click) {
            if (edit != null) return null;
            int x = mx - guiLeft - 25, y = my - guiTop - 25;
            if (x < 0 || x >= 205 || y < -9 || y >= 164) return null;
            y += Math.round(scroll);
            List<Schedule.Entry> l = plan.entries;
            for (int i = 0; i < l.size(); i++) {
                Schedule.Entry e = l.get(i);
                int at = i, h = height(e);
                if (y >= h + 5) { y -= h + 10; if (y < 0) return null; continue; }
                if (x > 25 && x <= 25 + size(100, e.to) && y > 4 && y <= 20) {
                    List<String> r = new ArrayList<>(title(e.to));
                    r.add("");
                    r.add(Panel.hint("gui.schedule.lmb_edit"));
                    if (click == 0) open(e.to, true, false, s -> { if (s != null) { e.to = s; if (s.waits() && e.waits.isEmpty()) e.waits.add(new ArrayList<>(Collections.singletonList(Schedule.Step.of("delay")))); } });
                    return r;
                }
                if (x > 180 && x <= 192) {
                    if (y > 0 && y <= 14) { if (click == 0) { l.remove(at); changed(); } return tip("remove_entry"); }
                    if (y > h - 14) { if (click == 0) { l.add(at, e.copy()); changed(); } return tip("duplicate"); }
                }
                if (x > 194) {
                    if (y > 7 && y <= 20 && i > 0) { if (click == 0) { l.remove(at); l.add(at - 1, e); changed(); } return tip("move_up"); }
                    if (y > 20 && y <= 33 && i < l.size() - 1) { if (click == 0) { l.remove(at); l.add(at + 1, e); changed(); } return tip("move_down"); }
                }
                if (!e.to.waits()) return null;
                int c = (h - 8 + HEAD) / 2;
                float[] s = shift(e);
                if (y > c - 1 && y <= c + 7 && overflows(e)) {
                    if (x > 12 && x <= 19 && s[1] > 0) { if (click == 0) s[1]--; return Collections.emptyList(); }
                    if (x > 177 && x <= 184 && s[1] < e.waits.size() - 1) { if (click == 0) s[1]++; return Collections.emptyList(); }
                }
                x -= 18;
                y -= 28;
                if (x < 0 || y < 0 || x > 160) return null;
                x += Math.round(offset(e)) - 8;
                for (List<Schedule.Step> k : e.waits) {
                    if (x < 0) return null;
                    int w = column(k);
                    if (x >= w) { x -= w + 10; continue; }
                    int row = y / 18;
                    if (row < k.size()) {
                        boolean can = k.size() > 1 || e.waits.size() > 1;
                        List<String> r = new ArrayList<>();
                        r.add(Panel.soft(Panel.tr("schedule.condition_type")));
                        r.addAll(title(k.get(row)));
                        r.add("");
                        r.add(Panel.hint("gui.schedule.lmb_edit"));
                        if (can) r.add(Panel.hint("gui.schedule.rmb_remove"));
                        if (can && click == 1) { k.remove(row); if (k.isEmpty()) e.waits.remove(k); }
                        if (click == 0) open(k.get(row), false, can, n -> { if (n != null) k.set(row, n); else { k.remove(row); if (k.isEmpty()) e.waits.removeIf(q -> q == k); } });
                        return r;
                    }
                    if (y > 18 * k.size() && y <= 18 * k.size() + 10 && x >= w / 2 - 5 && x < w / 2 + 5) {
                        if (click == 0) open(Schedule.Step.of("delay"), false, true, n -> { if (n != null) k.add(n); });
                        return tip("add_condition");
                    }
                    return null;
                }
                if (x < 0 || x > 15 || y > 20) return null;
                if (click == 0) open(Schedule.Step.of("delay"), false, true, n -> { if (n != null) e.waits.add(new ArrayList<>(Collections.singletonList(n))); });
                return tip("alternative_condition");
            }
            if (!l.isEmpty()) y += 1;
            if (x < 18 || x > 33 || y < -2 || y > 16) return null;
            if (click == 0) open(Schedule.Step.of("destination"), true, true, n -> { if (n == null) return; Schedule.Entry e = new Schedule.Entry(n); if (n.waits()) e.waits.add(new ArrayList<>(Collections.singletonList(Schedule.Step.of("delay")))); plan.entries.add(e); });
            return tip("add_entry");
        }
        private void changed() { plan.progress = MathHelper.clamp(plan.progress, 0, Math.max(0, plan.entries.size() - 1)); again(); }

        // ---- the screen ----

        @Override
        public void updateScreen() {
            super.updateScreen();
            scrollBefore = scroll;
            scroll += (scrollTo - scroll) * .7f;
            if (Math.abs(scrollTo - scroll) < .5f) scroll = scrollTo;
            for (float[] f : aside.values()) f[0] = Math.abs(f[1] - f[0]) < .02f ? f[1] : f[0] + (f[1] - f[0]) * .5f;
        }
        @Override
        protected void behind(int mx, int my, float partial) {
            p.sheet(SHEET, 0, 0, 0, 0, 256, 226);
            p.middle(new ItemStack(AllTrains.SCHEDULE).getDisplayName(), 124, 4, 0x505050);
            list(partial);
            p.large(mc.player.getHeldItemMainhand(), 256, 170, 3);
            if (edit == null) return;
            GlStateManager.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT);
            drawGradientRect(0, 0, width, height, 0xC0101010, 0xD0101010);
            GlStateManager.color(1, 1, 1, 1);
            p.sheet(SHEET2, -2, 40, 0, 0, 256, 89);
            inventory(38, 122);
            p.middle(Panel.tr(instruction ? "schedule.instruction.editor" : "schedule.condition.editor"), 124, 44, 0x505050);
            int n = slots(edit);
            for (int i = 0; i < n; i++) p.sheet(SHEET2, 53 + 20 * i, 87, 55, 47, 32, 18);
            if (n == 0) {
                ItemStack s = edit.id.equals("delay") || edit.id.equals("idle") ? new ItemStack(Items.REPEATER) : picture(edit);
                if (s.isEmpty()) p.sheet(SHEET2, 53, 87, 0, 91, 18, 18); else p.stack(s, guiLeft + 54, guiTop + 88);
            }
            if (edit.id.equals("time_of_day")) { field(0, 52, true); field(52, 69, false); fontRenderer.drawStringWithShadow(clock(edit.num("Hour"), edit.num("Minute"), true), guiLeft + 82, guiTop + 92, 0xFFFFFF); return; }
            boolean first = true;
            for (Panel.Spot s : p.spots) if (s.y == 88 && !(s instanceof Panel.Icon)) { field(s.x - 77, s.w, first); first = false; }
            if (edit.id.endsWith("_threshold")) fontRenderer.drawStringWithShadow(" " + SIGNS[edit.num("Operator") % 3], guiLeft + 82, guiTop + 92, 0xFFFFFF);
        }
        @Override
        protected void front(int mx, int my) {
            if (edit == null) { List<String> l = p.tooltip(mx, my).isEmpty() ? act(mx, my, -1) : null; if (l != null && !l.isEmpty()) drawHoveringText(l, mx, my); return; }
            List<String> o = offers();
            if (!o.isEmpty()) {
                GlStateManager.disableDepth();
                int y = guiTop + 86 - o.size() * 12;
                drawRect(guiLeft + 77, y, guiLeft + 198, guiTop + 86, 0xD0000000);
                for (int i = 0; i < o.size(); i++) fontRenderer.drawStringWithShadow(fontRenderer.trimStringToWidth(o.get(i), 116), guiLeft + 80, y + 2 + i * 12, mx >= guiLeft + 77 && mx < guiLeft + 198 && my >= y + i * 12 && my < y + i * 12 + 12 ? 0xFFFF00 : 0xFFFFFF);
                GlStateManager.enableDepth();
            }
            for (int i = 0; i < Math.max(1, slots(edit)); i++) {
                int x = guiLeft + 54 + 20 * i, y = guiTop + 88;
                if (mx < x || my < y || mx >= x + 18 || my >= y + 18 || slots(edit) > 0 && !menu.shown.getStackInSlot(i).isEmpty()) continue;
                List<String> l = about(i);
                if (!l.isEmpty()) drawHoveringText(l, mx, my);
            }
        }
        @Override
        protected void mouseClicked(int x, int y, int b) throws IOException {
            if (edit != null) {
                List<String> o = offers();
                int top = guiTop + 86 - o.size() * 12;
                if (!o.isEmpty() && x >= guiLeft + 77 && x < guiLeft + 198 && y >= top && y < guiTop + 86) { line.field.setText(o.get((y - top) / 12)); edit.data.setString("Text", line.value()); return; }
            } else if (act(x, y, b) != null) { mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1)); return; }
            super.mouseClicked(x, y, b);
        }
        @Override
        protected void keyTyped(char c, int k) throws IOException {
            if (edit != null) {
                if (k == Keyboard.KEY_RETURN || k == Keyboard.KEY_NUMPADENTER) { finish(true); return; }
                List<String> o = k == Keyboard.KEY_TAB ? offers() : Collections.emptyList();
                if (!o.isEmpty()) { line.field.setText(o.get(0)); edit.data.setString("Text", line.value()); return; }
                if (k == Keyboard.KEY_ESCAPE) { finish(!deletes); return; }
            }
            super.keyTyped(c, k);
        }
        @Override
        protected void scrolled(int mx, int my, int d) {
            if (edit != null) { p.wheel(mx, my, d); return; }
            if (isShiftKeyDown()) {
                int y = my - guiTop - 25 + Math.round(scroll);
                for (Schedule.Entry e : plan.entries) {
                    int h = height(e);
                    if (y >= h) { y -= h + 10; continue; }
                    float[] s = shift(e);
                    if (y >= 24 && e.to.waits() && overflows(e)) s[1] = MathHelper.clamp(s[1] - d, 0, e.waits.size() - 1);
                    return;
                }
                return;
            }
            int most = 40 - 173;
            for (Schedule.Entry e : plan.entries) most += height(e) + 10;
            scrollTo = MathHelper.clamp(scrollTo - d * 12, 0, Math.max(0, most));
        }
        @Override
        public void onGuiClosed() {
            if (edit != null) finish(!deletes);
            NBTTagCompound t = new NBTTagCompound();
            t.setTag("Schedule", plan.write());
            MenuMessages.send(menu.windowId, t);
            super.onGuiClosed();
        }
    }
}
