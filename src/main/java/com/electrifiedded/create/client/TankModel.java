/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import java.util.*;
import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.fluid.*;
import com.electrifiedded.archaiclib.modern.fluid.pipe.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.archaiclib.modern.wrench.*;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.create.fluids.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import com.electrifiedded.archaiclib.modern.multi.MultiBlocks;

/** The blocks of a tank look like one. */
final class TankModel extends ConnectedModel {
    private static Sheet sheet(String n) { return new Sheet("create:block/" + n, "create:block/" + n + "_connected", Kind.RECTANGLE); }

    static void install() {
        Sheet inner = sheet("fluid_tank_inner"), casing = sheet("creative_casing");
        Rule plain = rule(sheet("fluid_tank"), sheet("fluid_tank_top"), inner), creative = rule(sheet("creative_fluid_tank"), casing);
        ModelWraps.add("create:fluid_tank", m -> new TankModel(m, plain));
        ModelWraps.add("create:creative_fluid_tank", m -> new TankModel(m, creative));
    }

    private static Rule rule(Sheet... l) {
        return new Rule() {
            @Override
            public Sheet sheet(IBlockState s, EnumFacing face, TextureAtlasSprite sprite) {
                for (Sheet t : l) if (t.from().equals(sprite.getIconName())) return t.from().endsWith("_inner") && face.getAxis() != Axis.Y ? null : t;
                return null;
            }
            @Override public boolean joins(IBlockAccess w, BlockPos pos, BlockPos other, EnumFacing face) { return MultiBlocks.joined(w, pos, other); }
        };
    }

    private TankModel(IBakedModel m, Rule r) { super(m, r); }

    @Override
    public List<BakedQuad> getQuads(IBlockState s, EnumFacing side, long rand) {
        if (!(s instanceof PlacedState)) return super.getQuads(s, side, rand);
        // seen through the windows: never hidden by the block next to it
        if (side != null) return Collections.emptyList();
        PlacedState p = (PlacedState) s;
        List<BakedQuad> l = new ArrayList<>(originalModel.getQuads(p.plain, null, rand));
        for (EnumFacing d : EnumFacing.VALUES)
            if (d.getAxis() == Axis.Y || !MultiBlocks.joined(p.world, p.pos, p.pos.offset(d))) l.addAll(originalModel.getQuads(p.plain, d, rand));
        return connect(p, l);
    }
}
