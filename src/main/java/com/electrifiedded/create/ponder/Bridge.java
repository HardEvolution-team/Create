/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.logistics.Carried;
import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.archaiclib.modern.world.*;
import com.electrifiedded.create.belt.*;
import com.electrifiedded.create.contraption.*;
import com.electrifiedded.create.crafter.TileCrafter;
import com.electrifiedded.create.display.*;
import com.electrifiedded.create.fluids.*;
import com.electrifiedded.create.kinetics.*;
import com.electrifiedded.create.logistics.*;
import com.electrifiedded.create.packages.*;
import com.electrifiedded.create.processing.*;
import com.electrifiedded.create.redstone.*;
import com.electrifiedded.create.schematic.NewerFiles;
import com.electrifiedded.create.steam.TileWhistle;
import com.electrifiedded.create.trains.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraftforge.fluids.FluidStack;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.*;

/** What the blocks of the original keep in their data and states, for the tiles of the port. */
public final class Bridge implements PonderBridge {
    public static void register() { Registrations.run(); }

    /** these do their work in a scene; the rest only show what it says */
    private static final Class<?>[] WORKING = {TileBelt.class, TileTunnel.class, TileChute.class, TileDepot.class, TileEjector.class, TileDrain.class, TileSpout.class, TilePipe.class, TilePump.class, TileValve.class,
            TileSmartPipe.class, TileTank.class, TileHosePulley.class, TileCrafter.class, TileEncasedFan.class, TileSaw.class, TileBasin.class, ChainConveyor.Tile.class, PackagePort.Frog.class,
            BlockInterface.Tile.class, TileVault.class};
    @Override public boolean works(TileEntity t) { for (Class<?> c : WORKING) if (c.isInstance(t)) return true; return false; }

    /** kept under the same name and of the same kind */
    private static final Set<String> SAME = new HashSet<>(Arrays.asList("ScrollValue", "FilterAmount", "UpTo", "Inverted", "Powered", "PlacedYaw", "Goggles", "AcceptsPackages", "AddressFilter", "SignAddress",
            "HorizontalDistance", "VerticalDistance", "ExtensionLength", "InitialOffset", "CustomTextIndex", "RedstoneStrength", "ProcessingTicks", "TargetPointIndex", "MovementProgress", "Phase", "Mode", "Timer",
            "InstructionIndex", "Pitch", "XSize", "YSize", "TargetLine", "RecipeIndex", "Cover", "FlowScore", "Direction", "Restocker", "Window", "Luminosity", "Size", "Height", "Length", "Distance", "Instructions",
            "AnimationInward", "Covered", "CustomLine0", "CustomLine1"));
    private static final Set<String> ITEMS = new HashSet<>(Arrays.asList("Filter", "HeldItem", "FrequencyFirst", "FrequencyLast", "HeldBox", "InsertedBox", "Item", "StackToDistribute"));
    private static final Set<String> NETWORK = new HashSet<>(Arrays.asList("Source", "NeedsSpeedUpdate", "Owner", "Controller", "LastKnownPos", "Speed"));

    @Override
    public void load(PonderWorld w, BlockPos p, PonderBlock b, @Nullable NBTTagCompound before, NBTTagCompound now, TileEntity t) {
        boolean fresh = before == null;
        Set<String> changed = new HashSet<>();
        for (String k : now.getKeySet()) if (fresh || !now.getTag(k).equals(before.getTag(k))) changed.add(k);
        NBTTagCompound mine = t.writeToNBT(new NBTTagCompound()), was = mine.copy();
        for (String k : changed) if (!NETWORK.contains(k)) translate(k, now, mine, t);
        states(b, mine, t, fresh);
        if (fresh && t instanceof TileKinetic) mine.setFloat("Speed", now.getFloat("Speed"));
        if (fresh || !mine.equals(was)) t.readFromNBT(mine);
        if (!fresh && t instanceof TileKinetic && changed.contains("Speed")) ((TileKinetic) t).showSpeed(now.getFloat("Speed"));
        // the glow and the sides of a model stand in the tile
        w.redraw();
        if (fresh && t instanceof TileBelt && !t.getWorld().isRemote && t.getWorld().getTotalWorldTime() > 0) TileBelt.init(t.getWorld(), p);
    }

    private static ItemStack stack(NBTTagCompound t) { return t.getBoolean(Refs.OURS) ? new ItemStack(t) : ModernItems.fromModernNbt(t); }
    private static NBTTagCompound saved(ItemStack s) { return s.writeToNBT(new NBTTagCompound()); }
    private static NBTTagList numbers(NBTTagCompound t, String k) { return t.getTagList(k, 3); }

    private static void translate(String k, NBTTagCompound now, NBTTagCompound to, TileEntity t) {
        if (k.equals("HeldItem") && (t instanceof TileDepot || t instanceof TileDrain)) {
            ItemStack s = stack(now.getCompoundTag(k).getCompoundTag("Item"));
            if (s.isEmpty()) { to.removeTag(k); return; }
            Carried c = new Carried(s);
            c.position = c.prevPosition = .5f;
            to.setTag(k, c.write());
            return;
        }
        if (k.equals("Mode") && !(t instanceof com.electrifiedded.create.deployer.TileDeployer)) return;
        if (k.equals("Timer") && !(t instanceof BlockInterface.Tile)) return;
        if (k.equals("Item") && !(t instanceof TileChute || t instanceof TileEntity && !to.hasKey("Item", 8))) return;
        if (ITEMS.contains(k)) { to.setTag(k, saved(stack(now.getCompoundTag(k)))); return; }
        if (SAME.contains(k)) {
            // a tank has these in numbers of the same kind, a crate has a list
            if (!to.hasKey(k) || to.getTagId(k) == now.getTagId(k) || to.hasKey(k, 99) && now.hasKey(k, 99)) to.setTag(k, now.getTag(k).copy());
            return;
        }
        switch (k) {
            case "Network": { NBTTagCompound f = now.getCompoundTag(k), n = new NBTTagCompound(); n.setLong("Id", 1); for (String x : new String[]{"Stress", "Capacity"}) n.setFloat(x, f.getFloat(x)); n.setInteger("Size", f.getInteger("Size")); n.setBoolean("Overstressed", false); to.setTag(k, n); return; }
            // of a gauge: the part of the dial
            case "Value": if (t instanceof TileGauge && now.getFloat("Speed") != 0) { NBTTagCompound n = to.getCompoundTag("Network"); n.setLong("Id", 1); n.setInteger("Size", 2); n.setFloat("Capacity", 1000); n.setFloat("Stress", 1000 * now.getFloat(k)); n.setBoolean("Overstressed", false); if (BE_STRESS.test(t)) to.setTag("Network", n); } return;
            case "State": state(now, to, t); return;
            case "Overlay": to.setInteger(k, now.getString(k).equals("RENDER") ? 1 : now.getString(k).equals("DUAL") ? 2 : 0); return;
            case "Offset": case "Lid": case "Pointer": to.setFloat(k, now.hasKey(k, 10) ? now.getCompoundTag(k).getFloat("Value") : now.getFloat(k)); return;
            case "ForceAngle": to.setFloat("Lid", now.getFloat(k)); return;
            case "CustomText": to.setString(k, text(now.getString(k))); return;
            case "TargetOffset": to.setTag(k, NBTUtil.createPosTag(NewerFiles.pos(now.getTag(k)))); return;
            case "TargetTrack": to.setLong("Rail", NewerFiles.pos(now.getTag(k)).toLong()); to.setBoolean("RailFront", now.getBoolean("TargetDirection")); to.setBoolean("RailStraight", now.getBoolean("Ortho")); return;
            case "Connections":
                if (t instanceof BlockTrack.Tile) to.setTag(k, NewerFiles.rails(now).getTag(k));
                else if (t instanceof ChainConveyor.Tile) { NBTTagList l = new NBTTagList(); for (NBTBase x : (NBTTagList) now.getTag(k)) l.appendTag(NBTUtil.createPosTag(NewerFiles.pos(x))); to.setTag(k, l); }
                return;
            case "Target": if (now.hasKey(k, 10)) port(now.getCompoundTag(k), to); return;
            case "InteractionPoints": {
                NBTTagList l = new NBTTagList();
                for (NBTBase x : now.getTagList(k, 10)) { NBTTagCompound n = new NBTTagCompound(); BlockPos q = NewerFiles.pos(((NBTTagCompound) x).getTag("Pos")); n.setIntArray("Pos", new int[]{q.getX(), q.getY(), q.getZ()}); n.setString("Mode", ((NBTTagCompound) x).getString("Mode")); l.appendTag(n); }
                to.setTag(k, l);
                return;
            }
            case "Flaps": case "Sides": { int m = 0; for (int f : ints(now, k)) if (f > 1 && f < 6) m |= 1 << EnumFacing.byIndex(f).getHorizontalIndex(); to.setByte(k, (byte) m); return; }
            case "Casing": for (BlockBelt.Casing c : BlockBelt.Casing.values()) if (c.name().equals(now.getString(k))) to.setByte(k, (byte) c.ordinal()); return;
            case "Dye": for (EnumDyeColor c : EnumDyeColor.values()) if (c.name().equals(now.getString(k).replace("LIGHT_GRAY", "SILVER"))) to.setByte(k, (byte) c.getMetadata()); return;
            case "Transmitter": return;
            case "VisualizedItems": to.setTag(k, now.getTag(k).copy()); return;
            case "TankContent": case "Tank": tank(now.getCompoundTag(k), to, k); return;
            case "Tanks": if (now.getTagList(k, 10).tagCount() > 0) tank(now.getTagList(k, 10).getCompoundTagAt(0).getCompoundTag("TankContent"), to, "Tank"); return;
            case "Splash": { FluidStack f = Refs.Fluids.WATER.stack(1000); if (t instanceof TileSpout && ((TileSpout) t).tank.getFluid() != null) f = ((TileSpout) t).tank.getFluid(); to.setTag(k, f.writeToNBT(new NBTTagCompound())); return; }
            case "Material":
                if (now.getCompoundTag(k).hasKey("Name")) { PonderBlock m = PonderBlock.of(now.getCompoundTag(k).getString("Name")); NBTTagCompound c = now.getCompoundTag(k).getCompoundTag("Properties"); for (String x : c.getKeySet()) m = m.with(x, c.getString(x)); to.setTag(k, NBTUtil.writeBlockState(new NBTTagCompound(), m.state())); }
                return;
            case "Filters":
                if (t instanceof TileBrassTunnel) { NBTTagCompound l = new NBTTagCompound(); for (NBTBase x : now.getTagList(k, 10)) { NBTTagCompound n = (NBTTagCompound) x, f = new NBTTagCompound(); f.setTag("Filter", saved(stack(n.getCompoundTag("Filter")))); l.setTag(EnumFacing.byIndex(n.getInteger("Side")).getName(), f); } to.setTag(k, l); }
                return;
            case "top_left": panel(0, now.getCompoundTag(k), to); return;
            case "top_right": panel(1, now.getCompoundTag(k), to); return;
            case "bottom_left": panel(2, now.getCompoundTag(k), to); return;
            case "bottom_right": panel(3, now.getCompoundTag(k), to); return;
            default:
        }
    }
    private static final Predicate<TileEntity> BE_STRESS = t -> t.getWorld().getBlockState(t.getPos()).getBlock().getRegistryName().getPath().equals("stressometer");

    private static int[] ints(NBTTagCompound t, String k) {
        if (t.hasKey(k, 11)) return t.getIntArray(k);
        if (t.hasKey(k, 7)) { byte[] b = t.getByteArray(k); int[] r = new int[b.length]; for (int i = 0; i < r.length; i++) r[i] = b[i]; return r; }
        NBTTagList l = numbers(t, k);
        int[] r = new int[l.tagCount()];
        for (int i = 0; i < r.length; i++) r[i] = l.getIntAt(i);
        return r;
    }
    private static void state(NBTTagCompound now, NBTTagCompound to, TileEntity t) {
        if (now.hasKey("State", 99)) { to.setInteger("State", now.getInteger("State")); return; }
        String v = now.getString("State");
        if (t instanceof TileEjector) to.setInteger("State", v.equals("LAUNCHING") ? 1 : v.equals("RETRACTING") ? 2 : 0);
        else if (t instanceof TrackSignal.Tile) { for (com.electrifiedded.archaiclib.modern.rail.SignalPoint.State s : com.electrifiedded.archaiclib.modern.rail.SignalPoint.State.values()) if (s.name().equals(v)) to.setInteger("State", s.ordinal()); }
        // a hand that is shown rests until the scene moves it
        else if (t instanceof com.electrifiedded.create.deployer.TileDeployer) to.setString("State", "WAITING");
    }
    /** {"text": …, "extra": […]}, or plain */
    private static String text(String s) {
        if (!s.startsWith("{") && !s.startsWith("\"")) return s;
        try {
            // keys are looked up at once: the tube holds plain text
            net.minecraft.util.text.ITextComponent c = net.minecraft.util.text.ITextComponent.Serializer.fromJsonLenient(s);
            return c == null ? "" : c.getUnformattedText();
        } catch (com.google.gson.JsonParseException e) { return s; }
    }
    private static void tank(NBTTagCompound from, NBTTagCompound to, String k) {
        String n = from.getString("FluidName");
        int a = from.getInteger("Amount");
        if (n.isEmpty()) { n = from.getString("id"); a = from.getInteger("amount"); }
        if (n.isEmpty() || n.endsWith(":empty") || a <= 0) return;
        FluidStack f = new Refs.Liquid(n.substring(n.indexOf(':') + 1).replace("flowing_", "")).stack(a);
        to.setTag(k, f.writeToNBT(new NBTTagCompound()));
    }
    private static void port(NBTTagCompound from, NBTTagCompound to) {
        NBTTagCompound r = new NBTTagCompound();
        r.setBoolean("Station", from.getString("type").endsWith("station") || from.getString("type").endsWith("train_station"));
        r.setLong("RelativePos", NewerFiles.pos(from.getTag("relative_pos")).toLong());
        r.setFloat("ChainPos", from.getFloat("chain_pos"));
        if (from.hasKey("connection")) r.setLong("Connection", NewerFiles.pos(from.getTag("connection")).toLong());
        r.setBoolean("Flipped", from.getBoolean("flipped"));
        to.setTag("Target", r);
    }
    private static void panel(int slot, NBTTagCompound f, NBTTagCompound to) {
        if (f.isEmpty()) return;
        NBTTagCompound r = new NBTTagCompound();
        r.setTag("Filter", saved(stack(f.getCompoundTag("Filter"))));
        for (String k : new String[]{"FilterAmount", "UpTo", "LastLevel", "LastPromised", "Satisfied", "PromisedSatisfied", "Waiting", "RedstonePowered", "RecipeAddress", "RecipeOutput", "PromiseClearingInterval"}) if (f.hasKey(k)) r.setTag(k, f.getTag(k).copy());
        r.setUniqueId("Freq", new UUID(1, 1));
        to.setTag("Panel" + slot, r);
    }

    /** properties that this version keeps in tiles */
    private static void states(PonderBlock b, NBTTagCompound to, TileEntity t, boolean fresh) {
        Map<String, String> p = b.props;
        if (t instanceof TileBelt) {
            for (BlockBelt.Slope s : BlockBelt.Slope.values()) if (s.getName().equals(p.get("slope"))) to.setByte("Slope", (byte) s.ordinal());
            if ("true".equals(p.get("casing")) == (to.getByte("Casing") == 0)) to.setByte("Casing", (byte) ("true".equals(p.get("casing")) ? BlockBelt.Casing.ANDESITE.ordinal() : 0));
        } else if (t instanceof BlockCartAssembler.Tile) { if (p.containsKey("rail_type")) to.setString("Rail", p.get("rail_type")); }
        else if (t instanceof TilePiston) index(to, "State", BlockPiston.State.values(), p.get("state"));
        else if (t instanceof BlockSticker.Tile || t instanceof StockLink.Tile || t instanceof TileLink || t instanceof TileWhistle || t instanceof BlockElevator.BlockFloor.Tile || t instanceof TileTimedDiode || t instanceof TileChute) {
            if (p.containsKey("powered")) to.setBoolean("Powered", p.get("powered").equals("true"));
            if (t instanceof StockLink.Tile && p.containsKey("powered")) to.setInteger("Power", p.get("powered").equals("true") ? 15 : 0);
            if (t instanceof TileWhistle && p.containsKey("size")) to.setInteger("Size", Math.max(0, Arrays.asList("small", "medium", "large").indexOf(p.get("size"))));
        } else if (t instanceof TilePipe) {
            int m = 0, known = 0;
            for (EnumFacing f : EnumFacing.VALUES) if (p.containsKey(f.getName())) { known++; if (p.get(f.getName()).equals("true")) m |= 1 << f.getIndex(); }
            if (known > 0) to.setByte("Sides", (byte) m);
        } else if (t instanceof TileValve) { if (p.containsKey("enabled")) { boolean on = p.get("enabled").equals("true"); to.setBoolean("Enabled", on); if (fresh) to.setFloat("Pointer", on ? 1 : 0); } }
        else if (t instanceof TileChainDrive) {
            int i = Arrays.asList("start", "middle", "end", "none").indexOf(p.getOrDefault("part", "none"));
            to.setByte("Chain", (byte) (Math.max(0, i) * 2 + ("true".equals(p.get("axis_along_first")) || "true".equals(p.get("connected_along_first")) ? 1 : 0)));
        } else if (t instanceof TileSequencer) { if (p.containsKey("state")) to.setInteger("InstructionIndex", Integer.parseInt(p.get("state")) - 1); }
        else if (t instanceof TileFunnel) { if (p.containsKey("powered")) to.setBoolean("Powered", p.get("powered").equals("true")); }
        else if (t instanceof BlockPackager.Tile) { if (p.containsKey("linked")) to.setBoolean("Linked", p.get("linked").equals("true")); }
        else if (t instanceof PackagePort.Mail) { if (p.containsKey("open")) to.setInteger("Open", p.get("open").equals("true") ? 1 : 0); }
        else if (t instanceof TileObserver) { if (p.containsKey("powered")) to.setInteger("TurnOff", p.get("powered").equals("true") ? 1 : 0); }
        else if (t instanceof TileThreshold && p.containsKey("level")) {
            int l = Integer.parseInt(p.get("level"));
            to.setInteger("CurrentAmount", l == 0 ? 0 : (l - 1) * 25 + 1);
            to.setInteger("CurrentMaxAmount", 100);
        }
    }
    private static void index(NBTTagCompound to, String k, Enum<?>[] all, @Nullable String v) { for (Enum<?> e : all) if (e.name().equalsIgnoreCase(v)) to.setInteger(k, e.ordinal()); }

    // ---- things of more than one block ----

    @Override
    public void restored(PonderWorld w) {
        Map<BlockPos, BlockPos> crafters = new HashMap<>();
        List<BlockPos> belts = new ArrayList<>();
        for (BlockPos p : w.tilePositions()) {
            TileEntity t = w.tile(p);
            NBTTagCompound d = w.data(p);
            if ((t instanceof TileTank || t instanceof TileVault) && d.hasKey("Controller", 10) || (t instanceof TileTank || t instanceof TileVault) && d.hasKey("Controller", 11)) {
                // both are places in the world that the scene was built in
                BlockPos main = p.add(NewerFiles.pos(d.getTag("Controller")).subtract(NewerFiles.pos(d.getTag("LastKnownPos"))));
                TileEntity m = w.tile(main);
                if (m == null || m.getClass() != t.getClass()) continue;
                NBTTagCompound o = w.data(main);
                patch(w, p, n -> {
                    n.setLong("Controller", main.toLong());
                    for (String k : new String[]{"Size", "Height", "Length", "Window"}) if (o.hasKey(k)) n.setTag(k, o.getTag(k).copy());
                });
            } else if (t instanceof TileBelt && !t.getWorld().isRemote) belts.add(p);
            else if (t instanceof TileCrafter && d.getCompoundTag("ConnectedInput").getBoolean("Controller")) {
                NBTTagList l = d.getCompoundTag("ConnectedInput").getTagList("Data", 10);
                Set<BlockPos> all = new LinkedHashSet<>();
                for (NBTBase x : l) all.add(p.add(NewerFiles.pos(x)));
                if (all.size() > 1) join(w, all);
            }
        }
        Set<BlockPos> done = new HashSet<>();
        for (BlockPos p : belts) {
            if (done.contains(p)) continue;
            TileBelt.init(w.server, p);
            TileEntity t = w.server.getTileEntity(p);
            TileBelt c = ((TileBelt) t).controllerTile();
            if (c != null) { List<BlockPos> l = BlockBelt.chain(w.server, c.getPos()); if (l != null) done.addAll(l); }
        }
        for (BlockPos p : belts) w.server.relay(w.server.getTileEntity(p));
    }
    private static void patch(PonderWorld w, BlockPos p, Consumer<NBTTagCompound> fn) { w.eachTile(p, t -> { NBTTagCompound n = t.writeToNBT(new NBTTagCompound()); fn.accept(n); t.readFromNBT(n); }); }

    private static void join(PonderWorld w, Set<BlockPos> all) {
        for (BlockPos p : all) patch(w, p, n -> { NBTTagList l = new NBTTagList(); for (BlockPos q : all) l.appendTag(new NBTTagLong(q.subtract(p).toLong())); n.setTag("Connected", l); });
    }
    static void joinCrafters(PonderWorld w, BlockPos a, BlockPos b) {
        Set<BlockPos> all = new LinkedHashSet<>();
        for (BlockPos p : new BlockPos[]{a, b}) {
            all.add(p);
            TileEntity t = w.client.getTileEntity(p);
            if (t == null) return;
            NBTTagList l = t.writeToNBT(new NBTTagCompound()).getTagList("Connected", 4);
            for (NBTBase x : l) all.add(p.add(BlockPos.fromLong(((NBTTagLong) x).getLong())));
        }
        join(w, all);
    }
}
