/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.item.ItemStack;
import net.minecraft.world.*;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Panels and steps that look like the block used on them. */
final class Copycats {
    private Copycats() {}
    private static Block bars;
    private static final AxisAlignedBB PANEL = ModernBlock.box(0, 0, 0, 16, 3, 16);

    static void init(ModernContent c) {
        Block base = c.blockOnly("copycat_base", new ModernBlock(iron()));
        bars = c.blockOnly("copycat_bars", new ModernBlock(iron().noOcclusion().cutout(), ModernProps.FACING6));
        AllContent.WOODEN_BRACKET = c.block("wooden_bracket", new Bracket(ModernSpec.wood()), Bracket.Placer::new);
        AllContent.METAL_BRACKET = c.block("metal_bracket", new Bracket(ModernSpec.of(Material.IRON, SoundType.METAL)), Bracket.Placer::new);
        AllContent.COPYCAT_PANEL = c.block("copycat_panel", new Panel(base));
        AllContent.COPYCAT_STEP = c.block("copycat_step", new Step(base));
        GameRegistry.registerTileEntity(BlockDressed.Tile.class, new ResourceLocation(Reference.MOD_ID, "copycat"));
    }
    private static ModernSpec iron() { return ModernSpec.of(Material.IRON, SoundType.METAL).strength(1.5f, 6).tool("pickaxe", 0); }

    private static final class Panel extends BlockDressed {
        Panel(Block base) { super(iron(), base::getDefaultState, ModernProps.FACING6); shape(s -> ModernShapes.towards(PANEL, s.getValue(ModernProps.FACING6))); }
        @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.FACING6, lookOrder(e)[0].getOpposite()); }
        /** bars and trapdoors suit a panel too */
        @Override
        protected IBlockState accepts(World w, BlockPos p, ItemStack st, EnumFacing side, @javax.annotation.Nullable EntityLivingBase e) {
            Block b = Block.getBlockFromItem(st.getItem());
            return b instanceof net.minecraft.block.BlockTrapDoor || b instanceof net.minecraft.block.BlockPane && b.getDefaultState().getMaterial() == Material.IRON ? b.getDefaultState() : super.accepts(w, p, st, side, e);
        }
        @Override
        public IBlockState whole(IBlockState s, IBlockState d) {
            EnumFacing f = s.getValue(ModernProps.FACING6);
            if (d.getBlock() instanceof net.minecraft.block.BlockPane) return bars.getDefaultState().withProperty(ModernProps.FACING6, f);
            if (!(d.getBlock() instanceof net.minecraft.block.BlockTrapDoor)) return null;
            IBlockState t = d.getBlock().getDefaultState();
            if (f.getAxis().isHorizontal()) return t.withProperty(net.minecraft.block.BlockTrapDoor.OPEN, true).withProperty(net.minecraft.block.BlockTrapDoor.FACING, f);
            return t.withProperty(net.minecraft.block.BlockTrapDoor.OPEN, false).withProperty(net.minecraft.block.BlockTrapDoor.HALF, f == EnumFacing.UP ? net.minecraft.block.BlockTrapDoor.DoorHalf.BOTTOM : net.minecraft.block.BlockTrapDoor.DoorHalf.TOP);
        }
        @Override public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return f == s.getValue(ModernProps.FACING6).getOpposite() ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED; }
    }

    private static final class Step extends BlockDressed {
        private static final net.minecraft.block.properties.PropertyBool TOP = net.minecraft.block.properties.PropertyBool.create("top");
        Step(Block base) {
            super(iron(), base::getDefaultState, ModernProps.FACING4, TOP);
            shape(s -> {
                EnumFacing f = s.getValue(ModernProps.FACING4);
                double y = s.getValue(TOP) ? .5 : 0, x = f == EnumFacing.EAST ? .5 : 0, z = f == EnumFacing.SOUTH ? .5 : 0;
                boolean across = f.getAxis() == EnumFacing.Axis.X;
                return new AxisAlignedBB(x, y, z, x + (across ? .5 : 1), y + .5, z + (across ? 1 : .5));
            });
        }
        @Override public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.FACING4, e.getHorizontalFacing()).withProperty(TOP, side == EnumFacing.DOWN || side != EnumFacing.UP && hy > .5f); }
    }
}
