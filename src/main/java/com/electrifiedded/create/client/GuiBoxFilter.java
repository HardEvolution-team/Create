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

/** The address that a package filter looks for. */
public final class GuiBoxFilter extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/filters_2.png");
    private final Shop.FilterMenu menu;
    private Panel.Text text;
    public GuiBoxFilter(Shop.FilterMenu m) { super(m, 218, 79 + 4 + 108); menu = m; }
    private void send(String s) { NBTTagCompound t = new NBTTagCompound(); t.setString("Address", s); MenuMessages.send(menu.windowId, t); }
    @Override
    protected void parts() {
        text = p.text(42, 25, 133, 14, 2, 3, 25, menu.address()).calling(this::send);
        text.field.setFocused(true);
        p.icon(218 - 62, 79 - 24, Panel.TRASH, () -> { text.field.setText(""); send(""); });
        p.icon(218 - 33, 79 - 24, Panel.CONFIRM, () -> mc.player.closeScreen());
        ItemStack b = Box.plain();
        p.item(16, 23, () -> b);
    }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 0, 0, 218, 79);
        inventory(32, 83);
        p.middle(new ItemStack(AllContent.PACKAGE_FILTER).getDisplayName(), 105, 4, 0x3D3C48);
        p.large(new ItemStack(AllContent.PACKAGE_FILTER), 222, 30, 4);
    }
}
