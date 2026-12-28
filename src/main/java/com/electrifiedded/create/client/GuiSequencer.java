/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.filter.client.GuiFilter;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.kinetics.TileSequencer;
import com.electrifiedded.create.kinetics.TileSequencer.Instruction;
import com.electrifiedded.create.kinetics.TileSequencer.Kind;
import com.electrifiedded.create.kinetics.TileSequencer.Pace;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Up to five instructions; wheel or click changes the field under the mouse. */
final class GuiSequencer extends GuiScreen {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/sequencer.png");
    private static final int W = 173, H = 161, ROW = 22;
    /** left edge and width of the three fields */
    private static final int[] X = {30, 88, 118}, WIDTH = {50, 28, 28};
    private final TileSequencer tile;
    private int left, top;
    private boolean changed;
    GuiSequencer(TileSequencer t) { tile = t; }

    @Override public boolean doesGuiPauseGame() { return false; }
    @Override
    public void initGui() {
        left = (width - W) / 2 - 20;
        top = (height - H) / 2;
        buttonList.clear();
        buttonList.add(new GuiFilter.Icon(0, left + W - 33, top + H - 24, 16, null));
    }
    @Override protected void actionPerformed(GuiButton b) { mc.displayGuiScreen(null); }
    @Override public void onGuiClosed() { if (changed && !tile.isInvalid()) TileMessages.send(tile, tile.instructions()); }
    @Override public void updateScreen() { if (tile.isInvalid() || mc.player.getDistanceSqToCenter(tile.getPos()) > 64) mc.displayGuiScreen(null); }

    /** row * 3 + field; -1 = none */
    private int field(int mx, int my) {
        for (int r = 0; r < tile.list.size(); r++) for (int f = 0; f < 3; f++) {
            Kind k = tile.list.get(r).kind;
            if (f == 1 && k.most == 0 || f == 2 && !k.turns()) continue;
            int x = left + X[f], y = top + 20 + r * ROW;
            if (mx >= x && my >= y && mx < x + WIDTH[f] && my < y + 18) return r * 3 + f;
        }
        return -1;
    }
    /** @param by 1 or -1 */
    private void change(int field, int by) {
        Instruction i = tile.list.get(field / 3);
        boolean shift = isShiftKeyDown();
        switch (field % 3) {
            case 0: kind(field / 3, Kind.values()[MathHelper.clamp(i.kind.ordinal() + by, 0, Kind.values().length - 1)]); break;
            case 1: {
                int s = shift ? i.kind.shiftStep : 1, v = i.value;
                if (i.kind == Kind.DELAY) { if (by < 0) v--; s = v < 20 ? shift ? 20 : 1 : shift ? 100 : 20; v = i.value; }
                i.value = MathHelper.clamp(shift || s > 1 ? (by > 0 ? v / s + 1 : (v - 1) / s) * s : v + by, 1, i.kind.most);
                break;
            }
            default: i.pace = Pace.values()[MathHelper.clamp(i.pace.ordinal() + by, 0, Pace.values().length - 1)];
        }
        changed = true;
    }
    private void kind(int row, Kind k) {
        Instruction i = tile.list.get(row);
        if (i.kind == k) return;
        i.kind = k;
        i.value = Math.max(1, k.standard);
        if (k == Kind.END) while (tile.list.size() > row + 1) tile.list.remove(tile.list.size() - 1);
        else if (row + 1 == tile.list.size() && row + 1 < TileSequencer.MOST) tile.list.add(new Instruction(Kind.END));
    }
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Integer.signum(Mouse.getEventDWheel()), f = d == 0 ? -1 : field(Mouse.getEventX() * width / mc.displayWidth, height - Mouse.getEventY() * height / mc.displayHeight - 1);
        // lists go down with the wheel, numbers up
        if (f >= 0) change(f, f % 3 == 1 ? d : -d);
    }
    @Override
    protected void mouseClicked(int x, int y, int b) throws IOException {
        super.mouseClicked(x, y, b);
        int f = field(x, y);
        if (f < 0) return;
        if (f % 3 == 1) { change(f, b == 1 ? -1 : 1); return; }
        // a click goes round
        Instruction i = tile.list.get(f / 3);
        int d = b == 1 ? -1 : 1;
        if (f % 3 == 0) kind(f / 3, Kind.values()[Math.floorMod(i.kind.ordinal() + d, Kind.values().length)]);
        else i.pace = Pace.values()[Math.floorMod(i.pace.ordinal() + d, Pace.values().length)];
        changed = true;
    }

    private static String tr(String k) { return I18n.format("create.gui.sequenced_gearshift." + k); }
    private static String value(Instruction i) { return i.kind == Kind.TURN_ANGLE ? i.value + "\u00b0" : i.kind == Kind.TURN_DISTANCE ? i.value + "m" : i.value >= 20 ? i.value / 20 + "s" : i.value + "t"; }
    private static int background(Kind k) { return k.turns() ? 16 : k == Kind.DELAY ? 60 : k == Kind.AWAIT ? 162 : 82; }
    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(SHEET);
        drawTexturedModalRect(left, top, 0, 0, W, H);
        for (int r = 0; r < TileSequencer.MOST; r++) drawTexturedModalRect(left, top + 16 + r * ROW, 0, r < tile.list.size() ? background(tile.list.get(r).kind) : 104, 162, ROW);
        for (int r = 0; r < tile.list.size(); r++) {
            Instruction i = tile.list.get(r);
            int y = top + 25 + r * ROW;
            fontRenderer.drawStringWithShadow(tr("instruction." + i.kind.key()), left + 36, y, 0xFFFFEE);
            if (i.kind.most > 0) { String v = value(i); fontRenderer.drawStringWithShadow(v, left + 102 - fontRenderer.getStringWidth(v) / 2f, y, 0xFFFFEE); }
            if (i.kind.turns()) fontRenderer.drawStringWithShadow(i.pace.label, left + 127, y, 0xFFFFEE);
        }
        String t = tr("title");
        fontRenderer.drawString(t, left + (W - 8) / 2 - fontRenderer.getStringWidth(t) / 2, top + 4, 0x592424);
        super.drawScreen(mx, my, partial);
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(left + W + 6, top + H - 56, 0);
        GlStateManager.scale(4, 4, 1);
        itemRender.renderItemIntoGUI(new ItemStack(AllContent.SEQUENCED_GEARSHIFT), 0, 0);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        int f = field(mx, my);
        if (f < 0) return;
        Instruction i = tile.list.get(f / 3);
        List<String> l = new ArrayList<>();
        l.add(TextFormatting.BLUE + tr(f % 3 == 0 ? "instruction" : f % 3 == 1 ? "instruction." + i.kind.key() + "." + i.kind.parameter : "speed"));
        if (f % 3 == 0) for (Kind k : Kind.values()) l.add((k == i.kind ? TextFormatting.WHITE + "-> " : TextFormatting.GRAY + "> ") + tr("instruction." + k.key() + ".descriptive"));
        if (f % 3 == 2) for (Pace p : Pace.values()) l.add((p == i.pace ? TextFormatting.WHITE + "-> " : TextFormatting.GRAY + "> ") + tr("speed." + p.name().toLowerCase(java.util.Locale.ROOT)));
        drawHoveringText(l, mx, my);
    }
}
