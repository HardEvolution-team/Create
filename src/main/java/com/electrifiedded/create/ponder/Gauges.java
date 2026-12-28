/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.create.packages.FactoryGauge.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import java.util.function.Consumer;

/** What scenes do with factory gauges. */
public class Gauges {
    /** in the order of the slots of the port */
    protected enum PanelSlot { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }
    protected static final class FactoryPanelPosition {
        private final BlockPos pos; private final PanelSlot slot;
        public FactoryPanelPosition(BlockPos p, PanelSlot s) { pos = p; slot = s; }
        public BlockPos pos() { return pos; }
        public PanelSlot slot() { return slot; }
    }
    private static void on(SceneBuilder b, BlockPos p, PanelSlot s, Consumer<Panel> fn) { new CreateSceneBuilder(b).world().modifyBlockEntity(p, BE.FactoryPanel, be -> be.panel(s.ordinal(), fn)); }
    protected static void setPanelItem(SceneBuilder b, BlockPos p, PanelSlot s, ItemStack i) { on(b, p, s, q -> q.item = i.copy()); }
    protected static void setPanelPowered(SceneBuilder b, BlockPos p, PanelSlot s, boolean on) { on(b, p, s, q -> q.paused = on); }
    protected static void setPanelVisible(SceneBuilder b, BlockPos p, PanelSlot s, boolean on) { on(b, p, s, q -> q.active = on); }
    protected static void flash(SceneBuilder b, BlockPos p, PanelSlot s) { on(b, p, s, q -> q.glow = 1); }
    protected static void setPanelNotSatisfied(SceneBuilder b, BlockPos p, PanelSlot s) { on(b, p, s, q -> { q.count = 2; q.inStock = 1; q.satisfied = false; }); }
    protected static void setPanelSatisfied(SceneBuilder b, BlockPos p, PanelSlot s) { on(b, p, s, q -> { q.count = 1; q.inStock = 1; q.satisfied = true; }); }
    protected static void setPanelPassive(SceneBuilder b, BlockPos p, PanelSlot s) { on(b, p, s, q -> { q.count = 0; q.satisfied = false; }); }
    protected static void removePanelConnections(SceneBuilder b, BlockPos p, PanelSlot s) { on(b, p, s, q -> { q.inputs.clear(); q.links.clear(); }); }
    protected static void setArrowMode(SceneBuilder b, BlockPos p, PanelSlot s, BlockPos from, PanelSlot at, int bend) {
        on(b, p, s, q -> { Arrow a = q.inputs.get(new Spot(from, at.ordinal())); if (a == null) a = q.links.get(from); if (a != null) a.bend = bend; });
    }
    protected static void addPanelConnection(SceneBuilder b, BlockPos p, PanelSlot s, BlockPos from, PanelSlot at) {
        new CreateSceneBuilder(b).addInstruction(c -> {
            boolean gauge = BE.FactoryPanel.is(c.world, from);
            new Machine(c.world, p).panel(s.ordinal(), q -> { Spot k = new Spot(from, at.ordinal()); if (gauge) q.inputs.put(k, new Arrow(k)); else q.links.put(from, new Arrow(k)); });
        });
    }
    protected static void insertItemsIntoCrafter(CreateSceneBuilder b, BlockPos p, ItemStack s) { b.world().modifyBlockEntity(p, BE.MechanicalCrafter, be -> be.setItem(0, s)); }
}
