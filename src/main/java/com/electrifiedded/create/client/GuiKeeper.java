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

import com.electrifiedded.archaiclib.modern.filter.ItemFilter;

/** Ask the stock keeper for items of the network. */
final class GuiKeeper extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/stock_keeper.png");
    private static final int COLS = 9, ROW = 20;
    private static final class Group { final int id; final String name; final List<Stock.Entry> all = new ArrayList<>(); List<Stock.Entry> seen = new ArrayList<>(); int y; Group(int i, String n) { id = i; name = n; } }
    private final Shop.TickerTile tile;
    private final boolean admin, program;
    private boolean locked, dragging, fresh = true, moved = true;
    private final ItemStack held;
    @Nullable private final List<List<Clipboard.Entry>> notes;
    private final Set<Integer> folded = new HashSet<>();
    private List<Group> groups = new ArrayList<>();
    private boolean headers;
    private final List<Stock.Entry> order = new ArrayList<>();
    /** what was asked for a moment ago is no longer shown as there */
    private Stock sent = new Stock();
    @Nullable private Stock seen;
    private GuiTextField search, address;
    private float scroll, scrollBefore, scrollTo;
    private int nothing, done;

    GuiKeeper(Shop.TickerTile t, boolean admin, boolean locked) {
        super(226, 200);
        tile = t;
        this.admin = admin;
        this.locked = locked;
        t.stock = null;
        t.age = 100;
        held = Minecraft.getMinecraft().player.getHeldItemMainhand().copy();
        program = Shop.isCloth(held) || held.getItem() == Item.getItemFromBlock(AllContent.REDSTONE_REQUESTER);
        for (int i : t.folded.getOrDefault(Minecraft.getMinecraft().player.getUniqueID(), new int[0])) folded.add(i);
        List<List<Clipboard.Entry>> l = held.getItem() == Item.getItemFromBlock(AllContent.CLIPBOARD) ? Clipboard.pages(held.getTagCompound()) : null;
        boolean any = false;
        if (l != null) for (List<Clipboard.Entry> q : l) for (Clipboard.Entry e : q) any |= !e.icon.isEmpty();
        notes = any ? l : null;
    }
    static void cut(Minecraft mc, int x, int y, int w, int h, int height) {
        int k = new ScaledResolution(mc).getScaleFactor();
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        org.lwjgl.opengl.GL11.glScissor(x * k, mc.displayHeight - (y + h) * k, w * k, h * k);
    }
    @Override
    public void initGui() {
        int n = height - 10;
        n -= Math.floorMod(n - 116, 20);
        h = Math.min(n, 116 + 20 * 17);
        super.initGui();
        boolean first = search == null;
        String s = first ? "" : search.getText(), a = first ? tile.lastAddress : address.getText();
        search = field(p.left + 71, p.top + 22, 100, 50, 0x4A2D31, s);
        address = field(p.left + 27, p.top + h - 36, 92, 25, 0x714A40, a);
        if (first) { mc.player.playSound(SoundEvents.BLOCK_WOOD_HIT, .5f, 1.5f); mc.player.playSound(SoundEvents.ENTITY_ITEMFRAME_ROTATE_ITEM, 1, 1); }
        fresh = moved = true;
    }
    private GuiTextField field(int x, int y, int w, int max, int color, String s) { GuiTextField f = new GuiTextField(0, fontRenderer, x, y, w, 10); f.setEnableBackgroundDrawing(false); f.setMaxStringLength(max); f.setTextColor(color); f.setText(s); return f; }
    @Override protected void parts() {}

    // ---- what is shown ----

    private int itemsX() { return p.left + 24; }
    private int itemsY() { return p.top + 33; }
    private int orderY() { return p.top + h - 72; }
    private void sort() {
        groups = new ArrayList<>();
        if (seen == null) return;
        if (notes != null) {
            order.clear();
            for (List<Clipboard.Entry> l : notes) for (Clipboard.Entry e : l) { int n = Math.min(e.amount, seen.count(e.icon)); if (!e.icon.isEmpty() && n > 0) { Stock.Entry o = ordered(e.icon); if (o != null) o.count = Math.min(seen.count(e.icon), o.count + n); else if (order.size() < COLS) order.add(new Stock.Entry(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(e.icon, 1), n)); } }
            return;
        }
        List<java.util.function.Predicate<ItemStack>> f = new ArrayList<>();
        for (int i = 0; i < tile.categories.size(); i++) { ItemStack s = tile.categories.get(i); groups.add(new Group(i, s.isEmpty() ? "" : s.getDisplayName())); f.add(s.isEmpty() ? q -> false : ItemFilter.compile(s)); }
        Group rest = new Group(-1, Panel.tr("gui.stock_keeper.unsorted_category"));
        groups.add(rest);
        for (Stock.Entry e : seen.sorted()) { Group g = rest; for (int i = 0; i < f.size(); i++) if (f.get(i).test(e.stack)) { g = groups.get(i); break; } g.all.add(e); }
        String s = search.getText().toLowerCase(Locale.ROOT);
        char c = s.isEmpty() ? 0 : s.charAt(0);
        String v = c == '@' || c == '#' ? s.substring(1) : s;
        headers = false;
        int y = 0;
        for (Group g : groups) {
            for (Stock.Entry e : g.all) if (s.trim().isEmpty() || fits(e.stack, c, v)) g.seen.add(e);
            g.y = y;
            if (g.seen.isEmpty()) continue;
            if (g != rest) headers = true;
            y += ROW + (folded.contains(g.id) ? 0 : (g.seen.size() + COLS - 1) / COLS * ROW);
        }
        if (moved) scroll = scrollBefore = scrollTo = 0;
        moved = false;
        scrollTo = MathHelper.clamp(scrollTo, 0, most());
    }
    private static boolean fits(ItemStack s, char c, String v) {
        ResourceLocation id = s.getItem().getRegistryName();
        if (c == '@') return id != null && id.getNamespace().contains(v);
        if (c == '#') { for (int i : net.minecraftforge.oredict.OreDictionary.getOreIDs(s)) if (net.minecraftforge.oredict.OreDictionary.getOreName(i).toLowerCase(Locale.ROOT).contains(v)) return true; return false; }
        return s.getDisplayName().toLowerCase(Locale.ROOT).contains(v) || id != null && id.getPath().contains(v);
    }
    private boolean closed(Group g) { return headers && folded.contains(g.id); }
    private int most() {
        int n = 2;
        for (Group g : groups) if (!g.seen.isEmpty()) n += 1 + (closed(g) ? 0 : (g.seen.size() + COLS - 1) / COLS);
        return Math.max(0, (n * ROW - (h - 84) + 50) / ROW);
    }
    @Nullable private Stock.Entry ordered(ItemStack s) { for (Stock.Entry e : order) if (e.is(s)) return e; return null; }
    private boolean empty() { for (Group g : groups) if (!g.seen.isEmpty()) return false; return true; }

    @Override protected boolean stays() { return !tile.isInvalid() && tile.keeper(); }
    @Override
    public void updateScreen() {
        super.updateScreen();
        search.updateCursorCounter();
        address.updateCursorCounter();
        if (tile.age > 15) { tile.age = 0; NBTTagCompound t = new NBTTagCompound(); t.setLong("Pos", tile.getPos().toLong()); CreateNet.toServer("stock", t); }
        if (tile.stock != seen) {
            seen = tile.stock;
            sent = new Stock();
            fresh = true;
            for (Stock.Entry e : new ArrayList<>(order)) { e.count = Math.min(e.count, seen.count(e.stack)); if (e.count <= 0) order.remove(e); }
        }
        if (fresh) { fresh = false; sort(); }
        nothing = empty() ? nothing + 1 : 0;
        done = done > 0 && order.isEmpty() ? done + 1 : 0;
        scrollBefore = scroll;
        scroll += (scrollTo - scroll) * .5f;
        if (Math.abs(scrollTo - scroll) < 1 / 16f) scroll = scrollTo;
    }
    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("Pos", tile.getPos().toLong());
        t.setString("Address", address.getText());
        t.setTag("Order", new Box.Order(new ArrayList<>()).write());
        CreateNet.toServer("keeper_order", t);
        NBTTagCompound f = new NBTTagCompound();
        f.setLong("Pos", tile.getPos().toLong());
        int[] l = new int[folded.size()];
        int i = 0;
        for (int k : folded) l[i++] = k;
        f.setIntArray("Folded", l);
        CreateNet.toServer("keeper_fold", f);
    }
    private void send() {
        if (order.isEmpty()) return;
        NBTTagCompound t = new NBTTagCompound();
        t.setLong("Pos", tile.getPos().toLong());
        t.setString("Address", address.getText());
        t.setTag("Order", new Box.Order(new ArrayList<>(order)).write());
        t.setBoolean("Program", program);
        CreateNet.toServer("keeper_order", t);
        for (Stock.Entry e : order) sent.add(e.stack, e.count);
        order.clear();
        tile.age = 5;
        done = 1;
        if (notes != null || program) close();
    }

    // ---- by mouse ----

    /** what is under the mouse; own = part of the order */
    private boolean own;
    @Nullable
    private Stock.Entry over(int x, int y) {
        own = false;
        int c = Math.floorDiv(x + 1 - itemsX(), 20);
        if (c < 0 || c >= COLS || notes != null) return null;
        if (y >= orderY() && y < orderY() + ROW) { own = true; return c < order.size() ? order.get(c) : null; }
        if (y < p.top + 16 || y > p.top + h - 80 || scroll != scrollTo) return null;
        for (Group g : groups) {
            if (closed(g) || g.seen.isEmpty()) continue;
            int r = Math.floorDiv(y - itemsY() - (headers ? ROW : 4) - g.y + (int) (scrollTo * ROW), ROW), i = r * COLS + c;
            if (r >= 0 && i < g.seen.size()) return g.seen.get(i);
        }
        return null;
    }
    private boolean onSend(int x, int y) { return x >= p.left + 143 && x < p.left + 221 && y >= p.top + h - 39 && y < p.top + h - 21; }
    private boolean onLock(int x, int y) { return admin && scrollTo == 0 && x > p.left + 186 && x <= p.left + 201 && y > p.top + 18 && y <= p.top + 33; }
    private boolean onField(GuiTextField f, int x, int y) { return x >= f.x && x < f.x + f.width && y >= f.y - 1 && y < f.y + 10; }
    private void change(Stock.Entry e, int by) {
        Stock.Entry o = ordered(e.stack);
        if (o == null) { if (by < 0 || order.size() >= COLS) return; order.add(o = new Stock.Entry(net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(e.stack, 1), 0)); mc.player.playSound(SoundEvents.BLOCK_CLOTH_STEP, .75f, 1.2f); }
        o.count = Math.min(o.count + by, seen == null ? 0 : seen.count(e.stack));
        if (o.count <= 0) { order.remove(o); mc.player.playSound(SoundEvents.BLOCK_CLOTH_STEP, .75f, 1.8f); }
    }
    private void ping() { mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1)); }
    @Override
    protected void mouseClicked(int x, int y, int b) {
        boolean s = onField(search, x, y) && scrollTo == 0, a = onField(address, x, y);
        search.setFocused(s);
        address.setFocused(a);
        if (s || a) { GuiTextField f = s ? search : address; if (b == 1) { f.setText(""); fresh = moved = true; } else f.mouseClicked(x, y, b); return; }
        if (b == 0 && most() > 0 && x > itemsX() + 179 && x <= itemsX() + 187 && y > p.top + 15 && y < p.top + h - 82) { dragging = true; drag(y); return; }
        if (b == 0 && onLock(x, y)) { locked ^= true; NBTTagCompound t = new NBTTagCompound(); t.setLong("Pos", tile.getPos().toLong()); t.setBoolean("Lock", locked); CreateNet.toServer("keeper_lock", t); ping(); return; }
        if (b == 0 && onSend(x, y)) { send(); ping(); return; }
        if (b == 0 && headers && scroll == scrollTo && x >= itemsX() && x < itemsX() + 180 && y >= p.top + 16 && y <= p.top + h - 80) for (Group g : groups) {
            if (g.seen.isEmpty() || Math.floorDiv(y - itemsY() - g.y + (int) (scrollTo * ROW), ROW) != 0) continue;
            boolean off = folded.remove(g.id);
            if (!off) folded.add(g.id);
            mc.player.playSound(SoundEvents.ENTITY_ITEMFRAME_ROTATE_ITEM, 1, off ? .675f : 1.5f);
            fresh = true;
            return;
        }
        Stock.Entry e = over(x, y);
        if (e == null || b > 1) return;
        int n = isShiftKeyDown() ? e.stack.getMaxStackSize() : isCtrlKeyDown() ? 10 : 1;
        change(e, b == 1 || own ? -n : n);
    }
    private int bar() { int v = h - 92; return Math.max(5, (int) ((float) v / (most() * ROW + v) * (v - 2))); }
    private void drag(int y) { int v = h - 92; scrollTo = MathHelper.clamp((y - p.top - 15 - bar() / 2f) * (most() * ROW + v) / (v - 2) / ROW, 0, most()); }
    @Override protected void mouseClickMove(int x, int y, int b, long t) { if (dragging) drag(y); }
    @Override protected void mouseReleased(int x, int y, int b) { if (dragging) scrollTo = Math.round(scrollTo); dragging = false; }
    @Override
    protected void scrolled(int x, int y, int d) {
        Stock.Entry e = over(x, y);
        if (e == null || !own && !isShiftKeyDown() && most() != 0) { scrollTo = MathHelper.clamp(Math.round(scrollTo - d), 0, most()); return; }
        change(e, d * (isCtrlKeyDown() ? 10 : 1));
    }
    @Override
    protected void keyTyped(char c, int k) throws IOException {
        if (k == Keyboard.KEY_ESCAPE) { close(); return; }
        if (k == Keyboard.KEY_RETURN && isShiftKeyDown()) { send(); return; }
        if (k == Keyboard.KEY_RETURN) { search.setFocused(false); address.setFocused(false); return; }
        if (address.isFocused()) { address.textboxKeyTyped(c, k); return; }
        if (!search.isFocused()) { if (k == mc.gameSettings.keyBindChat.getKeyCode()) search.setFocused(true); else if (k == mc.gameSettings.keyBindInventory.getKeyCode()) close(); return; }
        String s = search.getText();
        search.textboxKeyTyped(c, k);
        if (!s.equals(search.getText())) fresh = moved = true;
    }

    // ---- drawing ----

    private void number(int n, int x, int y) {
        String s = n >= Stock.ENDLESS ? "+" : n >= 1000000 ? n / 1000000 + "m" : n >= 10000 ? n / 1000 + "k" : n >= 1000 ? n * 10 / 1000 / 10f + "k" : n >= 100 ? "" + n : " " + n;
        x += 14 + (int) Math.floor(-s.length() * 2.5);
        for (char c : s.toCharArray()) {
            if (c == ' ') { x += 4; continue; }
            int u = (c - '0') * 6, w = 5;
            if (c == '.') { u = 60; w = 3; } else if (c == 'k') u = 64; else if (c == 'm') { u = 70; w = 7; } else if (c == '+') { u = 84; w = 9; }
            p.sheet(SHEET, x - p.left, y + 10 - p.top, 48 + u, 176, w, 8);
            x += w - 1;
        }
    }
    private void entry(Stock.Entry e, int x, int y, boolean big, boolean mine) {
        int n = e.count;
        if (!mine && n < Stock.ENDLESS) { Stock.Entry o = ordered(e.stack); n = Math.max(0, n - sent.count(e.stack) - (o == null ? 0 : o.count)); }
        p.sheet(SHEET, x - p.left, y - p.top, 32, 200, 18, 18);
        if (n == 0) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 10, y + 10, 0);
        if (big) GlStateManager.scale(1.075f, 1.075f, 1);
        p.stack(e.stack, -8, -8);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemOverlayIntoGUI(fontRenderer, e.stack, -8, -8, "");
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        if (n <= 1) return;
        GlStateManager.disableDepth();
        number(n, x, y);
        GlStateManager.enableDepth();
    }
    private String trouble() { return Panel.tr("gui.stock_keeper." + (seen == null ? "checking_stocks" : tile.links == 0 ? "no_packagers_linked" : seen.isEmpty() ? "inventories_empty" : notes != null ? order.isEmpty() ? "schematic_list.no_results" : "schematic_list.requesting" : "no_search_results")); }
    @Override
    protected void behind(int mx, int my, float f) {
        int x = p.left, y = p.top;
        Stock.Entry over = over(mx, my);
        p.sheet(SHEET, -15, 0, 0, 0, 256, 36);
        for (int i = 36; i < h - 80; i += 20) p.sheet(SHEET, -15, i, 0, 48, 256, 20);
        p.sheet(SHEET, -15, h - 80, 0, 80, 256, 80);
        address.drawTextBox();
        if (address.getText().isEmpty() && !address.isFocused()) fontRenderer.drawString(TextFormatting.ITALIC + Panel.tr("gui.stock_keeper.package_address"), address.x, address.y, 0xCDBCA8);
        net.minecraft.entity.EntityLivingBase k = tile.seated();
        GlStateManager.color(1, 1, 1, 1);
        if (k != null) net.minecraft.client.gui.inventory.GuiInventory.drawEntityOnScreen(x - 35 - (int) (Math.max(0, k.width - 1) * 50), y + h - 2, 50, x - 35 - mx, y + h - 80 - my, k);
        else if (tile.burner() != null) p.large(new ItemStack(AllContent.BLAZE_BURNER), -70, h - 70, 3.5f);
        if (program) p.large(held, 231, h - 70, 3.5f);
        for (int i = 0; i < order.size() && i < COLS; i++) entry(order.get(i), itemsX() + i * 20, orderY(), order.get(i) == over, true);
        boolean sentNow = order.isEmpty() && done > 0;
        if (onSend(mx, my) && !sentNow) p.sheet(SHEET, 145, h - 41, 55, 200, 80, 20);
        p.middle(Panel.tr("gui.stock_keeper.title"), 113, 4, 0x714A40);
        if (!sentNow) p.middle(Panel.tr("gui.stock_keeper." + (program ? "configure" : "send")), 184, h - 35, 0x252525);
        else if (done > 10) {
            String s = Panel.tr("gui.stock_keeper.request_sent");
            int w = fontRenderer.getStringWidth(s), l = 113 - (w + 10) / 2;
            p.sheet(SHEET, l - 8, h - 71, 64, 228, 8, 16);
            for (int i = 0; i < w + 10; i++) p.sheet(SHEET, l + i, h - 71, 73, 228, 1, 16);
            p.sheet(SHEET, l + w + 10, h - 71, 75, 228, 8, 16);
            fontRenderer.drawString(s, x + l + 5, y + h - 67, 0x8C5D4B);
        }

        float at = scrollBefore + (scroll - scrollBefore) * f;
        int off = Math.round(at * ROW);
        cut(mc, x + 16, y + 17, 199, h - 97, height);
        for (int i = -2 * ROW; i < most() * ROW + h - 72; i += 20) if (i - off >= -20 && i - off <= h - 72) p.sheet(SHEET, 22, i + 18 - off, 37, 48, 182, 20);
        p.sheet(SHEET, 42, 17 - off, 57, 17, 142, 18);
        int sy = search.y;
        search.y -= off;
        search.drawTextBox();
        if (search.getText().isEmpty() && !search.isFocused()) p.middle(Panel.tr("gui.stock_keeper.search_items"), 113, 22 - off, 0x4A2D31);
        search.y = sy;
        if (admin) p.sheet(SHEET, 186, 18 - off, locked ? 16 : 32, 176, 15, 16);
        if (empty() && nothing > 10) { List<String> l = fontRenderer.listFormattedStringToWidth(trouble(), 160); for (int i = 0; i < l.size(); i++) { p.middle(l.get(i), 114, 54 + i * 10, 0x4A2D31); p.middle(l.get(i), 113, 53 + i * 10, 0xF8F8EC); } }
        for (Group g : groups) {
            if (g.seen.isEmpty()) continue;
            int gy = itemsY() + g.y - off;
            if (headers) {
                p.sheet(SHEET, itemsX() - x, gy + 6 - y, closed(g) ? 143 : 151, 176, 8, 8);
                fontRenderer.drawString(g.name, itemsX() + 10, gy + 8, 0x4A2D31);
                fontRenderer.drawString(g.name, itemsX() + 9, gy + 7, 0xF8F8EC);
                if (closed(g)) continue;
            }
            for (int i = 0; i < g.seen.size(); i++) {
                int ey = gy + (headers ? ROW : 4) + i / COLS * ROW;
                if (ey < y) continue;
                if (ey > y + h - 72) break;
                entry(g.seen.get(i), itemsX() + i % COLS * 20, ey, g.seen.get(i) == over && !own, false);
            }
        }
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);

        int v = h - 92, b = bar();
        if (b >= v - 2) return;
        int bx = itemsX() + 180 - x, by = 15 + (int) (at * ROW / (most() * ROW + v) * (v - 2));
        for (int i = 0; i < b; i++) p.sheet(SHEET, bx, by + i, 219, 196, 5, 1);
        p.sheet(SHEET, bx, by, 219, 192, 5, 4);
        if (b > 16) p.sheet(SHEET, bx, by + b / 2 - 4, 219, 197, 5, 9);
        p.sheet(SHEET, bx, by + b - 5, 219, 207, 5, 5);
    }
    @Override
    protected void front(int mx, int my, float f) {
        Stock.Entry e = over(mx, my);
        if (e != null) renderToolTip(e.stack, mx, my);
        else if (onLock(mx, my)) drawHoveringText(Arrays.asList(Panel.tr("gui.stock_keeper." + (locked ? "network_locked" : "network_open")), Panel.soft(Panel.tr("gui.stock_keeper.network_lock_tip")), Panel.soft(Panel.tr("gui.stock_keeper.network_lock_tip_1")), Panel.hint("gui.stock_keeper.network_lock_tip_2")), mx, my);
        else if (onField(address, mx, my) && address.getText().isEmpty() && !address.isFocused()) drawHoveringText(Arrays.asList(Panel.head(Panel.tr("gui.factory_panel.restocker_address")), Panel.hint("gui.schedule.lmb_edit")), mx, my);
    }
}
