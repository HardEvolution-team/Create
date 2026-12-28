/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.machine.FakeHand;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.deployer.TileDeployer;
import com.electrifiedded.create.redstone.BlockContact;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;

/** Parts that reach out of the contraption: deployer and redstone contact. */
final class Hands {
    private Hands() {}

    static final class Deployer implements MovingPart {
        private static final class Work { final FakeHand.Grip grip = new FakeHand.Grip(); FilterSlot filter; int wait; }

        private static Work work(MovingContext c) {
            if (c.temp instanceof Work) return (Work) c.temp;
            Work k = new Work();
            NBTTagCompound t = c.nbt();
            k.grip.held = new ItemStack(t.getCompoundTag("HeldItem"));
            for (NBTBase b : t.getTagList("Overflow", 10)) k.grip.add(new ItemStack((NBTTagCompound) b));
            k.filter = new FilterSlot(null, f -> null, () -> {});
            k.filter.read(t);
            c.temp = k;
            return k;
        }
        private static void save(MovingContext c, Work k) { c.nbt().setTag("HeldItem", k.grip.held.writeToNBT(new NBTTagCompound())); c.nbt().removeTag("Overflow"); }
        private static boolean punches(MovingContext c) { return c.nbt().getString("Mode").equals("PUNCH"); }

        @Override public Vec3d reach(MovingContext c) { return new Vec3d(c.state().getValue(ModernProps.FACING6).getDirectionVec()).scale(2); }

        @Override
        public void visit(MovingContext c, BlockPos p) {
            if (c.world.isRemote) return;
            Work k = work(c);
            if (k.filter.stack().getItem() == AllContent.SCHEMATIC) { com.electrifiedded.create.schematic.Schematics.printOne(c.world, p, k.filter.stack(), c.contraption.storage.items()); return; }
            if (k.grip.held.isEmpty()) k.grip.held = c.contraption.storage.take(k.filter::test, 1, false);
            ItemStack h = k.grip.held;
            if (!punches(c) && h.getItem() instanceof ItemBlock && c.world.getBlockState(p).getBlock() == ((ItemBlock) h.getItem()).getBlock()) return;
            act(c, k, p);
        }
        private static void act(MovingContext c, Work k, BlockPos p) {
            EnumFacing f = c.turned(c.state().getValue(ModernProps.FACING6));
            Vec3d from = c.position.subtract(new Vec3d(f.getDirectionVec()).scale(.5 - 1 / 64d));
            FakeHand h = FakeHand.of((WorldServer) c.world);
            if (!punches(c) && c.contraption.entity instanceof EntityCart && k.grip.held.getItem() instanceof ItemBlock && ((ItemBlock) k.grip.held.getItem()).getBlock() instanceof net.minecraft.block.BlockRailBase) com.electrifiedded.create.AllAwards.give(com.electrifiedded.archaiclib.modern.advance.Awards.ownerOfMoved(c.world, c.nbt()), "self_deploying");
            if (punches(c)) h.punch(k.grip, from, p, f); else h.use(k.grip, from, p, f);
            for (ItemStack s : k.grip.extra) MovingPart.collect(c, s);
            k.grip.extra.clear();
            if (!k.grip.held.isEmpty() && !k.filter.test(k.grip.held)) { MovingPart.collect(c, k.grip.held); k.grip.held = ItemStack.EMPTY; }
            save(c, k);
            c.stall = k.grip.breaking != null;
        }
        @Override
        public void tick(MovingContext c) {
            if (c.world.isRemote || !c.stall) return;
            Work k = work(c);
            BlockPos p = k.grip.breaking;
            if (p == null || c.world.isAirBlock(p)) { k.grip.letGo((WorldServer) c.world); c.stall = false; return; }
            if (++k.wait < 20) return;
            k.wait = 0;
            act(c, k, p);
        }
        @Override
        public void stop(MovingContext c) {
            c.stall = false;
            if (c.world.isRemote || !(c.temp instanceof Work)) return;
            Work k = (Work) c.temp;
            k.grip.letGo((WorldServer) c.world);
            save(c, k);
            c.temp = null;
        }
        @Override public void switchedOff(MovingContext c) { stop(c); }
        @Override
        public void show(MovingContext c, TileEntity t, float partial) {
            if (!(t instanceof TileDeployer)) return;
            double d = 0;
            // out while something is before it
            if (c.position != null && !c.disabled) {
                Vec3d v = new Vec3d(new BlockPos(c.position)).add(.5, .5, .5).subtract(c.position);
                d = MathHelper.clamp(1 - v.length(), 0, 1) * (c.world.isAirBlock(new BlockPos(c.position)) ? .5 : 1);
            }
            ((TileDeployer) t).shown = (float) d;
        }
    }

    /** switches the contacts that it passes */
    static final class Contact implements MovingPart {
        @Override public ItemStack switchedBy(MovingContext c) { return ItemStack.EMPTY; }
        @Override public Vec3d reach(MovingContext c) { return new Vec3d(c.state().getValue(ModernProps.FACING6).getDirectionVec()).scale(.65); }
        @Override
        public void visit(MovingContext c, BlockPos p) {
            if (c.world.isRemote) return;
            stop(c);
            IBlockState s = c.world.getBlockState(p);
            if (!(s.getBlock() instanceof BlockContact) || s.getValue(ModernProps.FACING6) != c.turned(c.state().getValue(ModernProps.FACING6)).getOpposite()) return;
            c.world.setBlockState(p, s.withProperty(ModernProps.POWERED, true), 3);
            c.data.setLong("lastContact", p.toLong());
        }
        @Override
        public void stop(MovingContext c) {
            if (c.world.isRemote || !c.data.hasKey("lastContact")) return;
            BlockPos p = BlockPos.fromLong(c.data.getLong("lastContact"));
            c.data.removeTag("lastContact");
            if (c.world.getBlockState(p).getBlock() instanceof BlockContact) c.world.scheduleUpdate(p, AllContent.REDSTONE_CONTACT, 1);
        }
    }
}
