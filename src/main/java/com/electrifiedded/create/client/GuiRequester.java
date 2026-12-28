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
import com.electrifiedded.archaiclib.modern.logistics.Stock;
import com.electrifiedded.archaiclib.modern.wrench.WrenchItem;
import com.electrifiedded.create.packages.*;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** What a redstone requester orders, and where to. */
public final class GuiRequester extends PanelMenuGui {
    private static final ResourceLocation SHEET = new ResourceLocation("create:textures/gui/requester.png");
    private final Shop.RequesterMenu menu;
    private final int[] count = new int[9];
    private boolean partial;
    private String address;
    public GuiRequester(Shop.RequesterMenu m) {
        super(m, 232, 120 + 108);
        menu = m;
        partial = m.tile.partial;
        address = m.tile.address;
        for (int i = 0; i < 9; i++) count[i] = i < m.tile.order.stacks.size() ? Math.max(1, m.tile.order.stacks.get(i).count) : 1;
    }
    @Override
    protected void parts() {
        Panel.Text t = p.text(53, 65, 114, 14, 2, 3, 25, address).calling(s -> address = s);
        t.field.setTextColor(0x555555);
        t.tips(() -> t.field.isFocused() ? Collections.emptyList() : address.trim().isEmpty() ? Arrays.asList(Panel.head(Panel.tr("gui.redstone_requester.requester_address")), Panel.soft(Panel.tr("gui.redstone_requester.requester_address_tip")), Panel.soft(Panel.tr("gui.redstone_requester.requester_address_tip_1")), Panel.hint("gui.schedule.lmb_edit")) : Arrays.asList(Panel.head(Panel.tr("gui.redstone_requester.requester_address_given")), Panel.soft("'" + address + "'")));
        p.icon(202, 95, Panel.CONFIRM, () -> mc.player.closeScreen());
        Panel.Icon a = p.icon(12, 95, 194, () -> { partial = true; again(); }), b = p.icon(30, 95, 195, () -> { partial = false; again(); });
        a.lit = partial; b.lit = !partial;
        a.tip(Panel.tr("gui.redstone_requester.allow_partial"));
        b.tip(Panel.tr("gui.redstone_requester.dont_allow_partial"));
    }
    @Override public void updateScreen() { super.updateScreen(); for (int i = 0; i < 9; i++) if (item(i).isEmpty()) count[i] = 1; }
    private ItemStack item(int i) { return menu.getSlot(GhostMenu.FIRST + i).getStack(); }
    private int over(int mx, int my) { int x = mx - guiLeft - 27, y = my - guiTop - 28; return x < 0 || y < 0 || y >= 16 || x % 20 >= 16 || x / 20 > 8 ? -1 : x / 20; }
    @Override protected void scrolled(int mx, int my, int d) { int i = over(mx, my); if (i < 0) super.scrolled(mx, my, d); else if (!item(i).isEmpty()) count[i] = MathHelper.clamp(count[i] + d * (isShiftKeyDown() ? 10 : 1), 1, 256); }
    @Override
    protected void behind(int mx, int my, float partial) {
        p.sheet(SHEET, 3, 0, 16, 16, 232, 120);
        inventory(-3, 124);
        ItemStack s = new ItemStack(AllContent.REDSTONE_REQUESTER);
        p.middle(s.getDisplayName(), 117, 4, 0x3D3C48);
        p.large(s, 245, 80, 3);
    }
    @Override protected void drawGuiContainerForegroundLayer(int mx, int my) { for (int i = 0; i < 9; i++) if (!item(i).isEmpty()) itemRender.renderItemOverlayIntoGUI(fontRenderer, item(i), 27 + i * 20, 28, "" + count[i]); }
    @Override public List<String> getItemToolTip(ItemStack s) { Slot q = getSlotUnderMouse(); int i = q == null ? -1 : q.slotNumber - GhostMenu.FIRST; return i < 0 ? super.getItemToolTip(s) : Arrays.asList(Panel.head(Panel.tr("gui.factory_panel.send_item", s.getDisplayName() + " x" + count[i])), Panel.hint("gui.factory_panel.scroll_to_change_amount"), Panel.hint("gui.scrollInput.shiftScrollsFaster")); }
    @Override
    public void onGuiClosed() {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Address", address);
        t.setBoolean("Partial", partial);
        t.setIntArray("Amounts", count);
        MenuMessages.send(menu.windowId, t);
        super.onGuiClosed();
    }
    /** the message must come before the window is closed */
    @Override protected void keyTyped(char c, int k) throws IOException { super.keyTyped(c, k); }
}
