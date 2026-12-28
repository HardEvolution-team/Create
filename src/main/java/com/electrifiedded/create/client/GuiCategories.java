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

/** The categories of a stock ticker, each made by a filter. */
public final class GuiCategories extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/stock_keeper_categories.png");
    private final Shop.CategoryMenu menu;
    private int scroll;
    private boolean editing;
    private int at;
    private Panel.Text name;
    public GuiCategories(Shop.CategoryMenu m) { super(m, 192, 80 + 18 + 33); menu = m; }
    private List<ItemStack> list() { return menu.tile.categories; }
    private void send(String what, int i, int to) { NBTTagCompound t = new NBTTagCompound(); t.setString("Do", what); t.setInteger("At", i); t.setInteger("To", to); if (what.equals("done")) t.setString("Name", name.value().equals(Panel.tr("gui.stock_ticker.new_category")) ? "" : name.value()); MenuMessages.send(menu.windowId, t); }
    private static String title(ItemStack s) { return s.isEmpty() ? Panel.tr("gui.stock_ticker.empty_category_name_placeholder") : s.getDisplayName(); }
    private void edit(int i) { editing = true; at = i; menu.shown = true; menu.hide(); send("edit", i, 0); again(); }
    private void done() { send("done", 0, 0); editing = false; menu.shown = false; menu.hide(); again(); }
    @Override public void initGui() { menu.shown = editing; menu.hide(); super.initGui(); }
    @Override
    protected void parts() {
        if (editing) {
            name = p.text(45, 25, 128, 14, 2, 3, 28, at < 0 || at >= list().size() ? Panel.tr("gui.stock_ticker.new_category") : title(list().get(at)));
            name.tips(() -> name.field.isFocused() ? Collections.emptyList() : Arrays.asList(Panel.head(Panel.tr("gui.stock_ticker.category_name")), Panel.hint("gui.schedule.lmb_edit")));
            p.icon(167, 59, Panel.CONFIRM, this::done);
            return;
        }
        p.icon(167, ySize - 25, Panel.CONFIRM, () -> mc.player.closeScreen());
        for (int i = 0; i <= list().size(); i++) {
            int y = 25 + i * 20 - scroll, k = i;
            if (y < 14 || y > 90) continue;
            if (i == list().size()) { p.area(7, y, 27, 18, b -> edit(-1)).tip(Panel.tr("gui.stock_ticker.new_category")); break; }
            p.area(20, y, 134, 18, b -> edit(k)).tips(() -> k >= list().size() ? Collections.emptyList() : Arrays.asList(title(list().get(k)), Panel.hint("gui.schedule.lmb_edit")));
            p.area(158, y, 18, 18, b -> { send("delete", k, 0); }).tip(Panel.tr("gui.stock_ticker.delete_category"));
            if (i > 0) p.area(179, y + 2, 8, 8, b -> send("move", k, isShiftKeyDown() ? 0 : k - 1)).tip(Panel.tr("gui.schedule.move_up"), Panel.hint("gui.stock_ticker.shift_moves_top"));
            if (i < list().size() - 1) p.area(179, y + 11, 8, 8, b -> send("move", k, isShiftKeyDown() ? list().size() - 1 : k + 1)).tip(Panel.tr("gui.schedule.move_down"), Panel.hint("gui.stock_ticker.shift_moves_bottom"));
        }
    }
    @Override public void updateScreen() { super.updateScreen(); if (!editing) again(); }
    @Override protected void scrolled(int mx, int my, int d) { if (editing) super.scrolled(mx, my, d); else scroll = MathHelper.clamp(scroll - d * 12, 0, Math.max(0, list().size() * 20 - 48)); }
    @Override protected void keyTyped(char c, int k) throws IOException { if (editing && (k == Keyboard.KEY_ESCAPE || k == Keyboard.KEY_RETURN || !p.typing() && k == mc.gameSettings.keyBindInventory.getKeyCode())) done(); else super.keyTyped(c, k); }
    private int frame(int y, int parts) { p.sheet(SHEET, 0, y, 32, 0, 192, 18); y += 18; if (parts == 0) { p.sheet(SHEET, 0, y, 32, 208, 192, 38); y += 38; } for (int i = 0; i < parts; i++) { p.sheet(SHEET, 0, y, 32, 32, 192, 20); y += 20; } p.sheet(SHEET, 0, y, 32, 79, 200, 33); return y; }
    @Override
    protected void behind(int mx, int my, float partial) {
        int y = frame(0, 4);
        p.sheet(SHEET, xSize - 6, y + 7, 238, 86, 14, 20);
        p.middle(new ItemStack(AllContent.STOCK_TICKER).getDisplayName(), 96, 4, 0x3D3C48);
        p.large(new ItemStack(AllContent.STOCK_TICKER), 204, ySize - 39, 3);
        if (editing) {
            drawGradientRect(0, 0, width, height, -1072689136, -804253680);
            frame(-5, 0);
            inventory(10, 88);
            p.middle(Panel.tr("gui.stock_ticker.category_editor"), 96, -1, 0x3D3C48);
            return;
        }
        GuiKeeper.cut(mc, guiLeft + 3, guiTop + 16, 184, 83, height);
        for (int i = 0; i <= list().size(); i++) {
            y = 25 + i * 20 - scroll;
            if (y < -10 || y > 110) continue;
            if (i == list().size()) { p.sheet(SHEET, 7, y, 38, 127, 27, 18); break; }
            p.sheet(SHEET, 7, y, 38, 159, 171, 18);
            if (i > 0) p.sheet(SHEET, 179, y + 2, 211, 160, 8, 8);
            if (i < list().size() - 1) p.sheet(SHEET, 179, y + 11, 211, 169, 8, 8);
            p.stack(list().get(i), guiLeft + 21, guiTop + y + 1);
            fontRenderer.drawString(fontRenderer.trimStringToWidth(title(list().get(i)), 112), guiLeft + 42, guiTop + y + 5, 0x656565);
        }
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
    }
    @Override
    protected void front(int mx, int my) {
        Slot s = getSlotUnderMouse();
        if (editing && s != null && s.slotNumber == GhostMenu.FIRST && !s.getHasStack() && mc.player.inventory.getItemStack().isEmpty()) drawHoveringText(Arrays.asList(Panel.head(Panel.tr("gui.stock_ticker.category_filter")), Panel.soft(Panel.tr("gui.stock_ticker.category_filter_tip")), Panel.soft(Panel.tr("gui.stock_ticker.category_filter_tip_1"))), mx, my);
    }
}
