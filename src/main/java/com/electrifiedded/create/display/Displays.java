/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.display;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.display.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

import com.electrifiedded.archaiclib.modern.display.DisplaySource.*;
import com.electrifiedded.archaiclib.modern.logistics.IItemCarrier;
import com.electrifiedded.create.contraption.BlockElevator;
import com.electrifiedded.create.fluids.TileTank;
import com.electrifiedded.create.kinetics.*;
import com.electrifiedded.create.redstone.*;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.*;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.items.IItemHandler;

/** What a display link can read, and the row of nixie tubes as its target. */
public final class Displays {
    private Displays() {}
    public static SoundEvent FLAPS;
    /** by metadata of the dye */
    public static final int[] INK = {0xEDEAE5, 0xEE9246, 0xF062B0, 0x69CED2, 0xE6D756, 0xA3DF55, 0xD5A8CB, 0x5D666F, 0x95969B, 0x3EABB4, 0x9F54AE, 0x5391E1, 0xAC855C, 0x208A46, 0xB13937, 0x45403B};

    static ITextComponent str(String s) { return new TextComponentString(s); }
    static ITextComponent tr(String k, Object... a) { return new TextComponentTranslation("create." + k, a); }
    private static Where tile(Class<?>... k) { return (w, p, s, t) -> { for (Class<?> c : k) if (c.isInstance(t)) return true; return false; }; }
    private static boolean is(Readout r, String key, int n) { return r.settings().getInteger(key) == n; }

    /** counts what passes; the config of the link holds the sum */
    private static class Passed extends Line {
        @Override protected String layout(Readout r) { return "Number"; }
        @Override protected ITextComponent line(Readout r) { return str(String.valueOf(r.settings().getInteger("Collected"))); }
        void got(BlockDisplayLink.Tile t, int n) { t.settings().setInteger("Collected", t.settings().getInteger("Collected") + n); t.transfer(); }
        @Override public int refreshTicks() { return 200; }
        @Override public void reset(Readout r) { r.settings().removeTag("Collected"); }
    }
    private static final class Rate extends Passed {
        private static final int POOL = 10;
        @Override
        protected ITextComponent line(Readout r) {
            NBTTagCompound c = r.settings();
            if (c.hasKey("Inactive")) return str("0");
            double rate = c.getFloat("Rate") * 20 * Math.pow(60, c.getInteger("Interval"));
            int since = (int) (r.readoutWorld().getTotalWorldTime() - c.getLong("LastReceived"));
            if (rate > 0 && since > 0 && since > c.getInteger("LastReceivedAmount") / (double) c.getFloat("Rate") * 2) c.setBoolean("Inactive", true);
            return str(KineticText.number(rate));
        }
        @Override
        void got(BlockDisplayLink.Tile t, int n) {
            NBTTagCompound c = t.settings();
            long now = t.getWorld().getTotalWorldTime();
            if (!c.hasKey("LastReceived")) { c.setLong("LastReceived", now); return; }
            NBTTagList l = c.getTagList("PrevRates", 5);
            if (l.tagCount() != POOL) { l = new NBTTagList(); for (int i = 0; i < POOL; i++) l.appendTag(new NBTTagFloat(-1)); }
            int at = c.getInteger("Index") % POOL, some = 0;
            l.set(at, new NBTTagFloat(n / (float) Math.max(1, now - c.getLong("LastReceived"))));
            float sum = 0;
            for (int i = 0; i < POOL; i++) if (l.getFloatAt(i) >= 0) { sum += l.getFloatAt(i); some++; }
            c.setFloat("Rate", some == 0 ? 0 : sum / some);
            c.removeTag("Inactive");
            c.setInteger("LastReceivedAmount", n);
            c.setLong("LastReceived", now);
            c.setInteger("Index", at + 1);
            c.setTag("PrevRates", l);
            t.transfer();
        }
        @Override public void options(Readout r, List<Option> l) { super.options(r, l); l.add(Option.choice(1, 0, 80, "Interval", "display_source.item_throughput.interval", "display_source.item_throughput.interval", "second", "minute", "hour")); }
        @Override public void reset(Readout r) { drop(r.settings(), "Rate", "PrevRates", "LastReceived", "Index", "Inactive", "LastReceivedAmount"); }
    }
    /** something went through a tunnel */
    public static void passed(World w, BlockPos p, int n) { if (!w.isRemote && n > 0) BlockDisplayLink.each(w, p, t -> ((Passed) t.source).got(t, n), "accumulate_items", "item_throughput"); }

    private static final class Deaths extends Scores {
        @Override public String nameKey() { return "player_deaths"; }
        @Override protected String objective(Readout r) { return "create_deaths"; }
        @Override protected boolean shortens(Readout r) { return false; }
        @Override
        protected List<Value> values(Readout r, int most) {
            Scoreboard b = r.readoutWorld().getScoreboard();
            ScoreObjective o = b.getObjective(objective(r));
            if (o == null) { o = b.addScoreObjective(objective(r), IScoreCriteria.DUMMY); o.setDisplayName("Player Deaths"); }
            for (EntityPlayerMP p : r.readoutWorld().getMinecraftServer().getPlayerList().getPlayers()) b.getOrCreateScore(p.getName(), o).setScorePoints(p.getStatFile().readStat(net.minecraft.stats.StatList.DEATHS));
            return super.values(r, most);
        }
        @Override public void options(Readout r, List<Option> l) {}
    }

    /** level, size, water and heat of a boiler */
    private static final class Boiler extends DisplaySource {
        @Override public String nameKey() { return "boiler_status"; }
        @Override
        public List<List<ITextComponent>> cells(Readout r) {
            ITextComponent a = tr("display_source.boiler.not_enough_space"), b = tr("display_source.boiler.for_boiler_status");
            if (r.rows() < 2) return Collections.singletonList(Arrays.asList(a, b));
            boolean flaps = r.onFlaps();
            if (r.rows() < 4 || flaps && r.columns() * FlapRow.MONO < 6 * FlapRow.MONO + 18 * FlapRow.WIDE) return Arrays.asList(Collections.singletonList(a), Collections.singletonList(b));
            TileTank t = r.source() instanceof TileTank ? ((TileTank) r.source()).body() : null;
            if (t == null) return Collections.emptyList();
            int[] v = t.boiler.levels(t);
            List<List<ITextComponent>> l = new ArrayList<>();
            l.add(Collections.singletonList(tr(flaps ? "boiler.status" : "boiler.status_short", tr(t.boiler.stateKey(t), v[3]))));
            String[] k = {"size", "water", "heat"};
            int low = Math.min(v[0], Math.min(v[1], v[2]));
            for (int i = 0; i < 3; i++) {
                StringBuilder s = new StringBuilder();
                for (int n = 0; n < v[i]; n++) s.append(!flaps ? '|' : n < low ? '\u2588' : '\u2592');
                l.add(flaps ? Arrays.asList(tr("boiler." + k[i]), str(s.toString())) : Collections.singletonList(str(s.toString())));
            }
            return l;
        }
        @Override
        public void lay(Readout r, FlapRow row, IntChars chars, int i) {
            if (i == 0 || chars.fit(0) * FlapRow.MONO < 6 * FlapRow.MONO + 18 * FlapRow.WIDE || r.rows() < 4) { super.lay(r, row, chars, i); return; }
            if (row.is("Boiler")) return;
            float label = 5 * FlapRow.MONO;
            row.set("Boiler", new FlapRow.Part(label, "alphabet", false, true).right(), new FlapRow.Part(chars.fit(1) * FlapRow.MONO - label, "pixel", false, false).wide());
        }
    }

    private static List<ItemStack> matching(Readout r) {
        List<ItemStack> l = new ArrayList<>();
        TileObserver t = r.source() instanceof TileObserver ? (TileObserver) r.source() : null;
        IItemHandler h = t == null ? null : Contents.items(t.watched(), t.watchedSide());
        if (h != null) for (int i = 0; i < h.getSlots(); i++) { ItemStack s = h.getStackInSlot(i); if (!s.isEmpty() && t.filter.test(s)) l.add(s); }
        return l;
    }
    private static List<FluidStack> fluids(Readout r) {
        List<FluidStack> l = new ArrayList<>();
        TileObserver t = r.source() instanceof TileObserver ? (TileObserver) r.source() : null;
        IFluidHandler h = t == null ? null : Contents.fluids(t.watched(), t.watchedSide());
        if (h != null) for (IFluidTankProperties p : h.getTankProperties()) if (p.getContents() != null && p.getContents().amount > 0 && t.filter.test(p.getContents())) l.add(p.getContents());
        return l;
    }
    private static String[] buckets(int mb, boolean shorten) { return shorten && mb >= 1000 ? new String[]{String.valueOf(Math.round(mb / 100f) / 10f), "B "} : new String[]{String.valueOf(mb), "mB"}; }

    private static final class FluidList extends Values {
        @Override protected boolean numberFirst() { return false; }
        @Override
        protected List<Value> values(Readout r, int most) {
            Map<Fluid, FluidStack> m = new LinkedHashMap<>();
            for (FluidStack f : fluids(r)) { FluidStack o = m.get(f.getFluid()); if (o == null) m.put(f.getFluid(), f.copy()); else o.amount += f.amount; }
            List<Value> l = new ArrayList<>();
            for (FluidStack f : m.values()) l.add(new Value(f.amount, new TextComponentTranslation(f.getUnlocalizedName())));
            l.sort(Comparator.comparingInt(v -> -v.number));
            return l.size() > most ? l.subList(0, most) : l;
        }
        @Override protected List<ITextComponent> parts(Readout r, Value v) { String[] b = buckets(v.number, shortens(r)); return Arrays.asList(str(b[0]), str(b[1] + " "), v.name.createCopy().appendText(" ")); }
        @Override
        public void lay(Readout r, FlapRow row, IntChars chars, int i) {
            int n = buckets(highest(), shortens(r))[0].length() + 2, all = chars.fit(1), num = Math.min(all, Math.max(3, n - 2));
            if (row.is("FluidList_" + n)) return;
            row.set("FluidList_" + n, new FlapRow.Part(FlapRow.MONO * num, "number", false, false).right(), new FlapRow.Part(FlapRow.MONO * 2, "fluid_units", true, true), new FlapRow.Part(FlapRow.MONO * Math.max(all - num - 2, 0), "alphabet", false, false));
        }
    }
    private static final class ItemList extends Values {
        @Override protected boolean numberFirst() { return true; }
        @Override
        protected List<Value> values(Readout r, int most) {
            List<ItemStack> kinds = new ArrayList<>();
            List<int[]> n = new ArrayList<>();
            next:
            for (ItemStack s : matching(r)) {
                for (int i = 0; i < kinds.size(); i++) if (net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(kinds.get(i), s)) { n.get(i)[0] += s.getCount(); continue next; }
                kinds.add(s);
                n.add(new int[]{s.getCount()});
            }
            List<Value> l = new ArrayList<>();
            for (int i = 0; i < kinds.size(); i++) l.add(new Value(n.get(i)[0], name(kinds.get(i))));
            l.sort(Comparator.comparingInt(v -> -v.number));
            return l.size() > most ? l.subList(0, most) : l;
        }
    }
    /** a name that the client translates */
    public static ITextComponent name(ItemStack s) { return s.hasDisplayName() ? str(s.getDisplayName()) : new TextComponentTranslation(s.getTranslationKey() + ".name"); }

    /** row of nixie tubes */
    private static final class Tubes extends DisplayTarget {
        private static List<BlockPos> row(Readout r) { IBlockState s = r.readoutWorld().getBlockState(r.targetSpot()); return s.getBlock() instanceof BlockNixieTube ? BlockNixieTube.row(r.readoutWorld(), r.targetSpot(), s) : Collections.emptyList(); }
        @Override protected boolean rowsAreOne() { return true; }
        @Override public int rows(Readout r) { return 1; }
        @Override public int columns(Readout r) { return row(r).size() * 2; }
        @Override
        public void accept(int line, List<List<ITextComponent>> text, Readout r, DisplaySource from) {
            if (text.isEmpty()) return;
            String s = join(text.get(0)).getUnformattedText();
            List<BlockPos> l = row(r);
            for (int i = 0; i < l.size(); i++) { TileEntity t = r.readoutWorld().getTileEntity(l.get(i)); if (t instanceof TileNixieTube) ((TileNixieTube) t).show(s, i); }
        }
        @Override
        public AxisAlignedBB bounds(World w, BlockPos p) {
            IBlockState s = w.getBlockState(p);
            AxisAlignedBB b = super.bounds(w, p);
            if (s.getBlock() instanceof BlockNixieTube) for (BlockPos o : BlockNixieTube.row(w, p, s)) b = b.union(super.bounds(w, o));
            return b;
        }
    }

    public static void init(ModernContent c) {
        FLAPS = c.sound("scroll_value");
        AllContent.DISPLAY_BOARD = c.block("display_board", new BlockBoard(ModernSpec.of(net.minecraft.block.material.Material.IRON, net.minecraft.block.SoundType.METAL).strength(3, 6).tool("pickaxe", 0).noOcclusion()));
        AllContent.DISPLAY_LINK = c.block("display_link", new BlockDisplayLink(ModernSpec.wood().noOcclusion()), b -> new BlockDisplayLink.Placer(b, "display_link", () -> CreateConfig.displayLinkRange));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(Board.class, new ResourceLocation(Reference.MOD_ID, "flap_display"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(BlockDisplayLink.Tile.class, new ResourceLocation(Reference.MOD_ID, "display_link"));
        com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.add(b -> b instanceof BlockBoard, s -> s.getBlock() instanceof BlockBoard, (w, p, on, held, side, hit) -> {
            for (EnumFacing f : com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.nearest(hit, on.getValue(ModernProps.FACING4).getAxis()))
                if (com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.free(w, p.offset(f))) return new com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.Spot(p.offset(f), on.getBlock().getDefaultState().withProperty(ModernProps.FACING4, on.getValue(ModernProps.FACING4)));
            return null;
        });

        DisplayTarget.add(t -> t instanceof Board, new Board.Target());
        DisplayTarget.add(t -> t instanceof TileNixieTube, new Tubes());

        DisplaySource.add("gauge_status", new DisplaySource.Values() {
            @Override protected boolean numberFirst() { return true; }
            @Override protected List<Value> values(Readout r, int max) {
                List<Value> l = new ArrayList<>();
                TileEntity t = r.readoutWorld().getTileEntity(r.readoutPos());
                if (t instanceof com.electrifiedded.create.packages.FactoryGauge.Partner) for (com.electrifiedded.create.packages.FactoryGauge.Spot s : ((com.electrifiedded.create.packages.FactoryGauge.Partner) t).gauges()) {
                    com.electrifiedded.create.packages.FactoryGauge.Panel p = s.in(r.readoutWorld());
                    if (p != null && !p.item.isEmpty() && l.size() < max) l.add(new Value(p.inStock, new TextComponentString((p.count == 0 ? " " : p.satisfied ? "\u2714" : p.coming > 0 ? "\u2191" : "\u25aa") + " " + p.item.getDisplayName())));
                }
                return l;
            }
        }, (w, p, s, t) -> t instanceof com.electrifiedded.create.packages.FactoryGauge.Tile);
        DisplaySource.add("death_count", new Deaths(), (w, p, s, t) -> s.getBlock() == Blocks.MOB_SPAWNER);
        DisplaySource.add("scoreboard", new Scores(), (w, p, s, t) -> s.getBlock() instanceof net.minecraft.block.BlockCommandBlock);
        DisplaySource.add("enchant_power", new Line() {
            @Override public String nameKey() { return "max_enchant_level"; }
            @Override protected String layout(Readout r) { return "Number"; }
            @Override
            protected ITextComponent line(Readout r) {
                World w = r.readoutWorld();
                BlockPos p = r.sourceSpot();
                float n = 0;
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0 || !w.isAirBlock(p.add(x, 0, z)) || !w.isAirBlock(p.add(x, 1, z))) continue;
                    for (int y = 0; y < 2; y++) {
                        n += net.minecraftforge.common.ForgeHooks.getEnchantPower(w, p.add(x * 2, y, z * 2));
                        if (x != 0 && z != 0) n += net.minecraftforge.common.ForgeHooks.getEnchantPower(w, p.add(x * 2, y, z)) + net.minecraftforge.common.ForgeHooks.getEnchantPower(w, p.add(x, y, z * 2));
                    }
                }
                return str(String.valueOf(EnchantmentHelper.calcItemStackEnchantability(w.rand, 2, (int) n, new ItemStack(Items.DIAMOND_PICKAXE))));
            }
        }, (w, p, s, t) -> s.getBlock() == Blocks.ENCHANTING_TABLE);
        DisplaySource.add("redstone_power", new Progress() {
            @Override protected ITextComponent number(Readout r, float f) { return str(String.valueOf(Math.round(f * 15))); }
            @Override protected Float share(Readout r) { World w = r.readoutWorld(); IBlockState s = r.sourceState(); return Math.max(w.getStrongPower(r.sourceSpot()), s.getBlock() == Blocks.REDSTONE_WIRE ? s.getValue(net.minecraft.block.BlockRedstoneWire.POWER) : 0) / 15f; }
            @Override protected boolean bar(Readout r) { return !is(r, "Mode", 0); }
            @Override public void options(Readout r, List<Option> l) { super.options(r, l); l.add(Option.choice(1, 0, 120, "Mode", "display_source.redstone_power.display", "display_source.redstone_power", "number", "progress_bar")); }
        }, (w, p, s, t) -> s.getBlock() == Blocks.LIT_REDSTONE_LAMP || s.getBlock() == Blocks.REDSTONE_LAMP);

        DisplaySource.add("nixie_tube", new Line() {
            private String text(Readout r) { TileEntity t = r.source(); return t instanceof TileNixieTube ? ((TileNixieTube) t).whole() : ""; }
            @Override protected ITextComponent line(Readout r) { return str(text(r)); }
            @Override protected boolean labels(Readout r) { return !(r.targetKind() instanceof Tubes); }
            @Override protected String layout(Readout r) { return text(r).matches("-?\\d+") ? "Number" : "Default"; }
        }, tile(TileNixieTube.class));
        DisplaySource.add("item_names", new Line() {
            @Override public String nameKey() { return "combine_item_names"; }
            @Override protected String layout(Readout r) { return "Number"; }
            @Override
            protected ITextComponent line(Readout r) {
                ITextComponent all = str("");
                BlockPos p = r.sourceSpot();
                for (int i = 0; i < 32; i++, p = p.offset(r.towardsSource())) {
                    TileEntity t = r.readoutWorld().isBlockLoaded(p) ? r.readoutWorld().getTileEntity(p) : null;
                    if (!(t instanceof IItemCarrier)) break;
                    ((IItemCarrier) t).eachCarried(x -> { if (Math.abs(x.position - MathHelper.floor(x.position) - .5f) <= .25f) all.appendSibling(name(x.stack)); });
                }
                return all;
            }
        }, tile(IItemCarrier.class));
        DisplaySource.add("boiler", new Boiler(), (w, p, s, t) -> t instanceof TileTank);
        DisplaySource.add("current_floor", new Line() {
            @Override protected boolean labels(Readout r) { return false; }
            @Override protected ITextComponent line(Readout r) { TileEntity t = r.source(); return t instanceof BlockElevator.BlockFloor.Tile ? str(((BlockElevator.BlockFloor.Tile) t).current()) : null; }
        }, tile(BlockElevator.BlockFloor.Tile.class));
        DisplaySource.add("fill_level", new Progress() {
            @Override protected Float share(Readout r) { TileEntity t = r.source(); return t instanceof TileThreshold ? Math.max(0, ((TileThreshold) t).now) / (float) Math.max(1, ((TileThreshold) t).most) : null; }
            @Override protected boolean bar(Readout r) { return !is(r, "Mode", 0); }
            @Override public void options(Readout r, List<Option> l) { super.options(r, l); l.add(Option.choice(1, 0, 120, "Mode", "display_source.fill_level.display", "display_source.fill_level", "percent", "progress_bar")); }
        }, tile(TileThreshold.class));
        DisplaySource.add("entity_name", new Line() {
            @Override
            protected ITextComponent line(Readout r) {
                for (com.electrifiedded.archaiclib.modern.entity.EntitySeat s : r.readoutWorld().getEntitiesWithinAABB(com.electrifiedded.archaiclib.modern.entity.EntitySeat.class, new AxisAlignedBB(r.sourceSpot())))
                    if (!s.getPassengers().isEmpty()) return str(s.getPassengers().get(0).getDisplayName().getUnformattedText());
                return null;
            }
        }, (w, p, s, t) -> s.getBlock() instanceof ModernSeat);
        DisplaySource.add("time_of_day", new Line() {
            @Override protected String layout(Readout r) { return "Instant"; }
            @Override
            protected ITextComponent line(Readout r) {
                if (!(r.source() instanceof TileKinetic) || ((TileKinetic) r.source()).speed() == 0) return str("--:--");
                World w = r.readoutWorld();
                int t = (int) (w.getWorldTime() % 24000), h = (t / 1000 + 6) % 24, m = t % 1000 * 60 / 1000 / 5 * 5;
                boolean half = is(r, "Cycle", 0), late = h > 11;
                if (half && (h %= 12) == 0) h = 12;
                if (!w.provider.isSurfaceWorld()) { h = w.rand.nextInt(70) + 24; m = w.rand.nextInt(40) + 60; }
                ITextComponent c = str((h < 10 ? " " : "") + h + ":" + (m < 10 ? "0" : "") + m + (half ? " " : ""));
                return half ? c.appendSibling(tr("generic.daytime." + (late ? "pm" : "am"))) : c;
            }
            @Override public void options(Readout r, List<Option> l) { super.options(r, l); l.add(Option.choice(1, 0, 60, "Cycle", "display_source.time.format", "display_source.time", "12_hour", "24_hour")); }
        }, tile(BlockCuckooClock.Tile.class));
        DisplaySource.add("stop_watch", new Line() {
            @Override protected String layout(Readout r) { return "Instant"; }
            @Override public int refreshTicks() { return 20; }
            @Override public void reset(Readout r) { r.settings().setLong("StartTime", r.readoutWorld().getTotalWorldTime()); }
            @Override
            protected ITextComponent line(Readout r) {
                if (!(r.source() instanceof TileKinetic) || ((TileKinetic) r.source()).speed() == 0) return str("--:--");
                if (!r.settings().hasKey("StartTime")) reset(r);
                int d = (int) (r.readoutWorld().getTotalWorldTime() - r.settings().getLong("StartTime")) / 20, h = d / 3600, m = d / 60 % 60, s = d % 60;
                return str((h == 0 ? "" : (h < 10 ? " " : "") + h + ":") + (m < 10 ? h == 0 ? " " : "0" : "") + m + ":" + (s < 10 ? "0" : "") + s);
            }
        }, tile(BlockCuckooClock.Tile.class));
        DisplaySource.add("kinetic_speed", new Line() {
            @Override protected String layout(Readout r) { return "Number"; }
            @Override protected ITextComponent line(Readout r) { float v = r.source() instanceof TileKinetic ? ((TileKinetic) r.source()).speed() : 0; return str(KineticText.number(is(r, "Directional", 0) ? Math.abs(v) : v) + " ").appendSibling(tr("generic.unit.rpm")); }
            @Override public void options(Readout r, List<Option> l) { super.options(r, l); l.add(Option.choice(1, 0, 95, "Directional", "", "display_source.kinetic_speed", "absolute", "directional")); }
        }, tile(TileGauge.Speed.class));
        DisplaySource.add("kinetic_stress", new Progress() {
            private int mode(Readout r) { return r.settings().getInteger("Mode"); }
            @Override protected ITextComponent number(Readout r, float f) { return mode(r) == 1 ? super.number(r, f) : str(KineticText.number(f) + (r.onFlaps() ? " " : "")).appendSibling(tr("generic.unit.stress")); }
            @Override
            protected Float share(Readout r) {
                if (!(r.source() instanceof TileKinetic)) return null;
                float c = ((TileKinetic) r.source()).networkCapacity(), s = ((TileKinetic) r.source()).networkStress();
                if (c == 0) return 0f;
                switch (mode(r)) { case 2: return s; case 3: return c; case 4: return c - s; default: return s / c; }
            }
            @Override protected boolean bar(Readout r) { return mode(r) == 0; }
            @Override public void options(Readout r, List<Option> l) { super.options(r, l); l.add(Option.choice(1, 0, 120, "Mode", "display_source.kinetic_stress.display", "display_source.kinetic_stress", "progress_bar", "percent", "current", "max", "remaining")); }
        }, tile(TileGauge.Stress.class));
        Where tunnel = tile(com.electrifiedded.create.logistics.TileTunnel.class);
        DisplaySource.add("accumulate_items", new Passed(), tunnel);
        DisplaySource.add("item_throughput", new Rate(), tunnel);
        Where observer = tile(TileObserver.class);
        DisplaySource.add("count_items", new Line() {
            @Override protected String layout(Readout r) { return "Number"; }
            @Override protected ITextComponent line(Readout r) { int n = 0; for (ItemStack s : matching(r)) n += s.getCount(); return str(String.valueOf(n)); }
        }, observer);
        DisplaySource.add("list_items", new ItemList(), observer);
        DisplaySource.add("count_fluids", new Line() {
            @Override public String nameKey() { return "fluid_amount"; }
            @Override protected ITextComponent line(Readout r) { int n = 0; for (FluidStack f : fluids(r)) n += f.amount; String[] b = buckets(n, false); return str(b[0] + b[1]); }
        }, observer);
        DisplaySource.add("list_fluids", new FluidList(), observer);
        DisplaySource.add("read_package_address", new Line() {
            @Override protected ITextComponent line(Readout r) {
                for (ItemStack s : matching(r)) if (com.electrifiedded.create.packages.Box.is(s)) return str(com.electrifiedded.create.packages.Box.address(s));
                TileEntity t = r.source();
                if (t instanceof TileObserver && ((TileObserver) t).watched() instanceof com.electrifiedded.create.packages.ChainConveyor.Tile)
                    for (ItemStack s : ((com.electrifiedded.create.packages.ChainConveyor.Tile) ((TileObserver) t).watched()).passing()) if (((TileObserver) t).filter.test(s)) return str(com.electrifiedded.create.packages.Box.address(s));
                return str("");
            }
        }, observer);
    }
}
