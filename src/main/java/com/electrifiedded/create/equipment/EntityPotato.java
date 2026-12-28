/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.equipment;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.*;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Enchantments;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;

/** What comes out of the potato cannon. */
public class EntityPotato extends EntityThrowable {
    private static final DataParameter<ItemStack> ITEM = EntityDataManager.createKey(EntityPotato.class, DataSerializers.ITEM_STACK);
    private float more = 1, push, recover;
    @Nullable private Entity stuck;
    private Vec3d where = Vec3d.ZERO;
    private double fall;

    public EntityPotato(World w) { super(w); setSize(.25f, .25f); }
    EntityPotato(World w, EntityLivingBase by, ItemStack food, ItemStack gun, boolean first) {
        super(w, by);
        setSize(.25f, .25f);
        dataManager.set(ITEM, net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(food, 1));
        more = 1 + .2f * EnchantmentHelper.getEnchantmentLevel(Enchantments.POWER, gun);
        push = .5f * EnchantmentHelper.getEnchantmentLevel(Enchantments.PUNCH, gun);
        int r = EnchantmentHelper.getEnchantmentLevel(AllEquipment.RECOVERY, gun);
        if (first && r > 0) recover = .125f + r * .125f;
        if (EnchantmentHelper.getEnchantmentLevel(Enchantments.FLAME, gun) > 0) setFire(100);
    }
    @Override protected void entityInit() { super.entityInit(); dataManager.register(ITEM, ItemStack.EMPTY); }
    public ItemStack item() { return dataManager.get(ITEM); }
    private PotatoAmmo type() { PotatoAmmo a = PotatoAmmo.of(item()); return a == null ? PotatoAmmo.of(new ItemStack(net.minecraft.init.Items.POTATO)) : a; }
    public boolean straight() { return type().straight; }
    @Override protected float getGravityVelocity() { return .05f; }

    @Override
    public void onUpdate() {
        if (stuck == null) { super.onUpdate(); if (!world.isRemote && ticksExisted > 1200) setDead(); return; }
        onEntityUpdate();
        fall += .007;
        where = where.add(0, -fall, 0);
        setPosition(stuck.posX + where.x, stuck.posY + where.y, stuck.posZ + where.z);
        if (stuck.isDead || where.y < -.1) { pop(); setDead(); }
    }

    @Override
    protected void onImpact(RayTraceResult h) {
        if (world.isRemote || isDead || stuck != null) return;
        PotatoAmmo a = type();
        if (h.typeOfHit == RayTraceResult.Type.BLOCK) {
            IBlockAccess w = world;
            if (w.getBlockState(h.getBlockPos()).getCollisionBoundingBox(w, h.getBlockPos()) == null) return;
            pop();
            if (a.ground == null || !a.ground.land(world, h.getBlockPos(), h.sideHit)) leave();
            setDead();
            return;
        }
        Entity e = h.entityHit;
        if (e == null || !e.isEntityAlive() || e instanceof EntityPotato && ticksExisted < 10 && e.ticksExisted < 10) return;
        if (e instanceof EntityPotato && ((EntityPotato) e).type() != a) for (EntityLivingBase k : new EntityLivingBase[]{getThrower(), ((EntityPotato) e).getThrower()}) if (k instanceof net.minecraft.entity.player.EntityPlayer) com.electrifiedded.create.AllAwards.give((net.minecraft.entity.player.EntityPlayer) k, "potato_cannon_collide");
        pop();
        if (e instanceof EntityWither && ((EntityWither) e).isArmored()) { setDead(); return; }
        boolean ender = e instanceof EntityEnderman;
        if (a.fire > 0) e.setFire(a.fire);
        if (isBurning() && !ender) e.setFire(5);
        EntityLivingBase by = getThrower();
        if (!e.attackEntityFrom(new EntityDamageSourceIndirect("create.potato_cannon", this, by).setProjectile(), a.damage * more) || ender) { setDead(); return; }
        leave();
        if (!(e instanceof EntityLivingBase)) { setDead(); return; }
        EntityLivingBase t = (EntityLivingBase) e;
        a.effect.accept(t);
        if (a.reload < 10) t.hurtResistantTime = a.reload + 10;
        float k = a.knock + push;
        if (k > 0 && motionX * motionX + motionZ * motionZ > 0) { t.knockBack(by == null ? this : by, k * .6f, -motionX, -motionZ); t.velocityChanged = true; }
        if (by != null) { EnchantmentHelper.applyThornEnchantments(t, by); EnchantmentHelper.applyArthropodEnchantments(by, t); }
        if (by instanceof net.minecraft.entity.player.EntityPlayer && !t.isEntityAlive()) com.electrifiedded.create.AllAwards.give((net.minecraft.entity.player.EntityPlayer) by, "potato_cannon");
        if (!a.sticky || !t.isEntityAlive()) { setDead(); return; }
        where = new Vec3d(posX - t.posX, posY - t.posY, posZ - t.posZ);
        motionX = motionY = motionZ = 0;
        stuck = t;
    }
    private void leave() { if (rand.nextDouble() < recover) entityDropItem(item().copy(), 0); }
    private void pop() {
        world.playSound(null, posX, posY, posZ, AllEquipment.POTATO_HIT, SoundCategory.PLAYERS, 1, 1);
        if (!item().isEmpty()) ((WorldServer) world).spawnParticle(EnumParticleTypes.ITEM_CRACK, posX, posY, posZ, 7, .05, .05, .05, .1, Item.getIdFromItem(item().getItem()), item().getMetadata());
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound t) {
        super.writeEntityToNBT(t);
        t.setTag("Item", item().writeToNBT(new NBTTagCompound()));
        t.setFloat("AdditionalDamage", more); t.setFloat("AdditionalKnockback", push); t.setFloat("Recovery", recover);
    }
    @Override
    public void readEntityFromNBT(NBTTagCompound t) {
        super.readEntityFromNBT(t);
        dataManager.set(ITEM, new ItemStack(t.getCompoundTag("Item")));
        if (t.hasKey("AdditionalDamage")) more = t.getFloat("AdditionalDamage");
        push = t.getFloat("AdditionalKnockback"); recover = t.getFloat("Recovery");
    }
}
