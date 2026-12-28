/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.filter.FilterSlot;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.*;

/** Switches the working parts of a contraption, all or one kind. */
public class BlockControls extends ModernBlock {
    private static final PropertyBool VIRTUAL = PropertyBool.create("virtual");
    private static final AxisAlignedBB SHAPE = box(0, 0, 0, 16, 16, 10);

    public BlockControls(ModernSpec s) {
        super(s, ModernProps.FACING4, ModernProps.OPEN, VIRTUAL);
        derived(ModernProps.OPEN, VIRTUAL);
        placement(Placement.HORIZONTAL_OPPOSITE);
        shape(b -> ModernShapes.fromSouth(SHAPE, b.getValue(ModernProps.FACING4).getOpposite()));
    }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        TileEntity t = w.getTileEntity(pos);
        if (hand != EnumHand.MAIN_HAND || !(t instanceof Tile)) return false;
        Tile k = (Tile) t;
        k.press();
        if (w.isRemote) return true;
        k.off = !k.off;
        k.sync();
        tell(p, k.filter.stack(), !k.off);
        click(w, pos, k.off);
        return true;
    }
    private static void click(World w, BlockPos p, boolean off) { w.playSound(null, p, SoundEvents.UI_BUTTON_CLICK, SoundCategory.BLOCKS, .35f, off ? .8f : 1.5f); }
    private static void tell(EntityPlayer p, ItemStack which, boolean on) {
        TextComponentTranslation state = new TextComponentTranslation("create.contraption.controls.actor_toggle." + (on ? "on" : "off"));
        p.sendStatusMessage(which.isEmpty() ? new TextComponentTranslation("create.contraption.controls.all_actor_toggle", state) : new TextComponentTranslation("create.contraption.controls.specific_actor_toggle", which.getTextComponent(), state), true);
    }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { super.neighborChanged(s, w, pos, b, from); TileEntity t = w.getTileEntity(pos); if (!w.isRemote && t instanceof Tile) ((Tile) t).look(w.isBlockPowered(pos)); }
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { TileEntity t = w.getTileEntity(pos); if (!w.isRemote && t instanceof Tile) ((Tile) t).filter.drop(); super.breakBlock(w, pos, s); }

    public static class Tile extends TileModern implements IValueHost {
        public final FilterSlot filter = new FilterSlot(this, this::spot, this::sync).titled("contraptions.contoller.target").tilted(67.5f);
        boolean off, powered;
        private float button, before;
        @Nullable
        private Vec3d spot(EnumFacing side) {
            IBlockState s = world.getBlockState(pos);
            return s.getBlock() instanceof BlockControls && side == s.getValue(ModernProps.FACING4) ? ValueBoxes.onSide(side, 8, 14, 10.5) : null;
        }
        @Override public IValueBox valueOn(EnumFacing side) { return filter; }
        void look(boolean on) { if (on == powered) return; powered = off = on; sync(); }
        void press() { button = 1; }
        public float button(float partial) { return before + (button - before) * partial; }
        public boolean isOff() { return off; }
        @Override protected void clientTick() { before = button; button *= .875f; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.merge(filter.write()); t.setBoolean("Disabled", off); t.setBoolean("Powered", powered); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); filter.read(t); off = t.getBoolean("Disabled"); powered = t.getBoolean("Powered"); }
    }

    static final class Moving implements MovingPart, MovingUse {
        private static ItemStack which(MovingContext c) { return c.nbt().hasKey("Filter") ? new ItemStack(c.nbt().getCompoundTag("Filter")) : ItemStack.EMPTY; }
        private static boolean same(ItemStack a, ItemStack b) { return a.isEmpty() ? b.isEmpty() : ItemStack.areItemsEqual(a, b); }

        @Override public ItemStack switchedBy(MovingContext c) { return ItemStack.EMPTY; }
        @Override public void start(MovingContext c) { ItemStack f = which(c); if (c.nbt().getBoolean("Disabled") && c.contraption.disabled.stream().noneMatch(i -> same(i, f))) c.contraption.disabled.add(f); }
        @Override public void stop(MovingContext c) { c.nbt().setBoolean("Disabled", c.contraption.isSwitchedOff(which(c))); }
        @Override public void show(MovingContext c, TileEntity t, float partial) { if (t instanceof Tile) ((Tile) t).off = c.contraption.isSwitchedOff(which(c)); }

        @Override
        public boolean used(EntityPlayer p, EnumHand hand, BlockPos local, EnumFacing side, EntityContraption e) {
            Contraption k = e.contraption;
            MovingContext c = k.parts.get(local);
            if (c == null || hand != EnumHand.MAIN_HAND) return false;
            if (k instanceof TileElevator.Moved) {
                TileElevator t = e.world.isRemote ? null : ((TileElevator.Moved) k).pulley();
                if (t != null) { t.next(p, p.isSneaking()); click(e.world, p.getPosition(), false); }
                return true;
            }
            if (e.world.isRemote) { TileEntity t = k.world().getTileEntity(local); if (t instanceof Tile) ((Tile) t).press(); return true; }
            ItemStack f = which(c);
            boolean off = !k.isSwitchedOff(f), all = k.disabled.stream().anyMatch(ItemStack::isEmpty);
            k.disabled.removeIf(i -> i.isEmpty() || same(i, f));
            // all were off and one kind comes back: the others stay off
            if (all && !f.isEmpty()) for (MovingContext o : k.parts.values()) {
                ItemStack i = MoveRules.partOf(o.state()).switchedBy(o);
                if (!i.isEmpty() && !same(i, f) && !k.isSwitchedOff(i)) k.disabled.add(i);
            }
            if (f.isEmpty()) k.disabled.clear();
            if (off) k.disabled.add(f);
            k.switchParts(f, !off);
            ContraptionNet.sync(e);
            tell(p, f, !off);
            click(e.world, new BlockPos(e.toWorld(new Vec3d(local).add(.5, .5, .5), 1)), off);
            return true;
        }
    }
}
