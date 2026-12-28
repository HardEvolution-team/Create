package com.electrifiedded.create;

public class CommonProxy {
    public void openSequencer(com.electrifiedded.create.kinetics.TileSequencer t) {}
    public void armPlaced(net.minecraft.util.math.BlockPos p, net.minecraft.entity.EntityLivingBase by) {}
    public void armChooses(net.minecraft.util.math.BlockPos p) {}
    public void armForgets(net.minecraft.util.math.BlockPos p) {}
    public void openThreshold(com.electrifiedded.create.redstone.TileThreshold t) {}
    public void openFloor(com.electrifiedded.create.contraption.BlockElevator.BlockFloor.Tile t) {}
    public void openDisplayLink(com.electrifiedded.create.display.BlockDisplayLink.Tile t) {}
    public void openClipboard(@javax.annotation.Nullable net.minecraft.nbt.NBTTagCompound t, @javax.annotation.Nullable com.electrifiedded.create.equipment.Clipboard.Tile on, net.minecraft.util.EnumHand h) {}
    public void clipboardChanged(com.electrifiedded.create.equipment.Clipboard.Tile t) {}
    public void openWand(net.minecraft.item.ItemStack s, net.minecraft.util.EnumHand h) {}
    public void openShaper(net.minecraft.item.ItemStack s, net.minecraft.util.EnumHand h) {}
    public void controllerTurned() {}
    public void controllerBinds(net.minecraft.util.math.BlockPos p) {}
    public void openSchematic() {}
    public void portPlaced(net.minecraft.util.math.BlockPos p, net.minecraft.entity.EntityLivingBase by) {}
    public void chainUsed(net.minecraft.util.math.BlockPos p) {}
    public void stationScreen(com.electrifiedded.create.trains.Station.Tile t) {}
    public void carriageTick(com.electrifiedded.create.trains.EntityCarriage e, double way) {}
    /** a click on the driver's desk; true = was driving */
    public boolean driving(com.electrifiedded.create.trains.EntityCarriage e, net.minecraft.util.math.BlockPos p) { return false; }
    public void preInit() {}
    public void init() {}
}
