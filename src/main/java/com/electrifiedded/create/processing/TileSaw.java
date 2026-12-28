/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.archaiclib.modern.air.AirProcess;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.TileBlockBreaker;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.recipe.ModernRecipes;
import com.electrifiedded.archaiclib.modern.world.BlockCutter;
import com.electrifiedded.create.*;
import com.electrifiedded.create.logistics.TileFunnel;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.*;

import javax.annotation.Nonnull;
import java.util.*;

public class TileSaw extends TileBlockBreaker implements ISideInput, IValueHost {
    /** by what comes out */
    public final FilterSlot filter = new FilterSlot(this, f -> f != EnumFacing.UP ? null : lengthwise() ? new Vec3d(11 / 16d, 12.5 / 16, .5) : new Vec3d(.5, 12.5 / 16, 11 / 16d), () -> { begin(); sync(); });
    private boolean lengthwise() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockMechanicalSaw && s.getValue(ModernProps.ALONG_FIRST); }
    @Override public IValueBox valueOn(EnumFacing side) { return cuts() ? filter : null; }

    public final WorkPiece piece = new WorkPiece(CreateConfig.bulkCutting ? 64 : 1, this::sync, this::begin);
    /** several recipes take turns */
    private int turn;

    private EnumFacing facing() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockMechanicalSaw ? s.getValue(ModernProps.FACING6) : EnumFacing.DOWN; }

    // ---- felling ----

    @Override protected boolean breaks() { return facing().getAxis().isHorizontal(); }
    @Override protected BlockPos breakPlace() { return pos.offset(facing()); }
    @Override protected boolean canBreak(BlockPos p, IBlockState s, float hardness) { return super.canBreak(p, s, hardness) && BlockCutter.sawable(world, p, s); }
    @Override
    protected void broken(BlockPos p, IBlockState s) {
        super.broken(p, s);
        EnumFacing f = facing();
        BlockCutter.fell(world, p, s, (q, i) -> {
            double v = Math.sqrt(q.distanceSq(p)) / 20;
            BlockCutter.drop(world, q.getX() + .5, q.getY() + .5, q.getZ() + .5, i, f.getXOffset() * v, 0, f.getZOffset() * v);
        });
    }

    // ---- cutting items ----

    boolean cuts() { return facing() == EnumFacing.UP; }

    /** where the items go */
    public EnumFacing moving() {
        IBlockState s = rotorState();
        boolean x = !(s.getBlock() instanceof BlockMechanicalSaw) || !s.getValue(ModernProps.ALONG_FIRST), back = speed() < 0;
        return x ? back ? EnumFacing.WEST : EnumFacing.EAST : back ? EnumFacing.SOUTH : EnumFacing.NORTH;
    }

    private List<ModernRecipes.Processing> recipes() {
        List<ModernRecipes.Processing> l = new ArrayList<>();
        for (ModernRecipes.Processing r : AllRecipes.cutting()) if (r.takes(piece.in) && (r.results.isEmpty() || !r.results.get(0).stack.isItemEqual(piece.in)) && (filter.isEmpty() || !r.results.isEmpty() && filter.test(r.results.get(0).stack))) l.add(r);
        return l;
    }

    private void begin() {
        List<ModernRecipes.Processing> l = recipes();
        if (l.isEmpty()) { piece.time(10); return; }
        turn = (turn + 1) % l.size();
        int t = l.get(turn).time;
        piece.time((t <= 0 ? 50 : t) * Math.max(1, piece.in.getCount() / 5));
    }

    private void cut() {
        List<ModernRecipes.Processing> l = recipes();
        ItemStack in = piece.in;
        List<ItemStack> out = new ArrayList<>();
        if (l.isEmpty()) out.add(in);
        else {
            ModernRecipes.Processing r = l.get(turn % l.size());
            for (int i = 0; i < in.getCount(); i++) {
                for (ItemStack s : r.roll(in, world.rand)) AirProcess.merge(out, s);
                ItemStack rest = ForgeHooks.getContainerItem(ItemHandlerHelper.copyStackWithSize(in, 1));
                if (!rest.isEmpty()) AirProcess.merge(out, rest);
            }
            com.electrifiedded.create.AllAwards.give(this, "saw_processing");
            boolean wood = Block.getBlockFromItem(in.getItem()).getDefaultState().getMaterial() == net.minecraft.block.material.Material.WOOD;
            world.playSound(null, pos, wood ? SoundEvents.BLOCK_WOOD_BREAK : SoundEvents.BLOCK_STONE_BREAK, SoundCategory.BLOCKS, .75f, 1.4f);
        }
        piece.finish(out);
        piece.left = piece.whole = 20;
        sync();
    }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        work();
    }
    @Override protected void clientTick() { super.clientTick(); work(); }

    private void work() {
        if (!cuts() || speed() == 0 || piece.isEmpty()) return;
        piece.left -= MathHelper.clamp(Math.abs(speed()) / 24, 1, 128);
        if (world.isRemote) { if (piece.left > 0) dust(); return; }
        if (!piece.done) { if (piece.left < 5) cut(); return; }
        if (piece.left > 0) return;
        piece.left = 0;
        pass();
    }

    private void pass() {
        EnumFacing to = moving();
        boolean any = false;
        TileEntity t = world.isBlockLoaded(pos.offset(to)) ? world.getTileEntity(pos.offset(to)) : null;
        boolean funnel = false;
        for (ListIterator<ItemStack> i = piece.out.listIterator(); i.hasNext(); ) {
            ItemStack s = i.next(), rest = TileFunnel.takeOff(world, pos, s);
            if (rest != null) funnel = true;
            else if (t instanceof ISideInput) {
                if (!((ISideInput) t).takesMoving(to)) return;
                Carried c = Carried.loose(s);
                c.position = c.prevPosition = 0;
                rest = ((ISideInput) t).slideIn(c, to, false);
            } else break;
            if (rest.getCount() == s.getCount()) continue;
            any = true;
            if (rest.isEmpty()) i.remove(); else i.set(rest);
        }
        if (!funnel && !(t instanceof ISideInput)) {
            for (ItemStack s : piece.out)
                BlockCutter.drop(world, pos.getX() + .5 + to.getXOffset() * .5, pos.getY() + 1, pos.getZ() + .5 + to.getZOffset() * .5, s, to.getXOffset() * .0625, .125, to.getZOffset() * .0625);
            piece.out.clear();
            any = true;
        }
        if (!any) return;
        if (piece.isEmpty()) piece.clear();
        sync();
    }

    private void dust() {
        ItemStack s = piece.done ? piece.out.isEmpty() ? ItemStack.EMPTY : piece.out.get(0) : piece.in;
        if (s.isEmpty()) return;
        EnumFacing m = moving();
        double at = offset(1);
        boolean block = s.getItem() instanceof ItemBlock;
        double v = block ? 1 : .125;
        int[] what = block ? new int[]{Block.getStateId(Block.getBlockFromItem(s.getItem()).getStateFromMeta(s.getItem().getMetadata(s.getMetadata())))} : new int[]{Item.getIdFromItem(s.getItem()), s.getMetadata()};
        world.spawnParticle(block ? EnumParticleTypes.BLOCK_CRACK : EnumParticleTypes.ITEM_CRACK, pos.getX() + .5 + m.getXOffset() * at, pos.getY() + .95, pos.getZ() + .5 + m.getZOffset() * at,
                -m.getXOffset() * v, world.rand.nextFloat() * v, -m.getZOffset() * v, what);
    }

    /** place of the items on the way over the saw: -.5 to 0 before, 0 to .5 after the cut */
    public double offset(float partial) {
        if (speed() == 0 || piece.whole <= 0) return 0;
        double p = MathHelper.clamp((piece.left + (1 - partial) * MathHelper.clamp(Math.abs(speed()) / 24, 1, 128)) / piece.whole, 0, 1);
        return piece.done ? .5 - p / 2 : -p / 2;
    }

    @Override public boolean carriesFunnel() { return cuts(); }
    @Override public boolean takesMoving(EnumFacing side) { return cuts() && speed() != 0 && side != moving().getOpposite(); }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setTag("Inventory", piece.write());
        t.setInteger("RecipeIndex", turn);
        t.merge(filter.write());
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        piece.read(t.getCompoundTag("Inventory"));
        turn = t.getInteger("RecipeIndex");
        filter.read(t);
    }

    private boolean gives(EnumFacing f) { return f != EnumFacing.DOWN && cuts(); }
    @Override public boolean hasCapability(@Nonnull Capability<?> c, EnumFacing f) { return c == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? gives(f) : super.hasCapability(c, f); }
    @Override public <T> T getCapability(@Nonnull Capability<T> c, EnumFacing f) {
        if (c != CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return super.getCapability(c, f);
        return gives(f) ? CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(piece) : null;
    }
}
