/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.packages;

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

import com.electrifiedded.create.equipment.Clipboard;

/** Frogports, which take packages off a chain and put them on it, and postboxes at train stations. */
public final class PackagePort {
    private PackagePort() {}
    static final String MENU = "create:package_port";
    public static SoundEvent OPEN, CLOSE, CATCH, DEPOSIT;
    static void install() { ModernMenus.container(MENU, PackagePort::menu, (p, x, y, z) -> Client.screen(menu(p, x, y, z))); }
    private static final class Client { static Object screen(@Nullable Menu m) { return m == null ? null : new com.electrifiedded.create.client.GuiPort(m); } }
    @Nullable private static Menu menu(EntityPlayer p, int x, int y, int z) { TileEntity t = p.world.getTileEntity(new BlockPos(x, y, z)); return t instanceof Tile ? new Menu(p, (Tile) t) : null; }

    /** a place on a chain, or a station */
    public static final class Target {
        public final boolean station;
        /** from the port */
        public BlockPos to;
        /** along the chain, or degrees around the wheel */
        public float at;
        /** the chain; null = the wheel */
        @Nullable public BlockPos way;
        boolean flipped;
        public Target(boolean station, BlockPos to, float at, @Nullable BlockPos way) { this.station = station; this.to = to; this.at = at; this.way = way; }
        public NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            t.setBoolean("Station", station);
            t.setLong("RelativePos", to.toLong());
            t.setFloat("ChainPos", at);
            if (way != null) t.setLong("Connection", way.toLong());
            t.setBoolean("Flipped", flipped);
            return t;
        }
        public static Target read(NBTTagCompound t) { Target r = new Target(t.getBoolean("Station"), BlockPos.fromLong(t.getLong("RelativePos")), t.getFloat("ChainPos"), t.hasKey("Connection") ? BlockPos.fromLong(t.getLong("Connection")) : null); r.flipped = t.getBoolean("Flipped"); return r; }
        @Nullable private TileEntity tile(World w, BlockPos port) { BlockPos p = port.add(to); return w.isBlockLoaded(p) ? w.getTileEntity(p) : null; }
        @Nullable ChainConveyor.Tile chain(World w, BlockPos port) { TileEntity t = station ? null : tile(w, port); return t instanceof ChainConveyor.Tile ? (ChainConveyor.Tile) t : null; }
        /** null if it is not there */
        @Nullable public Vec3d spot(World w, BlockPos port) { if (station) return new Vec3d(port.add(to)).add(.5, .5, .5); ChainConveyor.Tile c = chain(w, port); return c == null ? null : c.spot(at, way); }
        boolean send(World w, BlockPos port, ItemStack box, boolean simulate) {
            ChainConveyor.Tile c = chain(w, port);
            if (c == null || way != null && !c.ways.contains(way)) return false;
            if (simulate) return c.speed() != 0 && c.hasRoom(way);
            c.put(new ChainConveyor.Load(at, box.copy()), way);
            return true;
        }
    }
    /** a station, for the postboxes of its trains */
    public interface Station { void addPort(Mail m); void removePort(Mail m); }

    public abstract static class Tile extends TileModern implements TileMessages.Receiver {
        public boolean accepts = true;
        public String address = "";
        @Nullable public Target target;
        int open;
        private int lazy;
        public final ItemStackHandler items = new ItemStackHandler(18) {
            @Override public int getSlotLimit(int i) { return 1; }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return Box.is(s) ? super.insertItem(i, s, sim) : s; }
            @Override protected void onContentsChanged(int i) { if (world == null || world.isRemote) return; sync(); world.updateComparatorOutputLevel(pos, getBlockType()); stored(); }
        };
        /** boxes to this address come out, others go in to be sent */
        private final IItemHandler outside = new IItemHandler() {
            @Override public int getSlots() { return 18; }
            @Override public ItemStack getStackInSlot(int i) { return items.getStackInSlot(i); }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return !Box.is(s) || filter() != null && Box.fits(s, filter()) ? s : items.insertItem(i, s, sim); }
            @Override public ItemStack extractItem(int i, int n, boolean sim) { ItemStack s = items.getStackInSlot(i); return s.isEmpty() || filter() == null || !Box.fits(s, filter()) ? ItemStack.EMPTY : items.extractItem(i, n, sim); }
            @Override public int getSlotLimit(int i) { return 1; }
        };
        protected void stored() {}
        IItemHandler outside() { return outside; }
        /** null if it only sends */
        @Nullable public String filter() { return accepts ? address : null; }
        public boolean full() { for (int i = 0; i < 18; i++) if (items.getStackInSlot(i).isEmpty()) return false; return true; }
        public boolean empty() { for (int i = 0; i < 18; i++) if (!items.getStackInSlot(i).isEmpty()) return false; return true; }
        void drop(ItemStack s) { if (!s.isEmpty()) Block.spawnAsEntity(world, pos, s); }
        abstract boolean fits(Target t);
        abstract void known(boolean on);
        @Override protected void serverTick() { if (lazy-- <= 0) { lazy = 9; if (target != null) known(true); now(); } }
        void now() {}
        void opened(boolean on) { open = Math.max(0, open + (on ? 1 : -1)); if (open == (on ? 1 : 0)) { shown(on); sync(); } }
        void shown(boolean on) {}
        @Override
        public void tileMessage(EntityPlayer p, NBTTagCompound t) {
            if (t.hasKey("Target")) {
                if (target != null) return;
                Target n = Target.read(t.getCompoundTag("Target"));
                Vec3d v = fits(n) ? n.spot(world, pos) : null;
                double r = CreateConfig.portRange + 2;
                if (v == null || v.squareDistanceTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5) > r * r) return;
                ChainConveyor.Tile c = n.chain(world, pos);
                n.flipped = c != null && c.speed() < 0;
                target = n;
                sync();
                return;
            }
            String a = t.getString("Address");
            if (a.length() > 25) return;
            if (target != null) known(false);
            address = a;
            accepts = t.getBoolean("Accepts");
            if (target != null) known(true);
            sync();
        }
        boolean used(EntityPlayer p, EnumHand h) {
            ItemStack s = p.getHeldItem(h);
            if (p.isSneaking()) return false;
            if (world.isRemote) return true;
            if (s.getItem() == Item.getItemFromBlock(AllContent.CLIPBOARD)) { if (!address.trim().isEmpty()) note(p, s); return true; }
            ModernMenus.openContainer(p, MENU, pos.getX(), pos.getY(), pos.getZ());
            return true;
        }
        private void note(EntityPlayer p, ItemStack s) {
            List<List<Clipboard.Entry>> l = Clipboard.pages(s.getTagCompound());
            for (List<Clipboard.Entry> page : l) for (Clipboard.Entry e : page) if (e.text.equals("#" + address) || e.text.equals("# " + address)) return;
            List<Clipboard.Entry> to = null;
            for (List<Clipboard.Entry> page : l) if (to == null && page.size() <= 11) to = page;
            if (to == null) l.add(to = new ArrayList<>());
            to.add(new Clipboard.Entry(false, "#" + address));
            ItemStack n = Clipboard.written(l, false);
            NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
            t.merge(n.getTagCompound());
            s.setTagCompound(t);
            p.sendStatusMessage(new TextComponentTranslation("create.clipboard.address_added", address), true);
        }
        void broken() { if (target != null) known(false); for (int i = 0; i < 18; i++) drop(items.getStackInSlot(i)); }
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            if (target != null) t.setTag("Target", target.write());
            t.setString("AddressFilter", address);
            t.setBoolean("AcceptsPackages", accepts);
            t.setTag("Inventory", items.serializeNBT());
            return super.writeToNBT(t);
        }
        @Override public NBTTagCompound getUpdateTag() { NBTTagCompound t = super.getUpdateTag(); t.setInteger("Open", open); return t; }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            target = t.hasKey("Target") ? Target.read(t.getCompoundTag("Target")) : null;
            address = t.getString("AddressFilter");
            accepts = t.getBoolean("AcceptsPackages");
            items.deserializeNBT(t.getCompoundTag("Inventory"));
            open = t.getInteger("Open");
        }
        @Override public boolean hasCapability(net.minecraftforge.common.capabilities.Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
        @Override public <T> T getCapability(net.minecraftforge.common.capabilities.Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(outside) : super.getCapability(c, f); }
    }

    public static class Frog extends Tile {
        public ItemStack moving = ItemStack.EMPTY;
        /** the tongue, 0..1; {@code out} = it puts a box on the chain */
        public float progress, progressBefore, expects, expectsBefore, mouth, mouthBefore;
        public boolean busy, out, goggles;
        public float yaw;
        private boolean blocked, sendExpect;
        @Override boolean fits(Target t) { return !t.station; }
        @Override
        void known(boolean on) {
            ChainConveyor.Tile c = target.chain(world, pos);
            if (c == null) return;
            BlockPos me = BlockPos.ORIGIN.subtract(target.to);
            if (!on) { c.ports.remove(me); if (filter() != null) c.routes.forget(filter()); return; }
            // the chain runs the other way now: the box is on its other half
            if (target.way != null && c.speed() != 0 && c.speed() < 0 != target.flipped) {
                TileEntity o = world.isBlockLoaded(c.getPos().add(target.way)) ? world.getTileEntity(c.getPos().add(target.way)) : null;
                if (!(o instanceof ChainConveyor.Tile)) return;
                known(false);
                target.at = c.path(target.way).length - target.at;
                target.way = BlockPos.ORIGIN.subtract(target.way);
                target.flipped ^= true;
                target.to = o.getPos().subtract(pos);
                c = (ChainConveyor.Tile) o;
                me = BlockPos.ORIGIN.subtract(target.to);
                sync();
            }
            if (target.way != null && !c.ways.contains(target.way) || filter() == null) return;
            c.routes.port(filter(), target.way == null ? BlockPos.ORIGIN : target.way);
            c.ports.put(me, new ChainConveyor.Stop(target.at, target.way, filter()));
        }
        void expect() { if (!busy && !full()) { sendExpect = true; sync(); } }
        @Override
        void now() {
            if (busy) return;
            boolean was = blocked;
            blocked = false;
            IItemHandler below = below();
            if (below != null) for (int i = 0; i < 18; i++) {
                ItemStack s = outside().extractItem(i, 1, true);
                if (s.isEmpty()) continue;
                if (ItemHandlerHelper.insertItemStacked(below, s, false).isEmpty()) outside().extractItem(i, 1, false); else blocked = true;
            }
            pull();
            if (was != blocked) sync();
        }
        @Nullable private IItemHandler below() { TileEntity t = world.getTileEntity(pos.down()); return t == null || t instanceof Frog ? null : ItemMoves.at(world, pos.down(), EnumFacing.UP); }
        void pull() { if (busy || target == null || !target.send(world, pos, ItemStack.EMPTY, true) || from(items)) return; IItemHandler b = below(); if (b != null) from(b); }
        private boolean from(IItemHandler h) {
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack s = h.extractItem(i, 1, true);
                if (!Box.is(s) || filter() != null && !(h instanceof BlockPackager.Tile) && Box.fits(s, filter())) continue;
                start(h.extractItem(i, 1, false).copy(), true);
                return true;
            }
            return false;
        }
        public void start(ItemStack box, boolean send) {
            if (send && target == null) return;
            progress = progressBefore = 0;
            busy = true;
            moving = box;
            out = send;
            if (!world.isRemote) { sync(); com.electrifiedded.create.AllAwards.give(this, "frogport"); return; }
            play(OPEN, .5f, 1);
            play(send ? DEPOSIT : CATCH, 1, 1);
        }
        private void play(SoundEvent s, float v, float p) { world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, s, SoundCategory.BLOCKS, v, p, false); }
        private void work() {
            progressBefore = progress;
            if (!busy) return;
            progress = Math.min(1, progress + .1f);
            if (out && progress > .5f && !moving.isEmpty()) { if (!world.isRemote) { if (target == null || !target.send(world, pos, moving, false)) drop(moving); moving = ItemStack.EMPTY; } else if (progress > .7f) moving = ItemStack.EMPTY; }
            if (progress < 1) return;
            busy = false;
            progress = progressBefore = 0;
            expects = expectsBefore = 0;
            if (!world.isRemote && !out && !ItemHandlerHelper.insertItem(items, moving, false).isEmpty()) drop(moving);
            moving = ItemStack.EMPTY;
            markDirty();
        }
        @Override protected void serverTick() { super.serverTick(); work(); }
        @Override
        protected void clientTick() {
            work();
            expectsBefore = expects;
            if (expects > 0) expects = expects >= 1 ? 0 : Math.min(1, expects + .1f);
            if (expects == 0) expectsBefore = 0;
            mouthBefore = mouth;
            mouth = MathHelper.clamp(mouth + (open > 0 ? .35f : -.35f), 0, 1);
            if (mouthBefore == 0 && mouth > 0) play(OPEN, .5f, 1);
            if (mouthBefore > 0 && mouth == 0) play(CLOSE, 1, 1.25f + world.rand.nextFloat() * .25f);
        }
        public float turn() { Vec3d v = target == null ? null : target.spot(world, pos); return v == null ? yaw : (float) Math.toDegrees(MathHelper.atan2(v.x - pos.getX() - .5, v.z - pos.getZ() - .5)) + 180; }
        public boolean stuck() { return blocked; }
        @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(target == null ? 1 : CreateConfig.portRange + 1); }
        @Override void broken() { super.broken(); drop(moving); if (goggles) drop(new ItemStack(AllContent.GOGGLES)); }
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            t.setFloat("PlacedYaw", yaw);
            t.setBoolean("Goggles", goggles);
            t.setBoolean("FailedLastExport", blocked);
            if (busy) { t.setTag("AnimatedPackage", moving.writeToNBT(new NBTTagCompound())); t.setBoolean("Deposit", out); t.setFloat("Progress", progress); }
            return super.writeToNBT(t);
        }
        @Override public NBTTagCompound getUpdateTag() { NBTTagCompound t = super.getUpdateTag(); if (sendExpect) t.setBoolean("Anticipate", true); sendExpect = false; return t; }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            yaw = t.getFloat("PlacedYaw");
            goggles = t.getBoolean("Goggles");
            blocked = t.getBoolean("FailedLastExport");
            if (t.getBoolean("Anticipate") && expects == 0) expects = .01f;
            boolean b = t.hasKey("AnimatedPackage");
            if (world != null && world.isRemote) { if (b && !busy && t.getFloat("Progress") < .3f) start(new ItemStack(t.getCompoundTag("AnimatedPackage")), t.getBoolean("Deposit")); return; }
            busy = b;
            if (b) { moving = new ItemStack(t.getCompoundTag("AnimatedPackage")); out = t.getBoolean("Deposit"); progress = t.getFloat("Progress"); }
        }
    }

    public static class Mail extends Tile {
        /** the flag, 0..1 */
        public float flag, flagBefore;
        /** a scene holds the flag up */
        public boolean up, raised;
        @Override boolean fits(Target t) { return t.station; }
        @Override void known(boolean on) { TileEntity t = target.tile(world, pos); if (t instanceof Station) { if (on) ((Station) t).addPort(this); else ((Station) t).removePort(this); } }
        @Override void shown(boolean on) { world.playSound(null, pos, on ? SoundEvents.BLOCK_CHEST_OPEN : SoundEvents.BLOCK_CHEST_CLOSE, SoundCategory.BLOCKS, .5f, 1); }
        @Override protected Object look() { return open > 0; }
        @Override
        protected void clientTick() {
            flagBefore = flag;
            boolean want = raised || !empty();
            if (want != up && (up ? flag == 1 : flag == 0)) { up = want; if (want) world.playSound(pos.getX(), pos.getY(), pos.getZ(), AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, 1, 2, true); }
            flag = MathHelper.clamp(flag + (up ? .1f : -.1f), 0, 1);
            if (!up && flagBefore > .15f && flag <= .15f) world.playSound(pos.getX(), pos.getY(), pos.getZ(), AllContent.CONTRAPTION_DISASSEMBLE, SoundCategory.BLOCKS, .75f, 1.5f, true);
        }
    }

    static class OfBlock extends ModernBlock implements IWrenchable {
        private final boolean frog;
        OfBlock(ModernSpec s, boolean frog) {
            super(s, frog ? new IProperty[0] : new IProperty[]{ModernProps.FACING4, ModernProps.OPEN});
            this.frog = frog;
            if (frog) { boxes(b -> new AxisAlignedBB[]{box(0, 0, 0, 16, 4, 16), box(2, 2, 2, 14, 14, 14)}); return; }
            derived(ModernProps.OPEN);
            placement(Placement.HORIZONTAL_OPPOSITE);
            shape(b -> ModernShapes.fromSouth(box(2, 0, 0, 14, 14, 16), b.getValue(ModernProps.FACING4)));
        }
        @Nullable private static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
        @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return false; }
        @Override public boolean hasTileEntity(IBlockState s) { return true; }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return frog ? new Frog() : new Mail(); }
        @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { s = super.getActualState(s, w, p); Tile t = at(w, p); return frog || t == null ? s : s.withProperty(ModernProps.OPEN, t.open > 0); }
        @Override
        public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
            super.onBlockPlacedBy(w, p, s, e, i);
            Tile t = at(w, p);
            if (t instanceof Frog) { ((Frog) t).yaw = Math.round(Math.toDegrees(MathHelper.atan2(p.getX() + .5 - e.posX, p.getZ() + .5 - e.posZ)) / 11.25) * 11.25f; t.sync(); }
            if (w.isRemote) CreateMod.proxy.portPlaced(p, e);
        }
        @Override
        public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            Tile t = at(w, p);
            if (t == null || e.getHeldItem(hand).getItem() == AllContent.WRENCH) return false;
            if (t instanceof Frog && !((Frog) t).goggles && e.getHeldItem(hand).getItem() == AllContent.GOGGLES) {
                if (w.isRemote) return true;
                ((Frog) t).goggles = true;
                if (!e.isCreative()) e.getHeldItem(hand).shrink(1);
                t.sync();
                w.playSound(null, p, SoundEvents.ITEM_ARMOR_EQUIP_GOLD, SoundCategory.BLOCKS, .5f, 1);
                return true;
            }
            return t.used(e, hand);
        }
        @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
        @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { Tile t = at(w, p); return t == null ? 0 : ItemHandlerHelper.calcRedstoneFromInventory(t.items); }
        @Override public void breakBlock(World w, BlockPos p, IBlockState s) { Tile t = at(w, p); if (t != null && !w.isRemote) t.broken(); super.breakBlock(w, p, s); }
    }

    public static class Menu extends GhostMenu {
        public final Tile tile;
        Menu(EntityPlayer p, Tile t) {
            super(p, null, 38, 108);
            tile = t;
            for (int i = 0; i < 18; i++) addSlotToContainer(new SlotItemHandler(t.items, i, 27 + i % 9 * 18, 9 + i / 9 * 18) { @Override public boolean isItemValid(ItemStack s) { return Box.is(s); } });
            if (!p.world.isRemote) t.opened(true);
        }
        @Override public void onContainerClosed(EntityPlayer p) { super.onContainerClosed(p); if (!p.world.isRemote) tile.opened(false); }
        @Override
        public ItemStack transferStackInSlot(EntityPlayer p, int id) {
            Slot s = inventorySlots.get(id);
            ItemStack i = s.getStack().copy();
            if (i.isEmpty() || id < FIRST && !Box.is(i)) return ItemStack.EMPTY;
            if (id >= FIRST) { if (!mergeItemStack(i, 0, FIRST, true)) return ItemStack.EMPTY; }
            else for (int k = FIRST; k < FIRST + 18 && !i.isEmpty(); k++) if (!inventorySlots.get(k).getHasStack()) inventorySlots.get(k).putStack(i.splitStack(1));
            s.putStack(i);
            return ItemStack.EMPTY;
        }
        @Override public boolean canInteractWith(EntityPlayer p) { return !tile.isInvalid() && p.getDistanceSqToCenter(tile.getPos()) < 64; }
    }
}
