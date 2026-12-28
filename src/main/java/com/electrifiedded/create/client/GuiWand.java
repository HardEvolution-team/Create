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
import com.electrifiedded.archaiclib.modern.build.Mirrors;

/** Kind and position of the mirror. */
final class GuiWand extends PanelGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/curiosities.png");
    private final ItemStack wand;
    private final EnumHand hand;
    private Mirrors mirror;
    private int way;
    GuiWand(ItemStack s, EnumHand h) { super(188, 101); wand = s; hand = h; mirror = SymmetryWand.mirror(s); way = SymmetryWand.way(s); }
    @Override
    protected void parts() {
        List<String> l = new ArrayList<>(), w2 = new ArrayList<>();
        for (Mirrors m : Mirrors.values()) l.add(Panel.tr("symmetry.mirror." + m.key));
        for (String s : mirror.ways) w2.add(Panel.tr("orientation." + s));
        p.choice(45, 21, 109, 18, l, mirror.ordinal()).at(6, 7).titled(Panel.tr("gui.symmetryWand.mirrorType")).calling(i -> { mirror = Mirrors.values()[i]; way = 0; again(); });
        p.choice(45, 43, 109, 18, w2, way).at(6, 7).titled(Panel.tr("gui.symmetryWand.orientation")).calling(i -> way = i);
        p.icon(w - 33, h - 24, Panel.CONFIRM, this::close);
    }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 0, 0, 0, 131, w, h);
        p.middle(wand.getDisplayName(), w / 2, 4, 0x592424);
        PartialModel m = ToolsClient.MIRRORS[mirror.ordinal()];
        if (m.model() != null) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(p.left + 26, p.top + 39, 100);
            GlStateManager.scale(16, -16, 16);
            GlStateManager.rotate(22.5f, .3f, 1, 0);
            GlStateManager.translate(-.1f, -.5f, 0);
            GlStateManager.rotate(mirror.turned(way), 0, 1, 0);
            GlStateManager.translate(-.5f, 0, -.5f);
            mc.getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.disableLighting();
            GlStateManager.enableDepth();
            RotorMesh.draw(m.model(), Blocks.STONE.getDefaultState());
            GlStateManager.popMatrix();
            GlStateManager.color(1, 1, 1, 1);
        }
        p.large(wand, w + 2, h - 62, 4);
    }
    @Override public void onGuiClosed() { super.onGuiClosed(); NBTTagCompound t = new NBTTagCompound(); t.setInteger("Mirror", mirror.ordinal()); t.setInteger("Way", way); MenuMessages.held(hand, t); }
}
