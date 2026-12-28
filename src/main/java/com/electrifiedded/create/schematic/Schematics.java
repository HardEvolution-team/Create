/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.schematic;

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

import com.electrifiedded.archaiclib.modern.build.*;
import com.electrifiedded.archaiclib.modern.build.ItemCost.Need;
import com.electrifiedded.archaiclib.modern.contraption.MovedBlock;
import com.electrifiedded.archaiclib.modern.filter.ItemFilter;
import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.create.belt.*;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.io.*;
import java.nio.file.*;

/** Files of buildings, the items that point to them, and their way to the server. */
public final class Schematics {
    private Schematics() {}
    static final int PART = 24000;

    // ---- files: "schematics" of the client, "schematics/uploaded/<player>" of the server ----

    public static File folder() { return new File(FMLCommonHandler.instance().getSavesDirectory().getAbsoluteFile().getParentFile() == null || FMLCommonHandler.instance().getSide().isServer() ? new File(".") : net.minecraft.client.Minecraft.getMinecraft().gameDir, "schematics"); }
    private static File uploads() { return new File(folder(), "uploaded"); }
    /** null = not a plain name */
    @Nullable
    private static File inside(File dir, String name) {
        if (name.isEmpty() || name.length() > 128 || !name.endsWith(".nbt") || name.contains("/") || name.contains("\\") || name.contains("..") || name.indexOf(':') >= 0) return null;
        return new File(dir, name);
    }
    @Nullable
    static File file(boolean client, String owner, String name) {
        if (client) return inside(folder(), name);
        if (!owner.matches("[A-Za-z0-9_\\-\\[\\]]{1,40}")) return null;
        return inside(new File(uploads(), owner), name);
    }
    @Nullable
    static Schematic read(@Nullable File f) {
        if (f == null || !f.isFile()) return null;
        try (InputStream i = new BufferedInputStream(new FileInputStream(f))) { return Schematic.load(CompressedStreamTools.readCompressed(i)); }
        catch (IOException | RuntimeException e) { CreateMod.LOG.warn("Schematic {} cannot be read: {}", f.getName(), e.toString()); return null; }
    }
    /** @return the name of the file, or null */
    @Nullable
    public static String save(File dir, String name, boolean over, World w, BlockPos a, BlockPos b) {
        name = name.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1f]", "_").replace("..", "_").trim();
        if (name.endsWith(".nbt")) name = name.substring(0, name.length() - 4);
        String n = name;
        for (int i = 1; !over && new File(dir, n + ".nbt").exists(); i++) n = name + "_" + i;
        dir.mkdirs();
        try (OutputStream o = new FileOutputStream(new File(dir, n + ".nbt"))) { CompressedStreamTools.writeCompressed(Schematic.capture(w, a, b).save(), o); return n + ".nbt"; }
        catch (IOException | RuntimeException e) { CreateMod.LOG.error("Schematic {} cannot be saved", n, e); return null; }
    }

    // ---- the item: File, Owner, Size, Deployed, Anchor, Rotation, Mirror ----

    public static class OfItem extends ModernItem {
        public OfItem() { stacksTo(1); }
        private boolean opens(World w, EntityPlayer p, EnumHand h) {
            if (!p.isSneaking() || h != EnumHand.MAIN_HAND || !has(p.getHeldItem(h))) return false;
            if (w.isRemote) CreateMod.proxy.openSchematic();
            return true;
        }
        @Override public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing side, float hx, float hy, float hz) { return opens(w, p, h) ? EnumActionResult.SUCCESS : EnumActionResult.PASS; }
        @Override public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) { return new ActionResult<>(opens(w, p, h) ? EnumActionResult.SUCCESS : EnumActionResult.PASS, p.getHeldItem(h)); }
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
            l.add(has(s) ? TextFormatting.GOLD + s.getTagCompound().getString("File") : TextFormatting.RED + net.minecraft.util.text.translation.I18n.translateToLocal("create.schematic.invalid"));
            super.addInformation(s, w, l, f);
        }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || a.getItem() != b.getItem(); }
    }
    public static boolean has(ItemStack s) { return s.getItem() == AllContent.SCHEMATIC && s.hasTagCompound() && s.getTagCompound().hasKey("File"); }
    public static boolean deployed(ItemStack s) { return has(s) && s.getTagCompound().getBoolean("Deployed"); }
    public static BlockPos anchor(ItemStack s) { return BlockPos.fromLong(s.getTagCompound().getLong("Anchor")); }
    public static Rotation rotation(ItemStack s) { return Rotation.values()[s.getTagCompound().getInteger("Rotation") & 3]; }
    public static Mirror mirror(ItemStack s) { return Mirror.values()[MathHelper.clamp(s.getTagCompound().getInteger("Mirror"), 0, 2)]; }
    static ItemStack create(String file, String owner) {
        ItemStack s = new ItemStack(AllContent.SCHEMATIC);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("File", file);
        t.setString("Owner", owner);
        Schematic b = read(file(false, owner, file));
        BlockPos z = b == null ? BlockPos.ORIGIN : b.size;
        t.setIntArray("Size", new int[]{z.getX(), z.getY(), z.getZ()});
        s.setTagCompound(t);
        return s;
    }

    // ---- what a deployed one builds, server ----

    private static final Map<String, Schematic> KNOWN = new LinkedHashMap<String, Schematic>(8, .75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<String, Schematic> e) { return size() > 8; } };
    /** null = the file is gone or broken */
    @Nullable
    public static Printer printer(World w, ItemStack s) {
        NBTTagCompound t = s.getTagCompound();
        File f = file(false, t.getString("Owner"), t.getString("File"));
        if (f == null || !f.isFile()) return null;
        String key = t.getString("Owner") + "/" + t.getString("File") + "/" + f.lastModified() + "/" + mirror(s) + rotation(s) + w.provider.getDimension();
        Schematic b = KNOWN.get(key);
        if (b == null) {
            b = read(f);
            if (b == null) return null;
            KNOWN.put(key, b = b.turned(mirror(s), rotation(s)));
        }
        return new Printer(w, b, anchor(s));
    }

    // ---- from a client ----

    private static final class Upload { OutputStream to; File file; long size, got; BlockPos table; int idle; World world; String name; }
    private static final Map<UUID, Upload> UPLOADS = new HashMap<>();

    /** a new file of this player may come: the oldest one goes if there are too many */
    @Nullable
    private static File room(EntityPlayer p, String name) {
        File f = file(false, p.getName(), name);
        if (f == null) return null;
        File dir = f.getParentFile();
        dir.mkdirs();
        File[] l = dir.listFiles();
        if (l != null && !f.exists() && l.length >= CreateConfig.maxSchematics) { File old = Arrays.stream(l).min(Comparator.comparingLong(File::lastModified)).orElse(null); if (old != null) old.delete(); }
        return f;
    }
    @Nullable private static BlockTable.Tile table(Upload u) { TileEntity t = u.world.isBlockLoaded(u.table) ? u.world.getTileEntity(u.table) : null; return t instanceof BlockTable.Tile ? (BlockTable.Tile) t : null; }
    private static void stop(UUID id, boolean keep) {
        Upload u = UPLOADS.remove(id);
        if (u == null) return;
        try { u.to.close(); } catch (IOException e) { /* gone anyway */ }
        if (!keep) u.file.delete();
        BlockTable.Tile t = table(u);
        if (t != null) t.uploading(null, 0);
    }
    /** File and Size begin, Data goes on, nothing ends */
    private static void uploaded(EntityPlayer p, NBTTagCompound t) {
        try {
            if (t.hasKey("File")) {
                if (!(p.openContainer instanceof BlockTable.Menu)) return;
                stop(p.getUniqueID(), false);
                BlockTable.Tile b = ((BlockTable.Menu) p.openContainer).tile;
                long size = t.getLong("Size");
                if (size <= 0 || size > CreateConfig.maxSchematicSize * 1000L || !b.ready()) return;
                File f = room(p, t.getString("File"));
                if (f == null) return;
                Upload u = new Upload();
                u.file = f;
                u.name = t.getString("File");
                u.size = size;
                u.to = new BufferedOutputStream(new FileOutputStream(f));
                u.table = b.getPos();
                u.world = b.getWorld();
                UPLOADS.put(p.getUniqueID(), u);
                b.begin(u.name);
                return;
            }
            Upload u = UPLOADS.get(p.getUniqueID());
            if (u == null) return;
            u.idle = 0;
            if (t.hasKey("Data")) {
                byte[] d = t.getByteArray("Data");
                u.got += d.length;
                if (d.length > PART || u.got > u.size) { stop(p.getUniqueID(), false); return; }
                u.to.write(d);
                BlockTable.Tile b = table(u);
                if (b != null) b.uploading(u.name, (float) u.got / u.size);
                return;
            }
            BlockTable.Tile b = table(u);
            stop(p.getUniqueID(), u.got == u.size);
            if (b != null) b.finish(create(u.name, p.getName()));
        } catch (IOException e) {
            CreateMod.LOG.error("Upload of a schematic by {} failed", p.getName(), e);
            stop(p.getUniqueID(), false);
        }
    }
    private static boolean single(EntityPlayer p) { return p.getServer() != null && p.getServer().isSinglePlayer(); }

    static final class Events {
        @SubscribeEvent
        public static void tick(TickEvent.ServerTickEvent e) {
            if (e.phase == TickEvent.Phase.END) for (UUID id : new ArrayList<>(UPLOADS.keySet())) if (UPLOADS.get(id).idle++ > 600) stop(id, false);
        }
        @SubscribeEvent public static void left(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent e) { stop(e.player.getUniqueID(), false); }
    }

    /** the player moved the held one */
    private static void moved(EntityPlayer p, NBTTagCompound t) {
        int i = t.getInteger("Slot");
        ItemStack s = i < 0 || i > 8 ? ItemStack.EMPTY : p.inventory.getStackInSlot(i);
        if (!has(s)) return;
        NBTTagCompound n = s.getTagCompound();
        n.setBoolean("Deployed", t.getBoolean("Deployed"));
        n.setLong("Anchor", t.getLong("Anchor"));
        n.setInteger("Rotation", t.getInteger("Rotation") & 3);
        n.setInteger("Mirror", MathHelper.clamp(t.getInteger("Mirror"), 0, 2));
    }
    /** all at once, creative */
    private static void print(EntityPlayer p, NBTTagCompound t) {
        ItemStack s = p.getHeldItemMainhand();
        if (!p.isCreative() || !deployed(s)) return;
        World w = p.world;
        Printer r = printer(w, s);
        if (r == null) return;
        s.getTagCompound().setBoolean("Deployed", false);
        while (r.advance()) {
            if (r.onEntity()) { if (r.needs() != null) Printer.placeEntity(w, r.anchor, r.entity(), r.of.mirror, r.of.rotation); continue; }
            if (r.block() == null && !CreateConfig.printsAir) continue;
            MovedBlock b = r.fits(w, (q, a, c, d, e) -> true) ? r.prepared() : null;
            if (b == null || !w.isBlockModifiable(p, r.target()) || b.state.getBlock() instanceof net.minecraft.block.BlockCommandBlock && !p.canUseCommandBlock()) continue;
            Printer.place(w, r.target(), b, r.of.rotation);
        }
    }
    /** what belongs to this place, out of the inventory; for deployers that drive by */
    public static void printOne(World w, BlockPos p, ItemStack s, IItemHandler from) {
        if (!deployed(s) || !w.getBlockState(p).getBlock().isReplaceable(w, p)) return;
        Printer r = printer(w, s);
        if (r == null || !r.seek(p)) return;
        MovedBlock b = r.block();
        List<Need> l = b == null || b.state.getBlock() == AllContent.BELT ? null : r.needs();
        if (l == null || l.isEmpty() || (b = r.prepared()) == null) return;
        for (int go = 0; go < 2; go++) for (Need n : l) if (!n.wears && com.electrifiedded.archaiclib.modern.logistics.ItemMoves.take(from, n::fits, n.stack.getCount(), true, go == 0).isEmpty()) return;
        Printer.place(w, p, b, r.of.rotation);
    }
    /** schematic and quill: the server cuts it out itself */
    private static void captured(EntityPlayer p, NBTTagCompound t) {
        ItemStack s = p.getHeldItemMainhand();
        BlockPos a = BlockPos.fromLong(t.getLong("From")), b = BlockPos.fromLong(t.getLong("To"));
        BlockPos d = b.subtract(a);
        long n = (Math.abs(d.getX()) + 1L) * (Math.abs(d.getY()) + 1L) * (Math.abs(d.getZ()) + 1L);
        if (s.getItem() != AllContent.SCHEMATIC_AND_QUILL || n > 2_000_000 || p.getDistanceSqToCenter(a) > 512 * 512 || !p.world.isAreaLoaded(a, b)) return;
        File f = room(p, t.getString("File"));
        String name = f == null ? null : save(f.getParentFile(), f.getName(), true, p.world, a, b);
        if (name == null) { TextComponentTranslation m = new TextComponentTranslation("create.schematicAndQuill.instant_failed"); m.getStyle().setColor(TextFormatting.RED); p.sendStatusMessage(m, true); return; }
        p.setHeldItem(EnumHand.MAIN_HAND, create(name, p.getName()));
    }

    // ---- rules for the blocks of this mod ----

    static void init() {
        CreateNet.onServer("schematic_file", Schematics::uploaded);
        CreateNet.onServer("schematic_move", Schematics::moved);
        CreateNet.onServer("schematic_print", Schematics::print);
        CreateNet.onServer("schematic_cut", Schematics::captured);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Events.class);
        Collections.addAll(Printer.SETTINGS, "ScrollValue", "Filter", "FilterAmount", "UpTo", "Filters", "InteractionPoints", "InStacks", "Inverted", "OffBelowAmount", "OnAboveAmount", "Chain", "Instructions", "FrequencyFirst", "FrequencyLast", "CustomText", "CustomTextIndex",
                "HorizontalDistance", "VerticalDistance", "Bracket", "Window", "Dye", "RotationMode", "DoorControl", "ShortName", "LongName", "To", "TargetLine", "Source", "Material");
        Printer.SETTINGS_OF.put(BlockDressed.Tile.class, new HashSet<>(Arrays.asList("Material", "Item")));
        Printer.SETTINGS_OF.put(com.electrifiedded.create.redstone.TileAnalogLever.class, Collections.singleton("State"));
        Printer.LATER.add(s -> s.getBlock() == AllContent.MECHANICAL_ARM || s.getBlock() == AllContent.GANTRY_CARRIAGE);
        ItemCost.RULES.add(s -> {
            if (s.getBlock() != AllContent.BELT) return null;
            BlockBelt.Part p = s.getValue(BlockBelt.PART);
            List<ItemStack> l = new ArrayList<>();
            if (p == BlockBelt.Part.START) l.add(new ItemStack(AllContent.BELT_CONNECTOR));
            if (p != BlockBelt.Part.MIDDLE) l.add(new ItemStack(AllContent.SHAFT));
            return l;
        });
        ItemCost.EXTRAS.add((t, l) -> {
            if (t.hasKey("Item", 10) && t.hasKey("Material")) add(l, new ItemStack(t.getCompoundTag("Item")), false);
            add(l, new ItemStack(t.getCompoundTag("Filter")), true);
            for (NBTBase b : t.getTagList("Filters", 10)) { NBTTagCompound f = (NBTTagCompound) b; add(l, new ItemStack(f.hasKey("Filter") ? f.getCompoundTag("Filter") : f), true); }
            if (t.hasKey("Bracket")) { Block b = NBTUtil.readBlockState(t.getCompoundTag("Bracket")).getBlock(); if (b != Blocks.AIR) add(l, new ItemStack(b), false); }
        });
        ItemCost.ENTITIES.add(t -> {
            String id = t.getString("id");
            return id.equals(Schematic.GLUE) ? Collections.singletonList(new Need(new ItemStack(AllContent.SUPER_GLUE), true, false)) : id.equals("create:crafting_blueprint") ? Collections.singletonList(Need.of(new ItemStack(AllContent.BLUEPRINT))) : null;
        });
        Printer.RULES.put(AllContent.BELT, new Belts());
        Schematic.MIRRORS.add((t, m) -> { if (t.hasKey("InteractionPoints")) com.electrifiedded.create.arm.TileArm.mirror(t, m); if (t.hasKey("Bracket")) com.electrifiedded.create.decor.Bracket.Held.mirror(t, m); });
        
        com.electrifiedded.create.trains.AllTrains.schematics();
    }
    private static void add(List<Need> l, ItemStack s, boolean filter) { if (!s.isEmpty() && (!filter || s.getItem() instanceof ItemFilter)) l.add(filter ? Need.exact(ItemHandlerHelper.copyStackWithSize(s, 1)) : Need.of(ItemHandlerHelper.copyStackWithSize(s, 1))); }

    /** the pulleys fly as shafts, the end that comes last brings the belt */
    private static final class Belts implements Printer.Rule {
        private static EnumFacing.Axis axis(BlockBelt.Slope s, EnumFacing f) { return s == BlockBelt.Slope.SIDEWAYS ? EnumFacing.Axis.Y : f.rotateY().getAxis(); }
        @Nullable
        @Override
        public MovedBlock prepared(Schematic s, MovedBlock b) {
            BlockBelt.Part part = b.state.getValue(BlockBelt.PART);
            if (part == BlockBelt.Part.MIDDLE || b.nbt == null) return null;
            BlockBelt.Slope slope = BlockBelt.Slope.values()[MathHelper.clamp(b.nbt.getByte("Slope"), 0, BlockBelt.Slope.values().length - 1)];
            EnumFacing f = b.state.getValue(BlockBelt.FACING);
            boolean plus = f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE, start = part == BlockBelt.Part.START, end = part == BlockBelt.Part.END;
            boolean last = slope == BlockBelt.Slope.DOWNWARD ? start : slope == BlockBelt.Slope.UPWARD ? end : plus && end || !plus && start;
            if (!last) return new MovedBlock(b.pos, AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, axis(slope, f)), null);
            BlockPos step = slope == BlockBelt.Slope.VERTICAL ? new BlockPos(0, plus ? 1 : -1, 0) : new BlockPos(f.getDirectionVec()).add(0, slope == BlockBelt.Slope.UPWARD ? 1 : slope == BlockBelt.Slope.DOWNWARD ? -1 : 0, 0);
            if (end) step = new BlockPos(-step.getX(), -step.getY(), -step.getZ());
            List<Integer> casings = new ArrayList<>();
            BlockPos p = b.pos;
            for (MovedBlock q = b; q != null && q.state.getBlock() == AllContent.BELT && q.nbt != null && casings.size() < 64; p = p.add(step), q = s.blocks.get(p)) {
                casings.add((int) q.nbt.getByte("Casing"));
                if (casings.size() > 1 && q.state.getValue(BlockBelt.PART) == (start ? BlockBelt.Part.END : BlockBelt.Part.START)) break;
            }
            if (casings.size() < 2) return null;
            NBTTagCompound t = new NBTTagCompound();
            t.setLong("Step", step.toLong());
            t.setByte("Slope", (byte) slope.ordinal());
            if (b.nbt.hasKey("Dye")) t.setByte("Dye", b.nbt.getByte("Dye"));
            t.setIntArray("Casings", casings.stream().mapToInt(i -> i).toArray());
            return new MovedBlock(b.pos, b.state, t);
        }
        @Override
        public void place(World w, BlockPos p, MovedBlock b) {
            if (b.nbt == null) return;
            BlockPos step = BlockPos.fromLong(b.nbt.getLong("Step"));
            int[] casings = b.nbt.getIntArray("Casings");
            BlockPos q = new BlockPos(p.getX() + step.getX() * (casings.length - 1), p.getY() + step.getY() * (casings.length - 1), p.getZ() + step.getZ() * (casings.length - 1));
            IBlockState shaft = AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, axis(BlockBelt.Slope.values()[MathHelper.clamp(b.nbt.getByte("Slope"), 0, 4)], b.state.getValue(BlockBelt.FACING)));
            for (BlockPos e : new BlockPos[]{p, q}) if (w.getBlockState(e) != shaft) w.setBlockState(e, shaft, 3);
            boolean start = b.state.getValue(BlockBelt.PART) == BlockBelt.Part.START;
            ItemBeltConnector.create(w, start ? p : q, start ? q : p);
            for (int i = 0; i < casings.length; i++) {
                TileBelt t = BlockBelt.at(w, new BlockPos(p.getX() + step.getX() * i, p.getY() + step.getY() * i, p.getZ() + step.getZ() * i));
                if (t == null) continue;
                if (b.nbt.hasKey("Dye")) t.color = EnumDyeColor.byMetadata(b.nbt.getByte("Dye"));
                if (casings[i] > 0 && casings[i] < BlockBelt.Casing.values().length) t.encase(BlockBelt.Casing.values()[casings[i]]);
                t.sync();
            }
        }
    }
}
