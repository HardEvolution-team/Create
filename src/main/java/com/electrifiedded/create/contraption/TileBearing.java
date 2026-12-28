/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.contraption;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.value.*;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.*;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;

import javax.annotation.Nullable;
import java.util.List;

/** Mechanical bearing; also the base of the windmill. */
public class TileBearing extends TileGenerator implements IContraptionDriver, BlockBearing.IAssembler, IValueHost {
    @Nullable protected EntityDriven moved;
    protected float angle, before, drift;
    protected boolean running, pending;
    /** the speed is another one: a sequence, if any, counts from here */
    private boolean changed;
    /** degrees that a sequence still allows; -1 = no limit */
    private double limit = -1;
    @Nullable private String error;
    private final ChoiceBox mode = makeMode();

    protected ChoiceBox makeMode() { return new ChoiceBox("create.contraptions.movement_mode", "create.contraptions.movement_mode.", new String[]{"rotate_place", "rotate_place_returned", "rotate_never_place"}, 22, this::spot, v -> sync()); }
    protected final Vec3d spot(EnumFacing side) {
        EnumFacing f = facing();
        return side.getAxis() == f.getAxis() ? null : ValueBoxes.onSide(side, 8, 8, 15.5).subtract(new Vec3d(f.getDirectionVec()).scale(1 / 8d));
    }
    @Nullable @Override public IValueBox valueOn(EnumFacing side) { return mode; }

    protected EnumFacing facing() { IBlockState s = rotorState(); return s.getBlock() instanceof BlockBearing ? s.getValue(ModernProps.FACING6) : EnumFacing.UP; }
    protected boolean windmill() { return false; }
    protected float turningSpeed() { return speed(); }
    protected float step() { return isStalled() ? 0 : (limit < 0 ? degreesPerTick(turningSpeed()) : (float) MathHelper.clamp(degreesPerTick(turningSpeed()), -limit, limit)) + drift / 3; }
    protected boolean isStalled() { return moved != null && moved.contraption != null && moved.contraption.stalled; }
    protected boolean mayPlace() { return mode.value() == 0 || mode.value() == 1 && Math.abs(MathHelper.wrapDegrees(angle)) < 22.5f; }

    @Override public void toggle() { if (running) letGo(); else pending = true; }
    @Override public boolean isMoving() { return running; }

    @Override
    public void onSpeedChanged(float was) {
        super.onSpeedChanged(was);
        if (windmill()) return;
        pending = true;
        changed |= was != speed();
        // turned round: straight again, so that nothing creeps away from the grid
        if (moved != null && moved.contraption != null && Math.signum(was) != Math.signum(speed()) && speed() != 0 && was != 0) { angle = Math.round(angle); moved.contraption.stop(world); }
    }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        if (pending) {
            pending = false;
            if (changed || speed() == 0) limit = windmill() || speed() == 0 ? -1 : com.electrifiedded.create.kinetics.TileSequencer.limit(this, com.electrifiedded.create.kinetics.TileSequencer.Kind.TURN_ANGLE);
            changed = false;
            if (running) { if (windmill() || speed() == 0 && mayPlace()) letGo(); }
            else if (windmill() || speed() != 0) assemble();
        }
        turn();
        if (running && world.getTotalWorldTime() % 3 == 0) sync();
    }
    @Override protected void clientTick() { super.clientTick(); before = angle; turn(); drift /= 2; }

    private void turn() {
        if (!running) return;
        if (!isStalled()) { float by = step(); angle = (angle + by) % 360; if (limit >= 0) limit = Math.max(0, limit - Math.abs(by - drift / 3)); }
        if (moved == null) return;
        if (moved.isDead) { moved = null; if (!world.isRemote) { running = false; angle = 0; updateGenerated(); sync(); } return; }
        moved.around(facing().getAxis());
        moved.turnTo(angle);
    }

    protected void assemble() {
        BearingContraption c = new BearingContraption(facing(), windmill());
        error = null;
        try { if (!c.assemble(world, pos)) { sync(); return; } }
        catch (AssemblyException e) { error = e.pack(); sync(); return; }
        if (windmill()) com.electrifiedded.create.AllAwards.give(this, "windmill");
        if (c.sails() >= 128) com.electrifiedded.create.AllAwards.give(this, "windmill_maxed");
        com.electrifiedded.create.AllAwards.moved(this, c);
        c.removeFrom(world, BlockPos.ORIGIN);
        if (c.blocks.isEmpty()) return;
        moved = spawn(this, c, facing().getAxis());
        running = true;
        angle = 0;
        world.playSound(null, pos, AllContent.CONTRAPTION_ASSEMBLE, SoundCategory.BLOCKS, .5f, 1);
        sync();
        updateGenerated();
    }
    /** puts the entity of a contraption where its blocks were */
    static EntityDriven spawn(IContraptionDriver d, Contraption c, @Nullable EnumFacing.Axis a) {
        net.minecraft.world.World w = ((net.minecraft.tileentity.TileEntity) d).getWorld();
        EntityDriven e = new EntityDriven(w, d, c);
        e.around(a);
        e.put(new Vec3d(c.anchor));
        w.spawnEntity(e);
        e.seatFirstRiders();
        return e;
    }

    @Override
    public void letGo() {
        if (!running && moved == null) return;
        EntityDriven e = moved;
        if (e != null) { e.around(facing().getAxis()); e.turnTo(angle); e.disassemble(); world.playSound(null, pos, AllContent.CONTRAPTION_DISASSEMBLE, SoundCategory.BLOCKS, .5f, 1); }
        moved = null;
        running = false;
        angle = 0;
        if (isInvalid()) return;
        updateGenerated();
        sync();
    }

    @Override public void invalidate() { if (!isInvalid() && world != null && !world.isRemote) { rotorState(); super.invalidate(); letGo(); } else super.invalidate(); }

    // ---- driver ----

    @Override public BlockPos driverPos() { return pos; }
    @Override public boolean drives(EntityContraption e) { return moved == e; }
    @Override public void attachContraption(EntityDriven e) {
        if (!(e.contraption instanceof BearingContraption)) return;
        moved = e;
        if (!world.isRemote && !running) { running = true; angle = e.angle(); sync(); }
    }
    @Override public void contraptionStalled() { if (!world.isRemote) sync(); }
    @Override public boolean driverValid() { return !isInvalid(); }

    /** a scene moves it */
    public void show(float to) { angle = to; }
    public float shownAngle(float partial) { return before + MathHelper.wrapDegrees(angle - before) * partial; }

    // ---- data ----

    @Override
    public boolean addHoverLines(List<String> l, boolean sneaking) { return super.addHoverLines(l, sneaking) | errorLines(l, error); }
    static boolean errorLines(List<String> l, @Nullable String error) {
        if (error == null) return false;
        KineticText.line(l, 0, TextFormatting.GOLD + KineticText.tr("gui.assembly.exception"));
        for (String s : KineticText.hint(AssemblyException.text(error), 36)) KineticText.line(l, 0, s);
        return true;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setBoolean("Running", running);
        t.setFloat("Angle", angle);
        t.setInteger("ScrollValue", mode.value());
        if (error != null) t.setString("LastException", error);
        return super.writeToNBT(t);
    }
    @Override
    public void readFromNBT(NBTTagCompound t) {
        running = t.getBoolean("Running");
        angle = before = t.getFloat("Angle");
        mode.set(t.getInteger("ScrollValue"));
        error = t.hasKey("LastException") ? t.getString("LastException") : null;
        super.readFromNBT(t);
    }
    @Override
    public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) {
        float mine = angle, shown = before;
        boolean ran = running;
        super.onDataPacket(m, p);
        if (!running) { moved = null; return; }
        if (!ran) return;
        // glide to the server's angle
        drift = MathHelper.wrapDegrees(angle - mine);
        angle = mine;
        before = shown;
    }

    /** gives rotation as long as enough sails turn on it */
    public static class Windmill extends TileBearing {
        private int sails;
        @Override protected ChoiceBox makeMode() { return new ChoiceBox("create.contraptions.windmill.rotation_direction", "create.generic.", new String[]{"clockwise", "counter_clockwise"}, 19, this::spot, v -> { updateGenerated(); sync(); }); }
        @Override protected boolean windmill() { return true; }
        @Override
        public float generatedSpeed() {
            if (!running) return 0;
            if (moved != null && moved.contraption instanceof BearingContraption) sails = ((BearingContraption) moved.contraption).sails();
            int v = MathHelper.clamp(sails / CreateConfig.windmillSails, 1, 16);
            return ((ChoiceBox) valueOn(EnumFacing.UP)).value() == 0 ? v : -v;
        }
        @Override protected float turningSpeed() { return speed() == 0 ? 0 : world.isRemote ? speed() : generatedSpeed(); }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("LastGenerated", sails); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { sails = t.getInteger("LastGenerated"); super.readFromNBT(t); }
    }
}
