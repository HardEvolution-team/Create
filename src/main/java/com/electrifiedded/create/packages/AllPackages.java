/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.packages;

import net.minecraft.block.SoundType;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.create.*;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;

import com.electrifiedded.archaiclib.modern.item.ModernItem;
import com.electrifiedded.archaiclib.modern.logistics.*;
import com.electrifiedded.archaiclib.modern.gui.*;
import com.electrifiedded.archaiclib.modern.net.TileMessages;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;

import com.electrifiedded.archaiclib.modern.kinetics.StressValues;

/** Everything of the package logistics. */
public final class AllPackages {
    private AllPackages() {}
    private static ModernSpec metal() { return ModernSpec.of(net.minecraft.block.material.Material.IRON, SoundType.METAL).strength(3, 6).tool("pickaxe", 0); }
    private static void tile(Class<? extends TileEntity> k, String id) { net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(k, new net.minecraft.util.ResourceLocation(Reference.MOD_ID, id)); }
    public static void init(com.electrifiedded.archaiclib.modern.block.ModernContent c, Object mod) {
        for (int[] s : new int[][]{{12, 12, 23}, {10, 12, 22}, {10, 8, 18}, {12, 10, 21}}) c.item("cardboard_package_" + s[0] + "x" + s[1], new Box(s[0], s[1], s[2], false));
        for (String n : new String[]{"creeper", "darcy", "evan", "jinx", "kryppers", "simi", "starlotte", "thunder", "up", "vector"}) c.item("rare_" + n + "_package", new Box(12, 10, 21, true));
        net.minecraftforge.fml.common.registry.EntityRegistry.registerModEntity(new net.minecraft.util.ResourceLocation(Reference.MOD_ID, "package"), EntityBox.class, "create.package", 5, mod, 64, 10, true);
        AllContent.PACKAGER = c.block("packager", new BlockPackager(metal().noOcclusion(), false));
        AllContent.REPACKAGER = c.block("repackager", new BlockPackager(metal().noOcclusion(), true));
        AllContent.PACKAGE_FROGPORT = c.block("package_frogport", new PackagePort.OfBlock(metal().noOcclusion(), true));
        for (EnumDyeColor d : EnumDyeColor.values()) AllContent.POSTBOXES.put(d, c.block((d == EnumDyeColor.SILVER ? "light_gray" : d.getName()) + "_postbox", new PackagePort.OfBlock(ModernSpec.wood().noOcclusion(), false)));
        AllContent.CHAIN_CONVEYOR = c.block("chain_conveyor", new ChainConveyor(metal().noOcclusion()));
        AllContent.STOCK_LINK = c.block("stock_link", new StockLink(metal().noOcclusion()), StockLink.OfItem::new);
        AllContent.STOCK_TICKER = c.block("stock_ticker", new Shop.Ticker(ModernSpec.wood().sound(SoundType.GLASS).noOcclusion().cutout()), StockLink.OfItem::new);
        AllContent.REDSTONE_REQUESTER = c.block("redstone_requester", new Shop.Requester(metal().noOcclusion()), Shop.RequesterItem::new);
        AllContent.FACTORY_GAUGE = c.block("factory_gauge", new FactoryGauge(metal().noOcclusion().cutout()), FactoryGauge.OfItem::new);
        for (EnumDyeColor d : EnumDyeColor.values()) cloth(c, d == EnumDyeColor.SILVER ? "light_gray" : d.getName(), ModernSpec.of(net.minecraft.block.material.Material.CARPET, SoundType.CLOTH).strength(.2f));
        for (String n : new String[]{"andesite", "brass", "copper"}) cloth(c, n, metal());
        AllContent.PACKAGE_FILTER = c.item("package_filter", new Shop.BoxFilter());
        AllContent.SHOPPING_LIST = c.item("shopping_list", new Shop.ListItem());
        StressValues.impact(AllContent.CHAIN_CONVEYOR, 1);
        tile(BlockPackager.Tile.class, "packager");
        tile(PackagePort.Frog.class, "package_frogport");
        tile(PackagePort.Mail.class, "package_postbox");
        tile(ChainConveyor.Tile.class, "chain_conveyor");
        tile(StockLink.Tile.class, "packager_link");
        tile(Shop.TickerTile.class, "stock_ticker");
        tile(Shop.RequesterTile.class, "redstone_requester");
        tile(Shop.ClothTile.class, "table_cloth");
        tile(FactoryGauge.Tile.class, "factory_panel");
        Box.POP = c.sound("package_pop");
        BlockPackager.RUN = c.sound("packager");
        StockLink.BLINK = c.sound("stock_link");
        Shop.TRADE = c.sound("stock_ticker_trade");
        Shop.REQUEST = c.sound("stock_ticker_request");
        Shop.CONFIRM_2 = c.sound("confirm_2");
        PackagePort.OPEN = c.sound("frogport_open");
        PackagePort.CLOSE = c.sound("frogport_close");
        PackagePort.CATCH = c.sound("frogport_catch");
        PackagePort.DEPOSIT = c.sound("frogport_deposit");
        PackagePort.install();
        ChainConveyor.install();
        Shop.install();
        FactoryGauge.install();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Logistics.class);
        com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.add(b -> b instanceof Shop.Cloth, s -> s.getBlock() instanceof Shop.Cloth, (w, p, on, held, side, hit) -> {
            for (EnumFacing f : com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.nearest(hit, EnumFacing.Axis.Y))
                if (com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.free(w, p.offset(f))) return new com.electrifiedded.archaiclib.modern.placement.PlacementHelpers.Spot(p.offset(f), on.getBlock().getDefaultState());
            return null;
        });
    }
    private static void cloth(com.electrifiedded.archaiclib.modern.block.ModernContent c, String n, ModernSpec s) { AllContent.TABLE_CLOTHS.add(c.block(n + "_table_cloth", new Shop.Cloth(s.noOcclusion()), Shop.ClothItem::new)); }
}
