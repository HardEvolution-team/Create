/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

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
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;
import com.electrifiedded.create.trains.EntityCarriage.Body;
import com.electrifiedded.archaiclib.modern.block.ModernShapes;

/** The driver's desk, and what players do with it. */
public class TrainControls extends ModernBlock implements IWrenchable {
    public static final PropertyBool VIRTUAL = PropertyBool.create("virtual");
    TrainControls(ModernSpec s) {
        super(s, ModernProps.FACING4, ModernProps.OPEN, VIRTUAL);
        derived(ModernProps.OPEN, VIRTUAL);
        shape(b -> ModernShapes.fromNorth(box(0, 0, 4, 16, 16, 16), b.getValue(ModernProps.FACING4)));
        collision(b -> ModernShapes.fromNorth(box(0, 0, 6, 16, 16, 16), b.getValue(ModernProps.FACING4)));
    }
    @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing f, float x, float y, float z, int m, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.FACING4, e.isSneaking() ? e.getHorizontalFacing() : e.getHorizontalFacing().getOpposite()); }
    @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { return s.withProperty(ModernProps.OPEN, w instanceof ContraptionWorld); }

    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing f) { if (!w.isRemote) w.setBlockState(p, s.withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4).rotateY())); return true; }

    /** who drives: keys 0 on, 1 back, 2 left, 3 right, 4 jump, 5 sneak as bits */
    private static final class Drive {
        final EntityCarriage car; final BlockPos at; int keys, age, hud; double way; boolean told;
        Drive(EntityCarriage c, BlockPos p) { car = c; at = p; }
    }
    private static final Map<UUID, Drive> DRIVES = new HashMap<>();
    static boolean drives(EntityPlayer p) { return DRIVES.containsKey(p.getUniqueID()); }
    static void stopped() { DRIVES.clear(); }

    static void install() {
        MoveRules.use(AllTrains.CONTROLS, (p, h, at, side, e) -> {
            if (!(e instanceof EntityCarriage) || p.getHeldItem(h).getItem() instanceof com.electrifiedded.archaiclib.modern.wrench.WrenchItem) return false;
            EntityCarriage c = (EntityCarriage) e;
            if (p.world.isRemote) return c.derailed ? false : CreateMod.proxy.driving(c, at) || true;
            Drive was = DRIVES.values().stream().filter(d -> d.car == c && d.at.equals(at)).findFirst().orElse(null);
            boolean self = DRIVES.containsKey(p.getUniqueID()) && DRIVES.get(p.getUniqueID()) == was;
            if (was != null) DRIVES.entrySet().removeIf(x -> { if (x.getValue() != was) return false; stop(p.world.getPlayerEntityByUUID(x.getKey())); return true; });
            if (self || c.carriage == null || c.carriage.train.derailed || p.isSpectator()) return true;
            Train t = c.carriage.train;
            if (t.runtime.schedule != null && !t.runtime.paused) t.status.byHand();
            t.navigation.cancel();
            t.runtime.paused = true;
            t.navigation.waitSignal = null;
            DRIVES.put(p.getUniqueID(), new Drive(c, at));
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger("E", c.getEntityId());
            n.setLong("P", at.toLong());
            n.setString("Name", t.name);
            CreateNet.toPlayer(p, "drive", n);
            return true;
        });
        MoveRules.use(AllContent.BLAZE_BURNER, (p, h, at, side, e) -> {
            if (!(e instanceof EntityCarriage)) return false;
            Body b = ((EntityCarriage) e).body();
            boolean drives = false;
            for (EnumFacing f : EnumFacing.HORIZONTALS) { MovedBlock k = b.blocks.get(at.offset(f)); drives |= k != null && k.state.getBlock() == AllTrains.CONTROLS && k.state.getValue(ModernProps.FACING4) == f.getOpposite(); }
            MovedBlock k = b.blocks.get(at);
            boolean item = p.getHeldItem(h).getItem() == AllTrains.SCHEDULE;
            if (!drives || k == null || !k.state.getBlock().hasTileEntity(k.state) || h == EnumHand.OFF_HAND) return false;
            if (p.world.isRemote) return item || ((EntityCarriage) e).scheduled;
            Carriage c = ((EntityCarriage) e).carriage;
            if (c == null || !item && c.train.runtime.schedule == null) return false;
            ScheduleItem.deal(p, h, c.train, true);
            return true;
        });
        CreateNet.onServer("drive", (p, t) -> {
            Drive d = DRIVES.get(p.getUniqueID());
            if (d == null) return;
            if (t.getBoolean("Stop")) { DRIVES.remove(p.getUniqueID()); return; }
            d.keys = t.getInteger("Keys");
            d.age = 0;
        });
        CreateNet.onServer("throttle", (p, t) -> { Drive d = DRIVES.get(p.getUniqueID()); if (d != null && d.car.carriage != null) d.car.carriage.train.throttle = MathHelper.clamp(t.getDouble("Value"), .05, 1); });
        CreateNet.onServer("honk", (p, t) -> { Drive d = DRIVES.get(p.getUniqueID()); if (d != null && d.car.carriage != null) { TrainSounds.honk(d.car, t.getBoolean("On")); com.electrifiedded.create.AllAwards.give(p, "train_whistle"); } });
        CreateNet.onServer("relocate", (p, t) -> {
            Train r = t.hasUniqueId("Train") ? Train.of(p.world, t.getUniqueId("Train")) : null;
            BlockPos at = BlockPos.fromLong(t.getLong("Pos"));
            Entity e = p.world.getEntityByID(t.getInteger("E"));
            if (r == null || !(e instanceof EntityCarriage) || !((EntityCarriage) e).train.equals(r.id) || !(p.getHeldItemMainhand().getItem() instanceof com.electrifiedded.archaiclib.modern.wrench.WrenchItem) || !p.world.isBlockLoaded(at) || p.getDistanceSq(at) > 32 * 32 || p.getDistanceSq(e) > 64 * 64) return;
            BlockPos curve = t.hasKey("Curve") ? BlockPos.fromLong(t.getLong("Curve")) : null;
            boolean only = t.getBoolean("Test"), front = t.getBoolean("Front"), ok = Math.abs(r.speed) < 1 / 32. && r.relocate(p.world, at, front, curve, t.getInteger("Segment"), only);
            if (only) { NBTTagCompound n = new NBTTagCompound(); n.setBoolean("Ok", ok); n.setLong("Pos", at.toLong()); CreateNet.toPlayer(p, "relocate", n); return; }
            ITextComponent m = new TextComponentTranslation("create.train.relocate." + (ok ? "success" : "invalid"));
            m.getStyle().setColor(ok ? TextFormatting.GREEN : TextFormatting.RED);
            p.sendStatusMessage(m, true);
            if (ok) for (Carriage c : r.carriages) for (EntityCarriage k : c.entities()) k.relocated();
        });
    }
    private static void stop(@Nullable EntityPlayer p) { if (p != null) CreateNet.toPlayer(p, "drive", new NBTTagCompound()); }

    static void tick() {
        for (Iterator<Map.Entry<UUID, Drive>> i = DRIVES.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<UUID, Drive> x = i.next();
            Drive d = x.getValue();
            EntityPlayer p = d.car.world.getPlayerEntityByUUID(x.getKey());
            if (p != null && !d.car.isDead && ++d.age < 30 && drive(d, p)) continue;
            i.remove();
            stop(p);
        }
    }
    private static void prompt(EntityPlayer p, ITextComponent c, boolean shadow) { NBTTagCompound t = new NBTTagCompound(); t.setString("Text", ITextComponent.Serializer.componentToJson(c)); t.setBoolean("Shadow", shadow); CreateNet.toPlayer(p, "train_prompt", t); }
    private static ITextComponent named(String k, Station.Point s) { ITextComponent n = new TextComponentString(s.name); n.getStyle().setColor(TextFormatting.GOLD); return new TextComponentTranslation("create.train." + k, n); }

    private static boolean drive(Drive d, EntityPlayer p) {
        Carriage c = d.car.carriage;
        if (c == null || c.train.derailed || p.isSpectator() || (d.keys & 32) != 0) return false;
        Vec3d at = d.car.toWorld(new Vec3d(d.at).add(.5, .5, .5), 1);
        if (p.getDistanceSq(at.x, at.y, at.z) > 64) return false;
        Train t = c.train;
        Navigation nav = t.navigation;
        MovedBlock b = d.car.contraption.blocks.get(d.at);
        boolean turned = b != null && b.state.getBlock() == AllTrains.CONTROLS && b.state.getValue(ModernProps.FACING4) != d.car.body().along;
        if (d.hud-- <= 0) {
            NBTTagCompound n = new NBTTagCompound();
            n.setDouble("Speed", Math.abs(t.speed) / t.maxSpeed());
            n.setDouble("Throttle", t.throttle);
            n.setBoolean("Fuel", t.fuel > 0);
            CreateNet.toPlayer(p, "train_hud", n);
            d.hud = 5;
        }
        int go = (d.keys & 1) - (d.keys >> 1 & 1), steer = (d.keys >> 2 & 1) - (d.keys >> 3 & 1);
        if (turned) { go = -go; steer = -steer; }
        if (go != 0) t.burn();
        boolean slow = turned ^ go < 0, space = (d.keys & 16) != 0;
        Station.Point s = t.station();
        if (s != null && space) { prompt(p, named("arrived_at", s), false); return true; }
        if (t.beforeStall != null && go != 0 && Math.signum(t.beforeStall) != Math.signum(go)) t.unstall();
        if (s != null && go != 0) { d.told = false; prompt(p, named("departing_from", s), false); }
        if (s == null) {
            if (nav.to != null) {
                if (!space) nav.cancel();
                else {
                    double f = d.way <= 0 ? 0 : nav.distance / d.way;
                    int n = (int) (MathHelper.clamp(1 - (1 - f) * (1 - f), 0, 1) * 30);
                    ITextComponent l = new TextComponentString(bars(30 - n)), r = new TextComponentString(bars(n));
                    l.getStyle().setColor(n > 15 ? TextFormatting.GOLD : n > 0 ? TextFormatting.YELLOW : TextFormatting.GREEN);
                    r.getStyle().setColor(TextFormatting.DARK_GRAY);
                    prompt(p, l.appendSibling(r), true);
                    t.manual = true;
                    return true;
                }
            }
            double way = go != 0 ? go : t.speed;
            Station.Point near = nav.nearest(!t.doubleEnded || (way != 0 ? way > 0 : !turned));
            if (near != null) {
                if (space) {
                    t.manual = true;
                    nav.start(nav.find(Collections.singletonList(near), -1));
                    t.manual = false;
                    d.way = nav.distance;
                    return true;
                }
                prompt(p, new TextComponentTranslation("create.contraption.controls.approach_station", new TextComponentKeybind("key.jump"), near.name), false);
                d.told = true;
            } else if (d.told) { d.told = false; prompt(p, new TextComponentString(""), false); }
        }
        t.steer = Integer.compare(steer, 0);
        double top = t.maxSpeed() * CreateConfig.manualSpeed, most = top * t.throttle;
        if (c.lead().edge != null && c.lead().edge.curve != null || c.trail().edge != null && c.trail().edge.curve != null) top = t.turnSpeed();
        if (slow) top /= 4;
        t.target = Math.min(top, most) * go;
        boolean brakes = Math.abs(Math.signum(go) - Math.signum(t.speed)) > 1.5;
        t.manual = true;
        t.approach(brakes ? 2 : 1);
        return true;
    }
    private static String bars(int n) { StringBuilder b = new StringBuilder(); for (int i = 0; i < n; i++) b.append('|'); return b.toString(); }
}
