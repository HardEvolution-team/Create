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

/** Eight compartments around a button. */
public final class GuiToolbox extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/toolbox.png");
    private final Toolbox.Menu menu;
    public GuiToolbox(Toolbox.Menu m) { super(m, 218, 255); menu = m; }
    @Override
    protected void parts() {
        p.icon(30 + 188 - 33, 171 - 24, Panel.CONFIRM, () -> mc.player.closeScreen());
        p.icon(111, 69, 59, () -> MenuMessages.send(menu.windowId, new NBTTagCompound())).tip(Panel.tr("toolbox.depositBox"));
    }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 30, 0, 0, 0, 188, 171);
        fontRenderer.drawString(menu.tile.title().getFormattedText(), guiLeft + 45, guiTop + 4, 0x592424);
        inventory(0, 147);
        p.large(new ItemStack(menu.tile.getBlockType()), 222, 150, 4);
        for (int k = 0; k < Toolbox.KINDS; k++) {
            Slot s = menu.inventorySlots.get(GhostMenu.FIRST + k * Toolbox.EACH);
            ItemStack i = s.getStack().isEmpty() ? menu.tile.box.kind[k] : s.getStack();
            if (!i.isEmpty()) {
                int n = 0;
                for (int j = 0; j < Toolbox.EACH; j++) n += menu.inventorySlots.get(s.slotNumber + j).getStack().getCount();
                p.stack(i, guiLeft + s.xPos, guiTop + s.yPos);
                itemRender.renderItemOverlayIntoGUI(fontRenderer, i, guiLeft + s.xPos, guiTop + s.yPos, String.valueOf(n));
                GlStateManager.disableLighting();
            }
            if (k == over(mx, my)) { GlStateManager.disableDepth(); drawRect(guiLeft + s.xPos, guiTop + s.yPos, guiLeft + s.xPos + 16, guiTop + s.yPos + 16, 0x80FFFFFF); GlStateManager.enableDepth(); }
        }
    }
    private int over(int mx, int my) { for (int k = 0; k < Toolbox.KINDS; k++) { Slot s = menu.inventorySlots.get(GhostMenu.FIRST + k * Toolbox.EACH); if (isPointInRegion(s.xPos, s.yPos, 16, 16, mx, my)) return k; } return -1; }
    @Override
    protected void front(int mx, int my) {
        int k = over(mx, my);
        if (k < 0 || !mc.player.inventory.getItemStack().isEmpty()) return;
        Slot s = menu.inventorySlots.get(GhostMenu.FIRST + k * Toolbox.EACH);
        ItemStack i = s.getStack().isEmpty() ? menu.tile.box.kind[k] : s.getStack();
        if (!i.isEmpty()) renderToolTip(i, mx, my);
    }
    @Override
    protected void mouseClicked(int x, int y, int b) throws IOException {
        int k = over(x, y);
        if (k < 0 || b > 1) { super.mouseClicked(x, y, b); return; }
        Slot s = menu.inventorySlots.get(GhostMenu.FIRST + k * Toolbox.EACH);
        handleMouseClick(s, s.slotNumber, b, isShiftKeyDown() ? ClickType.QUICK_MOVE : ClickType.PICKUP);
    }
}
