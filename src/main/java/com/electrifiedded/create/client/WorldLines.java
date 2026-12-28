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

/** Thick coloured lines in the world, for what a tool points at. */
final class WorldLines {
    private WorldLines() {}
    private static double x, y, z;
    static void begin(float f) {
        net.minecraft.entity.Entity v = Minecraft.getMinecraft().getRenderViewEntity();
        x = v.lastTickPosX + (v.posX - v.lastTickPosX) * f; y = v.lastTickPosY + (v.posY - v.lastTickPosY) * f; z = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * f;
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }
    static void end() { GlStateManager.glLineWidth(1); GlStateManager.disableBlend(); GlStateManager.enableTexture2D(); GlStateManager.color(1, 1, 1, 1); GlStateManager.popMatrix(); }
    static void box(AxisAlignedBB b, int c, float width) { GlStateManager.glLineWidth(width); RenderGlobal.drawSelectionBoundingBox(b.offset(-x, -y, -z), (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1); }
    static void dot(Vec3d v, int c) { RenderGlobal.renderFilledBox(new AxisAlignedBB(v, v).grow(.08).offset(-x, -y, -z), (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1); }
    static void line(Vec3d a, Vec3d b, int c, float width) {
        GlStateManager.glLineWidth(width);
        BufferBuilder q = Tessellator.getInstance().getBuffer();
        q.begin(1, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_COLOR);
        q.pos(a.x - x, a.y - y, a.z - z).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
        q.pos(b.x - x, b.y - y, b.z - z).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
        Tessellator.getInstance().draw();
    }
}
