/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.filter.client.GuiFilter;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.contraption.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.*;

import java.io.IOException;
import java.util.*;

/** Short and long name of a floor, and which doors open there. */
final class GuiFloor extends GuiScreen {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/display_link.png");
    private static final int W = 233, H = 82;
    private final BlockElevator.BlockFloor.Tile tile;
    private SlidingDoors.Side doors;
    private GuiTextField name, about;
    private int left, top;

    GuiFloor(BlockElevator.BlockFloor.Tile t) { tile = t; doors = t.doors; }
    @Override public boolean doesGuiPauseGame() { return false; }
    @Override
    public void initGui() {
        left = (width - W - 30) / 2;
        top = (height - H) / 2;
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        buttonList.add(new GuiFilter.Icon(0, left + 200, top + 58, 16, null));
        name = field(name, 0, 23, 28, 4, tile.name);
        about = field(about, 1, 63, 140, 30, tile.about);
        if (!about.isFocused()) name.setFocused(true);
    }
    private GuiTextField field(GuiTextField old, int id, int x, int w, int most, String s) {
        GuiTextField f = new GuiTextField(id, fontRenderer, left + x, top + 30, w, 10);
        f.setEnableBackgroundDrawing(false);
        f.setMaxStringLength(most);
        f.setText(old == null ? s : old.getText());
        f.setFocused(old != null && old.isFocused());
        return f;
    }
    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        if (tile.isInvalid()) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setString("ShortName", name.getText());
        t.setString("LongName", about.getText());
        t.setString("DoorControl", doors.name());
        TileMessages.send(tile, t);
    }
    @Override protected void actionPerformed(GuiButton b) { mc.displayGuiScreen(null); }
    @Override public void updateScreen() { name.updateCursorCounter(); about.updateCursorCounter(); if (tile.isInvalid() || mc.player.getDistanceSqToCenter(tile.getPos()) > 64) mc.displayGuiScreen(null); }
    @Override
    protected void keyTyped(char c, int k) throws IOException {
        if (k == Keyboard.KEY_RETURN || k == Keyboard.KEY_NUMPADENTER) { mc.displayGuiScreen(null); return; }
        if (k == Keyboard.KEY_TAB) { boolean n = name.isFocused(); name.setFocused(!n); about.setFocused(n); return; }
        if (!name.textboxKeyTyped(c, k) && !about.textboxKeyTyped(c, k)) super.keyTyped(c, k);
    }
    private boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= left + x && my >= top + y && mx < left + x + w && my < top + y + h; }
    private void turn(int by) { SlidingDoors.Side[] l = SlidingDoors.Side.values(); doors = l[Math.floorMod(doors.ordinal() + by, l.length)]; }
    @Override
    protected void mouseClicked(int x, int y, int b) throws IOException {
        super.mouseClicked(x, y, b);
        if (in(x, y, 21, 23, 30, 18)) { name.setFocused(true); about.setFocused(false); }
        else if (in(x, y, 57, 23, 147, 18)) { about.setFocused(true); name.setFocused(false); about.mouseClicked(x, top + 32, b); }
        else if (in(x, y, 58, 57, 53, 16)) turn(b == 1 ? -1 : 1);
    }
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Integer.signum(Mouse.getEventDWheel());
        if (d != 0 && in(Mouse.getEventX() * width / mc.displayWidth, height - Mouse.getEventY() * height / mc.displayHeight - 1, 58, 57, 53, 16)) turn(-d);
    }
    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(SHEET);
        drawTexturedModalRect(left, top, 20, 172, W, H);
        String t = I18n.format("create.elevator_contact.title");
        fontRenderer.drawString(t, left + (W - 8) / 2 - fontRenderer.getStringWidth(t) / 2, top + 6, 0x2F3738);
        name.x = left + (name.getText().isEmpty() ? 34 : 36 - fontRenderer.getStringWidth(name.getText()) / 2);
        name.drawTextBox();
        about.drawTextBox();
        fontRenderer.drawStringWithShadow(I18n.format(doors.key() + ".short"), left + 62, top + 62, 0xFFFFFF);
        super.drawScreen(mx, my, partial);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(new ItemStack(com.electrifiedded.create.decor.AllDecor.DOORS.get(3)), left + 37, top + 58);
        GlStateManager.pushMatrix();
        GlStateManager.translate(left + W + 6, top + H - 56, 0);
        GlStateManager.scale(4, 4, 1);
        itemRender.renderItemIntoGUI(new ItemStack(AllContent.REDSTONE_CONTACT), 0, 0);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        List<String> l = new ArrayList<>();
        String edit = TextFormatting.DARK_GRAY.toString() + TextFormatting.ITALIC + I18n.format("create.gui.schedule.lmb_edit");
        if (in(mx, my, 21, 23, 30, 18)) { l.add(TextFormatting.BLUE + I18n.format("create.elevator_contact.floor_identifier")); l.add(edit); }
        else if (in(mx, my, 57, 23, 147, 18)) { l.add(TextFormatting.BLUE + I18n.format("create.elevator_contact.floor_description")); l.add(TextFormatting.GRAY + I18n.format("create.crafting_blueprint.optional")); l.add(edit); }
        else if (in(mx, my, 58, 57, 53, 16)) {
            l.add(TextFormatting.BLUE + I18n.format("create.contraption.door_control"));
            for (SlidingDoors.Side s : SlidingDoors.Side.values()) l.add((s == doors ? TextFormatting.WHITE + "-> " : TextFormatting.GRAY + "> ") + I18n.format(s.key()));
            l.add(TextFormatting.DARK_GRAY + I18n.format("create.contraption.door_control.player_facing", I18n.format("create.contraption.door_control." + mc.player.getHorizontalFacing().getName() + ".short")));
        }
        if (!l.isEmpty()) drawHoveringText(l, mx, my);
    }
}
