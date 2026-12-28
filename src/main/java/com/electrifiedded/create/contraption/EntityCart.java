/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import com.electrifiedded.archaiclib.modern.cart.CartLinks;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.items.wrapper.InvWrapper;

import javax.annotation.Nullable;

/** Blocks on a minecart. Turns with the cart's way. */
public class EntityCart extends EntityContraption {
    private float yaw, first, yawBefore, pitch, pitchBefore;
    private boolean stood, landing, known, knownToo;
    /** lies on two carts: how it is turned follows from where they are */
    private boolean two;
    /** the other cart; 0 = none that is known */
    private static final DataParameter<Integer> OTHER = EntityDataManager.createKey(EntityCart.class, DataSerializers.VARINT);
    private Vec3d speed = Vec3d.ZERO;

    public EntityCart(World w) { super(w); }
    EntityCart(World w, Contraption c, EnumFacing f) { this(w); take(c); yaw = yawBefore = first = f.getHorizontalAngle(); }

    /** on two carts that are linked already */
    EntityCart(World w, Contraption c, EntityMinecart a, EntityMinecart b) { this(w); take(c); two = true; yaw = yawBefore = first = way(a, b); dataManager.set(OTHER, b.getEntityId()); }
    @Override protected void entityInit() { super.entityInit(); dataManager.register(OTHER, 0); }
    private static float way(Entity a, Entity b) { return (float) Math.toDegrees(Math.atan2(a.posX - b.posX, b.posZ - a.posZ)); }
    boolean onTwo() { return two; }

    void mount(EntityMinecart c) { put(place(c)); startRiding(c, true); world.spawnEntity(this); seatFirstRiders(); }
    private static Vec3d place(Entity c) { return new Vec3d(c.posX - .5, c.posY, c.posZ - .5); }
    private Rot turn(float y) { return Rot.of(EnumFacing.Axis.Y, first - y); }
    /** the end over the other cart goes up */
    private Rot tilted(float y, float up) {
        if (up == 0) return turn(y);
        EnumFacing f = EnumFacing.fromAngle(first);
        return turn(y).after(f.getAxis() == EnumFacing.Axis.X ? Rot.of(EnumFacing.Axis.Z, up * f.getXOffset()) : Rot.of(EnumFacing.Axis.X, -up * f.getZOffset()));
    }
    @Override public Rot rot(float partial) { return partial >= 1 ? rot : tilted(yawBefore + MathHelper.wrapDegrees(yaw - yawBefore) * partial, pitchBefore + (pitch - pitchBefore) * partial); }

    @Override
    protected void advance() {
        Entity c = getRidingEntity();
        if (c == null) { rot = turn(yaw); if (!world.isRemote && ticksExisted > 5) disassemble(); return; }
        if (!known) { known = true; if (!world.isRemote && c instanceof IInventory) contraption.storage.add(new InvWrapper((IInventory) c)); }
        yawBefore = yaw;
        pitchBefore = pitch;
        if (two) { between(c); return; }
        Moved m = (Moved) contraption;
        double dx = c.posX - c.prevPosX, dz = c.posZ - c.prevPosZ, far = Math.sqrt(dx * dx + dz * dz);
        boolean turns = false;
        if (!contraption.stalled && m.mode != 2 && far > 1e-3) {
            // along the rail, not across it at its joints
            float to = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float d = MathHelper.wrapDegrees(to - yaw), most = (float) (Math.min(1, far * 3) * 24 / Math.max(1, contraption.bounds.maxX / 3));
            yaw += MathHelper.clamp(d, -most, most);
            turns = Math.abs(d) > most;
        }
        if (!world.isRemote) hold(c, m.mode == 1 && turns);
        at = place(c);
        rot = turn(yaw);
        if (!world.isRemote && c instanceof EntityMinecartFurnace && ticksExisted % 20 == 0) fuel((EntityMinecartFurnace) c);
    }
    private void between(Entity c) {
        if (!world.isRemote && !CartLinks.shares(c)) { disassemble(); return; }
        Entity o = world.isRemote ? world.getEntityByID(dataManager.get(OTHER)) : CartLinks.sharer(c);
        if (o instanceof EntityMinecart && !o.isDead) {
            if (!world.isRemote) dataManager.set(OTHER, o.getEntityId());
            if (!knownToo) { knownToo = true; if (!world.isRemote && o instanceof IInventory) contraption.storage.add(new InvWrapper((IInventory) o)); }
            double x = o.posX - c.posX, z = o.posZ - c.posZ, l = Math.sqrt(x * x + z * z);
            if (l > 1e-2) { yaw = way(c, o); pitch = (float) Math.toDegrees(Math.atan2(o.posY - c.posY, l)); if (Math.abs(pitch) < .5f) pitch = 0; }
            if (!world.isRemote && ticksExisted % 20 == 0 && o instanceof EntityMinecartFurnace) fuel((EntityMinecartFurnace) o);
        }
        if (!world.isRemote) hold(c, false);
        at = place(c);
        rot = tilted(yaw, pitch);
        if (!world.isRemote && c instanceof EntityMinecartFurnace && ticksExisted % 20 == 0) fuel((EntityMinecartFurnace) c);
    }
    /** nobody sits down in the second cart */
    @SubscribeEvent
    public static void mounted(net.minecraftforge.event.entity.EntityMountEvent e) { if (e.isMounting() && !e.getWorldObj().isRemote && e.getEntityBeingMounted() instanceof EntityMinecart && !(e.getEntityMounting() instanceof EntityContraption) && CartLinks.shares(e.getEntityBeingMounted())) e.setCanceled(true); }

    /** a stalled contraption holds its cart */
    private void hold(Entity c, boolean slow) {
        if (contraption.stalled) {
            if (!stood) speed = new Vec3d(c.motionX, c.motionY, c.motionZ);
            stood = true;
            c.motionX = c.motionY = c.motionZ = 0;
        } else if (stood) { stood = false; c.motionX = speed.x; c.motionY = speed.y; c.motionZ = speed.z; }
    }
    private void fuel(EntityMinecartFurnace c) {
        NBTTagCompound t = c.writeToNBT(new NBTTagCompound());
        if (t.getShort("Fuel") > 100) return;
        ItemStack coal = contraption.storage.take(s -> s.getItem() == Items.COAL, 1, false);
        if (coal.isEmpty()) return;
        double x = c.motionX, z = c.motionZ, l = Math.sqrt(x * x + z * z);
        // the only way to its fuel; keeps where it goes
        t.setShort("Fuel", (short) (t.getShort("Fuel") + 3600));
        if (l > 1e-3) { t.setDouble("PushX", x / l); t.setDouble("PushZ", z / l); }
        NBTTagCompound only = new NBTTagCompound();
        only.merge(t);
        only.removeTag("Passengers");
        c.readFromNBT(only);
    }

    void land(BlockPos p, EnumFacing f) { put(new Vec3d(p)); if (!two) yaw = yawBefore = f.getHorizontalAngle(); pitch = pitchBefore = 0; rot = turn(yaw); landing = true; disassemble(); }
    @Override public Placing placing() { return new Placing(new BlockPos(at.x + .5, at.y + .5, at.z + .5), EnumFacing.Axis.Y, first - yaw); }
    @Override public void dismountRidingEntity() { boolean rode = isRiding(); super.dismountRidingEntity(); if (rode && !world.isRemote && !isDead && !landing) { landing = true; disassemble(); } }
    @Override public void disassemble() { landing = true; Entity c = getRidingEntity(); super.disassemble(); if (two && !world.isRemote && c instanceof EntityMinecart) CartLinks.unshare((EntityMinecart) c); }

    @Override protected void writeMore(NBTTagCompound t) { t.setBoolean("Two", two); t.setFloat("Pitch", pitch); t.setFloat("Yaw", yaw); t.setFloat("First", first); t.setBoolean("Stood", stood); t.setDouble("SpeedX", speed.x); t.setDouble("SpeedZ", speed.z); }
    @Override protected void readMore(NBTTagCompound t) { two = t.getBoolean("Two"); pitch = pitchBefore = t.getFloat("Pitch"); yaw = yawBefore = t.getFloat("Yaw"); first = t.getFloat("First"); stood = t.getBoolean("Stood"); speed = new Vec3d(t.getDouble("SpeedX"), 0, t.getDouble("SpeedZ")); rot = tilted(yaw, pitch); }

    public static class Moved extends Contraption {
        int mode;
        /** the cart over the second assembler; only while it is assembled */
        @Nullable EntityMinecart second;
        /** what stands on a second assembler takes its cart along */
        @Override
        public void add(World w, BlockPos p) {
            super.add(w, p);
            BlockPos q = p.down();
            IBlockState s = w.getBlockState(q);
            if (q.equals(anchor) || s.getBlock() != AllContent.CART_ASSEMBLER || blocks.containsKey(local(q))) return;
            EntityMinecart c = q.getY() != anchor.getY() || q.getX() != anchor.getX() && q.getZ() != anchor.getZ() ? null : BlockCartAssembler.cartAt(w, q);
            if (c == null) { missing = q; return; }
            add(new MovedBlock(local(q), AllContent.MINECART_ANCHOR.getDefaultState(), null));
            if (second != null) return;
            second = c;
            c.setPosition(q.getX() + .5, q.getY() + .0625, q.getZ() + .5);
        }
        @Nullable private BlockPos missing;
        public Moved() {}
        Moved(int mode) { this.mode = mode; }
        @Override public String kindId() { return "create:mounted"; }
        boolean assemble(World w, BlockPos p, IBlockState s) throws AssemblyException {
            if (!search(w, p, null) || blocks.isEmpty()) return false;
            // the other assembler still waits for its cart
            if (missing != null) throw AssemblyException.unmovable(missing, w.getBlockState(missing));
            add(new MovedBlock(BlockPos.ORIGIN, AllContent.MINECART_ANCHOR.getDefaultState(), null));
            boundsAround(EnumFacing.Axis.Y);
            return true;
        }
        @Override protected boolean firstBlocks(World w, BlockPos p, @Nullable EnumFacing forced, Search q) { q.clear(); q.add(p.up()); return true; }
        @Override protected boolean placesItself(World w, BlockPos p, IBlockState s, RawBlocks raw) { return s.getBlock() == AllContent.MINECART_ANCHOR; }
        @Override protected boolean removesItself(World w, BlockPos p, IBlockState s, RawBlocks raw) { return s.getBlock() == AllContent.MINECART_ANCHOR; }
        @Override protected void writeMore(NBTTagCompound t) { t.setInteger("RotationMode", mode); }
        @Override protected void readMore(NBTTagCompound t) { mode = t.getInteger("RotationMode"); }
    }

    // ---- carried in the hand ----
    /** a whole cart with its blocks as an item: a wrench picks it up */
    public static class Packed extends Item {
        private final EntityMinecart.Type type;
        public Packed(EntityMinecart.Type t) { type = t; setMaxStackSize(1); }
        @Override public String getTranslationKey(ItemStack s) { return "item.create.minecart_contraption"; }
        @Override public String getTranslationKey() { return "item.create.minecart_contraption"; }
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            IBlockState s = w.getBlockState(pos);
            if (!(s.getBlock() instanceof BlockRailBase)) return EnumActionResult.FAIL;
            ItemStack h = p.getHeldItem(hand);
            if (!w.isRemote) {
                boolean up = ((BlockRailBase) s.getBlock()).getRailDirection(w, pos, s, null).isAscending();
                EntityMinecart c = EntityMinecart.create(w, pos.getX() + .5, pos.getY() + .0625 + (up ? .5 : 0), pos.getZ() + .5, type);
                if (h.hasDisplayName()) c.setCustomNameTag(h.getDisplayName());
                w.spawnEntity(c);
                Contraption k = h.hasTagCompound() ? Contraption.read(w, h.getTagCompound().getCompoundTag("Contraption")) : null;
                if (k != null) {
                    EntityCart e = new EntityCart(w, k, EnumFacing.byHorizontalIndex(h.getTagCompound().getInteger("InitialOrientation")));
                    e.yaw = e.yawBefore = p.getHorizontalFacing().getHorizontalAngle();
                    e.rot = e.turn(e.yaw);
                    e.mount(c);
                }
            }
            h.shrink(1);
            return EnumActionResult.SUCCESS;
        }
    }

    @SubscribeEvent
    public static void pickUp(PlayerInteractEvent.EntityInteract e) {
        EntityPlayer p = e.getEntityPlayer();
        Entity c = e.getTarget();
        if (e.getItemStack().getItem() != AllContent.WRENCH || !(c instanceof EntityMinecart) || c.isDead || !c.isBeingRidden() || !(c.getPassengers().get(0) instanceof EntityCart)) return;
        EntityCart k = (EntityCart) c.getPassengers().get(0);
        Item i = c instanceof EntityMinecartFurnace ? AllContent.FURNACE_MINECART_CONTRAPTION : c instanceof EntityMinecartChest ? AllContent.CHEST_MINECART_CONTRAPTION : AllContent.MINECART_CONTRAPTION;
        e.setCanceled(true);
        e.setCancellationResult(EnumActionResult.SUCCESS);
        if (e.getWorld().isRemote || k.contraption == null) return;
        for (MovedBlock b : k.contraption.blocks.values()) if (b.state.getBlock() == net.minecraft.init.Blocks.MOB_SPAWNER) { p.sendStatusMessage(new TextComponentTranslation("create.contraption.minecart_contraption_illegal_pickup"), true); return; }
        k.contraption.stop(e.getWorld());
        ItemStack s = new ItemStack(i);
        NBTTagCompound t = new NBTTagCompound();
        k.removePassengers();
        t.setTag("Contraption", k.contraption.write(false));
        t.setInteger("InitialOrientation", EnumFacing.fromAngle(k.first).getHorizontalIndex());
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer();
        net.minecraftforge.fml.common.network.ByteBufUtils.writeTag(b, t);
        boolean large = b.readableBytes() > 500_000;
        b.release();
        if (large) { p.sendStatusMessage(new TextComponentTranslation("create.contraption.minecart_contraption_too_big"), true); return; }
        s.setTagCompound(t);
        if (c.hasCustomName()) s.setStackDisplayName(c.getCustomNameTag());
        k.landing = true;
        k.setDead();
        // what is in a chest cart falls out of it
        c.setDead();
        net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, s);
        com.electrifiedded.create.AllAwards.give(p, "cart_pickup");
    }
}
