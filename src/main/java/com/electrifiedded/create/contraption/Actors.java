/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.world.BlockCutter;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.block.*;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.concurrent.atomic.AtomicInteger;

/** What drill, saw, plough and harvester do on a contraption. */
final class Actors {
    private Actors() {}
    private static final AtomicInteger IDS = new AtomicInteger(-0x40000000);

    /** stops the contraption until the block in its way is broken */
    abstract static class Breaker implements MovingPart {
        final PropertyEnum<EnumFacing> facing;
        final double far;
        @Nullable final DamageSource damage;
        Breaker(PropertyEnum<EnumFacing> facing, double far, @Nullable DamageSource d) { this.facing = facing; this.far = far; damage = d; }

        abstract boolean can(World w, BlockPos p, IBlockState s);
        void broken(MovingContext c, BlockPos p, IBlockState s) {}
        float pace(MovingContext c) { net.minecraft.entity.Entity e = c.contraption.entity; return MathHelper.clamp(Math.abs(c.shownRpm()) / 500, e instanceof com.electrifiedded.create.trains.EntityCarriage ? 2 : e instanceof EntityCart ? 1 : 1 / 128f, 16); }
        void remove(MovingContext c, BlockPos p) { BlockCutter.destroy(c.world, p, 1, i -> MovingPart.collect(c, i)); }

        @Override public boolean active(MovingContext c) { return !c.disabled && !c.movesAgainst(c.state().getValue(facing)); }
        @Override public Vec3d reach(MovingContext c) { return new Vec3d(c.state().getValue(facing).getDirectionVec()).scale(far); }
        @Override public Boolean clears(World w, BlockPos p, IBlockState s) { return can(w, p, s) ? Boolean.TRUE : null; }

        @Override
        public void visit(MovingContext c, BlockPos p) {
            IBlockState s = c.world.getBlockState(p);
            if (!s.isNormalCube()) hurt(c, p);
            if (c.world.isRemote || !can(c.world, p, s)) return;
            c.data.setLong("BreakingPos", p.toLong());
            c.stall = true;
        }

        void hurt(MovingContext c, BlockPos p) {
            if (this instanceof Plough && !c.world.isRemote && c.motion.length() >= .25)
                for (net.minecraft.entity.item.EntityFallingBlock e : c.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityFallingBlock.class, new AxisAlignedBB(p)))
                    if (e.getBlock() != null && e.getBlock().getBlock() instanceof net.minecraft.block.BlockAnvil) for (EntityPlayer q : c.world.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(p).grow(32))) com.electrifiedded.create.AllAwards.give(q, "anvil_plough");
            for (Entity e : c.world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(p))) {
                if (e instanceof EntityItem || e instanceof EntityGlue || MovingPart.belongs(e, c)) continue;
                if (damage != null && !c.world.isRemote) e.attackEntityFrom(damage, (float) MathHelper.clamp(6 * Math.pow(c.relativeMotion.length(), .4) + 1, 2, 10));
                if (c.world.isRemote != e instanceof EntityPlayer) continue;
                Vec3d v = c.motion.add(0, c.motion.length() / 4, 0);
                if (v.length() > 4) v = v.normalize().scale(4);
                e.motionX += v.x; e.motionY += v.y; e.motionZ += v.z;
                e.velocityChanged = true;
            }
        }

        private void quit(MovingContext c) {
            if (c.world.isRemote || !c.data.hasKey("BreakingPos")) return;
            c.world.sendBlockBreakProgress(id(c), BlockPos.fromLong(c.data.getLong("BreakingPos")), -1);
            c.data.removeTag("BreakingPos"); c.data.removeTag("Progress"); c.data.removeTag("Wait");
        }
        private static int id(MovingContext c) { if (!c.data.hasKey("BreakerId")) c.data.setInteger("BreakerId", IDS.incrementAndGet()); return c.data.getInteger("BreakerId"); }
        @Override public void stop(MovingContext c) { quit(c); c.stall = false; }

        @Override
        public void tick(MovingContext c) {
            if (c.world.isRemote) return;
            // sand comes after: look again in half a second
            if (c.data.hasKey("Falling")) {
                int n = c.data.getInteger("Falling") - 1;
                c.stall = true;
                if (n > 0) { c.data.setInteger("Falling", n); return; }
                c.data.removeTag("Falling");
                c.stall = false;
                visit(c, BlockPos.fromLong(c.data.getLong("LastPos")));
                return;
            }
            if (!c.data.hasKey("BreakingPos")) { c.stall = false; return; }
            int wait = c.data.getInteger("Wait");
            if (wait > 0) { c.data.setInteger("Wait", wait - 1); return; }
            BlockPos p = BlockPos.fromLong(c.data.getLong("BreakingPos"));
            IBlockState s = c.world.getBlockState(p);
            if (!can(c.world, p, s)) { quit(c); c.stall = false; return; }
            float hard = Math.max(.01f, s.getBlockHardness(c.world, p)), v = pace(c);
            int done = c.data.getInteger("Progress");
            done += MathHelper.clamp((int) (v / hard), 1, 10 - done);
            c.world.playSound(null, p, s.getBlock().getSoundType(s, c.world, p, null).getHitSound(), SoundCategory.NEUTRAL, .25f, 1);
            if (done < 10) {
                c.world.sendBlockBreakProgress(id(c), p, done);
                c.data.setInteger("Progress", done);
                c.data.setInteger("Wait", (int) (hard / v));
                return;
            }
            quit(c);
            c.stall = false;
            BlockPos top = p;
            while (c.world.getBlockState(top.up()).getBlock() instanceof BlockFalling) top = top.up();
            s = c.world.getBlockState(top);
            remove(c, top);
            broken(c, p, s);
            if (s.getBlock() instanceof BlockFalling) { c.data.setInteger("Falling", 10); c.data.setLong("LastPos", p.toLong()); c.stall = true; }
        }
        @Override public void show(MovingContext c, TileEntity t, float partial) { if (t instanceof TileKinetic) ((TileKinetic) t).show(active(c) ? c.shownRpm() : 0); }
    }

    static final class Drill extends Breaker {
        Drill(DamageSource d) { super(ModernProps.FACING6, .65, d); }
        @Override boolean can(World w, BlockPos p, IBlockState s) { return BlockCutter.breakable(s, s.getBlockHardness(w, p)) && s.getCollisionBoundingBox(w, p) != Block.NULL_AABB; }
    }

    static final class Saw extends Breaker {
        Saw(DamageSource d) { super(ModernProps.FACING6, .65, d); }
        @Override boolean can(World w, BlockPos p, IBlockState s) { return BlockCutter.breakable(s, s.getBlockHardness(w, p)) && BlockCutter.sawable(w, p, s); }
        @Override public void visit(MovingContext c, BlockPos p) { super.visit(c, p); if (c.turned(c.state().getValue(facing)).getAxis().isVertical() && c.data.hasKey("BreakingPos")) stop(c); }
        @Override void broken(MovingContext c, BlockPos p, IBlockState s) { if (!s.getBlock().isLeaves(s, c.world, p)) BlockCutter.fell(c.world, p, s, (q, i) -> MovingPart.collect(c, i)); }
    }

    /** breaks what is no obstacle, tills the ground, pushes everybody aside */
    static final class Plough extends Breaker {
        Plough() { super(ModernProps.FACING4, .45, null); }
        @Override boolean can(World w, BlockPos p, IBlockState s) {
            if (s.getMaterial() == net.minecraft.block.material.Material.AIR || s.getMaterial().isLiquid() || w.getBlockState(p.down()).getBlock() instanceof BlockFarmland || s.getBlock() == Blocks.PORTAL || s.getBlock() == Blocks.END_PORTAL) return false;
            return s.getCollisionBoundingBox(w, p) == Block.NULL_AABB || s.getBlock() == Blocks.SNOW_LAYER;
        }
        @Override
        public void visit(MovingContext c, BlockPos p) {
            super.visit(c, p);
            if (!c.data.hasKey("BreakingPos")) till(c, p);
        }
        /** the plants on it had to go first */
        @Override void broken(MovingContext c, BlockPos p, IBlockState s) { till(c, p); }
        private static void till(MovingContext c, BlockPos p) {
            if (c.world.isRemote || !c.world.isBlockLoaded(p.down())) return;
            EntityPlayer f = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft((WorldServer) c.world);
            f.setPosition(p.getX() + .5, p.getY() + .5, p.getZ() + .5);
            f.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.DIAMOND_HOE));
            Items.DIAMOND_HOE.onItemUse(f, c.world, p.down(), EnumHand.MAIN_HAND, EnumFacing.UP, .5f, 1, .5f);
            f.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    /** cuts ripe crops and plants them again */
    static final class Harvester implements MovingPart {
        @Override public boolean active(MovingContext c) { return !c.disabled && !c.movesAgainst(c.state().getValue(ModernProps.FACING4)); }
        @Override public Vec3d reach(MovingContext c) { return new Vec3d(c.state().getValue(ModernProps.FACING4).getDirectionVec()).scale(.45); }
        @Override public Boolean clears(World w, BlockPos p, IBlockState s) { return crop(w, p, s) || other(w, p, s) ? Boolean.TRUE : null; }

        private static PropertyInteger age(IBlockState s) { for (IProperty<?> p : s.getPropertyKeys()) if (p instanceof PropertyInteger && p.getName().equals("age")) return (PropertyInteger) p; return null; }
        private static boolean soft(World w, BlockPos p, IBlockState s) { return s.getCollisionBoundingBox(w, p) == Block.NULL_AABB || s.getBlock() instanceof BlockCocoa; }
        private static boolean crop(World w, BlockPos p, IBlockState s) {
            boolean part = CreateConfig.harvestPartial;
            if (s.getBlock() instanceof BlockCrops) return part ? age(s) == null || s.getValue(age(s)) > 0 : ((BlockCrops) s.getBlock()).isMaxAge(s);
            PropertyInteger a = age(s);
            // the age of cane and cactus only counts their growth
            if (a == null || !soft(w, p, s) || s.getBlock() instanceof BlockReed || s.getBlock() instanceof BlockFire) return false;
            int n = s.getValue(a), most = java.util.Collections.max(a.getAllowedValues());
            return n > 0 && (part || n == most);
        }
        private static boolean other(World w, BlockPos p, IBlockState s) {
            Block b = s.getBlock();
            if (b instanceof BlockCrops) return false;
            if (b instanceof BlockReed || b.isLeaves(s, w, p)) return true;
            return soft(w, p, s) && age(s) == null && !(b instanceof BlockSapling) && (b instanceof BlockBush || b instanceof net.minecraftforge.common.IPlantable);
        }

        @Override
        public void visit(MovingContext c, BlockPos p) {
            World w = c.world;
            if (w.isRemote) return;
            IBlockState s = w.getBlockState(p);
            boolean crop = crop(w, p, s);
            if (!crop && !other(w, p, s)) return;
            boolean again = crop && CreateConfig.harvesterReplants;
            ItemStack seed = again ? s.getBlock().getPickBlock(s, new RayTraceResult(Vec3d.ZERO, EnumFacing.UP, p), w, p, null) : ItemStack.EMPTY;
            boolean[] paid = {!again};
            if (s.getBlock() instanceof net.minecraftforge.common.IShearable && s.getBlock().isLeaves(s, w, p)) {
                for (ItemStack i : ((net.minecraftforge.common.IShearable) s.getBlock()).onSheared(new ItemStack(Items.SHEARS), w, p, 0)) MovingPart.collect(c, i);
                w.destroyBlock(p, false);
                return;
            }
            BlockCutter.destroy(w, p, 1, i -> {
                if (!paid[0] && ItemStack.areItemsEqual(i, seed)) { i.shrink(1); paid[0] = true; }
                if (!i.isEmpty()) MovingPart.collect(c, i);
            });
            if (!again) return;
            IBlockState young = s.withProperty(age(s), 0);
            if (!(s.getBlock() instanceof BlockBush) || ((BlockBush) s.getBlock()).canBlockStay(w, p, young)) w.setBlockState(p, young);
        }
        @Override public void show(MovingContext c, TileEntity t, float partial) { if (t instanceof BlockAttachedActor.Tile) ((BlockAttachedActor.Tile) t).speed = active(c) ? c.shownRpm() * .3f : 0; }
    }
}
