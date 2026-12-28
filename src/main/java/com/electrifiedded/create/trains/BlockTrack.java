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
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;
import java.util.function.Function;

/** Rails. One block would have more states than 1.12 can store, so there are three: plain, with bends (a tile), and at a portal. */
public class BlockTrack extends ModernBlock implements IRail, IWrenchable {
    public static final PropertyEnum<RailShape> SHAPE = PropertyEnum.create("shape", RailShape.class);
    public static BlockTrack PLAIN, TURN, PORTAL;
    private final int kind;
    private static final AxisAlignedBB FLAT = box(0, 0, 0, 16, 2, 16);

    BlockTrack(int kind) {
        super(ModernSpec.of(net.minecraft.block.material.Material.ROCK, net.minecraft.block.SoundType.METAL).strength(.8f, .8f).tool("pickaxe", 0).noOcclusion(), SHAPE);
        derived(SHAPE);
        this.kind = kind;
        if (kind == 1) looksAround();
        shape(s -> boxOf(s.getValue(SHAPE)));
        collision(s -> s.getValue(SHAPE).slope() ? NULL_AABB : FLAT);
        setDefaultState(getDefaultState().withProperty(SHAPE, kind == 2 ? RailShape.TN : RailShape.ZO));
    }
    private static AxisAlignedBB boxOf(RailShape s) {
        switch (s) {
            case XO: case TE: case TW: return box(0, 0, -14, 16, 4, 30);
            case ZO: case TN: case TS: return box(-14, 0, 0, 30, 4, 16);
            case AN: case AS: return box(-14, 0, 0, 30, 16, 16);
            case AE: case AW: return box(0, 0, -14, 16, 16, 30);
            default: return box(-8, 0, -8, 24, 4, 24);
        }
    }
    private static final RailShape[] ALL = RailShape.values();
    private static final int PLAINS = RailShape.TN.ordinal();
    @Override public int getMetaFromState(IBlockState s) { return s.getValue(SHAPE).ordinal() % PLAINS; }
    @Override public IBlockState getStateFromMeta(int m) { return getDefaultState().withProperty(SHAPE, kind == 2 ? ALL[PLAINS + (m & 3)] : ALL[Math.min(m, PLAINS - 1)]); }
    /** the state of a shape; bends = with a tile for them */
    public static IBlockState of(RailShape s, boolean bends) { return (s.portal() ? PORTAL : bends ? TURN : PLAIN).getDefaultState().withProperty(SHAPE, s); }
    public static boolean is(IBlockState s) { return s.getBlock() instanceof BlockTrack; }
    @Nullable public static Tile at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? (Tile) t : null; }

    @Override public boolean hasTileEntity(IBlockState s) { return kind > 0; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return kind > 0 ? new Tile() : null; }
    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(PLAIN); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult h, World w, BlockPos p, EntityPlayer e) { return new ItemStack(PLAIN); }
    @Override public net.minecraft.block.material.EnumPushReaction getPushReaction(IBlockState s) { return net.minecraft.block.material.EnumPushReaction.BLOCK; }
    @Override public net.minecraft.pathfinding.PathNodeType getAiPathNodeType(IBlockState s, IBlockAccess w, BlockPos p) { return net.minecraft.pathfinding.PathNodeType.RAIL; }
    @Override public boolean canPlaceBlockAt(World w, BlockPos p) { return super.canPlaceBlockAt(w, p) && !is(w.getBlockState(p.down())); }
    @Override public IBlockState withRotation(IBlockState s, Rotation r) { return of(s.getValue(SHAPE).rotate(r), kind == 1); }
    @Override public IBlockState withMirror(IBlockState s, Mirror m) { return of(s.getValue(SHAPE).mirror(m), kind == 1); }

    // ---- rails ----

    @Override public RailShape railShape(IBlockAccess w, BlockPos p, IBlockState s) { return s.getValue(SHAPE); }
    @Override public int railLift(IBlockAccess w, BlockPos p, Vec3d end) { Tile t = at(w, p); return t == null ? 0 : t.liftAt(end); }
    @Override public Collection<Curve> railCurves(IBlockAccess w, BlockPos p) { Tile t = at(w, p); return t == null ? Collections.emptyList() : t.curves.values(); }
    @Override public Twin railTwin(IBlockAccess w, BlockPos p) { Tile t = at(w, p); return t == null ? null : t.twin; }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        Vec3d look = RailMath.flat(e.getLookVec());
        if (look.lengthSquared() < 1e-6) look = Vec3d.fromPitchYaw(0, e.rotationYaw);
        look = look.normalize();
        RailShape best = RailShape.ZO;
        double d = 1e9;
        for (RailShape s : ALL) {
            if (s.junction() || s.portal()) continue;
            Vec3d a = s.axes.get(0);
            double q = Math.min(a.squareDistanceTo(look), a.normalize().scale(-1).squareDistanceTo(look));
            if (q <= d) { d = q; best = s; }
        }
        if (best == RailShape.XO || best == RailShape.ZO) for (boolean back : new boolean[]{true, false}) {
            EnumFacing f = best == RailShape.XO ? back ? EnumFacing.WEST : EnumFacing.EAST : back ? EnumFacing.NORTH : EnumFacing.SOUTH;
            BlockPos o = p.offset(f);
            if (w.isSideSolid(o, EnumFacing.UP) && !w.isSideSolid(o.up(), EnumFacing.DOWN)) { best = f == EnumFacing.WEST ? RailShape.AW : f == EnumFacing.EAST ? RailShape.AE : f == EnumFacing.NORTH ? RailShape.AN : RailShape.AS; break; }
        }
        return of(best, false);
    }
    @Override public void onBlockAdded(World w, BlockPos p, IBlockState s) { super.onBlockAdded(w, p, s); w.scheduleUpdate(p, this, 1); }
    @Override
    public void updateTick(World w, BlockPos p, IBlockState s, Random r) {
        if (w.isRemote) return;
        Railways q = Railways.of(w);
        if (q != null) q.railAdded(w, p);
        Tile t = at(w, p);
        if (t != null) t.untilt();
        if (kind < 2) toPortal(w, p, s);
    }
    /** another shape in the same place */
    static void change(World w, BlockPos p, IBlockState to) {
        IBlockState was = w.getBlockState(p);
        if (was == to) return;
        Railways q = was.getBlock() == to.getBlock() ? Railways.of(w) : null;
        List<RailSpot.Found> ends = q == null ? null : IRail.ends(w, p, was, false, null);
        w.setBlockState(p, to, 3);
        if (q != null) { q.railGone(w, p, ends); w.scheduleUpdate(p, to.getBlock(), 1); }
    }
    @Override
    public void breakBlock(World w, BlockPos p, IBlockState s) {
        IBlockState now = w.getBlockState(p);
        boolean same = is(now) && now.getValue(SHAPE) == s.getValue(SHAPE);
        Tile t = at(w, p);
        List<RailSpot.Found> ends = same ? null : IRail.ends(w, p, s, false, null);
        if (t != null) { t.silent |= is(now); if (!is(now) || now.getBlock() == PLAIN) t.gone(); }
        Railways q = same ? null : Railways.of(w);
        if (q != null) q.railGone(w, p, ends);
        super.breakBlock(w, p, s);
    }
    @Override
    public boolean removedByPlayer(IBlockState s, World w, BlockPos p, EntityPlayer e, boolean harvest) {
        Tile t = at(w, p);
        if (t != null && e.isCreative()) t.silent = true;
        return super.removedByPlayer(s, w, p, e, harvest);
    }
    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        super.neighborChanged(s, w, p, b, from);
        EnumFacing f = s.getValue(SHAPE).portalSide();
        if (f != null && !w.isRemote && w.getBlockState(p.offset(f)).getBlock() != Blocks.PORTAL) w.setBlockToAir(p);
    }
    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand h, EnumFacing f, float hx, float hy, float hz) { return Station.railClicked(w, p, s, e, h); }
    @Override public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) { return false; }
    @Override
    public void sneakWrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) {
        Tile t = at(w, p);
        if (t != null && !w.isRemote && !e.isCreative()) {
            t.silent = true;
            for (Curve c : t.curves.values()) { ItemHandlerHelper.giveItemToPlayer(e, new ItemStack(PLAIN, c.cost())); if (c.girder) ItemHandlerHelper.giveItemToPlayer(e, new ItemStack(AllContent.GIRDER, c.cost() * 2)); }
        }
        com.electrifiedded.archaiclib.modern.wrench.WrenchItem.pickUp(w, p, s, e);
    }

    // ---- through a nether portal ----

    private static void toPortal(World w, BlockPos p, IBlockState s) {
        RailShape a = s.getValue(SHAPE);
        if (a != RailShape.XO && a != RailShape.ZO || w.getMinecraftServer() == null) return;
        boolean pop = false;
        String fail = null;
        BlockPos at = null;
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            if ((f.getAxis() == EnumFacing.Axis.X) != (a == RailShape.XO)) continue;
            IBlockState g = w.getBlockState(p.offset(f));
            if (g.getBlock() != Blocks.PORTAL || g.getValue(net.minecraft.block.BlockPortal.AXIS) == f.getAxis()) continue;
            pop = true;
            int dim = w.provider.getDimension() == -1 ? 0 : -1;
            WorldServer o = w.getMinecraftServer().getWorld(dim);
            BlockPos q = o == null ? null : exit((WorldServer) w, p.offset(f), o);
            if (q == null) { fail = "missing"; continue; }
            // the same side of the other portal, as low in it as this one
            EnumFacing.Axis across = o.getBlockState(q).getValue(net.minecraft.block.BlockPortal.AXIS) == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
            EnumFacing out = EnumFacing.getFacingFromAxis(f.getOpposite().getAxisDirection(), across);
            at = q.offset(out);
            if (!o.getBlockState(at).getBlock().isReplaceable(o, at)) { at = q.offset(out.getOpposite()); out = out.getOpposite(); }
            if (!o.getBlockState(at).getBlock().isReplaceable(o, at)) { fail = "blocked"; continue; }
            change(w, p, of(RailShape.portal(f), true));
            Tile t = at(w, p);
            o.setBlockState(at, of(RailShape.portal(out.getOpposite()), true), 3);
            Tile u = at(o, at);
            if (t != null && u != null) { t.twin = new Twin(dim, at); u.twin = new Twin(w.provider.getDimension(), p); t.markDirty(); u.markDirty(); }
            pop = false;
            break;
        }
        if (!pop) return;
        w.destroyBlock(p, true);
        EntityPlayer e = fail == null ? null : w.getClosestPlayer(p.getX(), p.getY(), p.getZ(), 10, false);
        if (e == null) return;
        ITextComponent c = new TextComponentString("<!> ").appendSibling(new TextComponentTranslation("create.portal_track.failed"));
        c.getStyle().setColor(TextFormatting.GOLD);
        e.sendMessage(c);
        c = new TextComponentString(" - ").appendSibling(at != null && fail.equals("blocked") ? new TextComponentTranslation("create.portal_track.blocked", at.getX(), at.getY(), at.getZ()) : new TextComponentTranslation("create.portal_track." + fail));
        c.getStyle().setColor(TextFormatting.GRAY);
        e.sendMessage(c);
    }
    /** the lowest portal block at the other end; a portal is made if there is none */
    @Nullable
    private static BlockPos exit(WorldServer from, BlockPos portal, WorldServer to) {
        double k = from.provider.getMovementFactor() / to.provider.getMovementFactor();
        double x = MathHelper.clamp(portal.getX() * k, -29999872, 29999872) + .5, z = MathHelper.clamp(portal.getZ() * k, -29999872, 29999872) + .5;
        // the game looks for portals with an entity
        net.minecraft.entity.item.EntityMinecartEmpty e = new net.minecraft.entity.item.EntityMinecartEmpty(to, x, portal.getY(), z);
        if (!to.getDefaultTeleporter().placeInExistingPortal(probe(from, portal, e), 0)) { to.getDefaultTeleporter().makePortal(e); if (!to.getDefaultTeleporter().placeInExistingPortal(probe(from, portal, e), 0)) return null; }
        BlockPos at = new BlockPos(e), best = null;
        for (BlockPos q : BlockPos.getAllInBox(at.add(-3, -3, -3), at.add(3, 3, 3))) if (to.getBlockState(q).getBlock() == Blocks.PORTAL && (best == null || q.distanceSq(at) < best.distanceSq(at))) best = q.toImmutable();
        if (best == null) return null;
        int up = 0;
        while (from.getBlockState(portal.down(up + 1)).getBlock() == Blocks.PORTAL) up++;
        while (to.getBlockState(best.down()).getBlock() == Blocks.PORTAL) best = best.down();
        for (; up > 0 && to.getBlockState(best.up()).getBlock() == Blocks.PORTAL; up--) best = best.up();
        return best;
    }
    private static Entity probe(World from, BlockPos portal, Entity e) {
        net.minecraft.block.state.pattern.BlockPattern.PatternHelper h = Blocks.PORTAL.createPatternHelper(from, portal);
        com.electrifiedded.archaiclib.modern.entity.PortalProbe.set(e, new Vec3d(.5, .5, 0), h.getForwards());
        return e;
    }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState s, World w, BlockPos p, Random r) {
        if (kind == 2) w.spawnParticle(EnumParticleTypes.PORTAL, p.getX() - .125 + r.nextFloat() * 1.25, p.getY() + .25, p.getZ() - .125 + r.nextFloat() * 1.25, 0, .1, 0);
    }

    // ---- bends ----

    public static final class Tile extends TileModern {
        public final Map<BlockPos, Curve> curves = new LinkedHashMap<>();
        @Nullable Twin twin;
        /** degrees that the rail in this block is tilted, when a slope goes on through it */
        @Nullable public Double tilt;
        private final List<Vec3d> oldEnds = new ArrayList<>();
        private final List<Integer> oldLifts = new ArrayList<>();
        boolean silent;
        private int age;

        int liftAt(Vec3d end) {
            if (tilt == null) return 0;
            for (Curve c : curves.values()) if (Curve.sameEnd(c.starts[0], end)) return c.liftAt(end);
            for (int i = 0; i < oldEnds.size(); i++) if (Curve.sameEnd(oldEnds.get(i), end)) return oldLifts.get(i);
            return 0;
        }
        private static void turnOn(World w, BlockPos p) { IBlockState s = w.getBlockState(p); if (s.getBlock() == PLAIN) w.setBlockState(p, of(s.getValue(SHAPE), true), 3); }

        public void add(Curve c) {
            if (c.is(curves.get(c.target()))) return;
            curves.put(c.target(), c);
            world.scheduleUpdate(pos, getBlockType(), 1);
            sync();
            if (c.primary) under(c, false);
        }
        void remove(BlockPos target) {
            if (tilt != null) { oldEnds.clear(); oldLifts.clear(); for (Curve c : curves.values()) { oldEnds.add(c.starts[0]); oldLifts.add(c.lift[0]); } }
            Curve c = curves.remove(target);
            sync();
            if (c != null) under(c, true);
            IBlockState s = world.getBlockState(pos);
            if (curves.isEmpty() && s.getBlock() == TURN) world.setBlockState(pos, of(s.getValue(SHAPE), false), 3);
            else if (is(s)) world.scheduleUpdate(pos, s.getBlock(), 1);
        }
        private void detach(boolean drop) {
            for (Curve c : new ArrayList<>(curves.values())) {
                Tile t = at(world, c.target());
                if (t != null) t.remove(pos);
                if (!drop) continue;
                Vec3d v = c.at(.5);
                if (!silent) { InventoryHelper.spawnItemStack(world, v.x, v.y, v.z, new ItemStack(PLAIN, c.cost())); if (c.girder) InventoryHelper.spawnItemStack(world, v.x, v.y, v.z, new ItemStack(AllContent.GIRDER, c.cost() * 2)); }
                for (int i = 0; i <= c.segments(); i += 2) { Vec3d q = c.at(c.t(i)); ((WorldServer) world).spawnParticle(EnumParticleTypes.BLOCK_CRACK, q.x, q.y, q.z, 4, .3, .1, .3, 0, Block.getStateId(PLAIN.getDefaultState())); }
            }
        }
        /** the block is going */
        void gone() {
            if (world.isRemote) return;
            detach(true);
            for (Curve c : curves.values()) under(c, true);
            Twin t = twin;
            twin = null;
            World o = t == null ? null : net.minecraftforge.common.DimensionManager.getWorld(t.dim);
            if (o != null && is(o.getBlockState(t.pos))) o.setBlockToAir(t.pos);
        }
        /** after a schematic was built */
        public void check() {
            if (world.isRemote) return;
            for (Curve c : new ArrayList<>(curves.values())) {
                BlockPos k = c.target();
                if (!pos.equals(c.ends[0])) { curves.remove(k); continue; }
                IBlockState s = world.getBlockState(k);
                if (s.getBlock() == PLAIN) for (Vec3d a : s.getValue(SHAPE).axes) { Vec3d v = a.normalize(), e = c.axes[1].normalize(); if (Math.abs(v.dotProduct(e)) > 1 - 1e-3) { turnOn(world, k); break; } }
                Tile t = at(world, k);
                if (t != null && !t.curves.containsKey(pos)) { t.add(c.other()); t.tilt(); }
            }
            world.scheduleUpdate(pos, getBlockType(), 1);
        }

        /** two slopes that go on through a flat rail: it is tilted between them */
        public void tilt() {
            if (tilt != null || twin != null || curves.size() != 2) return;
            RailShape s = world.getBlockState(pos).getValue(SHAPE);
            if (s.junction() || s.slope()) return;
            Iterator<Curve> i = curves.values().iterator();
            Curve lo = i.next(), hi = i.next();
            if (lo.starts[0].y == lo.starts[1].y || hi.starts[0].y == hi.starts[1].y || lo.axes[0].normalize().dotProduct(hi.axes[0].normalize()) > -1 + 1 / 64.) return;
            if (lo.starts[1].y > hi.starts[1].y) { Curve c = lo; lo = hi; hi = c; }
            if (lo.starts[1].y > lo.starts[0].y || hi.starts[1].y < hi.starts[0].y) return;
            List<RailSpot.Found> ends = IRail.ends(world, pos, false, null);
            Curve[] both = {lo.copy(), hi.copy()};
            // the other ends forget it for a moment, without a change of their block
            for (Curve c : both) { Tile t = at(world, c.target()); if (t != null) t.curves.remove(pos); }
            curves.clear();
            Railways r = Railways.of(world);
            if (r != null) r.railGone(world, pos, ends);
            Vec3d a = both[0].axes[0];
            double wide = Math.abs(a.x) > 1e-6 && Math.abs(a.z) > 1e-6 ? Math.sqrt(2) : 1;
            double m = (both[1].starts[1].y - both[0].starts[1].y) / (both[0].length() + both[1].length());
            Vec3d d = both[1].starts[0].subtract(both[0].starts[0]);
            tilt = Math.toDegrees(MathHelper.atan2(m, 1)) * (d.dotProduct(new Vec3d(1, 0, 2).normalize()) <= 0 ? -1 : 1);
            both[1].starts[0] = both[0].starts[0].add(d.normalize().add(0, MathHelper.clamp(m, 0, 1 - 1 / 512.), 0).normalize().scale(wide));
            both[1].lift[0] = MathHelper.clamp((int) (m * wide * 16), 0, 15);
            both[0].lift[0] = 0;
            for (int k = 0; k < 2; k++) {
                Curve c = both[k];
                c.axes[0] = c.axes[0].add(0, k == 0 ? -m : m, 0).normalize();
                c.moved();
                turnOn(world, c.target());
                Tile t = at(world, c.target());
                if (t == null) continue;
                add(c);
                t.add(c.other());
            }
        }
        /** a bend without what joins it to a slope */
        public static Curve level(Curve c) { return flat(flat(c).other()).other(); }
        private static Curve flat(Curve c) {
            c = c.copy();
            c.lift[0] = 0;
            c.starts[0] = new RailSpot(c.starts[0], 0).at();
            c.axes[0] = RailMath.flat(c.axes[0]).normalize();
            c.moved();
            return c;
        }
        /** one of the slopes is gone */
        void untilt() {
            if (tilt == null || curves.size() == 2 || oldEnds.isEmpty()) return;
            List<RailSpot.Found> ends = IRail.ends(world, pos, false, null);
            List<Curve> l = new ArrayList<>();
            for (Curve c : curves.values()) { Tile t = at(world, c.target()); if (t != null && t.curves.remove(pos) != null) l.add(flat(c)); }
            Railways r = Railways.of(world);
            if (r != null) r.railGone(world, pos, ends);
            curves.clear();
            tilt = null;
            oldEnds.clear();
            oldLifts.clear();
            for (Curve c : l) { add(c); turnOn(world, c.target()); Tile t = at(world, c.target()); if (t != null) t.add(c.other()); }
            sync();
            if (r != null) r.railAdded(world, pos);
        }

        /** blocks that let nobody stand in the way of a bend */
        private void under(Curve c, boolean remove) {
            if (world.isRemote) return;
            for (Map.Entry<BlockPos, Double> e : c.under().entrySet()) {
                BlockPos q = c.ends[0].add(e.getKey().getX(), MathHelper.floor(e.getValue()) + 1, e.getKey().getZ());
                if (!world.isBlockLoaded(q)) continue;
                IBlockState s = world.getBlockState(q);
                boolean there = s.getBlock() == AllTrains.FAKE_TRACK;
                if (remove) { if (there) world.setBlockToAir(q); continue; }
                if (there) { if (s.getValue(Fake.AGE) != 0) world.setBlockState(q, AllTrains.FAKE_TRACK.getDefaultState(), 4); }
                else if (!s.getMaterial().isLiquid() && s.getBlock().isReplaceable(world, q)) world.setBlockState(q, AllTrains.FAKE_TRACK.getDefaultState(), 2);
            }
        }
        @Override protected void serverTick() { if (tilt != null && curves.size() < 2) untilt(); if (++age % 100 == 0) for (Curve c : new ArrayList<>(curves.values())) if (c.primary) under(c, false); }
        /** changes when the bends do */
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) @Override public AxisAlignedBB getRenderBoundingBox() { AxisAlignedBB b = new AxisAlignedBB(pos); for (Curve c : curves.values()) if (c.primary) b = b.union(c.bounds()); return b; }
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT) @Override public double getMaxRenderDistanceSquared() { return 192 * 192; }

        /** saved data seen in a mirror */
        static void mirror(NBTTagCompound t, Mirror m) {
            NBTTagList l = new NBTTagList();
            Function<Vec3d, Vec3d> dir = v -> new Vec3d(m == Mirror.FRONT_BACK ? -v.x : v.x, v.y, m == Mirror.LEFT_RIGHT ? -v.z : v.z), at = v -> dir.apply(v.subtract(.5, .5, .5)).add(.5, .5, .5);
            for (NBTBase b : t.getTagList("Connections", 10)) {
                Curve c = flat(flat(Curve.read((NBTTagCompound) b, BlockPos.ORIGIN)).other()).other();
                BlockPos k = com.electrifiedded.archaiclib.modern.build.Schematic.turn(c.ends[1], m, Rotation.NONE);
                l.appendTag(new Curve(new BlockPos[]{c.ends[0], k}, new Vec3d[]{new RailSpot(at.apply(c.starts[0]), 0).at(), new RailSpot(at.apply(c.starts[1]), 0).at()}, new Vec3d[]{dir.apply(c.axes[0]), dir.apply(c.axes[1])}, new Vec3d[]{dir.apply(c.normals[0]), dir.apply(c.normals[1])}, c.primary, c.girder).write(BlockPos.ORIGIN));
            }
            t.setTag("Connections", l);
            t.removeTag("Smoothing");
        }
        /** turned with a schematic */
        void transform(com.electrifiedded.archaiclib.modern.contraption.Placing to) {
            List<Curve> l = new ArrayList<>();
            for (Curve c : curves.values()) { Curve o = flat(flat(c).other()).other(); l.add(o); }
            curves.clear();
            tilt = null;
            if (to.axis != EnumFacing.Axis.Y) return;
            Vec3d zero = to.apply(Vec3d.ZERO), m = new Vec3d(pos).add(.5, .5, .5);
            Function<Vec3d, Vec3d> dir = v -> to.apply(v).subtract(zero);
            for (Curve c : l) {
                // it was read as if it had always stood here
                Vec3d far = dir.apply(new Vec3d(c.ends[1].subtract(c.ends[0])));
                BlockPos k = pos.add(Math.round(far.x), Math.round(far.y), Math.round(far.z));
                Vec3d a = dir.apply(c.starts[0].subtract(m)).add(m), b = dir.apply(c.starts[1].subtract(c.starts[0])).add(a);
                Curve n = new Curve(new BlockPos[]{pos, k}, new Vec3d[]{new RailSpot(a, 0).at(), new RailSpot(b, 0).at()}, new Vec3d[]{dir.apply(c.axes[0]), dir.apply(c.axes[1])}, new Vec3d[]{dir.apply(c.normals[0]), dir.apply(c.normals[1])}, c.primary, c.girder);
                curves.put(k, n);
            }
            markDirty();
        }

        @Override protected Object look() { return tilt; }
        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            NBTTagList l = new NBTTagList();
            for (Curve c : curves.values()) l.appendTag(c.write(pos));
            t.setTag("Connections", l);
            if (tilt != null) t.setDouble("Smoothing", tilt);
            if (twin != null) { t.setLong("Twin", twin.pos.toLong()); t.setInteger("TwinDim", twin.dim); }
            return super.writeToNBT(t);
        }
        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            curves.clear();
            for (NBTBase b : t.getTagList("Connections", 10)) { Curve c = Curve.read((NBTTagCompound) b, pos); curves.put(c.target(), c); }
            tilt = t.hasKey("Smoothing") ? t.getDouble("Smoothing") : null;
            twin = t.hasKey("Twin") ? new Twin(t.getInteger("TwinDim"), BlockPos.fromLong(t.getLong("Twin"))) : null;
        }
    }

    /** air where a bend is */
    public static final class Fake extends ModernBlock {
        static final PropertyInteger AGE = PropertyInteger.create("age", 0, 3);
        Fake() { super(ModernSpec.of(net.minecraft.block.material.Material.CIRCUITS, net.minecraft.block.SoundType.METAL).strength(0).noCollision().replaceable().randomTicks(), AGE); }
        @Override public EnumBlockRenderType getRenderType(IBlockState s) { return EnumBlockRenderType.INVISIBLE; }
        @Override public RayTraceResult collisionRayTrace(IBlockState s, World w, BlockPos p, Vec3d a, Vec3d b) { return null; }
        @Override public boolean canCollideCheck(IBlockState s, boolean liquid) { return false; }
        @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Items.AIR; }
        @Override public net.minecraft.pathfinding.PathNodeType getAiPathNodeType(IBlockState s, IBlockAccess w, BlockPos p) { return net.minecraft.pathfinding.PathNodeType.DAMAGE_OTHER; }
        @Override public void randomTick(World w, BlockPos p, IBlockState s, Random r) { if (s.getValue(AGE) == 3) w.setBlockToAir(p); else w.setBlockState(p, s.cycleProperty(AGE), 4); }
    }

    public static final class ItemTrack extends ItemBlock {
        ItemTrack(Block b) { super(b); }
        /** the player held the key for long bends */
        public static final Map<UUID, Boolean> WIDE = new HashMap<>();
        public static boolean started(ItemStack s) { return s.getItem() instanceof ItemTrack && s.getSubCompound("Rail") != null; }
        static void forget(ItemStack s) { if (s.getSubCompound("Rail") != null) { s.removeSubCompound("Rail"); if (s.getTagCompound() != null && s.getTagCompound().isEmpty()) s.setTagCompound(null); } }
        @Override public boolean hasEffect(ItemStack s) { return started(s); }
        private static void say(EntityPlayer p, String k, @Nullable TextFormatting c) { ITextComponent t = new TextComponentTranslation("create.track." + k); if (c != null) t.getStyle().setColor(c); if (!p.world.isRemote) p.sendStatusMessage(t, true); }
        private static void clear(EntityPlayer p, ItemStack s) { say(p, "selection_cleared", null); forget(s); p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM, SoundCategory.BLOCKS, .75f, 1); }
        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
            ItemStack s = p.getHeldItem(h);
            if (!p.isSneaking() || !started(s)) return super.onItemRightClick(w, p, h);
            if (!w.isRemote) clear(p, s);
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand h, EnumFacing f, float x, float y, float z) {
            ItemStack s = p.getHeldItem(h);
            IBlockState b = w.getBlockState(pos);
            if (h == EnumHand.OFF_HAND) return super.onItemUse(p, w, pos, h, f, x, y, z);
            Vec3d look = p.getLookVec();
            if (!started(s)) {
                if (!is(b)) return super.onItemUse(p, w, pos, h, f, x, y, z);
                Tile t = at(w, pos);
                if (b.getValue(SHAPE).junction()) { say(p, "junction_start", TextFormatting.RED); return EnumActionResult.SUCCESS; }
                if (t != null && t.tilt != null) { say(p, "turn_start", TextFormatting.RED); return EnumActionResult.SUCCESS; }
                if (w.isRemote) return EnumActionResult.SUCCESS;
                RailShape r = b.getValue(SHAPE);
                Vec3d[] n = r.nearest(look);
                Vec3d a = n[0].scale(-n[1].x);
                NBTTagCompound c = s.getOrCreateSubCompound("Rail");
                c.setLong("Pos", pos.toLong());
                c.setTag("Axis", RailMath.write(a));
                c.setTag("Normal", RailMath.write(r.normal));
                c.setTag("End", RailMath.write(IRail.bendStart(pos, a)));
                w.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS, .75f, 1);
                return EnumActionResult.SUCCESS;
            }
            if (p.isSneaking()) { if (!w.isRemote) clear(p, s); return EnumActionResult.SUCCESS; }
            boolean wide = !w.isRemote && Boolean.TRUE.equals(WIDE.get(p.getUniqueID()));
            if (!is(b)) {
                if (!b.getBlock().isReplaceable(w, pos)) pos = pos.offset(f);
                if (!w.mayPlace(PLAIN, pos, false, f, null)) return EnumActionResult.FAIL;
                b = PLAIN.getStateForPlacement(w, pos, f, x, y, z, 0, p);
            }
            if (w.isRemote) return EnumActionResult.SUCCESS;
            TrackPlacement q = TrackPlacement.connect(w, p, pos, b, s, p.getHeldItemOffhand().getItem() == Item.getItemFromBlock(AllContent.GIRDER), wide);
            if (q.message != null) say(p, q.message, q.valid ? null : TextFormatting.RED);
            if (!q.valid) { w.playSound(null, p.getPosition(), SoundEvents.BLOCK_NOTE_BASS, SoundCategory.PLAYERS, 1, .5f); return EnumActionResult.FAIL; }
            forget(p.getHeldItemMainhand());
            net.minecraft.block.SoundType t = b.getBlock().getSoundType(b, w, pos, p);
            w.playSound(null, pos, t.getPlaceSound(), SoundCategory.BLOCKS, (t.getVolume() + 1) / 2, t.getPitch() * .8f);
            return EnumActionResult.SUCCESS;
        }
    }
}
