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

import com.electrifiedded.archaiclib.modern.logistics.*;
import net.minecraft.item.crafting.*;

/** What a gauge orders, where to, and how long it waits for it. */
final class GuiGauge extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/factory_gauge.png"), PORT = new ResourceLocation("create:textures/gui/frogport_and_mailbox.png");
    private final FactoryGauge.Panel g;
    private final boolean refills;
    private final List<FactoryGauge.Spot> from = new ArrayList<>();
    private final List<ItemStack> items = new ArrayList<>();
    private int[] count = new int[0];
    private int makes, keep;
    private String address;
    @Nullable private IRecipe recipe;
    private boolean crafts, reset;
    private List<ItemStack> grid = new ArrayList<>();
    GuiGauge(FactoryGauge.Panel p) {
        super(200, (p.tile().refills ? 40 : 96) + 64);
        g = p;
        refills = p.tile().refills;
        crafts = !p.craft.isEmpty();
        address = p.address;
        keep = p.keep;
        read();
    }
    private void read() {
        from.clear();
        items.clear();
        count = new int[g.inputs.size()];
        makes = g.makes;
        for (FactoryGauge.Arrow a : g.inputs.values()) { FactoryGauge.Panel q = a.from.in(Minecraft.getMinecraft().world); count[from.size()] = a.amount; from.add(a.from); items.add(q == null ? ItemStack.EMPTY : q.item); }
        recipe = null;
        if (!g.item.isEmpty() && !from.isEmpty()) for (IRecipe r : CraftingManager.REGISTRY) if (r.getRecipeOutput().getItem() == g.item.getItem() && r.getRecipeOutput().getMetadata() == g.item.getMetadata() && fits(r)) { recipe = r; break; }
        if (recipe == null) crafts = false; else grid = lay(recipe);
    }
    private boolean fits(IRecipe r) {
        Set<Item> used = new HashSet<>(), all = new HashSet<>();
        for (ItemStack s : items) if (!s.isEmpty()) all.add(s.getItem());
        for (Ingredient i : r.getIngredients()) {
            if (i == Ingredient.EMPTY) continue;
            ItemStack f = null;
            for (ItemStack s : items) if (!s.isEmpty() && i.apply(s)) { f = s; break; }
            if (f == null) return false;
            used.add(f.getItem());
        }
        return !used.isEmpty() && used.size() >= all.size();
    }
    private List<ItemStack> lay(IRecipe r) {
        ItemStack[] l = new ItemStack[9];
        Arrays.fill(l, ItemStack.EMPTY);
        List<Ingredient> in = r.getIngredients();
        int w = r instanceof net.minecraftforge.common.crafting.IShapedRecipe ? ((net.minecraftforge.common.crafting.IShapedRecipe) r).getRecipeWidth() : Math.min(3, in.size()), h = (in.size() + w - 1) / w, dx = w == 1 ? 1 : 0, dy = h == 1 ? 1 : 0;
        for (int i = 0; i < in.size(); i++) for (ItemStack s : items) if (in.get(i) != Ingredient.EMPTY && !s.isEmpty() && in.get(i).apply(s)) { int k = (i / w + dy) * 3 + i % w + dx; if (k < 9) l[k] = net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(s, 1); break; }
        return new ArrayList<>(Arrays.asList(l));
    }
    private static List<String> lines(String... k) { List<String> l = new ArrayList<>(); for (int i = 0; i < k.length; i++) l.add(i == 0 ? Panel.head(Panel.tr("gui.factory_panel." + k[i])) : Panel.soft(Panel.tr("gui.factory_panel." + k[i]))); return l; }
    private static List<String> named(String k, String name, String... more) { List<String> l = lines(more.length == 0 ? new String[0] : prepend(more)); if (l.isEmpty()) l.add(""); l.set(0, Panel.head(Panel.tr("gui.factory_panel." + k, name))); return l; }
    private static String[] prepend(String[] a) { String[] r = new String[a.length + 1]; r[0] = "reset"; System.arraycopy(a, 0, r, 1, a.length); return r; }

    @Override
    protected void parts() {
        Panel.Text t = p.text(34, h - 54, 112, 14, 2, 3, 25, address).calling(s -> address = s);
        t.field.setTextColor(0x555555);
        String k = refills ? "restocker_address" : "recipe_address";
        t.tips(() -> { if (t.field.isFocused()) return Collections.emptyList(); if (!address.trim().isEmpty()) return Arrays.asList(Panel.head(Panel.tr("gui.factory_panel." + k + "_given")), Panel.soft("'" + address + "'")); List<String> l = lines(k, k + "_tip", k + "_tip_1"); l.add(Panel.hint("gui.schedule.lmb_edit")); return l; });
        p.icon(167, h - 25, Panel.CONFIRM, this::close).tip(Panel.tr("gui.factory_panel.save_and_close"));
        p.icon(145, h - 25, Panel.TRASH, () -> { reset = true; close(); }).tip(Panel.tr("gui.factory_panel.reset"));
        p.number(97, h - 24, 28, 16, -1, 31, keep, i -> i == -1 ? " /" : i == 0 ? "30s" : i + "m").at(3, 4).calling(i -> { keep = i; again(); }).titled(Panel.tr("gui.factory_panel." + (keep == -1 ? "promises_do_not_expire" : "promises_expire_title")));
        ItemStack box = Box.plain();
        p.item(68, h - 24, () -> box);
        p.area(68, h - 24, 16, 16, b -> send(null, true, false)).tips(() -> {
            String q = refills ? "restocker_promises_tip" : "recipe_promises_tip";
            if (g.coming == 0) return lines("no_open_promises", q, q + "_1", "promise_prevents_oversending");
            return Arrays.asList(Panel.head(Panel.tr("gui.factory_panel.promised_items")), g.item.getDisplayName() + " x" + g.coming, Panel.hint("gui.factory_panel.left_click_reset"));
        });
        if (!g.links.isEmpty()) {
            ItemStack l = new ItemStack(AllContent.REDSTONE_LINK);
            p.item(9, h - 24, () -> l);
            p.area(9, h - 24, 16, 16, b -> send(null, false, true)).tips(() -> Arrays.asList(Panel.head(Panel.tr("gui.factory_panel.has_link_connections")), Panel.hint("gui.factory_panel.left_click_disconnect")));
        }
        p.icon(31, refills ? 11 : 67, 196, () -> { close(); PackagesClient.start(g, true); }).tip(Panel.tr("gui.factory_panel.relocate"));
        if (refills) { p.item(88, 12, () -> g.item).tips(() -> named("sending_item", g.item.getDisplayName(), "sending_item_tip", "sending_item_tip_1")); return; }
        p.icon(31, 47, 0, () -> { close(); PackagesClient.start(g, false); }).tip(Panel.tr("gui.factory_panel.connect_input"));
        if (recipe != null) {
            Panel.Icon i = p.icon(31, 27, 2, () -> { crafts ^= true; if (crafts) makes = recipe.getRecipeOutput().getCount(); again(); });
            i.lit = crafts;
            i.tip(Panel.tr("gui.factory_panel.activate_crafting"));
        }
        p.item(160, 48, () -> g.item).tips(() -> { List<String> l = named("expected_output", g.item.getDisplayName() + " x" + makes, "expected_output_tip", "expected_output_tip_1"); if (!crafts) l.add(Panel.hint("gui.factory_panel.expected_output_tip_2")); return l; });
        if (from.isEmpty()) p.area(68, 28, 60, 60, null).tips(() -> lines("unconfigured_input", "unconfigured_input_tip", "unconfigured_input_tip_1"));
        for (int i = 0; i < (crafts ? 9 : from.size()); i++) {
            int n = i, x = 68 + i % 3 * 20, y = 28 + i / 3 * 20;
            if (crafts) { p.item(x, y, () -> grid.get(n)).tips(() -> lines("crafting_input", "crafting_input_tip", "crafting_input_tip_1")); continue; }
            p.item(x, y, () -> n < items.size() ? items.get(n) : ItemStack.EMPTY);
            p.area(x, y, 16, 16, b -> send(from.get(n), false, false)).tips(() -> n >= items.size() ? Collections.emptyList() : items.get(n).isEmpty() ? Arrays.asList(Panel.head(Panel.tr("gui.factory_panel.empty_panel")), Panel.hint("gui.factory_panel.left_click_disconnect")) : Arrays.asList(Panel.head(Panel.tr("gui.factory_panel.sending_item", items.get(n).getDisplayName() + " x" + count[n])), Panel.hint("gui.factory_panel.scroll_to_change_amount"), Panel.hint("gui.factory_panel.left_click_disconnect")));
        }
    }
    @Override protected boolean stays() { return g.active && !g.tile().isInvalid(); }
    @Override public void updateScreen() { super.updateScreen(); if (g.inputs.size() != from.size()) { read(); again(); } }
    @Override
    protected void scrolled(int mx, int my, int d) {
        int x = mx - p.left, y = my - p.top, n = d * (isShiftKeyDown() ? 10 : 1);
        if (!refills && !crafts) {
            for (int i = 0; i < from.size(); i++) { int a = 68 + i % 3 * 20, b = 26 + i / 3 * 20; if (x >= a && x < a + 16 && y >= b && y < b + 18) { if (!items.get(i).isEmpty()) count[i] = MathHelper.clamp(count[i] + n, 1, items.get(i).getMaxStackSize()); return; } }
            if (x >= 160 && x < 176 && y >= 48 && y < 64) { makes = MathHelper.clamp(makes + n, 1, g.item.getMaxStackSize()); return; }
        }
        super.scrolled(mx, my, d);
    }
    @Override
    protected void behind(int mx, int my, float f) {
        if (refills) p.sheet(SHEET, 0, -16, 32, 0, 192, 96);
        p.sheet(SHEET, 0, 0, 32, refills ? 112 : 0, 192, refills ? 40 : 96);
        p.sheet(SHEET, 0, h - 64, 32, 176, 200, 64);
        if (!g.links.isEmpty()) p.sheet(PORT, 8, h - 25, 26, 55, 18, 18);
        p.middle(Panel.tr("gui.factory_panel.title_as_" + (refills ? "restocker" : "recipe")), 97, refills ? -12 : 4, 0x3D3C48);
        p.large(new ItemStack(AllContent.FACTORY_GAUGE), 195, refills ? 0 : 55, 4);
        p.large(g.item, 214, refills ? 13 : 68, 1.625f);
    }
    private void label(int x, int y, ItemStack s, int n) { mc.getRenderItem().renderItemOverlayIntoGUI(fontRenderer, s, p.left + x, p.top + y, "" + n); }
    @Override
    protected void front(int mx, int my, float f) {
        if (!refills && !crafts) for (int i = 0; i < from.size(); i++) if (!items.get(i).isEmpty()) label(68 + i % 3 * 20, 28 + i / 3 * 20, items.get(i), count[i]);
        if (!refills) label(160, 48, g.item, makes);
        label(68, h - 24, Box.plain(), g.coming);
        GlStateManager.disableLighting();
    }
    private void send(@Nullable FactoryGauge.Spot remove, boolean forget, boolean unlink) {
        NBTTagCompound t = new NBTTagCompound();
        t.setByte("Slot", (byte) g.slot);
        t.setBoolean("Reset", reset);
        t.setString("Address", address);
        t.setInteger("Makes", makes);
        t.setInteger("Keep", keep);
        t.setBoolean("Forget", forget);
        t.setBoolean("Unlink", unlink);
        NBTTagList l = new NBTTagList();
        if (crafts) for (ItemStack s : grid) l.appendTag(s.writeToNBT(new NBTTagCompound()));
        t.setTag("Craft", l);
        l = new NBTTagList();
        for (int i = 0; i < from.size(); i++) {
            int n = count[i];
            if (crafts) { n = 0; for (ItemStack s : grid) if (!s.isEmpty() && Stock.same(s, items.get(i))) n++; }
            NBTTagCompound a = from.get(i).write();
            a.setInteger("Amount", n);
            l.appendTag(a);
        }
        t.setTag("Inputs", l);
        if (remove != null) t.setTag("Remove", remove.write());
        TileMessages.send(g.tile(), t);
    }
    @Override public void onGuiClosed() { super.onGuiClosed(); send(null, false, false); }
}
