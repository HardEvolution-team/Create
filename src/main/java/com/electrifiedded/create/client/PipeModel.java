/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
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
import net.minecraftforge.client.model.BakedModelWrapper;

/** A pipe with what stands at its ends. */
final class PipeModel extends BakedModelWrapper<IBakedModel> {
    private static PartialModel[] parts(String n) {
        PartialModel[] l = new PartialModel[6];
        for (EnumFacing d : EnumFacing.VALUES) l[d.getIndex()] = PartialModel.of("create:block/fluid_pipe/" + n + "/" + d.getName());
        return l;
    }
    private static final PartialModel[] CONNECTION = parts("connection"), CONNECTOR = parts("rim_connector"), RIM = parts("rim"), DRAIN = parts("drain");
    private static final PartialModel CASING = PartialModel.of("create:block/fluid_pipe/casing");

    static void install() { for (String b : new String[]{"fluid_pipe", "glass_fluid_pipe", "encased_fluid_pipe", "smart_fluid_pipe", "fluid_valve", "mechanical_pump"}) ModelWraps.add("create:" + b, PipeModel::new); }

    private PipeModel(IBakedModel m) { super(m); }

    @Override
    public List<BakedQuad> getQuads(IBlockState s, EnumFacing side, long rand) {
        if (!(s instanceof PlacedState)) return super.getQuads(s, side, rand);
        PlacedState p = (PlacedState) s;
        List<BakedQuad> l = new ArrayList<>(super.getQuads(p.plain, side, rand));
        for (EnumFacing d : EnumFacing.VALUES) {
            int i = d.getIndex();
            switch (Pipes.end(p.world, p.pos, p.plain, d)) {
                case CONNECTION: add(l, CONNECTION[i], side, rand); break;
                case CONNECTOR: add(l, CONNECTOR[i], side, rand); break;
                case WHOLE_RIM: add(l, CONNECTOR[i], side, rand); // and
                case RIM: add(l, RIM[i], side, rand); break;
                case WHOLE_DRAIN: add(l, CONNECTOR[i], side, rand); // and
                case DRAIN: add(l, DRAIN[i], side, rand); break;
                default:
            }
        }
        if (s.getBlock() instanceof BlockPipe && BlockPipe.hasCasing(p.world, p.pos)) add(l, CASING, side, rand);
        com.electrifiedded.create.decor.Bracket.Held h = com.electrifiedded.create.decor.Bracket.at(p.world, p.pos);
        if (h != null && h.state() != null) l.addAll(net.minecraft.client.Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(h.state()).getQuads(h.state(), side, rand));
        return l;
    }

    private static void add(List<BakedQuad> l, PartialModel m, EnumFacing side, long rand) { if (m.model() != null) l.addAll(m.model().getQuads(null, side, rand)); }
}
