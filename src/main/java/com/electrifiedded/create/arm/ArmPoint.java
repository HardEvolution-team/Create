/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.arm;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.logistics.ItemMoves;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.belt.TileBelt;
import com.electrifiedded.create.crafter.TileCrafter;
import com.electrifiedded.create.logistics.BlockChute;
import com.electrifiedded.create.logistics.BlockFunnel;
import com.electrifiedded.create.logistics.BlockBeltFunnel;
import com.electrifiedded.create.logistics.BlockFunnelBase;
import com.electrifiedded.create.logistics.BlockSmartChute;
import com.electrifiedded.create.logistics.BlockTunnel;
import com.electrifiedded.create.logistics.TileFunnel;
import com.electrifiedded.create.processing.BlazeHeat;
import com.electrifiedded.create.processing.BlockBlazeBurner;
import com.electrifiedded.create.processing.TileBlazeBurner;
import com.electrifiedded.create.processing.TileSaw;
import net.minecraft.block.Block;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** A place where a mechanical arm takes or lays down items. */
public final class ArmPoint {
    public enum Kind {
        PLAIN, BELT, BURNER, CHUTE, CRAFTER, CRUSHER, DEPLOYER, DEPOT, FUNNEL, SAW, JUKEBOX;
        /** the arm never takes from here */
        boolean takesOnly() { return this == BURNER || this == CRUSHER || this == FUNNEL; }
    }
    public final BlockPos pos;
    public boolean take;
    public ArmPoint(BlockPos p, boolean take) { pos = p; this.take = take; }

    /** null = an arm cannot do anything here */
    @Nullable
    public static Kind kindOf(World w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        Block b = s.getBlock();
        if (b == AllContent.BASIN || b == AllContent.MILLSTONE) return Kind.PLAIN;
        if (b == AllContent.BELT) { TileEntity t = w.getTileEntity(p); return t instanceof TileBelt && ((TileBelt) t).carriesFunnel() && !(w.getBlockState(p.up()).getBlock() instanceof BlockTunnel) ? Kind.BELT : null; }
        if (b == AllContent.BLAZE_BURNER) return s.getValue(BlockBlazeBurner.BLAZE) == BlazeHeat.NONE ? null : Kind.BURNER;
        if (b instanceof BlockChute || b instanceof BlockSmartChute) return Kind.CHUTE;
        if (b == AllContent.MECHANICAL_CRAFTER) return Kind.CRAFTER;
        if (b == AllContent.CRUSHER) return Kind.CRUSHER;
        if (b == AllContent.DEPLOYER) return Kind.DEPLOYER;
        if (b == AllContent.DEPOT) return Kind.DEPOT;
        if (b instanceof BlockFunnel) return s.getValue(BlockFunnel.EXTRACTING) ? null : Kind.FUNNEL;
        if (b instanceof BlockBeltFunnel) return s.getValue(BlockBeltFunnel.SHAPE) == BlockBeltFunnel.Shape.PUSHING ? null : Kind.FUNNEL;
        if (b == AllContent.MECHANICAL_SAW) return s.getValue(ModernProps.FACING6) == EnumFacing.UP ? Kind.SAW : null;
        return b == Blocks.JUKEBOX ? Kind.JUKEBOX : null;
    }

    // ---- where the claw goes ----
    private static EnumFacing mouth(IBlockState s) { EnumFacing f = BlockFunnelBase.facingOf(s); return f == null ? EnumFacing.UP : f; }
    private static EnumFacing direction(Kind k, IBlockState s) {
        return k == Kind.CRAFTER ? s.getValue(ModernProps.FACING4).getOpposite() : k == Kind.DEPLOYER ? s.getValue(ModernProps.FACING6).getOpposite() : k == Kind.FUNNEL ? mouth(s).getOpposite() : EnumFacing.DOWN;
    }
    private Vec3d place(Kind k, IBlockState s) {
        Vec3d c = new Vec3d(pos).add(.5, .5, .5), d = new Vec3d(direction(k, s).getDirectionVec());
        switch (k) {
            case BELT: case DEPOT: case SAW: return c.add(0, 6 / 16d, 0);
            case CHUTE: case JUKEBOX: case CRUSHER: return c.add(0, .5, 0);
            case CRAFTER: return c.add(d.scale(.5));
            case DEPLOYER: return c.add(d.scale(.65));
            case FUNNEL: return c.add(d.scale(.15));
            default: return c;
        }
    }
    /** degrees of the joints of an arm */
    public record Angles(float base, float lower, float upper, float head) {}
    public static final Angles REST = new Angles(0, 135, 45, 0);
    private static double deg(double r) { return Math.toDegrees(r); }
    private static Vec3d aroundX(Vec3d v, double d) { double r = Math.toRadians(d), c = Math.cos(r), s = Math.sin(r); return new Vec3d(v.x, v.y * c - v.z * s, v.z * c + v.y * s); }
    private static Vec3d aroundY(Vec3d v, double d) { double r = Math.toRadians(d), c = Math.cos(r), s = Math.sin(r); return new Vec3d(v.x * c + v.z * s, v.y, v.z * c - v.x * s); }
    @Nullable
    public Angles angles(World w, BlockPos arm, boolean ceiling) {
        Kind k = kindOf(w, pos);
        if (k == null) return null;
        IBlockState s = w.getBlockState(pos);
        Vec3d claw = place(k, s), at = claw.add(new Vec3d(direction(k, s).getOpposite().getDirectionVec()).scale(.5));
        Vec3d from = new Vec3d(arm).add(.5, .5 + (ceiling ? -6 : 6) / 16d, .5), d = at.subtract(from);
        double level = Math.sqrt(d.x * d.x + d.z * d.z), base = deg(Math.atan2(d.x, d.z)) + 180;
        if (ceiling) { d = new Vec3d(d.x, -d.y, d.z); base = 180 - base; }
        double a = 14 / 16d, b = 15 / 16d, l = MathHelper.clamp(Math.sqrt(d.y * d.y + level * level), 1 / 8d, a + b);
        double alpha = deg(Math.acos((a * a - b * b + l * l) / (2 * a * l))) + deg(Math.atan2(d.y, level)), beta = deg(Math.acos((a * a + b * b - l * l) / (2 * a * b)));
        if (Double.isNaN(alpha)) alpha = 0;
        if (Double.isNaN(beta)) beta = 0;
        Vec3d head = aroundY(aroundX(aroundX(new Vec3d(0, b, 0), beta + 180).add(0, a, 0), alpha - 90), base);
        if (ceiling) head = aroundX(head, 180);
        Vec3d h = claw.subtract(head.add(from));
        if (ceiling) h = new Vec3d(h.x, -h.y, h.z);
        return new Angles((float) base, (float) alpha, (float) beta, (float) -(alpha + beta + 135 - deg(Math.atan2(h.y, Math.sqrt(h.x * h.x + h.z * h.z)))));
    }

    // ---- items; server ----
    @Nullable private IItemHandler items(World w) { return ItemMoves.at(w, pos, EnumFacing.UP); }
    /** @return what does not fit */
    public ItemStack insert(World w, ItemStack s, boolean simulate) {
        Kind k = kindOf(w, pos);
        if (k == null || s.isEmpty()) return s;
        TileEntity t = w.getTileEntity(pos);
        switch (k) {
            case BURNER: {
                if (!(t instanceof TileBlazeBurner) || !((TileBlazeBurner) t).takesFuel(s)) return s;
                if (!simulate) {
                    ((TileBlazeBurner) t).feed(s, false);
                    ItemStack rest = ForgeHooks.getContainerItem(ItemHandlerHelper.copyStackWithSize(s, 1));
                    if (!rest.isEmpty()) InventoryHelper.spawnItemStack(w, pos.getX(), pos.getY(), pos.getZ(), rest);
                }
                return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - 1);
            }
            case FUNNEL: return t instanceof TileFunnel && !((TileFunnel) t).isPowered() ? ((TileFunnel) t).insert(s, simulate) : s;
            case JUKEBOX: {
                IBlockState b = w.getBlockState(pos);
                if (!(s.getItem() instanceof ItemRecord) || b.getValue(BlockJukebox.HAS_RECORD)) return s;
                if (!simulate) {
                    ((BlockJukebox) Blocks.JUKEBOX).insertRecord(w, pos, b, ItemHandlerHelper.copyStackWithSize(s, 1));
                    w.playEvent(null, 1010, pos, net.minecraft.item.Item.getIdFromItem(s.getItem()));
                }
                return ItemHandlerHelper.copyStackWithSize(s, s.getCount() - 1);
            }
            case SAW: if (!(t instanceof TileSaw) || ((TileSaw) t).speed() == 0) return s;
            default: { IItemHandler h = items(w); return h == null ? s : ItemHandlerHelper.insertItem(h, s, simulate); }
        }
    }
    public int slots(World w) {
        Kind k = kindOf(w, pos);
        if (k == null || k.takesOnly()) return 0;
        if (k == Kind.JUKEBOX || k == Kind.CRAFTER) return 1;
        IItemHandler h = items(w);
        return h == null ? 0 : h.getSlots();
    }
    public ItemStack extract(World w, int slot, int n, boolean simulate) {
        Kind k = kindOf(w, pos);
        TileEntity t = w.getTileEntity(pos);
        if (k == null || k.takesOnly() || n <= 0) return ItemStack.EMPTY;
        if (k == Kind.CRAFTER) {
            if (!(t instanceof TileCrafter) || !((TileCrafter) t).isIdle()) return ItemStack.EMPTY;
            ItemStack s = ((TileCrafter) t).slot.getStackInSlot(0).copy();
            if (!simulate) ((TileCrafter) t).slot.setStackInSlot(0, ItemStack.EMPTY);
            return s;
        }
        if (k == Kind.JUKEBOX) {
            if (!(t instanceof BlockJukebox.TileEntityJukebox)) return ItemStack.EMPTY;
            BlockJukebox.TileEntityJukebox j = (BlockJukebox.TileEntityJukebox) t;
            ItemStack s = j.getRecord().copy();
            if (simulate || s.isEmpty()) return s;
            w.playEvent(1010, pos, 0);
            w.playRecord(pos, null);
            j.setRecord(ItemStack.EMPTY);
            w.setBlockState(pos, w.getBlockState(pos).withProperty(BlockJukebox.HAS_RECORD, false), 2);
            return s;
        }
        IItemHandler h = items(w);
        return h == null || slot >= h.getSlots() ? ItemStack.EMPTY : h.extractItem(slot, n, simulate);
    }
    /** what lies on the belt waits for the claw */
    void hold(World w) {
        TileEntity t = kindOf(w, pos) == Kind.BELT ? w.getTileEntity(pos) : null;
        if (!(t instanceof TileBelt)) return;
        com.electrifiedded.archaiclib.modern.logistics.Carried c = ((TileBelt) t).lying();
        if (c != null) c.stay = 2;
    }
}
