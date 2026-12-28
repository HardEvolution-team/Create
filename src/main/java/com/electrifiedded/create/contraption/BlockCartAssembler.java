/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.goggles.IGoggleInfo;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.*;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import com.electrifiedded.archaiclib.modern.cart.CartLinks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Lies on a rail; gives the blocks above it to a cart or takes them off. */
public class BlockCartAssembler extends BlockRailBase implements IWrenchable {
    public enum Rail implements IStringSerializable {
        REGULAR(Blocks.RAIL), POWERED_RAIL(Blocks.GOLDEN_RAIL), DETECTOR_RAIL(Blocks.DETECTOR_RAIL), ACTIVATOR_RAIL(Blocks.ACTIVATOR_RAIL), CONTROLLER_RAIL(null);
        private final Block block;
        Rail(@Nullable Block b) { block = b; }
        Block block() { return block == null ? AllContent.CONTROLLER_RAIL : block; }
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
        @Nullable static Rail of(Block b) { for (Rail r : values()) if (r.block() == b) return r; return null; }
    }
    public static final PropertyEnum<EnumRailDirection> SHAPE = PropertyEnum.create("shape", EnumRailDirection.class, EnumRailDirection.NORTH_SOUTH, EnumRailDirection.EAST_WEST);
    /** kept in the tile */
    public static final PropertyEnum<Rail> RAIL = PropertyEnum.create("rail_type", Rail.class);
    private static final AxisAlignedBB ALONG_Z = new AxisAlignedBB(0, 0, 1 / 16d, 1, 1, 15 / 16d), ALONG_X = new AxisAlignedBB(1 / 16d, 0, 0, 15 / 16d, 1, 1);

    public BlockCartAssembler() {
        super(true);
        setHardness(1.5f); setResistance(10); setSoundType(SoundType.STONE); setHarvestLevel("pickaxe", 0);
        setDefaultState(blockState.getBaseState().withProperty(SHAPE, EnumRailDirection.NORTH_SOUTH).withProperty(ModernProps.POWERED, false).withProperty(BlockControllerRail.BACKWARDS, false).withProperty(RAIL, Rail.POWERED_RAIL));
    }

    @Override public IProperty<EnumRailDirection> getShapeProperty() { return SHAPE; }
    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, SHAPE, ModernProps.POWERED, BlockControllerRail.BACKWARDS, RAIL); }
    @Override public int getMetaFromState(IBlockState s) { return (s.getValue(SHAPE) == EnumRailDirection.EAST_WEST ? 1 : 0) + (s.getValue(ModernProps.POWERED) ? 2 : 0) + (s.getValue(BlockControllerRail.BACKWARDS) ? 4 : 0); }
    @SuppressWarnings("deprecation") @Override public IBlockState getStateFromMeta(int m) { return getDefaultState().withProperty(SHAPE, (m & 1) != 0 ? EnumRailDirection.EAST_WEST : EnumRailDirection.NORTH_SOUTH).withProperty(ModernProps.POWERED, (m & 2) != 0).withProperty(BlockControllerRail.BACKWARDS, (m & 4) != 0); }
    @SuppressWarnings("deprecation") @Override public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? s.withProperty(RAIL, ((Tile) t).rail) : s; }
    @Override public boolean hasTileEntity(IBlockState s) { return true; }
    @Override public TileEntity createTileEntity(World w, IBlockState s) { return new Tile(); }
    @Override public boolean canPlaceBlockAt(World w, BlockPos p) { return false; }
    @Override public boolean canMakeSlopes(IBlockAccess w, BlockPos p) { return false; }
    @Override public BlockRenderLayer getRenderLayer() { return BlockRenderLayer.CUTOUT_MIPPED; }

    @SuppressWarnings("deprecation") @Override public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos p) { return FULL_BLOCK_AABB; }
    @SuppressWarnings("deprecation")
    @Override
    public void addCollisionBoxToList(IBlockState s, World w, BlockPos p, AxisAlignedBB m, List<AxisAlignedBB> l, @Nullable Entity e, boolean actual) {
        if (e instanceof EntityMinecart || e instanceof EntityContraption) return;
        addCollisionBoxToList(p, m, l, e instanceof EntityPlayer ? s.getValue(SHAPE) == EnumRailDirection.EAST_WEST ? ALONG_Z : ALONG_X : FULL_BLOCK_AABB);
    }

    static EnumFacing way(IBlockState s) { return BlockControllerRail.way(s.getValue(SHAPE), s.getValue(BlockControllerRail.BACKWARDS)); }
    private static Rail rail(IBlockAccess w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof Tile ? ((Tile) t).rail : Rail.REGULAR; }
    private static IBlockState bare(World w, BlockPos p, IBlockState s) {
        BlockRailBase b = (BlockRailBase) rail(w, p).block();
        IBlockState r = b.getDefaultState().withProperty(b.getShapeProperty(), s.getValue(SHAPE));
        return b == AllContent.CONTROLLER_RAIL ? r.withProperty(BlockControllerRail.BACKWARDS, s.getValue(BlockControllerRail.BACKWARDS)) : r;
    }

    @Override
    public void neighborChanged(IBlockState s, World w, BlockPos p, Block b, BlockPos from) {
        super.neighborChanged(s, w, p, b, from);
        s = w.getBlockState(p);
        if (!w.isRemote && s.getBlock() == this && s.getValue(ModernProps.POWERED) != w.isBlockPowered(p)) w.setBlockState(p, s.cycleProperty(ModernProps.POWERED), 2);
    }
    @Override protected void updateState(IBlockState s, World w, BlockPos p, Block b) {}
    /** never turns by itself */
    @Override protected IBlockState updateDir(World w, BlockPos p, IBlockState s, boolean first) { return s; }

    @Override
    public boolean onBlockActivated(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
        ItemStack h = e.getHeldItem(hand);
        TileEntity t = w.getTileEntity(p);
        Rail r = Rail.of(Block.getBlockFromItem(h.getItem()));
        if (h.isEmpty() || r == null || !(t instanceof Tile) || ((Tile) t).rail == r) return false;
        if (w.isRemote) return true;
        w.playSound(null, p, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 1, 1);
        if (!e.capabilities.isCreativeMode) { h.shrink(1); net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(e, new ItemStack(((Tile) t).rail.block())); }
        ((Tile) t).rail = r;
        ((Tile) t).sync();
        w.notifyBlockUpdate(p, s, s, 3);
        return true;
    }
    @Override public void getDrops(NonNullList<ItemStack> l, IBlockAccess w, BlockPos p, IBlockState s, int fortune) { super.getDrops(l, w, p, s, fortune); l.add(new ItemStack(rail(w, p).block())); }
    @Override public boolean removedByPlayer(IBlockState s, World w, BlockPos p, EntityPlayer e, boolean harvest) { return harvest || super.removedByPlayer(s, w, p, e, false); }
    @Override public void harvestBlock(World w, EntityPlayer e, BlockPos p, IBlockState s, @Nullable TileEntity t, ItemStack tool) { super.harvestBlock(w, e, p, s, t, tool); w.setBlockToAir(p); }

    @Override
    public boolean wrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) {
        EnumFacing to = way(s).rotateY();
        EnumRailDirection d = to.getAxis() == EnumFacing.Axis.X ? EnumRailDirection.EAST_WEST : EnumRailDirection.NORTH_SOUTH;
        return w.setBlockState(p, s.withProperty(SHAPE, d).withProperty(BlockControllerRail.BACKWARDS, BlockControllerRail.way(d, false) != to), 3);
    }
    /** only the assembler goes, the rail stays */
    @Override
    public void sneakWrenched(World w, BlockPos p, IBlockState s, EntityPlayer e, EnumFacing side) {
        IBlockState r = bare(w, p, s);
        if (!e.capabilities.isCreativeMode) net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(e, new ItemStack(this));
        w.setBlockState(p, r, 3);
    }

    @Nullable static EntityMinecart cartAt(World w, BlockPos p) { for (EntityMinecart c : w.getEntitiesWithinAABB(EntityMinecart.class, new AxisAlignedBB(p))) if (fits(c) && !c.isBeingRidden() && !CartLinks.shares(c)) return c; return null; }
    /** it puts down what this cart carries */
    private static boolean takesOff(World w, BlockPos p, EntityMinecart c) {
        IBlockState s = w.getBlockState(p);
        if (!(s.getBlock() instanceof BlockCartAssembler)) return false;
        Rail r = rail(w, p);
        return r == Rail.DETECTOR_RAIL ? c.isBeingRidden() || CartLinks.shares(c) : s.getValue(ModernProps.POWERED) == (r == Rail.ACTIVATOR_RAIL);
    }
    static boolean fits(EntityMinecart c) { return c instanceof EntityMinecartEmpty || c instanceof EntityMinecartFurnace || c instanceof EntityMinecartChest; }
    @Override public void onMinecartPass(World w, EntityMinecart c, BlockPos p) { TileEntity t = w.getTileEntity(p); if (!w.isRemote && fits(c) && t instanceof Tile && ((Tile) t).next == null) ((Tile) t).next = c; }

    public static class Tile extends TileModern implements IValueHost, IGoggleInfo {
        Rail rail = Rail.POWERED_RAIL;
        @Nullable private EntityMinecart next;
        private int since = 8;
        @Nullable private String error;
        private final ChoiceBox mode = new ChoiceBox("create.contraptions.cart_movement_mode", "create.contraptions.cart_movement_mode.", new String[]{"rotate", "rotate_paused", "rotation_locked"}, 28, this::spot, v -> sync());
        @Nullable
        private Vec3d spot(EnumFacing side) {
            IBlockState s = world.getBlockState(pos);
            if (side.getAxis().isVertical() || !(s.getBlock() instanceof BlockCartAssembler) || side.getAxis() == EnumFacing.Axis.X != (s.getValue(SHAPE) == EnumRailDirection.NORTH_SOUTH)) return null;
            return ValueBoxes.onSide(side, 8, 7, 17.5);
        }
        @Nullable @Override public IValueBox valueOn(EnumFacing side) { return mode; }

        @Override
        protected void serverTick() {
            if (since < 8) since++;
            EntityMinecart c = next;
            next = null;
            IBlockState s = world.getBlockState(pos);
            if (c == null || c.isDead || since < 8 || !(s.getBlock() instanceof BlockCartAssembler)) return;
            since = 0;
            boolean on = s.getValue(ModernProps.POWERED), drive = rail == Rail.POWERED_RAIL || rail == Rail.CONTROLLER_RAIL;
            if (rail == Rail.ACTIVATOR_RAIL) { if (on) takeOff(c, s); return; }
            if (rail == Rail.DETECTOR_RAIL ? !c.isBeingRidden() && !CartLinks.shares(c) : on) {
                assemble(c, s);
                if (rail == Rail.CONTROLLER_RAIL) push(c, way(s));
                else if (rail != Rail.REGULAR && c.motionX * c.motionX + c.motionZ * c.motionZ > 1 / 16384d) {
                    EnumFacing f = Math.abs(c.motionX) > Math.abs(c.motionZ) ? c.motionX > 0 ? EnumFacing.EAST : EnumFacing.WEST : c.motionZ > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH;
                    for (EnumFacing d : EnumFacing.HORIZONTALS) if (d.getAxis() == way(s).getAxis() && world.getBlockState(pos.offset(d)).isNormalCube()) f = d.getOpposite();
                    push(c, f);
                }
                return;
            }
            takeOff(c, s);
            if (drive) BlockControllerRail.brake(pos, c);
        }
        private static void push(EntityMinecart c, EnumFacing f) { double v = c.getMaxCartSpeedOnRail(); c.motionX = f.getXOffset() * v; c.motionY = 0; c.motionZ = f.getZOffset() * v; }

        private void assemble(EntityMinecart c, IBlockState s) {
            if (c.isBeingRidden() || CartLinks.shares(c)) return;
            EntityCart.Moved k = new EntityCart.Moved(mode.value());
            String was = error;
            error = null;
            boolean some = false;
            try { some = k.assemble(world, pos, s); } catch (AssemblyException e) { error = e.pack(); }
            if (!Objects.equals(was, error)) sync();
            if (!some || error != null) return;
            if (k.second != null) {
                c.setPosition(pos.getX() + .5, pos.getY() + .0625, pos.getZ() + .5);
                if (!CartLinks.share(c, k.second)) return;
            }
            com.electrifiedded.create.AllAwards.moved(this, k);
            k.removeFrom(world, BlockPos.ORIGIN);
            EntityCart e = k.second != null ? new EntityCart(world, k, c, k.second) : new EntityCart(world, k, way(s));
            if (c instanceof EntityMinecartFurnace) ((EntityMinecartFurnace) c).pushX = ((EntityMinecartFurnace) c).pushZ = 0;
            e.mount(c);
            world.playSound(null, pos, AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, .5f, 1);
        }
        private void takeOff(EntityMinecart c, IBlockState s) {
            if (!c.isBeingRidden() || !(c.getPassengers().get(0) instanceof EntityCart)) return;
            EntityCart k = (EntityCart) c.getPassengers().get(0);
            if (k.onTwo()) { EntityMinecart o = CartLinks.sharer(c); if (o == null || !takesOff(world, new BlockPos(o), o)) return; }
            k.land(pos, way(s));
            world.playSound(null, pos, AllContent.CONTRAPTION_DISASSEMBLE, SoundCategory.BLOCKS, .5f, 1);
        }

        @Override public boolean addHoverLines(List<String> l, boolean sneaking) { return TileBearing.errorLines(l, error); }
        @Override public boolean shouldRefresh(World w, BlockPos p, IBlockState a, IBlockState b) { return a.getBlock() != b.getBlock(); }
        @Override protected Object look() { return rail; }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setString("Rail", rail.getName()); t.setInteger("ScrollValue", mode.value()); if (error != null) t.setString("LastException", error); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); for (Rail r : Rail.values()) if (r.getName().equals(t.getString("Rail"))) rail = r; mode.set(t.getInteger("ScrollValue")); error = t.hasKey("LastException") ? t.getString("LastException") : null; }
    }

    /** goes onto a rail that lies there */
    public static class Placer extends ItemBlock {
        public Placer(Block b) { super(b); }
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing f, float hx, float hy, float hz) {
            IBlockState s = w.getBlockState(pos);
            if (!(s.getBlock() instanceof BlockRailBase)) { if (w.isRemote) p.sendStatusMessage(new TextComponentTranslation("create.block.cart_assembler.invalid"), true); return EnumActionResult.FAIL; }
            EnumRailDirection d = ((BlockRailBase) s.getBlock()).getRailDirection(w, pos, s, null);
            Rail r = Rail.of(s.getBlock());
            if (r == null || d != EnumRailDirection.EAST_WEST && d != EnumRailDirection.NORTH_SOUTH || !p.canPlayerEdit(pos, f, p.getHeldItem(hand))) return EnumActionResult.FAIL;
            if (w.isRemote) return EnumActionResult.SUCCESS;
            boolean back = r == Rail.CONTROLLER_RAIL ? s.getValue(BlockControllerRail.BACKWARDS) : p.getHorizontalFacing().getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
            w.setBlockState(pos, block.getDefaultState().withProperty(SHAPE, d).withProperty(BlockControllerRail.BACKWARDS, back).withProperty(ModernProps.POWERED, w.isBlockPowered(pos)), 3);
            TileEntity t = w.getTileEntity(pos);
            if (t instanceof Tile) { ((Tile) t).rail = r; ((Tile) t).sync(); }
            w.playSound(null, pos, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 1, 1);
            if (!p.capabilities.isCreativeMode) p.getHeldItem(hand).shrink(1);
            return EnumActionResult.SUCCESS;
        }
    }
}
