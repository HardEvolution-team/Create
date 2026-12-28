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
import com.electrifiedded.create.schematic.*;

/** Settings and state of a schematicannon. */
public final class GuiCannon extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/schematics_2.png"), WIDGETS = new ResourceLocation("create:textures/gui/widgets.png");
    private static final String[] MODES = {"dontReplaceSolid", "replaceWithSolid", "replaceWithAny", "replaceWithEmpty"};
    private final BlockCannon.Menu menu;
    private boolean settings;
    public GuiCannon(BlockCannon.Menu m) { super(m, 213, 42 + 99 + 2 + 108); menu = m; }
    private void send(int o) { NBTTagCompound t = new NBTTagCompound(); t.setInteger("Option", o); MenuMessages.send(menu.windowId, t); }
    private void option(int x, int icon, int o, String key, boolean on) {
        Panel.Icon i = p.icon(x, 111, icon, () -> send(o));
        i.lit = on;
        i.tips(() -> {
            List<String> l = new ArrayList<>();
            l.add(Panel.tr("gui.schematicannon.option." + key));
            if (!isShiftKeyDown()) { l.add(TextFormatting.DARK_GRAY + I18n.format("create.tooltip.holdForDescription", TextFormatting.GRAY + I18n.format("create.tooltip.keyShift") + TextFormatting.DARK_GRAY)); return l; }
            l.add((on ? TextFormatting.DARK_GREEN : TextFormatting.RED) + Panel.tr("gui.schematicannon.option" + (on ? "Enabled" : "Disabled")));
            for (String s : fontRenderer.listFormattedStringToWidth(Panel.tr("gui.schematicannon.option." + key + ".description"), 200)) l.add(Panel.soft(s));
            return l;
        });
    }
    @Override
    protected void parts() {
        BlockCannon.Tile t = menu.tile;
        p.icon(75, 85, 80, () -> send(6)).enabled = t.state != BlockCannon.Tile.RUNNING;
        p.icon(93, 85, 81, () -> send(7)).enabled = t.state == BlockCannon.Tile.RUNNING;
        p.icon(111, 85, 82, () -> send(8)).enabled = t.state != BlockCannon.Tile.STOPPED;
        p.icon(180, 111, Panel.CONFIRM, () -> mc.player.closeScreen());
        Panel.Icon s = p.icon(8, 111, 83, () -> { settings ^= true; again(); });
        s.lit = settings;
        s.tip(Panel.tr("gui.schematicannon.showOptions"));
        if (!settings) return;
        for (int i = 0; i < 4; i++) option(33 + i * 18, 32 + i, i, MODES[i], t.replace == i);
        option(111, 49, 4, "skipMissing", t.skipMissing);
        option(135, 50, 5, "skipBlockEntities", !t.replaceTiles);
    }
    @Override public void updateScreen() { super.updateScreen(); again(); }
    @Override
    protected void behind(int mx, int my, float partial) {
        BlockCannon.Tile t = menu.tile;
        inventory(29, 143);
        p.sheet(SHEET, 0, 0, 0, 77, 213, 42);
        p.sheet(SHEET, 0, 42, 0, 119, 213, 99);
        p.sheet(SHEET, 0, -2, 0, 0, 205, 15);
        p.sheet(SHEET, 44, 64, 76, 239, (int) (114 * t.progress()), 16);
        if (t.creative) p.sheet(SHEET, 36, 19, 28, 239, 47, 16); else p.sheet(SHEET, 36, 19, 28, 222, (int) (47 * Math.min(1, t.fuel / (float) CreateConfig.shotsPerGunpowder)), 16);
        p.sheet(SHEET, 154, 20, 191, 240, (int) (16 * Math.min(1, t.paper)), 14);
        if (!menu.inventorySlots.get(GhostMenu.FIRST).getStack().isEmpty()) p.sheet(SHEET, 10, 60, 1, 229, 26, 26);
        for (int i = 0; i < 3; i++) { boolean on = t.state == (i == 0 ? BlockCannon.Tile.RUNNING : i == 1 ? BlockCannon.Tile.PAUSED : BlockCannon.Tile.STOPPED); p.sheet(WIDGETS, 75 + 18 * i, 79, on ? 36 + 18 * i : 0, 18, 18, 6); }
        p.large(new ItemStack(AllContent.SCHEMATICANNON), 213, 90, 5);
        p.middle(Panel.tr("gui.schematicannon.title"), 102, 2, 0x505050);
        String s = Panel.tr("schematicannon.status." + t.status);
        int w = fontRenderer.getStringWidth(s) + (t.missing.isEmpty() ? 0 : 16);
        fontRenderer.drawString(s, guiLeft + 103 - w / 2, guiTop + 53, 0xDDEEFF);
        if (t.status.equals("schematicErrored")) fontRenderer.drawString(Panel.tr("schematicannon.status.schematicErroredCheckLogs"), guiLeft + 103 - w / 2, guiTop + 65, 0xDDEEFF);
        if (!t.missing.isEmpty()) p.stack(t.missing, guiLeft + 128, guiTop + 49);
    }
    private boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= guiLeft + x && my >= guiTop + y && mx < guiLeft + x + w && my < guiTop + y + h; }
    @Override
    protected void front(int mx, int my) {
        BlockCannon.Tile t = menu.tile;
        List<String> l = new ArrayList<>();
        if (in(mx, my, 36, 19, 47, 16)) {
            if (t.creative) { l.add(Panel.tr("gui.schematicannon.gunpowderLevel", "100")); l.add(TextFormatting.DARK_PURPLE + "(" + new ItemStack(AllContent.CREATIVE_CRATE).getDisplayName() + ")"); }
            else {
                l.add(Panel.tr("gui.schematicannon.gunpowderLevel", "" + t.fuel * 100 / CreateConfig.shotsPerGunpowder));
                l.add(Panel.soft(Panel.tr("gui.schematicannon.shotsRemaining", TextFormatting.BLUE.toString() + t.fuel)));
                int more = menu.inventorySlots.get(GhostMenu.FIRST + 4).getStack().getCount() * CreateConfig.shotsPerGunpowder;
                if (more > 0) l.add(Panel.soft(Panel.tr("gui.schematicannon.shotsRemainingWithBackup", TextFormatting.BLUE.toString() + (t.fuel + more))));
            }
        } else if (in(mx, my, 112, 19, 16, 16)) l.add(Panel.tr("gui.schematicannon.listPrinter"));
        else if (!t.missing.isEmpty() && in(mx, my, 128, 49, 16, 16)) { renderToolTip(t.missing, mx, my); return; }
        Slot s = getSlotUnderMouse();
        if (s != null && !s.getHasStack() && s.slotNumber >= GhostMenu.FIRST) {
            int i = s.slotNumber - GhostMenu.FIRST;
            String k = i == 0 ? "schematic" : i == 2 ? "listPrinter" : i == 4 ? "gunpowder" : null;
            if (k != null) for (String q : fontRenderer.listFormattedStringToWidth(Panel.tr("gui.schematicannon.slot." + k), 200)) l.add(Panel.soft(q));
        }
        if (!l.isEmpty()) drawHoveringText(l, mx, my);
    }
}
