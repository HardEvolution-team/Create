/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder;

import com.electrifiedded.archaiclib.modern.ponder.InputWindowElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;

/** A picture out of the sheet of the original. */
public final class Icon implements InputWindowElement.Icon {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/icons.png");
    private final int x, y;
    Icon(int x, int y) { this.x = x; this.y = y; }
    @Override public void draw(int at, int up) { Minecraft.getMinecraft().getTextureManager().bindTexture(SHEET); Gui.drawModalRectWithCustomSizedTexture(at, up, x * 16, y * 16, 16, 16, 256, 256); }
}
