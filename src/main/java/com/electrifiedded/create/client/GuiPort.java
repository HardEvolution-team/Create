/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.gui.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import com.electrifiedded.create.equipment.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.*;
import com.electrifiedded.archaiclib.modern.logistics.Stock;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.packages.*;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The packages in a port, its address, and whether it takes packages too. */
public final class GuiPort extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/frogport_and_mailbox.png");
    private final PackagePort.Tile tile;
    private final boolean frog;
    private boolean accepts;
    private String name;
    private Panel.Text text;
    public GuiPort(PackagePort.Menu m) { super(m, 220, 82 + 108); tile = m.tile; frog = tile instanceof PackagePort.Frog; accepts = tile.accepts; name = tile.address; }
    private String title() { return new ItemStack(tile.getBlockType()).getDisplayName(); }
    @Override
    protected void parts() {
        text = p.text(20, -13, 180, 14, 0, 2, 25, name).calling(s -> name = s);
        text.field.setTextColor(0x3D3C48);
        text.tips(() -> text.field.isFocused() ? Collections.emptyList() : Arrays.asList(Panel.head(Panel.tr("gui.package_port.catch_packages")), Panel.soft(Panel.tr("gui.package_port.catch_packages_empty")), Panel.soft(Panel.tr("gui.package_port.catch_packages_wildcard"))));
        p.icon(187, 58, Panel.CONFIRM, () -> mc.player.closeScreen());
        if (tile.target == null) return;
        Panel.Icon a = p.icon(37, 58, 193, () -> { accepts = true; again(); }), b = p.icon(55, 58, 192, () -> { accepts = false; again(); });
        a.lit = accepts; b.lit = !accepts;
        a.tip(Panel.tr("gui.package_port.send_and_receive"));
        b.tip(Panel.tr("gui.package_port.send_only"));
        ItemStack to = tile.target.station ? ItemStack.EMPTY : new ItemStack(AllContent.CHAIN_CONVEYOR);
        p.item(14, 59, () -> to);
    }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, frog ? -17 : -24, 0, frog ? 0 : 23, 214, frog ? 17 : 24);
        p.sheet(SHEET, 0, 0, 0, 47, 220, 82);
        if (tile.target != null) p.sheet(SHEET, 13, 58, 26, 55, 18, 18);
        boolean blank = name.isEmpty() && !text.field.isFocused();
        String s = blank ? title() : name;
        int w = fontRenderer.getStringWidth(s);
        text.field.x = 0;
        // the name stands in the middle
        text.x = Math.max(10, 107 - w / 2); text.w = Math.max(20, w + 12);
        if (blank) p.middle(s, 107, -11, 0x3D3C48);
        if (!text.field.isFocused()) p.sheet(SHEET, 107 + w / 2 + 5, -14, 230, 3, 13, 13);
        inventory(30, 90);
        p.large(new ItemStack(tile.getBlockType()), 226, 26, 4);
    }
    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Address", name);
        t.setBoolean("Accepts", accepts);
        TileMessages.send(tile, t);
    }
}
