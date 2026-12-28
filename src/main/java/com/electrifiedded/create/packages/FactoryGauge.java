/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.packages;

import net.minecraft.block.SoundType;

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

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;

import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.filter.ItemFilter;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;

/** Up to four gauges in one block: each watches how much there is of an item and orders what it is made of, or refills the inventory of a packager. */
public class FactoryGauge extends ModernBlock implements IWrenchable {
    public FactoryGauge(ModernSpec s) {
        super(s, ModernProps.FACE, ModernProps.FACING4);
        shape(b -> ModernShapes.towards(box(0, 0, 0, 16, 2, 16), out(b)));
        collision(b -> null);
    }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return false; }
    @Override
    public void sneakWrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) {
        Tile t = at(w, p);
        Vec3d v = aim(w, p, e);
        if (t == null || v == null || w.isRemote) return;
        Panel q = t.panels[slotAt(s, v)];
        if (!q.active) return;
        if (!e.isCreative()) ItemHandlerHelper.giveItemToPlayer(e, new ItemStack(this));
        t.remove(q.slot);
    }
    public static EnumFacing out(IBlockState s) { return StockLink.out(s); }
    @Nullable public static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }

    // slots: 0 top left, 1 top right, 2 bottom left, 3 bottom right
    public static int slotX(int slot) { return slot == 0 || slot == 2 ? 1 : 0; }
    public static int slotY(int slot) { return slot < 2 ? 1 : 0; }
    /** degrees about x and then y that bring the flat model to the wall */
    public static float pitch(IBlockState s) { ModernProps.AttachFace f = s.getValue(ModernProps.FACE); return f == ModernProps.AttachFace.CEILING ? 180 : f == ModernProps.AttachFace.FLOOR ? 0 : 90; }
    public static float yaw(IBlockState s) { return (s.getValue(ModernProps.FACE) == ModernProps.AttachFace.CEILING ? 180 : 0) + turn(s.getValue(ModernProps.FACING4)); }
    private static float turn(EnumFacing f) { return f == EnumFacing.NORTH ? 180 : f == EnumFacing.SOUTH ? 0 : -f.getHorizontalAngle(); }
    private static Vec3d x(Vec3d v, float deg) { double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a); return new Vec3d(v.x, v.y * c - v.z * s, v.z * c + v.y * s); }
    private static Vec3d y(Vec3d v, float deg) { double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a); return new Vec3d(v.x * c + v.z * s, v.y, v.z * c - v.x * s); }
    /** from the plane of the gauges to the block, around the origin */
    public static Vec3d toWall(IBlockState s, Vec3d v) { return y(x(y(v, 180), pitch(s)), yaw(s)); }
    static Vec3d fromWall(IBlockState s, Vec3d v) { return y(x(y(v, -yaw(s)), -pitch(s)), 180); }
    public static Vec3d middle(IBlockState s, int slot) { return toWall(s, new Vec3d(-.25 + slotX(slot) * .5, 1.5 / 16 - .5, -.25 + slotY(slot) * .5)).add(.5, .5, .5); }
    public static AxisAlignedBB boxOf(IBlockState s, int slot) {
        Vec3d v = toWall(s, new Vec3d(-.25 + slotX(slot) * .5, 1 / 16. - .5, -.25 + slotY(slot) * .5)).add(.5, .5, .5);
        EnumFacing.Axis a = out(s).getAxis();
        double w = 4 / 16., t = 1 / 16.;
        return com.electrifiedded.archaiclib.modern.rail.RailMath.box(v, v).grow(a == EnumFacing.Axis.X ? t : w, a == EnumFacing.Axis.Y ? t : w, a == EnumFacing.Axis.Z ? t : w);
    }
    public static int slotAt(IBlockState s, Vec3d hit) { int r = 0; double best = 99; for (int i = 0; i < 4; i++) { double d = middle(s, i).squareDistanceTo(hit); if (d < best) { best = d; r = i; } } return r; }

    @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) { Tile t = at(w, p); AxisAlignedBB b = null; if (t != null) for (Panel q : t.panels) if (q.active) b = b == null ? boxOf(s, q.slot) : b.union(boxOf(s, q.slot)); return b == null ? super.getBoundingBox(s, w, p) : b; }
    @Nullable @Override public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos p, Vec3d a, Vec3d b) { Tile t = at(w, p); List<AxisAlignedBB> l = new ArrayList<>(); if (t != null) for (Panel q : t.panels) if (q.active) l.add(boxOf(s, q.slot)); return l.isEmpty() ? super.collisionRayTrace(s, w, p, a, b) : ModernShapes.trace(p, a, b, l); }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        IBlockState s = getDefaultState().withProperty(ModernProps.FACE, side == EnumFacing.UP ? ModernProps.AttachFace.FLOOR : side == EnumFacing.DOWN ? ModernProps.AttachFace.CEILING : ModernProps.AttachFace.WALL);
        return s.withProperty(ModernProps.FACING4, side.getAxis().isHorizontal() ? side : side == EnumFacing.UP ? e.getHorizontalFacing().getOpposite() : e.getHorizontalFacing());
    }
    @Override public boolean canPlaceBlockOnSide(World w, BlockPos p, EnumFacing side) { return super.canPlaceBlockOnSide(w, p, side) && holds(w, p.offset(side.getOpposite())); }
    private static boolean holds(World w, BlockPos p) { return w.getBlockState(p).getCollisionBoundingBox(w, p) != null; }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) { if (!w.isRemote && !holds(w, p.offset(out(s).getOpposite()))) w.destroyBlock(p, true); }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack h = e.getHeldItem(hand);
        Tile t = at(w, p);
        if (h.getItem() != Item.getItemFromBlock(this) || t == null) return h.getItem() != AllContent.WRENCH && Block.getBlockFromItem(h.getItem()) == Blocks.AIR;
        // one more gauge in the same block
        int slot = slotAt(s, new Vec3d(hx, hy, hz));
        if (t.panels[slot].active) return false;
        if (w.isRemote) return true;
        if (StockLink.OfItem.net(h) == null) { Shop.say(e, "factory_panel.tune_before_placing", null); return true; }
        t.add(slot, StockLink.OfItem.net(h));
        StockLink.OfItem.say(e, "connected");
        SoundType q = getSoundType(s, w, p, e);
        w.playSound(null, p, q.getPlaceSound(), SoundCategory.BLOCKS, (q.getVolume() + 1) / 2, q.getPitch() * .8f);
        if (!e.isCreative()) h.shrink(1);
        return true;
    }
    @Nullable private static Vec3d aim(World w, BlockPos p, EntityPlayer e) { Vec3d a = e.getPositionEyes(1); RayTraceResult r = w.getBlockState(p).collisionRayTrace(w, p, a, a.add(e.getLookVec().scale(7))); return r == null ? null : r.hitVec.subtract(new Vec3d(p)); }
    /** only the gauge that was hit */
    @Override
    public boolean removedByPlayer(IBlockState s, World w, BlockPos p, EntityPlayer e, boolean harvest) {
        Tile t = at(w, p);
        Vec3d v = aim(w, p, e);
        if (t == null || t.count() < 2 || v == null) return super.removedByPlayer(s, w, p, e, harvest);
        if (w.isRemote) return false;
        Panel q = t.panels[slotAt(s, v)];
        if (!q.active) return false;
        t.remove(q.slot);
        if (!e.isCreative()) spawnAsEntity(w, p, new ItemStack(this));
        return false;
    }
    @Override public int quantityDropped(IBlockState s, int fortune, Random r) { return 1; }
    @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (t != null && !w.isRemote) { for (int i = 1; i < t.count(); i++) spawnAsEntity(w, p, new ItemStack(this)); for (Panel q : t.panels) if (q.active) q.disconnect(); } super.breakBlock(w, p, s); }

    public static class OfItem extends StockLink.OfItem {
        public OfItem(Block b) { super(b); }
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing f, float hx, float hy, float hz) {
            if (net(p.getHeldItem(h)) == null) { if (!w.isRemote) { w.playSound(null, pos, com.electrifiedded.create.equipment.AllEquipment.DENY, SoundCategory.BLOCKS, 1, 1); Shop.say(p, "factory_panel.tune_before_placing", null); } return EnumActionResult.FAIL; }
            return super.onItemUse(p, w, pos, h, f, hx, hy, hz);
        }
        @Override
        public boolean placeBlockAt(ItemStack s, EntityPlayer p, World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, IBlockState st) {
            if (!super.placeBlockAt(s, p, w, pos, side, hx, hy, hz, st)) return false;
            Tile t = at(w, pos);
            // the hit is on the block that was clicked
            EnumFacing o = out(st);
            Vec3d v = new Vec3d(o.getAxis() == EnumFacing.Axis.X ? (o == EnumFacing.EAST ? 0 : 1) : hx, o.getAxis() == EnumFacing.Axis.Y ? (o == EnumFacing.UP ? 0 : 1) : hy, o.getAxis() == EnumFacing.Axis.Z ? (o == EnumFacing.SOUTH ? 0 : 1) : hz);
            if (t != null && !w.isRemote) t.add(slotAt(st, v), net(s));
            return true;
        }
    }

    /** a gauge in the world */
    // ---- an item for a gauge that has none, for those who have only a picture of it ----

    private static final String MENU = "create:factory_gauge";
    static void install() { ModernMenus.container(MENU, FactoryGauge::menu, (p, x, y, z) -> Client.screen(menu(p, x, y, z))); }
    @Nullable private static ItemMenu menu(EntityPlayer p, int x, int y, int z) { Panel q = new Spot(new BlockPos(x, y >> 2, z), y & 3).in(p.world); return q == null ? null : new ItemMenu(p, q); }
    private static final class Client { static Object screen(@Nullable ItemMenu m) { return m == null ? null : new com.electrifiedded.create.client.GuiGaugeItem(m); } }
    public static final class ItemMenu extends GhostMenu {
        private final Panel panel;
        private final ItemStackHandler shown = new ItemStackHandler(1);
        ItemMenu(EntityPlayer p, Panel q) { super(p, null, 13, 112); panel = q; addSlotToContainer(new Ghost(shown, 0, 74, 28)); }
        @Override public boolean canInteractWith(EntityPlayer p) { return panel.active && !panel.tile.isInvalid() && p.getDistanceSqToCenter(panel.tile.getPos()) < 64; }
        @Override
        public void onContainerClosed(EntityPlayer p) {
            super.onContainerClosed(p);
            ItemStack s = shown.getStackInSlot(0);
            if (p.world.isRemote || s.isEmpty() || !panel.active || panel.tile.isInvalid() || !panel.item.isEmpty() || !Logistics.mayUse(panel.net, p)) return;
            if (s.getItem() instanceof ItemFilter) { Shop.say(p, "logistics.filter.invalid_item", TextFormatting.RED); p.world.playSound(null, p.getPosition(), com.electrifiedded.create.equipment.AllEquipment.DENY, SoundCategory.PLAYERS, 1, 1); return; }
            panel.item = ItemHandlerHelper.copyStackWithSize(s, 1);
            p.world.playSound(null, panel.tile.getPos(), SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, .25f, .1f);
            panel.tile.sync();
        }
    }

    public static final class Spot {
        public final BlockPos pos; public final int slot;
        public Spot(BlockPos p, int s) { pos = p; slot = s; }
        @Override public boolean equals(Object o) { return o instanceof Spot && ((Spot) o).slot == slot && ((Spot) o).pos.equals(pos); }
        @Override public int hashCode() { return pos.hashCode() * 4 + slot; }
        public NBTTagCompound write() { NBTTagCompound t = new NBTTagCompound(); t.setLong("Pos", pos.toLong()); t.setByte("Slot", (byte) slot); return t; }
        public static Spot read(NBTTagCompound t) { return new Spot(BlockPos.fromLong(t.getLong("Pos")), t.getByte("Slot") & 3); }
        @Nullable public Panel in(World w) { Tile t = w.isBlockLoaded(pos) ? FactoryGauge.at(w, pos) : null; return t == null || !t.panels[slot].active ? null : t.panels[slot]; }
    }
    /** An arrow between two gauges, or a gauge and a link. */
    public static final class Arrow {
        public Spot from; public int amount = 1, bend = -1; public boolean ok = true;
        private List<EnumFacing> path; private int pathBend = -9;
        public Arrow(Spot f) { from = f; }
        NBTTagCompound write() { NBTTagCompound t = from.write(); t.setInteger("Amount", amount); t.setInteger("Bend", bend); return t; }
        static Arrow read(NBTTagCompound t) { Arrow a = new Arrow(Spot.read(t)); a.amount = t.getInteger("Amount"); a.bend = t.getInteger("Bend"); return a; }
        public Vec3d way(IBlockState s, Spot to) { Vec3d d = fromWall(s, new Vec3d(to.pos.subtract(from.pos))); return new Vec3d(d.x + (slotX(to.slot) - slotX(from.slot)) * .5, 0, d.z + (slotY(to.slot) - slotY(from.slot)) * .5); }
        /** steps of half a block in the plane, from the target back */
        public List<EnumFacing> path(World w, IBlockState s, Spot to) {
            if (path != null && !path.isEmpty() && pathBend == bend) return path;
            pathBend = bend;
            Vec3d d = way(s, to), start = middle(s, to.slot).add(new Vec3d(to.pos));
            int dx = MathHelper.floor(d.x * 2 + .1), dz = MathHelper.floor(d.z * 2 + .1);
            for (int mode = 0; mode <= 4; mode++) {
                if (bend != -1 && mode != bend) continue;
                boolean last = mode == 4;
                int ax = 0, az = 0, bx = dx, bz = dz;
                if (mode > 1) {
                    boolean fx = d.x > 0 ^ mode % 2 == 1, fz = d.z > 0 ^ mode % 2 == 0;
                    int cx = -Math.floorDiv(-dx, 2), cz = -Math.floorDiv(-dz, 2), ox = Math.floorDiv(dx, 2), oz = Math.floorDiv(dz, 2);
                    ax = fx ? ox : cx; az = fz ? oz : cz; bx = fx ? cx : ox; bz = fz ? cz : oz;
                }
                List<EnumFacing> l = new ArrayList<>();
                EnumFacing before = null;
                for (int part = 0; part < 2; part++) {
                    int x = part == 0 ? ax : bx, z = part == 0 ? az : bz;
                    boolean zFirst = last ? Math.abs(z) > Math.abs(x) : mode % 2 == 1;
                    EnumFacing[] order = zFirst ? new EnumFacing[]{EnumFacing.SOUTH, EnumFacing.NORTH, EnumFacing.WEST, EnumFacing.EAST} : new EnumFacing[]{EnumFacing.WEST, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.NORTH};
                    EnumFacing now = null;
                    for (int i = 0; i < 100 && (x != 0 || z != 0); i++) {
                        for (EnumFacing f : order) { if (before != null && f == before.getOpposite()) continue; if (now == null || Math.abs(x + f.getXOffset()) + Math.abs(z + f.getZOffset()) < Math.abs(x + now.getXOffset()) + Math.abs(z + now.getZOffset())) now = f; }
                        before = now;
                        x += now.getXOffset(); z += now.getZOffset();
                        l.add(now);
                    }
                }
                path = l;
                if (bend != -1 || last) break;
                boolean free = true;
                double tx = 0, tz = 0;
                for (int i = 0; i < l.size() - 1 && free; i++) { tx += l.get(i).getXOffset() * .5; tz += l.get(i).getZOffset() * .5; Vec3d v = start.add(toWall(s, new Vec3d(tx, 0, tz))); BlockPos q = new BlockPos(v); free = at(w, q) == null || !at(w, q).panels[slotAt(s, v.subtract(new Vec3d(q)))].active; if (free) free = !w.collidesWithAnyBlock(com.electrifiedded.archaiclib.modern.rail.RailMath.box(v, v).grow(1 / 128.)); }
                if (free) break;
            }
            return path;
        }
    }
    /** a block besides the gauges that can be connected with them */
    public interface Partner {
        /** it stops the gauge while it is powered */
        boolean gaugeReads();
        boolean gaugePowered();
        /** the gauge has changed; {@code null} = not all are loaded */
        void gaugeChanged(@Nullable Boolean satisfied);
        Set<Spot> gauges();
        boolean gaugeDisplay();
        EnumFacing gaugeSide();
        /** call it when the block is broken */
        default void onBlockGone() {}
    }
    /** for breakBlock of a partner, before its tile goes */
    public static void broken(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); if (!w.isRemote && t instanceof Partner) ((Partner) t).onBlockGone(); }
    public static NBTTagList write(Collection<Spot> l) { NBTTagList t = new NBTTagList(); for (Spot s : l) t.appendTag(s.write()); return t; }
    public static void read(Collection<Spot> l, NBTTagList t) { l.clear(); for (NBTBase b : t) l.add(Spot.read((NBTTagCompound) b)); }
    /** the gauges tell a partner whether one of them is satisfied */
    public static void tellPartner(World w, Partner p) {
        Boolean r = false;
        for (Iterator<Spot> i = p.gauges().iterator(); i.hasNext(); ) { Spot s = i.next(); if (!w.isBlockLoaded(s.pos)) { r = null; break; } Panel q = s.in(w); if (q == null) { i.remove(); continue; } if (q.satisfied && q.count != 0) r = true; }
        p.gaugeChanged(r);
    }
    public static void partnerGone(World w, Partner p, BlockPos at) { for (Spot s : new ArrayList<>(p.gauges())) { Panel q = s.in(w); if (q != null) { q.links.remove(at); q.tile().sync(); } } }

    public static final class Panel implements IValueBox {
        private final Tile tile;
        public final int slot;
        public boolean active;
        public ItemStack item = ItemStack.EMPTY;
        public int count;
        /** counts items, else stacks */
        public boolean single = true;
        public UUID net = UUID.randomUUID();
        public final Map<Spot, Arrow> inputs = new LinkedHashMap<>();
        public final Map<BlockPos, Arrow> links = new LinkedHashMap<>();
        public final Set<Spot> outputs = new LinkedHashSet<>();
        public List<ItemStack> craft = new ArrayList<>();
        public boolean satisfied, promised, waiting, paused;
        public String address = "";
        public int makes = 1, keep = -1, inStock, coming;
        private int missing, timer, lazy;
        private boolean forget;
        final Logistics.Promises own = new Logistics.Promises();
        /** client: the lamp */
        public float glow, glowBefore;
        Panel(Tile t, int s) { tile = t; slot = s; }
        public Tile tile() { return tile; }
        public Spot spot() { return new Spot(tile.getPos(), slot); }
        private World w() { return tile.getWorld(); }

        void tick() {
            if (!active) return;
            if (lazy-- <= 0) { lazy = 40; readLinks(); }
            watch();
            order();
        }
        public void readLinks() {
            boolean on = false;
            for (BlockPos p : links.keySet()) { if (!w().isBlockLoaded(p)) return; TileEntity t = w().getTileEntity(p); if (!(t instanceof Partner)) return; on |= ((Partner) t).gaugeReads() && ((Partner) t).gaugePowered(); }
            if (on == paused) return;
            paused = on;
            timer = 1;
            tile.sync();
        }
        private void tell() { for (BlockPos p : links.keySet()) { TileEntity t = w().isBlockLoaded(p) ? w().getTileEntity(p) : null; if (t instanceof Partner && !((Partner) t).gaugeReads()) tellPartner(w(), (Partner) t); } }
        private int want() { return count * (single ? 1 : item.getMaxStackSize()); }
        private void watch() {
            BlockPackager.Tile p = tile.packager();
            int miss = tile.refills ? p == null ? 1 : 0 : Logistics.missing(net);
            int have = item.isEmpty() ? 0 : tile.refills ? p == null ? 0 : p.available().count(item) : Logistics.stock(net, !tile.refills && miss == 0 && missing != 0).count(item);
            Logistics.Promises q = tile.refills ? own : Logistics.promises(net);
            if (forget && q != null) { q.clear(item); timer = CreateConfig.gaugeTimer / 2; forget = false; }
            int due = item.isEmpty() || q == null ? 0 : q.count(item, keep == -1 ? -1 : keep == 0 ? 600 : keep * 1200);
            boolean ok = item.isEmpty() || have >= want(), soon = item.isEmpty() || (long) have + due >= want(), wait = miss > 0;
            if (have == inStock && due == coming && miss == missing && ok == satisfied && soon == promised && wait == waiting) return;
            if (!satisfied && ok && want() > 0) { w().playSound(null, tile.getPos(), com.electrifiedded.create.equipment.AllEquipment.CONFIRM, SoundCategory.BLOCKS, .075f, 1); w().playSound(null, tile.getPos(), Shop.CONFIRM_2, SoundCategory.BLOCKS, .125f, .575f); }
            boolean say = ok != satisfied;
            inStock = have; coming = due; missing = miss; satisfied = ok; promised = soon; waiting = wait;
            tile.sync();
            if (say) tell();
        }
        private void order() {
            if (inputs.isEmpty() && !tile.refills) return;
            if (tile.refills) own.tick();
            if (satisfied || promised || waiting || paused) return;
            if (timer > 0) { timer = Math.min(timer, CreateConfig.gaugeTimer) - 1; return; }
            timer = CreateConfig.gaugeTimer;
            if (address.trim().isEmpty()) return;
            if (tile.refills) { refill(); return; }
            Map<UUID, Stock> need = new LinkedHashMap<>();
            for (Arrow a : inputs.values()) {
                Panel p = a.from.in(w());
                if (p == null) return;
                if (p.item.isEmpty()) { effect(a.from, false); return; }
                need.computeIfAbsent(p.net, k -> new Stock()).add(p.item, a.amount);
            }
            boolean fails = false;
            for (Arrow a : inputs.values()) { Panel p = a.from.in(w()); int n = need.get(p.net).count(p.item); boolean ok = n > 0 && Logistics.stock(p.net, true).count(p.item) >= n; effect(a.from, ok); fails |= !ok; }
            if (fails) return;
            List<Box.Order.Craft> how = new ArrayList<>();
            if (!craft.isEmpty()) how.add(new Box.Order.Craft(craft, 1));
            List<Map<BlockPackager.Tile, List<Logistics.Request>>> all = new ArrayList<>();
            for (Map.Entry<UUID, Stock> e : need.entrySet()) all.add(Logistics.plan(e.getKey(), new Box.Order(e.getValue().entries(), how), null, address));
            for (Map<BlockPackager.Tile, List<Logistics.Request>> m : all) if (Logistics.busy(m, Logistics.RESTOCK)) return;
            for (Map<BlockPackager.Tile, List<Logistics.Request>> m : all) Logistics.send(m);
            com.electrifiedded.create.AllAwards.give(tile, "factory_gauge");
            Logistics.Promises q = Logistics.promises(net);
            if (q != null) q.add(item, makes);
        }
        private void refill() {
            BlockPackager.Tile p = tile.packager();
            if (item.isEmpty() || p == null || p.inventoryKey() == null) return;
            int have = Logistics.stockOf(net, item, p.inventoryKey());
            if (have == 0) { effect(spot(), false); return; }
            int n = Math.min(have, MathHelper.clamp(want() - coming - inStock, 0, item.getMaxStackSize() * 9));
            if (n <= 0) return;
            effect(spot(), true);
            if (Logistics.send(net, Logistics.RESTOCK, new Box.Order(new ArrayList<>(Collections.singletonList(new Stock.Entry(item, n)))), p.inventoryKey(), address)) own.add(item, n);
        }
        private void effect(Spot from, boolean ok) { NBTTagCompound t = new NBTTagCompound(); t.setTag("From", from.write()); t.setTag("To", spot().write()); t.setBoolean("Ok", ok); BlockPos p = tile.getPos(); CreateNet.around(w(), p.getX(), p.getY(), p.getZ(), 64, "gauge_effect", t); }

        void connect(Spot from) {
            TileEntity l = w().isBlockLoaded(from.pos) ? w().getTileEntity(from.pos) : null;
            if (l instanceof Partner) { links.put(from.pos, new Arrow(from)); ((Partner) l).gauges().add(spot()); l.markDirty(); tile.sync(); if (!((Partner) l).gaugeReads()) tellPartner(w(), (Partner) l); readLinks(); return; }
            Panel p = from.in(w());
            if (tile.refills || inputs.size() >= 9 || p == null || p == this) return;
            p.outputs.add(spot());
            p.tile.sync();
            inputs.put(from, new Arrow(from));
            tile.sync();
        }
        void unlink() { for (BlockPos p : links.keySet()) { TileEntity t = w().isBlockLoaded(p) ? w().getTileEntity(p) : null; if (t instanceof Partner) { ((Partner) t).gauges().remove(spot()); tellPartner(w(), (Partner) t); t.markDirty(); } } links.clear(); }
        void disconnect() {
            unlink();
            for (Spot s : inputs.keySet()) { Panel p = s.in(w()); if (p != null) { p.outputs.remove(spot()); p.tile.sync(); } }
            for (Spot s : outputs) { Panel p = s.in(w()); if (p != null) { p.inputs.remove(spot()); p.tile.sync(); } }
            inputs.clear();
            outputs.clear();
        }
        void reset() { count = 0; satisfied = promised = false; address = ""; makes = 1; keep = -1; item = ItemStack.EMPTY; craft = new ArrayList<>(); }
        /** to another place on the same surface, with all its arrows */
        void move(Spot to, EntityPlayer by) {
            World w = w();
            if (!w.isBlockLoaded(to.pos) || to.in(w) != null || !w.isBlockModifiable(by, to.pos)) return;
            IBlockState mine = w.getBlockState(tile.getPos()), there = w.getBlockState(to.pos);
            boolean gauge = there.getBlock() == mine.getBlock();
            if (gauge ? there != mine : !there.getBlock().isReplaceable(w, to.pos) || !holds(w, to.pos.offset(out(mine).getOpposite()))) return;
            List<BlockPos> ends = new ArrayList<>(links.keySet());
            for (Spot s : inputs.keySet()) ends.add(s.pos);
            for (Spot s : outputs) ends.add(s.pos);
            for (BlockPos p : ends) if (p.distanceSq(to.pos) > 24 * 24) return;
            if (!gauge) w.setBlockState(to.pos, mine);
            Tile n = at(w, to.pos);
            if (n == null) return;
            Spot old = spot();
            NBTTagCompound data = write(false);
            Panel q = n.panels[to.slot];
            q.read(data);
            q.own.read(own.write());
            for (Spot s : outputs) { Panel p = s.in(w); if (p != null) { Arrow a = p.inputs.remove(old); if (a != null) { a.from = to; p.inputs.put(to, a); } p.tile.sync(); } }
            for (Spot s : inputs.keySet()) { Panel p = s.in(w); if (p != null) { p.outputs.remove(old); p.outputs.add(to); p.tile.sync(); } }
            for (BlockPos l : links.keySet()) { TileEntity t = w.isBlockLoaded(l) ? w.getTileEntity(l) : null; if (t instanceof Partner) { ((Partner) t).gauges().remove(old); ((Partner) t).gauges().add(to); t.markDirty(); } }
            inputs.clear(); outputs.clear(); links.clear();
            tile.remove(slot);
            n.sync();
            Shop.say(by, "factory_panel.relocated", TextFormatting.GREEN);
            w.playSound(null, to.pos, SoundEvents.BLOCK_METAL_BREAK, SoundCategory.BLOCKS, 1, 1);
        }
        public boolean noAddress() { return (!inputs.isEmpty() || tile.refills) && count != 0 && address.trim().isEmpty(); }
        public int color() { return count == 0 || noAddress() || paused ? 0x888898 : waiting ? 0x5B3B3B : satisfied ? 0x9EFF7F : promised ? 0x22AFAF : 0x3D6EBD; }

        // ---- by hand ----

        @Override public String valueTitle() { return !inputs.isEmpty() && count == 0 ? "create.gui.factory_panel.no_target_amount_set" : noAddress() ? "create.gui.factory_panel.address_missing" : item.isEmpty() ? "create.factory_panel.new_factory_task" : waiting ? "create.factory_panel.some_links_unloaded" : "create.factory_panel.target_amount"; }
        @Override public String valueHint() { return item.isEmpty() ? "create.logistics.filter.click_to_set" : "create.factory_panel.click_to_configure"; }
        @Override public String valueKey() { return "factory_gauge"; }
        @Nullable @Override public NBTTagCompound valueCopy() { return null; }
        @Override public boolean valuePaste(EntityPlayer p, NBTTagCompound t, boolean simulate) { return false; }
        @Override public int valueColumns() { return 100; }
        @Override public int valueMilestone() { return 10; }
        @Override public String[] valueRows() { return new String[]{Shop.tr("schedule.condition.threshold.items"), Shop.tr("schedule.condition.threshold.stacks")}; }
        @Override public int valueRow() { return single ? 0 : 1; }
        @Override public int valueColumn() { return count; }
        @Override public void applyValue(int r, int c) { count = Math.max(0, c); single = r == 0; timer = CreateConfig.gaugeTimer / 2; tile.sync(); tell(); }
        @Override public String valueText(int r, int c) { return c == 0 ? Shop.tr("gui.factory_panel.inactive") : c + (r == 0 ? "" : "\u25A4"); }
        @Override public String valueShort() {
            if (item.isEmpty()) return "";
            if (waiting) return "?";
            String s = single ? "" : "\u25A4", n = inStock >= Stock.ENDLESS ? "\u221e" : inStock / (single ? 1 : item.getMaxStackSize()) + s;
            return count == 0 ? n : (satisfied ? TextFormatting.GREEN : promised ? TextFormatting.GOLD : TextFormatting.RED) + n + (coming == 0 ? "" : "\u2191") + TextFormatting.WHITE + "/" + count + s;
        }
        @Override public ItemStack valueItem() { return item; }
        @Override public boolean valueSlides() { return !item.isEmpty(); }
        @Override public boolean valueTakes(ItemStack h) { return h.getItem() != Item.getItemFromBlock(AllContent.FACTORY_GAUGE); }
        @Nullable @Override public Vec3d valueSpot(EnumFacing side) { IBlockState s = w().getBlockState(tile.getPos()); return s.getBlock() instanceof FactoryGauge && side == out(s) ? middle(s, slot) : null; }
        @Override public double valueReach() { return .22; }
        /** a bend of all arrows from here */
        private void bend(EntityPlayer p) {
            int m = -1;
            for (Spot s : outputs) { Panel q = s.in(w()); Arrow a = q == null ? null : q.inputs.get(spot()); if (a == null) continue; if (m < 0) m = (a.bend + 1) % 4; a.bend = m; q.tile.sync(); }
            for (Arrow a : links.values()) { if (m < 0) m = (a.bend + 1) % 4; a.bend = m; }
            if (m < 0) return;
            char[] c = "\u25a1\u25a1\u25a1\u25a1".toCharArray();
            c[m] = '\u25a0';
            Shop.say(p, "factory_panel.cycled_arrow_path", null, new String(c));
            tile.sync();
        }
        @Override
        public void valueTapped(EntityPlayer p, EnumHand hand) {
            if (!Logistics.mayUse(net, p)) { Shop.say(p, "logistically_linked.protected", TextFormatting.RED); return; }
            ItemStack h = p.getHeldItem(hand);
            if (h.getItem() == AllContent.WRENCH) { bend(p); return; }
            if (item.isEmpty() && h.isEmpty()) { ModernMenus.openContainer(p, MENU, tile.getPos().getX(), tile.getPos().getY() << 2 | slot, tile.getPos().getZ()); return; }
            if (item.isEmpty()) { if (h.getItem() instanceof ItemFilter) { Shop.say(p, "logistics.filter.invalid_item", TextFormatting.RED); return; } item = ItemHandlerHelper.copyStackWithSize(h, 1); w().playSound(null, tile.getPos(), SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, .25f, .1f); tile.sync(); return; }
            if (h.getItem() instanceof StockLink.OfItem) { StockLink.OfItem.tune(h, p, net); return; }
            // the client decides whether it connects two gauges or opens the screen
            NBTTagCompound t = spot().write();
            CreateNet.toPlayer(p, "gauge_click", t);
        }

        NBTTagCompound write(boolean client) {
            NBTTagCompound t = new NBTTagCompound();
            t.setTag("Filter", item.writeToNBT(new NBTTagCompound()));
            t.setInteger("FilterAmount", count);
            t.setBoolean("UpTo", single);
            t.setUniqueId("Freq", net);
            t.setInteger("Timer", timer);
            t.setInteger("LastLevel", inStock);
            t.setInteger("LastPromised", coming);
            t.setInteger("LastUnloadedLinks", missing);
            t.setBoolean("Satisfied", satisfied);
            t.setBoolean("PromisedSatisfied", promised);
            t.setBoolean("Waiting", waiting);
            t.setBoolean("RedstonePowered", paused);
            t.setString("RecipeAddress", address);
            t.setInteger("RecipeOutput", makes);
            t.setInteger("PromiseClearingInterval", keep);
            NBTTagList l = new NBTTagList();
            for (ItemStack s : craft) l.appendTag(s.writeToNBT(new NBTTagCompound()));
            t.setTag("Craft", l);
            l = new NBTTagList();
            for (Spot s : outputs) l.appendTag(s.write());
            t.setTag("Targeting", l);
            l = new NBTTagList();
            for (Arrow a : inputs.values()) l.appendTag(a.write());
            t.setTag("TargetedBy", l);
            l = new NBTTagList();
            for (Arrow a : links.values()) l.appendTag(a.write());
            t.setTag("TargetedByLinks", l);
            if (!client) t.setTag("Promises", own.write());
            return t;
        }
        void read(NBTTagCompound t) {
            active = true;
            item = new ItemStack(t.getCompoundTag("Filter"));
            count = t.getInteger("FilterAmount");
            single = t.getBoolean("UpTo");
            net = t.getUniqueId("Freq");
            timer = t.getInteger("Timer");
            inStock = t.getInteger("LastLevel");
            coming = t.getInteger("LastPromised");
            missing = t.getInteger("LastUnloadedLinks");
            satisfied = t.getBoolean("Satisfied");
            promised = t.getBoolean("PromisedSatisfied");
            waiting = t.getBoolean("Waiting");
            paused = t.getBoolean("RedstonePowered");
            address = t.getString("RecipeAddress");
            makes = Math.max(1, t.getInteger("RecipeOutput"));
            keep = t.getInteger("PromiseClearingInterval");
            craft = new ArrayList<>();
            for (NBTBase b : t.getTagList("Craft", 10)) craft.add(new ItemStack((NBTTagCompound) b));
            outputs.clear();
            for (NBTBase b : t.getTagList("Targeting", 10)) outputs.add(Spot.read((NBTTagCompound) b));
            inputs.clear();
            for (NBTBase b : t.getTagList("TargetedBy", 10)) { Arrow a = Arrow.read((NBTTagCompound) b); inputs.put(a.from, a); }
            links.clear();
            for (NBTBase b : t.getTagList("TargetedByLinks", 10)) { Arrow a = Arrow.read((NBTTagCompound) b); links.put(a.from.pos, a); }
            if (t.hasKey("Promises")) own.read(t.getTagList("Promises", 10));
        }
        /** from the screen */
        private void set(NBTTagCompound t) {
            if (t.getBoolean("Reset")) { forget = true; disconnect(); reset(); tile.sync(); return; }
            String a = t.getString("Address");
            if (a.length() <= 25) address = a;
            makes = MathHelper.clamp(t.getInteger("Makes"), 1, 64);
            keep = MathHelper.clamp(t.getInteger("Keep"), -1, 31);
            craft = new ArrayList<>();
            for (NBTBase b : t.getTagList("Craft", 10)) if (craft.size() < 9) craft.add(new ItemStack((NBTTagCompound) b));
            if (t.getBoolean("Unlink")) unlink();
            for (NBTBase b : t.getTagList("Inputs", 10)) { Arrow n = inputs.get(Spot.read((NBTTagCompound) b)); if (n != null) n.amount = MathHelper.clamp(((NBTTagCompound) b).getInteger("Amount"), 1, 64 * 9); }
            if (t.hasKey("Remove")) { Spot s = Spot.read(t.getCompoundTag("Remove")); inputs.remove(s); Panel p = s.in(w()); if (p != null) { p.outputs.remove(spot()); p.tile.sync(); } }
            forget |= t.getBoolean("Forget");
            tile.sync();
        }
    }

    public static class Tile extends TileModern implements IValueHost, TileMessages.Receiver, IGoggleInfo {
        public final Panel[] panels = new Panel[4];
        /** it sits on a packager and refills the inventory of that */
        public boolean refills;
        private int lazy;
        public Tile() { for (int i = 0; i < 4; i++) panels[i] = new Panel(this, i); }
        public int count() { int n = 0; for (Panel p : panels) if (p.active) n++; return n; }
        private EnumFacing out() { IBlockState s = world.getBlockState(pos); return s.getBlock() instanceof FactoryGauge ? FactoryGauge.out(s) : EnumFacing.UP; }
        @Nullable BlockPackager.Tile packager() { BlockPos p = pos.offset(out().getOpposite()); BlockPackager.Tile t = refills && world.isBlockLoaded(p) ? BlockPackager.at(world, p) : null; return t == null || t.joins() ? null : t; }
        void add(int slot, UUID net) { Panel p = panels[slot]; if (p.active) return; p.reset(); p.active = true; p.net = net; sync(); }
        void remove(int slot) { Panel p = panels[slot]; p.disconnect(); p.reset(); p.active = false; if (count() == 0) world.setBlockToAir(pos); else sync(); }
        /** promises that things arriving at this packager keep */
        void awaited(EnumFacing from, List<Logistics.Promises> l) { if (refills && out() == from) for (Panel p : panels) if (p.active && !p.own.isEmpty()) l.add(p.own); }
        @Override
        protected void serverTick() {
            if (lazy-- <= 0) {
                lazy = 10;
                BlockPos b = pos.offset(out().getOpposite());
                boolean r = world.isBlockLoaded(b) && world.getBlockState(b).getBlock() == AllContent.PACKAGER;
                if (r != refills) { refills = r; sync(); }
            }
            for (Panel p : panels) p.tick();
        }
        @Override protected void clientTick() { for (Panel p : panels) { p.glowBefore = p.glow; p.glow += ((p.paused || p.satisfied ? 1 : 0) - p.glow) * .175f; } }
        @Nullable @Override public IValueBox valueOn(EnumFacing side) { for (Panel p : panels) if (p.active) return p; return null; }
        @Override public IValueBox[] valuesOn(EnumFacing side) { if (side != out()) return NO_VALUES; List<IValueBox> l = new ArrayList<>(); for (Panel p : panels) if (p.active) l.add(p); return l.toArray(new IValueBox[0]); }
        @Override
        public void tileMessage(EntityPlayer p, NBTTagCompound t) {
            Panel q = panels[t.getByte("Slot") & 3];
            if (!q.active || !Logistics.mayUse(q.net, p)) return;
            if (t.hasKey("Connect")) { Spot s = Spot.read(t.getCompoundTag("Connect")); if (s.pos.distanceSq(pos) <= 16 * 16) q.connect(s); }
            else if (t.hasKey("Move")) { Spot s = Spot.read(t.getCompoundTag("Move")); if (s.pos.distanceSq(pos) <= 16 * 16) q.move(s, p); }
            else q.set(t);
        }
        @Override protected Object look() { int n = refills ? 16 : 0; for (Panel p : panels) if (p.active) n |= 1 << p.slot; return n; }
        @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(8); }
        private NBTTagCompound write(NBTTagCompound t, boolean client) { t.setBoolean("Restocker", refills); for (Panel p : panels) if (p.active) t.setTag("Panel" + p.slot, p.write(client)); return t; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { return super.writeToNBT(write(t, false)); }
        @Override public NBTTagCompound getUpdateTag() { return super.writeToNBT(write(new NBTTagCompound(), true)); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); refills = t.getBoolean("Restocker"); for (Panel p : panels) if (t.hasKey("Panel" + p.slot)) p.read(t.getCompoundTag("Panel" + p.slot)); else p.active = false; }
        @Override
        public boolean addHoverLines(List<String> l, boolean sneaking) { return false; }
    }
}
