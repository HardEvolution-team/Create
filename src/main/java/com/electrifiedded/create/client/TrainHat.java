package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.kinetics.client.RotorMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureMap;

/** The cap of who drives a train. */
public final class TrainHat {
    private TrainHat() {}
    /** the matrix stands at the feet of the bird and is turned as it is */
    public static void onParrot() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.disableLighting();
        GlStateManager.translate(0, .72, -.1);
        GlStateManager.scale(.55, .55, .55);
        RotorMesh.draw(BurnerRenderer.HAT.model(), net.minecraft.init.Blocks.STONE.getDefaultState());
        GlStateManager.enableLighting();
    }
}
