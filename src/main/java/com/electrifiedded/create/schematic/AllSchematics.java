/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.schematic;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.create.*;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Registers what belongs to schematics. After all other blocks. */
public final class AllSchematics {
    private AllSchematics() {}
    public static void init(ModernContent c) {
        AllContent.EMPTY_SCHEMATIC = c.item("empty_schematic", new ModernItem().stacksTo(1));
        AllContent.SCHEMATIC_AND_QUILL = c.item("schematic_and_quill", new ModernItem().stacksTo(1));
        AllContent.SCHEMATIC = c.item("schematic", new Schematics.OfItem());
        AllContent.SCHEMATIC_TABLE = c.block("schematic_table", new BlockTable(ModernSpec.wood().noOcclusion()));
        AllContent.SCHEMATICANNON = c.block("schematicannon", new BlockCannon(ModernSpec.of(Material.ROCK, SoundType.STONE).strength(3.5f).noOcclusion()));
        GameRegistry.registerTileEntity(BlockTable.Tile.class, new ResourceLocation(Reference.MOD_ID, "schematic_table"));
        GameRegistry.registerTileEntity(BlockCannon.Tile.class, new ResourceLocation(Reference.MOD_ID, "schematicannon"));
        BlockCannon.LAUNCH = c.sound("schematicannon_launch_block");
        BlockCannon.FINISH = c.sound("schematicannon_finish");
    }
    /** once every block exists */
    public static void late() { Schematics.init(); }
}
