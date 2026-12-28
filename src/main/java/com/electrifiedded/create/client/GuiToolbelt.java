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

/** The ring of the toolboxes around: which box, which compartment for the slot in the hand. */
final class GuiToolbelt extends GuiScreen {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/widgets.png");
    private static final int DEPOSIT = -7, OFF = -5, NONE = -1;
    private final List<Toolbox.Tile> boxes;
    @Nullable private Toolbox.Tile box;
    private final boolean lost;
    private boolean held, done;
    private int time, at = NONE;

    /** @param held the slot is filled from {@code box} now; no box and no boxes = that one is too far away */
    GuiToolbelt(List<Toolbox.Tile> boxes, @Nullable Toolbox.Tile box, boolean held) { this.boxes = boxes; this.box = box; this.held = held; lost = boxes.isEmpty() && box == null; }
    @Override public boolean doesGuiPauseGame() { return false; }
    @Override public void updateScreen() { time++; if (!done && !GuiToolbelt.down(ToolsClient.BELT.getKeyCode())) { apply(); mc.displayGuiScreen(null); } }
    static boolean down(int key) { return key != 0 && (key < 0 ? org.lwjgl.input.Mouse.isButtonDown(key + 100) : Keyboard.isKeyDown(key)); }
    private void send(@Nullable BlockPos p, int slot, boolean all) {
        NBTTagCompound t = new NBTTagCompound();
        if (p != null) t.setLong("Pos", p.toLong());
        t.setInteger("Slot", slot);
        t.setInteger("Hotbar", mc.player.inventory.currentItem);
        t.setBoolean("All", all);
        CreateNet.toServer("toolbox", t);
    }
    private void apply() {
        done = true;
        if (at == NONE) return;
        if (lost) { if (at == OFF) send(null, -1, false); return; }
        if (at == DEPOSIT) { if (box == null) for (Toolbox.Tile t : boxes) send(t.getPos(), -1, true); else send(box.getPos(), -1, true); return; }
        if (box == null) return;
        if (at == OFF) send(box.getPos(), -1, false);
        else if (at >= 0 && !box.box.kind[at].isEmpty() && box.box.count(at) > 0) send(box.getPos(), at, false);
    }
    private void sheet(int x, int y, int u, int v, int w, int h) { GlStateManager.color(1, 1, 1, 1); GlStateManager.enableBlend(); mc.getTextureManager().bindTexture(SHEET); drawTexturedModalRect(x, y, u, v, w, h); }
    private void item(ItemStack s, int x, int y) { RenderHelper.enableGUIStandardItemLighting(); itemRender.renderItemAndEffectIntoGUI(s, x, y); RenderHelper.disableStandardItemLighting(); GlStateManager.color(1, 1, 1, 1); }
    private void icon(int i, int x, int y) { GlStateManager.color(1, 1, 1, 1); GlStateManager.enableBlend(); mc.getTextureManager().bindTexture(new ResourceLocation("create:textures/gui/icons.png")); drawTexturedModalRect(x, y, i % 16 * 16, i / 16 * 16, 16, 16); }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        float f = MathHelper.clamp((time + partial) / 10, .01f, 1);
        int a = (int) (0x50 * Math.min(1, (time + partial) / 20));
        drawRect(0, 0, width, height, a << 24);
        int cx = width / 2, cy = height / 2, dx = mx - cx, dy = my - cy, d = dx * dx + dy * dy;
        at = d > 25 && d < 10000 ? MathHelper.floor((Math.toDegrees(Math.atan2(dy, dx)) + 360 + 157.5) % 360) / 45 : NONE;
        String tip = null;
        int out = (int) (10 * (1 - f) * (1 - f));
        if (lost) {
            tip = Panel.tr("toolbox.outOfRange");
            at = dx > -20 && dx < 20 && dy > -80 && dy < -20 ? OFF : NONE;
            sheet(cx - 12, cy - 12, 52, 98, 22, 22);
            item(new ItemStack(AllContent.TOOLBOXES.get(EnumDyeColor.BROWN)), cx - 9, cy - 9);
            sheet(cx - 12, cy - 52 + out, 0, 68, 22, 22);
            icon(168, cx - 9, cy - 49 + out);
            if (at == OFF) { sheet(cx - 13, cy - 53 + out, 27, 67, 24, 24); tip = TextFormatting.GOLD + Panel.tr("toolbox.detach"); }
        } else {
            if (dx > 60 && dx < 100 && dy > -20 && dy < 20) at = DEPOSIT;
            else if (held && d <= 150) at = OFF;
            int x = cx + 80 - out / 2;
            sheet(x - 12, cy - 12, 0, 68, 22, 22);
            icon(59, x - 9, cy - 9);
            if (at == DEPOSIT) { sheet(x - 13, cy - 13, 27, 67, 24, 24); tip = TextFormatting.GOLD + Panel.tr(box == null ? "toolbox.depositAll" : "toolbox.depositBox"); }
            for (int i = 0; i < 8; i++) {
                double r = Math.toRadians(i * 45 - 45);
                int sx = cx - 12 + (int) Math.round(Math.sin(r) * (40 - out)), sy = cy - 12 - (int) Math.round(Math.cos(r) * (40 - out));
                ItemStack s = box != null ? box.box.kind[i] : i < boxes.size() ? new ItemStack(boxes.get(i).getBlockType()) : ItemStack.EMPTY;
                if (s.isEmpty()) { sheet(sx, sy, 27, 98, 22, 22); continue; }
                boolean none = box != null && box.box.count(i) == 0;
                sheet(sx, sy, none ? 52 : 0, none ? 98 : 68, 22, 22);
                item(s, sx + 3, sy + 3);
                if (at == i && !none) { sheet(sx - 1, sy - 1, 27, 67, 24, 24); tip = box != null ? s.getDisplayName() : boxes.get(i).title().getFormattedText(); }
            }
            if (held) {
                sheet(cx - 12, cy - 12, 0, 68, 22, 22);
                icon(72, cx - 9, cy - 9);
                if (at == OFF) { sheet(cx - 13, cy - 13, 27, 67, 24, 24); tip = TextFormatting.GOLD + Panel.tr("toolbox.unequip", mc.player.getHeldItemMainhand().getDisplayName()); }
            }
        }
        if (tip != null) fontRenderer.drawStringWithShadow(tip, cx - fontRenderer.getStringWidth(tip) / 2f, height - 72, 0xFFFFFF);
    }
    private void finish() { apply(); ToolsClient.wait = 2; mc.displayGuiScreen(null); }
    @Override
    protected void mouseClicked(int x, int y, int b) {
        if (b == 0) {
            if (box == null && !lost && at >= 0) { if (at < boxes.size()) box = boxes.get(at); return; }
            if (at != NONE) finish();
        } else if (b == 1 && !lost && boxes.size() > 1 && box != null) {
            if (held && at == OFF) { send(box.getPos(), -1, false); held = false; box = null; }
            else if (!held) box = null;
        }
    }
    @Override
    protected void keyTyped(char c, int k) throws IOException {
        for (int i = 0; i < 8; i++) if (k == mc.gameSettings.keyBindsHotbar[i].getKeyCode()) {
            if (lost) return;
            if (box == null) { if (i < boxes.size()) box = boxes.get(i); }
            else if (box.box.count(i) > 0) { at = i; finish(); }
            return;
        }
        if (k == Keyboard.KEY_ESCAPE) { done = true; super.keyTyped(c, k); }
    }
}
