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

/** Position, rotation and mirror of the held schematic. */
final class GuiSchematic extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/schematics.png");
    private final Panel.Text[] at = new Panel.Text[3];
    private final int[] start;
    private int turn, mirror;
    GuiSchematic() {
        super(192, 123);
        BlockPos b = SchematicClient.deployed ? SchematicClient.anchor() : new BlockPos(Minecraft.getMinecraft().player);
        start = new int[]{b.getX(), b.getY(), b.getZ()};
        turn = SchematicClient.rotation().ordinal();
        mirror = SchematicClient.mirror().ordinal();
    }
    @Override
    protected void parts() {
        for (int i = 0; i < 3; i++) { at[i] = p.text(50 + 40 * i, 28, 34, 10, 0, 0, 8, "" + start[i]); int k = i; at[i].calling(s -> { try { start[k] = Integer.parseInt(s.trim()); } catch (NumberFormatException e) { /* typing */ } }); }
        List<String> r = new ArrayList<>(), m = new ArrayList<>();
        for (String s : new String[]{"none", "cw90", "cw180", "cw270"}) r.add(Panel.tr("schematic.rotation." + s));
        for (String s : new String[]{"none", "leftRight", "frontBack"}) m.add(Panel.tr("schematic.mirror." + s));
        p.choice(45, 45, 118, 18, r, turn).titled(Panel.tr("schematic.rotation")).calling(i -> turn = i);
        p.choice(45, 67, 118, 18, m, mirror).titled(Panel.tr("schematic.mirror")).calling(i -> mirror = i);
        p.icon(w - 33, h - 24, Panel.CONFIRM, this::close);
    }
    @Override
    protected void keyTyped(char c, int k) throws IOException {
        if (isKeyComboCtrlV(k)) {
            String[] s = getClipboardString().replace(" ", "").split(",");
            try { if (s.length == 3) { int[] v = {Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2])}; System.arraycopy(v, 0, start, 0, 3); again(); return; } } catch (NumberFormatException e) { /* not a place */ }
        }
        super.keyTyped(c, k);
    }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 10, 8, w, h);
        p.middle(SchematicClient.name(), w / 2 - 4, 4, 0x505050);
        p.large(new ItemStack(AllContent.SCHEMATIC), w + 6, h - 40, 3);
    }
    @Override public void onGuiClosed() { super.onGuiClosed(); SchematicClient.put(new BlockPos(start[0], start[1], start[2]), Rotation.values()[turn], Mirror.values()[mirror]); }
}
