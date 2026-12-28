/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.filter.client.GuiFilter;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.redstone.TileThreshold;
import com.electrifiedded.create.redstone.TileThreshold.Kind;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.*;

/** Two amounts, changed with the wheel or a click; sent a second after the last change and when it closes. */
final class GuiThreshold extends GuiScreen {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/threshold_switch.png");
    private static final int W = 182, H = 103;
    private final TileThreshold tile;
    private int on, off, left, top, wait;
    private boolean stacks;

    GuiThreshold(TileThreshold t) { tile = t; on = t.on; off = t.off; stacks = t.stacks; }

    @Override public boolean doesGuiPauseGame() { return false; }
    @Override
    public void initGui() {
        left = (width - W) / 2 - 20;
        top = (height - H) / 2;
        buttonList.clear();
        buttonList.add(new GuiFilter.Icon(0, left + W - 33, top + H - 24, 16, null));
        buttonList.add(new GuiFilter.Icon(1, left + W - 62, top + H - 24, 72, null));
    }

    private int step() { return tile.kind == Kind.FLUID ? 1000 : stacks ? 64 : 1; }
    private void send(boolean inverted) {
        wait = 0;
        NBTTagCompound t = new NBTTagCompound();
        tile.settings(t);
        t.setInteger("OnAboveAmount", on);
        t.setInteger("OffBelowAmount", off);
        t.setBoolean("InStacks", stacks);
        t.setBoolean("Inverted", inverted);
        TileMessages.send(tile, t);
    }

    /** row 0 = on, 1 = off; whole steps, off below on */
    private void change(int row, int by) {
        int s = step(), max = Math.max(s, tile.most / s * s);
        if (row == 0) { on = MathHelper.clamp((on / s + by) * s, s, max); off = Math.min(off, on - s); }
        else { off = MathHelper.clamp((off / s + by) * s, 0, max - s); on = Math.max(on, off + s); }
        wait = 20;
    }

    @Override
    public void updateScreen() {
        if (tile.isInvalid() || mc.player.getDistanceSqToCenter(tile.getPos()) > 64) { mc.displayGuiScreen(null); return; }
        if (wait > 0 && --wait == 0) send(tile.inverted);
    }
    @Override public void onGuiClosed() { if (wait > 0) send(tile.inverted); }
    @Override protected void actionPerformed(GuiButton b) { if (b.id == 0) mc.displayGuiScreen(null); else send(!tile.inverted); }

    private boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= left + x && my >= top + y && mx < left + x + w && my < top + y + h; }
    private int row(int mx, int my) { int w = tile.kind == Kind.ITEMS ? 48 : 103; return tile.kind == Kind.NONE ? -1 : in(mx, my, 48, 23, w, 18) ? 0 : in(mx, my, 48, 47, w, 18) ? 1 : -1; }
    private boolean onUnit(int mx, int my) { return tile.kind == Kind.ITEMS && in(mx, my, 100, 23, 52, 42); }
    private void unit() { stacks = !stacks; change(0, 0); change(1, 0); }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Integer.signum(Mouse.getEventDWheel()), x = Mouse.getEventX() * width / mc.displayWidth, y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (d == 0) return;
        if (row(x, y) >= 0) change(row(x, y), isShiftKeyDown() ? d * 10 : d);
        else if (onUnit(x, y)) unit();
    }
    @Override
    protected void mouseClicked(int x, int y, int b) throws IOException {
        super.mouseClicked(x, y, b);
        int d = b == 1 ? -1 : 1;
        if (row(x, y) >= 0) change(row(x, y), isShiftKeyDown() ? d * 10 : d);
        else if (onUnit(x, y)) unit();
    }

    private static String tr(String k, Object... a) { return I18n.format("create.gui.threshold_switch." + k, a); }
    private String unitName() { return I18n.format("create.schedule.condition.threshold." + (tile.kind == Kind.FLUID ? "buckets" : stacks ? "stacks" : "items")); }
    private String amount(int n) { return n / step() + " " + unitName(); }

    @Override
    public void drawScreen(int mx, int my, float partial) {
        drawDefaultBackground();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableBlend();
        mc.getTextureManager().bindTexture(SHEET);
        boolean items = tile.kind == Kind.ITEMS;
        drawTexturedModalRect(left, top, 0, 0, W, H);
        for (int i = 0; i < 2; i++) drawTexturedModalRect(left + 44, top + 21 + i * 24, 0, items ? 105 : 129, 115, 22);
        drawTexturedModalRect(left + 20, top + 20 + (tile.inverted != tile.gives ? 0 : 24), 0, 153, 24, 24);
        String t = tr("title");
        fontRenderer.drawString(t, left + (W - fontRenderer.getStringWidth(t)) / 2, top + 4, 0x592424);
        for (int i = 0; i < 2; i++) {
            int n = i == 0 ? on : off, y = top + 28 + i * 24;
            fontRenderer.drawStringWithShadow((i == 0 ? "\u2265 " : "\u2264 ") + (tile.kind == Kind.NONE ? "" : items ? String.valueOf(n / step()) : amount(n)), left + 53, y, 0xFFFFFF);
            if (items) fontRenderer.drawStringWithShadow(unitName(), left + 105, y, 0xFFFFFF);
        }
        super.drawScreen(mx, my, partial);

        IBlockState b = mc.world.getBlockState(tile.target());
        ItemStack shown = b.getBlock().getItem(mc.world, tile.target(), b);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(shown.isEmpty() ? new ItemStack(Blocks.BARRIER) : shown, left + 13, top + 80);
        for (int i = 0; i < 2; i++) torch(left + 24, top + 24 + i * 24, tile.inverted == (i == 1));
        GlStateManager.pushMatrix();
        GlStateManager.translate(left + W + 6, top + H - 56, 0);
        GlStateManager.scale(4, 4, 1);
        itemRender.renderItemIntoGUI(new ItemStack(AllContent.THRESHOLD_SWITCH), 0, 0);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();

        List<String> l = new ArrayList<>();
        if (in(mx, my, 13, 80, 16, 16)) {
            l.add(shown.isEmpty() ? tr("not_attached") : shown.getDisplayName());
            if (!shown.isEmpty() && tile.kind == Kind.NONE) l.add(TextFormatting.GRAY + tr("incompatible"));
            else if (tile.kind != Kind.NONE) { l.add(TextFormatting.DARK_AQUA + tr("currently", amount(tile.now))); l.add(TextFormatting.GRAY + tr("range_max", amount(tile.most))); }
        } else if (in(mx, my, 23, 24, 16, 16) || in(mx, my, 23, 48, 16, 16)) l.add(TextFormatting.BLUE + tr(in(mx, my, 23, 24, 16, 16) != tile.inverted ? "power_on_when" : "power_off_when"));
        else if (row(mx, my) >= 0) l.add(TextFormatting.BLUE + tr(row(mx, my) == 0 ? "upper_threshold" : "lower_threshold"));
        else if (onUnit(mx, my)) l.add(TextFormatting.BLUE + I18n.format("create.schedule.condition.threshold.item_measure"));
        else if (buttonList.get(1).isMouseOver()) l.add(tr("invert_signal"));
        if (!l.isEmpty()) drawHoveringText(l, mx, my);
    }

    /** upper row = above the first amount */
    private void torch(int x, int y, boolean lit) {
        mc.getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.color(1, 1, 1, 1);
        drawTexturedModalRect(x, y, mc.getTextureMapBlocks().getAtlasSprite(lit ? "minecraft:blocks/redstone_torch_on" : "minecraft:blocks/redstone_torch_off"), 16, 16);
    }
}
