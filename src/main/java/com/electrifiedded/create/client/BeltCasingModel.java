/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.client.ModelSprites;
import com.electrifiedded.archaiclib.modern.kinetics.client.PartialModel;
import com.electrifiedded.create.AllContent;
import com.electrifiedded.create.belt.BlockBelt;
import com.electrifiedded.create.belt.BlockBelt.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.*;

/** The casing of a belt: the original has one model (brass) and paints the andesite one over it; a block above gets a cover. */
public final class BeltCasingModel extends BakedModelWrapper<IBakedModel> {
    private static final String BRASS = "create:block/belt/brass_belt_casing", ANDESITE = "create:block/belt/andesite_belt_casing";
    private static PartialModel cover(String n) { return PartialModel.of("create:block/belt_cover/" + n); }
    private static final PartialModel BRASS_X = cover("brass_belt_cover_x"), BRASS_Z = cover("brass_belt_cover_z"), ANDESITE_X = cover("andesite_belt_cover_x"), ANDESITE_Z = cover("andesite_belt_cover_z");

    private BeltCasingModel(IBakedModel m) { super(m); }

    static void install() {
        ModelSprites.stitch(ANDESITE);
        MinecraftForge.EVENT_BUS.register(BeltCasingModel.class);
    }

    /** not in preInit: the block has no name yet */
    @SubscribeEvent
    public static void mapper(net.minecraftforge.client.event.ModelRegistryEvent e) {
        com.electrifiedded.archaiclib.modern.client.StateMappers.set(AllContent.BELT, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState s) {
                if (s.getValue(BlockBelt.CASING) == Casing.ANDESITE) s = s.withProperty(BlockBelt.CASING, Casing.BRASS);
                return new ModelResourceLocation(Block.REGISTRY.getNameForObject(s.getBlock()), getPropertyString(s.getProperties()));
            }
        });
    }

    @SubscribeEvent
    public static void bake(ModelBakeEvent e) {
        for (ModelResourceLocation l : new ArrayList<>(e.getModelRegistry().getKeys())) {
            if (!l.getNamespace().equals("create") || !l.getPath().equals("belt") || !l.getVariant().contains("casing=true")) continue;
            IBakedModel m = e.getModelRegistry().getObject(l);
            if (m != null && !(m instanceof BeltCasingModel)) e.getModelRegistry().putObject(l, new BeltCasingModel(m));
        }
    }

    @Override
    public List<BakedQuad> getQuads(IBlockState s, EnumFacing side, long rand) {
        List<BakedQuad> q = super.getQuads(s, side, rand);
        if (s == null || !(s.getBlock() instanceof BlockBelt)) return q;
        boolean andesite = s.getValue(BlockBelt.CASING) == Casing.ANDESITE, covered = s.getValue(BlockBelt.COVERED);
        if (!andesite && !covered) return q;
        List<BakedQuad> l = new ArrayList<>(q.size() + 6);
        if (andesite) {
            TextureAtlasSprite from = ModelSprites.sprite(BRASS), to = ModelSprites.sprite(ANDESITE);
            for (BakedQuad b : q) l.add(b.getSprite() == from ? new BakedQuadRetextured(b, to) : b);
        } else l.addAll(q);
        if (covered) {
            boolean x = s.getValue(BlockBelt.FACING).getAxis() == EnumFacing.Axis.X;
            IBakedModel m = (andesite ? x ? ANDESITE_X : ANDESITE_Z : x ? BRASS_X : BRASS_Z).model();
            if (m != null) l.addAll(m.getQuads(null, side, rand));
        }
        return l;
    }
}
