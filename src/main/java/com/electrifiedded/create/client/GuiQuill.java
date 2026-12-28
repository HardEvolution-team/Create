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

/** Name of a new schematic. */
final class GuiQuill extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/schematics_2.png");
    private String name = "";
    GuiQuill() { super(213, 79); }
    private void end(boolean upload) { close(); SchematicClient.save(name.trim().isEmpty() ? Panel.tr("schematicAndQuill.fallbackName") : name, upload); }
    @Override
    protected void parts() {
        Panel.Text t = p.text(49, 28, 131, 10, 0, 0, 35, name);
        t.calling(s -> name = s);
        t.field.setFocused(true);
        p.icon(7, 55, Panel.TRASH, () -> { SchematicClient.discard(); close(); }).tip(Panel.tr("action.discard"));
        p.icon(158, 55, Panel.CONFIRM, () -> end(false)).tip(Panel.tr("action.saveToFile"));
        p.icon(180, 55, 128, () -> end(true)).tip(Panel.tr("schematicAndQuill.convert"));
    }
    @Override protected void keyTyped(char c, int k) throws IOException { if (k == Keyboard.KEY_RETURN) end(false); else super.keyTyped(c, k); }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 0, PROMPT, w, h);
        p.middle(Panel.tr("schematicAndQuill.title"), w / 2 - 4, 4, 0x505050);
        p.stack(new ItemStack(AllContent.SCHEMATIC), p.left + 22, p.top + 24);
        p.large(new ItemStack(AllContent.SCHEMATIC_AND_QUILL), w + 6, h - 38, 3);
    }
    private static final int PROMPT = 0;
}
