/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.arm;

import com.electrifiedded.archaiclib.modern.kinetics.KineticText;
import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.archaiclib.modern.value.ChoiceBox;
import com.electrifiedded.archaiclib.modern.value.IValueBox;
import com.electrifiedded.archaiclib.modern.value.IValueHost;
import com.electrifiedded.archaiclib.modern.value.ValueBoxes;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TileArm extends TileKinetic implements IValueHost, TileMessages.Receiver, com.electrifiedded.archaiclib.modern.contraption.MoveRules.Turned {
    public enum Phase { SEARCH_INPUTS, MOVE_TO_INPUT, SEARCH_OUTPUTS, MOVE_TO_OUTPUT, DANCING }
    private static final int ROUND_ROBIN = 0, FORCED = 1, FIRST = 2, MOST_POINTS = 256;
    public final List<ArmPoint> inputs = new ArrayList<>(), outputs = new ArrayList<>();
    public ItemStack held = ItemStack.EMPTY;
    public Phase phase = Phase.SEARCH_INPUTS;
    public boolean goggles;
    private boolean locked;
    /** 0..1 on the way to the point */
    private float progress;
    private int index = -1, lastInput = -1, lastOutput = -1, wait, age;
    public final ChoiceBox mode = new ChoiceBox("create.logistics.when_multiple_outputs_available", "create.mechanical_arm.selection_mode.", new String[]{"round_robin", "forced_round_robin", "prefer_first"}, 68,
            f -> f.getAxis().isVertical() ? null : ValueBoxes.onSide(f, 8, ceiling() ? 13 : 3, 15.5), v -> sync());
    @Override public IValueBox valueOn(EnumFacing side) { return mode; }
    public boolean ceiling() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockArm && s.getValue(BlockArm.CEILING); }

    void lock(boolean on) { if (on != locked) { locked = on; wait = 0; sync(); } }
    /** a player took it out of the claw */
    void letGo() { held = ItemStack.EMPTY; phase = Phase.SEARCH_INPUTS; index = -1; sync(); }
    @Nullable
    private ArmPoint aim() {
        List<ArmPoint> l = phase == Phase.MOVE_TO_INPUT ? inputs : phase == Phase.MOVE_TO_OUTPUT ? outputs : null;
        return l == null || index < 0 || index >= l.size() ? null : l.get(index);
    }
    private float step() { return Math.min(256, Math.abs(speed())) / 1024; }

    // ---- work ----
    @Override
    protected void kineticTick() {
        progress = Math.min(1, progress + step());
        if (progress < 1) { ArmPoint p = phase == Phase.MOVE_TO_INPUT ? aim() : null; if (p != null && progress > 0) p.hold(world); return; }
        if (phase == Phase.MOVE_TO_INPUT) collect();
        else if (phase == Phase.MOVE_TO_OUTPUT) lay();
        // an idle arm need not ask every tick
        else if (wait-- <= 0) {
            wait = 3;
            if (phase == Phase.SEARCH_OUTPUTS) searchOutput();
            else { music(); if (!locked && speed() != 0) searchInput(); }
        }
    }
    private void music() {
        boolean on = false;
        for (List<ArmPoint> l : java.util.Arrays.asList(inputs, outputs)) for (ArmPoint p : l) {
            if (on || !world.isBlockLoaded(p.pos)) continue;
            IBlockState s = world.getBlockState(p.pos);
            on = s.getBlock() == Blocks.JUKEBOX && s.getValue(BlockJukebox.HAS_RECORD);
        }
        if (on == (phase == Phase.DANCING)) return;
        if (on) com.electrifiedded.create.AllAwards.give(this, "musical_arm");
        phase = on ? Phase.DANCING : Phase.SEARCH_INPUTS;
        sync();
    }
    private boolean there(ArmPoint p) { return world.isBlockLoaded(p.pos) && ArmPoint.kindOf(world, p.pos) != null; }
    /** how much of the slot fits somewhere */
    private int useful(ArmPoint p, int slot) {
        ItemStack s = p.extract(world, slot, 64, true), rest = s;
        for (ArmPoint o : outputs) { if (rest.isEmpty()) break; if (there(o)) rest = o.insert(world, rest, true); }
        return s.getCount() - rest.getCount();
    }
    private void searchInput() {
        int m = mode.value(), n = m == FORCED ? Math.min(lastInput + 2, inputs.size()) : inputs.size();
        for (int i = m == FIRST ? 0 : lastInput + 1; i < n; i++) {
            ArmPoint p = inputs.get(i);
            if (!there(p)) continue;
            for (int j = 0; j < p.slots(world); j++) if (useful(p, j) > 0) { go(Phase.MOVE_TO_INPUT, i); lastInput = i == inputs.size() - 1 ? -1 : i; return; }
        }
        if (m == ROUND_ROBIN && lastInput >= 0) { lastInput = -1; wait = 0; }
    }
    private void searchOutput() {
        int m = mode.value(), n = m == FORCED ? Math.min(lastOutput + 2, outputs.size()) : outputs.size();
        for (int i = m == FIRST ? 0 : lastOutput + 1; i < n; i++) {
            ArmPoint p = outputs.get(i);
            if (!there(p) || p.insert(world, held.copy(), true).getCount() == held.getCount()) continue;
            go(Phase.MOVE_TO_OUTPUT, i);
            lastOutput = i == outputs.size() - 1 ? -1 : i;
            return;
        }
        if (m == ROUND_ROBIN && lastOutput >= 0) { lastOutput = -1; wait = 0; }
    }
    private void go(Phase p, int i) { phase = p; index = i; progress = 0; sync(); }
    private void collect() {
        ArmPoint p = aim();
        Phase next = Phase.SEARCH_INPUTS;
        if (p != null && there(p)) for (int i = 0; i < p.slots(world); i++) {
            int n = useful(p, i);
            if (n <= 0) continue;
            held = p.extract(world, i, n, false);
            if (held.isEmpty()) continue;
            next = Phase.SEARCH_OUTPUTS;
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, .125f, .5f + world.rand.nextFloat() * .25f);
            break;
        }
        wait = 0;
        go(next, -1);
    }
    private void lay() {
        ArmPoint p = aim();
        if (p != null && there(p)) {
            int had = held.getCount();
            held = p.insert(world, held.copy(), false);
            if (held.getCount() < had) {
                com.electrifiedded.create.AllAwards.give(this, "mechanical_arm");
                if (outputs.size() >= 10) com.electrifiedded.create.AllAwards.give(this, "arm_many_targets");
                if (world.getBlockState(p.pos).getBlock() == com.electrifiedded.create.AllContent.BLAZE_BURNER) com.electrifiedded.create.AllAwards.give(this, "arm_blaze_burner");
            }
        }
        wait = 0;
        go(held.isEmpty() ? Phase.SEARCH_INPUTS : Phase.SEARCH_OUTPUTS, -1);
    }

    // ---- the places ----
    @Override
    public void tileMessage(EntityPlayer p, NBTTagCompound t) {
        // once, by the one who puts it down
        if (!inputs.isEmpty() || !outputs.isEmpty()) return;
        points(t);
        wait = 0;
        sync();
    }
    public static NBTTagCompound pack(BlockPos arm, Iterable<ArmPoint> l) {
        NBTTagList out = new NBTTagList();
        for (ArmPoint p : l) {
            NBTTagCompound n = new NBTTagCompound();
            BlockPos d = p.pos.subtract(arm);
            n.setIntArray("Pos", new int[]{d.getX(), d.getY(), d.getZ()});
            n.setString("Mode", p.take ? "TAKE" : "DEPOSIT");
            out.appendTag(n);
        }
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("InteractionPoints", out);
        return t;
    }
    public static boolean inRange(BlockPos arm, BlockPos p) { return p.distanceSq(arm) < CreateConfig.armRange * CreateConfig.armRange; }
    private void points(NBTTagCompound t) {
        inputs.clear();
        outputs.clear();
        for (NBTBase b : t.getTagList("InteractionPoints", 10)) {
            NBTTagCompound n = (NBTTagCompound) b;
            int[] d = n.getIntArray("Pos");
            if (d.length != 3 || inputs.size() + outputs.size() >= MOST_POINTS) continue;
            BlockPos p = pos.add(d[0], d[1], d[2]);
            boolean take = n.getString("Mode").equals("TAKE");
            if (inRange(pos, p)) (take ? inputs : outputs).add(new ArmPoint(p, take));
        }
    }
    /** they were read as if it had always stood here */
    @Override public void turnedBy(com.electrifiedded.archaiclib.modern.contraption.Placing p) { for (List<ArmPoint> l : java.util.Arrays.asList(inputs, outputs)) l.replaceAll(a -> new ArmPoint(pos.add(p.way(a.pos.subtract(pos))), a.take)); }
    /** saved data seen in a mirror */
    public static void mirror(NBTTagCompound t, net.minecraft.util.Mirror m) {
        for (NBTBase b : t.getTagList("InteractionPoints", 10)) { int[] d = ((NBTTagCompound) b).getIntArray("Pos").clone(); if (d.length == 3) { d[m == net.minecraft.util.Mirror.FRONT_BACK ? 0 : 2] *= -1; ((NBTTagCompound) b).setIntArray("Pos", d); } }
    }
    public List<ArmPoint> all() { List<ArmPoint> l = new ArrayList<>(inputs); l.addAll(outputs); return l; }

    @Override
    public boolean addHoverLines(List<String> l, boolean sneaking) {
        if (super.addHoverLines(l, sneaking)) return true;
        if (sneaking || age < 15 || !inputs.isEmpty() || !outputs.isEmpty()) return false;
        KineticText.line(l, 0, TextFormatting.GOLD + KineticText.tr("hint.mechanical_arm_no_targets.title"));
        for (String s : KineticText.hint(KineticText.tr("hint.mechanical_arm_no_targets"), 36)) KineticText.line(l, 0, s);
        return true;
    }

    // ---- client: from the last point over the rest position to the next ----
    private ArmPoint.Angles last = ArmPoint.REST, now = ArmPoint.REST, before = ArmPoint.REST;
    private float lastBase;
    private static float turn(float p, float a, float b) { return a + MathHelper.wrapDegrees(b - a) * p; }
    @Override
    protected void clientTick() {
        super.clientTick();
        age++;
        progress = Math.min(1, progress + step());
        before = now;
        ArmPoint p = aim();
        ArmPoint.Angles to = p == null || !world.isBlockLoaded(p.pos) ? null : p.angles(world, pos, ceiling()), from = progress < .5f ? last : ArmPoint.REST;
        float base = turn(progress, lastBase, to == null ? lastBase : to.base()), f = progress == 1 ? 1 : progress % .5f * 2;
        if (to == null || progress < .5f) to = ArmPoint.REST;
        now = new ArmPoint.Angles(base, from.lower() + (to.lower() - from.lower()) * f, from.upper() + (to.upper() - from.upper()) * f, turn(f, from.head() % 360, to.head() % 360));
    }
    public ArmPoint.Angles joints(float partial) {
        return new ArmPoint.Angles(turn(partial, before.base(), now.base()), before.lower() + (now.lower() - before.lower()) * partial, before.upper() + (now.upper() - before.upper()) * partial, turn(partial, before.head(), now.head()));
    }

    @Override public AxisAlignedBB getRenderBoundingBox() { return new AxisAlignedBB(pos).grow(3); }
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.merge(pack(pos, all()));
        t.setString("Phase", phase.name());
        t.setBoolean("Powered", locked);
        t.setBoolean("Goggles", goggles);
        t.setTag("HeldItem", held.writeToNBT(new NBTTagCompound()));
        t.setInteger("TargetPointIndex", index);
        t.setFloat("MovementProgress", progress);
        t.setInteger("ScrollValue", mode.value());
        t.setInteger("LastInput", lastInput);
        t.setInteger("LastOutput", lastOutput);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        ArmPoint was = aim();
        Phase old = phase;
        int oldIndex = index;
        points(t);
        phase = Phase.SEARCH_INPUTS;
        for (Phase p : Phase.values()) if (p.name().equals(t.getString("Phase"))) phase = p;
        locked = t.getBoolean("Powered");
        goggles = t.getBoolean("Goggles");
        held = new ItemStack(t.getCompoundTag("HeldItem"));
        index = t.hasKey("TargetPointIndex") ? t.getInteger("TargetPointIndex") : -1;
        progress = t.getFloat("MovementProgress");
        mode.set(t.getInteger("ScrollValue"));
        lastInput = t.hasKey("LastInput") ? t.getInteger("LastInput") : -1;
        lastOutput = t.hasKey("LastOutput") ? t.getInteger("LastOutput") : -1;
        if (world == null || !world.isRemote || old == phase && oldIndex == index) return;
        ArmPoint.Angles a = was == null ? null : was.angles(world, pos, ceiling());
        last = a == null ? ArmPoint.REST : a;
        if (a != null) lastBase = a.base();
    }
}
