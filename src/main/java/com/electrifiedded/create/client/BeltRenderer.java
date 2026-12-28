/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.IRotor;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.belt.BlockBelt.*;
import com.electrifiedded.create.belt.TileBelt;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;

import java.util.Random;

/** Each block draws its piece of the belt, its pulley, and the items above it. */
class BeltRenderer extends KineticRenderer<TileBelt> {
        @Override protected boolean quietExtras() { return true; }
    private static PartialModel part(String n) { return PartialModel.of("create:block/belt/" + n); }
    /** start, middle, end */
    private static final PartialModel[] TOP = {part("start"), part("middle"), part("end")}, BOTTOM = {part("start_bottom"), part("middle_bottom"), part("end_bottom")},
            DIAGONAL = {part("diagonal_start"), part("diagonal_middle"), part("diagonal_end")};
    private static final PartialModel PULLEY = PartialModel.of("create:block/belt_pulley");

    BeltRenderer() {
        ModelSprites.stitchTall("create:block/belt_scroll", "create:block/belt_diagonal_scroll");
        for (EnumDyeColor c : EnumDyeColor.values()) ModelSprites.stitchTall(scroll(c, false), scroll(c, true));
    }

    private static String scroll(EnumDyeColor c, boolean diagonal) {
        String end = diagonal ? "_diagonal_scroll" : "_scroll";
        return "create:block/belt" + (c == null ? "" : "/" + (c == EnumDyeColor.SILVER ? "light_gray" : c.getName())) + end;
    }

    private static final float[] TURN = new float[9], SIDE = spin(new float[9], Axis.Z, 90), STANDING = spin(new float[9], Axis.X, 90);
    @Override protected boolean batched() { return true; }

    @Override
    protected void parts(TileBelt t, IBlockState s, float partial) {
        if (!(s.getBlock() instanceof BlockBelt)) return;
        Slope slope = s.getValue(BlockBelt.SLOPE);
        Part part = s.getValue(BlockBelt.PART);
        EnumFacing f = s.getValue(BlockBelt.FACING);
        boolean diagonal = slope.diagonal(), sideways = slope == Slope.SIDEWAYS, positive = f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE, alongX = f.getAxis() == Axis.X;
        int piece = part == Part.START ? 0 : part == Part.END ? 2 : 1;
        if (slope == Slope.DOWNWARD || slope == Slope.VERTICAL && positive) piece = 2 - piece;

        float[] r = spin(TURN, Axis.Y, (alongX ? -f.getHorizontalAngle() : f.getHorizontalAngle()) + (slope == Slope.UPWARD ? 180 : 0) + (sideways ? 270 : 0));
        if (sideways) times(r, SIDE);
        if (!slope.carries()) times(r, STANDING);

        float speed = t.speed();
        boolean back = diagonal ? slope == Slope.DOWNWARD ^ alongX : sideways ? !positive : alongX;
        double way = KineticClock.time(partial) * speed * (back ? -1 : 1) * (positive ? 1 : -1) / (31.5 * 16);
        if (diagonal) strip(DIAGONAL[piece], s, "create:block/belt_diagonal", t, way, 3 / 8d);
        else {
            strip(TOP[piece], s, "create:block/belt", t, way, .5);
            strip(BOTTOM[piece], s, "create:block/belt_offset", t, way + .5, .5);
        }

        if (part.pulley()) {
            Axis a = ((IRotor) s.getBlock()).rotorAxis(s);
            turn(PULLEY.model(), s, a, angle(t, s, a, 1, partial), EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, a), true);
        }
    }

    /** @param part the scrolling texture repeats after this part of its height */
    private static void strip(PartialModel m, IBlockState s, String sprite, TileBelt t, double way, double part) {
        if (t.speed() == 0 && t.color == null) { place(m.model(), s, TURN, 0, 0); return; }
        String to = scroll(t.color, sprite.endsWith("diagonal"));
        net.minecraft.client.renderer.texture.TextureAtlasSprite a = ModelSprites.sprite(sprite), b = ModelSprites.sprite(to);
        place(m.model(), s, TURN, b.getMinU() - a.getMinU(), b.getMinV() - a.getMinV() + (float) ((way - Math.floor(way)) * part) * (b.getMaxV() - b.getMinV()));
    }

    // ---- items ----

    @Override
    protected void extras(TileBelt t, IBlockState s, double x, double y, double z, float partial) {
        if (!(s.getBlock() instanceof BlockBelt) || x * x + y * y + z * z > 48 * 48) return;
        TileBelt c = t.controllerTile();
        if (c == null || c.lineLength() == 0 || !s.getValue(BlockBelt.SLOPE).carries()) return;
        boolean moving = c.speed() != 0;
        for (Carried i : c.line().shown()) {
            float at = moving ? i.prevPosition + (i.position - i.prevPosition) * partial : i.position;
            // the block below draws it, so it has the light of its place
            if (MathHelper.clamp(MathHelper.floor(at), 0, c.lineLength() - 1) != t.index()) continue;
            item(t, c, s, i, at, moving ? i.prevSide + (i.side - i.prevSide) * partial : i.side, x, y, z);
        }
    }

    private static void item(TileBelt t, TileBelt c, IBlockState s, Carried i, float at, float side, double x, double y, double z) {
        EnumFacing f = s.getValue(BlockBelt.FACING);
        Slope slope = s.getValue(BlockBelt.SLOPE);
        boolean alongX = f.getAxis() == Axis.X;
        Vec3d p = c.linePoint(at).subtract(t.getPos().getX(), t.getPos().getY(), t.getPos().getZ());
        x += p.x + (alongX ? 0 : side);
        y += p.y + 7 / 16d;
        z += p.z - (alongX ? side : 0);
        Pose.begin(x, y, z);
        Pose.shade();
        Pose.color(1, 1, 1, 1);
        if (slope.diagonal() && at > .5f && at < c.lineLength() - .5f) {
            boolean forward = slope == Slope.DOWNWARD ^ f.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
            if (!LyingItemRules.isUpright(i.stack)) Pose.rotate(forward == !alongX ? -45 : 45, alongX ? 0 : 1, 0, alongX ? 1 : 0);
            Pose.translate(0, 1 / 8f, 0);
        }
        // two items in one place do not flicker
        Pose.translate(0, (i.angle & 7) / 4096f, 0);
        LyingItems.draw(i.stack, i.angle, new Random(i.angle), x, z);
        Pose.end();
    }
}
