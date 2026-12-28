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

/** A carriage as it is seen. Never saved: its train keeps all of it. */
public class EntityCarriage extends EntityContraption {
    /** the blocks of a carriage */
    public static final class Body extends Contraption {
        /** from the first bogey to the last */
        public EnumFacing along = EnumFacing.SOUTH;
        boolean fore, aft, sideways;
        int bogeys, spacing;
        public boolean[] large = new boolean[2];
        @Nullable BlockPos second;
        /** blazes with controls before them, looking forward and back */
        final boolean[] burners = new boolean[2];
        /** seats with controls before them */
        public final Map<BlockPos, boolean[]> drivers = new HashMap<>();
        private final List<BlockPos> blazes = new ArrayList<>();
        /** bells, whistles and note blocks by their place along the carriage */
        final TreeMap<Integer, List<BlockPos>> bells = new TreeMap<>();
        int bellsFrom, min = Integer.MIN_VALUE, max = Integer.MAX_VALUE;
        /** the server's own, wherever it is */
        @Nullable World fixed;

        Body() {}
        Body(EnumFacing f) { along = f; }
        @Override public String kindId() { return "create:carriage"; }
        @Override protected boolean isAnchor(BlockPos p) { return false; }
        @Nullable @Override public World home() { return fixed != null ? fixed : super.home(); }
        public int along(BlockPos p) { return (along.getAxis() == EnumFacing.Axis.X ? p.getX() : p.getZ()) * -along.getAxisDirection().getOffset(); }
        private boolean cut() { return min != Integer.MIN_VALUE || max != Integer.MAX_VALUE; }
        @Nullable
        @Override
        public IBlockState visible(MovedBlock b) {
            if (!cut()) return b.state;
            int c = along(b.pos);
            return c > min && c < max ? b.state : c == min || c == max ? Blocks.STAINED_GLASS.getDefaultState().withProperty(net.minecraft.block.BlockStainedGlass.COLOR, EnumDyeColor.PURPLE) : null;
        }

        boolean gather(World w, BlockPos p) throws AssemblyException {
            fixed = DimensionManager.getWorld(0);
            if (!search(w, p, null) || blocks.size() <= 1 || bogeys == 0) return false;
            if (bogeys > 2) throw TrainError.of("too_many_bogeys", bogeys);
            if (sideways) throw TrainError.of("sideways_controls");
            for (EnumFacing f : new EnumFacing[]{along, along.getOpposite()}) {
                int i = f == along ? 1 : 0;
                for (BlockPos b : blazes) if (controls(b, f)) burners[i] = true;
                for (BlockPos s : seats) if (controls(s, f)) drivers.computeIfAbsent(s, k -> new boolean[2])[i] = true;
            }
            return true;
        }
        private boolean controls(BlockPos p, EnumFacing f) { MovedBlock b = blocks.get(p.offset(f)); return b != null && b.state.getBlock() == AllTrains.CONTROLS && b.state.getValue(ModernProps.FACING4) == f.getOpposite(); }
        @Override
        public void add(World w, BlockPos p) {
            IBlockState s = w.getBlockState(p);
            Block b = s.getBlock();
            if (TrainSounds.rings(b)) bells.computeIfAbsent((along.getAxis() == EnumFacing.Axis.X ? p.getX() - anchor.getX() : p.getZ() - anchor.getZ()) * along.getAxisDirection().getOffset(), k -> new ArrayList<>()).add(local(p));
            if (b instanceof BlockBogey && ++bogeys == 2) second = p;
            if (b == AllContent.BLAZE_BURNER && b.hasTileEntity(s)) blazes.add(local(p));
            if (b == AllTrains.CONTROLS) { EnumFacing f = s.getValue(ModernProps.FACING4); if (f.getAxis() != along.getAxis()) sideways = true; else if (f == along) fore = true; else aft = true; }
            super.add(w, p);
        }
        void round() { boundsAround(EnumFacing.Axis.Y); }

        @Override
        protected void writeMore(NBTTagCompound t) {
            t.setString("AssemblyDirection", along.getName());
            t.setBoolean("FrontControls", fore); t.setBoolean("BackControls", aft);
            t.setBoolean("FrontBlaze", burners[0]); t.setBoolean("BackBlaze", burners[1]);
            NBTTagList l = new NBTTagList();
            drivers.forEach((p, b) -> { NBTTagCompound c = new NBTTagCompound(); c.setLong("Pos", p.toLong()); c.setBoolean("Forward", b[0]); c.setBoolean("Backward", b[1]); l.appendTag(c); });
            t.setTag("ConductorSeats", l);
            NBTTagList m = new NBTTagList();
            bells.forEach((k, v) -> { for (BlockPos p : v) { NBTTagCompound c = new NBTTagCompound(); c.setInteger("Tick", k); c.setLong("Pos", p.toLong()); m.appendTag(c); } });
            t.setTag("Bells", m);
            t.setInteger("BellsFrom", bellsFrom);
            t.setInteger("Spacing", spacing);
            t.setBoolean("LargeA", large[0]); t.setBoolean("LargeB", large[1]);
            t.setInteger("CutMin", min); t.setInteger("CutMax", max);
        }
        @Override
        protected void readMore(NBTTagCompound t) {
            EnumFacing f = EnumFacing.byName(t.getString("AssemblyDirection"));
            along = f == null ? EnumFacing.SOUTH : f;
            fore = t.getBoolean("FrontControls"); aft = t.getBoolean("BackControls");
            burners[0] = t.getBoolean("FrontBlaze"); burners[1] = t.getBoolean("BackBlaze");
            for (NBTBase b : t.getTagList("ConductorSeats", 10)) { NBTTagCompound c = (NBTTagCompound) b; drivers.put(BlockPos.fromLong(c.getLong("Pos")), new boolean[]{c.getBoolean("Forward"), c.getBoolean("Backward")}); }
            for (NBTBase b : t.getTagList("Bells", 10)) { NBTTagCompound c = (NBTTagCompound) b; bells.computeIfAbsent(c.getInteger("Tick"), k -> new ArrayList<>()).add(BlockPos.fromLong(c.getLong("Pos"))); }
            bellsFrom = t.getInteger("BellsFrom");
            spacing = t.getInteger("Spacing");
            large = new boolean[]{t.getBoolean("LargeA"), t.getBoolean("LargeB")};
            min = t.getInteger("CutMin"); max = t.getInteger("CutMax");
        }
        public int spacing() { return spacing; }
    }

    static final int EVERY = 2;
    @Nullable public Carriage carriage;
    UUID train = new UUID(0, 0);
    public int index;
    boolean away;
    /** degrees from how it was built */
    public float yaw, pitch;
    private Vec3d goal = Vec3d.ZERO, look = Vec3d.ZERO, wheelsA = Vec3d.ZERO, wheelsB = Vec3d.ZERO;
    private int bells = Integer.MIN_VALUE, quiet;
    private boolean ringing, ringBack;
    @Nullable private NBTTagCompound told;
    // client
    private Vec3d by = Vec3d.ZERO, lookBy = Vec3d.ZERO;
    private int steps, coast;
    public boolean derailed, scheduled;
    /** wheels: how far they went, degrees */
    public float roll, rollBefore;
    public Vec3d[] axles = {Vec3d.ZERO, Vec3d.ZERO}, axlesBefore = {Vec3d.ZERO, Vec3d.ZERO};
    private Vec3d[] axlesGoal = {Vec3d.ZERO, Vec3d.ZERO};
    public final float askew = new Random().nextInt(60) - 30;
    public Object sounds;
    /** of the train, when it came into sight */
    public String title = "";
    public static final Map<String, EntityCarriage> SEEN = new HashMap<>();

    public EntityCarriage(World w) { super(w); }
    public Body body() { return (Body) contraption; }
    void own(Body c) { takeOver(c); }
    public UUID trainId() { return train; }
    @Nullable public EntityCarriage next() { EntityCarriage e = SEEN.get(train + "/" + (index + 1)); return e == null || e.isDead || e.world != world ? null : e; }
    /** bottom middle of the block over the first bogey */
    public Vec3d place() { return at.add(.5, 0, .5); }

    /** @param d from the last wheel to the first */
    void go(Vec3d p, Vec3d d, boolean now) {
        goal = p.subtract(.5, 0, .5);
        look = d;
        if (now) { turn(d); put(goal); rotBefore = rot; }
        if (carriage == null || carriage.train.graph == null) return;
        wheelsA = axle(carriage.a, d);
        wheelsB = axle(carriage.back(), d);
    }
    private Vec3d axle(Carriage.Bogey b, Vec3d d) { return b.dim() == null || b.dim() != dimension ? d.normalize() : b.lead.at(carriage.train.graph).subtract(b.trail.at(carriage.train.graph)).normalize(); }
    /** the built direction to where it leads now */
    private void turn(Vec3d d) {
        d = d.scale(-1);
        double l = d.length();
        if (l < 1e-6 || contraption == null) return;
        EnumFacing f = body().along;
        yaw = (float) MathHelper.wrapDegrees(Math.toDegrees(MathHelper.atan2(-d.z, d.x)) - Math.toDegrees(MathHelper.atan2(-f.getZOffset(), f.getXOffset())));
        pitch = (float) Math.toDegrees(Math.asin(MathHelper.clamp(d.y / l, -1, 1)));
        if (Math.abs(yaw - Math.round(yaw / 90) * 90) < 1e-3) yaw = Math.round(yaw / 90) * 90;
        if (Math.abs(pitch) < 1e-3) pitch = 0;
        boolean x = f.getAxis() == EnumFacing.Axis.X;
        rot = Rot.of(EnumFacing.Axis.Y, yaw).after(Rot.of(x ? EnumFacing.Axis.Z : EnumFacing.Axis.X, pitch * f.getAxisDirection().getOffset() * (x ? 1 : -1)));
    }
    @Override public Placing placing() { return new Placing(new BlockPos(Math.round(at.x), Math.round(at.y), Math.round(at.z)), EnumFacing.Axis.Y, yaw); }
    @Override public Rot rot(float partial) {
        if (partial >= 1 || lookBefore == null) return rot;
        // between two ticks the angles go on evenly
        float y = yawBefore + MathHelper.wrapDegrees(yaw - yawBefore) * partial, p = pitchBefore + (pitch - pitchBefore) * partial;
        EnumFacing f = body().along;
        boolean x = f.getAxis() == EnumFacing.Axis.X;
        return Rot.of(EnumFacing.Axis.Y, y).after(Rot.of(x ? EnumFacing.Axis.Z : EnumFacing.Axis.X, p * f.getAxisDirection().getOffset() * (x ? 1 : -1)));
    }
    private float yawBefore, pitchBefore;
    @Nullable private Vec3d lookBefore;

    void cut(int min, int max) {
        Body b = body();
        if (b.min == min && b.max == max) return;
        b.min = min;
        b.max = max;
        b.version++;
        told = null;
    }

    @Override
    protected void advance() {
        yawBefore = yaw;
        pitchBefore = pitch;
        lookBefore = look;
        if (world.isRemote) { follow(); return; }
        if (carriage == null || carriage.train == null || Train.of(world, train) != carriage.train || carriage.partOf(this) == null) { setDead(); return; }
        at = goal;
        turn(look);
        if (contraption == carriage.body) carriage.stalled = contraption.stalled;
        strike();
        ring();
        tell();
    }
    @Override protected boolean againInPlace(MovingContext c) { return false; }

    private void tell() {
        if (ticksExisted % EVERY != 0) return;
        NBTTagCompound t = state();
        if (t.equals(told)) return;
        told = t;
        for (EntityPlayer p : ((WorldServer) world).getEntityTracker().getTrackingPlayers(this)) CreateNet.toPlayer(p, "carriage", t);
    }
    private NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("E", getEntityId());
        t.setTag("P", RailMath.write(at));
        t.setTag("D", RailMath.write(look));
        t.setTag("A", RailMath.write(wheelsA));
        t.setTag("B", RailMath.write(wheelsB));
        t.setInteger("Min", body().min);
        t.setInteger("Max", body().max);
        t.setByte("F", (byte) ((carriage != null && carriage.train.derailed ? 1 : 0) | (carriage != null && carriage.train.runtime.schedule != null ? 2 : 0)));
        return t;
    }
    static void install() {
        CreateNet.onClient("carriage", (p, t) -> { Entity e = p.world.getEntityByID(t.getInteger("E")); if (e instanceof EntityCarriage && ((EntityCarriage) e).contraption != null) ((EntityCarriage) e).heard(t); });
    }
    private void heard(NBTTagCompound t) {
        steps = EVERY;
        coast = 4;
        goal = RailMath.read(t.getTagList("P", 6));
        Vec3d d = RailMath.read(t.getTagList("D", 6));
        if (goal.squareDistanceTo(at) > 64) { look = d; put(goal); turn(look); rotBefore = rot; yawBefore = yaw; pitchBefore = pitch; }
        by = goal.subtract(at).scale(1. / steps);
        lookBy = d.subtract(look).scale(1. / steps);
        axlesGoal = new Vec3d[]{RailMath.read(t.getTagList("A", 6)), RailMath.read(t.getTagList("B", 6))};
        int f = t.getByte("F");
        derailed = (f & 1) != 0;
        scheduled = (f & 2) != 0;
        cut(t.getInteger("Min"), t.getInteger("Max"));
    }
    private void follow() {
        SEEN.put(train + "/" + index, this);
        // a late message: on as before for a moment
        if (steps > 0 || coast-- > 0) {
            at = at.add(by);
            if (steps > 0) { look = look.add(lookBy); steps--; if (steps == 0) at = goal; }
        } else by = Vec3d.ZERO;
        turn(look);
        axlesBefore = axles;
        axles = new Vec3d[]{ease(axles[0], axlesGoal[0]), ease(axles[1], axlesGoal[1])};
        rollBefore = roll;
        double way = at.subtract(before).dotProduct(look.normalize());
        roll += way;
        CreateMod.proxy.carriageTick(this, way);
    }
    private static Vec3d ease(Vec3d a, Vec3d b) { return a.lengthSquared() < 1e-6 ? b : a.add(b.subtract(a).scale(.5)); }

    /** what lies below the rails at one of its blocks; null = no rails */
    @Nullable
    public java.util.Map<BlockPos, Float> belowRails(BlockPos local, EnumFacing looks) {
        if (carriage == null || carriage.train.graph == null) return null;
        EnumFacing ahead = body().along.getOpposite(), right = ahead.rotateY();
        double side = local.getX() * right.getXOffset() + local.getZ() * right.getZOffset();
        java.util.Map<BlockPos, Float> l = RailPaver.below(carriage.train.graph, carriage.bogeys().get(0).trail, body().along(local) + (looks == ahead ? 1 : 0), 2, side, world.provider.getDimension());
        l.replaceAll((k, y) -> y + local.getY());
        return l;
    }

    /** hurts whom it runs over */
    private void strike() {
        if (!CreateConfig.trainsHurt || quiet-- > 0) return;
        Vec3d go = at.subtract(before);
        if (go.length() <= .35) return;
        for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(.5), e -> !e.isRiding() && e.isEntityAlive() && !(e instanceof EntityPlayer && (((EntityPlayer) e).isCreative() || ((EntityPlayer) e).isSpectator())))) {
            AxisAlignedBB b = e.getEntityBoundingBox();
            // who stands in it goes along
            if (ContraptionCollider.meets(this, new AxisAlignedBB(e.posX - .1, b.minY - .4, e.posZ - .1, e.posX + .1, b.minY - .02, e.posZ + .1))) continue;
            if (!ContraptionCollider.meets(this, new AxisAlignedBB(b.minX, b.minY + .1, b.minZ, b.maxX, b.maxY, b.maxZ).expand(-go.x, 0, -go.z))) continue;
            double n = go.subtract(e instanceof EntityPlayer ? Vec3d.ZERO : new Vec3d(e.motionX, e.motionY, e.motionZ)).length();
            if (e instanceof net.minecraft.entity.monster.IMob) n *= 2;
            if (e.attackEntityFrom(new DamageSource("create.run_over").setDamageBypassesArmor(), (float) (n * 16))) { e.addVelocity(go.x, .3, go.z); e.velocityChanged = true; if (!e.isEntityAlive()) for (net.minecraft.entity.Entity r : getPassengers()) if (r instanceof EntityPlayer && TrainControls.drives((EntityPlayer) r)) com.electrifiedded.create.AllAwards.give((EntityPlayer) r, "train_roadkill"); }
        }
    }
    private void ring() {
        Train t = carriage.train;
        if (t.navigation.announce && Math.abs(t.navigation.distance) < 60 && index == (t.speed < 0 ? t.carriages.size() - 1 : 0)) {
            t.navigation.announce = false;
            ringBack = t.speed < 0;
            Integer from = null;
            for (int k = 0, n = t.carriages.size(); k < n && from == null; k++) { Body b = t.carriages.get(ringBack ? n - 1 - k : k).body; if (!b.bells.isEmpty()) from = b.bellsFrom + (ringBack ? b.bells.lastKey() : b.bells.firstKey()); }
            ringing = from != null;
            if (ringing) bells = from;
        }
        if (!ringing || ticksExisted % 2 == 0) return;
        boolean more = false;
        for (Carriage c : t.carriages) {
            Body b = c.body;
            if (b.bells.isEmpty()) continue;
            int k = bells - b.bellsFrom;
            EntityCarriage e = c.entity();
            if (e != null) for (BlockPos p : b.bells.getOrDefault(k, Collections.emptyList())) TrainSounds.play(e, b.blocks.get(p));
            more |= ringBack ? k > b.bells.firstKey() : k < b.bells.lastKey();
        }
        ringing = more;
        bells += ringBack ? -1 : 1;
    }

    // ---- riders and saving ----

    @Override protected void onStalled() { if (carriage != null) carriage.stalled = contraption.stalled; }
    @Override public boolean writeToNBTOptional(NBTTagCompound t) { return false; }
    @Override public boolean writeToNBTAtomically(NBTTagCompound t) { return false; }
    /** a player who leaves the game takes the vehicle along in 1.12, with all who ride it: not a train */
    @Override public <T extends Entity> Collection<T> getRecursivePassengersByType(Class<T> k) { return k == EntityPlayerMP.class ? Collections.emptyList() : super.getRecursivePassengersByType(k); }
    @Override public void onRemovedFromWorld() { super.onRemovedFromWorld(); away = true; }
    @Override public boolean drawsTile(BlockPos p) { MovedBlock b = contraption.blocks.get(p); return b == null || !(b.state.getBlock() instanceof BlockBogey); }
    void relocated() { quiet = 10; told = null; }

    @Override
    protected void writeMore(NBTTagCompound t) { t.setUniqueId("TrainId", train); t.setInteger("CarriageIndex", index); t.setTag("State", state()); if (carriage != null) t.setString("TrainName", carriage.train.name); }
    @Override
    protected void readMore(NBTTagCompound t) {
        train = t.getUniqueId("TrainId");
        index = t.getInteger("CarriageIndex");
        title = t.getString("TrainName");
        NBTTagCompound s = t.getCompoundTag("State");
        goal = at;
        look = RailMath.read(s.getTagList("D", 6));
        turn(look);
        yawBefore = yaw;
        pitchBefore = pitch;
        axles = axlesBefore = axlesGoal = new Vec3d[]{RailMath.read(s.getTagList("A", 6)), RailMath.read(s.getTagList("B", 6))};
        derailed = (s.getByte("F") & 1) != 0;
        scheduled = (s.getByte("F") & 2) != 0;
    }
}
