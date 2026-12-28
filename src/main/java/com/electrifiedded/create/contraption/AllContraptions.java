/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.multi.IMultiTile;
import com.electrifiedded.create.*;
import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.fluids.TileTank;
import com.electrifiedded.create.kinetics.*;
import com.electrifiedded.create.logistics.*;
import com.electrifiedded.create.processing.BlockMechanicalDrill;
import com.electrifiedded.create.steam.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Blocks that move other blocks, and how the rest of Create behaves on the way. */
public final class AllContraptions {
    private AllContraptions() {}
    private static ModernSpec stone() { return ModernSpec.stone().noOcclusion(); }
    private static ModernSpec wood() { return ModernSpec.wood().noOcclusion(); }
    private static void tile(Class<? extends TileEntity> k, String id) { GameRegistry.registerTileEntity(k, new ResourceLocation(Reference.MOD_ID, id)); }

    public static void init(ModernContent c) {
        AllContent.MECHANICAL_BEARING = c.block("mechanical_bearing", new BlockBearing(stone(), TileBearing::new));
        AllContent.WINDMILL_BEARING = c.block("windmill_bearing", new BlockBearing(stone(), TileBearing.Windmill::new));
        AllContent.CLOCKWORK_BEARING = c.block("clockwork_bearing", new BlockBearing(stone(), TileClockworkBearing::new));
        tile(TileBearing.class, "mechanical_bearing");
        tile(TileBearing.Windmill.class, "windmill_bearing");
        tile(TileClockworkBearing.class, "clockwork_bearing");
        StressValues.impact(AllContent.MECHANICAL_BEARING, 4);
        StressValues.impact(AllContent.CLOCKWORK_BEARING, 4);
        StressValues.capacity(AllContent.WINDMILL_BEARING, 512);

        AllContent.SAIL_FRAME = c.block("sail_frame", new BlockSail(wood(), null));
        for (EnumDyeColor d : EnumDyeColor.values()) {
            BlockSail b = new BlockSail(wood(), d);
            String id = (d == EnumDyeColor.SILVER ? "light_gray" : d.getName()) + "_sail";
            AllContent.SAILS.put(d, d == EnumDyeColor.WHITE ? c.block(id, b) : c.blockOnly(id, b));
        }
        AllContent.LINEAR_CHASSIS = c.block("linear_chassis", new BlockChassis(ModernSpec.wood(), false));
        AllContent.SECONDARY_LINEAR_CHASSIS = c.block("secondary_linear_chassis", new BlockChassis(ModernSpec.wood(), false));
        AllContent.RADIAL_CHASSIS = c.block("radial_chassis", new BlockChassis(ModernSpec.wood(), true));
        tile(BlockChassis.Tile.class, "chassis");
        AllContent.STICKER = c.block("sticker", new BlockSticker(stone()));
        tile(BlockSticker.Tile.class, "sticker");
        AllContent.HARVESTER = c.block("mechanical_harvester", new BlockAttachedActor(ModernSpec.of(Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0).noOcclusion().cutout(), true));
        AllContent.PLOUGH = c.block("mechanical_plough", new BlockAttachedActor(ModernSpec.of(Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0).noOcclusion().cutout(), false));
        tile(BlockAttachedActor.Tile.class, "harvester");
        AllContent.MECHANICAL_ROLLER = c.block("mechanical_roller", new BlockRoller(ModernSpec.of(Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0).noOcclusion().cutout()));
        tile(BlockRoller.Tile.class, "mechanical_roller");
        AllContent.MINECART_COUPLING = c.item("minecart_coupling", new ItemCoupling());
        com.electrifiedded.archaiclib.modern.cart.CartLinks.install();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ItemCoupling.class);
        AllContent.MECHANICAL_PISTON = c.block("mechanical_piston", new BlockPiston(stone(), false));
        AllContent.STICKY_MECHANICAL_PISTON = c.block("sticky_mechanical_piston", new BlockPiston(stone(), true));
        AllContent.PISTON_POLE = c.block("piston_extension_pole", new BlockPiston.Pole(stone()));
        AllContent.PISTON_HEAD = c.blockOnly("mechanical_piston_head", new BlockPiston.Head(stone()));
        tile(TilePiston.class, "mechanical_piston");
        AllContent.ROPE_PULLEY = c.block("rope_pulley", new BlockPulley(stone()));
        AllContent.ROPE = c.blockOnly("rope", new BlockRope(ModernSpec.of(Material.CLOTH, SoundType.CLOTH).strength(.25f, 4).noOcclusion(), false));
        AllContent.PULLEY_MAGNET = c.blockOnly("pulley_magnet", new BlockRope(stone(), true));
        tile(TilePulley.class, "rope_pulley");
        AllContent.GANTRY_SHAFT = c.block("gantry_shaft", new BlockGantryShaft(stone()));
        AllContent.GANTRY_CARRIAGE = c.block("gantry_carriage", new BlockGantryCarriage(stone()));
        tile(BlockGantryShaft.Tile.class, "gantry_shaft");
        tile(BlockGantryCarriage.Tile.class, "gantry_pinion");
        for (Block b : new Block[]{AllContent.MECHANICAL_PISTON, AllContent.STICKY_MECHANICAL_PISTON, AllContent.ROPE_PULLEY}) StressValues.impact(b, 4);
        Contraption.kind("create:piston", TilePiston.Moved::new);
        Contraption.kind("create:pulley", TilePulley.Moved::new);
        Contraption.kind("create:gantry", EntityGantry.Moved::new);
        AllContent.STORAGE_INTERFACE = c.block("portable_storage_interface", new BlockInterface(stone(), false));
        AllContent.FLUID_INTERFACE = c.block("portable_fluid_interface", new BlockInterface(stone(), true));
        tile(BlockInterface.Tile.class, "portable_storage_interface");
        AllContent.CONTRAPTION_CONTROLS = c.block("contraption_controls", new BlockControls(stone()));
        tile(BlockControls.Tile.class, "contraption_controls");
        AllContent.CONTROLLER_RAIL = c.block("controller_rail", new BlockControllerRail());
        AllContent.CART_ASSEMBLER = c.block("cart_assembler", new BlockCartAssembler(), BlockCartAssembler.Placer::new);
        AllContent.MINECART_ANCHOR = c.blockOnly("minecart_anchor", new com.electrifiedded.archaiclib.modern.block.ModernBlock(stone().noCollision()));
        tile(BlockCartAssembler.Tile.class, "cart_assembler");
        Contraption.kind("create:mounted", EntityCart.Moved::new);
        AllContent.MINECART_CONTRAPTION = c.item("minecart_contraption", new EntityCart.Packed(net.minecraft.entity.item.EntityMinecart.Type.RIDEABLE));
        AllContent.FURNACE_MINECART_CONTRAPTION = c.item("furnace_minecart_contraption", new EntityCart.Packed(net.minecraft.entity.item.EntityMinecart.Type.FURNACE));
        AllContent.CHEST_MINECART_CONTRAPTION = c.item("chest_minecart_contraption", new EntityCart.Packed(net.minecraft.entity.item.EntityMinecart.Type.CHEST));
        for (net.minecraft.item.Item i : new net.minecraft.item.Item[]{AllContent.MINECART_CONTRAPTION, AllContent.FURNACE_MINECART_CONTRAPTION, AllContent.CHEST_MINECART_CONTRAPTION}) i.setCreativeTab(null);
        AllContent.NOZZLE = c.block("nozzle", new com.electrifiedded.create.processing.BlockNozzle(stone()));
        tile(com.electrifiedded.create.processing.BlockNozzle.Tile.class, "nozzle");
        AllContent.ELEVATOR_PULLEY = c.block("elevator_pulley", new BlockElevator(stone()));
        AllContent.ELEVATOR_CONTACT = c.blockOnly("elevator_contact", new BlockElevator.BlockFloor(ModernSpec.stone()));
        tile(TileElevator.class, "elevator_pulley");
        tile(BlockElevator.BlockFloor.Tile.class, "elevator_contact");
        StressValues.impact(AllContent.ELEVATOR_PULLEY, 4);
        Contraption.kind("create:elevator", TileElevator.Moved::new);
        AllContent.WEIGHTED_EJECTOR = c.block("weighted_ejector", new com.electrifiedded.create.logistics.BlockEjector(stone()), com.electrifiedded.create.logistics.BlockEjector.Placer::new);
        tile(com.electrifiedded.create.logistics.TileEjector.class, "weighted_ejector");
        StressValues.impact(AllContent.WEIGHTED_EJECTOR, 2);
        AllContent.CUCKOO_CLOCK = c.block("cuckoo_clock", new com.electrifiedded.create.kinetics.BlockCuckooClock(wood(), false));
        AllContent.MYSTERIOUS_CUCKOO_CLOCK = c.block("mysterious_cuckoo_clock", new com.electrifiedded.create.kinetics.BlockCuckooClock(wood(), true));
        tile(com.electrifiedded.create.kinetics.BlockCuckooClock.Tile.class, "cuckoo_clock");
        StressValues.impact(AllContent.CUCKOO_CLOCK, 1);
        StressValues.impact(AllContent.MYSTERIOUS_CUCKOO_CLOCK, 1);
        AllContent.SUPER_GLUE = c.item("super_glue", new ItemSuperGlue());
        AllContent.CONTRAPTION_ASSEMBLE = c.sound("contraption_assemble");
        AllContent.CONTRAPTION_DISASSEMBLE = c.sound("contraption_disassemble");

        Contraption.kind("create:bearing", BearingContraption::new);
        Contraption.kind("create:clockwork", BearingContraption.Hand::new);
        rules();
    }

    private static boolean facing(IBlockState s, EnumFacing f) { return s.getValue(ModernProps.FACING6) == f; }

    private static void rules() {
        // ---- what moves ----
        MoveRules.allowed((s, w, p) -> {
            if (s.getBlock() instanceof BlockChassis) return true;
            if (s.getBlock() == AllContent.CART_ASSEMBLER || s.getBlock() == Blocks.OBSIDIAN) return false;
            if (s.getBlock() == Blocks.MOB_SPAWNER) return true;
            TileEntity t = w.getTileEntity(p);
            return t instanceof BlockBearing.IAssembler ? !((BlockBearing.IAssembler) t).isMoving() : null;
        });
        MoveRules.brittle(s -> s.getBlock() instanceof BlockWhistle || s.getBlock() instanceof BlockWhistlePipe || s.getBlock() instanceof BlockBeltFunnel ? Boolean.TRUE : null);
        MoveRules.attached((s, w, p, f) -> {
            Block b = s.getBlock();
            if (b instanceof BlockAttachedActor) return s.getValue(ModernProps.FACING4) == f.getOpposite();
            if (b instanceof BlockHandCrank) return facing(s, f.getOpposite());
            if (b instanceof BlockSail) return s.getValue(ModernProps.FACING6).getAxis() != f.getAxis();
            if (b instanceof BlockSticker && s.getValue(BlockSticker.EXTENDED)) return facing(s, f) && !MoveRules.isLoose(w.getBlockState(p.offset(f)), f.getOpposite());
            if (b instanceof BlockWhistlePipe) return f == EnumFacing.DOWN;
            return null;
        });
        MoveRules.loose((s, f) -> {
            Block b = s.getBlock();
            if (b == AllContent.MECHANICAL_DRILL || b == AllContent.MECHANICAL_SAW || b == AllContent.MECHANICAL_BEARING) return facing(s, f);
            if (b instanceof BlockAttachedActor) return s.getValue(ModernProps.FACING4) == f;
            if (b instanceof BlockSail) return s.getValue(ModernProps.FACING6).getAxis() == f.getAxis();
            if (b == AllContent.ROPE_PULLEY) return f == EnumFacing.DOWN;
            if (b == AllContent.PISTON_POLE || b == AllContent.PISTON_HEAD) return s.getValue(ModernProps.FACING6).getAxis() != f.getAxis();
            if (b instanceof BlockSticker && !s.getValue(BlockSticker.EXTENDED)) return facing(s, f);
            return null;
        });

        // ---- what comes along ----
        for (Block b : new Block[]{AllContent.LINEAR_CHASSIS, AllContent.SECONDARY_LINEAR_CHASSIS, AllContent.RADIAL_CHASSIS}) MoveRules.drag(b, BlockChassis::drag);
        MoveRules.drag(AllContent.STICKER, (c, w, p, s, forced, q) -> { if (s.getValue(BlockSticker.EXTENDED)) { EnumFacing f = s.getValue(ModernProps.FACING6); if (!MoveRules.isLoose(w.getBlockState(p.offset(f)), f.getOpposite())) q.add(p.offset(f)); } });
        for (Block b : new Block[]{AllContent.MECHANICAL_BEARING, AllContent.WINDMILL_BEARING, AllContent.CLOCKWORK_BEARING})
            MoveRules.drag(b, (c, w, p, s, forced, q) -> q.add(p.offset(s.getValue(ModernProps.FACING6))));
        for (Block b : new Block[]{AllContent.MECHANICAL_PISTON, AllContent.STICKY_MECHANICAL_PISTON, AllContent.PISTON_POLE, AllContent.PISTON_HEAD}) MoveRules.drag(b, (c, w, p, s, forced, q) -> {
            for (EnumFacing f : EnumFacing.VALUES) if (f.getAxis() == s.getValue(ModernProps.FACING6).getAxis() && BlockPiston.follows(w, p, f)) q.add(p.offset(f));
        });
        MoveRules.drag(AllContent.ROPE_PULLEY, (c, w, p, s, forced, q) -> { BlockPos n = p.down(); while (w.getBlockState(n).getBlock() instanceof BlockRope) { q.add(n); n = n.down(); } if (!n.equals(p.down())) q.add(n); });
        MoveRules.drag(AllContent.GANTRY_CARRIAGE, (c, w, p, s, forced, q) -> q.add(p.offset(s.getValue(ModernProps.FACING6).getOpposite())));
        MoveRules.drag(AllContent.GANTRY_SHAFT, (c, w, p, s, forced, q) -> {
            EnumFacing a = s.getValue(ModernProps.FACING6);
            for (EnumFacing f : EnumFacing.VALUES) {
                IBlockState o = w.getBlockState(p.offset(f));
                if (f.getAxis() == a.getAxis() ? o.getBlock() == AllContent.GANTRY_SHAFT && facing(o, a) : o.getBlock() == AllContent.GANTRY_CARRIAGE && facing(o, f)) q.add(p.offset(f));
            }
        });
        MoveRules.drag(Blocks.CHEST, AllContraptions::chest);
        MoveRules.drag(Blocks.TRAPPED_CHEST, AllContraptions::chest);
        MoveRules.drag(AllContent.BELT, (c, w, p, s, forced, q) -> {
            TileEntity t = w.getTileEntity(p);
            BlockPos first = t instanceof com.electrifiedded.create.belt.TileBelt ? ((com.electrifiedded.create.belt.TileBelt) t).firstBlock() : null;
            java.util.List<BlockPos> l = first == null ? null : BlockBelt.chain(w, first);
            if (l != null) for (BlockPos n : l) q.add(n);
        });
        for (Block b : com.electrifiedded.create.decor.AllDecor.SEATS.values()) MoveRules.drag(b, (c, w, p, s, forced, q) -> c.seat(w, p));

        // ---- what changes on the way ----
        MoveRules.capture((b, t, w, p) -> {
            IBlockState s = b.state;
            if (s.getBlock() == AllContent.REDSTONE_CONTACT) s = s.withProperty(ModernProps.POWERED, false);
            else if (s.getBlock() == AllContent.POWERED_SHAFT) return new MovedBlock(b.pos, AllContent.SHAFT.getDefaultState().withProperty(ModernProps.AXIS, s.getValue(ModernProps.AXIS)), null);
            return new MovedBlock(b.pos, s, b.nbt);
        });
        MoveRules.standIn(AllContent.POWERED_SHAFT, AllContent.SHAFT);
        MoveRules.store(TileVault.class, t -> ((TileVault) t).items);
        MoveRules.store(TileTank.class, t -> ((TileTank) t).isOrigin() ? ((TileTank) t).tank : null);
        MoveRules.store(BlockCreativeCrate.Tile.class, t -> t.getCapability(net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null));

        // ---- what works on the way ----
        MoveRules.part(AllContent.MECHANICAL_DRILL, new Actors.Drill(BlockMechanicalDrill.DRILL));
        MoveRules.part(AllContent.MECHANICAL_SAW, new Actors.Saw(BlockMechanicalDrill.SAW));
        MoveRules.part(AllContent.HARVESTER, new Actors.Harvester());
        MoveRules.part(AllContent.PLOUGH, new Actors.Plough());
        MoveRules.part(AllContent.MECHANICAL_ROLLER, new BlockRoller.Moving());
        SlidingDoors doors = new SlidingDoors();
        for (Block b : com.electrifiedded.create.decor.AllDecor.DOORS) { MoveRules.part(b, doors); MoveRules.use(b, (p, h, l, f, e) -> MoveRules.swing(p, l, e)); }
        MoveRules.part(AllContent.DEPLOYER, new Hands.Deployer());
        MoveRules.part(AllContent.REDSTONE_CONTACT, new Hands.Contact());
        for (Block b : new Block[]{AllContent.STORAGE_INTERFACE, AllContent.FLUID_INTERFACE}) MoveRules.part(b, new BlockInterface.Moving());
        BlockControls.Moving controls = new BlockControls.Moving();
        MoveRules.part(AllContent.CONTRAPTION_CONTROLS, controls);
        MoveRules.use(AllContent.CONTRAPTION_CONTROLS, controls);
    }

    private static void chest(Contraption c, World w, BlockPos p, IBlockState s, EnumFacing forced, Contraption.Search q) {
        for (EnumFacing f : EnumFacing.HORIZONTALS) if (w.getBlockState(p.offset(f)).getBlock() == s.getBlock()) q.add(p.offset(f));
    }
}
