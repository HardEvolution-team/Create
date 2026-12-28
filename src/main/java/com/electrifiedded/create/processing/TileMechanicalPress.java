/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.recipe.ModernRecipes;
import com.electrifiedded.archaiclib.modern.recipe.RecipeIndex;
import com.electrifiedded.create.AllRecipes;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/** Presses items lying below, on a depot, or together in a basin. */
public class TileMechanicalPress extends TileBasinOperator implements IItemProcessor {
    /** ticks of one stroke at 1 per tick; the head is down in the middle */
    private static final int CYCLE = 240, SCAN = 10;
    /** how far the head comes down */
    private static final float[] REACH = {1, 19 / 16f, 22 / 16f};
    private static final int WORLD = 0, CARRIED = 1, BASIN = 2;
    private int ticks, before, scan = SCAN, mode;
    private boolean running;
    /** what was just pressed, for the particles; sent once */
    private final List<ItemStack> pressed = new ArrayList<>();

    /** blocks below the rest position */
    public float head(float partial) {
        if (!running) return 0;
        float t = before + (ticks - before) * partial;
        return REACH[mode] * (ticks < CYCLE * 2 / 3 ? (float) MathHelper.clamp(Math.pow(t / CYCLE * 2, 3), 0, 1) : MathHelper.clamp((CYCLE - t) / CYCLE * 3, 0, 1));
    }

    private int step() {
        float s = Math.abs(speed());
        return s == 0 ? 0 : (int) (1 + Math.min(s / 512, 1) * 59);
    }

    private void advance() {
        before = ticks;
        ticks += step();
        // never past the lowest point in one step
        if (before < CYCLE / 2 && ticks >= CYCLE / 2) ticks = CYCLE / 2;
    }

    private void start(int m) { mode = m; running = true; ticks = before = 0; sync(); }

    private static ModernRecipes.Processing recipe(ItemStack s) { return AllRecipes.ALL.find(AllRecipes.PRESSING, s); }

    private int tracks;
    private List<ItemStack> press(ModernRecipes.Processing r, ItemStack in, int times, java.util.Random rand) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < times; i++) for (ItemStack s : r.roll(in, rand)) merge(out, s);
        com.electrifiedded.create.AllAwards.give(this, "mechanical_press");
        for (ItemStack s : out) if (net.minecraft.block.Block.getBlockFromItem(s.getItem()) == com.electrifiedded.create.trains.BlockTrack.PLAIN) tracks += s.getCount();
        if (tracks >= 1000) { tracks = 0; com.electrifiedded.create.AllAwards.give(this, "track_crafting_factory"); }
        return out;
    }

    private static void merge(List<ItemStack> l, ItemStack s) {
        for (ItemStack o : l) {
            if (s.isEmpty()) return;
            if (!ItemHandlerHelper.canItemStacksStack(o, s)) continue;
            int n = Math.min(o.getMaxStackSize() - o.getCount(), s.getCount());
            o.grow(n);
            s.shrink(n);
        }
        if (!s.isEmpty()) l.add(s);
    }

    // ---- basin ----

    @Override protected RecipeIndex recipes() { return AllRecipes.PRESS; }
    @Override protected boolean busy() { return running; }
    @Override protected void begin() { start(BASIN); }
    @Override protected void stopWork() { if (mode == BASIN) { running = false; ticks = before = 0; } }

    // ---- stroke ----

    @Override
    protected void work() {
        if (!running) {
            if (speed() == 0 || --scan > 0) return;
            scan = SCAN;
            if (basin() != null || world.getTileEntity(pos.down(2)) instanceof IItemCarrier) return;
            for (EntityItem e : below(.125)) if (recipe(e.getItem()) != null) { start(WORLD); return; }
            return;
        }
        if (speed() == 0) return;
        if (ticks == CYCLE / 2) {
            if (mode == WORLD) pressBelow();
            if (mode == BASIN) pressBasin();
            world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, .125f, .75f + Math.abs(speed()) / 1024);
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.BLOCKS, .25f, 1);
            sync();
        }
        if (ticks > CYCLE) {
            running = false;
            ticks = before = scan = 0;
            if (mode == BASIN && stillFits()) begin();
            else checkBasin();
            sync();
            return;
        }
        advance();
        markDirty();
    }

    private void pressBasin() {
        TileBasin b = basin();
        if (b != null) for (int i = 0; i < b.input.getSlots(); i++) if (!b.input.getStackInSlot(i).isEmpty()) pressed.add(ItemHandlerHelper.copyStackWithSize(b.input.getStackInSlot(i), 1));
        applyRecipe();
    }

    private List<EntityItem> below(double inset) {
        return world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos.down()).grow(-inset), e -> !e.isDead && e.onGround);
    }

    private void pressBelow() {
        for (EntityItem e : below(0)) {
            ItemStack in = e.getItem();
            ModernRecipes.Processing r = recipe(in);
            if (r == null) continue;
            pressed.add(ItemHandlerHelper.copyStackWithSize(in, 1));
            int n = CreateConfig.bulkPressing ? in.getCount() : 1;
            ItemStack left = in.copy();
            left.shrink(n);
            if (left.isEmpty()) e.setDead(); else e.setItem(left);
            for (ItemStack s : press(r, in, n, world.rand)) {
                EntityItem o = new EntityItem(world, e.posX, e.posY, e.posZ, s);
                o.motionX = (world.rand.nextDouble() - .5) * .05; o.motionY = 0; o.motionZ = (world.rand.nextDouble() - .5) * .05;
                o.setDefaultPickupDelay();
                world.spawnEntity(o);
            }
            if (!CreateConfig.bulkPressing) break;
        }
    }

    // ---- depot ----

    @Override
    public Result received(Carried item, IItemCarrier c) {
        if (speed() == 0) return Result.PASS;
        if (running) return Result.HOLD;
        if (recipe(item.stack) == null) return Result.PASS;
        start(CARRIED);
        return Result.HOLD;
    }

    @Override
    public Result held(Carried item, IItemCarrier c) {
        if (speed() == 0 || !running) return Result.PASS;
        if (ticks != CYCLE / 2 || mode != CARRIED) return Result.HOLD;
        ModernRecipes.Processing r = recipe(item.stack);
        if (r == null) return Result.HOLD;
        pressed.add(ItemHandlerHelper.copyStackWithSize(item.stack, 1));
        int n = CreateConfig.bulkPressing ? item.stack.getCount() : 1;
        List<Carried> out = new ArrayList<>();
        for (ItemStack s : press(r, item.stack, n, world.rand)) {
            Carried o = item.with(s);
            o.locked = true;
            o.angle = LyingItemRules.isUpright(s) ? 180 : world.rand.nextInt(360);
            out.add(o);
        }
        Carried left = null;
        if (n < item.stack.getCount()) { left = item.copy(); left.stack.shrink(n); }
        c.replace(item, out, left);
        sync();
        return Result.HOLD;
    }

    // ---- client ----

    @Override
    protected void clientTick() {
        super.clientTick();
        if (!running) return;
        if (ticks > CYCLE) { before = ticks; return; }
        advance();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Running", running);
        t.setInteger("Ticks", ticks);
        t.setInteger("Mode", mode);
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        running = t.getBoolean("Running");
        ticks = before = t.getInteger("Ticks");
        mode = MathHelper.clamp(t.getInteger("Mode"), WORLD, BASIN);
        super.readFromNBT(t);
        if (world == null || !world.isRemote) return;
        for (NBTBase b : t.getTagList("ParticleItems", 10)) crumbs(new ItemStack((NBTTagCompound) b));
    }

    private void crumbs(ItemStack s) {
        if (s.isEmpty()) return;
        double y = mode == WORLD ? -1 : mode == CARRIED ? -1.25 : -1.5, spread = mode == BASIN ? .35 : .25, up = mode == BASIN ? .25 : .125;
        for (int i = 0; i < 15; i++)
            world.spawnParticle(EnumParticleTypes.ITEM_CRACK, pos.getX() + .5, pos.getY() + y + .1, pos.getZ() + .5,
                    (world.rand.nextDouble() - .5) * spread, up, (world.rand.nextDouble() - .5) * spread, Item.getIdFromItem(s.getItem()), s.getMetadata());
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound t = super.getUpdateTag();
        if (pressed.isEmpty()) return t;
        NBTTagList l = new NBTTagList();
        for (ItemStack s : pressed) l.appendTag(s.writeToNBT(new NBTTagCompound()));
        t.setTag("ParticleItems", l);
        pressed.clear();
        return t;
    }
}
