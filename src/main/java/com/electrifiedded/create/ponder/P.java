/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.ponder.*;
import net.minecraft.util.EnumFacing;

import java.util.*;

/** Properties of the blocks of the original, and their values. */
public final class P {
    private P() {}
    public enum HeatLevel { NONE, SMOULDERING, FADING, KINDLED, SEETHING }
    public enum SelectionMode { SPLIT, FORCED_SPLIT, ROUND_ROBIN, FORCED_ROUND_ROBIN, PREFER_NEAREST, RANDOMIZE, SYNCHRONIZE }
    public enum FlameType { REGULAR, SOUL }
    public enum BeltPart { START, MIDDLE, END, PULLEY }
    public enum RailShape { NORTH_SOUTH, EAST_WEST }
    public enum CartAssembleRailType { REGULAR, POWERED_RAIL, DETECTOR_RAIL, ACTIVATOR_RAIL, CONTROLLER_RAIL }
    public enum PistonType { NORMAL { @Override public String toString() { return "normal"; } }, STICKY }
    public enum DoubleBlockHalf { UPPER, LOWER }
    public enum WallSide { NONE, LOW, TALL }
    public enum WhistleSize { SMALL, MEDIUM, LARGE }
    public enum WhistleExtenderShape { SINGLE, DOUBLE, DOUBLE_CONNECTED }
    public enum SignalType { ENTRY_SIGNAL, CROSS_SIGNAL }
    public enum TankShape { PLAIN, WINDOW, WINDOW_NW, WINDOW_SW, WINDOW_NE, WINDOW_SE }
    public enum ChuteShape { INTERSECTION, WINDOW, NORMAL, ENCASED }
    public enum FunnelShape { RETRACTED, EXTENDED, PUSHING, PULLING }

    public static final Prop<EnumFacing> FACING = Prop.of("facing", EnumFacing.class);
    public static final Prop<EnumFacing.Axis> AXIS = Prop.of("axis", EnumFacing.Axis.class);
    public static final Prop<Integer> AGE = Prop.number("age", 0, 7), HONEY_LEVEL = Prop.number("honey_level", 0, 5), LEVEL = Prop.number("level", 0, 5),
            POWER = Prop.number("power", 0, 15), STATE = Prop.number("state", 0, 5);
    public static final Prop<Boolean> ASSEMBLING = b("assembling"), AXIS_ALONG_FIRST_COORDINATE = b("axis_along_first"), CALLING = b("calling"), CASING = b("casing"),
            NORTH = b("north"), EAST = b("east"), SOUTH = b("south"), WEST = b("west"), UP = b("up"), DOWN = b("down"), ENABLED = b("enabled"), EXTENDED = b("extended"),
            EXTRACTING = b("extracting"), HAS_BE = b("entity"), INVERTED = b("inverted"), LINKED = b("linked"), OPEN = b("open"), POWERED = b("powered"), POWERING = b("powering"),
            RECEIVER = b("receiver"), STICKY_TOP = b("sticky_top"), STICKY_BOTTOM = b("sticky_bottom"), STICKY_NORTH = b("sticky_north"), STICKY_EAST = b("sticky_east"),
            STICKY_SOUTH = b("sticky_south"), STICKY_WEST = b("sticky_west"), TOP_SHAFT = b("top_shaft"), VISIBLE = b("visible"), VIRTUAL = b("virtual");
    public static final Prop<HeatLevel> HEAT_LEVEL = Prop.of("blaze", HeatLevel.class);
    public static final Prop<FlameType> FLAME_TYPE = Prop.of("flame_type", FlameType.class);
    public static final Prop<BeltPart> PART = Prop.of("part", BeltPart.class);
    public static final Prop<Pointing> POINTING = Prop.of("pointing", Pointing.class);
    public static final Prop<RailShape> RAIL_SHAPE = Prop.of("rail_shape", RailShape.class);
    public static final Prop<CartAssembleRailType> RAIL_TYPE = Prop.of("rail_type", CartAssembleRailType.class);
    public static final Prop<DoubleBlockHalf> HALF = Prop.of("half", DoubleBlockHalf.class);
    public static final Prop<WallSide> SOUTH_WALL = Prop.of("south", WallSide.class);
    public static final Prop<WhistleSize> SIZE = Prop.of("size", WhistleSize.class);
    public static final Prop<PistonType> PISTON_TYPE = Prop.of("type", PistonType.class);
    public static final Prop<SignalType> SIGNAL_TYPE = Prop.of("type", SignalType.class);
    public static final Prop<TankShape> TANK_SHAPE = Prop.of("shape", TankShape.class);
    public static final Prop<ChuteShape> CHUTE_SHAPE = Prop.of("shape", ChuteShape.class);
    public static final Prop<FunnelShape> FUNNEL_SHAPE = Prop.of("shape", FunnelShape.class);
    public static final Prop<WhistleExtenderShape> WHISTLE_SHAPE = Prop.of("shape", WhistleExtenderShape.class);
    public static final List<Prop<Boolean>> SIDES = Arrays.asList(DOWN, UP, NORTH, SOUTH, WEST, EAST);
    private static Prop<Boolean> b(String n) { return Prop.bool(n); }
}
