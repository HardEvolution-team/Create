/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.Pose;
import com.electrifiedded.archaiclib.modern.block.ModernProps;
import com.electrifiedded.archaiclib.modern.client.PartRenderer;
import com.electrifiedded.archaiclib.modern.kinetics.client.PartialModel;
import com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient;
import com.electrifiedded.create.redstone.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.*;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.client.registry.ClientRegistry;

final class RedstoneRenderers {
    private RedstoneRenderers() {}
    private static final int DARK = 0x2C0300, RED = 0xCD0000;
    private static final PartialModel LAMP = PartialModel.of("create:block/diodes/indicator"), HANDLE = PartialModel.of("create:block/analog_lever/handle"), LEVER_LAMP = PartialModel.of("create:block/analog_lever/indicator"),
            PLUNGER = PartialModel.of("create:block/desk_bell/plunger"), BELL = PartialModel.of("create:block/desk_bell/bell");

    static void install() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileTimedDiode.class, new Diode());
        ClientRegistry.bindTileEntitySpecialRenderer(TileAnalogLever.class, new Lever());
        ClientRegistry.bindTileEntitySpecialRenderer(BlockDeskBell.Tile.class, new Bell());
        ClientRegistry.bindTileEntitySpecialRenderer(TileNixieTube.class, new Nixie());
        ClientRegistry.bindTileEntitySpecialRenderer(TileLink.class, new Field<>());
        ClientRegistry.bindTileEntitySpecialRenderer(TileObserver.class, new Field<>());
        ClientRegistry.bindTileEntitySpecialRenderer(TileThreshold.class, new Field<>());
    }

    private static final class Field<T extends TileEntity> extends PartRenderer<T> {
        @Override protected boolean batched() { return true; }
        @Override protected void parts(T t, IBlockState s, float partial) {}
        @Override protected void extras(T t, IBlockState s, double x, double y, double z, float partial) { ValueBoxClient.drawItems(t, x, y, z); }
    }

    private static final class Diode extends PartRenderer<TileTimedDiode> {
        @Override protected boolean batched() { return true; }
        @Override protected void parts(TileTimedDiode t, IBlockState s, float partial) { color(mix(DARK, RED, t.progress())); draw(LAMP, s); }
    }

    private static final class Lever extends PartRenderer<TileAnalogLever> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(TileAnalogLever t, IBlockState s, float partial) {
            float at = t.shown(partial) / 15;
            ModernProps.AttachFace f = s.getValue(ModernProps.FACE);
            turn(-s.getValue(ModernProps.FACING4).getHorizontalAngle(), f == ModernProps.AttachFace.FLOOR ? 0 : f == ModernProps.AttachFace.WALL ? 90 : 180);
            Pose.pushMatrix();
            Pose.translate(.5, 1 / 16d, .5);
            Pose.rotate(at * 90, 1, 0, 0);
            Pose.translate(-.5, -1 / 16d, -.5);
            draw(HANDLE, s);
            Pose.popMatrix();
            color(mix(DARK, RED, at));
            draw(LEVER_LAMP, s);
        }
    }

    private static final class Bell extends PartRenderer<BlockDeskBell.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(BlockDeskBell.Tile t, IBlockState s, float partial) {
            float p = t.swing(partial);
            if (p < .004f && !s.getValue(ModernProps.POWERED)) return;
            EnumFacing f = s.getValue(ModernProps.FACING6);
            float down = 1 - 4 * (float) Math.pow(Math.max(p - .5, 0) - .5, 2), k = (float) Math.pow(p, 1.25) * 8;
            turn(f.getAxis().isVertical() ? 0 : -f.getHorizontalAngle(), f == EnumFacing.UP ? 0 : f == EnumFacing.DOWN ? 180 : 90);
            Pose.pushMatrix();
            Pose.translate(0, down * -.75 / 16, 0);
            draw(PLUNGER, s);
            Pose.popMatrix();
            Pose.translate(.5, .5, .5);
            Pose.rotate(k * MathHelper.sin(p * 12.566f + t.phase), 1, 0, 0);
            Pose.rotate(k * MathHelper.cos(p * 12.566f + t.phase), 0, 0, 1);
            Pose.scale(.995f, .995f, .995f);
            Pose.translate(-.5, -.5, -.5);
            draw(BELL, s);
        }
    }

    private static final class Nixie extends PartRenderer<TileNixieTube> {
        /** by dye: in front, behind */
        private static final int[][] COLORS = {{0xEDEAE5, 0xBBB6B0}, {0xEE9246, 0xD94927}, {0xF062B0, 0xC04488}, {0x69CED2, 0x508AA5}, {0xE6D756, 0xE9AC29}, {0xA3DF55, 0x4FB16F}, {0xD5A8CB, 0xB86B95}, {0x5D666F, 0x313538},
                {0x95969B, 0x707070}, {0x3EABB4, 0x3C7872}, {0x9F54AE, 0x63366C}, {0x5391E1, 0x504B90}, {0xAC855C, 0x68533E}, {0x208A46, 0x1D6045}, {0xB13937, 0x632737}, {0x45403B, 0x21201F}};

        @Override
        protected void parts(TileNixieTube t, IBlockState s, float partial) {
            BlockNixieTube.Face f = s.getValue(BlockNixieTube.FACE);
            boolean back = f == BlockNixieTube.Face.WALL_REVERSED;
            GlStateManager.translate(.5, .5, .5);
            GlStateManager.rotate(-s.getValue(ModernProps.FACING4).getHorizontalAngle() - 90 + (back ? 180 : 0), 0, 1, 0);
            GlStateManager.rotate(f == BlockNixieTube.Face.WALL ? -90 : back ? 90 : 0, 0, 0, 1);
            EnumDyeColor c = ((BlockNixieTube) s.getBlock()).color;
            float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GlStateManager.disableLighting();
            GlStateManager.enableCull();
            for (int i = 0; i < 2; i++) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(i == 0 ? -.25 : .25, 0, 0);
                GlStateManager.scale(.05, -.05, .05);
                tube(t.sign(i), f == BlockNixieTube.Face.CEILING ? 5 : 3, COLORS[c.getMetadata()], t.getWorld().rand.nextFloat() / 4);
                GlStateManager.popMatrix();
            }
            GlStateManager.enableLighting();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        }

        private static void tube(String c, float height, int[] color, float flicker) {
            FontRenderer font = Minecraft.getMinecraft().fontRenderer;
            float x = (font.getStringWidth(c) - .5f) / -2f;
            sign(font, c, x, -height, 0, mix(color[0], color[1], flicker));
            sign(font, c, x + .5f, -height + .5f, -1 / 16f, color[1]);
            // from behind
            GlStateManager.scale(-1, 1, 1);
            sign(font, c, x, -height, 0, color[1]);
            sign(font, c, x - .5f, -height + .5f, -1 / 16f, mix(color[1], 0, .35f));
        }
        private static void sign(FontRenderer font, String c, float x, float y, float z, int color) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            font.drawString(c, 0, 0, 0xFF000000 | color, false);
            GlStateManager.popMatrix();
        }
    }
}
