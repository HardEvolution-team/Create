/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create;

import com.electrifiedded.archaiclib.modern.advance.Awards;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.recipe.ItemApplication;
import com.electrifiedded.create.contraption.*;
import com.electrifiedded.create.equipment.*;
import com.electrifiedded.create.kinetics.BlockCogwheel;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;

/** Who gets which advancement; what they say and where they hang is read from the original jar. */
public final class AllAwards {
    private AllAwards() {}
    private static Awards all;
    private static final String FROM = "CreateMountedAt";

    static void init() {
        // no netherite, no armor trims, no beehives in 1.12
        all = Awards.install(Reference.MOD_ID, "create", AllRecipes.ALL).without("diving_suit_lava", "cardboard_armor_trim", "honey_drain")
                .icon("minecraft:amethyst_block", () -> new ItemStack(Blocks.OBSIDIAN)).icon("create:netherite_diving_helmet", () -> new ItemStack(Items.DIAMOND_HELMET))
                .icon("minecraft:chipped_anvil", () -> new ItemStack(Blocks.ANVIL, 1, 1)).icon("create:incomplete_track", () -> new ItemStack(com.electrifiedded.create.trains.BlockTrack.PLAIN))
                .icon("create:chocolate_bucket", () -> { net.minecraftforge.fluids.Fluid f = net.minecraftforge.fluids.FluidRegistry.getFluid("chocolate"); return f == null ? new ItemStack(Items.MILK_BUCKET) : net.minecraftforge.fluids.FluidUtil.getFilledBucket(new net.minecraftforge.fluids.FluidStack(f, 1000)); })
                .icon("minecraft:copper_ingot", () -> new ItemStack(com.electrifiedded.create.material.AllMaterials.COPPER_INGOT)).icon("minecraft:beehive", () -> new ItemStack(Blocks.HAY_BLOCK));
        MinecraftForge.EVENT_BUS.register(AllAwards.class);
        ItemApplication.MADE.add(AllAwards::cased);
        OpenEnd.drew = (w, p) -> give(w.getTileEntity(p), "water_supply");
        PipeReactions.meeting = (w, p) -> give(w.getTileEntity(p), "cross_streams");
    }
    public static void give(@Nullable EntityPlayer p, String id) { if (all != null) all.give(p, id); }
    /** to who placed it */
    public static void give(@Nullable TileEntity t, String id) { if (all != null) all.give(t, id); }

    public static void cased(@Nullable EntityPlayer p, Block b) {
        String n = b.getRegistryName() == null ? "" : b.getRegistryName().getPath();
        if (n.equals("andesite_casing") || n.equals("brass_casing") || n.equals("copper_casing")) give(p, n);
        else if (n.equals("railway_casing")) give(p, "train_casing_00");
    }
    /** a contraption with something on it that breaks blocks */
    public static void moved(@Nullable TileEntity t, Contraption c) {
        for (MovedBlock b : c.blocks.values()) {
            Block k = b.state.getBlock();
            if (k == AllContent.MECHANICAL_DRILL || k == AllContent.MECHANICAL_SAW || k == AllContent.HARVESTER || k == AllContent.PLOUGH || k == AllContent.MECHANICAL_ROLLER) { give(t, "contraption_actors"); return; }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent e) {
        IBlockState s = e.getPlacedBlock();
        if (!(s.getBlock() instanceof BlockCogwheel) || !(e.getEntity() instanceof EntityPlayer)) return;
        World w = e.getWorld();
        EnumFacing.Axis a = s.getValue(ModernProps.AXIS);
        // a big and a small one that touch
        for (BlockPos p : BlockPos.getAllInBox(e.getPos().add(-1, -1, -1), e.getPos().add(1, 1, 1))) {
            BlockPos d = p.subtract(e.getPos());
            if (Math.abs(d.getX()) + Math.abs(d.getY()) + Math.abs(d.getZ()) != 2 || (a == EnumFacing.Axis.X ? d.getX() : a == EnumFacing.Axis.Y ? d.getY() : d.getZ()) != 0) continue;
            IBlockState o = w.getBlockState(p);
            if (o.getBlock() instanceof BlockCogwheel && o.getBlock() != s.getBlock() && o.getValue(ModernProps.AXIS) == a) { give((EntityPlayer) e.getEntity(), "shifting_gears"); return; }
        }
    }
    @SubscribeEvent
    public static void worn(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || e.player.ticksExisted % 20 != 0) return;
        if (Cardboard.hidden(e.player)) give(e.player, "cardboard_armor");
        int n = (ItemExtendoGrip.is(e.player.getHeldItemMainhand()) ? 1 : 0) + (ItemExtendoGrip.is(e.player.getHeldItemOffhand()) ? 1 : 0);
        if (n > 0) give(e.player, "extendo_grip");
        if (n > 1) give(e.player, "extendo_grip_dual");
    }
    /** a long way on a contraption */
    @SubscribeEvent
    public static void rides(EntityMountEvent e) {
        if (e.getWorldObj().isRemote || !(e.getEntityMounting() instanceof EntityPlayer) || !(e.getEntityBeingMounted() instanceof EntityContraption)) return;
        NBTTagCompound t = e.getEntityMounting().getEntityData();
        Vec3d at = e.getEntityMounting().getPositionVector();
        if (e.isMounting()) { NBTTagCompound n = new NBTTagCompound(); n.setDouble("X", at.x); n.setDouble("Y", at.y); n.setDouble("Z", at.z); n.setInteger("Dim", e.getEntityMounting().dimension); t.setTag(FROM, n); return; }
        if (!t.hasKey(FROM)) return;
        NBTTagCompound n = t.getCompoundTag(FROM);
        t.removeTag(FROM);
        if (n.getInteger("Dim") == e.getEntityMounting().dimension && at.squareDistanceTo(n.getDouble("X"), n.getDouble("Y"), n.getDouble("Z")) > 5000d * 5000) give((EntityPlayer) e.getEntityMounting(), "long_travel");
    }
}
