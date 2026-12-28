/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.BatchedTiles;
import com.electrifiedded.archaiclib.modern.client.Pose;
import com.electrifiedded.archaiclib.modern.client.ModelSprites;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.create.processing.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

/** The blaze in its burner: head, rods, and flames under a basin. */
class BurnerRenderer extends TileEntitySpecialRenderer<TileBlazeBurner> implements BatchedTiles {
    private static PartialModel part(String n) { return PartialModel.of("create:block/blaze_burner/" + n); }
    private static final PartialModel INERT = part("blaze/inert"), IDLE = part("blaze/idle"), ACTIVE = part("blaze/active"), SUPER = part("blaze/super"), SUPER_ACTIVE = part("blaze/super_active"),
            RODS = part("rods_small"), RODS2 = part("rods_large"), SUPER_RODS = part("superheated_rods_small"), SUPER_RODS2 = part("superheated_rods_large"),
            FLAME = part("flame"), GOGGLES = part("goggles"), GOGGLES_SMALL = part("goggles_small");
    static final PartialModel HAT = PartialModel.of("create:entity/train_hat");
    private static final String SPRITE = "create:block/blaze_burner_flame", SCROLL = SPRITE + "_scroll", SUPER_SCROLL = SPRITE + "_superheated_scroll";

    @Override public boolean drawsInBatch() { return true; }
    BurnerRenderer() { ModelSprites.stitch(SCROLL, SUPER_SCROLL); }

    @Override
    public void render(TileBlazeBurner t, double x, double y, double z, float partial, int destroyStage, float alpha) {
        BlazeHeat h = t.heat();
        if (h == BlazeHeat.NONE) return;
        IBlockState s = t.getWorld().getBlockState(t.getPos());
        float lift = t.liftBefore + (t.lift - t.liftBefore) * partial, yaw = t.yawBefore + (t.yaw - t.yawBefore) * partial;
        boolean below = lift > .125f, hot = h == BlazeHeat.SEETHING, burning = h.atLeast(BlazeHeat.FADING);
        double time = KineticClock.time(partial), wave = (time + (t.getPos().hashCode() & 0xffff) % 13 * 16) / 16;
        int soft = burning ? 64 : 16;
        double head = Math.sin(wave) / soft - lift * .75;

        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        Pose.begin(x, y, z);
        if (Pose.soft()) OpenGlHelper.lastBrightnessX = OpenGlHelper.lastBrightnessY = 240;
        else {
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        }
        Pose.disableLighting();
        Pose.color(1, 1, 1, 1);

        PartialModel blaze = hot ? below ? SUPER_ACTIVE : SUPER : burning ? below && h == BlazeHeat.KINDLED ? ACTIVE : IDLE : INERT;
        draw(blaze, s, head, yaw);
        if (t.goggles) draw(blaze == INERT ? GOGGLES_SMALL : GOGGLES, s, head + .5, yaw);
        if (t.hat) {
            Pose.pushMatrix();
            Pose.translate(.5, head + (blaze == INERT ? .5 : .75), .5);
            Pose.rotate(yaw + 180, 0, 1, 0);
            if (blaze == INERT) Pose.scale(.75, .75, .75);
            RotorMesh.draw(HAT.model(), s);
            Pose.popMatrix();
        }
        if (burning) {
            draw(hot ? SUPER_RODS : RODS, s, Math.sin(wave + Math.PI) / soft + lift + .125, 0);
            draw(hot ? SUPER_RODS2 : RODS2, s, Math.sin(wave + Math.PI / 2) / soft + lift - 3 / 16., 0);
        }
        if (burning && below) flame(s, yaw, hot ? SUPER_SCROLL : SCROLL, (1 / 32. + h.ordinal() / 64.) * time);

        Pose.enableLighting();
        if (Pose.soft()) { OpenGlHelper.lastBrightnessX = lx; OpenGlHelper.lastBrightnessY = ly; }
        else OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        Pose.end();
    }

    private static void draw(PartialModel m, IBlockState s, double up, float yaw) {
        Pose.pushMatrix();
        Pose.translate(.5, up, .5);
        Pose.rotate(yaw, 0, 1, 0);
        Pose.translate(-.5, 0, -.5);
        RotorMesh.draw(m.model(), s);
        Pose.popMatrix();
    }

    /** the model has the still sprite; the scrolling one is twice as large each way, so the texture is moved over half of it */
    private static void flame(IBlockState s, float yaw, String sprite, double at) {
        TextureAtlasSprite from = ModelSprites.sprite(SPRITE), to = ModelSprites.sprite(sprite);
        double v = at % 1 * (to.getMaxV() - to.getMinV()) / 2, u = at / 2 % 1 * (to.getMaxU() - to.getMinU()) / 2;
        Pose.moved(to.getMinU() - from.getMinU() + u, to.getMinV() - from.getMinV() + v, () -> draw(FLAME, s, 0, yaw));
    }
}
