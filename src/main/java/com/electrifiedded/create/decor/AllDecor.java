/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.decor;

import com.electrifiedded.create.AllContent;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.world.LayeredDeposits;
import com.electrifiedded.archaiclib.modern.world.LayeredDeposits.Layer;
import com.electrifiedded.create.CreateConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStone;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.*;

import java.util.*;

/** Building blocks. */
public final class AllDecor {
    private AllDecor() {}

    /** calcite, dripstone, deepslate and tuff are not in 1.12, so their cut variants are left out */
    public static final String[] NATURAL = {"asurine", "crimsite", "limestone", "ochrum", "scoria", "scorchia", "veridium"}, STONES = {"granite", "diorite", "andesite", "asurine", "crimsite", "limestone", "ochrum", "scoria", "scorchia", "veridium"};
    public static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
    /** windows whose pictures go on over their neighbours, without the wooden ones */
    public static final String[] WINDOWS = {"ornate_iron_window", "industrial_iron_window", "weathered_iron_window"}, GLASS = {"framed_glass", "horizontal_framed_glass", "vertical_framed_glass", "tiled_glass"};
    public static final Map<String, Block> STONE = new HashMap<>();
    public static final Map<EnumDyeColor, Block> SEATS = new EnumMap<>(EnumDyeColor.class);
    public static final List<Block> DOORS = new ArrayList<>();
    public static Block RAILWAY_CASING;

    public static final net.minecraft.creativetab.CreativeTabs TAB = new net.minecraft.creativetab.CreativeTabs("create.palettes") {
        @Override public ItemStack createIcon() { return new ItemStack(SEATS.get(EnumDyeColor.RED)); }
    };

    private static ModernSpec iron() { return ModernSpec.of(Material.IRON, SoundType.METAL).strength(5, 6).tool("pickaxe", 0); }
    private static ModernSpec glass() { return ModernSpec.of(Material.GLASS, SoundType.GLASS).strength(.3f).cutout(); }

    /** glass and windows: no faces between two of the same */
    private static final class Window extends ModernBlock {
        private final boolean drops;
        Window(ModernSpec s, boolean drops) { super(s); this.drops = drops; looksAround(); }
        @SideOnly(Side.CLIENT) @Override public boolean shouldSideBeRendered(IBlockState s, IBlockAccess w, BlockPos p, EnumFacing f) { return w.getBlockState(p.offset(f)).getBlock() != this && super.shouldSideBeRendered(s, w, p, f); }
        @Override public int quantityDropped(Random r) { return drops ? 1 : 0; }
        @Override protected boolean canSilkHarvest() { return true; }
        @Override public net.minecraft.block.state.BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos p, EnumFacing f) { return net.minecraft.block.state.BlockFaceShape.SOLID; }
    }

    public static void init() {
        ModernContent c = new ModernContent("create", TAB);
        if (CreateConfig.palettes) {
            for (String s : NATURAL) STONE.put(s, c.block(s, new ModernBlock(stone(s))));
            for (String s : STONES) {
                family(c, "cut_" + s, "cut_" + s, stone(s), true);
                family(c, "polished_cut_" + s, "polished_cut_" + s, stone(s), true);
                family(c, "cut_" + s + "_bricks", "cut_" + s + "_brick", stone(s), true);
                family(c, "small_" + s + "_bricks", "small_" + s + "_brick", stone(s), true);
                c.block("layered_" + s, new ModernBlock(stone(s)).looksAround());
                c.block(s + "_pillar", new ModernPillar(stone(s)).looksAround());
            }
            CopperRoof.init(c);
        }

        c.block("tiled_glass", new Window(glass(), false));
        for (int i = 0; i < 3; i++) c.block(GLASS[i], new Window(glass(), false));
        for (String s : GLASS) c.block(s + "_pane", new ModernPane(glass(), false).looksAround());
        for (String s : WOODS) {
            ModernSpec m = s.equals("birch") ? glass().translucent() : glass();
            c.block(s + "_window", new Window(m, false));
            c.block(s + "_window_pane", new ModernPane(m.copy(), false).looksAround());
        }
        for (String s : WINDOWS) {
            ModernSpec m = s.startsWith("weathered") ? glass().translucent() : glass();
            c.block(s, new Window(m, false));
            c.block(s + "_pane", new ModernPane(m.copy(), false).looksAround());
        }
        c.block("industrial_iron_block", new ModernBlock(iron()));
        c.block("weathered_iron_block", new ModernBlock(iron()));
        for (String s : new String[]{"andesite", "brass", "copper"}) {
            c.block(s + "_ladder", new ModernLadder(iron().strength(1, 1)));
            c.block(s + "_bars", new ModernPane(iron().cutout(), true));
            c.block(s + "_scaffolding", new BlockScaffold(iron().strength(.6f, .6f).cutout()));
        }
        door(c, "andesite_door", ModernSpec.stone().strength(3, 6), true);
        door(c, "brass_door", iron().strength(3, 6), false);
        door(c, "copper_door", iron().strength(3, 6), true);
        door(c, "train_door", iron().strength(3, 6), false);
        door(c, "framed_glass_door", glass(), false);
        c.block("train_trapdoor", new TrapDoor(iron().strength(3, 6)));
        c.block("framed_glass_trapdoor", new TrapDoor(glass()));
        Copycats.init(c);
        AllContent.GIRDER = c.block("metal_girder", new BlockGirder(iron().noOcclusion()));
        AllContent.GIRDER_SHAFT = c.blockOnly("metal_girder_encased_shaft", new BlockGirder.Encased(iron().noOcclusion()));
        AllContent.PLACARD = c.block("placard", new BlockPlacard(iron().noOcclusion()));
        GameRegistry.registerTileEntity(BlockPlacard.Tile.class, new net.minecraft.util.ResourceLocation("create", "placard"));
        ModernSpec paper = ModernSpec.of(Material.WOOD, SoundType.CLOTH).strength(1, 1).tool("axe", 0);
        c.block("cardboard_block", new Bale(paper));
        c.block("bound_cardboard_block", new Bale(paper.copy()));
        c.block("experience_block", new ModernBlock(iron().sound(SoundType.GLASS).light(15)));
        AllContent.PECULIAR_BELL = c.block("peculiar_bell", new BlockBell(iron().noOcclusion().cutout(), false));
        AllContent.HAUNTED_BELL = c.block("haunted_bell", new BlockBell(iron().noOcclusion().cutout(), true));
        GameRegistry.registerTileEntity(BlockBell.Tile.class, new net.minecraft.util.ResourceLocation("create", "bell"));
        AllContent.PECULIAR_BELL_USE = c.sound("peculiar_bell_use");
        AllContent.HAUNTED_BELL_USE = c.sound("haunted_bell_use");
        AllContent.HAUNTED_BELL_CONVERT = c.sound("haunted_bell_convert");
        c.block("refined_radiance_casing", new ModernBlock(iron().light(12)));
        c.block("shadow_steel_casing", new ModernBlock(iron()));
        RAILWAY_CASING = c.block("railway_casing", new ModernBlock(iron().strength(3, 6)).looksAround());
        c.block("rose_quartz_block", new ModernPillar(ModernSpec.stone()));
        c.block("rose_quartz_tiles", new ModernBlock(ModernSpec.stone()));
        c.block("small_rose_quartz_tiles", new ModernBlock(ModernSpec.stone()));
        for (EnumDyeColor d : EnumDyeColor.values())
            SEATS.put(d, c.block((d == EnumDyeColor.SILVER ? "light_gray" : d.getName()) + "_seat", new Seat(ModernSpec.wood().noOcclusion(), d)));

        GameRegistry.registerTileEntity(ModernSlidingDoor.Tile.class, new net.minecraft.util.ResourceLocation("create", "sliding_door"));
        deposits();
    }

    /** lies along x or z */
    private static final class Bale extends ModernBlock {
        Bale(ModernSpec s) { super(s, ModernProps.HORIZONTAL_AXIS); }
        @Override public IBlockState getStateForPlacement(net.minecraft.world.World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, net.minecraft.entity.EntityLivingBase e) { return getDefaultState().withProperty(ModernProps.HORIZONTAL_AXIS, e.getHorizontalFacing().getAxis()); }
        @Override public int getFlammability(IBlockAccess w, BlockPos p, EnumFacing f) { return 100; }
        @Override public int getFireSpreadSpeed(IBlockAccess w, BlockPos p, EnumFacing f) { return 30; }
    }

    private static final class TrapDoor extends ModernTrapDoor {
        TrapDoor(ModernSpec s) { super(s); }
        // metal ones open by hand too
        @Override
        public boolean onBlockActivated(net.minecraft.world.World w, BlockPos pos, IBlockState s, net.minecraft.entity.player.EntityPlayer p, net.minecraft.util.EnumHand h, EnumFacing f, float x, float y, float z) {
            s = s.cycleProperty(OPEN);
            w.setBlockState(pos, s, 2);
            playSound(p, w, pos, s.getValue(OPEN));
            return true;
        }
    }

    private static final class Seat extends ModernSeat {
        private final EnumDyeColor color;
        Seat(ModernSpec s, EnumDyeColor c) { super(s); color = c; }
        @Override
        public boolean onBlockActivated(net.minecraft.world.World w, BlockPos pos, IBlockState s, net.minecraft.entity.player.EntityPlayer p, net.minecraft.util.EnumHand h, EnumFacing f, float x, float y, float z) {
            EnumDyeColor d = dye(p.getHeldItem(h));
            if (p.isSneaking() || d == null || d == color) return super.onBlockActivated(w, pos, s, p, h, f, x, y, z);
            if (!w.isRemote) w.setBlockState(pos, SEATS.get(d).getDefaultState());
            return true;
        }
    }

    @javax.annotation.Nullable
    private static EnumDyeColor dye(ItemStack s) {
        if (!s.isEmpty()) for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(s)) {
            String n = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            for (EnumDyeColor d : EnumDyeColor.values()) if (n.equalsIgnoreCase("dye" + (d == EnumDyeColor.SILVER ? "lightgray" : d.getTranslationKey()))) return d;
        }
        return null;
    }

    private static void door(ModernContent c, String id, ModernSpec s, boolean folds) { DOORS.add(c.block(id, new ModernSlidingDoor(s.noOcclusion(), folds))); }

    private static ModernSpec stone(String s) { return ModernSpec.stone().strength(STONE.containsKey(s) || Arrays.asList(NATURAL).contains(s) && !s.startsWith("scor") ? 1.25f : 1.5f, 6); }

    /** full block, slab, stairs and wall */
    private static void family(ModernContent c, String full, String part, ModernSpec s, boolean wall) {
        Block b = c.block(full, new ModernBlock(s));
        c.block(part + "_slab", new ModernSlab(s.copy()));
        c.block(part + "_stairs", new ModernStairs(b.getDefaultState(), s.copy()));
        if (wall) c.block(part + "_wall", new ModernWall(s.copy()));
    }

    // ---- worldgen: the original's deposits, with stone for the layers that 1.12 does not know ----

    private static IBlockState of(String s) { return STONE.get(s).getDefaultState(); }

    private static void deposits() {
        if (!CreateConfig.palettes) return;
        IBlockState andesite = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE), diorite = andesite.withProperty(BlockStone.VARIANT, BlockStone.EnumType.DIORITE);
        Layer none = new Layer(1, 1, 2);
        new LayeredDeposits(Blocks.STONE, 0, 18, 6, 70, () -> CreateConfig.stoneDeposits)
                .pattern(new Layer(2, 2, 5, of("crimsite")), new Layer(1, 2, 3, andesite), new Layer(1, 1, 2, of("limestone")), none)
                .pattern(new Layer(2, 2, 5, of("asurine")), new Layer(1, 2, 3, andesite), new Layer(1, 1, 2, diorite), none)
                .pattern(new Layer(2, 2, 5, of("ochrum")), new Layer(2, 2, 3, andesite), none)
                .pattern(new Layer(4, 2, 5, of("veridium")), new Layer(4, 2, 3, andesite), new Layer(3, 1, 2))
                .pattern(new Layer(2, 2, 5, of("scoria")), new Layer(3, 2, 3, andesite), new Layer(1, 1, 2, diorite))
                .pattern(new Layer(3, 1, 1), new Layer(1, 1, 1, diorite), new Layer(2, 2, 4, of("limestone")))
                .register();
        new LayeredDeposits(Blocks.NETHERRACK, -1, 18, 40, 90, () -> CreateConfig.stoneDeposits)
                .pattern(new Layer(2, 1, 2), new Layer(2, 2, 5, of("scoria")))
                .pattern(new Layer(8, 1, 3), new Layer(8, 2, 5, of("scorchia")), new Layer(4, 1, 3, Blocks.SOUL_SAND.getDefaultState()), new Layer(1, 1, 1, Blocks.MAGMA.getDefaultState()))
                .register();
    }
}
