/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.deployer;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.kinetics.IRotor;
import com.electrifiedded.archaiclib.modern.kinetics.KineticText;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.logistics.Carried;
import com.electrifiedded.archaiclib.modern.logistics.IItemCarrier;
import com.electrifiedded.archaiclib.modern.logistics.IItemProcessor;
import com.electrifiedded.archaiclib.modern.logistics.LyingItemRules;
import com.electrifiedded.archaiclib.modern.machine.FakeHand;
import com.electrifiedded.archaiclib.modern.recipe.ModernRecipes;
import com.electrifiedded.archaiclib.modern.value.IValueBox;
import com.electrifiedded.archaiclib.modern.value.IValueHost;
import com.electrifiedded.archaiclib.modern.value.ValueBoxes;
import com.electrifiedded.create.AllRecipes;
import com.electrifiedded.create.processing.ItemSandPaper;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TileDeployer extends TileKinetic implements IItemProcessor, IValueHost {
    public enum State { WAITING, EXPANDING, RETRACTING }
    private static final int STROKE = 1000;
    public State state = State.WAITING;
    /** hits instead of using */
    public boolean punching;
    public final FakeHand.Grip grip = new FakeHand.Grip();
    private int timer;
    private float reach;
    private boolean bump, locked;
    private ItemStack crumbs = ItemStack.EMPTY;
    /** client, on a contraption: how far out; -1 = not on one */
    public float shown = -1, shownBefore = -1;
    /** a scene moves the hand */
    public void show(float to) { shownBefore = shown < 0 ? to : shown; shown = to; }
    public final FilterSlot filter = new FilterSlot(this, this::spot, this::sync);

    @Override public IValueBox valueOn(EnumFacing side) { return filter; }
    @Nullable
    private Vec3d spot(EnumFacing side) {
        IBlockState s = rotorState();
        if (!(s.getBlock() instanceof BlockDeployer)) return null;
        EnumFacing f = s.getValue(ModernProps.FACING6);
        if (side.getAxis() == f.getAxis() || side.getAxis() == ((IRotor) s.getBlock()).rotorAxis(s)) return null;
        return ValueBoxes.onSide(side, 8, 8, 15.5).subtract(new Vec3d(f.getDirectionVec()).scale(2 / 16d));
    }
    private EnumFacing facing() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockDeployer ? s.getValue(ModernProps.FACING6) : EnumFacing.DOWN; }
    private int step() { return speed() == 0 ? 0 : (int) MathHelper.clamp(Math.abs(speed() * 2), 8, 512); }
    private BlockPos target() { return pos.offset(facing(), 2); }
    private Vec3d along(double d) { return new Vec3d(pos).add(.5, .5, .5).add(new Vec3d(facing().getDirectionVec()).scale(d)); }

    void changeMode() { punching = !punching; sync(); }
    void lock(boolean on) { if (on != locked) { locked = on; sync(); } }
    void dropAll() {
        grip.letGo((WorldServer) world);
        filter.drop();
        InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), grip.held);
        for (ItemStack s : grip.extra) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), s);
        grip.held = ItemStack.EMPTY;
        grip.extra.clear();
    }

    // ---- the stroke ----
    @Override
    protected void kineticTick() {
        if (speed() == 0) return;
        if (grip.breaking != null && world.isAirBlock(grip.breaking)) grip.letGo((WorldServer) world);
        if (timer > 0) { timer -= step(); return; }
        switch (state) {
            case WAITING: waiting(); return;
            case EXPANDING:
                if (bump) meet();
                activate();
                state = State.RETRACTING;
                timer = STROKE;
                sync();
                return;
            default:
                state = State.WAITING;
                timer = STROKE / 2;
                sync();
        }
    }
    private void waiting() {
        if (!grip.held.isEmpty() && !filter.test(grip.held)) { grip.add(grip.held); grip.held = ItemStack.EMPTY; sync(); }
        // what came in and is good to go on with
        if (grip.held.isEmpty() && !filter.isEmpty())
            for (int i = 0; i < grip.extra.size(); i++) if (filter.test(grip.extra.get(i))) { grip.held = grip.extra.remove(i); sync(); break; }
        if (!grip.extra.isEmpty() || !punching && !worthIt()) { timer = step() * 10; return; }
        if (punching && !bump && startBump()) return;
        if (!locked) stroke();
    }
    /** not onto the same block, nor into the same fluid; items on a carrier come by themselves */
    private boolean worthIt() {
        ItemStack s = grip.held;
        BlockPos p = target();
        if (s.getItem() instanceof ItemBlock && world.getBlockState(p).getBlock() == ((ItemBlock) s.getItem()).getBlock()) return false;
        return s.isEmpty() || !overCarrier();
    }
    private boolean overCarrier() { return facing() == EnumFacing.DOWN && world.getTileEntity(target()) instanceof IItemCarrier; }
    private void stroke() {
        state = State.EXPANDING;
        Vec3d a = along(1.5), b = along(2.5);
        BlockPos p = target();
        IBlockState s = world.getBlockState(p);
        RayTraceResult r = world.isAirBlock(p) ? null : s.collisionRayTrace(world, p, a, b);
        reach = (float) (.5 + Math.min(r == null ? 1 : r.hitVec.distanceTo(a), .75));
        timer = STROKE;
        sync();
    }
    private void activate() {
        if (overCarrier()) return;
        EnumFacing f = facing();
        ItemStack before = grip.held.copy();
        FakeHand h = FakeHand.of((WorldServer) world);
        if (punching) h.punch(grip, along(1.5 + 1 / 64d), target(), f); else if (!polish()) h.use(grip, along(1.5 + 1 / 64d), target(), f);
        if (!grip.used.isEmpty()) { crumbs = grip.used; grip.used = ItemStack.EMPTY; }
        if (!ItemStack.areItemStacksEqual(before, grip.held)) sync();
    }
    /** sand paper on an item that lies there */
    private boolean polish() {
        if (!(grip.held.getItem() instanceof ItemSandPaper)) return false;
        for (net.minecraft.entity.item.EntityItem e : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, new AxisAlignedBB(target()), e -> e != null && !e.isDead)) {
            ItemStack in = e.getItem();
            ModernRecipes.Processing r = AllRecipes.ALL.find(AllRecipes.POLISHING, in);
            if (r == null) continue;
            crumbs = ItemHandlerHelper.copyStackWithSize(in, 1);
            for (ItemStack s : r.roll(in, world.rand)) grip.add(s);
            ItemStack left = in.copy();
            left.shrink(1);
            if (left.isEmpty()) e.setDead(); else e.setItem(left);
            wear();
            world.playSound(null, pos, SoundEvents.BLOCK_SAND_HIT, SoundCategory.BLOCKS, .25f, 1.4f);
            return true;
        }
        return true;
    }
    private void wear() { if (grip.held.attemptDamageItem(1, world.rand, null)) grip.held = ItemStack.EMPTY; }

    // ---- two fists ----
    @Nullable
    private TileDeployer partner() {
        for (int i = 2; i < 5; i++) {
            BlockPos p = pos.offset(facing(), i);
            TileDeployer t = world.isBlockLoaded(p) ? BlockDeployer.at(world, p) : null;
            if (t != null) return t;
        }
        return null;
    }
    private boolean startBump() {
        TileDeployer o = partner();
        if (o == null || o.facing() != facing().getOpposite() || !o.punching || o.speed() == 0) return false;
        float d = (float) (Math.sqrt(o.pos.distanceSq(pos)) - 2) * .5f;
        for (TileDeployer t : new TileDeployer[]{this, o}) { t.bump = true; t.reach = d; t.timer = STROKE; t.state = State.EXPANDING; t.sync(); }
        return true;
    }
    private void meet() {
        TileDeployer o = partner();
        if (o == null || !o.bump) { bump = false; return; }
        if (o.state != State.EXPANDING || o.timer > 0) return;
        bump = o.bump = false;
        o.state = State.RETRACTING;
        o.timer = STROKE;
        o.sync();
        com.electrifiedded.create.AllAwards.give(this, "fist_bump"); com.electrifiedded.create.AllAwards.give(o, "fist_bump");
        Vec3d m = new Vec3d(pos).add(new Vec3d(o.pos)).scale(.5);
        world.playSound(null, m.x + .5, m.y + .5, m.z + .5, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, SoundCategory.BLOCKS, .75f, .75f);
    }

    // ---- items on belts and depots ----
    /** what the held thing makes of this item; null = nothing */
    @Nullable
    private ModernRecipes.Processing recipe(ItemStack s) {
        ItemStack h = grip.held;
        if (h.getItem() instanceof ItemSandPaper) { ModernRecipes.Processing p = AllRecipes.ALL.find(AllRecipes.POLISHING, s); if (p != null) return p; }
        for (List<ModernRecipes.Processing> l : AllRecipes.deploying()) for (ModernRecipes.Processing p : l) if (p.takes(s) && p.inputs.size() > 1 && p.inputs.get(1).apply(h)) return p;
        return null;
    }
    @Override
    public Result received(Carried c, IItemCarrier on) {
        if (speed() == 0 || punching || facing() != EnumFacing.DOWN) return Result.PASS;
        if (state != State.WAITING) return Result.HOLD;
        if (locked) return Result.PASS;
        if (grip.held.isEmpty()) return Result.HOLD;
        if (recipe(c.stack) == null) return Result.PASS;
        stroke();
        return Result.HOLD;
    }
    @Override
    public Result held(Carried c, IItemCarrier on) {
        if (speed() == 0 || facing() != EnumFacing.DOWN) return Result.PASS;
        if (grip.held.isEmpty()) return Result.HOLD;
        ModernRecipes.Processing r = recipe(c.stack);
        if (r == null) return Result.PASS;
        if (state == State.RETRACTING && timer == STROKE) { work(c, on, r); return Result.HOLD; }
        if (state == State.WAITING) {
            if (locked) return Result.PASS;
            if (timer <= 0) stroke();
        }
        return Result.HOLD;
    }
    private void work(Carried c, IItemCarrier on, ModernRecipes.Processing r) {
        com.electrifiedded.create.AllAwards.give(this, "deployer");
        if (r.type.equals(AllRecipes.APPLICATION)) com.electrifiedded.create.AllAwards.cased(com.electrifiedded.archaiclib.modern.advance.Awards.ownerOf(world, getTileData()), net.minecraft.block.Block.getBlockFromItem(r.results.get(0).stack.getItem()));
        List<Carried> out = new ArrayList<>();
        for (ItemStack s : r.roll(c.stack, world.rand)) {
            Carried o = c.with(s);
            o.angle = LyingItemRules.isUpright(s) ? 180 : world.rand.nextInt(360);
            o.locked = false;
            out.add(o);
        }
        Carried left = null;
        if (c.stack.getCount() > 1) { left = c.copy(); left.stack.shrink(1); }
        boolean paper = grip.held.getItem() instanceof ItemSandPaper;
        if (paper) crumbs = ItemHandlerHelper.copyStackWithSize(c.stack, 1);
        if (!r.keepsTool) {
            if (grip.held.isItemStackDamageable()) wear();
            else {
                ItemStack rest = ForgeHooks.getContainerItem(ItemHandlerHelper.copyStackWithSize(grip.held, 1));
                grip.held.shrink(1);
                if (!rest.isEmpty()) if (grip.held.isEmpty()) grip.held = rest; else grip.add(rest);
            }
        }
        on.replace(c, out, left);
        if (grip.held.isEmpty()) { grip.held = ItemStack.EMPTY; world.playSound(null, pos, SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.BLOCKS, .25f, 1); }
        world.playSound(null, pos, paper ? SoundEvents.BLOCK_SAND_HIT : SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, .25f, paper ? 1.4f : .75f);
        sync();
    }

    // ---- inventory: first what is too much, then the hand ----
    private final IItemHandler items = new IItemHandler() {
        @Override public int getSlots() { return 1 + grip.extra.size(); }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Nonnull @Override public ItemStack getStackInSlot(int slot) { return slot < grip.extra.size() ? grip.extra.get(slot) : grip.held; }
        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack s, boolean simulate) {
            ItemStack h = grip.held;
            if (slot < grip.extra.size() || s.isEmpty() || !filter.test(s) || !h.isEmpty() && !ItemHandlerHelper.canItemStacksStack(h, s)) return s;
            int n = Math.min(s.getCount(), s.getMaxStackSize() - h.getCount());
            if (n <= 0) return s;
            if (!simulate) { grip.held = ItemHandlerHelper.copyStackWithSize(s, h.getCount() + n); sync(); }
            return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - n);
        }
        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int n, boolean simulate) {
            boolean extra = slot < grip.extra.size();
            ItemStack s = getStackInSlot(slot);
            // with a filter only what does not belong into the hand
            if (n <= 0 || s.isEmpty() || !extra && !filter.isEmpty() && filter.test(s)) return ItemStack.EMPTY;
            n = Math.min(n, s.getCount());
            if (simulate) return ItemHandlerHelper.copyStackWithSize(s, n);
            ItemStack out = s.splitStack(n);
            if (s.isEmpty()) if (extra) grip.extra.remove(slot); else grip.held = ItemStack.EMPTY;
            sync();
            return out;
        }
    };
    @Override public boolean hasCapability(@Nonnull Capability<?> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, @Nullable EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(items) : super.getCapability(c, f); }

    // ---- goggles ----
    @Override
    public boolean addGoggleLines(List<String> l, boolean sneaking) {
        KineticText.line(l, 0, KineticText.tr("tooltip.deployer.header"));
        KineticText.line(l, 0, TextFormatting.YELLOW + KineticText.tr("tooltip.deployer." + (punching ? "punching" : "using")));
        if (!grip.held.isEmpty()) KineticText.line(l, 0, TextFormatting.GREEN + KineticText.tr("tooltip.deployer.contains", grip.held.getDisplayName(), grip.held.getCount()));
        super.addGoggleLines(l, sneaking);
        return true;
    }
    @Override
    public boolean addHoverLines(List<String> l, boolean sneaking) {
        if (super.addHoverLines(l, sneaking)) return true;
        if (speed() == 0 || grip.extra.isEmpty()) return false;
        KineticText.line(l, 0, TextFormatting.GOLD + KineticText.tr("hint.full_deployer.title"));
        for (String s : KineticText.hint(KineticText.tr("hint.full_deployer"), 36)) KineticText.line(l, 0, s);
        return true;
    }

    // ---- client ----
    @Override protected void clientTick() { super.clientTick(); if (timer > 0) timer -= step(); }
    /** blocks the hand is out */
    public float out(float partial) { if (shown >= 0) return shownBefore < 0 ? shown : shownBefore + (shown - shownBefore) * partial;
        float p = 0, t = (timer - partial * step()) / STROKE;
        if (state == State.EXPANDING) { p = 1 - t; if (bump) p *= p; }
        if (state == State.RETRACTING) p = t;
        float hand = punching ? 3 / 16f : grip.held.isEmpty() ? 0 : 4 / 16f;
        return Math.min(MathHelper.clamp(p, 0, 1) * (reach + hand), 21 / 16f);
    }
    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(3); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setString("State", state.name());
        t.setString("Mode", punching ? "PUNCH" : "USE");
        t.setInteger("Timer", timer);
        t.setBoolean("Powered", locked);
        t.setBoolean("Fistbump", bump);
        t.setFloat("Reach", reach);
        t.setTag("HeldItem", grip.held.writeToNBT(new NBTTagCompound()));
        NBTTagList l = new NBTTagList();
        for (ItemStack s : grip.extra) l.appendTag(s.writeToNBT(new NBTTagCompound()));
        t.setTag("Overflow", l);
        t.merge(filter.write());
        return super.writeToNBT(t);
    }
    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound t = super.getUpdateTag();
        if (!crumbs.isEmpty()) t.setTag("Particle", crumbs.writeToNBT(new NBTTagCompound()));
        crumbs = ItemStack.EMPTY;
        return t;
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        state = State.WAITING;
        for (State s : State.values()) if (s.name().equals(t.getString("State"))) state = s;
        punching = t.getString("Mode").equals("PUNCH");
        timer = t.getInteger("Timer");
        locked = t.getBoolean("Powered");
        bump = t.getBoolean("Fistbump");
        reach = t.getFloat("Reach");
        grip.held = new ItemStack(t.getCompoundTag("HeldItem"));
        grip.extra.clear();
        for (NBTBase b : t.getTagList("Overflow", 10)) { ItemStack s = new ItemStack((NBTTagCompound) b); if (!s.isEmpty()) grip.extra.add(s); }
        filter.read(t);
        if (world == null || !world.isRemote || !t.hasKey("Particle")) return;
        ItemStack s = new ItemStack(t.getCompoundTag("Particle"));
        if (s.isEmpty()) return;
        Vec3d a = along(reach + 1);
        for (int i = 0; i < 20; i++)
            world.spawnParticle(EnumParticleTypes.ITEM_CRACK, a.x, a.y, a.z, (world.rand.nextDouble() - .5) * .25, world.rand.nextDouble() * .125, (world.rand.nextDouble() - .5) * .25, Item.getIdFromItem(s.getItem()), s.getMetadata());
    }
}
