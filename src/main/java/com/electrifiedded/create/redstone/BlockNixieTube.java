/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.redstone;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.redstone.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Two signs: the strength of the signal, or a part of a text along a row of tubes. One block for each colour; only the orange one is an item. */
public class BlockNixieTube extends ModernBlock implements IWrenchable {
    public enum Face implements IStringSerializable {
        FLOOR, WALL, WALL_REVERSED, CEILING;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final PropertyEnum<Face> FACE = PropertyEnum.create("double_face", Face.class);
    private static final Map<EnumDyeColor, BlockNixieTube> ALL = new EnumMap<>(EnumDyeColor.class);
    private static final AxisAlignedBB ALONG_X = box(1, 0, 5, 15, 12, 11), ALONG_Z = box(5, 0, 1, 11, 12, 15), WALL = box(5, 1, 0, 11, 15, 12);

    public final EnumDyeColor color;
    public BlockNixieTube(ModernSpec s, EnumDyeColor color) {
        super(s, FACE, ModernProps.FACING4);
        this.color = color;
        ALL.put(color, this);
        shape(b -> {
            EnumFacing f = b.getValue(ModernProps.FACING4);
            Face a = b.getValue(FACE);
            if (a == Face.WALL || a == Face.WALL_REVERSED) return ModernShapes.fromSouth(WALL, f);
            return ModernShapes.towards(f.getAxis() == EnumFacing.Axis.X ? ALONG_X : ALONG_Z, a == Face.FLOOR ? EnumFacing.UP : EnumFacing.DOWN);
        });
    }

    @Nullable static TileNixieTube at(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileNixieTube ? (TileNixieTube) t : null; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new TileNixieTube(); }
    @Override public Item getItemDropped(IBlockState s, Random r, int fortune) { return Item.getItemFromBlock(ALL.get(EnumDyeColor.ORANGE)); }
    @Override public ItemStack getPickBlock(IBlockState s, RayTraceResult t, World w, BlockPos pos, EntityPlayer p) { return new ItemStack(ALL.get(EnumDyeColor.ORANGE)); }

    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) {
        EnumFacing d = lookOrder(p)[0];
        if (d.getAxis().isVertical()) return getDefaultState().withProperty(FACE, d == EnumFacing.UP ? Face.CEILING : Face.FLOOR).withProperty(ModernProps.FACING4, p.getHorizontalFacing().rotateY());
        Vec3i n = d.rotateY().getDirectionVec();
        return getDefaultState().withProperty(FACE, p.getLookVec().dotProduct(new Vec3d(n)) < 0 ? Face.WALL_REVERSED : Face.WALL).withProperty(ModernProps.FACING4, d.getOpposite());
    }

    // ---- rows ----

    private static EnumFacing left(IBlockState s) { Face f = s.getValue(FACE); return f == Face.WALL ? EnumFacing.UP : f == Face.WALL_REVERSED ? EnumFacing.DOWN : s.getValue(ModernProps.FACING4).getOpposite(); }
    private static boolean alike(IBlockState a, IBlockState b) { return a.getBlock() instanceof BlockNixieTube && a.getValue(FACE) == b.getValue(FACE) && a.getValue(ModernProps.FACING4) == b.getValue(ModernProps.FACING4); }
    /** from left to right */
    public static List<BlockPos> row(World w, BlockPos pos, IBlockState s) {
        EnumFacing left = left(s);
        while (w.isBlockLoaded(pos.offset(left)) && alike(w.getBlockState(pos.offset(left)), s)) pos = pos.offset(left);
        List<BlockPos> l = new ArrayList<>();
        for (; w.isBlockLoaded(pos) && alike(w.getBlockState(pos), s); pos = pos.offset(left.getOpposite())) l.add(pos);
        return l;
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        ItemStack held = p.getHeldItem(hand);
        TileNixieTube t = at(w, pos);
        if (p.isSneaking() || t == null || !p.capabilities.allowEdit) return false;
        if (held.isEmpty()) {
            if (hand != EnumHand.MAIN_HAND || t.text == null) return false;
            if (!w.isRemote) t.show(null, 0);
            return true;
        }
        String text = held.getItem() == Items.NAME_TAG && held.hasDisplayName() ? held.getDisplayName() : null;
        Optional<EnumDyeColor> dye = net.minecraftforge.oredict.DyeUtils.colorFromStack(held);
        if (text == null && !dye.isPresent()) return false;
        if (w.isRemote) return true;
        List<BlockPos> l = row(w, pos, s);
        for (int i = 0; i < l.size(); i++) {
            if (dye.isPresent()) w.setBlockState(l.get(i), ALL.get(dye.get()).getDefaultState().withProperty(FACE, s.getValue(FACE)).withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4)), 3);
            TileNixieTube o = at(w, l.get(i));
            if (text != null && o != null) o.show(text, i);
        }
        return true;
    }

    /** the tile stays when only the colour changes */
    @Override public void breakBlock(World w, BlockPos pos, IBlockState s) { if (!(w.getBlockState(pos).getBlock() instanceof BlockNixieTube)) super.breakBlock(w, pos, s); }

    // ---- signal ----

    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); if (!w.isRemote) w.scheduleUpdate(pos, this, 1); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { if (!w.isRemote && !w.isUpdateScheduled(pos, this)) w.scheduleUpdate(pos, this, 1); }
    @Override public void updateTick(World w, BlockPos pos, IBlockState s, Random r) { TileNixieTube t = at(w, pos); if (!w.isRemote && t != null) t.measure(); }
    @Override public boolean canConnectRedstone(IBlockState s, IBlockAccess w, BlockPos pos, EnumFacing side) { return side != null; }
    @Override public boolean wrenched(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumFacing side) { return side.getAxis().isVertical() && w.setBlockState(pos, s.withProperty(ModernProps.FACING4, s.getValue(ModernProps.FACING4).rotateY()), 3); }
}
