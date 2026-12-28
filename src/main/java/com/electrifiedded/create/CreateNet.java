/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create;

import com.electrifiedded.archaiclib.v1710.api.network.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.relauncher.Side;

import java.util.*;
import java.util.function.BiConsumer;

/** One packet with a name for everything that is not worth its own. What comes from a client has to be checked by its receiver. */
public final class CreateNet {
    private CreateNet() {}
    private static ArchaicChannel channel;
    private static final Map<String, BiConsumer<EntityPlayer, NBTTagCompound>> SERVER = new HashMap<>(), CLIENT = new HashMap<>();
    static void install() { channel = new ArchaicChannel("create", Message.class); }

    public static void onServer(String id, BiConsumer<EntityPlayer, NBTTagCompound> c) { SERVER.put(id, c); }
    /** the player is the own one */
    public static void onClient(String id, BiConsumer<EntityPlayer, NBTTagCompound> c) { CLIENT.put(id, c); }

    private static Message of(String id, NBTTagCompound t) { Message m = new Message(); m.id = id; m.data = t; return m; }
    public static void toServer(String id, NBTTagCompound t) { channel.sendToServer(of(id, t)); }
    public static void toPlayer(EntityPlayer p, String id, NBTTagCompound t) { if (p instanceof EntityPlayerMP && ((EntityPlayerMP) p).connection != null) channel.sendToPlayer(of(id, t), (EntityPlayerMP) p); }
    /** those who see the place */
    public static void around(net.minecraft.world.World w, double x, double y, double z, double range, String id, NBTTagCompound t) {
        for (EntityPlayer p : w.playerEntities) if (p.getDistanceSq(x, y, z) < range * range) toPlayer(p, id, t);
    }
    public static void toAll(String id, NBTTagCompound t) {
        net.minecraft.server.MinecraftServer s = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s != null) for (EntityPlayerMP p : s.getPlayerList().getPlayers()) toPlayer(p, id, t);
    }

    public static final class Message extends AbstractPacket {
        String id;
        NBTTagCompound data;
        @Override public void writeTo(ByteBuf b, Side s) { ByteBufUtils.writeUTF8String(b, id); ByteBufUtils.writeTag(b, data); }
        @Override public void readFrom(ByteBuf b, Side s) { id = ByteBufUtils.readUTF8String(b); data = ByteBufUtils.readTag(b); }
        @Override
        public void execute(Side s, EntityPlayer p) {
            BiConsumer<EntityPlayer, NBTTagCompound> c = (s == Side.SERVER ? SERVER : CLIENT).get(id);
            if (c != null && data != null && p != null) c.accept(p, data);
        }
    }
}
