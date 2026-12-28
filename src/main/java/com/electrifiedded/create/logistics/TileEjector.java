/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.logistics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

public class TileEjector extends TileKinetic implements ISideInput, IValueBox {
    static final int RANGE = 32;
    private static final int CHARGED = 0, LAUNCHING = 1, RETRACTING = 2;
    /** an item in the air */
    public static final class Flying { public ItemStack stack; public int age; Flying(ItemStack s, int a) { stack = s; age = a; } }

    public ItemStack held = ItemStack.EMPTY;
    public final List<Flying> flying = new ArrayList<>();
    private int far = 1, up, state = RETRACTING, amount;
    private float lid = 1, lidBefore = 1;
    private boolean powered;
    // the throw: see Create's EntityLauncher for how these were found
    private double vx, vy, time;
    { calculate(); }

    void aim(int far, int up) { this.far = Math.max(1, Math.min(RANGE, far)); this.up = MathHelper.clamp(up, -RANGE, RANGE); calculate(); sync(); }
    private void calculate() {
        double x = far, y = up, error = -.0007 * (x + .5) * (x + .5) + .484 - Math.min(5, y) / 5 * Math.min(1, .076 * x - .0014 * x * x);
        double peak = Math.max(0, y + (x + .5) / 8) + (x <= 1 ? 1 : 4);
        vy = Math.sqrt(2 * peak / 13) + .015 * peak;
        double top = Math.log(98 / (25 * vy + 98)) / (2 * Math.log(7) - 2 * Math.log(5) - Math.log(2));
        time = Math.sqrt(peak - vy) * 4.87 + .115 * (peak - vy) + top;
        vx = (x - error + .5) / (-10.6033 * (-1 + Math.pow(.91, time)));
    }
    public double flightTime() { return Math.max(3, time); }
    public EnumFacing facing() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockEjector ? s.getValue(ModernProps.FACING4) : EnumFacing.NORTH; }
    public Vec3d pathAt(double t) {
        double f = Math.pow(.98, t), x = vx * -10.6033 * (-1 + Math.pow(.91, t)), y = vy * -49.4983 * f + 49.4983 * vy - 194.033 * f - 3.92 * t + 194.033;
        double k = Math.pow(MathHelper.clamp(t / time, 0, 1), 3);
        x += (far - x) * k;
        y += (up - y) * k * .5;
        return new Vec3d(pos).add(.5 + facing().getXOffset() * x, .5 + y, .5 + facing().getZOffset() * x);
    }
    private Vec3d speedAt(double t) {
        double f = Math.pow(.98, t), x = vx * Math.pow(.91, t);
        return new Vec3d(facing().getXOffset() * x, vy * f + (f - 1) / (.98 - 1) * -.0784, facing().getZOffset() * x);
    }

    @Override protected void start() { super.start(); look(world.isBlockPowered(pos)); }
    void look(boolean on) { if (on == powered) return; powered = on; sync(); }
    private float winding() { double d = Math.sqrt(far * far + up * up); return (float) (Math.abs(speed()) / 256 / Math.max(1, d)); }
    public float lid(float partial) { return lidBefore + (lid - lidBefore) * partial; }
    private void moveLid() {
        lidBefore = lid;
        if (state == LAUNCHING) lid += (1 - lid) * .8f;
        else if (state == CHARGED) lid = lidBefore = 0;
        else lid = MathHelper.clamp(lid - winding(), 0, 1);
    }

    @Override protected void clientTick() { super.clientTick(); moveLid(); for (Flying f : flying) f.age++; flying.removeIf(f -> f.age > flightTime() + 5); }
    @Override
    protected void kineticTick() {
        super.kineticTick();
        fly();
        moveLid();
        if (state == LAUNCHING && lid > 15 / 16f) { state = RETRACTING; lid = 1; sync(); }
        else if (state == RETRACTING) {
            if (lid == 0) { state = CHARGED; sync(); }
            else if (speed() != 0 && world.getTotalWorldTime() % ((int) (1 / (winding() * 5)) + 1) == 0) world.playSound(null, pos, SoundEvents.BLOCK_WOOD_BUTTON_CLICK_OFF, SoundCategory.BLOCKS, .125f, 1.5f - lid);
        }
        if (state != CHARGED || powered) return;
        if (!held.isEmpty() && held.getCount() >= amount && room()) launch();
        else for (Entity e : riders()) if (e.onGround && !e.isSneaking()) { launch(); break; }
    }

    private List<Entity> riders() {
        return world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos).shrink(1 / 16d).offset(0, 1 / 8d, 0),
                e -> e != null && e.isEntityAlive() && !(e instanceof EntityItem) && !e.isRiding() && e.getPushReaction() == net.minecraft.block.material.EnumPushReaction.NORMAL && !(e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator()) && e.posY >= pos.getY() + .7);
    }
    @Nullable private ISideInput aimedAt(@Nullable BlockPos hit) { TileEntity t = world.getTileEntity(hit != null ? hit : pos.up(up).offset(facing(), far)); return t instanceof ISideInput ? (ISideInput) t : null; }
    private boolean room() { ISideInput t = aimedAt(null); return t == null || t.slideIn(new Carried(held.copy()), EnumFacing.DOWN, true).getCount() < held.getCount(); }

    private void launch() {
        if (!held.isEmpty()) { flying.add(new Flying(held, 0)); held = ItemStack.EMPTY; world.updateComparatorOutputLevel(pos, getBlockType()); }
        for (Entity e : riders()) {
            e.onGround = false;
            float yaw = e.rotationYaw, pitch = e.rotationPitch;
            double k = 1;
            if (e instanceof EntityPlayerMP && ((EntityPlayerMP) e).getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem() == Items.ELYTRA) { yaw = facing().getHorizontalAngle(); pitch = -35; k = .75; }
            if (e instanceof EntityPlayerMP) ((EntityPlayerMP) e).connection.setPlayerLocation(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, yaw, pitch);
            else e.setPosition(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5);
            e.motionX = facing().getXOffset() * vx * .91 * k;
            e.motionY = vy * .98 * k;
            e.motionZ = facing().getZOffset() * vx * .91 * k;
            e.fallDistance = 0;
            e.velocityChanged = true;
            if (k != 1) ((EntityPlayerMP) e).setElytraFlying();
            if (e instanceof EntityPlayerMP && far >= RANGE && Math.abs(speed()) > com.electrifiedded.archaiclib.modern.kinetics.KineticConfig.maxRpm - 1) com.electrifiedded.create.AllAwards.give((EntityPlayerMP) e, "ejector_maxed");
        }
        state = LAUNCHING;
        world.playSound(null, pos, SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, .35f, 1);
        world.playSound(null, pos, SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, .1f, 1.4f);
        sync();
    }

    private void fly() {
        for (Iterator<Flying> i = flying.iterator(); i.hasNext(); ) {
            Flying f = i.next();
            Vec3d a = pathAt(f.age);
            RayTraceResult h = f.age <= 2 ? null : world.rayTraceBlocks(a, pathAt(f.age + 1), false, true, false);
            if (h == null && ++f.age <= flightTime()) continue;
            i.remove();
            Vec3d at = h == null ? pathAt(flightTime()) : h.hitVec.add(new Vec3d(h.sideHit.getDirectionVec()).scale(.25));
            ISideInput t = aimedAt(h == null ? null : h.getBlockPos());
            ItemStack rest = t == null ? f.stack : t.slideIn(new Carried(f.stack.copy()), EnumFacing.DOWN, false);
            if (!rest.isEmpty()) drop(rest, at, speedAt(f.age).scale(.5));
            sync();
        }
    }
    private void drop(ItemStack s, Vec3d at, Vec3d v) {
        EntityItem e = new EntityItem(world, at.x, at.y, at.z, s);
        e.motionX = v.x; e.motionY = v.y; e.motionZ = v.z;
        e.setDefaultPickupDelay();
        world.spawnEntity(e);
    }
    void dropAll() {
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), held);
        for (Flying f : flying) drop(f.stack, pathAt(f.age), speedAt(f.age));
        held = ItemStack.EMPTY;
        flying.clear();
    }

    // ---- items ----

    /** @return what does not fit */
    ItemStack put(ItemStack s, boolean simulate) {
        if (s.isEmpty() || state != CHARGED || !held.isEmpty() && !ItemHandlerHelper.canItemStacksStack(held, s)) return s;
        int n = Math.min(s.getCount(), Math.min(s.getMaxStackSize(), amount == 0 ? 64 : amount) - held.getCount());
        if (n <= 0) return s;
        if (!simulate) { held = ItemHandlerHelper.copyStackWithSize(s, held.getCount() + n); world.updateComparatorOutputLevel(pos, getBlockType()); sync(); }
        return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - n);
    }
    void swap(EntityPlayer p, EnumHand hand) {
        ItemStack in = p.getHeldItem(hand), was = held;
        held = ItemStack.EMPTY;
        p.setHeldItem(hand, put(in, false));
        if (!was.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, was);
        sync();
    }
    @Override public ItemStack slideIn(Carried c, EnumFacing moving, boolean simulate) { return put(c.stack, simulate); }
    private final IItemHandler items = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Nonnull @Override public ItemStack getStackInSlot(int i) { return held; }
        @Nonnull @Override public ItemStack insertItem(int i, @Nonnull ItemStack s, boolean simulate) { return put(s, simulate); }
        @Nonnull
        @Override
        public ItemStack extractItem(int i, int n, boolean simulate) {
            if (held.isEmpty() || n <= 0) return ItemStack.EMPTY;
            ItemStack out = ItemHandlerHelper.copyStackWithSize(held, Math.min(n, held.getCount()));
            if (!simulate) { held.shrink(out.getCount()); sync(); }
            return out;
        }
        @Override public int getSlotLimit(int i) { return 64; }
    };
    @Override public boolean hasCapability(@Nonnull Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items) : super.getCapability(c, f); }

    // ---- stack size ----

    @Override public String valueTitle() { return "create.weighted_ejector.stack_size"; }
    @Override public int valueColumns() { return 64; }
    @Override public int valueMilestone() { return 16; }
    @SuppressWarnings("deprecation") @Override public String[] valueRows() { return new String[]{net.minecraft.util.text.translation.I18n.translateToLocal(valueTitle())}; }
    @Override public int valueRow() { return 0; }
    @Override public int valueColumn() { return amount; }
    @Override public void applyValue(int row, int column) { amount = column; sync(); }
    @Override public String valueText(int row, int column) { return column == 0 ? "*" : String.valueOf(column); }
    @Override public String valueShort() { return valueText(0, amount); }
    @Nullable @Override public Vec3d valueSpot(EnumFacing side) { return side.getAxis() == facing().getAxis() ? ValueBoxes.onSide(side, 8, 6, 15.5) : null; }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(flying.isEmpty() ? 1 : RANGE + 8); }
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("HorizontalDistance", far);
        t.setInteger("VerticalDistance", up);
        t.setBoolean("Powered", powered);
        t.setInteger("State", state);
        t.setInteger("ScrollValue", amount);
        t.setFloat("Lid", lid);
        t.setTag("HeldItem", held.writeToNBT(new NBTTagCompound()));
        NBTTagList l = new NBTTagList();
        for (Flying f : flying) { NBTTagCompound n = f.stack.writeToNBT(new NBTTagCompound()); n.setInteger("Age", f.age); l.appendTag(n); }
        t.setTag("LaunchedItems", l);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        far = Math.max(1, t.getInteger("HorizontalDistance"));
        up = t.getInteger("VerticalDistance");
        calculate();
        powered = t.getBoolean("Powered");
        state = t.getInteger("State");
        amount = MathHelper.clamp(t.getInteger("ScrollValue"), 0, 64);
        lid = t.getFloat("Lid");
        held = new ItemStack(t.getCompoundTag("HeldItem"));
        flying.clear();
        for (NBTBase b : t.getTagList("LaunchedItems", 10)) flying.add(new Flying(new ItemStack((NBTTagCompound) b), ((NBTTagCompound) b).getInteger("Age")));
        super.readFromNBT(t);
    }
}
