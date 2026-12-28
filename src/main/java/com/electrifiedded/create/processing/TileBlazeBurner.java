/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.block.TileModern;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.*;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

public class TileBlazeBurner extends TileModern {
    private static final int FULL = 10000, REFILL_BELOW = 500, CAKE = 3200;
    private static final int NO_FUEL = 0, NORMAL = 1, SPECIAL = 2;
    private int fuel, burnTime;
    private boolean endless;
    public boolean goggles;
    /** a scene lets it drive a train */
    public boolean hat;
    private EnumFacing facing = EnumFacing.NORTH;
    /** client: degrees, and 0..1 = at work under a basin */
    public float yaw, yawBefore, lift, liftBefore;
    private boolean yawSet;

    public BlazeHeat heat() {
        IBlockState s = world.getBlockState(pos);
        return s.getBlock() instanceof BlockBlazeBurner ? s.getValue(BlockBlazeBurner.BLAZE) : BlazeHeat.NONE;
    }

    EnumFacing facing() { return facing; }
    void look(EnumFacing f) { facing = f; sync(); }

    static int burnTime(ItemStack s) { return s.getItem() == AllContent.BLAZE_CAKE ? CAKE : TileEntityFurnace.getItemBurnTime(s); }
    public static boolean isFuel(ItemStack s) { return burnTime(s) > 0; }

    private void setHeat(BlazeHeat h) {
        if (heat() == h) return;
        world.setBlockState(pos, world.getBlockState(pos).withProperty(BlockBlazeBurner.BLAZE, h), 3);
        TileBasin b = BlockBasin.at(world, pos.up());
        if (b != null) b.changed();
        sync();
    }

    private void updateHeat() {
        setHeat(fuel == SPECIAL ? BlazeHeat.SEETHING : fuel == NO_FUEL ? BlazeHeat.SMOULDERING : burnTime < FULL / 80 ? BlazeHeat.FADING : BlazeHeat.KINDLED);
    }

    /** @param overfill also while there is enough left, as a player does
     *  @return whether one item is used up */
    /** the same question as {@link #feed} without overfilling */
    public boolean takesFuel(ItemStack s) {
        int kind = s.getItem() == AllContent.BLAZE_CAKE ? SPECIAL : NORMAL;
        return !endless && burnTime(s) > 0 && (kind > fuel || kind == fuel && burnTime <= REFILL_BELOW);
    }
    public boolean feed(ItemStack s, boolean overfill) {
        if (endless) return false;
        int kind = s.getItem() == AllContent.BLAZE_CAKE ? SPECIAL : NORMAL, time = burnTime(s);
        if (time <= 0 || kind < fuel) return false;
        if (kind == fuel) {
            if (burnTime <= REFILL_BELOW) time += burnTime;
            else if (!overfill || kind != NORMAL) return false;
            else time = burnTime < FULL ? Math.min(burnTime + time, FULL) : burnTime;
        }
        BlazeHeat before = heat();
        fuel = kind;
        burnTime = time;
        shoot();
        updateHeat();
        if (before != heat()) world.playSound(null, pos, SoundEvents.ENTITY_BLAZE_AMBIENT, SoundCategory.BLOCKS, .125f + world.rand.nextFloat() * .125f, 1.15f - world.rand.nextFloat() * .25f);
        sync();
        return true;
    }

    /** creative cake: endless, and one step hotter each time */
    void feedForever() {
        BlazeHeat next = heat().next();
        if (next == BlazeHeat.FADING) next = next.next();
        if (world.isRemote) { burst(next == BlazeHeat.SEETHING); return; }
        endless = true;
        fuel = burnTime = 0;
        shoot();
        setHeat(next);
        sync();
    }

    private void shoot() { world.playSound(null, pos, SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.BLOCKS, .125f + world.rand.nextFloat() * .125f, .75f - world.rand.nextFloat() * .25f); }

    @Override
    protected void serverTick() {
        if (endless || fuel == NO_FUEL) return;
        if (burnTime > 0) { burnTime--; markDirty(); }
        if (burnTime <= 0) {
            // the cake burns out over an ordinary fire
            if (fuel == SPECIAL) { fuel = NORMAL; burnTime = FULL / 2; }
            else fuel = NO_FUEL;
        }
        updateHeat();
    }

    // ---- client ----

    private static float yawOf(EnumFacing f) { return f == EnumFacing.EAST ? 270 : f == EnumFacing.WEST ? 90 : f == EnumFacing.NORTH ? 0 : 180; }

    @Override
    protected void clientTick() {
        BlazeHeat h = heat();
        boolean active = h.atLeast(BlazeHeat.FADING) && BlockBasin.at(world, pos.up()) != null;
        yawBefore = yaw;
        liftBefore = lift;
        if (!yawSet) { yawSet = true; yaw = yawBefore = yawOf(facing); }
        float d = MathHelper.wrapDegrees((active ? yawOf(facing) : towardsPlayer()) - yaw);
        yaw += active ? d * .125f : MathHelper.clamp(d * .25f, -5, 5);
        lift += ((active ? 1 : 0) - lift) * .25f;
        particles(h);
    }

    @SideOnly(Side.CLIENT)
    private float towardsPlayer() {
        EntityPlayer p = Minecraft.getMinecraft().player;
        return p == null || p.isInvisible() ? 0 : (float) Math.toDegrees(-MathHelper.atan2(p.posZ - pos.getZ() - .5, p.posX - pos.getX() - .5)) - 90;
    }

    private void flame(boolean blue, double x, double y, double z, double mx, double my, double mz) {
        // 1.12 has no soul fire: a blue spark
        if (blue) world.spawnParticle(EnumParticleTypes.REDSTONE, x, y, z, .15, .75, .95);
        else world.spawnParticle(EnumParticleTypes.FLAME, x, y, z, mx, my, mz);
    }

    private void particles(BlazeHeat h) {
        Random r = world.rand;
        if (h == BlazeHeat.NONE || r.nextInt(4) != 0) return;
        double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
        boolean free = world.getBlockState(pos.up()).getCollisionBoundingBox(world, pos.up()) == null;
        if (free || r.nextInt(8) == 0) world.spawnParticle(EnumParticleTypes.SMOKE_LARGE, x + (r.nextDouble() - .5) * .25, y, z + (r.nextDouble() - .5) * .25, 0, 0, 0);
        if (!h.atLeast(BlazeHeat.FADING)) return;
        double a = r.nextDouble() * Math.PI * 2, far = (free ? .25 : .5) + r.nextDouble() * .125;
        flame(h == BlazeHeat.SEETHING, x + Math.sin(a) * far, y + .5 + (r.nextDouble() - .5) * .1, z + Math.cos(a) * far, 0, free ? .0625 : r.nextDouble() * .0125, 0);
    }

    void burst(boolean blue) {
        Random r = world.rand;
        for (int i = 0; i < 20; i++) {
            double a = r.nextDouble() * Math.PI * 2, x = Math.sin(a), y = (r.nextDouble() - .5) * .5, z = Math.cos(a), far = .5 + r.nextDouble() * .125;
            flame(blue, pos.getX() + .5 + x * far, pos.getY() + .625 + y * far, pos.getZ() + .5 + z * far, x / 32, y / 32, z / 32);
        }
    }

    @Override public void rotate(Rotation r) { facing = r.rotate(facing); }
    @Override public void mirror(Mirror m) { facing = m.mirror(facing); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("fuelLevel", fuel);
        t.setInteger("burnTimeRemaining", burnTime);
        t.setBoolean("isCreative", endless);
        t.setBoolean("Goggles", goggles);
        t.setInteger("Facing", facing.getHorizontalIndex());
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        fuel = MathHelper.clamp(t.getInteger("fuelLevel"), NO_FUEL, SPECIAL);
        burnTime = t.getInteger("burnTimeRemaining");
        endless = t.getBoolean("isCreative");
        goggles = t.getBoolean("Goggles");
        facing = EnumFacing.byHorizontalIndex(t.getInteger("Facing"));
    }
}
