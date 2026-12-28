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
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

import com.electrifiedded.archaiclib.modern.filter.ItemFilter;
import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.crafting.*;
import net.minecraft.network.datasync.*;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.items.wrapper.InvWrapper;

/** A sheet on the wall that crafts with what the player carries. */
public final class Blueprint {
    private Blueprint() {}
    private static final String MENU = "create:crafting_blueprint";
    static void init() { ModernMenus.container(MENU, (p, x, y, z) -> menu(p, x, y), (p, x, y, z) -> Client.screen(menu(p, x, y))); }
    private static final class Client { static Object screen(@Nullable Menu m) { return m == null ? null : new com.electrifiedded.create.client.GuiBlueprint(m); } }
    @Nullable private static Menu menu(EntityPlayer p, int id, int n) { Entity e = p.world.getEntityByID(id); return e instanceof Sheet ? new Menu(p, (Sheet) e, n) : null; }

    public static class OfItem extends ModernItem {
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing side, float hx, float hy, float hz) {
            ItemStack s = p.getHeldItem(h);
            pos = pos.offset(side);
            if (!p.canPlayerEdit(pos, side, s)) return EnumActionResult.FAIL;
            Sheet e = new Sheet(w, pos, side, side.getAxis().isHorizontal() ? EnumFacing.DOWN : p.getHorizontalFacing());
            if (!e.onValidSurface()) return EnumActionResult.FAIL;
            if (!w.isRemote) { e.playPlaceSound(); w.spawnEntity(e); }
            s.shrink(1);
            return EnumActionResult.SUCCESS;
        }
    }

    public static class Sheet extends EntityHanging implements IEntityAdditionalSpawnData {
        private static final DataParameter<NBTTagCompound> RECIPES = EntityDataManager.createKey(Sheet.class, DataSerializers.COMPOUND_TAG);
        public int size = 1;
        private EnumFacing face = EnumFacing.SOUTH, up = EnumFacing.DOWN;

        public Sheet(World w) { super(w); }
        Sheet(World w, BlockPos p, EnumFacing face, EnumFacing up) {
            super(w, p);
            for (size = 3; size > 1; size--) { place(face, up); if (onValidSurface()) return; }
            place(face, up);
        }
        @Override protected void entityInit() { super.entityInit(); dataManager.register(RECIPES, new NBTTagCompound()); }
        @Override public int getWidthPixels() { return 16 * size; }
        @Override public int getHeightPixels() { return 16 * size; }
        @Override public float getEyeHeight() { return 0; }

        private void place(EnumFacing f, EnumFacing u) {
            face = facingDirection = f;
            up = u;
            if (f.getAxis().isHorizontal()) { rotationPitch = 0; rotationYaw = f.getHorizontalIndex() * 90; }
            else { rotationPitch = -90 * f.getAxisDirection().getOffset(); rotationYaw = u.getAxis().isHorizontal() ? 180 + u.getHorizontalAngle() : 0; }
            prevRotationPitch = rotationPitch;
            prevRotationYaw = rotationYaw;
            updateBoundingBox();
        }
        @Override protected void updateFacingWithBoundingBox(EnumFacing f) { place(f, up == null ? EnumFacing.DOWN : up); }
        private EnumFacing right() { return face.getAxis().isHorizontal() ? face.rotateYCCW() : up.rotateY(); }
        private EnumFacing top() { return face.getAxis().isHorizontal() ? EnumFacing.UP : face == EnumFacing.UP ? up : up.getOpposite(); }
        @Override
        protected void updateBoundingBox() {
            if (face == null || hangingPosition == null) return;
            Vec3d m = new Vec3d(hangingPosition).add(.5, .5, .5).subtract(new Vec3d(face.getDirectionVec()).scale(.46875));
            posX = m.x; posY = m.y; posZ = m.z;
            if (size == 2) m = m.add(new Vec3d(right().getDirectionVec()).scale(.5)).add(new Vec3d(top().getDirectionVec()).scale(.5));
            double s = size / 2d, d = 1 / 32d;
            EnumFacing.Axis a = face.getAxis();
            double x = a == EnumFacing.Axis.X ? d : s, y = a == EnumFacing.Axis.Y ? d : s, z = a == EnumFacing.Axis.Z ? d : s;
            setEntityBoundingBox(new AxisAlignedBB(m.x - x, m.y - y, m.z - z, m.x + x, m.y + y, m.z + z));
        }
        @Override
        public boolean onValidSurface() {
            if (!world.getCollisionBoxes(this, getEntityBoundingBox()).isEmpty()) return false;
            BlockPos on = hangingPosition.offset(face.getOpposite());
            int from = (size - 1) / -2;
            for (int i = 0; i < size; i++) for (int j = 0; j < size; j++) {
                BlockPos p = on.offset(right(), i + from).offset(top(), j + from);
                IBlockState s = world.getBlockState(p);
                if (!s.isSideSolid(world, p, face) && !s.getMaterial().isSolid() && !net.minecraft.block.BlockRedstoneDiode.isDiode(s)) return false;
            }
            return world.getEntitiesInAABBexcluding(this, getEntityBoundingBox(), e -> e instanceof EntityHanging).isEmpty();
        }
        @Override public void playPlaceSound() { playSound(SoundEvents.ENTITY_PAINTING_PLACE, 1, 1); }
        @Override
        public void onBroken(@Nullable Entity by) {
            if (!world.getGameRules().getBoolean("doEntityDrops")) return;
            playSound(SoundEvents.ENTITY_PAINTING_BREAK, 1, 1);
            if (!(by instanceof EntityPlayer) || !((EntityPlayer) by).isCreative()) entityDropItem(new ItemStack(AllContent.BLUEPRINT), 0);
        }
        @Override public ItemStack getPickedResult(RayTraceResult r) { return new ItemStack(AllContent.BLUEPRINT); }
        @Override public void setLocationAndAngles(double x, double y, double z, float yaw, float pitch) { setPosition(x, y, z); }
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        @Override public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int n, boolean t) { BlockPos p = hangingPosition.add(x - posX, y - posY, z - posZ); setPosition(p.getX(), p.getY(), p.getZ()); }

        // ---- its fields: 9 ingredients, two pictures ----

        public ItemStackHandler items(int n) {
            ItemStackHandler h = new ItemStackHandler(11);
            NBTTagCompound t = dataManager.get(RECIPES);
            if (t.hasKey("" + n)) { h.deserializeNBT(t.getCompoundTag("" + n).copy()); if (h.getSlots() != 11) h.setSize(11); }
            return h;
        }
        public boolean guessed(int n) { return dataManager.get(RECIPES).getBoolean("Guessed" + n); }
        void save(int n, ItemStackHandler h, boolean guessed) {
            NBTTagCompound t = dataManager.get(RECIPES).copy();
            t.setTag("" + n, h.serializeNBT());
            t.setBoolean("Guessed" + n, guessed);
            dataManager.set(RECIPES, t);
        }
        public int field(Vec3d v) {
            if (size == 1) return 0;
            v = v.rotateYaw((float) Math.toRadians(rotationYaw)).rotatePitch((float) Math.toRadians(rotationPitch)).add(.5, .5, 0);
            if (size == 3) v = v.add(1, 1, 0);
            return MathHelper.clamp(MathHelper.floor(v.x), 0, size - 1) + MathHelper.clamp(MathHelper.floor(v.y), 0, size - 1) * size;
        }
        /** a hit empties a field first */
        @Override
        public boolean hitByEntity(Entity by) {
            if (!(by instanceof EntityPlayer) || world.isRemote) return super.hitByEntity(by);
            Vec3d a = by.getPositionEyes(1);
            RayTraceResult r = getEntityBoundingBox().calculateIntercept(a, a.add(by.getLookVec().scale(6)));
            if (r == null) return super.hitByEntity(by);
            int n = field(r.hitVec.subtract(getPositionVector()));
            if (items(n).getStackInSlot(9).isEmpty()) return super.hitByEntity(by);
            save(n, new ItemStackHandler(11), false);
            return true;
        }

        @Override
        public EnumActionResult applyPlayerInteraction(EntityPlayer p, Vec3d at, EnumHand hand) {
            if (p instanceof FakePlayer || hand != EnumHand.MAIN_HAND) return EnumActionResult.PASS;
            int n = field(at);
            if (world.isRemote) return EnumActionResult.SUCCESS;
            if (!(p.getHeldItem(hand).getItem() instanceof WrenchItem) && !items(n).getStackInSlot(9).isEmpty()) craft(p, n);
            else ModernMenus.openContainer(p, MENU, getEntityId(), n, 0);
            return EnumActionResult.SUCCESS;
        }
        private void craft(EntityPlayer p, int n) {
            ItemStackHandler h = items(n);
            List<java.util.function.Predicate<ItemStack>> want = new ArrayList<>();
            for (int i = 0; i < 9; i++) want.add(h.getStackInSlot(i).isEmpty() ? null : ItemFilter.compile(h.getStackInSlot(i)));
            IItemHandlerModifiable inv = new InvWrapper(p.inventory);
            int made = 0;
            do {
                Map<Integer, ItemStack> taken = new HashMap<>();
                InventoryCrafting g = grid();
                boolean ok = true;
                for (int i = 0; i < 9 && ok; i++) {
                    if (want.get(i) == null) continue;
                    ok = false;
                    for (int k = 0; k < 36 && !ok; k++) {
                        ItemStack s = inv.getStackInSlot(k);
                        if (s.isEmpty() || !want.get(i).test(s)) continue;
                        ItemStack one = inv.extractItem(k, 1, false);
                        if (taken.containsKey(k)) taken.get(k).grow(1); else taken.put(k, one.copy());
                        g.setInventorySlotContents(i, one);
                        ok = true;
                    }
                }
                IRecipe r = ok ? CraftingManager.findMatchingRecipe(g, world) : null;
                ItemStack out = r == null ? ItemStack.EMPTY : r.getCraftingResult(g);
                if (out.isEmpty() || made + out.getCount() > out.getMaxStackSize()) {
                    for (Map.Entry<Integer, ItemStack> e : taken.entrySet()) { ItemStack left = inv.insertItem(e.getKey(), e.getValue(), false); if (!left.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, left); }
                    return;
                }
                if (made == 0) world.playSound(null, p.getPosition(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, .2f, 1 + rand.nextFloat());
                made += out.getCount();
                out.onCrafting(world, p, out.getCount());
                net.minecraftforge.fml.common.FMLCommonHandler.instance().firePlayerCraftingEvent(p, out, g);
                net.minecraftforge.common.ForgeHooks.setCraftingPlayer(p);
                NonNullList<ItemStack> rest = CraftingManager.getRemainingItems(g, world);
                net.minecraftforge.common.ForgeHooks.setCraftingPlayer(null);
                ItemHandlerHelper.giveItemToPlayer(p, out);
                for (ItemStack s : rest) if (!s.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, s);
            } while (p.isSneaking());
        }

        private NBTTagCompound look() { NBTTagCompound t = new NBTTagCompound(); t.setByte("Face", (byte) face.getIndex()); t.setByte("Orientation", (byte) up.getIndex()); t.setInteger("Size", size); return t; }
        private void look(NBTTagCompound t) { size = MathHelper.clamp(t.getInteger("Size"), 1, 3); place(EnumFacing.byIndex(t.getByte("Face")), EnumFacing.byIndex(t.getByte("Orientation"))); }
        @Override public void writeEntityToNBT(NBTTagCompound t) { super.writeEntityToNBT(t); t.merge(look()); t.setTag("Recipes", dataManager.get(RECIPES).copy()); }
        @Override public void readEntityFromNBT(NBTTagCompound t) { super.readEntityFromNBT(t); look(t); dataManager.set(RECIPES, t.getCompoundTag("Recipes").copy()); }
        @Override public void writeSpawnData(ByteBuf b) { NBTTagCompound t = look(); t.setLong("At", hangingPosition.toLong()); net.minecraftforge.fml.common.network.ByteBufUtils.writeTag(b, t); }
        @Override public void readSpawnData(ByteBuf b) { NBTTagCompound t = net.minecraftforge.fml.common.network.ByteBufUtils.readTag(b); hangingPosition = BlockPos.fromLong(t.getLong("At")); look(t); }
    }
    static InventoryCrafting grid() { return new InventoryCrafting(new Container() { @Override public boolean canInteractWith(EntityPlayer p) { return false; } @Override public void onCraftMatrixChanged(IInventory i) {} }, 3, 3); }

    public static class Menu extends GhostMenu {
        public final Sheet sheet;
        public final int field;
        final ItemStackHandler h;
        private boolean guessed;
        Menu(EntityPlayer p, Sheet s, int n) {
            super(p, null, 8, 131);
            sheet = s;
            field = n;
            h = s.items(n);
            guessed = s.guessed(n);
            for (int i = 0; i < 9; i++) addSlotToContainer(new Ghost(h, i, 29 + i % 3 * 18, 21 + i / 3 * 18));
            addSlotToContainer(new Ghost(h, 9, 123, 40));
            addSlotToContainer(new Ghost(h, 10, 135, 57));
        }
        @Override protected boolean repeats() { return true; }
        @Override protected ItemStack picture(int slot, ItemStack held) { return slot < FIRST + 9 ? ItemHandlerHelper.copyStackWithSize(held, 1) : held.copy(); }
        /** the result shows itself */
        @Override
        protected void changed() {
            if (player.world.isRemote) return;
            InventoryCrafting g = grid();
            for (int i = 0; i < 9; i++) g.setInventorySlotContents(i, h.getStackInSlot(i).copy());
            IRecipe r = CraftingManager.findMatchingRecipe(g, player.world);
            if (r != null) { h.setStackInSlot(9, r.getCraftingResult(g)); guessed = true; }
            else if (guessed) { h.setStackInSlot(9, ItemStack.EMPTY); guessed = false; }
            sheet.save(field, h, guessed);
        }
        @Override
        public ItemStack slotClick(int id, int b, ClickType c, EntityPlayer p) {
            if (id != FIRST + 9 && id != FIRST + 10) return super.slotClick(id, b, c, p);
            ItemStack held = p.inventory.getItemStack();
            h.setStackInSlot(id - FIRST, c == ClickType.PICKUP ? held.copy() : ItemStack.EMPTY);
            if (id == FIRST + 9) guessed = false;
            if (!p.world.isRemote) sheet.save(field, h, guessed);
            return ItemStack.EMPTY;
        }
        @Override public void message(NBTTagCompound t) { for (int i = 0; i < 11; i++) h.setStackInSlot(i, ItemStack.EMPTY); guessed = false; sheet.save(field, h, false); }
        @Override public boolean canInteractWith(EntityPlayer p) { return !sheet.isDead && p.getDistanceSq(sheet) < 64; }
    }
}
