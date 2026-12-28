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

/** Ingredients and pictures of one field of a crafting blueprint. */
public final class GuiBlueprint extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/curiosities_2.png");
    private final Blueprint.Menu menu;
    public GuiBlueprint(Blueprint.Menu m) { super(m, 179, 221); menu = m; }
    @Override
    protected void parts() {
        p.icon(179 - 62, 109 - 24, Panel.TRASH, () -> MenuMessages.send(menu.windowId, new NBTTagCompound()));
        p.icon(179 - 33, 109 - 24, Panel.CONFIRM, () -> mc.player.closeScreen());
    }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 0, 109, 179, 109);
        fontRenderer.drawString(new ItemStack(AllContent.BLUEPRINT).getDisplayName(), guiLeft + 15, guiTop + 4, 0xFFFFFF);
        inventory(0, 113);
        p.large(new ItemStack(AllContent.BLUEPRINT), 182, 50, 3);
    }
    @Override
    protected void front(int mx, int my) {
        Slot s = getSlotUnderMouse();
        if (s == null || s.slotNumber < GhostMenu.FIRST || s.getHasStack() || !mc.player.inventory.getItemStack().isEmpty()) return;
        int i = s.slotNumber - GhostMenu.FIRST;
        List<String> l = new ArrayList<>();
        l.add(TextFormatting.GOLD + Panel.tr("crafting_blueprint." + (i < 9 ? "crafting_slot" : i == 9 ? "display_slot" : "secondary_display_slot")));
        if (i != 9) l.add(Panel.soft(Panel.tr("crafting_blueprint." + (i < 9 ? "filter_items_viable" : "optional"))));
        drawHoveringText(l, mx, my);
    }
}
