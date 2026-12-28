/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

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
import net.minecraftforge.fml.common.gameevent.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

/** Eight kinds of things for the players around: their hotbar is filled up from it. */
public final class Toolbox {
    private Toolbox() {}
    public static final int KINDS = 8, EACH = 4;
    private static final String DATA = "CreateToolboxData", MENU = "create:toolbox";
    private static final Map<World, Map<BlockPos, Tile>> ALL = new WeakHashMap<>();

    static void init() {
        ModernMenus.container(MENU, (p, x, y, z) -> menu(p, x, y, z), (p, x, y, z) -> Client.screen(menu(p, x, y, z)));
    }
    private static final class Client { static Object screen(@Nullable Menu m) { return m == null ? null : new com.electrifiedded.create.client.GuiToolbox(m); } }
    @Nullable private static Menu menu(EntityPlayer p, int x, int y, int z) { Tile t = OfBlock.at(p.world, new BlockPos(x, y, z)); return t == null ? null : new Menu(p, t); }

    public static boolean same(ItemStack a, ItemStack b) {
        if (!a.isStackable() && !b.isStackable() && a.isItemStackDamageable() && b.isItemStackDamageable()) return a.getItem() == b.getItem();
        if (a.getItem() == AllContent.BELT_CONNECTOR && b.getItem() == AllContent.BELT_CONNECTOR) return true;
        return ItemHandlerHelper.canItemStacksStack(a, b) || !a.isStackable() && ItemStack.areItemsEqual(a, b) && ItemStack.areItemStackTagsEqual(a, b);
    }
    private static boolean fits(ItemStack s) { return !(Block.getBlockFromItem(s.getItem()) instanceof OfBlock) && !(s.getItem() instanceof ItemShulkerBox); }

    /** 8 x 4 stacks; a compartment remembers its kind until it is emptied by hand */
    public static class Box extends ItemStackHandler {
        public final ItemStack[] kind = new ItemStack[KINDS];
        private boolean limited, moving;
        private final Runnable changed;
        Box(Runnable changed) { super(KINDS * EACH); this.changed = changed; Arrays.fill(kind, ItemStack.EMPTY); }

        private void learn(int slot, ItemStack s) { if (!s.isEmpty() && kind[slot / EACH].isEmpty()) kind[slot / EACH] = ItemHandlerHelper.copyStackWithSize(s, 1); }
        @Override public boolean isItemValid(int slot, @Nonnull ItemStack s) { ItemStack k = kind[slot / EACH]; return fits(s) && (k.isEmpty() ? !limited : same(k, s)); }
        @Nonnull @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean sim) {
            if (s.isEmpty() || !isItemValid(slot, s)) return s;
            ItemStack r = super.insertItem(slot, s, sim);
            if (!sim && r.getCount() != s.getCount()) learn(slot, s);
            return r;
        }
        @Override public void setStackInSlot(int slot, @Nonnull ItemStack s) { super.setStackInSlot(slot, s); learn(slot, s); }
        /** no gaps: full stacks first */
        @Override
        protected void onContentsChanged(int slot) {
            if (moving) return;
            moving = true;
            int k = slot / EACH * EACH;
            for (int i = 0; i < EACH; i++) for (int j = i + 1; j < EACH; j++) {
                ItemStack a = stacks.get(k + i), b = stacks.get(k + j);
                if (b.isEmpty()) continue;
                if (a.isEmpty()) { stacks.set(k + i, b); stacks.set(k + j, ItemStack.EMPTY); }
                else if (ItemHandlerHelper.canItemStacksStack(a, b)) { int n = Math.min(b.getCount(), a.getMaxStackSize() - a.getCount()); a.grow(n); b.shrink(n); if (b.isEmpty()) stacks.set(k + j, ItemStack.EMPTY); }
            }
            moving = false;
            changed.run();
        }
        public int count(int k) { int n = 0; for (int i = 0; i < EACH; i++) n += stacks.get(k * EACH + i).getCount(); return n; }
        ItemStack put(ItemStack s, int k, boolean sim) { if (kind[k].isEmpty()) return s; for (int i = 0; i < EACH && !s.isEmpty(); i++) s = insertItem(k * EACH + i, s, sim); return s; }
        public ItemStack take(int most, int k, boolean sim) {
            ItemStack r = ItemStack.EMPTY;
            for (int i = EACH - 1; i >= 0 && most > 0; i--) {
                if (!r.isEmpty() && !ItemHandlerHelper.canItemStacksStack(r, stacks.get(k * EACH + i))) continue;
                ItemStack x = extractItem(k * EACH + i, most, sim);
                if (x.isEmpty()) continue;
                most -= x.getCount();
                if (r.isEmpty()) r = x.copy(); else r.grow(x.getCount());
            }
            return r;
        }
        void limited(Runnable r) { limited = true; r.run(); limited = false; }
        @Override public NBTTagCompound serializeNBT() { NBTTagCompound t = super.serializeNBT(); NBTTagList l = new NBTTagList(); for (ItemStack s : kind) l.appendTag(s.writeToNBT(new NBTTagCompound())); t.setTag("Compartments", l); return t; }
        @Override public void deserializeNBT(NBTTagCompound t) { NBTTagList l = t.getTagList("Compartments", 10); for (int i = 0; i < KINDS; i++) kind[i] = i < l.tagCount() ? new ItemStack(l.getCompoundTagAt(i)) : ItemStack.EMPTY; t.setInteger("Size", KINDS * EACH); super.deserializeNBT(t); }
        boolean isEmpty() { for (ItemStack s : kind) if (!s.isEmpty()) return false; for (ItemStack s : stacks) if (!s.isEmpty()) return false; return true; }
    }

    public static class OfBlock extends ModernBlock {
        private static final AxisAlignedBB BOX = box(1, 0, 4, 15, 9, 12);
        public final EnumDyeColor color;
        public OfBlock(ModernSpec s, EnumDyeColor c) { super(s, ModernProps.FACING4); color = c; shape(b -> ModernShapes.fromNorth(BOX, b.getValue(ModernProps.FACING4))); }
        @Nullable public static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }
        @Override public String getTranslationKey() { return super.getTranslationKey(); }
        @Override public boolean hasTileEntity(IBlockState s) { return true; }
        @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
        @Override
        public void onBlockPlacedBy(World w, BlockPos p, IBlockState s, EntityLivingBase e, ItemStack i) {
            Tile t = at(w, p);
            if (t == null || w.isRemote) return;
            if (i.hasTagCompound() && i.getTagCompound().hasKey("Inventory")) t.box.deserializeNBT(i.getTagCompound().getCompoundTag("Inventory").copy());
            if (i.hasTagCompound() && i.getTagCompound().hasUniqueId("Id")) t.id = i.getTagCompound().getUniqueId("Id");
            if (i.hasDisplayName()) t.name = i.getDisplayName();
            t.sync();
        }
        private ItemStack stack(@Nullable Tile t) {
            ItemStack s = new ItemStack(this);
            if (t == null) return s;
            if (!t.box.isEmpty()) { s.setTagInfo("Inventory", t.box.serializeNBT()); s.getTagCompound().setUniqueId("Id", t.id); }
            if (t.name != null) s.setStackDisplayName(t.name);
            return s;
        }
        @Override public void getDrops(NonNullList<ItemStack> l, IBlockAccess w, BlockPos p, IBlockState s, int fortune) { l.add(stack(at(w, p))); }
        @Override public boolean removedByPlayer(IBlockState s, World w, BlockPos p, EntityPlayer e, boolean harvest) { return harvest || super.removedByPlayer(s, w, p, e, false); }
        @Override public void harvestBlock(World w, EntityPlayer e, BlockPos p, IBlockState s, @Nullable TileEntity t, ItemStack tool) { super.harvestBlock(w, e, p, s, t, tool); w.setBlockToAir(p); }
        @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult r, World w, BlockPos p, EntityPlayer e) { return stack(at(w, p)); }
        @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
        @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos p) { Tile t = at(w, p); return t == null ? 0 : ItemHandlerHelper.calcRedstoneFromInventory(t.box); }
        /** picked up with one hit */
        @Override
        public void onBlockClicked(World w, BlockPos p, EntityPlayer e) {
            Tile t = at(w, p);
            if (e instanceof FakePlayer || w.isRemote || t == null || !w.isBlockModifiable(e, p)) return;
            t.disconnect();
            ItemStack s = stack(t);
            w.playEvent(2001, p, Block.getStateId(w.getBlockState(p)));
            w.setBlockToAir(p);
            ItemHandlerHelper.giveItemToPlayer(e, s);
        }
        @Override
        public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            if (e.isSneaking() || e instanceof FakePlayer) return false;
            Optional<EnumDyeColor> c = net.minecraftforge.oredict.DyeUtils.colorFromStack(e.getHeldItem(hand));
            if (w.isRemote) return true;
            if (c.isPresent() && c.get() != color) {
                Tile t = at(w, p);
                NBTTagCompound n = t == null ? null : t.writeToNBT(new NBTTagCompound());
                w.setBlockState(p, AllContent.TOOLBOXES.get(c.get()).getDefaultState().withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4)), 3);
                if (n != null && at(w, p) != null) { at(w, p).readFromNBT(n); at(w, p).sync(); }
                return true;
            }
            ModernMenus.openContainer(e, MENU, p.getX(), p.getY(), p.getZ());
            return true;
        }
    }

    public static class Tile extends TileModern {
        public final Box box = new Box(this::sync);
        public UUID id = UUID.randomUUID();
        @Nullable public String name;
        public int open;
        private float lid, lidBefore, drawers, drawersBefore;
        /** compartment, then the slot of each player's hotbar */
        private final Map<Integer, Map<EntityPlayer, Integer>> users = new HashMap<>();

        public ITextComponent title() { return name != null ? new TextComponentString(name) : new TextComponentTranslation(getBlockType().getTranslationKey() + ".name"); }
        public float lid(float p) { return lidBefore + (lid - lidBefore) * p; }
        public float drawers(float p) { return drawersBefore + (drawers - drawersBefore) * p; }
        void opened(int by) { open = Math.max(0, open + by); sync(); }

        private void here() { ALL.computeIfAbsent(world, w -> new HashMap<>()).put(pos, this); }
        private void gone() { Map<BlockPos, Tile> m = world == null ? null : ALL.get(world); if (m != null && m.get(pos) == this) m.remove(pos); }
        @Override public void onLoad() { here(); }
        @Override public void invalidate() { gone(); super.invalidate(); }
        @Override public void onChunkUnload() { gone(); super.onChunkUnload(); }

        @Override
        protected void clientTick() {
            here();
            lidBefore = lid; drawersBefore = drawers;
            boolean o = open > 0;
            if (o && lid == 0) { sound(SoundEvents.BLOCK_IRON_DOOR_OPEN, .25f, 1.2f); sound(SoundEvents.BLOCK_CHEST_OPEN, .1f, 1.1f); }
            if (!o && lid == 1) sound(SoundEvents.BLOCK_CHEST_CLOSE, .1f, 1.1f);
            float was = lid;
            lid = MathHelper.clamp(lid + (o ? .2f : -.2f), 0, 1);
            if (!o && was > 0 && lid == 0) sound(SoundEvents.BLOCK_IRON_DOOR_CLOSE, .25f, 1.2f);
            drawers += ((o ? 1 : 0) - drawers) * .2f;
        }
        private void sound(SoundEvent s, float v, float p) { world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, s, SoundCategory.BLOCKS, v, p + world.rand.nextFloat() * .1f, false); }

        void connect(int k, EntityPlayer p, int slot) {
            Map<EntityPlayer, Integer> m = users.computeIfAbsent(k, i -> new WeakHashMap<>());
            Integer was = m.get(p);
            if (was != null && was != slot) release(p, was, false);
            m.put(p, slot);
        }
        void disconnect() { for (Map<EntityPlayer, Integer> m : new ArrayList<>(users.values())) for (Map.Entry<EntityPlayer, Integer> e : new ArrayList<>(m.entrySet())) { release(e.getKey(), e.getValue(), false); tell(e.getKey()); } users.clear(); }
        void leave(int k, EntityPlayer p, int slot, boolean keep) {
            Map<EntityPlayer, Integer> m = users.get(k);
            if (m == null || m.remove(p) == null || keep) return;
            ItemStack s = p.inventory.getStackInSlot(slot);
            if (s.isEmpty()) return;
            p.inventory.setInventorySlotContents(slot, box.put(s.copy(), k, false));
        }

        @Override
        protected void serverTick() {
            here();
            for (Iterator<Map.Entry<Integer, Map<EntityPlayer, Integer>>> i = users.entrySet().iterator(); i.hasNext(); ) {
                Map.Entry<Integer, Map<EntityPlayer, Integer>> e = i.next();
                int k = e.getKey();
                ItemStack kind = box.kind[k];
                for (EntityPlayer p : new ArrayList<>(e.getValue().keySet())) {
                    int slot = e.getValue().get(p);
                    if (p.isDead || !kind.isEmpty() && !near(p, pos)) continue;
                    ItemStack s = p.inventory.getStackInSlot(slot);
                    if (kind.isEmpty() || !s.isEmpty() && !same(s, kind)) { e.getValue().remove(p); data(p).removeTag("" + slot); tell(p); continue; }
                    int want = (kind.getMaxStackSize() + 1) / 2, n = s.getCount();
                    boolean looks = p.openContainer instanceof Menu && ((Menu) p.openContainer).tile == this;
                    if (n < want) {
                        ItemStack x = box.take(want - n, k, true);
                        if (x.isEmpty() || !s.isEmpty() && !ItemHandlerHelper.canItemStacksStack(s, x)) continue;
                        if (looks) { release(p, slot, false); tell(p); continue; }
                        x = box.take(want - n, k, false);
                        x.grow(n);
                        p.inventory.setInventorySlotContents(slot, x);
                    } else if (n > want) {
                        ItemStack x = ItemHandlerHelper.copyStackWithSize(s, n - want);
                        if (box.put(x, k, true).getCount() == x.getCount()) continue;
                        if (looks) { release(p, slot, true); tell(p); continue; }
                        ItemStack left = box.put(x, k, false);
                        p.inventory.setInventorySlotContents(slot, ItemHandlerHelper.copyStackWithSize(s, want + left.getCount()));
                    }
                }
                if (kind.isEmpty() || e.getValue().isEmpty()) i.remove();
            }
        }
        @Override public boolean hasCapability(Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
        @Override public <T> T getCapability(Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(box) : super.getCapability(c, f); }
        @Override public NBTTagCompound getUpdateTag() { NBTTagCompound t = super.getUpdateTag(); t.setInteger("Open", open); return t; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setTag("Inventory", box.serializeNBT()); t.setUniqueId("Id", id); if (name != null) t.setString("CustomName", name); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); box.deserializeNBT(t.getCompoundTag("Inventory")); if (t.hasUniqueId("Id")) id = t.getUniqueId("Id"); name = t.hasKey("CustomName") ? t.getString("CustomName") : null; open = t.getInteger("Open"); }
        @Override public ITextComponent getDisplayName() { return title(); }
    }

    // ---- players: slot of the hotbar -> place and compartment ----

    public static NBTTagCompound data(EntityPlayer p) { NBTTagCompound t = p.getEntityData(); if (!t.hasKey(DATA, 10)) t.setTag(DATA, new NBTTagCompound()); return t.getCompoundTag(DATA); }
    public static double range(EntityPlayer p) { return CreateConfig.toolboxRange; }
    public static boolean near(EntityPlayer p, BlockPos b) { double r = range(p), d = p.getDistanceSqToCenter(b); return d < r * r; }
    /** the nearest first */
    public static List<Tile> around(EntityPlayer p, int most) {
        List<Tile> l = new ArrayList<>();
        for (Tile t : ALL.getOrDefault(p.world, Collections.emptyMap()).values()) if (!t.isInvalid() && near(p, t.getPos())) l.add(t);
        l.sort(Comparator.comparingDouble(t -> p.getDistanceSqToCenter(t.getPos())));
        return l.size() > most ? new ArrayList<>(l.subList(0, most)) : l;
    }
    private static void release(EntityPlayer p, int slot, boolean keep) {
        NBTTagCompound d = data(p), t = d.getCompoundTag("" + slot);
        if (!d.hasKey("" + slot)) return;
        d.removeTag("" + slot);
        BlockPos at = BlockPos.fromLong(t.getLong("Pos"));
        Tile x = p.world.isBlockLoaded(at) ? OfBlock.at(p.world, at) : null;
        if (x != null) x.leave(t.getInteger("Slot"), p, slot, keep || !near(p, at));
    }
    private static void tell(EntityPlayer p) { if (p instanceof EntityPlayerMP) CreateNet.toPlayer(p, "toolbox", data(p)); }
    public static void told(EntityPlayer p, NBTTagCompound t) { p.getEntityData().setTag(DATA, t); }

    /** from the ring of the belt: k -1 = take off; all = everything into the box */
    static void asked(EntityPlayer p, NBTTagCompound t) {
        BlockPos at = t.hasKey("Pos") ? BlockPos.fromLong(t.getLong("Pos")) : null;
        int slot = t.getInteger("Hotbar"), k = t.getInteger("Slot");
        if (slot < 0 || slot > 8 || p.isSpectator()) return;
        if (at == null) { release(p, slot, false); tell(p); return; }
        Tile x = near(p, at) && p.world.isBlockLoaded(at) ? OfBlock.at(p.world, at) : null;
        if (x == null) return;
        if (t.getBoolean("All")) {
            x.box.limited(() -> {
                for (int i = 0; i < 36; i++) {
                    if (data(p).hasKey("" + i) && data(p).getCompoundTag("" + i).getLong("Pos") == at.toLong()) release(p, i, true);
                    ItemStack s = p.inventory.getStackInSlot(i);
                    if (!s.isEmpty()) p.inventory.setInventorySlotContents(i, ItemHandlerHelper.insertItem(x.box, s, false));
                }
            });
            tell(p);
            return;
        }
        release(p, slot, false);
        if (k >= 0 && k < KINDS && !x.box.kind[k].isEmpty()) {
            ItemStack s = p.inventory.getStackInSlot(slot);
            if (!s.isEmpty() && !same(s, x.box.kind[k])) x.box.limited(() -> {
                ItemStack left = ItemHandlerHelper.insertItem(x.box, s, false);
                // somewhere else behind the hotbar
                for (int i = 9; i < 36 && !left.isEmpty(); i++) if (p.inventory.getStackInSlot(i).isEmpty()) { p.inventory.setInventorySlotContents(i, left); left = ItemStack.EMPTY; }
                p.inventory.setInventorySlotContents(slot, left);
            });
            NBTTagCompound d = new NBTTagCompound();
            d.setInteger("Slot", k);
            d.setLong("Pos", at.toLong());
            data(p).setTag("" + slot, d);
            x.connect(k, p, slot);
        }
        tell(p);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || p.ticksExisted % 20 != 0 || !p.getEntityData().hasKey(DATA)) return;
        NBTTagCompound d = data(p);
        boolean less = false;
        for (int i = 0; i < 9; i++) {
            if (!d.hasKey("" + i)) continue;
            BlockPos at = BlockPos.fromLong(d.getCompoundTag("" + i).getLong("Pos"));
            if (!p.world.isBlockLoaded(at)) continue;
            Tile t = OfBlock.at(p.world, at);
            if (t == null) { d.removeTag("" + i); less = true; } else t.connect(d.getCompoundTag("" + i).getInteger("Slot"), p, i);
        }
        if (less) tell(p);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { if (e.player.getEntityData().hasKey(DATA)) tell(e.player); }
    @SubscribeEvent public static void again(net.minecraftforge.event.entity.player.PlayerEvent.Clone e) { if (!e.isWasDeath() && e.getOriginal().getEntityData().hasKey(DATA)) e.getEntityPlayer().getEntityData().setTag(DATA, e.getOriginal().getEntityData().getTag(DATA)); }

    // ---- container ----

    public static class Menu extends GhostMenu {
        public final Tile tile;
        private static final int[] X = {79, 112, 145, 151, 145, 112, 79, 73}, Y = {37, 31, 37, 70, 103, 109, 103, 70};
        Menu(EntityPlayer p, Tile t) {
            super(p, null, 8, 165);
            tile = t;
            for (int k = 0; k < KINDS; k++) for (int i = 0; i < EACH; i++) {
                boolean first = i == 0;
                addSlotToContainer(new SlotItemHandler(t.box, k * EACH + i, first ? X[k] : -10000, first ? Y[k] : -10000) { @Override public boolean isEnabled() { return false; } });
            }
            if (!p.world.isRemote) t.opened(1);
        }
        @Override public void onContainerClosed(EntityPlayer p) { super.onContainerClosed(p); if (!p.world.isRemote) tile.opened(-1); }
        @Override public boolean canInteractWith(EntityPlayer p) { return !tile.isInvalid() && p.getDistanceSqToCenter(tile.getPos()) < 64; }
        @Override public void message(NBTTagCompound t) { t.setLong("Pos", tile.getPos().toLong()); t.setBoolean("All", true); asked(player, t); }
        @Override public boolean canDragIntoSlot(Slot s) { return s.slotNumber < FIRST; }
        @Override
        public ItemStack slotClick(int id, int button, ClickType type, EntityPlayer p) {
            if (id >= FIRST && type == ClickType.PICKUP) {
                int k = (id - FIRST) / EACH;
                ItemStack held = p.inventory.getItemStack(), in = inventorySlots.get(id).getStack();
                if (held.isEmpty() && in.isEmpty()) { tile.box.kind[k] = ItemStack.EMPTY; tile.sync(); return ItemStack.EMPTY; }
                if (!held.isEmpty()) {
                    // into the whole compartment
                    ItemStack one = button == 1 ? ItemHandlerHelper.copyStackWithSize(held, 1) : held.copy(), left = one;
                    for (int i = 0; i < EACH && !left.isEmpty(); i++) left = tile.box.insertItem(k * EACH + i, left, false);
                    held.shrink(one.getCount() - left.getCount());
                    p.inventory.setItemStack(held.isEmpty() ? ItemStack.EMPTY : held);
                    detectAndSendChanges();
                    return ItemStack.EMPTY;
                }
                // the last stack, not the first
                for (int i = EACH - 1; i > 0; i--) if (inventorySlots.get(FIRST + k * EACH + i).getHasStack()) return super.slotClick(FIRST + k * EACH + i, button, type, p);
            }
            return super.slotClick(id, button, type, p);
        }
        @Override
        public ItemStack transferStackInSlot(EntityPlayer p, int id) {
            Slot s = inventorySlots.get(id);
            if (!s.getHasStack()) return ItemStack.EMPTY;
            if (id < FIRST) { ItemStack l = ItemHandlerHelper.insertItem(tile.box, s.getStack(), false); s.putStack(l); return ItemStack.EMPTY; }
            ItemStack x = s.getStack().copy();
            int n = x.getCount();
            mergeItemStack(x, 0, FIRST, true);
            if (x.getCount() != n) tile.box.extractItem(id - FIRST, n - x.getCount(), false);
            detectAndSendChanges();
            return ItemStack.EMPTY;
        }
    }
}
