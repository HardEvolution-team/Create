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
import com.electrifiedded.archaiclib.modern.display.*;
import com.electrifiedded.create.display.*;

/** What a display link reads, how, and on which line it writes. */
final class GuiDisplayLink extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/display_link.png");
    private final BlockDisplayLink.Tile tile;
    private final List<DisplaySource> sources;
    @Nullable private DisplaySource source;
    private final NBTTagCompound set;
    private int line;

    GuiDisplayLink(BlockDisplayLink.Tile t) {
        super(235, 162);
        tile = t;
        sources = DisplaySource.at(t.getWorld(), t.sourceSpot());
        source = sources.contains(t.source) ? t.source : sources.isEmpty() ? null : sources.get(0);
        set = t.settings().copy();
        line = t.line;
    }
    private static ItemStack picture(net.minecraft.world.World w, BlockPos p) { IBlockState s = w.getBlockState(p); ItemStack i = new ItemStack(s.getBlock()); try { ItemStack q = s.getBlock().getItem(w, p, s); if (!q.isEmpty()) i = q; } catch (RuntimeException e) { /* the plain one */ } return i; }

    @Override
    protected void parts() {
        ItemStack from = picture(mc.world, tile.sourceSpot()), to = picture(mc.world, tile.targetSpot());
        p.item(37, 26, () -> from).tips(() -> Arrays.asList(Panel.tr("display_link.reading_from"), Panel.soft(from.getDisplayName())));
        p.item(37, 105, () -> to).tips(() -> Arrays.asList(Panel.tr("display_link.writing_to"), Panel.soft(to.getDisplayName())));
        List<String> names = new ArrayList<>();
        for (DisplaySource s : sources) names.add(I18n.format("create.display_source." + s.id));
        if (!sources.isEmpty()) {
            Panel.Dial d = p.choice(61, 26, 135, 16, names, Math.max(0, sources.indexOf(source))).titled(Panel.tr("display_link.information_type")).calling(i -> { keep(); source = sources.get(i); again(); });
            if (sources.size() == 1) d.max = 0;
        }
        DisplayTarget t = DisplayTarget.at(mc.world, tile.targetSpot());
        if (t != null) {
            int rows = Math.max(1, t.rows(tile));
            line = Math.min(line, rows - 1);
            p.number(61, 105, 135, 16, 0, rows - 1, line, i -> Panel.tr(t.lineKey(), i + 1)).titled(Panel.tr("display_link.display_on")).calling(i -> line = i).down = true;
        }
        if (source != null) {
            List<DisplaySource.Option> l = new ArrayList<>();
            source.options(tile, l);
            for (DisplaySource.Option o : l) {
                int x = 60 + o.x, y = o.row == 1 ? 72 : 51;
                if (o.choices != null) {
                    List<String> names2 = new ArrayList<>();
                    for (String s : o.of) names2.add(Panel.tr(o.choices + "." + s));
                    set.setInteger(o.key, MathHelper.clamp(set.getInteger(o.key), 0, o.of.length - 1));
                    p.choice(x, y, o.width, 16, names2, set.getInteger(o.key)).titled(o.title.isEmpty() ? "" : Panel.tr(o.title)).calling(i -> set.setInteger(o.key, i));
                } else if (o.max > 0) { int was = set.hasKey(o.key) ? set.getInteger(o.key) : 0; set.setInteger(o.key, was); p.number(x, y, o.width, 16, 0, o.max, was, String::valueOf).titled(o.title.isEmpty() ? "" : Panel.tr(o.title)).calling(i -> set.setInteger(o.key, i)); }
                else p.text(x, y, o.width, 16, 4, 4, 60, set.getString(o.key)).calling(s -> set.setString(o.key, s)).tip(Panel.head(o.title.isEmpty() ? "" : Panel.tr(o.title)), Panel.hint("gui.schedule.lmb_edit"));
            }
        }
        p.icon(w - 33, h - 24, Panel.CONFIRM, this::close);
    }
    private void keep() { for (String k : new ArrayList<>(set.getKeySet())) set.removeTag(k); }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 0, 0, w, h);
        String t = Panel.tr("display_link.title");
        p.middle(t, w / 2 - 4, 4, 0x592424);
        if (sources.isEmpty()) fontRenderer.drawString(Panel.tr("display_link.no_source"), p.left + 65, p.top + 30, 0xD3D3D3);
        if (DisplayTarget.at(mc.world, tile.targetSpot()) == null) fontRenderer.drawString(Panel.tr("display_link.no_target"), p.left + 65, p.top + 109, 0xD3D3D3);
        for (Panel.Spot s : p.spots) if (s.y == 51 || s.y == 72) field(s.x, s.y - 1, s.w);
        p.large(new ItemStack(AllContent.DISPLAY_LINK), w + 6, h - 60, 4);
    }
    private void field(int x, int y, int w) {
        p.sheet(SHEET, x, y, 0, 163, 2, 18);
        for (int i = 2; i < w - 2; i++) p.sheet(SHEET, x + i, y, 3, 163, 1, 18);
        p.sheet(SHEET, x + w - 2, y, 5, 163, 2, 18);
    }
    @Override protected boolean stays() { return !tile.isInvalid() && mc.player.getDistanceSqToCenter(tile.getPos()) < 64; }
    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        if (tile.isInvalid()) return;
        NBTTagCompound t = set.copy();
        if (source != null) t.setString("Id", source.id);
        t.setInteger("TargetLine", line);
        TileMessages.send(tile, t);
    }
}
