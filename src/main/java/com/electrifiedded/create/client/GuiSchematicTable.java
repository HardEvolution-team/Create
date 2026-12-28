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

/** Which file goes onto the schematic. */
public final class GuiSchematicTable extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/schematics.png");
    private final BlockTable.Menu menu;
    private List<String> files = Collections.emptyList();
    private int at;
    private float shown;
    private boolean busy;
    public GuiSchematicTable(BlockTable.Menu m) { super(m, 214, 85 + 4 + 108); menu = m; files = SchematicClient.files(); }
    @Override
    protected void parts() {
        busy = menu.tile.file != null || menu.inventorySlots.get(GhostMenu.FIRST + 1).getHasStack();
        at = Math.min(at, Math.max(0, files.size() - 1));
        if (!files.isEmpty() && !busy) p.choice(45, 23, 139, 18, files, at).titled(Panel.tr("gui.schematicTable.availableSchematics")).calling(i -> at = i);
        p.icon(44, 58, Panel.CONFIRM, () -> { if (menu.canWrite() && at < files.size()) SchematicClient.upload(files.get(at)); }).enabled = !busy;
        p.icon(20, 23, 17, () -> { Schematics.folder().mkdirs(); OpenGlHelper.openFile(Schematics.folder()); }).tip(Panel.tr("gui.schematicTable.open_folder"));
        p.icon(206, 23, 19, () -> { files = SchematicClient.files(); again(); }).tip(Panel.tr("gui.schematicTable.refresh"));
    }
    @Override
    public void updateScreen() {
        super.updateScreen();
        boolean done = menu.inventorySlots.get(GhostMenu.FIRST + 1).getHasStack();
        shown = done ? 1 : menu.tile.file == null ? 0 : shown + (menu.tile.progress - shown) * .5f;
        if (busy != (menu.tile.file != null || done)) again();
    }
    @Override
    protected void behind(int mx, int my, float partial) {
        inventory(19, 89);
        p.sheet(SHEET, 0, 0, 10, 139, 214, 85);
        boolean done = menu.inventorySlots.get(GhostMenu.FIRST + 1).getHasStack();
        p.middle(Panel.tr("gui.schematicTable." + (menu.tile.file != null ? "uploading" : done ? "finished" : "title")), 103, 4, 0x505050);
        if (files.isEmpty()) fontRenderer.drawString(Panel.tr("gui.schematicTable.noSchematics"), guiLeft + 54, guiTop + 26, 0xD3D3D3);
        else if (menu.tile.file != null) fontRenderer.drawStringWithShadow(menu.tile.file, guiLeft + 51, guiTop + 28, 0xCCDDFF);
        p.large(new ItemStack(AllContent.SCHEMATIC_TABLE), 214, 45, 3);
        p.sheet(SHEET, 70, 59, 10, 224, (int) (84 * shown), 16);
    }
}
