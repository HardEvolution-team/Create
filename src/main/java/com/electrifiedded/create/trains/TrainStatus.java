/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

/** What the owner is told, once per trouble. */
public final class TrainStatus {
    private final Train train;
    private boolean navigation, conductor;
    boolean track;
    private final Deque<List<ITextComponent>> queue = new ArrayDeque<>();
    TrainStatus(Train t) { train = t; }

    private static ITextComponent line(String k, boolean good, Object... a) {
        ITextComponent c = new TextComponentString(" - "), m = new TextComponentTranslation("create.train.status." + k, a);
        c.getStyle().setColor(TextFormatting.GRAY);
        m.getStyle().setColor(good ? TextFormatting.GREEN : TextFormatting.GOLD);
        return c.appendSibling(m);
    }
    private void say(String k, boolean good, Object... a) { add(Collections.singletonList(line(k, good, a))); }
    private void add(List<ITextComponent> l) { queue.add(l); if (queue.size() > 3) queue.poll(); }
    void noWay(String k, Object... a) { if (navigation) return; navigation = true; say(k, false, a); }
    void way() { if (navigation) say("navigation_success", true); navigation = false; }
    void noDriver(boolean other) { if (conductor) return; conductor = true; say(other ? "opposite_driver" : "missing_driver", false); }
    void driver() { if (conductor) say("found_driver", true); conductor = false; }
    void byHand() { say("paused_for_manual", true); }
    void trouble(String k) { if (track) return; track = true; say(k, false); }
    void back() { if (track) say("back_on_track", true); track = false; }
    void fresh() { navigation = conductor = false; }
    void crash() {
        List<ITextComponent> l = new ArrayList<>();
        l.add(line("collision", false));
        for (Carriage c : train.carriages) for (Map.Entry<Integer, Carriage.Part> e : c.parts.entrySet()) if (e.getValue().at != null && l.size() < 3) { BlockPos p = new BlockPos(e.getValue().at); l.add(line("collision.where", false, DimensionManager.getProviderType(e.getKey()).getName(), p.getX() + ", " + p.getY() + ", " + p.getZ())); }
        add(l);
    }
    void tick() {
        if (queue.isEmpty() || train.owner == null) return;
        net.minecraft.server.MinecraftServer s = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        EntityPlayer p = s == null ? null : s.getPlayerList().getPlayerByUUID(train.owner);
        if (p == null) return;
        ITextComponent h = new TextComponentTranslation("create.train.status", train.title());
        h.getStyle().setColor(TextFormatting.GOLD);
        p.sendMessage(h);
        for (List<ITextComponent> l : queue) for (ITextComponent c : l) p.sendMessage(c);
        queue.clear();
    }
}
