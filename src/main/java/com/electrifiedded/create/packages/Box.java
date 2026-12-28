/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.packages;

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

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.logistics.*;

/** A cardboard package: up to nine stacks, an address and the order it belongs to. */
public class Box extends ModernItem {
    public static final int SLOTS = 9;
    public static final List<Box> ALL = new ArrayList<>(), PLAIN = new ArrayList<>(), RARE = new ArrayList<>();
    private static final Random PICK = new Random();
    public static SoundEvent POP;
    /** in pixels; {@code hook} = from the bottom to the rope */
    public final int width, height, hook;
    public final boolean rare;
    public Box(int w, int h, int hook, boolean rare) {
        width = w; height = h; this.hook = hook; this.rare = rare;
        stacksTo(1);
        ALL.add(this);
        (rare ? RARE : PLAIN).add(this);
    }
    @Override public String getUnlocalizedNameInefficiently(ItemStack s) { return "item.create." + (rare ? "rare_package" : "package"); }
    @Override public String getItemStackDisplayName(ItemStack s) { return net.minecraft.util.text.translation.I18n.translateToLocal("item.create." + (rare ? "rare_package" : "package")); }

    // ---- what it carries: Items, Address, Order ----

    public static boolean is(ItemStack s) { return s.getItem() instanceof Box; }
    private static NBTTagCompound tag(ItemStack s) { if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound()); return s.getTagCompound(); }
    public static ItemStack of(ItemStackHandler items) {
        List<Box> l = PICK.nextInt(7500) == 0 ? RARE : PLAIN;
        ItemStack s = new ItemStack(l.get(PICK.nextInt(l.size())));
        NBTTagList t = new NBTTagList();
        for (int i = 0; i < items.getSlots(); i++) if (!items.getStackInSlot(i).isEmpty()) { NBTTagCompound c = items.getStackInSlot(i).writeToNBT(new NBTTagCompound()); c.setByte("Slot", (byte) i); t.appendTag(c); }
        tag(s).setTag("Items", t);
        return s;
    }
    public static ItemStack plain() { return new ItemStack(ALL.get(0)); }
    public static ItemStackHandler items(ItemStack s) {
        ItemStackHandler h = new ItemStackHandler(SLOTS);
        if (s.hasTagCompound()) for (NBTBase b : s.getTagCompound().getTagList("Items", 10)) { int i = ((NBTTagCompound) b).getByte("Slot"); if (i >= 0 && i < SLOTS) h.setStackInSlot(i, new ItemStack((NBTTagCompound) b)); }
        return h;
    }
    public static List<ItemStack> list(ItemStack s) { List<ItemStack> l = new ArrayList<>(); ItemStackHandler h = items(s); for (int i = 0; i < SLOTS; i++) if (!h.getStackInSlot(i).isEmpty()) l.add(h.getStackInSlot(i)); return l; }
    public static String address(ItemStack s) { return s.hasTagCompound() ? s.getTagCompound().getString("Address") : ""; }
    public static void address(ItemStack s, @Nullable String a) { if (a == null) { if (s.hasTagCompound()) s.getTagCompound().removeTag("Address"); } else tag(s).setString("Address", a); }
    public static boolean fits(ItemStack s, String address) { return Addresses.match(address(s), address); }

    /** part of an order: which link sent it, and which package of that link it is */
    public static void order(ItemStack s, int id, int link, boolean lastLink, int index, boolean last, @Nullable Order context) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("OrderId", id);
        t.setInteger("LinkIndex", link);
        t.setBoolean("IsFinalLink", lastLink);
        t.setInteger("Index", index);
        t.setBoolean("IsFinal", last);
        if (context != null) t.setTag("Context", context.write());
        tag(s).setTag("Order", t);
    }
    /** null without an order */
    @Nullable public static NBTTagCompound order(ItemStack s) { return s.hasTagCompound() && s.getTagCompound().hasKey("Order") ? s.getTagCompound().getCompoundTag("Order") : null; }
    public static int orderId(ItemStack s) { NBTTagCompound t = order(s); return t == null ? -1 : t.getInteger("OrderId"); }
    @Nullable public static Order context(ItemStack s) { NBTTagCompound t = order(s); return t == null || !t.hasKey("Context") ? null : Order.read(t.getCompoundTag("Context")); }

    /** What was asked for, and the recipes it is for. A pattern has nine places, empty ones too. */
    public static final class Order {
        public static final class Craft {
            public final List<ItemStack> pattern;
            public int count;
            public Craft(List<ItemStack> p, int n) { pattern = p; count = n; }
        }
        public final List<Stock.Entry> stacks;
        public final List<Craft> crafts;
        public Order(List<Stock.Entry> s, List<Craft> c) { stacks = s; crafts = c; }
        public Order(List<Stock.Entry> s) { this(s, new ArrayList<>()); }
        static Order recipe(List<ItemStack> pattern) { return new Order(new ArrayList<>(), new ArrayList<>(Collections.singletonList(new Craft(pattern, 1)))); }
        public boolean isEmpty() { return stacks.isEmpty(); }
        /** the pattern if it is for one recipe only */
        @Nullable public static List<ItemStack> pattern(@Nullable Order o) { return o == null || o.crafts.size() != 1 ? null : o.crafts.get(0).pattern; }
        public NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            t.setTag("Stacks", Stock.write(stacks));
            NBTTagList l = new NBTTagList();
            for (Craft c : crafts) {
                NBTTagCompound q = new NBTTagCompound();
                NBTTagList p = new NBTTagList();
                for (ItemStack s : c.pattern) p.appendTag(s.writeToNBT(new NBTTagCompound()));
                q.setTag("Pattern", p);
                q.setInteger("Count", c.count);
                l.appendTag(q);
            }
            t.setTag("Crafts", l);
            return t;
        }
        public static Order read(NBTTagCompound t) {
            List<Craft> l = new ArrayList<>();
            for (NBTBase b : t.getTagList("Crafts", 10)) {
                List<ItemStack> p = new ArrayList<>();
                for (NBTBase s : ((NBTTagCompound) b).getTagList("Pattern", 10)) if (p.size() < 81) p.add(new ItemStack((NBTTagCompound) s));
                l.add(new Craft(p, ((NBTTagCompound) b).getInteger("Count")));
            }
            return new Order(Stock.read(t.getTagList("Stacks", 10)), l);
        }
    }

    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        super.addInformation(s, w, l, f);
        if (!address(s).isEmpty()) l.add(TextFormatting.GOLD + "\u2192 " + address(s));
        int n = 0;
        for (ItemStack i : list(s)) { if (i.getItem() instanceof ItemMonsterPlacer) continue; if (n++ < 3) l.add(TextFormatting.GRAY + i.getDisplayName() + " x" + i.getCount()); }
        if (n > 3) l.add(TextFormatting.ITALIC + net.minecraft.util.text.translation.I18n.translateToLocalFormatted("container.shulkerBox.more", n - 3));
    }

    // ---- open, put down, throw ----

    /** eggs hatch, the rest is returned */
    static List<ItemStack> unpacked(World w, ItemStack box, double x, double y, double z) {
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack s : list(box)) {
            if (s.getItem() instanceof ItemMonsterPlacer) { net.minecraft.util.ResourceLocation id = ItemMonsterPlacer.getNamedIdFrom(s); if (id != null && ItemMonsterPlacer.spawnCreature(w, id, x, y, z) != null) s.shrink(1); }
            if (!s.isEmpty()) l.add(s);
        }
        return l;
    }
    private static void open(World w, EntityPlayer p, EnumHand h) {
        ItemStack box = p.getHeldItem(h);
        ItemStack one = ItemHandlerHelper.copyStackWithSize(box, 1);
        box.shrink(1);
        p.setHeldItem(h, box);
        Vec3d v = p.getLookVec();
        if (!w.isRemote) {
            Vec3d d = new Vec3d(v.x, 0, v.z).normalize();
            for (ItemStack s : unpacked(w, one, p.posX + d.x, p.posY, p.posZ + d.z)) ItemHandlerHelper.giveItemToPlayer(p, s);
            w.playSound(null, p.posX, p.posY, p.posZ, POP, SoundCategory.PLAYERS, 1, 1);
        } else for (int i = 0; i < 10; i++) {
            double a = (w.rand.nextFloat() - .5) * .25, b = (w.rand.nextFloat() - .5) * .25, c = (w.rand.nextFloat() - .5) * .25;
            w.spawnParticle(EnumParticleTypes.ITEM_CRACK, p.posX + v.x * .5 + a * 4, p.posY + .5 + v.y * .5 + b * 4, p.posZ + v.z * .5 + c * 4, a, b, c, Item.getIdFromItem(one.getItem()), one.getMetadata());
        }
    }
    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing side, float hx, float hy, float hz) {
        if (p.isSneaking()) { open(w, p, h); return EnumActionResult.SUCCESS; }
        Vec3d v = new Vec3d(pos).add(hx, hy, hz);
        double high = height / 16d, r = width / 32d;
        if (side == EnumFacing.DOWN) v = v.subtract(0, high + .25, 0); else if (side.getAxis().isHorizontal()) v = v.add(side.getXOffset() * r, 0, side.getZOffset() * r);
        if (!w.getEntitiesWithinAABB(EntityBox.class, new AxisAlignedBB(v.x - r, v.y, v.z - r, v.x + r, v.y + high, v.z + r)).isEmpty()) return EnumActionResult.PASS;
        ItemStack s = p.getHeldItem(h);
        if (!w.isRemote) w.spawnEntity(new EntityBox(w, v.x, v.y, v.z, ItemHandlerHelper.copyStackWithSize(s, 1)));
        s.shrink(1);
        return EnumActionResult.SUCCESS;
    }
    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        if (p.isSneaking()) open(w, p, h); else p.setActiveHand(h);
        return new ActionResult<>(EnumActionResult.SUCCESS, p.getHeldItem(h));
    }
    @Override public int getMaxItemUseDuration(ItemStack s) { return 72000; }
    @Override public EnumAction getItemUseAction(ItemStack s) { return EnumAction.BOW; }
    public static float strength(int ticks) { float f = ticks / 20f; return Math.min(1, (f * f + f * 2) / 3); }
    @Override
    public void onPlayerStoppedUsing(ItemStack s, World w, EntityLivingBase e, int left) {
        float f = strength(getMaxItemUseDuration(s) - left);
        if (!(e instanceof EntityPlayer) || f < .1f || w.isRemote) return;
        w.playSound(null, e.posX, e.posY, e.posZ, SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.NEUTRAL, .5f, .5f);
        ItemStack one = ItemHandlerHelper.copyStackWithSize(s, 1);
        if (!((EntityPlayer) e).capabilities.isCreativeMode) s.shrink(1);
        Vec3d m = e.getLookVec().scale(f * 2);
        EntityBox b = new EntityBox(w, e.posX + m.x, e.posY + e.height / 2 + m.y, e.posZ + m.z, one);
        b.motionX = m.x; b.motionY = m.y; b.motionZ = m.z;
        w.spawnEntity(b);
    }
    @Override public boolean hasCustomEntity(ItemStack s) { return true; }
    @Override
    public Entity createEntity(World w, Entity from, ItemStack s) {
        EntityBox b = new EntityBox(w, from.posX, from.posY, from.posZ, s);
        b.motionX = from.motionX * 1.5; b.motionY = from.motionY * 1.5; b.motionZ = from.motionZ * 1.5;
        return b;
    }
}
