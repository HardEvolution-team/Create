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

/** What a gauge shall watch, without having the item in the hand. */
public final class GuiGaugeItem extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/requester.png");
    public GuiGaugeItem(FactoryGauge.ItemMenu m) { super(m, 184, 88 + 108); }
    @Override protected void parts() { p.icon(184 - 40, 88 - 25, Panel.CONFIRM, () -> mc.player.closeScreen()); }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, -5, 0, 16, 160, 184, 88);
        inventory(5, 94);
        p.middle(Panel.tr("gui.factory_panel.place_item_to_monitor"), 184 / 2 - 5, 4, 0x3D3C48);
        p.large(new ItemStack(AllContent.FACTORY_GAUGE), 180, 48, 3);
    }
}
