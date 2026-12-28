package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.kinetics.TileGenerator;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;

/** Turns for half a second after each use. */
public class TileHandCrank extends TileGenerator {
    private int inUse;
    private boolean backwards;
    /** client: the handle follows the shaft softly */
    private float handle, handleSpeed;

    public void crank(boolean back) {
        boolean change = inUse == 0 || back != backwards;
        inUse = 10;
        backwards = back;
        if (change) updateGenerated();
    }

    public float handleAngle(float partial) { return handle + partial * handleSpeed; }

    @Override
    public float generatedSpeed() {
        IBlockState s = rotorState();
        if (inUse == 0 || !(s.getBlock() instanceof BlockHandCrank)) return 0;
        return towards(backwards ? -BlockHandCrank.RPM : BlockHandCrank.RPM, s.getValue(ModernProps.FACING6));
    }

    @Override
    protected void kineticTick() {
        super.kineticTick();
        if (inUse > 0 && --inUse == 0) updateGenerated();
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        handleSpeed += (degreesPerTick(speed()) - handleSpeed) / 4;
        handle = (handle + handleSpeed) % 360;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound t) {
        t.setInteger("InUse", inUse);
        t.setBoolean("Backwards", backwards);
        return super.writeToNBT(t);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        inUse = t.getInteger("InUse");
        backwards = t.getBoolean("Backwards");
        super.readFromNBT(t);
    }
}
