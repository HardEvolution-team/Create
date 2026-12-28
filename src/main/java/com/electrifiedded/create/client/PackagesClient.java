/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.gui.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import com.electrifiedded.create.equipment.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.*;
import com.electrifiedded.archaiclib.modern.logistics.Stock;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.packages.*;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** What the player points at and clicks: chains, the targets of ports, arrows between gauges, shops. */
public final class PackagesClient {
    private PackagesClient() {}
    private static Minecraft mc() { return Minecraft.getMinecraft(); }
    static void install() {
        PackageRenderers.install();
        CreateNet.onClient("link_blink", (p, t) -> {
            BlockPos b = BlockPos.fromLong(t.getLong("Pos"));
            TileEntity q = p.world.getTileEntity(b);
            if (q instanceof StockLink.Tile) ((StockLink.Tile) q).glow = 2;
            p.world.playSound(b.getX() + .5, b.getY() + .5, b.getZ() + .5, StockLink.BLINK, SoundCategory.BLOCKS, .75f, 1.25f, false);
            p.world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, b.getX() + .5, b.getY() + .7, b.getZ() + .5, 0, .1, 0);
        });
        CreateNet.onClient("gauge_effect", (p, t) -> {
            FactoryGauge.Panel q = FactoryGauge.Spot.read(t.getCompoundTag("To")).in(p.world);
            if (q == null) return;
            FactoryGauge.Arrow a = q.inputs.get(FactoryGauge.Spot.read(t.getCompoundTag("From")));
            if (a != null) a.ok = t.getBoolean("Ok");
            q.glow = 1;
        });
        CreateNet.onClient("gauge_click", (p, t) -> { FactoryGauge.Panel q = FactoryGauge.Spot.read(t).in(p.world); if (q != null && !join(q)) mc().displayGuiScreen(new GuiGauge(q)); });
        CreateNet.onClient("keeper", (p, t) -> { TileEntity q = p.world.getTileEntity(BlockPos.fromLong(t.getLong("Pos"))); if (q instanceof Shop.TickerTile) mc().displayGuiScreen(new GuiKeeper((Shop.TickerTile) q, t.getBoolean("Admin"), t.getBoolean("Locked"))); });
        CreateNet.onClient("stock", (p, t) -> {
            TileEntity q = p.world.getTileEntity(BlockPos.fromLong(t.getLong("Pos")));
            if (!(q instanceof Shop.TickerTile)) return;
            Shop.TickerTile k = (Shop.TickerTile) q;
            if (t.getBoolean("First") || coming == null) coming = new Stock();
            for (Stock.Entry e : Stock.read(t.getTagList("Items", 10))) coming.add(e.stack, e.count);
            if (!t.getBoolean("Last")) return;
            k.stock = coming;
            coming = null;
            k.links = t.getInteger("Links");
            k.age = 0;
        });
        ModernOverlays.custom(PackagesClient::shop);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(PackagesClient.class);
    }
    @Nullable private static Stock coming;
    private static void say(@Nullable TextFormatting c, String k, Object... a) { net.minecraft.util.text.TextComponentTranslation t = new net.minecraft.util.text.TextComponentTranslation("create." + k, a); if (c != null) t.getStyle().setColor(c); mc().player.sendStatusMessage(t, true); }
    private static void sound(SoundEvent s, float v, float p) { mc().player.playSound(s, v, p); }
    private static final int GOOD = 0x9ede73, BAD = 0xff7171;

    // ---- the chain that is looked at ----

    @Nullable private static ChainConveyor.Tile on;
    @Nullable private static BlockPos way;
    private static float at;
    private static int box;
    private static Vec3d spot = Vec3d.ZERO;
    private static boolean rides(ItemStack s) { return s.getItem() instanceof WrenchItem; }
    private static boolean isPort(ItemStack s) { return s.getItem() == Item.getItemFromBlock(AllContent.PACKAGE_FROGPORT); }
    private static void look(float partial) {
        on = null;
        net.minecraft.client.entity.EntityPlayerSP p = mc().player;
        ItemStack h = p.getHeldItemMainhand();
        boolean wrench = rides(h) || rides(p.getHeldItemOffhand());
        if (p.isSpectator() || !wrench && !isPort(h) && !Box.is(h) && !h.isEmpty()) return;
        double r = mc().playerController.getBlockReachDistance() + 1;
        Vec3d a = p.getPositionEyes(partial), b = a.add(p.getLook(partial).scale(r));
        double best = mc().objectMouseOver != null && mc().objectMouseOver.typeOfHit != RayTraceResult.Type.MISS ? mc().objectMouseOver.hitVec.squareDistanceTo(a) : 1e9;
        box = 0;
        for (ChainConveyor.Tile t : new ArrayList<>(ChainConveyor.Tile.SEEN)) {
            if (t.isInvalid() || t.getWorld() != mc().world || t.getPos().distanceSq(p.getPosition()) > 100 * 100) continue;
            BlockPos q = t.getPos();
            if (h.isEmpty() && !wrench) {
                // an empty hand takes a package
                for (ChainConveyor.Load.Swing s : ChainConveyor.Tile.SWINGS.values()) {
                    if (s.on != t || s.to == null || s.load == null || s.seen < mc().world.getTotalWorldTime() - 2) continue;
                    RayTraceResult c = new AxisAlignedBB(s.to, s.to).grow(.4, .5, .4).offset(0, -.4, 0).calculateIntercept(a, b);
                    if (c == null || c.hitVec.squareDistanceTo(a) > best) continue;
                    best = c.hitVec.squareDistanceTo(a);
                    on = t; way = s.way; box = s.load.id; spot = s.to;
                }
                continue;
            }
            if (!(wrench && p.isSneaking())) {
                Vec3d m = new Vec3d(q).add(.5, 0, .5);
                RayTraceResult c = new AxisAlignedBB(m.x - 1, m.y, m.z - 1, m.x + 1, m.y + .5, m.z + 1).calculateIntercept(a, b);
                if (c != null && c.hitVec.squareDistanceTo(a) <= best) {
                    best = c.hitVec.squareDistanceTo(a);
                    on = t; way = null;
                    float g = (float) Math.toDegrees(MathHelper.atan2(c.hitVec.x - m.x, c.hitVec.z - m.z));
                    at = Math.round((g + 360) % 360 / 45) * 45f % 360;
                    spot = t.spot(at, null);
                }
            }
            for (BlockPos w : t.ways) {
                ChainConveyor.Path c = t.path(w);
                if (c == null) continue;
                double[] n = near(a, b, c.from, c.to);
                Vec3d v = c.from.add(c.to.subtract(c.from).scale(n[1])), e = a.add(b.subtract(a).scale(n[0]));
                if (v.squareDistanceTo(e) > .175 * .175 * 2 || e.squareDistanceTo(a) > best) continue;
                best = e.squareDistanceTo(a);
                on = t; way = w;
                int dots = (int) Math.round(Math.sqrt(w.distanceSq(BlockPos.ORIGIN)) - 3);
                double margin = c.length - dots, s = Math.round(MathHelper.clamp(n[1] * c.length - margin, 0, Math.max(0, c.length - margin * 2)));
                at = (float) MathHelper.clamp(s + margin + .025, 0, c.length);
                spot = t.spot(at, w);
            }
        }
    }
    /** the parameters of the nearest points of two lines */
    private static double[] near(Vec3d a, Vec3d b, Vec3d c, Vec3d d) {
        Vec3d u = b.subtract(a), v = d.subtract(c), w = a.subtract(c);
        double uu = u.dotProduct(u), uv = u.dotProduct(v), vv = v.dotProduct(v), uw = u.dotProduct(w), vw = v.dotProduct(w), k = uu * vv - uv * uv;
        double s = k < 1e-9 ? 0 : MathHelper.clamp((uv * vw - vv * uw) / k, 0, 1), t = MathHelper.clamp((uv * s + vw) / vv, 0, 1);
        return new double[]{MathHelper.clamp((uv * t - uw) / uu, 0, 1), t};
    }
    private static boolean useChain() {
        if (on == null) return false;
        net.minecraft.client.entity.EntityPlayerSP p = mc().player;
        ItemStack h = p.getHeldItemMainhand();
        NBTTagCompound t = new NBTTagCompound();
        if (rides(h) || rides(p.getHeldItemOffhand())) {
            if (!p.isSneaking()) { ride = on.getPos(); rideWay = way; rideAt = at; catching = 20; rideBack = on.speed() < 0; p.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("mount.onboard", mc().gameSettings.keyBindSneak.getDisplayName()), true); sound(SoundEvents.BLOCK_METAL_HIT, .5f, 1); return true; }
            if (way == null) return true;
            t.setLong("A", on.getPos().toLong());
            t.setLong("B", on.getPos().add(way).toLong());
            CreateNet.toServer("chain", t);
            return true;
        }
        if (isPort(h)) { target = new PackagePort.Target(false, on.getPos(), at, way); targetSpot = spot; p.swingArm(EnumHand.MAIN_HAND); return true; }
        t.setLong("Pos", on.getPos().toLong());
        if (way != null) t.setLong("Way", way.toLong());
        t.setFloat("At", at);
        if (h.isEmpty()) { t.setBoolean("Take", true); t.setInteger("Id", box); }
        CreateNet.toServer("chain_box", t);
        p.swingArm(EnumHand.MAIN_HAND);
        return true;
    }

    // ---- riding ----

    @Nullable private static BlockPos ride, rideWay;
    private static float rideAt;
    private static boolean rideBack;
    private static int catching;
    private static void stop() { ride = rideWay = null; sound(SoundEvents.BLOCK_METAL_HIT, .35f, .75f); }
    private static void ride() {
        if (ride == null) return;
        net.minecraft.client.entity.EntityPlayerSP p = mc().player;
        ChainConveyor.Tile t = ChainConveyor.at(mc().world, ride);
        if (t == null || p.isSneaking() || !rides(p.getHeldItemMainhand()) && !rides(p.getHeldItemOffhand()) || rideWay != null && !t.ways.contains(rideWay)) { stop(); return; }
        if (rideWay != null) {
            ChainConveyor.Path c = t.path(rideWay);
            if (rideBack != t.speed() < 0 && t.speed() != 0) { rideBack ^= true; ride = ride.add(rideWay); rideAt = c.length - rideAt; rideWay = BlockPos.ORIGIN.subtract(rideWay); }
            else {
                rideAt = Math.min(c.length, rideAt + t.perTick());
                if (rideAt >= c.length) { ChainConveyor.Tile o = ChainConveyor.at(mc().world, ride.add(rideWay)); if (o != null) { rideAt = t.arrival(rideWay); ride = o.getPos(); rideWay = null; } }
            }
        } else {
            rideBack = t.speed() < 0;
            float before = rideAt;
            rideAt = ((rideAt + t.degrees()) % 360 + 360) % 360;
            BlockPos to = null;
            double best = 1e9;
            for (BlockPos w : t.ways) { double d = new Vec3d(w).normalize().squareDistanceTo(p.getLookVec()); if (d < best) { best = d; to = w; } }
            if (to != null && t.passed(rideAt, before, t.path(to).angle)) { rideAt = 0; rideWay = to; }
        }
        t = ChainConveyor.at(mc().world, ride);
        if (t == null) return;
        Vec3d to = rideWay != null ? t.spot(rideAt, rideWay) : new Vec3d(ride).add(.5 + Math.sin(Math.toRadians(rideAt)), .25, .5 + Math.cos(Math.toRadians(rideAt)));
        if (catching > 0) catching--;
        Vec3d d = to.subtract(p.posX, p.posY + p.height + .5, p.posZ);
        if (catching == 0 && (d.length() > 3 || d.y < -1)) { stop(); return; }
        p.motionX = p.motionX * .75 + d.x * .25;
        p.motionY = p.motionY * .75 + d.y * .25;
        p.motionZ = p.motionZ * .75 + d.z * .25;
        p.fallDistance = 0;
        if (p.ticksExisted % 10 == 0) { NBTTagCompound n = new NBTTagCompound(); n.setLong("Pos", ride.toLong()); CreateNet.toServer("chain_ride", n); }
    }

    // ---- connecting two wheels ----

    @Nullable private static BlockPos first;
    static void chain(BlockPos p) {
        net.minecraft.client.entity.EntityPlayerSP e = mc().player;
        if (first == null) {
            ChainConveyor.Tile t = ChainConveyor.at(mc().world, p);
            if (t != null && t.ways.size() >= CreateConfig.chainWays) say(TextFormatting.RED, "chain_conveyor.cannot_add_more_connections"); else first = p.toImmutable();
            return;
        }
        BlockPos a = first;
        first = null;
        if (e.isSneaking() || a.equals(p)) { say(null, "chain_conveyor.selection_cleared"); return; }
        String bad = problem(a, p);
        if (bad != null) { say(TextFormatting.RED, "chain_conveyor." + bad); sound(AllEquipment.DENY, .5f, 1); return; }
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("A", a.toLong());
        t.setLong("B", p.toLong());
        t.setBoolean("On", true);
        CreateNet.toServer("chain", t);
        sound(SoundEvents.BLOCK_METAL_PLACE, 1, .8f);
    }
    @Nullable private static String problem(BlockPos a, BlockPos b) { String s = ChainConveyor.problem(mc().world, a, b); return s != null ? s : ChainConveyor.pay(mc().player, ChainConveyor.cost(b.subtract(a)), true) ? null : "not_enough_chains"; }
    private static void wheel(BlockPos p, int c) {
        Vec3d m = new Vec3d(p).add(.5, 0, .5);
        for (int y = 0; y < 2; y++) for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45 - 22.5), b = a + Math.PI / 4, h = .125 + y * .75;
            WorldLines.line(m.add(Math.sin(a) * 1.25, h, Math.cos(a) * 1.25), m.add(Math.sin(b) * 1.25, h, Math.cos(b) * 1.25), c, 3);
        }
    }

    // ---- where a port sends to ----

    @Nullable public static PackagePort.Target target;
    public static Vec3d targetSpot = Vec3d.ZERO;
    private static boolean isMail(ItemStack s) { return AllContent.POSTBOXES.containsValue(Block.getBlockFromItem(s.getItem())) && !s.isEmpty(); }
    @Nullable private static String wrong(Vec3d v, BlockPos p) { Vec3d d = v.subtract(p.getX() + .5, p.getY(), p.getZ() + .5); return d.y < 0 && !target.station ? "cannot_reach_down" : d.length() > CreateConfig.portRange ? "too_far" : null; }
    static void placed(BlockPos p) {
        TileEntity t = mc().world.getTileEntity(p);
        if (target == null) { say(null, "gui.package_port.not_targeting_anything"); return; }
        if (!(t instanceof PackagePort.Tile) || wrong(targetSpot, p) != null) return;
        target.to = target.to.subtract(p);
        NBTTagCompound n = new NBTTagCompound();
        n.setTag("Target", target.write());
        TileMessages.send(t, n);
        target = null;
    }
    private static void dust(Vec3d a, Vec3d b, int c) {
        double t = mc().world.getTotalWorldTime() / 3. % 2.5;
        for (int i = 0; i < 4; i++) { Vec3d v = a.add(b.subtract(a).scale((t + i * 2.5) / 10)); mc().world.spawnParticle(EnumParticleTypes.REDSTONE, v.x, v.y, v.z, Math.max(.001, (c >> 16 & 255) / 255.), (c >> 8 & 255) / 255., (c & 255) / 255.); }
    }
    @Nullable private static BlockPos hit() { RayTraceResult r = mc().objectMouseOver; return r == null || r.typeOfHit != RayTraceResult.Type.BLOCK ? null : r.getBlockPos(); }
    private static BlockPos before(BlockPos p) { return mc().world.getBlockState(p).getBlock().isReplaceable(mc().world, p) ? p : p.offset(mc().objectMouseOver.sideHit); }
    private static void portTick(ItemStack h) {
        BlockPos p = hit();
        if (rides(h)) {
            TileEntity t = p == null ? null : mc().world.getTileEntity(p);
            Vec3d v = t instanceof PackagePort.Tile && ((PackagePort.Tile) t).target != null ? ((PackagePort.Tile) t).target.spot(mc().world, p) : null;
            if (v != null) dust(new Vec3d(p).add(.5, 0, .5), v, GOOD);
            return;
        }
        if (target == null || !isPort(h) && !isMail(h) || p == null) return;
        p = before(p);
        String bad = wrong(targetSpot, p);
        say(bad == null ? TextFormatting.GREEN : TextFormatting.RED, "package_port." + (bad == null ? "valid" : bad));
        dust(new Vec3d(p).add(.5, 0, .5), targetSpot, bad == null ? GOOD : BAD);
    }

    // ---- arrows between gauges ----

    @Nullable private static FactoryGauge.Spot gauge, moveTo;
    private static boolean moving;
    static void start(FactoryGauge.Panel p, boolean move) { gauge = p.spot(); moving = move; }
    private static void gaugeSays(@Nullable String k) { gauge = moveTo = null; if (k != null) { say(TextFormatting.RED, "factory_panel." + k); sound(AllEquipment.DENY, 1, 1); } }
    @Nullable
    private static String plane(FactoryGauge.Panel p, BlockPos b, EnumFacing side) {
        EnumFacing o = FactoryGauge.out(mc().world.getBlockState(p.tile().getPos()));
        BlockPos d = b.subtract(p.tile().getPos());
        if (o != side) return "same_orientation";
        if ((o.getAxis() == Axis.X ? d.getX() : o.getAxis() == Axis.Y ? d.getY() : d.getZ()) != 0) return "same_surface";
        return d.distanceSq(BlockPos.ORIGIN) >= 256 ? "too_far_apart" : null;
    }
    private static boolean join(FactoryGauge.Panel q) {
        if (gauge == null || moving) return false;
        FactoryGauge.Panel p = gauge.in(mc().world);
        if (p == null || p == q) { gauge = null; mc().player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(""), true); return true; }
        IBlockState a = mc().world.getBlockState(p.tile().getPos()), b = mc().world.getBlockState(q.tile().getPos());
        String bad = p.inputs.containsKey(q.spot()) ? "already_connected" : p.inputs.size() >= 9 ? "cannot_add_more_inputs" : a != b ? "same_orientation" : plane(p, q.tile().getPos(), FactoryGauge.out(b));
        if (bad == null) bad = q.tile().refills ? "input_in_restock_mode" : p.item.isEmpty() || q.item.isEmpty() ? "no_item" : null;
        if (bad != null) { gaugeSays(bad); return true; }
        send(p, "Connect", q.spot());
        say(TextFormatting.GREEN, "factory_panel.panels_connected", q.item.getDisplayName(), p.item.getDisplayName());
        sound(SoundEvents.BLOCK_NOTE_CHIME, .5f, .5f);
        gauge = null;
        return true;
    }
    private static void send(FactoryGauge.Panel p, String k, FactoryGauge.Spot s) { NBTTagCompound t = new NBTTagCompound(); t.setByte("Slot", (byte) p.slot); t.setTag(k, s.write()); TileMessages.send(p.tile(), t); }
    private static void gaugeTick() {
        if (gauge == null) return;
        FactoryGauge.Panel p = gauge.in(mc().world);
        if (p == null || gauge.pos.distanceSq(mc().player.getPosition()) > 256) { gauge = null; mc().player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(""), true); return; }
        say(null, moving ? "factory_panel.click_to_relocate" : "factory_panel.click_second_panel");
        moveTo = null;
        if (!moving || hit() == null) return;
        IBlockState s = mc().world.getBlockState(gauge.pos);
        Vec3d v = mc().objectMouseOver.hitVec.add(new Vec3d(mc().objectMouseOver.sideHit.getDirectionVec()).scale(1 / 32.));
        BlockPos b = new BlockPos(v);
        EnumFacing o = FactoryGauge.out(s);
        if (plane(p, b, o) != null || mc().world.getBlockState(b.offset(o.getOpposite())).getBlock() == AllContent.PACKAGER || !mc().world.getBlockState(b).getBlock().isReplaceable(mc().world, b) && mc().world.getBlockState(b) != s) return;
        FactoryGauge.Spot n = new FactoryGauge.Spot(b, FactoryGauge.slotAt(s, v.subtract(new Vec3d(b))));
        if (n.in(mc().world) == null) moveTo = n;
    }
    private static boolean useGauge() {
        if (gauge == null) return false;
        FactoryGauge.Panel p = gauge.in(mc().world);
        if (p == null) { gauge = null; return true; }
        if (moving) {
            if (moveTo != null && !mc().player.isSneaking()) send(p, "Move", moveTo); else say(null, "factory_panel.relocation_aborted");
            gauge = moveTo = null;
            return true;
        }
        BlockPos b = hit();
        TileEntity t = b == null ? null : mc().world.getTileEntity(b);
        if (t instanceof FactoryGauge.Partner) {
            String bad = plane(p, b, ((FactoryGauge.Partner) t).gaugeSide());
            if (bad != null) { gaugeSays(bad); return true; }
            FactoryGauge.Spot best = null;
            double far = 1e9;
            for (int i = 0; i < 4; i++) { FactoryGauge.Spot s = new FactoryGauge.Spot(b, i); double d = new FactoryGauge.Arrow(s).way(mc().world.getBlockState(gauge.pos), gauge).length(); if (d < far) { far = d; best = s; } }
            send(p, "Connect", best);
            say(TextFormatting.GREEN, "factory_panel.link_connected", mc().world.getBlockState(b).getBlock().getLocalizedName());
            sound(SoundEvents.BLOCK_NOTE_CHIME, .5f, .5f);
            gauge = null;
            return true;
        }
        if (t instanceof FactoryGauge.Tile && !mc().player.isSneaking() || b == null && !mc().player.isSneaking()) return false;
        gauge = null;
        say(null, "factory_panel.connection_aborted");
        return true;
    }

    // ---- shops ----

    private static void shop(Minecraft mc, net.minecraft.client.entity.EntityPlayerSP p, int w, int h) {
        if (mc.currentScreen != null || p.isSpectator() || mc.objectMouseOver == null) return;
        Shop.ShoppingList list = Shop.ShoppingList.read(p.getHeldItemMainhand());
        List<ItemStack> give = new ArrayList<>(), get = new ArrayList<>();
        String below = null;
        if (mc.objectMouseOver.typeOfHit == RayTraceResult.Type.ENTITY) {
            BlockPos k = list == null ? null : Shop.tickerOf(mc.objectMouseOver.entityHit);
            TileEntity t = k == null ? null : mc.world.getTileEntity(k);
            if (!(t instanceof Shop.TickerTile) || !((Shop.TickerTile) t).net.equals(list.net)) return;
            for (Stock.Entry e : list.sum(mc.world, true, null).sorted()) give.add(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(e.stack, e.count));
            for (Stock.Entry e : list.sum(mc.world, false, null).sorted()) get.add(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(e.stack, e.count));
        } else {
            BlockPos b = hit();
            TileEntity t = b == null ? null : mc.world.getTileEntity(b);
            if (!(t instanceof Shop.ClothTile) || !((Shop.ClothTile) t).isShop()) return;
            Shop.ClothTile c = (Shop.ClothTile) t;
            if (!c.price.isEmpty()) give.add(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(c.price, c.amount));
            for (Stock.Entry e : c.order.stacks) get.add(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(e.stack, e.count));
            int left = c.left(list), n = list == null ? 0 : list.bought.getOrDefault(b, 0);
            below = left <= 0 ? TextFormatting.RED + Panel.tr("stock_keeper.out_of_stock") : n + " / " + left;
        }
        int all = give.size() + get.size() + 1, x = w / 2 - all * 11, y = h - 84;
        Gui.drawRect(x - 3, y - 3, x + all * 22 - 1, y + (below == null ? 19 : 31), 0x90101018);
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < all; i++) {
            if (i == give.size()) continue;
            ItemStack s = i < give.size() ? give.get(i) : get.get(i - give.size() - 1);
            mc.getRenderItem().renderItemAndEffectIntoGUI(s, x + i * 22 + 1, y);
            mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, s, x + i * 22 + 1, y, s.getCount() == 1 ? null : "" + s.getCount());
        }
        RenderHelper.disableStandardItemLighting();
        mc.fontRenderer.drawStringWithShadow("\u2192", x + give.size() * 22 + 6, y + 4, 0xFFFFFF);
        if (below != null) mc.fontRenderer.drawStringWithShadow(below, w / 2f - mc.fontRenderer.getStringWidth(below) / 2f, y + 20, 0xFFFFFF);
        GlStateManager.color(1, 1, 1, 1);
    }

    // ---- events ----

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = mc();
        if (mc.world == null || mc.player == null) { on = null; ride = first = null; gauge = null; target = null; ChainConveyor.Tile.SWINGS.clear(); return; }
        if (e.phase != TickEvent.Phase.END || mc.isGamePaused()) return;
        look(1);
        ride();
        ItemStack h = mc.player.getHeldItemMainhand();
        portTick(h);
        gaugeTick();
        if (first == null) return;
        if (ChainConveyor.at(mc.world, first) == null) { first = null; say(null, "chain_conveyor.selection_cleared"); return; }
        BlockPos p = hit();
        if (h.getItem() != ChainConveyor.chain() || p == null || !(mc.world.getBlockState(p).getBlock() instanceof ChainConveyor)) return;
        if (p.equals(first)) { say(null, "chain_conveyor.select_second"); return; }
        String bad = problem(first, p);
        say(bad == null ? TextFormatting.GREEN : TextFormatting.RED, "chain_conveyor." + (bad == null ? "valid_connection" : bad));
    }
    @SubscribeEvent
    public static void mouse(MouseEvent e) {
        if (mc().currentScreen != null || mc().player == null || !e.isButtonstate() || e.getButton() - 100 != mc().gameSettings.keyBindUseItem.getKeyCode()) return;
        if (useGauge() || useChain()) { e.setCanceled(true); return; }
        if (first != null && mc().player.getHeldItemMainhand().getItem() == ChainConveyor.chain()) { BlockPos p = hit(); if (p != null && !(mc().world.getBlockState(p).getBlock() instanceof ChainConveyor) || mc().player.isSneaking() && p == null) { first = null; say(null, "chain_conveyor.selection_cleared"); e.setCanceled(true); } }
    }
    /** the chain is outlined, not the block behind it */
    @SubscribeEvent public static void outline(DrawBlockHighlightEvent e) { if (on != null) e.setCanceled(true); }
    @SubscribeEvent
    public static void draw(RenderWorldLastEvent e) {
        Minecraft mc = mc();
        if (mc.player == null || mc.world == null) return;
        ItemStack h = mc.player.getHeldItemMainhand();
        UUID net = h.getItem() instanceof StockLink.OfItem ? StockLink.OfItem.net(h) : null;
        BlockPos p = hit();
        TileEntity port = p != null && rides(h) ? mc.world.getTileEntity(p) : null;
        boolean aims = target != null && (isPort(h) || isMail(h));
        if (on == null && first == null && net == null && gauge == null && !aims && !(port instanceof PackagePort.Tile)) return;
        WorldLines.begin(e.getPartialTicks());
        if (on != null) {
            if (box != 0) WorldLines.box(new AxisAlignedBB(spot, spot).grow(.4, .5, .4).offset(0, -.4, 0), 0xFFFFFF, 2);
            else if (way == null) wheel(on.getPos(), 0); else { ChainConveyor.Path c = on.path(way); if (c != null) for (int i = -1; i < 2; i += 2) WorldLines.line(c.from.add(0, i * .175, 0), c.to.add(0, i * .175, 0), 0, 2); }
            if (box == 0 && !rides(h)) WorldLines.dot(spot, 0xFFFFFF);
        }
        if (first != null) {
            boolean two = p != null && !p.equals(first) && h.getItem() == ChainConveyor.chain() && mc.world.getBlockState(p).getBlock() instanceof ChainConveyor;
            int c = !two ? 0xFFFFFF : problem(first, p) == null ? 0x95CD41 : 0xEA5C2B;
            wheel(first, c);
            if (two) {
                wheel(p, c);
                Vec3d a = new Vec3d(first).add(.5, .5, .5), b = new Vec3d(p).add(.5, .5, .5), n = b.subtract(a).crossProduct(new Vec3d(0, 1, 0)).normalize().scale(.875);
                WorldLines.line(a.add(n), b.add(n), c, 3);
                WorldLines.line(a.subtract(n), b.subtract(n), c, 3);
            }
        }
        if (net != null) for (Logistics.Linked l : Logistics.members(net, true)) if (l.getPos().distanceSq(mc.player.getPosition()) < 64 * 64) WorldLines.box(mc.world.getBlockState(l.getPos()).getSelectedBoundingBox(mc.world, l.getPos()).grow(-1 / 128.), mc.world.getTotalWorldTime() % 16 < 8 ? 0x708DAD : 0x90ADCD, 3);
        if (gauge != null) {
            IBlockState s = mc.world.getBlockState(gauge.pos);
            if (s.getBlock() instanceof FactoryGauge) { WorldLines.box(FactoryGauge.boxOf(s, gauge.slot).offset(gauge.pos), mc.world.getTotalWorldTime() % 16 > 8 ? 0x38b764 : 0xa7f070, 4); if (moveTo != null) WorldLines.box(FactoryGauge.boxOf(s, moveTo.slot).offset(moveTo.pos), 0xeeeeee, 4); }
        }
        if (aims) {
            BlockPos q = p == null ? null : before(p);
            int c = q == null || wrong(targetSpot, q) == null ? GOOD : BAD;
            WorldLines.dot(targetSpot, c);
            if (q != null) WorldLines.box(new AxisAlignedBB(q.getX() + .125, q.getY(), q.getZ() + .125, q.getX() + .875, q.getY() + .01, q.getZ() + .875), c, 3);
        }
        if (port instanceof PackagePort.Tile && ((PackagePort.Tile) port).target != null) { Vec3d v = ((PackagePort.Tile) port).target.spot(mc.world, p); if (v != null) WorldLines.dot(v, GOOD); }
        WorldLines.end();
    }
}
