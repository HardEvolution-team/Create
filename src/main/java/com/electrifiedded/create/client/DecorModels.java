/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.client.ConnectedModel.*;
import com.electrifiedded.archaiclib.modern.multi.MultiBlocks;
import com.electrifiedded.create.CreateConfig;
import com.electrifiedded.create.decor.*;
import com.electrifiedded.create.logistics.BlockVault;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/** Textures that go on over building blocks. */
final class DecorModels {
    private DecorModels() {}

    private static Sheet sheet(String from, String to, Kind k) { return new Sheet("create:block/" + from, "create:block/" + to + "_connected", k); }
    private static void add(String id, Rule r) { ModelWraps.add("create:" + id, m -> new ConnectedModel(m, r)); }

    /** next to a block of the same kind that is not covered on this side */
    private static class Same implements Rule {
        final Sheet side, end;
        Same(Sheet side, Sheet end) { this.side = side; this.end = end; }
        @Override public Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) { return f.getAxis().isHorizontal() ? side : end; }
        @Override public boolean joins(IBlockAccess w, BlockPos p, BlockPos o, EnumFacing f) {
            Block b = w.getBlockState(p).getBlock();
            return w.getBlockState(o).getBlock() == b && w.getBlockState(o.offset(f)).getBlock() != b;
        }
    }

    /** a casing, or the closed sides of something cased in it */
    private static final class Cased implements Rule {
        final Sheet sheet;
        final String casing, sprite;
        Cased(String casing) { this.casing = casing; sheet = DecorModels.sheet(casing, casing, Kind.ALL); sprite = "create:block/" + casing; }
        /** null = this side is not made of a casing */
        private static String of(IBlockState s, EnumFacing f) {
            Block b = s.getBlock();
            String n = b.getRegistryName() == null ? "" : b.getRegistryName().toString();
            if (!n.startsWith("create:")) return null;
            n = n.substring(7);
            if (n.equals("andesite_casing") || n.equals("brass_casing") || n.equals("copper_casing")) return n;
            if (n.endsWith("_encased_shaft")) return s.getValue(ModernProps.AXIS) != f.getAxis() ? n.replace("_encased_shaft", "_casing") : null;
            if (n.endsWith("_encased_cogwheel") || n.endsWith("_encased_large_cogwheel")) return s.getValue(ModernProps.AXIS) == f.getAxis() && !s.getValue(f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? com.electrifiedded.create.kinetics.BlockEncasedCogwheel.TOP : com.electrifiedded.create.kinetics.BlockEncasedCogwheel.BOTTOM) ? n.substring(0, n.indexOf('_')) + "_casing" : null;
            if (n.equals("gearbox")) return s.getValue(ModernProps.AXIS) == f.getAxis() ? "andesite_casing" : null;
            return null;
        }
        @Override public Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) { return t.getIconName().equals(sprite) && casing.equals(of(s, f)) ? sheet : null; }
        @Override public boolean joins(IBlockAccess w, BlockPos p, BlockPos o, EnumFacing f) {
            IBlockState s = w.getBlockState(o), c = w.getBlockState(o.offset(f));
            return casing.equals(of(s.getActualState(w, o), f)) && !casing.equals(of(c.getActualState(w, o.offset(f)), f.getOpposite()));
        }
    }

    private static final class Pillar extends Same {
        Pillar(Sheet side, Sheet end) { super(side, end); }
        private static EnumFacing.Axis axis(IBlockState s) { return s.getValue(ModernProps.AXIS); }
        @Override public Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) { return f.getAxis() == axis(s) ? end : side; }
        @Override public EnumFacing[] picture(IBlockState s, EnumFacing f) { return ConnectedModel.lying(f, axis(s)); }
        @Override public boolean joins(IBlockAccess w, BlockPos p, BlockPos o, EnumFacing f) {
            IBlockState s = w.getBlockState(p), t = w.getBlockState(o);
            if (s.getBlock() != t.getBlock() || axis(s) != axis(t)) return false;
            return f.getAxis() != axis(s) || w.getBlockState(o.offset(f)) != s;
        }
    }

    private static final class Roof implements Rule {
        private static final int[][] STAIRS = {{1, 6, 9, 4}, {14, 12, 13, 15}, {2, 10, 8, 0}};
        final Sheet top;
        Roof(Sheet s) { top = s; }
        @Override public Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) { return f == EnumFacing.UP ? top : null; }

        private static boolean low(IBlockState s) { return s.getBlock() instanceof ModernSlab && s.getValue(ModernSlab.TYPE) == ModernProps.SlabType.BOTTOM; }
        private static double height(IBlockAccess w, BlockPos p) { AxisAlignedBB b = w.getBlockState(p).getCollisionBoundingBox(w, p); return b == null ? 0 : b.maxY; }
        private static boolean high(IBlockAccess w, IBlockState s, BlockPos o) {
            return low(s) ? height(w, o) > .5 : height(w, o.up()) > 0;
        }
        @Override
        public boolean joins(IBlockAccess w, BlockPos p, BlockPos o, EnumFacing f) {
            IBlockState s = w.getBlockState(p), t = w.getBlockState(o);
            if (CopperRoof.is(t.getBlock()) && low(s) == low(t) || high(w, s, o)) return true;
            int dx = o.getX() - p.getX(), dz = o.getZ() - p.getZ();
            if (dx != 0 && dz != 0) return false;
            EnumFacing d = EnumFacing.getFacingFromVector(dx, 0, dz);
            return high(w, s, p.offset(d.rotateY())) || high(w, s, p.offset(d.rotateYCCW()));
        }
        @Override
        public int fixedCell(PlacedState p, EnumFacing f) {
            IBlockState s = p.plain;
            if (!(s.getBlock() instanceof BlockStairs) || s.getValue(BlockStairs.HALF) != BlockStairs.EnumHalf.BOTTOM) return -1;
            BlockStairs.EnumShape h = s.getValue(BlockStairs.SHAPE);
            EnumFacing d = s.getValue(BlockStairs.FACING);
            if (h == BlockStairs.EnumShape.OUTER_LEFT || h == BlockStairs.EnumShape.INNER_LEFT) d = d.rotateYCCW();
            int type = h == BlockStairs.EnumShape.STRAIGHT ? 0 : h == BlockStairs.EnumShape.INNER_LEFT || h == BlockStairs.EnumShape.INNER_RIGHT ? 1 : 2;
            return STAIRS[type][d.getHorizontalIndex()];
        }
    }

    private static final class Vault implements Rule {
        private final Sheet[][] sheets = new Sheet[4][2];
        Vault() {
            String[] n = {"front", "top", "bottom", "side"};
            for (int i = 0; i < 4; i++) for (int l = 0; l < 2; l++) sheets[i][l] = new Sheet("create:block/vault/vault_" + n[i] + "_small", "create:block/vault/vault_" + n[i] + (l == 0 ? "_medium" : "_large"), Kind.RECTANGLE);
        }
        @Override public Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) {
            int i = f.getAxis() == s.getValue(ModernProps.HORIZONTAL_AXIS) ? 0 : f == EnumFacing.UP ? 1 : f == EnumFacing.DOWN ? 2 : 3;
            return sheets[i][s.getValue(BlockVault.LARGE) ? 1 : 0];
        }
        @Override public EnumFacing[] picture(IBlockState s, EnumFacing f) { return ConnectedModel.vault(f, s.getValue(ModernProps.HORIZONTAL_AXIS)); }
        @Override public boolean joins(IBlockAccess w, BlockPos p, BlockPos o, EnumFacing f) { return MultiBlocks.joined(w, p, o); }
    }

    static void install() {
        if (CreateConfig.palettes) {
            for (String s : AllDecor.STONES) {
                String at = "palettes/stone_types/", n = "/" + s + "_cut_";
                Sheet cap = sheet(at + "cap" + n + "cap", at + "cap" + n + "cap", Kind.ALL);
                add("layered_" + s, new Same(sheet(at + "layered" + n + "layered", at + "layered" + n + "layered", Kind.ROW), cap));
                add(s + "_pillar", new Pillar(sheet(at + "pillar" + n + "pillar", at + "pillar" + n + "pillar", Kind.RECTANGLE), cap));
            }
            for (String age : CopperRoof.AGES) for (String k : new String[]{"shingle", "tile"}) {
                Rule r = new Roof(sheet("copper/" + age + "copper_roof_top", "copper/" + age + "copper_" + k + "s_top", Kind.ROOF));
                for (String part : new String[]{"s", "_slab", "_stairs"}) add(age + "copper_" + k + part, r);
            }
        }
        Sheet framed = sheet("palettes/framed_glass", "palettes/framed_glass", Kind.ALL), across = sheet("palettes/framed_glass", "palettes/horizontal_framed_glass", Kind.ROW), up = sheet("palettes/framed_glass", "palettes/vertical_framed_glass", Kind.VERTICAL);
        both("framed_glass", new Same(framed, framed));
        both("horizontal_framed_glass", new Same(across, framed));
        both("vertical_framed_glass", new Same(up, null));
        for (String s : AllDecor.WOODS) window(s + "_window", Kind.VERTICAL);
        window("ornate_iron_window", Kind.VERTICAL);
        window("industrial_iron_window", Kind.RECTANGLE);
        Sheet[] old = new Sheet[4];
        for (int i = 0; i < 4; i++) old[i] = sheet("palettes/weathered_iron_window", "palettes/weathered_iron_window_" + (i + 1), Kind.RECTANGLE);
        both("weathered_iron_window", new Same(null, null) {
            @Override public Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) { return f.getAxis().isVertical() ? null : old[0]; }
            @Override public Sheet sheetAt(PlacedState s, EnumFacing f, TextureAtlasSprite t) { return f.getAxis().isVertical() ? null : old[(int) (MathHelper.getPositionRandom(s.pos) >> 16 & 3)]; }
        });
        add("railway_casing", new Same(sheet("railway_casing_side", "railway_casing_side", Kind.ALL), sheet("railway_casing", "railway_casing", Kind.ALL)));
        add("item_vault", new Vault());
        for (String c : new String[]{"andesite", "brass"}) for (String k : new String[]{"shaft", "cogwheel", "large_cogwheel"}) add(c + "_encased_" + k, new Cased(c + "_casing"));
        for (String c : new String[]{"andesite_casing", "brass_casing", "copper_casing"}) add(c, new Cased(c));
        add("gearbox", new Cased("andesite_casing"));
        Sheet top = sheet("tunnel/brass_tunnel_top", "tunnel/brass_tunnel_top", Kind.VERTICAL);
        add("brass_tunnel", new Rule() {
            @Override public Sheet sheet(IBlockState s, EnumFacing f, TextureAtlasSprite t) { return f == EnumFacing.UP && t.getIconName().equals("create:block/tunnel/brass_tunnel_top") ? top : null; }
            @Override public boolean joins(IBlockAccess w, BlockPos p, BlockPos o, EnumFacing f) { return w.getTileEntity(p) instanceof com.electrifiedded.create.logistics.TileBrassTunnel && ((com.electrifiedded.create.logistics.TileBrassTunnel) w.getTileEntity(p)).joined(o); }
        });

        SlidingDoorRenderer r = new SlidingDoorRenderer();
        for (Block b : AllDecor.DOORS) if (((ModernSlidingDoor) b).folds) { String p = "create:block/" + b.getRegistryName().getPath() + "/fold_"; r.fold(b, p + "left", p + "right"); }
        ClientRegistry.bindTileEntitySpecialRenderer(ModernSlidingDoor.Tile.class, r);
    }

    private static void both(String id, Rule r) { add(id, r); add(id + "_pane", r); }
    private static void window(String id, Kind k) { both(id, new Same(sheet("palettes/" + id, "palettes/" + id, k), null)); }
}
