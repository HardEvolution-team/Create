/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.items.*;

import javax.annotation.*;

/** Portable storage and fluid interface: one in the world and one on a contraption join while they meet. */
public class BlockInterface extends ModernBlock implements IWrenchable {
    private static final AxisAlignedBB SHAPE = box(0, 0, 0, 16, 14, 16);
    private static final int MOVE = 4, TIMEOUT = 60;
    public final boolean fluids;

    public BlockInterface(ModernSpec s, boolean fluids) { super(s, ModernProps.FACING6); this.fluids = fluids; shape(b -> ModernShapes.towards(SHAPE, b.getValue(ModernProps.FACING6))); }

    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) { EnumFacing f = lookOrder(p)[0]; return getDefaultState().withProperty(ModernProps.FACING6, p.isSneaking() ? f : f.getOpposite()); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { super.neighborChanged(s, w, pos, b, from); TileEntity t = w.getTileEntity(pos); if (!w.isRemote && t instanceof Tile) ((Tile) t).look(w.isBlockPowered(pos)); }
    @Override public boolean hasComparatorInputOverride(IBlockState s) { return true; }
    @Override public int getComparatorInputOverride(IBlockState s, World w, BlockPos pos) { TileEntity t = w.getTileEntity(pos); return t instanceof Tile && ((Tile) t).joined() ? 15 : 0; }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { EnumFacing f = s.getValue(ModernProps.FACING6); return f.getAxis() != side.getAxis() && w.setBlockState(pos, s.withProperty(ModernProps.FACING6, f.rotateAround(side.getAxis())), 3); }

    public static class Tile extends TileModern {
        private int timer, alive;
        private float far;
        private boolean powered;
        @Nullable private Contraption with;
        private float out, before;

        boolean joined() { return timer >= MOVE && timer <= TIMEOUT + MOVE; }
        private boolean ready() { if (with != null && (with.entity == null || with.entity.isDead)) part(); return with != null && joined(); }
        void look(boolean on) { if (on == powered) return; powered = on; if (on) part(); sync(); }
        private void part() { with = null; world.updateComparatorOutputLevel(pos, getBlockType()); world.notifyNeighborsOfStateChange(pos, getBlockType(), false); }
        void join(Contraption c, float distance) {
            if (with == c) return;
            with = c;
            com.electrifiedded.create.AllAwards.give(this, "portable_storage_interface");
            far = Math.min(2, distance);
            timer = 6 + MOVE * 2;
            world.notifyNeighborsOfStateChange(pos, getBlockType(), false);
            sync();
        }
        private void moved() { timer = TIMEOUT + MOVE; sync(); }

        @Override
        protected void serverTick() {
            boolean was = joined();
            if (alive > 0 && --alive == 0) { part(); timer = MOVE - 1; sync(); return; }
            timer = Math.min(timer, MOVE * 2 + TIMEOUT);
            if (timer > MOVE || timer > 0 && alive == 0) {
                timer--;
                if (timer == MOVE - 1) sync();
                if (timer <= 0 || powered) part();
            }
            if (was != joined()) world.updateComparatorOutputLevel(pos, getBlockType());
        }
        @Override
        protected void clientTick() {
            if (timer > 0 && timer != MOVE) timer--;
            before = out;
            out = joined() ? 1 : timer >= TIMEOUT + MOVE ? 1 - (timer - TIMEOUT - MOVE) / (float) MOVE : timer / (float) MOVE;
        }
        /** client, on a contraption */
        void show(float now) { out = before = now; shown = true; }
        private boolean shown;
        public float extension(float partial) { return shown ? out : (float) Math.pow(before + (out - before) * partial, 2) * far / 2; }
        public boolean lit() { return shown ? out > 0 : joined(); }
        @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(2); }

        private final IItemHandler items = new IItemHandler() {
            private IItemHandler of() { return ready() ? with.storage.items() : net.minecraftforge.items.wrapper.EmptyHandler.INSTANCE; }
            @Override public int getSlots() { return of().getSlots(); }
            @Override public int getSlotLimit(int s) { return s < getSlots() ? of().getSlotLimit(s) : 0; }
            @Nonnull @Override public ItemStack getStackInSlot(int s) { return s < getSlots() ? of().getStackInSlot(s) : ItemStack.EMPTY; }
            @Nonnull @Override public ItemStack insertItem(int s, @Nonnull ItemStack i, boolean sim) { if (s >= getSlots()) return i; ItemStack r = of().insertItem(s, i, sim); if (!sim && r.getCount() != i.getCount()) moved(); return r; }
            @Nonnull @Override public ItemStack extractItem(int s, int n, boolean sim) { if (s >= getSlots()) return ItemStack.EMPTY; ItemStack r = of().extractItem(s, n, sim); if (!sim && !r.isEmpty()) moved(); return r; }
        };
        private final IFluidHandler tank = new IFluidHandler() {
            private IFluidHandler of() { return ready() ? with.storage.fluids() : net.minecraftforge.fluids.capability.templates.EmptyFluidHandler.INSTANCE; }
            @Override public IFluidTankProperties[] getTankProperties() { return of().getTankProperties(); }
            @Override public int fill(FluidStack f, boolean really) { int n = of().fill(f, really); if (n > 0 && really) moved(); return n; }
            @Nullable @Override public FluidStack drain(FluidStack f, boolean really) { FluidStack r = of().drain(f, really); if (r != null && r.amount > 0 && really) moved(); return r; }
            @Nullable @Override public FluidStack drain(int n, boolean really) { FluidStack r = of().drain(n, really); if (r != null && r.amount > 0 && really) moved(); return r; }
        };
        private Capability<?> mine() { return getBlockType() instanceof BlockInterface && ((BlockInterface) getBlockType()).fluids ? CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY : CapabilityItemHandler.ITEM_HANDLER_CAPABILITY; }
        @Override public boolean hasCapability(@Nonnull Capability<?> c, @Nullable EnumFacing f) { return c == mine() || super.hasCapability(c, f); }
        @SuppressWarnings("unchecked")
        @Override public <T> T getCapability(@Nonnull Capability<T> c, @Nullable EnumFacing f) { return c == mine() ? (T) (c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? items : tank) : super.getCapability(c, f); }

        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("Timer", timer); t.setFloat("Distance", far); t.setBoolean("Powered", powered); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); timer = t.getInteger("Timer"); far = t.getFloat("Distance"); powered = t.getBoolean("Powered"); }
    }

    /** the one on the way: stops the contraption as long as something goes through */
    static final class Moving implements MovingPart {
        private static final double REACH = 1.85;
        @Override public Vec3d reach(MovingContext c) { return new Vec3d(c.state().getValue(ModernProps.FACING6).getDirectionVec()).scale(REACH); }

        @Nullable
        private static EnumFacing looks(MovingContext c) {
            Vec3d v = c.turned(new Vec3d(c.state().getValue(ModernProps.FACING6).getDirectionVec()));
            EnumFacing f = EnumFacing.getFacingFromVector((float) v.x, (float) v.y, (float) v.z);
            return v.distanceTo(new Vec3d(f.getDirectionVec())) > .5 ? null : f;
        }
        @Nullable
        private static Tile at(MovingContext c, BlockPos p, EnumFacing f) {
            IBlockState s = c.world.isBlockLoaded(p) ? c.world.getBlockState(p) : null;
            if (s == null || s.getBlock() != c.state().getBlock() || s.getValue(ModernProps.FACING6) != f.getOpposite()) return null;
            TileEntity t = c.world.getTileEntity(p);
            return t instanceof Tile && !((Tile) t).powered ? (Tile) t : null;
        }
        @Nullable
        private static Tile find(MovingContext c, BlockPos p) {
            EnumFacing f = looks(c);
            Tile t = f == null ? null : at(c, p, f);
            return t != null || f == null ? t : at(c, p.offset(f), f);
        }

        @Override
        public void visit(MovingContext c, BlockPos p) {
            if (c.world.isRemote) return;
            Tile t = find(c, p);
            if (t == null) { c.data.removeTag("WorkingPos"); return; }
            EnumFacing f = looks(c);
            c.data.setLong("WorkingPos", t.getPos().toLong());
            double d = Math.abs(new Vec3d(t.getPos()).add(.5, .5, .5).subtract(c.position).dotProduct(new Vec3d(f.getDirectionVec())));
            t.join(c.contraption, (float) (d + REACH - 1));
        }

        @Override
        public void tick(MovingContext c) {
            if (c.world.isRemote) {
                Tile t = c.motion.lengthSquared() < 1e-6 || c.contraption.stalled ? find(c, new BlockPos(c.position)) : null;
                float[] a = c.temp instanceof float[] ? (float[]) c.temp : new float[2];
                c.temp = a;
                float to = t == null ? 0 : t.far / 2;
                a[0] = a[1];
                a[1] += MathHelper.clamp(to - a[1], -.25f, .25f);
                return;
            }
            if (!c.data.hasKey("WorkingPos")) { c.stall = false; return; }
            BlockPos p = BlockPos.fromLong(c.data.getLong("WorkingPos"));
            Vec3d to = new Vec3d(p).add(.5, .5, .5);
            // the nearest point of its way
            if (!c.stall && c.position.distanceTo(to) < to.distanceTo(c.position.add(c.motion))) c.stall = true;
            EnumFacing f = looks(c);
            Tile t = f == null ? null : at(c, p, f);
            if (t == null) { stop(c); return; }
            if (t.with == null) t.join(c.contraption, t.far);
            t.alive = 2;
            if (c.stall && t.timer <= MOVE) { c.stall = false; c.data.removeTag("WorkingPos"); }
        }
        @Override public void stop(MovingContext c) { c.data.removeTag("WorkingPos"); c.stall = false; }
        @Override public void show(MovingContext c, TileEntity t, float partial) { if (t instanceof Tile) { float[] a = c.temp instanceof float[] ? (float[]) c.temp : new float[2]; ((Tile) t).show(a[0] + (a[1] - a[0]) * partial); } }
    }
}
