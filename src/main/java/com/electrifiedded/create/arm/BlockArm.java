/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.arm;

import com.electrifiedded.archaiclib.modern.block.ModernSpec;
import com.electrifiedded.archaiclib.modern.kinetics.BlockKinetic;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.CreateMod;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** Carries items between the places that were clicked with it before it was put down. */
public class BlockArm extends BlockKinetic {
    public static final PropertyBool CEILING = PropertyBool.create("ceiling");
    public BlockArm(ModernSpec s) {
        super(s, TileArm::new, CEILING);
        shape(b -> b.getValue(CEILING) ? box(0, 2, 0, 16, 16, 16) : box(0, 0, 0, 16, 14, 16));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(BlockArm.class);
    }
    @Nullable public static TileArm at(World w, BlockPos p) { TileEntity t = w.getTileEntity(p); return t instanceof TileArm ? (TileArm) t : null; }
    @Override public Axis rotorAxis(IBlockState s) { return Axis.Y; }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos pos, IBlockState s, EnumFacing side) { return false; }
    @Override public Cog cog(IBlockState s) { return Cog.SMALL; }
    @Override protected IBlockState wrenchTurn(IBlockState s, EnumFacing side) { return s; }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase p) { return getDefaultState().withProperty(CEILING, side == EnumFacing.DOWN); }
    /** the client that chose the places sends them */
    @Override public void onBlockPlacedBy(World w, BlockPos pos, IBlockState s, EntityLivingBase p, ItemStack st) { super.onBlockPlacedBy(w, pos, s, p, st); if (w.isRemote) CreateMod.proxy.armPlaced(pos, p); }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState s, EntityPlayer p, EnumHand hand, EnumFacing side, float x, float y, float z) {
        TileArm t = at(w, pos);
        ItemStack held = p.getHeldItem(hand);
        if (t == null || held.getItem() instanceof WrenchItem) return false;
        if (held.getItem() == AllContent.GOGGLES && !t.goggles) { t.goggles = true; if (!w.isRemote) t.sync(); return true; }
        if (t.held.isEmpty()) return false;
        if (w.isRemote) return true;
        ItemStack out = t.held;
        t.letGo();
        ItemHandlerHelper.giveItemToPlayer(p, out);
        return true;
    }
    private static void signal(World w, BlockPos pos) { TileArm t = w.isRemote ? null : at(w, pos); if (t != null) t.lock(w.isBlockPowered(pos)); }
    @Override public void onBlockAdded(World w, BlockPos pos, IBlockState s) { super.onBlockAdded(w, pos, s); signal(w, pos); }
    @Override public void neighborChanged(IBlockState s, World w, BlockPos pos, Block b, BlockPos from) { super.neighborChanged(s, w, pos, b, from); signal(w, pos); }
    @Override
    public void breakBlock(World w, BlockPos pos, IBlockState s) {
        TileArm t = at(w, pos);
        if (t != null && !w.isRemote) InventoryHelper.spawnItemStack(w, pos.getX(), pos.getY(), pos.getZ(), t.held);
        super.breakBlock(w, pos, s);
    }

    // ---- choosing places with the item; the client keeps the list ----
    private static boolean chooses(EntityPlayer p, World w, BlockPos pos) { return p != null && !p.isSpectator() && p.getHeldItemMainhand().getItem() == net.minecraft.item.Item.getItemFromBlock(AllContent.MECHANICAL_ARM) && ArmPoint.kindOf(w, pos) != null; }
    @SubscribeEvent
    public static void choose(PlayerInteractEvent.RightClickBlock e) {
        if (!chooses(e.getEntityPlayer(), e.getWorld(), e.getPos())) return;
        if (e.getWorld().isRemote && e.getHand() == EnumHand.MAIN_HAND) CreateMod.proxy.armChooses(e.getPos());
        e.setCanceled(true);
        e.setCancellationResult(EnumActionResult.SUCCESS);
    }
    @SubscribeEvent
    public static void forget(PlayerInteractEvent.LeftClickBlock e) {
        if (!chooses(e.getEntityPlayer(), e.getWorld(), e.getPos())) return;
        if (e.getWorld().isRemote) CreateMod.proxy.armForgets(e.getPos());
        e.setCanceled(true);
    }
}
