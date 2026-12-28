/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.BatchedTiles;
import com.electrifiedded.archaiclib.modern.client.Pose;
import com.electrifiedded.archaiclib.modern.client.FlapCurtain;
import com.electrifiedded.archaiclib.modern.kinetics.client.PartialModel;
import com.electrifiedded.archaiclib.modern.logistics.Flap;
import com.electrifiedded.archaiclib.modern.value.client.ValueBoxClient;
import com.electrifiedded.create.logistics.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/** The moving parts of chutes, funnels and tunnels. */
final class LogisticsRenderers {
    private LogisticsRenderers() {}

    private static final PartialModel FUNNEL = PartialModel.of("create:block/funnel/flap"), BELT_FUNNEL = PartialModel.of("create:block/belt_funnel/flap"), TUNNEL = PartialModel.of("create:block/belt_tunnel/flap");

    static void install() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileChute.class, new Chute());
        ClientRegistry.bindTileEntitySpecialRenderer(TileFunnel.class, new Funnel());
        ClientRegistry.bindTileEntitySpecialRenderer(TileTunnel.class, new Tunnel());
    }

    /** an item behind the window */
    private static final class Chute extends TileEntitySpecialRenderer<TileChute> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        @Override
        public void render(TileChute t, double x, double y, double z, float partial, int destroyStage, float alpha) {
            IBlockState s = t.getWorld().getBlockState(t.getPos());
            ValueBoxClient.drawItems(t, x, y, z);
            if (t.item().isEmpty() || !(s.getBlock() instanceof BlockChute) || s.getValue(BlockChute.SHAPE) != BlockChute.Shape.WINDOW) return;
            float at = t.height(partial);
            Pose.begin(x + .5, y + at, z + .5);
            Pose.shade();
            Pose.scale(.5f, .5f, .5f);
            Pose.rotate(at * 180, 1, 0, 0);
            Pose.rotate(at * 180, 0, 1, 0);
            Pose.item(t.item(), net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIXED);
            Pose.end();
        }
    }

    private static final class Funnel extends TileEntitySpecialRenderer<TileFunnel> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        @Override
        public void render(TileFunnel t, double x, double y, double z, float partial, int destroyStage, float alpha) {
            IBlockState s = t.getWorld().getBlockState(t.getPos());
            ValueBoxClient.drawItems(t, x, y, z);
            EnumFacing f = BlockFunnelBase.facingOf(s);
            if (f == null || f.getAxis().isVertical()) return;
            boolean belt = s.getBlock() instanceof BlockBeltFunnel;
            double out = -1 / 16d;
            if (belt) switch (s.getValue(BlockBeltFunnel.SHAPE)) {
                case EXTENDED: out = .5; break;
                case RETRACTED: out = 0; break;
                default: out = -2 / 16d;
            }
            FlapCurtain.begin(x, y, z);
            FlapCurtain.draw(belt ? BELT_FUNNEL : FUNNEL, s, f, 10 / 16d, 9.5 / 16, out, t.flap.at(partial));
            FlapCurtain.end();
        }
    }

    private static final class Tunnel extends TileEntitySpecialRenderer<TileTunnel> implements BatchedTiles {
        @Override public boolean drawsInBatch() { return true; }
        @Override
        public void render(TileTunnel t, double x, double y, double z, float partial, int destroyStage, float alpha) {
            IBlockState s = t.getWorld().getBlockState(t.getPos());
            ValueBoxClient.drawItems(t, x, y, z);
            FlapCurtain.begin(x, y, z);
            for (EnumFacing f : EnumFacing.HORIZONTALS) {
                Flap c = t.flap(f);
                if (c != null) FlapCurtain.draw(TUNNEL, s, f, 10 / 16d, 1 / 16d, 0, c.at(partial));
            }
            FlapCurtain.end();
        }
    }
}
