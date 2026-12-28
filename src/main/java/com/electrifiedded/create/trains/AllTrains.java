/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.block.SoundType;

/** Everything on rails. */
public final class AllTrains {
    private AllTrains() {}
    public static BlockBogey SMALL_BOGEY, LARGE_BOGEY;
    public static Block FAKE_TRACK, STATION, SIGNAL, OBSERVER, CONTROLS;
    public static Item SCHEDULE;
    private static ModernSpec metal() { return ModernSpec.of(net.minecraft.block.material.Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0); }
    private static void tile(Class<? extends TileEntity> k, String id) { net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(k, new ResourceLocation(Reference.MOD_ID, id)); }

    public static void init(ModernContent c, Object mod) {
        BlockTrack.PLAIN = (BlockTrack) c.block("track", new BlockTrack(0), b -> new BlockTrack.ItemTrack(b));
        BlockTrack.TURN = (BlockTrack) c.blockOnly("track_turn", new BlockTrack(1));
        BlockTrack.PORTAL = (BlockTrack) c.blockOnly("track_portal", new BlockTrack(2));
        FAKE_TRACK = c.blockOnly("fake_track", new BlockTrack.Fake());
        SMALL_BOGEY = (BlockBogey) c.blockOnly("small_bogey", new BlockBogey(metal().noOcclusion(), false));
        LARGE_BOGEY = (BlockBogey) c.blockOnly("large_bogey", new BlockBogey(metal().noOcclusion(), true));
        STATION = c.block("track_station", new Station(metal().noOcclusion()), b -> new ItemRailTarget(b, Station.Point.class));
        SIGNAL = c.block("track_signal", new TrackSignal(metal().noOcclusion()), b -> new ItemRailTarget(b, SignalPoint.class));
        OBSERVER = c.block("track_observer", new TrackObserver(metal().noOcclusion()), b -> new ItemRailTarget(b, TrackObserver.Point.class));
        CONTROLS = c.block("controls", new TrainControls(metal().noOcclusion().cutout()));
        SCHEDULE = c.item("schedule", new ScheduleItem());
        tile(BlockTrack.Tile.class, "track");
        tile(BlockBogey.Tile.class, "bogey");
        tile(Station.Tile.class, "track_station");
        tile(TrackSignal.Tile.class, "track_signal");
        tile(TrackObserver.Tile.class, "track_observer");
        TrainSounds.HIGH = c.sound("whistle_train");
        TrainSounds.LOW = c.sound("whistle_train_low");
        TrainSounds.WHISTLE_HIGH = c.sound("whistle_train_manual");
        TrainSounds.WHISTLE_LOW = c.sound("whistle_train_manual_low");
        TrainSounds.CONFIRM = c.sound("confirm");
        TrainSounds.DENY = c.sound("deny");
        TrainSounds.TRAIN = c.sound("train");
        TrainSounds.CHUGGA = c.sound("train2");
        TrainSounds.STEAM = c.sound("train3");

        Station.Point.init();
        TrackObserver.Point.init();
        Railways.loader = Train::read;
        net.minecraftforge.fml.common.registry.EntityRegistry.registerModEntity(new ResourceLocation(Reference.MOD_ID, "carriage_contraption"), EntityCarriage.class, "create.carriage_contraption", 6, mod, 160, 3, false);
        Contraption.kind("create:carriage", EntityCarriage.Body::new);
        for (BlockBogey b : new BlockBogey[]{SMALL_BOGEY, LARGE_BOGEY}) MoveRules.drag(b, (k, w, p, s, f, q) -> {
            EnumFacing a = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, s.getValue(ModernProps.HORIZONTAL_AXIS));
            for (EnumFacing d : new EnumFacing[]{a, a.getOpposite()}) q.add(p.offset(d));
        });
        // rails turn with what is set down
        for (Block b : new Block[]{BlockTrack.PLAIN, BlockTrack.TURN, BlockTrack.PORTAL}) MoveRules.placed(b, (t, p) -> { if (t instanceof BlockTrack.Tile) ((BlockTrack.Tile) t).transform(p); });
        for (Block b : new Block[]{STATION, SIGNAL, OBSERVER}) MoveRules.placed(b, (t, p) -> { if (t instanceof RailTarget.Holder) ((RailTarget.Holder) t).railTarget().transform(v -> { BlockPos o = p.apply(BlockPos.ORIGIN); return p.apply(v).subtract(o); }, v -> p.apply(v).subtract(p.apply(Vec3d.ZERO))); });
        com.electrifiedded.create.contraption.SlidingDoors.stops(k -> {
            if (!(k instanceof EntityCarriage.Body) || !(k.entity instanceof EntityCarriage) || ((EntityCarriage) k.entity).carriage == null) return null;
            Station.Point s = ((EntityCarriage) k.entity).carriage.train.station();
            TileEntity t = s == null ? null : s.tile();
            return t instanceof Station.Tile ? ((Station.Tile) t).doors : null;
        });
        EntityCarriage.install();
        ItemRailTarget.install();
        ScheduleItem.install();
        com.electrifiedded.archaiclib.modern.map.MapMarks.kind(Station.MARK, new ResourceLocation("create:textures/map/decorations/station.png"), Station::mark);
        TrainControls.install();
        TrainDisplays.install();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(AllTrains.class);
    }

    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
    public static void tick(net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        Railways r = Railways.of(DimensionManager.getWorld(0));
        if (r == null) return;
        TrainControls.tick();
        r.tick();
    }
    public static void stopped() { TrainControls.stopped(); Station.AREAS.clear(); Railways.stopped(); }

    /** how rails and what stands beside them are printed */
    public static void schematics() {
        com.electrifiedded.archaiclib.modern.build.Printer.SETTINGS_OF.put(BlockTrack.Tile.class, new java.util.HashSet<>(java.util.Arrays.asList("Connections", "Smoothing")));
        for (Class<? extends TileEntity> k : java.util.Arrays.asList(Station.Tile.class, TrackSignal.Tile.class, TrackObserver.Tile.class))
            com.electrifiedded.archaiclib.modern.build.Printer.SETTINGS_OF.put(k, new java.util.HashSet<>(java.util.Arrays.asList("Rail", "RailCurve", "RailSegment", "RailFront", "RailStraight", "RailDir", "RailMirrored")));
        com.electrifiedded.archaiclib.modern.build.Schematic.MIRRORS.add((t, m) -> { if (t.hasKey("Connections", 9) && t.getTagList("Connections", 10).getCompoundTagAt(0).hasKey("Starts")) BlockTrack.Tile.mirror(t, m); if (t.hasKey("Rail", 4)) RailTarget.mirror(t, m); });
        com.electrifiedded.archaiclib.modern.build.Printer.LATER.add(s -> s.getBlock() == STATION || s.getBlock() == SIGNAL || s.getBlock() == OBSERVER);
        com.electrifiedded.archaiclib.modern.build.Printer.PLACED.add(t -> { if (t instanceof BlockTrack.Tile) ((BlockTrack.Tile) t).check(); });
        com.electrifiedded.archaiclib.modern.build.ItemCost.RULES.add(s -> s.getBlock() == FAKE_TRACK ? java.util.Collections.emptyList() : BlockTrack.is(s) ? java.util.Collections.singletonList(new net.minecraft.item.ItemStack(BlockTrack.PLAIN)) : null);
        com.electrifiedded.archaiclib.modern.build.ItemCost.EXTRAS.add((t, l) -> {
            for (net.minecraft.nbt.NBTBase b : t.getTagList("Connections", 10)) {
                com.electrifiedded.archaiclib.modern.rail.Curve c = com.electrifiedded.archaiclib.modern.rail.Curve.read((net.minecraft.nbt.NBTTagCompound) b, net.minecraft.util.math.BlockPos.ORIGIN);
                if (!c.primary) continue;
                l.add(com.electrifiedded.archaiclib.modern.build.ItemCost.Need.of(new net.minecraft.item.ItemStack(BlockTrack.PLAIN, c.cost())));
                if (c.girder) l.add(com.electrifiedded.archaiclib.modern.build.ItemCost.Need.of(new net.minecraft.item.ItemStack(com.electrifiedded.create.AllContent.GIRDER, c.cost() * 2)));
            }
        });
    }
}
