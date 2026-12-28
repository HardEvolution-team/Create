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
import com.electrifiedded.archaiclib.modern.display.client.FlapText;
import com.electrifiedded.create.display.*;

/** Flaps of a display board, the bulb of a display link. */
final class DisplayRenderers {
    private DisplayRenderers() {}
    private static final PartialModel COG = PartialModel.of("create:block/cogwheel_shaftless"), TUBE = PartialModel.of("create:block/display_link/tube"), GLOW = PartialModel.of("create:block/display_link/glow");
    static void install() {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(Board.class, new Flaps());
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(BlockDisplayLink.Tile.class, new Bulb());
    }

    private static final class Flaps extends KineticRenderer<Board> {
        @Override
        protected void parts(Board t, IBlockState s, float partial) {
            EnumFacing f = s.getValue(ModernProps.FACING4);
            turn(COG.model(), s, f.getAxis(), angle(t, s, f.getAxis(), 1, partial), EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, f.getAxis()), true);
            if (!t.isMain) return;
            float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
            GlStateManager.translate(.5, .5, .5);
            GlStateManager.rotate(-f.getHorizontalAngle(), 0, 1, 0);
            GlStateManager.translate(-.5, .5, .5 - 3 / 16d + .002);
            GlStateManager.scale(1 / 32f, -1 / 32f, 1 / 32f);
            GlStateManager.disableLighting();
            List<com.electrifiedded.archaiclib.modern.display.FlapRow> l = t.rows();
            for (int i = 0; i < l.size(); i++) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(t.wide * 16 - FlapText.width(l.get(i)) / 2 + 1, i * 16 + 4.5f, 0);
                if (t.glows(i)) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
                FlapText.draw(l.get(i), t.color(i), i, t.speed() == 0 || !t.fastEnough(), (float) KineticClock.time(partial));
                if (t.glows(i)) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
                GlStateManager.popMatrix();
            }
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableLighting();
        }
        @Override public boolean isGlobalRenderer(Board t) { return t.isMain; }
    }

    private static final class Bulb extends PartRenderer<BlockDisplayLink.Tile> {
        @Override
        protected void parts(BlockDisplayLink.Tile t, IBlockState s, float partial) {
            float g = t.glow(partial);
            if (g < .125f) return;
            EnumFacing f = s.getValue(ModernProps.FACING6);
            boolean flat = f.getAxis().isHorizontal();
            turn(flat ? 180 - f.getHorizontalAngle() : 180, f == EnumFacing.UP ? 0 : f == EnumFacing.DOWN ? 180 : -90);
            GlStateManager.translate((flat ? 11 : 5) / 16f, 7 / 16f, (flat ? 5 : 11) / 16f);
            float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            draw(TUBE, s);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
            GlStateManager.disableLighting();
            g = (float) (1 - 2 * Math.pow(Math.min(g, 1) - .75, 2));
            GlStateManager.color(g, g, g, 1);
            draw(GLOW, s);
            GlStateManager.enableLighting();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        }
    }
}
