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
import com.electrifiedded.archaiclib.modern.build.Brushes;

/** Shape, tool, pattern and placement of a worldshaper. */
final class GuiShaper extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/curiosities.png"), WIDGETS = new ResourceLocation("create:textures/gui/widgets.png");
    private static final int[] PATTERNS = {96, 97, 98, 99, 112, 113}, TOOLS = {39, 40, 41, 42, 43, 44};
    private final ItemStack item;
    private final EnumHand hand;
    private Brushes brush;
    private Brushes.Tool tool;
    private final int[] n = {1, 1, 1};
    private int pattern, where;

    GuiShaper(ItemStack s, EnumHand h) {
        super(234, 103);
        item = s;
        hand = h;
        NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
        brush = Worldshaper.brush(t);
        tool = Worldshaper.tool(t);
        if (t.hasKey("A")) { n[0] = t.getInteger("A"); n[1] = t.getInteger("B"); n[2] = t.getInteger("C"); }
        pattern = MathHelper.clamp(t.getInteger("Pattern"), 0, 5);
        where = MathHelper.clamp(t.getInteger("Where"), 0, 2);
    }
    private static String name(Enum<?> e) { return e.name().toLowerCase(Locale.ROOT).replace("_", ""); }

    @Override
    protected void parts() {
        List<String> l = new ArrayList<>();
        for (Brushes b : Brushes.values()) l.add(Panel.tr("gui.terrainzapper.brush." + name(b)));
        p.choice(56, 20, 77, 18, l, brush.ordinal()).titled(Panel.tr("gui.terrainzapper.brush")).calling(i -> { boolean s = brush.spreads(); brush = Brushes.values()[i]; if (s != brush.spreads()) n[1] = n[2] = 1; again(); });
        for (int i = 0; i < brush.numbers; i++) {
            int k = i;
            String t = brush == Brushes.CUBOID ? i == 0 ? "generic.width" : i == 1 ? "generic.height" : "generic.length" : brush.spreads() ? "generic.range" : i == 0 ? "generic.radius" : "generic.height";
            n[i] = MathHelper.clamp(n[i], brush.min(i), brush.max(i));
            p.number(56 + 20 * i, 40, 18, 18, brush.min(i), brush.max(i), n[i], String::valueOf).at(n[i] > 9 ? 3 : 6, 5).titled(Panel.tr(t)).calling(v -> { n[k] = v; });
        }
        List<Brushes.Tool> tools = Arrays.asList(brush.tools());
        if (!tools.contains(tool)) tool = tools.get(0);
        for (int i = 0; i < tools.size(); i++) { Brushes.Tool t = tools.get(i); lit(p.icon(7 + i * 18, 79, TOOLS[t.ordinal()], () -> { tool = t; again(); }), t == tool).tip(Panel.tr("gui.terrainzapper.tool." + name(t))); }
        if (brush.spreads()) {
            lit(p.icon(79, 79, 114, () -> { n[1] ^= 1; again(); }), n[1] == 0).tip(Panel.tr("gui.terrainzapper.searchDiagonal"));
            lit(p.icon(97, 79, 115, () -> { n[2] ^= 1; again(); }), n[2] == 0).tip(Panel.tr("gui.terrainzapper.searchFuzzy"));
        } else for (int i = 0; i < 3; i++) { int k = i; lit(p.icon(136 + i * 18, 79, 36 + i, () -> { where = k; again(); }), i == where).tip(Panel.tr("gui.terrainzapper.placement." + name(Brushes.Where.values()[i]))); }
        for (int i = 0; i < 6; i++) { int k = i; lit(p.icon(w - 76 + i % 3 * 18, 21 + i / 3 * 18, PATTERNS[i], () -> { pattern = k; again(); }), i == pattern).tip(Panel.tr("gui.terrainzapper.pattern." + name(Brushes.Pattern.values()[i]))); }
        p.icon(w - 33, h - 24, Panel.CONFIRM, this::close);
    }
    private static Panel.Icon lit(Panel.Icon i, boolean on) { i.lit = on; return i; }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 0, 0, w, h);
        for (int i = brush.numbers; i < 3; i++) p.sheet(SHEET, 56 + 20 * i, 40, 238, 0, 18, 18);
        p.middle(item.getDisplayName(), w / 2, 4, 0x54214F);
        fontRenderer.drawString(Panel.tr("gui.terrainzapper.tool"), p.left + 7, p.top + 69, 0x767676);
        if (!brush.spreads()) fontRenderer.drawString(Panel.tr("gui.terrainzapper.placement"), p.left + 136, p.top + 69, 0x767676);
        IBlockState b = Worldshaper.block(item);
        if (b != null) p.large(new ItemStack(b.getBlock(), 1, b.getBlock().damageDropped(b)), 16, 24, 2);
        p.large(item, w + 2, h - 62, 4);
    }
    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Brush", brush.ordinal()); t.setInteger("Tool", tool.ordinal()); t.setInteger("Pattern", pattern); t.setInteger("Where", where);
        t.setInteger("A", n[0]); t.setInteger("B", n[1]); t.setInteger("C", n[2]);
        MenuMessages.held(hand, t);
    }
}
