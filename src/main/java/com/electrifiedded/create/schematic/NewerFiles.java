/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.schematic;

import com.electrifiedded.archaiclib.modern.build.Schematic;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.world.*;
import com.electrifiedded.create.*;
import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.trains.BlockTrack;
import net.minecraft.block.Block;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.math.*;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.*;

/** What is worth keeping of the settings in schematic files that the original made. */
public final class NewerFiles {
    private NewerFiles() {}

    /** once the blocks are registered */
    public static void init() {
        for (Block b : ForgeRegistries.BLOCKS) if (b.getRegistryName().getNamespace().equals(Reference.MOD_ID)) Schematic.NEWER.put(b.getRegistryName().toString(), (p, t) -> settings(t));
        likes();
        Schematic.NEWER.put("create:belt", NewerFiles::belt);
        Schematic.NEWER.put("create:track", (p, t) -> rails(t));
        ModernBlockStates.register("create:track", (n, p) -> ModernBlockStates.of(ModernBlockStates.copy((Boolean.parseBoolean(p.get("turn")) ? BlockTrack.TURN : BlockTrack.PLAIN).getDefaultState(), p)));
    }

    /** stones, woods and coats that 1.12.2 does not have, and what looks like them */
    private static final String[][] LIKE = {{"calcite", "diorite"}, {"tuff", "andesite"}, {"dripstone", "granite"}, {"deepslate", "scoria"}, {"warped", "dark_oak"}, {"crimson", "acacia"}, {"mangrove", "jungle"}, {"cherry", "birch"}, {"bamboo", "birch"}, {"waxed_", ""}, {"deepslate_zinc_ore", "zinc_ore"}, {"lit_blaze_burner", "blaze_burner"}, {"netherite_backtank", "copper_backtank"}};
    private static void likes() {
        java.util.function.Function<String, Block> own = n -> { net.minecraft.util.ResourceLocation r = new net.minecraft.util.ResourceLocation(Reference.MOD_ID, n); return ForgeRegistries.BLOCKS.containsKey(r) ? ForgeRegistries.BLOCKS.getValue(r) : null; };
        for (Block b : new ArrayList<>(ForgeRegistries.BLOCKS.getValuesCollection())) {
            if (!b.getRegistryName().getNamespace().equals(Reference.MOD_ID)) continue;
            String n = b.getRegistryName().getPath();
            for (String[] l : LIKE) {
                String to = l[1].isEmpty() ? n.contains("copper_") ? l[0] + n : n : n.equals(l[1]) || n.contains(l[1] + "_") && !l[1].contains("_o") && !l[1].contains("_b") || n.startsWith("dark_oak") && l[1].equals("dark_oak") || n.endsWith("_" + l[1]) ? n.replace(l[1], l[0]) : n;
                if (to.equals(n) || own.apply(to) != null) continue;
                ModernBlockStates.register(Reference.MOD_ID + ":" + to, (i, p) -> ModernBlockStates.of(ModernBlockStates.copy(b.getDefaultState(), p)));
            }
        }
    }

    private static NBTTagCompound settings(NBTTagCompound t) {
        NBTTagCompound r = new NBTTagCompound();
        for (String k : new String[]{"ScrollValue", "FilterAmount", "UpTo", "Inverted", "Bracket", "OnAboveAmount", "OffBelowAmount"}) if (t.hasKey(k)) r.setTag(k, t.getTag(k).copy());
        if (t.hasKey("Filter", 10)) { ItemStack s = ModernItems.fromModernNbt(t.getCompoundTag("Filter")); if (!s.isEmpty()) r.setTag("Filter", s.writeToNBT(new NBTTagCompound())); }
        if (t.hasKey("InteractionPoints")) {
            NBTTagList l = new NBTTagList();
            for (NBTBase b : t.getTagList("InteractionPoints", 10)) {
                NBTTagCompound n = new NBTTagCompound();
                BlockPos p = pos(((NBTTagCompound) b).getTag("Pos"));
                n.setIntArray("Pos", new int[]{p.getX(), p.getY(), p.getZ()});
                n.setString("Mode", ((NBTTagCompound) b).getString("Mode"));
                l.appendTag(n);
            }
            r.setTag("InteractionPoints", l);
        }
        return r;
    }
    private static NBTTagCompound belt(Map<String, String> p, NBTTagCompound t) {
        NBTTagCompound r = new NBTTagCompound();
        for (BlockBelt.Slope s : BlockBelt.Slope.values()) if (s.getName().equals(p.get("slope"))) r.setByte("Slope", (byte) s.ordinal());
        for (BlockBelt.Casing c : BlockBelt.Casing.values()) if (c.name().equals(t.getString("Casing"))) r.setByte("Casing", (byte) c.ordinal());
        for (EnumDyeColor c : EnumDyeColor.values()) if (c.name().equals(t.getString("Dye").replace("LIGHT_GRAY", "SILVER"))) r.setByte("Dye", (byte) c.getMetadata());
        return r;
    }

    // ---- bends of rails ----

    public static NBTTagCompound rails(NBTTagCompound t) {
        NBTTagCompound r = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        for (NBTBase b : t.getTagList("Connections", 10)) {
            NBTTagCompound n = (NBTTagCompound) b;
            NBTTagList e = n.getTagList("Positions", 10), s = n.getTagList("Smoothing", 10);
            if (e.tagCount() != 2) continue;
            Curve c = new Curve(new BlockPos[]{pos(e.getCompoundTagAt(0).getTag("Pos")), pos(e.getCompoundTagAt(1).getTag("Pos"))}, two(n, "Starts"), two(n, "Axes"), two(n, "Normals"), n.getBoolean("Primary"), n.getBoolean("Girder"));
            if (s.tagCount() == 2) c.lift = new int[]{s.getCompoundTagAt(0).getInteger("V"), s.getCompoundTagAt(1).getInteger("V")};
            l.appendTag(BlockTrack.Tile.level(c).write(BlockPos.ORIGIN));
        }
        r.setTag("Connections", l);
        return r;
    }
    private static Vec3d[] two(NBTTagCompound n, String k) { NBTTagList l = n.getTagList(k, 10); return new Vec3d[]{RailMath.read(l.getCompoundTagAt(0).getTagList("V", 6)), RailMath.read(l.getCompoundTagAt(1).getTagList("V", 6))}; }
    /** an array of three numbers since 1.20.5, X, Y and Z before */
    public static BlockPos pos(NBTBase b) {
        if (b instanceof NBTTagIntArray && ((NBTTagIntArray) b).getIntArray().length == 3) { int[] i = ((NBTTagIntArray) b).getIntArray(); return new BlockPos(i[0], i[1], i[2]); }
        return b instanceof NBTTagCompound ? new BlockPos(((NBTTagCompound) b).getInteger("X"), ((NBTTagCompound) b).getInteger("Y"), ((NBTTagCompound) b).getInteger("Z")) : BlockPos.ORIGIN;
    }
}
