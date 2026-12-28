package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.kinetics.*;
import net.minecraft.util.EnumFacing;

public class TileGearbox extends TileKinetic implements ISplitShaft {
    @Override
    public float shaftFactor(EnumFacing side) {
        EnumFacing in = sourceSide();
        if (in == null) return 1;
        if (side.getAxis() == in.getAxis()) return side == in ? 1 : -1;
        return side.getAxisDirection() == in.getAxisDirection() ? -1 : 1;
    }
}
