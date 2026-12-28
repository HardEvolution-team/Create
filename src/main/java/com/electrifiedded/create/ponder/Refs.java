/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.client.FluidParticle;
import com.electrifiedded.archaiclib.modern.ponder.*;
import net.minecraft.block.Block;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fluids.*;

import java.util.*;

/** Small things that the scenes need. */
public final class Refs {
    private Refs() {}
    /** marks a stack of this version in the data of a newer one */
    static final String OURS = "archaic";

    public static ItemStack stack(Ref r) { return r.stack(); }
    public static ItemStack stack(Ref r, int n) { return r.stack(n); }
    public static ItemStack stack(ItemStack s, int n) { ItemStack c = s.copy(); c.setCount(n); return c; }
    public static ItemStack stack(ItemStack s) { return s.copy(); }
    public static NBTTagCompound save(ItemStack s) { NBTTagCompound t = s.writeToNBT(new NBTTagCompound()); t.setBoolean(OURS, true); return t; }
    /** an item lying on a depot */
    public static NBTTagCompound lying(ItemStack s) { NBTTagCompound t = new NBTTagCompound(); t.setTag("Item", save(s)); t.setFloat("Pos", .5f); t.setFloat("PrevPos", .5f); return t; }
    public static NBTTagList list(ItemStack... l) { NBTTagList t = new NBTTagList(); for (ItemStack s : l) t.appendTag(save(s)); return t; }

    public static FluidStack fluid(Liquid l, int n) { return l.stack(n); }
    public static FluidStack amount(FluidStack f, int n) { return new FluidStack(f, n); }
    public static String name(ItemStack s) { return s.getDisplayName(); }
    @SuppressWarnings("deprecation") public static String tr(String k) { return I18n.translateToLocal("create." + k).trim(); }
    public static Vec3d near(Random r, float d) { return new Vec3d((r.nextFloat() - .5) * 2 * d, (r.nextFloat() - .5) * 2 * d, (r.nextFloat() - .5) * 2 * d); }

    public static ItemStack box(ItemStack... in) { net.minecraftforge.items.ItemStackHandler h = new net.minecraftforge.items.ItemStackHandler(9); for (int i = 0; i < in.length; i++) h.setStackInSlot(i, in[i].copy()); return com.electrifiedded.create.packages.Box.of(h); }
    public static void push(Entity e, double x, double y, double z) { e.motionX = x; e.motionY = y; e.motionZ = z; }
    public static void push(Entity e, Vec3d v) { push(e, v.x, v.y, v.z); }
    public static Entity stand(Entity e, Vec3d at, float yaw) {
        e.setPosition(at.x, at.y, at.z);
        e.prevPosX = e.lastTickPosX = at.x; e.prevPosY = e.lastTickPosY = at.y; e.prevPosZ = e.lastTickPosZ = at.z;
        e.rotationYaw = e.prevRotationYaw = yaw;
        if (e instanceof EntityLivingBase) { EntityLivingBase l = (EntityLivingBase) e; l.rotationYawHead = l.prevRotationYawHead = l.renderYawOffset = l.prevRenderYawOffset = yaw; }
        if (e instanceof EntityLiving) ((EntityLiving) e).setNoAI(true);
        return e;
    }
    public static Entity stand(EntitySheep e, EnumDyeColor c, Vec3d at, float yaw) { e.setFleeceColor(c); return stand(e, at, yaw); }
    /** bits of what is being polished */
    public static void sand(PonderWorld w, Vec3d at, ItemStack of) { for (int i = 0; i < 20; i++) { Vec3d m = near(w.client.rand, 1 / 8f); Bits.item(of).at(w, at.x, at.y, at.z, m.x, m.y, m.z); } }

    /** a line of a board or a tube */
    public static final class Text {
        private final String s;
        private Text(String s) { this.s = s; }
        public static Text literal(String s) { return new Text(s); }
        public Text append(String t) { return new Text(s + t); }
        public String getString() { return s; }
        @Override public String toString() { return s; }
    }

    public static final class Liquid {
        private final String name;
        Liquid(String n) { name = n; }
        public FluidStack stack(int n) { Fluid f = FluidRegistry.getFluid(name); return new FluidStack(f == null ? FluidRegistry.WATER : f, n); }
        public ItemStack bucket() { return FluidUtil.getFilledBucket(stack(1000)); }
    }
    public static final class Fluids { public static final Liquid WATER = new Liquid("water"), LAVA = new Liquid("lava"), FLOWING_LAVA = LAVA, MILK = new Liquid("milk"); }
    public static final class AllFluids { public static final Liquid CHOCOLATE = new Liquid("chocolate"), HONEY = new Liquid("honey"); }

    /** What flies about: bits of a block, an item or a liquid. */
    public static final class Bits {
        private final EnumParticleTypes type; private final int[] data; private final FluidStack fluid;
        private Bits(EnumParticleTypes t, FluidStack f, int... d) { type = t; fluid = f; data = d; }
        public static Bits block(PonderBlock b) { return new Bits(EnumParticleTypes.BLOCK_CRACK, null, Block.getStateId(b.state())); }
        public static Bits item(ItemStack s) { return new Bits(EnumParticleTypes.ITEM_CRACK, null, Item.getIdFromItem(s.getItem()), s.getMetadata()); }
        public static Bits fluid(FluidStack f) { return new Bits(null, f); }
        public void at(com.electrifiedded.archaiclib.modern.ponder.PonderWorld w, double x, double y, double z, double mx, double my, double mz) {
            if (fluid == null) w.client.spawnParticle(type, x, y, z, mx, my, mz, data); else FluidParticle.spawn(w.client, fluid, x, y, z, mx, my, mz);
        }
    }

    public static final class Iterate {
        public static final net.minecraft.util.EnumFacing[] directions = net.minecraft.util.EnumFacing.VALUES, horizontalDirections = net.minecraft.util.EnumFacing.HORIZONTALS;
        public static final boolean[] trueAndFalse = {true, false};
    }
    public static final class Couple<T> {
        private final T a, b;
        private Couple(T a, T b) { this.a = a; this.b = b; }
        public static <T> Couple<T> create(T a, T b) { return new Couple<>(a, b); }
        public T getFirst() { return a; }
        public T getSecond() { return b; }
    }
}
