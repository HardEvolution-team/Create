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

/** The pages of a clipboard. */
final class GuiClipboard extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/clipboard.png"), WIDGETS = new ResourceLocation("create:textures/gui/widgets.png");
    @Nullable final Clipboard.Tile tile;
    private final EnumHand hand;
    private List<List<Clipboard.Entry>> pages;
    private int page, editing = -1, cursor, time;
    private boolean fixed;

    GuiClipboard(@Nullable NBTTagCompound t, @Nullable Clipboard.Tile tile, EnumHand hand) { super(256, 256); this.tile = tile; this.hand = hand; load(t); page = t == null ? 0 : MathHelper.clamp(t.getInteger("Page"), 0, pages.size() - 1); if (now().isEmpty() && !fixed) begin(0); }
    void load(@Nullable NBTTagCompound t) { pages = Clipboard.pages(t); fixed = t != null && t.getBoolean("ReadOnly"); if (pages.isEmpty()) pages.add(new ArrayList<>()); page = Math.min(page, pages.size() - 1); if (editing >= now().size()) editing = -1; }
    private List<Clipboard.Entry> now() { return pages.get(page); }
    private void begin(int i) { while (now().size() <= i) now().add(new Clipboard.Entry(false, "")); editing = i; cursor = now().get(i).text.length(); if (height() > 185) { now().remove(i); editing = -1; } }

    // ---- lines ----

    private static boolean address(String s) { return s.startsWith("#") && !s.substring(1).trim().isEmpty(); }
    private int wide(Clipboard.Entry e) { return e.icon.isEmpty() ? 150 : 134; }
    /** where each line of the text begins */
    private List<Integer> breaks(String s, int most) {
        List<Integer> l = new ArrayList<>();
        l.add(0);
        int from = 0, space = -1;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\n') { l.add(from = i + 1); space = -1; continue; }
            if (c == ' ') space = i;
            if (fontRenderer.getStringWidth(s.substring(from, i + 1)) > most) { from = space > from ? space + 1 : i; l.add(from); space = -1; }
        }
        return l;
    }
    private int high(Clipboard.Entry e) { return Math.max(12, breaks(e.text, wide(e)).size() * 9 + 3); }
    private int height() { if (fontRenderer == null) return 0; int n = 0; for (Clipboard.Entry e : now()) n += high(e); return n; }

    @Override
    protected void parts() {
        p.top -= 8;
        p.icon(234, 153, 116, () -> { editing = -1; if (!fixed) now().removeIf(e -> e.checked); live(); }).tip(Panel.tr("gui.clipboard.erase_checked"));
        p.icon(234, 175, 4, this::close).tip(Panel.tr("station.close"));
        p.area(176, 229, 23, 13, b -> turn(1));
        p.area(53, 229, 23, 13, b -> turn(-1));
    }
    private void turn(int by) {
        int n = page + by;
        if (n < 0 || n >= Clipboard.PAGES || fixed && n >= pages.size()) return;
        editing = -1;
        if (n >= pages.size()) pages.add(new ArrayList<>());
        page = n;
        if (by < 0) { boolean blank = true; for (Clipboard.Entry e : pages.get(n + 1)) blank &= e.text.trim().isEmpty(); if (blank && !fixed) pages.remove(n + 1); }
        if (now().isEmpty() && !fixed) begin(0);
        mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1));
    }
    @Override protected void scrolled(int mx, int my, int d) { turn(-d); }

    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 0, 0, 256, 256);
        int x = p.left, y = p.top;
        fontRenderer.drawString(I18n.format("book.pageIndicator", page + 1, pages.size()), x + 150, y + 9, 0x43FFFFFF);
        ResourceLocation book = new ResourceLocation("textures/gui/book.png");
        if (page < Clipboard.PAGES - 1 && (!fixed || page + 1 < pages.size())) p.sheet(book, 176, 229, mx >= x + 176 && mx < x + 199 && my >= y + 229 && my < y + 242 ? 23 : 0, 192, 23, 13);
        if (page > 0) p.sheet(book, 53, 229, mx >= x + 53 && mx < x + 76 && my >= y + 229 && my < y + 242 ? 23 : 0, 205, 23, 13);
        for (int i = 0; i < now().size(); i++) {
            Clipboard.Entry e = now().get(i);
            boolean a = address(e.text) && i != editing;
            if (address(e.text)) p.sheet(WIDGETS, 44, y - p.top + 50, e.checked ? 125 : 116, 7, 8, 8);
            else { fontRenderer.drawString("\u25A1", x + 45, y + 51, e.checked ? 0x668D7F6B : 0xFF8D7F6B); if (e.checked) fontRenderer.drawString("\u2714", x + 45, y + 50, 0xFF31B25D); }
            int in = e.icon.isEmpty() ? 0 : 16;
            if (in > 0) p.stack(e.icon, x + 54, y + 46);
            List<Integer> l = breaks(e.text, wide(e));
            for (int k = 0; k < l.size(); k++) {
                int from = l.get(k), to = k + 1 < l.size() ? l.get(k + 1) : e.text.length();
                String s = e.text.substring(from, to).replace("\n", "");
                if (a && k == 0) s = s.substring(1).trim();
                fontRenderer.drawString(s, x + 58 + in, y + 50 + k * 9, e.checked && i != editing ? a ? 0x668D7F6B : 0xFF31B25D : 0xFF311A00);
                if (i == editing && cursor >= from && (cursor < to || k + 1 == l.size()) && time / 6 % 2 == 0) {
                    int cx = x + 58 + in + fontRenderer.getStringWidth(e.text.substring(from, cursor).replace("\n", ""));
                    drawRect(cx, y + 49 + k * 9, cx + 1, y + 58 + k * 9, 0xFF000000);
                }
            }
            GlStateManager.color(1, 1, 1, 1);
            y += Math.max(12, l.size() * 9 + 3);
        }
    }

    // ---- input ----

    @Override
    protected void mouseClicked(int mx, int my, int b) throws IOException {
        if (p.press(mx, my, b) || b != 0) return;
        int x = mx - p.left - 45, y = my - p.top - 49;
        if (x < 0 || x > 183 || y < 0 || y > 190) { editing = -1; return; }
        for (int i = 0; i <= now().size(); i++) {
            if (i == now().size()) { if (!fixed && x > 10 && !(i > 0 && now().get(i - 1).text.isEmpty())) begin(i); else editing = -1; return; }
            Clipboard.Entry e = now().get(i);
            int h = high(e);
            if (y >= h) { y -= h; continue; }
            if (x < 11) {
                editing = -1;
                e.checked ^= true;
                mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(e.checked ? AllEquipment.TICK : AllEquipment.ERASE, .95f));
                live();
            } else if (!fixed) {
                editing = i;
                List<Integer> l = breaks(e.text, wide(e));
                int k = MathHelper.clamp(y / 9, 0, l.size() - 1), from = l.get(k), to = k + 1 < l.size() ? l.get(k + 1) - 1 : e.text.length();
                cursor = from + fontRenderer.trimStringToWidth(e.text.substring(from, Math.max(from, to)), Math.max(0, x - 11 - (e.icon.isEmpty() ? 0 : 16))).length();
            }
            return;
        }
    }
    private void put(String s) {
        Clipboard.Entry e = now().get(editing);
        String was = e.text;
        e.text = was.substring(0, cursor) + s + was.substring(cursor);
        if (height() > 185 || e.text.length() > 512) { e.text = was; return; }
        cursor += s.length();
    }
    @Override
    protected void keyTyped(char c, int k) throws IOException {
        if (k == Keyboard.KEY_PRIOR) { turn(-1); return; }
        if (k == Keyboard.KEY_NEXT) { turn(1); return; }
        if (editing < 0 || k == Keyboard.KEY_ESCAPE) { super.keyTyped(c, k); return; }
        Clipboard.Entry e = now().get(editing);
        cursor = Math.min(cursor, e.text.length());
        if (isKeyComboCtrlV(k)) { put(getClipboardString().replace("\r", "")); return; }
        if (isKeyComboCtrlC(k) || isKeyComboCtrlX(k)) { setClipboardString(e.text); if (isKeyComboCtrlX(k)) { e.text = ""; cursor = 0; } return; }
        switch (k) {
            case Keyboard.KEY_RETURN: case Keyboard.KEY_NUMPADENTER:
                if (isShiftKeyDown()) put("\n");
                else if (isCtrlKeyDown()) editing = -1;
                else { if (editing + 1 >= now().size() || !now().get(editing + 1).text.isEmpty()) now().add(editing + 1, new Clipboard.Entry(false, "")); if (height() > 185) now().remove(editing + 1); else { editing++; cursor = now().get(editing).text.length(); } }
                break;
            case Keyboard.KEY_BACK:
                if (e.text.isEmpty() && now().size() > 1) { now().remove(editing); editing = Math.max(0, editing - 1); cursor = now().get(editing).text.length(); }
                else if (cursor > 0) { int to = isCtrlKeyDown() ? Math.max(0, e.text.lastIndexOf(' ', cursor - 2)) : cursor - 1; e.text = e.text.substring(0, to) + e.text.substring(cursor); cursor = to; }
                break;
            case Keyboard.KEY_DELETE: if (cursor < e.text.length()) e.text = e.text.substring(0, cursor) + e.text.substring(cursor + 1); break;
            case Keyboard.KEY_LEFT: cursor = Math.max(0, cursor - 1); break;
            case Keyboard.KEY_RIGHT: cursor = Math.min(e.text.length(), cursor + 1); break;
            case Keyboard.KEY_UP: if (editing > 0) { editing--; cursor = Math.min(cursor, now().get(editing).text.length()); } break;
            case Keyboard.KEY_DOWN: if (editing + 1 < now().size()) { editing++; cursor = Math.min(cursor, now().get(editing).text.length()); } break;
            case Keyboard.KEY_HOME: cursor = 0; break;
            case Keyboard.KEY_END: cursor = e.text.length(); break;
            default: if (ChatAllowedCharacters.isAllowedCharacter(c)) put(String.valueOf(c));
        }
    }
    @Override public void updateScreen() { super.updateScreen(); time++; }
    @Override protected boolean stays() { return tile == null ? mc.player.getHeldItem(hand).getItem() == Item.getItemFromBlock(AllContent.CLIPBOARD) : !tile.isInvalid() && mc.player.getDistanceSqToCenter(tile.getPos()) < 100; }

    /** others may look at the same one */
    private void live() { if (tile != null) send(); }
    private void send() {
        List<List<Clipboard.Entry>> l = new ArrayList<>();
        int at = 0;
        for (int i = 0; i < pages.size(); i++) {
            List<Clipboard.Entry> q = new ArrayList<>(pages.get(i));
            if (!fixed) q.removeIf(e -> e.text.trim().isEmpty());
            if (i == page) at = l.size();
            if (!q.isEmpty() || fixed) l.add(q);
        }
        NBTTagCompound t = new NBTTagCompound();
        t.setTag("Pages", Clipboard.write(l));
        t.setInteger("Page", at);
        if (tile != null) { if (!tile.isInvalid()) TileMessages.send(tile, t); } else MenuMessages.held(hand, t);
    }
    @Override public void onGuiClosed() { super.onGuiClosed(); send(); }
}
