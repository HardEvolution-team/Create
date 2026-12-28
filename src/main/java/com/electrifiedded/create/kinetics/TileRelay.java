package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.kinetics.TileKinetic;
import com.electrifiedded.create.decor.Bracket;
import net.minecraft.nbt.NBTTagCompound;

/** Shaft and cogwheels; a bracket may hold them. */
public class TileRelay extends TileKinetic implements Bracket.Host, com.electrifiedded.archaiclib.modern.contraption.MoveRules.Turned {
    private final Bracket.Held held = new Bracket.Held();
    @Override public Bracket.Held heldBy() { return held; }
    @Override public void turnedBy(com.electrifiedded.archaiclib.modern.contraption.Placing p) { held.turn(p); }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { held.write(t); return super.writeToNBT(t); }
    @Override public void readFromNBT(NBTTagCompound t) { super.readFromNBT(t); held.read(t); }
}
