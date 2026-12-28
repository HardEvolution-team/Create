/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.air.AirProcess;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.recipe.ModernRecipes;
import com.electrifiedded.archaiclib.modern.world.BlockCutter;
import com.electrifiedded.create.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.EnumDifficulty;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;

import javax.annotation.*;
import java.util.*;

public class TileCrusher extends TileModern implements ISideInput {
    public static final DamageSource CRUSH = new DamageSource("create.crush").setDamageBypassesArmor().setDifficultyScaled();
    private static final String BYPASS = "BypassCrushingWheel";

    final WorkPiece piece = new WorkPiece(64, this::sync, this::begin);
    /** of the wheels / 50 */
    private float speed;
    @Nullable private Entity held;

    void speed(float s) { if (s != speed) { speed = s; sync(); } }
    boolean holds(Entity e) { return held == e; }
    static boolean came(Entity e, BlockPos pos) { return e.getEntityData().hasKey(BYPASS) && e.getEntityData().getLong(BYPASS) == pos.toLong(); }

    private IBlockState state() { return world.getBlockState(pos); }
    private EnumFacing facing() { IBlockState s = state(); return s.getBlock() instanceof BlockCrusher ? s.getValue(ModernProps.FACING6) : EnumFacing.DOWN; }

    void seize(Entity e) {
        if (held != null || !piece.isEmpty() || speed == 0 || e.isDead) return;
        if (e instanceof EntityPlayer && (((EntityPlayer) e).isCreative() || ((EntityPlayer) e).isSpectator() || world.getDifficulty() == EnumDifficulty.PEACEFUL)) return;
        held = e;
    }

    @Nullable
    private static ModernRecipes.Processing recipe(ItemStack s) {
        ModernRecipes.Processing r = AllRecipes.ALL.find(AllRecipes.CRUSHING, s);
        return r != null ? r : AllRecipes.ALL.find(AllRecipes.MILLING, s);
    }

    private void begin() { ModernRecipes.Processing r = recipe(piece.in); piece.time(r == null || r.time <= 0 ? 100 : r.time); }

    private void crush() {
        ItemStack in = piece.in;
        ModernRecipes.Processing r = recipe(in);
        List<ItemStack> out = new ArrayList<>();
        // what has no recipe is gone
        if (r != null) for (int i = 0; i < in.getCount(); i++) {
            for (ItemStack s : r.roll(world.rand)) AirProcess.merge(out, s);
            ItemStack rest = ForgeHooks.getContainerItem(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(in, 1));
            if (!rest.isEmpty()) AirProcess.merge(out, rest);
        }
        piece.finish(out);
    }

    /** client: while there is something between the wheels */
    public static java.util.function.Consumer<TileCrusher> humming = t -> {};
    @Override protected void clientTick() { tick(); if (speed != 0 && (held != null || !piece.isEmpty())) humming.accept(this); }
    @Override protected void serverTick() { tick(); }

    private void tick() {
        if (speed == 0) { held = null; return; }
        if (held != null) { drag(held); return; }
        if (piece.isEmpty()) return;
        float v = speed * 4;
        piece.left -= MathHelper.clamp(v / (piece.done ? 1 : MathHelper.log2(piece.in.getCount())), .25f, 20);
        if (world.isRemote) { if (!piece.done) crumbs(piece.in); return; }
        if (world.getTotalWorldTime() % 6 == 0) world.playSound(null, pos, piece.done ? SoundEvents.BLOCK_GRAVEL_PLACE : SoundEvents.BLOCK_STONE_HIT, SoundCategory.BLOCKS, .35f, .8f);
        if (!piece.done) {
            if (piece.left >= 20) return;
            crush();
            piece.left = 20;
            if (piece.isEmpty()) piece.clear();
            sync();
            return;
        }
        if (piece.left > 0) return;
        piece.left = 0;
        give();
    }

    private void give() {
        EnumFacing f = facing();
        if (f != EnumFacing.UP) {
            BlockPos to = f == EnumFacing.DOWN ? pos.down() : pos.down().offset(f);
            TileEntity t = world.isBlockLoaded(to) ? world.getTileEntity(to) : null;
            if (t instanceof ISideInput) {
                if (!((ISideInput) t).takesMoving(f)) return;
                boolean any = false;
                for (ListIterator<ItemStack> i = piece.out.listIterator(); i.hasNext(); ) {
                    ItemStack s = i.next();
                    Carried c = Carried.loose(s);
                    c.position = c.prevPosition = 0;
                    ItemStack rest = ((ISideInput) t).slideIn(c, f, false);
                    if (rest.getCount() == s.getCount()) continue;
                    any = true;
                    if (rest.isEmpty()) i.remove(); else i.set(rest);
                }
                if (any) { if (piece.isEmpty()) piece.clear(); sync(); }
                return;
            }
        }
        double push = f.getAxis().isHorizontal() ? .25 : f == EnumFacing.UP ? .5 : 0;
        for (ItemStack s : piece.out) {
            EntityItem e = BlockCutter.drop(world, pos.getX() + .5 + f.getXOffset() * .55, pos.getY() + (f == EnumFacing.DOWN ? -.05 : .5 + f.getYOffset() * .55), pos.getZ() + .5 + f.getZOffset() * .55, s,
                    f.getXOffset() * push, f.getYOffset() * push, f.getZOffset() * push);
            e.getEntityData().setLong(BYPASS, pos.toLong());
        }
        piece.clear();
        sync();
    }

    private void drag(Entity e) {
        AxisAlignedBB near = new AxisAlignedBB(pos).grow(.5);
        if (e.isDead || e.world != world || !e.getEntityBoundingBox().intersects(near)) { held = null; return; }
        EnumFacing f = facing();
        int o = f.getAxisDirection().getOffset();
        double cx = pos.getX() + .5, cy = pos.getY() + .5, cz = pos.getZ() + .5, in = Math.max(-speed, -.5) * -o;
        // mobs are held up
        if (!(e instanceof EntityItem)) in *= .05;
        boolean crouch = e.isSneaking();
        e.motionX = f.getAxis() == Axis.X ? in : crouch ? 0 : (cx - e.posX) / 2;
        e.motionZ = f.getAxis() == Axis.Z ? in : crouch ? 0 : (cz - e.posZ) / 2;
        e.motionY = f.getAxis() == Axis.Y ? in : 0;
        e.fallDistance = 0;
        if (world.isRemote) { if (e instanceof EntityItem) crumbs(((EntityItem) e).getItem()); return; }
        if (!(e instanceof EntityItem)) {
            if (world.getTotalWorldTime() % 5 != 0) return;
            float n = CreateConfig.crushingDamage;
            // it dies outside, so that its drops are not crushed
            if (e instanceof EntityLivingBase && ((EntityLivingBase) e).getHealth() <= n && e.hurtResistantTime <= 10) {
                e.getEntityData().setLong(BYPASS, pos.toLong());
                e.setPosition(cx + f.getXOffset() * 1.05, pos.getY() + (f.getAxis() == Axis.Y ? f == EnumFacing.DOWN ? -.05 - e.height : 1.05 : 0), cz + f.getZOffset() * 1.05);
            }
            e.attackEntityFrom(CRUSH, n);
            if (e.isDead || e instanceof EntityLivingBase && ((EntityLivingBase) e).getHealth() <= 0) held = null;
            return;
        }
        ((EntityItem) e).setPickupDelay(20);
        double at = f.getAxis() == Axis.X ? e.posX - cx : f.getAxis() == Axis.Y ? e.posY - cy : e.posZ - cz;
        if (at * -o >= .25 * o) return;
        held = null;
        ItemStack s = ((EntityItem) e).getItem();
        e.setDead();
        piece.put(s.copy());
    }

    private void crumbs(ItemStack s) {
        if (s.isEmpty()) return;
        Random r = world.rand;
        world.spawnParticle(EnumParticleTypes.ITEM_CRACK, pos.getX() + r.nextFloat(), pos.getY() + r.nextFloat(), pos.getZ() + r.nextFloat(), (r.nextFloat() - .5) * .1, 0, (r.nextFloat() - .5) * .1, Item.getIdFromItem(s.getItem()), s.getMetadata());
    }

    /** belts and funnels put things in against no resistance only */
    @Override public boolean takesMoving(EnumFacing moving) { EnumFacing f = facing(); return speed != 0 && (f == EnumFacing.DOWN || f == moving); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setTag("Inventory", piece.write());
        t.setFloat("Speed", speed);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        piece.read(t.getCompoundTag("Inventory"));
        speed = t.getFloat("Speed");
    }

    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(piece) : super.getCapability(c, f);
    }
}
