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
import com.electrifiedded.archaiclib.modern.logistics.ItemMoves;
import com.electrifiedded.create.equipment.Clipboard;

/** Shoots the blocks of a schematic to their places. */
public class BlockCannon extends ModernBlock {
    private static final String MENU = "create:schematicannon";
    public static SoundEvent LAUNCH, FINISH;
    public BlockCannon(ModernSpec s) {
        super(s);
        boxes(b -> new AxisAlignedBB[]{box(1, 0, 1, 15, 8, 15), box(.5, 8, .5, 15.5, 11, 15.5)});
        ModernMenus.container(MENU, BlockCannon::menu, (p, x, y, z) -> Client.screen(menu(p, x, y, z)));
    }
    private static final class Client { static Object screen(@Nullable Menu m) { return m == null ? null : new com.electrifiedded.create.client.GuiCannon(m); } }
    @Nullable private static Menu menu(EntityPlayer p, int x, int y, int z) { TileEntity t = p.world.getTileEntity(new BlockPos(x, y, z)); return t instanceof Tile ? new Menu(p, (Tile) t) : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) { if (!w.isRemote) ModernMenus.openContainer(e, MENU, p.getX(), p.getY(), p.getZ()); return true; }
    @Override
    public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
        super.onBlockPlacedBy(w, p, s, e, i);
        TileEntity t = w.getTileEntity(p);
        if (!(t instanceof Tile)) return;
        ((Tile) t).yaw = (-MathHelper.floor((e.rotationYaw + (e.isSneaking() ? 180 : 0)) * 16 / 360 + .5) & 15) * 360 / 16f;
        if (i.hasTagCompound() && i.getTagCompound().hasKey("Options")) ((Tile) t).options(i.getTagCompound().getInteger("Options"));
    }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) { TileEntity t = w.getTileEntity(p); if (t instanceof Tile) ((Tile) t).look = 0; }
    /** it remembers its settings as an item */
    @Override
    public void getDrops(NonNullList<ItemStack> l, IBlockAccess w, BlockPos p, IBlockState s, int fortune) {
        ItemStack i = new ItemStack(this);
        TileEntity t = w.getTileEntity(p);
        if (t instanceof Tile && ((Tile) t).options() != 2) i.setTagInfo("Options", new NBTTagInt(((Tile) t).options()));
        l.add(i);
    }
    @Override public boolean removedByPlayer(IBlockState s, World w, BlockPos p, EntityPlayer e, boolean harvest) { return harvest || super.removedByPlayer(s, w, p, e, false); }
    @Override public void harvestBlock(World w, EntityPlayer e, BlockPos p, IBlockState s, @Nullable TileEntity t, ItemStack tool) { super.harvestBlock(w, e, p, s, t, tool); w.setBlockToAir(p); }
    @Override
    public void breakBlock(World w, BlockPos p, IBlockState s) {
        TileEntity t = w.getTileEntity(p);
        if (t instanceof Tile) for (int i = 0; i < 5; i++) spawnAsEntity(w, p, ((Tile) t).items.getStackInSlot(i));
        super.breakBlock(w, p, s);
    }

    /** a block or an entity in the air */
    public static final class Shot {
        public BlockPos to;
        public int total, left;
        public ItemStack icon = ItemStack.EMPTY;
        @Nullable public MovedBlock block;
        @Nullable NBTTagCompound entity;
        BlockPos anchor = BlockPos.ORIGIN;
        Rotation turn = Rotation.NONE;
        Mirror mirror = Mirror.NONE;
        private NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            t.setLong("Target", to.toLong());
            t.setInteger("Total", total);
            t.setInteger("Left", left);
            t.setTag("Stack", icon.writeToNBT(new NBTTagCompound()));
            if (block != null) { t.setTag("State", NBTUtil.writeBlockState(new NBTTagCompound(), block.state)); if (block.nbt != null) t.setTag("Data", block.nbt); }
            if (entity != null) t.setTag("Entity", entity);
            t.setLong("Anchor", anchor.toLong());
            t.setByte("Turn", (byte) (turn.ordinal() | mirror.ordinal() << 2));
            return t;
        }
        private static Shot read(NBTTagCompound t) {
            Shot s = new Shot();
            s.to = BlockPos.fromLong(t.getLong("Target"));
            s.total = t.getInteger("Total");
            s.left = t.getInteger("Left");
            s.icon = new ItemStack(t.getCompoundTag("Stack"));
            if (t.hasKey("State")) s.block = new MovedBlock(s.to, NBTUtil.readBlockState(t.getCompoundTag("State")), t.hasKey("Data") ? t.getCompoundTag("Data") : null);
            if (t.hasKey("Entity")) s.entity = t.getCompoundTag("Entity");
            s.anchor = BlockPos.fromLong(t.getLong("Anchor"));
            s.turn = Rotation.values()[t.getByte("Turn") & 3];
            s.mirror = Mirror.values()[Math.min(2, t.getByte("Turn") >> 2 & 3)];
            return s;
        }
        private void land(World w) { if (block != null) Printer.place(w, to, block, turn); else if (entity != null) Printer.placeEntity(w, anchor, entity, mirror, turn); }
    }

    public static class Tile extends TileModern {
        public static final int STOPPED = 0, PAUSED = 1, RUNNING = 2;
        /** schematic, empty schematic, book in, list out, gunpowder */
        public final ItemStackHandler items = new ItemStackHandler(5) {
            @Override protected void onContentsChanged(int i) { markDirty(); }
            @Override public boolean isItemValid(int i, ItemStack s) { return Menu.fits(i, s); }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return isItemValid(i, s) ? super.insertItem(i, s, sim) : s; }
        };
        public int state, fuel, placed, toPlace, replace = 2;
        public boolean skipMissing, replaceTiles, creative;
        public float paper, yaw;
        public String status = "idle";
        public ItemStack missing = ItemStack.EMPTY;
        public final List<Shot> flying = new ArrayList<>();
        @Nullable public BlockPos target, before;
        /** its smoke is still to be shown, client */
        public boolean fresh;
        int look;
        @Nullable private Printer printer;
        private final List<IItemHandler> around = new ArrayList<>();
        private boolean unloaded, listed, told;
        private int cooldown;
        private final Map<String, int[]> need = new LinkedHashMap<>(), wear = new LinkedHashMap<>(), have = new HashMap<>();
        private final Map<String, ItemStack> kinds = new HashMap<>();
        private boolean partly;

        int options() { return replace | (skipMissing ? 4 : 0) | (replaceTiles ? 8 : 0); }
        void options(int o) { replace = o & 3; skipMissing = (o & 4) != 0; replaceTiles = (o & 8) != 0; }
        public float progress() { return toPlace > 0 ? Math.min(1, (float) placed / toPlace) : 0; }

        /** 0..3 replace mode, 4 skip missing, 5 replace tiles, 6 play, 7 pause, 8 stop */
        void set(int o) {
            if (o >= 0 && o < 4) replace = o;
            else if (o == 4) skipMissing ^= true;
            else if (o == 5) replaceTiles ^= true;
            else if (o == 6) { state = RUNNING; status = "running"; }
            else if (o == 7) { state = PAUSED; status = "paused"; }
            else if (o == 8) { state = STOPPED; status = "stopped"; }
            told = true;
            markDirty();
        }
        private void find() {
            creative = false;
            around.clear();
            for (EnumFacing f : EnumFacing.VALUES) {
                if (!world.isBlockLoaded(pos.offset(f))) continue;
                if (world.getBlockState(pos.offset(f)).getBlock() == AllContent.CREATIVE_CRATE) creative = true;
                IItemHandler h = ItemMoves.at(world, pos.offset(f), f.getOpposite());
                if (h != null) around.add(h);
            }
        }
        @Override protected void clientTick() { fly(); before = target; }
        private void fly() {
            for (Iterator<Shot> i = flying.iterator(); i.hasNext(); ) {
                Shot s = i.next();
                if (s.left > 0) s.left--;
                else { if (!world.isRemote) s.land(world); i.remove(); }
            }
        }
        @Override
        protected void serverTick() {
            if (state != STOPPED && look-- <= 0) { look = 100; find(); }
            if (!flying.isEmpty()) markDirty();
            fly();
            list();
            refuel();
            for (int i = 0; i < 1000 && step(); i++) {}
            if (told) { told = false; sync(); }
        }

        /** @return true if this block was skipped */
        private boolean step() {
            ItemStack s = items.getStackInSlot(0);
            if (s.isEmpty() && !status.equals("idle") && items.getStackInSlot(1).isEmpty()) { state = STOPPED; status = "idle"; reset(); return false; }
            if (state == STOPPED) { if (printer != null) reset(); return false; }
            if (state == PAUSED && !unloaded && missing.isEmpty() && fuel > 0) return false;
            if (printer == null) { begin(s); return false; }
            if (cooldown > 0) { cooldown--; return false; }
            if (fuel <= 0 && !creative) { refuel(); if (fuel <= 0) { if (state != PAUSED || !status.equals("noGunpowder")) told = true; state = PAUSED; status = "noGunpowder"; return false; } }
            if (creative) { fuel = 0; if (!missing.isEmpty()) { missing = ItemStack.EMPTY; state = RUNNING; } }
            if (missing.isEmpty() && !unloaded) { if (!printer.advance()) { finished(); return false; } }
            target = printer.target();
            if (!world.isBlockLoaded(target)) { if (!unloaded) told = true; unloaded = true; status = "targetNotLoaded"; state = PAUSED; return false; }
            if (unloaded) { unloaded = false; state = RUNNING; }
            List<Need> n = printer.needs();
            MovedBlock b = n == null || printer.onEntity() || !printer.fits(world, this::may) ? null : printer.prepared();
            if (n == null || b == null && !printer.onEntity()) { if (!status.equals("searching")) told = true; status = "searching"; missing = ItemStack.EMPTY; return true; }
            for (Need q : n) if (!take(q, true)) {
                if (skipMissing) { status = "skipping"; if (!missing.isEmpty()) { missing = ItemStack.EMPTY; state = RUNNING; } return true; }
                if (missing.isEmpty() || !ItemStack.areItemStacksEqual(missing, q.stack)) told = true;
                missing = q.stack;
                state = PAUSED;
                status = "missingBlock";
                // no need to search all chests every tick
                cooldown = 10;
                return false;
            }
            for (Need q : n) take(q, false);
            state = RUNNING;
            Shot x = new Shot();
            x.to = target;
            x.icon = n.isEmpty() ? ItemStack.EMPTY : n.get(0).stack;
            x.turn = printer.of.rotation;
            x.mirror = printer.of.mirror;
            x.anchor = printer.anchor;
            if (printer.onEntity()) x.entity = printer.entity(); else x.block = b;
            x.total = x.left = (int) Math.max(10, Math.sqrt(Math.sqrt(target.distanceSq(pos))) * 4);
            flying.add(x);
            boolean air = b != null && b.state.getBlock() == Blocks.AIR;
            status = air ? "clearing" : "placing";
            if (!air) placed++;
            world.playSound(null, pos, LAUNCH, SoundCategory.BLOCKS, 1, 1);
            cooldown = CreateConfig.cannonDelay;
            fuel--;
            missing = ItemStack.EMPTY;
            told = true;
            markDirty();
            return false;
        }
        private boolean may(BlockPos p, IBlockState s, IBlockState there, @Nullable IBlockState second, boolean cube) {
            if (p.distanceSq(pos) < 4 || !replaceTiles && (there.getBlock().hasTileEntity(there) || second != null && second.getBlock().hasTileEntity(second)) || s.getBlock() == Blocks.STRUCTURE_VOID) return false;
            boolean air = s.getBlock() == Blocks.AIR, solid = there.isNormalCube() || second != null && second.isNormalCube();
            return replace == 3 || !air && (replace == 2 || replace == 1 && (cube || !solid) || replace == 0 && !solid);
        }
        private void begin(ItemStack s) {
            told = true;
            state = STOPPED;
            if (!Schematics.has(s)) { status = "schematicInvalid"; return; }
            if (!Schematics.deployed(s)) { status = "schematicNotPlaced"; return; }
            Printer p = Schematics.printer(world, s);
            if (p == null || p.of.blocks.isEmpty() && p.of.entities.isEmpty()) { status = p == null ? "schematicErrored" : "schematicExpired"; items.setStackInSlot(0, ItemStack.EMPTY); items.setStackInSlot(1, new ItemStack(AllContent.EMPTY_SCHEMATIC)); return; }
            if (p.anchor.distanceSq(pos) > 256 * 256) { status = "targetOutsideRange"; return; }
            find();
            printer = p;
            state = PAUSED;
            status = "ready";
            count();
            toPlace += placed;
        }
        private void reset() { printer = null; target = null; missing = ItemStack.EMPTY; unloaded = false; placed = toPlace = 0; told = true; }
        private void finished() {
            items.setStackInSlot(0, ItemStack.EMPTY);
            items.setStackInSlot(1, new ItemStack(AllContent.EMPTY_SCHEMATIC, items.getStackInSlot(1).getCount() + 1));
            state = STOPPED;
            status = "finished";
            reset();
            world.playSound(null, pos, FINISH, SoundCategory.BLOCKS, 1, 1);
        }

        private boolean take(Need n, boolean simulate) {
            if (creative) return true;
            if (n.wears) {
                for (IItemHandler h : around) for (int i = 0; i < h.getSlots(); i++) {
                    ItemStack s = h.extractItem(i, 1, true);
                    if (s.isEmpty() || !n.fits(s)) continue;
                    if (simulate) return true;
                    s = h.extractItem(i, 1, false);
                    if (!s.attemptDamageItem(1, world.rand, null)) { s = h.insertItem(i, s, false); ItemHandlerHelper.insertItem(h, s, false); }
                    return true;
                }
                return false;
            }
            int left = n.stack.getCount();
            for (IItemHandler h : around) { left -= ItemMoves.take(h, n::fits, left, true).getCount(); if (left <= 0) break; }
            if (left > 0) return false;
            if (simulate) return true;
            left = n.stack.getCount();
            for (IItemHandler h : around) { left -= ItemMoves.take(h, n::fits, left, false).getCount(); if (left <= 0) break; }
            return true;
        }
        private void refuel() {
            if (creative || fuel > 0) return;
            ItemStack s = items.getStackInSlot(4);
            if (!s.isEmpty()) items.extractItem(4, 1, false);
            else {
                boolean got = false;
                for (IItemHandler h : around) if (!got) got = !ItemMoves.take(h, i -> i.getItem() == Items.GUNPOWDER, 1, false).isEmpty();
                if (!got) return;
            }
            fuel += CreateConfig.shotsPerGunpowder;
            if (status.equals("noGunpowder")) { if (placed > 0) state = RUNNING; status = "ready"; }
            told = true;
        }

        // ---- the list of what it takes ----

        private void count(Map<String, int[]> m, ItemStack s, int n) {
            String k = s.getItem().getRegistryName() + "@" + (s.getHasSubtypes() ? s.getMetadata() : 0);
            kinds.putIfAbsent(k, ItemHandlerHelper.copyStackWithSize(s, 1));
            m.computeIfAbsent(k, x -> new int[1])[0] += n;
        }
        private void add(@Nullable List<Need> l) { if (l != null) for (Need n : l) count(n.wears ? wear : need, n.stack, n.wears ? 1 : n.stack.getCount()); }
        private void count() {
            need.clear(); wear.clear(); have.clear(); kinds.clear();
            partly = false;
            toPlace = 0;
            for (MovedBlock b : printer.of.blocks.values()) {
                if (!world.isBlockLoaded(printer.anchor.add(b.pos))) { partly = true; continue; }
                if (!printer.fits(world, b.pos, this::may)) continue;
                List<Need> l = printer.needs(b);
                if (l == null || l.isEmpty()) continue;
                add(l);
                toPlace++;
            }
            for (NBTTagCompound t : printer.of.entities) { List<Need> l = ItemCost.ofEntity(t.getCompoundTag("nbt")); if (l != null) { add(l); toPlace++; } }
            find();
            for (IItemHandler h : around) for (int i = 0; i < h.getSlots(); i++) { ItemStack s = h.getStackInSlot(i); if (!s.isEmpty() && !h.extractItem(i, 1, true).isEmpty()) count(have, s, s.getCount()); }
        }
        private void list() {
            if (printer == null) { if (state == STOPPED && Schematics.deployed(items.getStackInSlot(0)) && !items.getStackInSlot(2).isEmpty()) { begin(items.getStackInSlot(0)); if (printer == null) return; } else return; }
            ItemStack out = items.getStackInSlot(3);
            if (items.getStackInSlot(2).isEmpty() || out.getCount() >= Math.min(64, out.isEmpty() ? 64 : out.getMaxStackSize())) { if (paper != 0) told = true; paper = 0; listed = false; return; }
            if (paper < 1) { paper += .05f; told = true; return; }
            paper = 0;
            if (!listed) { int all = toPlace; count(); toPlace = all; }
            listed = true;
            boolean board = items.extractItem(2, 1, false).getItem() == Item.getItemFromBlock(AllContent.CLIPBOARD);
            ItemStack s = written(board);
            s.setCount(out.getCount() + 1);
            items.setStackInSlot(3, s);
            told = true;
        }
        private ItemStack written(boolean board) {
            List<String> open = new ArrayList<>(), done = new ArrayList<>();
            Map<String, Integer> amount = new HashMap<>();
            Set<String> all = new HashSet<>(need.keySet());
            all.addAll(wear.keySet());
            List<String> keys = new ArrayList<>(all);
            keys.sort(Comparator.comparing(k -> kinds.get(k).getDisplayName().toLowerCase(Locale.ROOT)));
            for (String k : keys) {
                int n = need.containsKey(k) ? need.get(k)[0] : 0;
                if (wear.containsKey(k)) n += (int) Math.ceil(wear.get(k)[0] / (double) Math.max(1, kinds.get(k).getMaxDamage()));
                int left = n - (have.containsKey(k) ? have.get(k)[0] : 0);
                amount.put(k, left <= 0 ? n : left);
                (left <= 0 ? done : open).add(k);
            }
            int each = board ? 7 : 5;
            List<List<Clipboard.Entry>> pages = new ArrayList<>();
            NBTTagList book = new NBTTagList();
            List<Clipboard.Entry> page = new ArrayList<>();
            ITextComponent text = new TextComponentString("");
            if (partly) {
                ITextComponent t = new TextComponentTranslation("create.materialChecklist.blocksNotLoaded");
                t.getStyle().setColor(TextFormatting.RED);
                page.add(new Clipboard.Entry(false, t.getUnformattedText()));
                book.appendTag(new NBTTagString(ITextComponent.Serializer.componentToJson(new TextComponentString("\n").appendSibling(t))));
            }
            int n = 0;
            for (List<String> l : Arrays.asList(open, done)) for (String k : l) {
                boolean ok = l == done;
                ItemStack i = kinds.get(k);
                if (n++ == each) {
                    n = 1;
                    page.add(new Clipboard.Entry(ok, ">>>"));
                    pages.add(page);
                    page = new ArrayList<>();
                    text.appendSibling(colored("\n >>>", ok ? TextFormatting.DARK_GREEN : TextFormatting.BLUE));
                    book.appendTag(new NBTTagString(ITextComponent.Serializer.componentToJson(text)));
                    text = new TextComponentString("");
                }
                int a = amount.get(k), m = i.getMaxStackSize();
                String counts = " | " + a / m + "\u25A4 +" + a % m;
                Clipboard.Entry e = new Clipboard.Entry(ok, i.getDisplayName() + "\n x" + a + counts);
                e.icon = i.copy();
                e.amount = ok ? 0 : a;
                page.add(e);
                ITextComponent name = colored(i.getDisplayName() + (ok ? " \u2714" : ""), ok ? TextFormatting.DARK_GREEN : TextFormatting.BLUE);
                name.getStyle().setHoverEvent(new net.minecraft.util.text.event.HoverEvent(net.minecraft.util.text.event.HoverEvent.Action.SHOW_ITEM, new TextComponentString(i.writeToNBT(new NBTTagCompound()).toString())));
                text.appendSibling(name).appendSibling(colored("\n x" + a, TextFormatting.BLACK)).appendSibling(colored(counts + "\n", TextFormatting.GRAY));
            }
            pages.add(page);
            book.appendTag(new NBTTagString(ITextComponent.Serializer.componentToJson(text)));
            ItemStack s;
            if (board) s = Clipboard.written(pages, true);
            else {
                s = new ItemStack(Items.WRITTEN_BOOK);
                NBTTagCompound t = new NBTTagCompound();
                t.setTag("pages", book);
                t.setString("title", TextFormatting.BLUE + "Material Checklist");
                t.setString("author", "Schematicannon");
                t.setBoolean("resolved", true);
                s.setTagCompound(t);
            }
            s.setTranslatableName("create.materialChecklist");
            return s;
        }
        private static ITextComponent colored(String s, TextFormatting c) { ITextComponent t = new TextComponentString(s); t.getStyle().setColor(c); return t; }

        // ---- saved ----

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            t.setTag("Inventory", items.serializeNBT());
            t.setInteger("State", state);
            t.setInteger("Fuel", fuel);
            t.setInteger("Placed", placed);
            t.setInteger("ToPlace", toPlace);
            t.setInteger("Options", options());
            t.setFloat("Paper", paper);
            t.setFloat("Yaw", yaw);
            t.setString("Status", status);
            if (!missing.isEmpty()) t.setTag("Missing", missing.writeToNBT(new NBTTagCompound()));
            NBTTagList l = new NBTTagList();
            for (Shot s : flying) l.appendTag(s.write());
            t.setTag("Flying", l);
            return super.writeToNBT(t);
        }
        @Override public NBTTagCompound getUpdateTag() { NBTTagCompound t = super.getUpdateTag(); if (target != null) t.setLong("Target", target.toLong()); t.setBoolean("Creative", creative); return t; }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            items.deserializeNBT(t.getCompoundTag("Inventory"));
            state = t.getInteger("State");
            fuel = t.getInteger("Fuel");
            placed = t.getInteger("Placed");
            toPlace = t.getInteger("ToPlace");
            options(t.getInteger("Options"));
            paper = t.getFloat("Paper");
            yaw = t.getFloat("Yaw");
            status = t.getString("Status");
            missing = new ItemStack(t.getCompoundTag("Missing"));
            target = t.hasKey("Target") ? BlockPos.fromLong(t.getLong("Target")) : null;
            creative = t.getBoolean("Creative");
            // those that are already in the air fly on smoothly
            List<Shot> was = new ArrayList<>(flying);
            flying.clear();
            for (NBTBase b : t.getTagList("Flying", 10)) {
                Shot s = Shot.read((NBTTagCompound) b);
                Shot old = null;
                for (Shot o : was) if (o.to.equals(s.to) && Math.abs(o.left - s.left) < 5) old = o;
                if (old == null && s.left == s.total) fresh = true;
                flying.add(old == null ? s : old);
            }
        }
        @Override public AxisAlignedBB getRenderBoundingBox() {
            // an endless box is never inside the view: its corners give no number there
            AxisAlignedBB b = new AxisAlignedBB(pos).grow(3);
            for (Shot s : flying) b = b.union(new AxisAlignedBB(s.to).expand(0, 1.2 * Math.sqrt(s.to.distanceSq(pos)), 0));
            return b;
        }
        @Override public double getMaxRenderDistanceSquared() { return 128 * 128; }
        @Override public boolean hasCapability(net.minecraftforge.common.capabilities.Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
        @SuppressWarnings("unchecked")
        @Nullable @Override public <T> T getCapability(net.minecraftforge.common.capabilities.Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? (T) items : super.getCapability(c, f); }
    }

    public static class Menu extends GhostMenu {
        public final Tile tile;
        private static final int[] X = {15, 171, 134, 174, 15}, Y = {65, 65, 19, 19, 19};
        static boolean fits(int i, ItemStack s) { return i == 0 ? s.getItem() == AllContent.SCHEMATIC : i == 2 ? s.getItem() == Item.getItemFromBlock(AllContent.CLIPBOARD) || s.getItem() == Items.BOOK || s.getItem() == Items.WRITTEN_BOOK : i == 4 && s.getItem() == Items.GUNPOWDER; }
        Menu(EntityPlayer p, Tile t) {
            super(p, null, 37, 161);
            tile = t;
            for (int i = 0; i < 5; i++) { int k = i; addSlotToContainer(new SlotItemHandler(t.items, i, X[i], Y[i]) { @Override public boolean isItemValid(ItemStack s) { return fits(k, s); } }); }
        }
        @Override
        public ItemStack transferStackInSlot(EntityPlayer p, int id) {
            Slot s = inventorySlots.get(id);
            ItemStack i = s.getStack();
            if (i.isEmpty()) return ItemStack.EMPTY;
            if (id >= FIRST) mergeItemStack(i, 0, FIRST, true);
            else for (int k : new int[]{0, 2, 4}) if (fits(k, i)) mergeItemStack(i, FIRST + k, FIRST + k + 1, false);
            if (i.isEmpty()) s.putStack(ItemStack.EMPTY); else s.onSlotChanged();
            return ItemStack.EMPTY;
        }
        @Override public void message(NBTTagCompound t) { tile.set(t.getInteger("Option")); }
        @Override public boolean canInteractWith(EntityPlayer p) { return !tile.isInvalid() && p.getDistanceSqToCenter(tile.getPos()) < 64; }
    }
}
