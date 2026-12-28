/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.trains;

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
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.archaiclib.modern.contraption.*;
import com.electrifiedded.archaiclib.modern.wrench.IWrenchable;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.items.*;

import javax.annotation.*;
import java.util.*;
import com.electrifiedded.archaiclib.modern.display.*;

/** What display links read at stations and observers. */
public final class TrainDisplays {
    private TrainDisplays() {}
    private static String time(int t) { return t > 1200 ? "" + t / 1200 : ""; }
    /** a table of trains */
    public abstract static class Arrivals extends DisplaySource {}
    static void install() {
        DisplaySource.add("station_summary", new Arrivals() {
            @Override
            public List<List<ITextComponent>> cells(Readout r) {
                NBTTagCompound c = r.settings();
                if (!c.hasKey("Filter")) { TileEntity t = r.source(); c.setString("Filter", t instanceof Station.Tile ? ((Station.Tile) t).name : ""); }
                String f = c.getString("Filter");
                boolean wide = f.contains("*");
                int rows = r.rows();
                List<List<ITextComponent>> l = new ArrayList<>();
                Railways w = Railways.of(r.readoutWorld());
                if (w != null) for (Runtime.Arrival a : Runtime.arrivals(w, f, rows)) {
                    List<ITextComponent> k = new ArrayList<>();
                    if (a.ticks == Runtime.UNKNOWN || a.ticks >= 12000 - 300) { k.add(str(" ")); k.add(str(" ~ ")); }
                    else if (a.ticks < 200) { k.add(str(" ")); k.add(tr("display_source.station_summary.now")); }
                    else {
                        int min = a.ticks / 1200, sec = MathHelper.ceil(a.ticks / 20 % 60 / 15f) * 15;
                        if (sec == 60) { min++; sec = 0; }
                        k.add(str(min > 0 ? "" + min : " "));
                        k.add(min > 0 ? tr("display_source.station_summary.minutes") : tr("display_source.station_summary.seconds", sec));
                    }
                    k.add(a.train.title());
                    k.add(str(a.title));
                    if (wide) { String p = a.station; for (String s : f.split("\\*")) if (!s.isEmpty()) p = p.replace(s, ""); k.add(str(p.replace("*", "?").trim())); }
                    l.add(k);
                }
                while (l.size() < rows) { List<ITextComponent> k = new ArrayList<>(Arrays.asList(str(" "), str(" . "), str(" "), str(" "))); if (wide) k.add(str(" ")); l.add(k); }
                return l;
            }
            @Override
            public void lay(Readout r, FlapRow row, IntChars chars, int i) {
                NBTTagCompound c = r.settings();
                int name = c.hasKey("NameColumn") ? c.getInteger("NameColumn") : 50, plat = c.hasKey("PlatformColumn") ? c.getInteger("PlatformColumn") : 3;
                boolean wide = c.getString("Filter").contains("*");
                int all = chars.fit(wide ? 3 : 2) - 4;
                if (wide) all -= plat;
                String key = "StationSummary" + name + wide + plat + "/" + all;
                if (row.is(key)) return;
                int a = Math.max(0, Math.round(name / 100f * all)), b = Math.max(0, all - a);
                List<FlapRow.Part> l = new ArrayList<>(Arrays.asList(new FlapRow.Part(FlapRow.MONO, "numeric", false, false), new FlapRow.Part(20, "arrival_time", true, true), new FlapRow.Part(a * FlapRow.MONO, "alphabet", false, a > 0), new FlapRow.Part(b * FlapRow.MONO, "alphabet", false, wide && b > 0 && plat > 0)));
                if (wide) l.add(new FlapRow.Part(plat * FlapRow.MONO, "numeric", false, false));
                row.set(key, l.toArray(new FlapRow.Part[0]));
            }
            @Override
            public void options(Readout r, List<Option> l) {
                l.add(Option.text(0, 0, 137, "Filter", "display_source.station_summary.filter"));
                l.add(Option.number(1, 0, 32, "NameColumn", "display_source.station_summary.train_name_column", 100));
                l.add(Option.number(1, 40, 32, "PlatformColumn", "display_source.station_summary.platform_column", 16));
            }
        }, (w, p, s, t) -> t instanceof Station.Tile);
        DisplaySource.add("train_status", new DisplaySource.Line() {
            @Override protected boolean labels(Readout r) { return false; }
            @Nullable @Override protected ITextComponent line(Readout r) { TileEntity t = r.source(); Station.Point s = t instanceof Station.Tile ? ((Station.Tile) t).point() : null; return s == null || s.present() == null ? null : s.present().runtime.waiting(); }
        }, (w, p, s, t) -> t instanceof Station.Tile);
        DisplaySource.add("observed_train_name", new DisplaySource.Line() {
            @Nullable @Override protected ITextComponent line(Readout r) { TileEntity t = r.source(); return !(t instanceof TrackObserver.Tile) || ((TrackObserver.Tile) t).passing.isEmpty() ? null : str(((TrackObserver.Tile) t).passing); }
            @Override public int refreshTicks() { return 400; }
        }, (w, p, s, t) -> t instanceof TrackObserver.Tile);
    }
}
