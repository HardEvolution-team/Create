package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;

/** With a redstone signal the far end stands still (clutch) or turns the other way (gearshift). */
public class TileClutch extends TileKinetic implements ISplitShaft {
    protected float poweredFactor() { return 0; }

    @Override
    public float shaftFactor(EnumFacing side) {
        IBlockState s = rotorState();
        return hasSource() && side != sourceSide() && s.getBlock() instanceof BlockGearshift && s.getValue(ModernProps.POWERED) ? poweredFactor() : 1;
    }

    public static class Gearshift extends TileClutch {
        @Override protected float poweredFactor() { return -1; }
    }
}
