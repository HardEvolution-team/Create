package createprobe;

import com.electrifiedded.archaiclib.modern.build.*;
import com.electrifiedded.archaiclib.modern.logistics.Stock;
import com.electrifiedded.archaiclib.modern.rail.*;
import com.electrifiedded.create.*;
import com.electrifiedded.create.packages.*;
import com.electrifiedded.create.schematic.*;
import com.electrifiedded.create.trains.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.advancements.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.network.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.*;

import java.io.*;
import java.lang.reflect.*;
import java.util.*;

/** Test helper of the Create port, dev only: a player that is not there does what a player would. See trains_test.py */
@Mod(modid = "createprobe", name = "Create probe", version = "1", dependencies = "required-after:create", acceptableRemoteVersions = "*")
public class Probe {
    static EntityPlayerMP me;
    static WorldServer w;
    static String told = "";
    static ItemStack kept = ItemStack.EMPTY;

    @Mod.EventHandler public void pre(net.minecraftforge.fml.common.event.FMLPreInitializationEvent e) throws Exception { if (e.getSide().isClient()) net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Class.forName("createprobe.ProbeClient").getDeclaredConstructor().newInstance()); }
    @Mod.EventHandler public void start(FMLServerStartingEvent e) { e.registerServerCommand(new Cmd()); }

    static EntityPlayerMP me(MinecraftServer s) {
        if (me != null) return me;
        w = s.getWorld(0);
        me = new EntityPlayerMP(s, w, new GameProfile(UUID.nameUUIDFromBytes("probe".getBytes()), "probe"), new PlayerInteractionManager(w));
        NetworkManager n = new NetworkManager(EnumPacketDirection.SERVERBOUND) { @Override public void sendPacket(Packet<?> p) {} @Override public boolean isChannelOpen() { return true; } };
        new io.netty.channel.embedded.EmbeddedChannel(n);
        me.connection = new NetHandlerPlayServer(s, n, me) { @Override public void sendPacket(Packet<?> p) {
            if (p instanceof net.minecraft.network.play.server.SPacketChat) try { for (Field f : p.getClass().getDeclaredFields()) if (f.getType() == ITextComponent.class) { f.setAccessible(true); ITextComponent t = (ITextComponent) f.get(p); told += " [" + (t instanceof TextComponentTranslation ? ((TextComponentTranslation) t).getKey() + Arrays.toString(((TextComponentTranslation) t).getFormatArgs()) : t.getUnformattedText()) + "]"; } } catch (Exception e) { told += e; }
        } };
        s.getPlayerList().playerLoggedIn(me);
        me.setGameType(GameType.CREATIVE);
        return me;
    }
    static Object call(Object o, String n, Object... a) throws Exception {
        for (Class<?> c = o instanceof Class ? (Class<?>) o : o.getClass(); c != null; c = c.getSuperclass())
            for (Method m : c.getDeclaredMethods()) if (m.getName().equals(n) && m.getParameterCount() == a.length) { m.setAccessible(true); return m.invoke(o instanceof Class ? null : o, a); }
        throw new NoSuchMethodException(n);
    }
    static Object field(Object o, String n) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { /* above */ }
        throw new NoSuchFieldException(n);
    }
    static Object field2(String c, String n) throws Exception { Field f = Class.forName(c).getDeclaredField(n); f.setAccessible(true); return f.get(null); }
    static Item item(String n) { Item i = Item.getByNameOrId(n.contains(":") ? n : "create:" + n); if (i == null) throw new IllegalArgumentException(n); return i; }
    static Block block(String n) { Block b = Block.getBlockFromName(n.contains(":") ? n : "create:" + n); if (b == null) throw new IllegalArgumentException(n); return b; }
    /** right click */
    static EnumActionResult use(ItemStack s, BlockPos p, EnumFacing f) {
        me.setHeldItem(EnumHand.MAIN_HAND, s);
        me.setPosition(p.getX() + 2.5, p.getY() + 1.5, p.getZ() + 2.5);
        return me.interactionManager.processRightClickBlock(me, w, s, EnumHand.MAIN_HAND, p, f, .5f, f == EnumFacing.UP ? 1 : .5f, .5f);
    }
    static void look(float yaw) { me.rotationYaw = me.rotationYawHead = yaw; me.rotationPitch = 10; }
    static String trace(Throwable t) { while (t instanceof InvocationTargetException && t.getCause() != null) t = t.getCause(); StringBuilder b = new StringBuilder(t.toString()); int n = 0; for (StackTraceElement e : t.getStackTrace()) if (e.getClassName().contains("electrifiedded") && n++ < 4) b.append(" < ").append(e.getFileName()).append(':').append(e.getLineNumber()); return b.toString(); }
    static Station.Tile station(BlockPos p) { return (Station.Tile) w.getTileEntity(p); }
    static NBTTagCompound tag(Object... kv) {
        NBTTagCompound t = new NBTTagCompound();
        for (int i = 0; i < kv.length; i += 2) { Object v = kv[i + 1]; String k = (String) kv[i]; if (v instanceof Boolean) t.setBoolean(k, (Boolean) v); else if (v instanceof Integer) t.setInteger(k, (Integer) v); else t.setString(k, (String) v); }
        return t;
    }

    static class Cmd extends CommandBase {
        @Override public String getName() { return "probe"; }
        @Override public String getUsage(ICommandSender s) { return "/probe what x y z [args]"; }
        @Override public void execute(MinecraftServer s, ICommandSender c, String[] a) throws CommandException {
            String r;
            try { me(s); r = run(a[0], a.length > 3 ? new BlockPos(parseInt(a[1]), parseInt(a[2]), parseInt(a[3])) : BlockPos.ORIGIN, a.length > 4 ? Arrays.copyOfRange(a, 4, a.length) : new String[0]); }
            catch (Throwable t) { t.printStackTrace(); r = "ERROR " + trace(t); }
            if (!told.isEmpty() && !a[0].equals("sweep")) r += " told" + told;
            told = "";
            c.sendMessage(new TextComponentString(String.valueOf(r)));
        }
    }

    static String run(String what, BlockPos p, String[] a) throws Exception {
        switch (what) {
            case "use": look(a.length > 3 ? Float.parseFloat(a[3]) : 0); { ItemStack s = a[0].equals("-") ? ItemStack.EMPTY : new ItemStack(item(a[0]), 64, a.length > 2 ? Integer.parseInt(a[2]) : 0); return "" + use(s, p, EnumFacing.byName(a.length > 1 ? a[1] : "up")); }
            case "tuned": { ItemStack s = new ItemStack(item(a[0]), 4); StockLink.OfItem.tune(s, me, ((StockLink.Tile) w.getTileEntity(new BlockPos(Integer.parseInt(a[2]), Integer.parseInt(a[3]), Integer.parseInt(a[4])))).net); return "" + use(s, p, EnumFacing.byName(a[1])); }
            case "drawn": {
                Object d = field2("net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher", "instance"), mc = call(Class.forName("net.minecraft.client.Minecraft"), "getMinecraft");
                World cw = (World) field(mc, "world"); TileEntity t = cw.getTileEntity(p);
                Object r = t == null ? null : ((java.util.Map<?, ?>) field(d, "renderers")).get(t.getClass());
                StringBuilder o = new StringBuilder(cw.getBlockState(p) + " " + t + " " + r);
                if (r != null) for (Field f : r.getClass().getDeclaredFields()) { f.setAccessible(true); Object v = f.get(r); o.append(' ').append(f.getName()).append('=').append(v == null ? null : v.getClass().getSimpleName().equals("PartialModel") ? "baked:" + field(v, "baked") : v); }
                if (t instanceof BlockCannon.Tile) o.append(" yaw ").append(((BlockCannon.Tile) t).yaw).append(" target ").append(((BlockCannon.Tile) t).target);
                return o.toString();
            }
            case "gauge": {
                FactoryGauge.Tile t = (FactoryGauge.Tile) w.getTileEntity(p); int n = 0;
                for (FactoryGauge.Panel q : t.panels) if (q.active) { n++; me.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item(a[0]))); q.valueTapped(me, EnumHand.MAIN_HAND); me.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
                    for (EntityPlayer d : w.playerEntities) if (d != me && a.length > 1) q.valueTapped(d, EnumHand.MAIN_HAND); }
                return "panels " + n;
            }
            case "again": look(a.length > 1 ? Float.parseFloat(a[1]) : me.rotationYaw); return "" + use(me.getHeldItemMainhand(), p, EnumFacing.byName(a[0]));
            case "msg": { Station.Tile t = station(p); t.tileMessage(me, JsonToNBT.getTagFromJson(String.join(" ", a))); return "problem " + field(t, "problem"); }
            case "station": { Station.Tile t = station(p); Station.Point q = (Station.Point) call(t, "point"); return "point " + (q == null ? null : q.name) + " along " + call(t, "along") + " length " + field(t, "length") + " bogeys " + field(t, "at") + " problem " + field(t, "problem"); }
            case "schedule": {
                NBTTagList l = new NBTTagList();
                for (String n : a) { NBTTagCompound e = new NBTTagCompound(); Schedule.Step d = Schedule.Step.of("destination"); d.data.setString("Text", n); e.setTag("Instruction", (NBTBase) call(d, "write")); Schedule.Step x = Schedule.Step.of("delay"); x.data.setInteger("Value", 1); NBTTagList q = new NBTTagList(); q.appendTag((NBTBase) call(x, "write")); NBTTagCompound k = new NBTTagCompound(); k.setTag("L", q); NBTTagList c = new NBTTagList(); c.appendTag(k); e.setTag("Conditions", c); l.appendTag(e); }
                NBTTagCompound t = new NBTTagCompound(); t.setTag("Entries", l); t.setBoolean("Cyclic", true);
                Schedule s = Schedule.read(t);
                Train tr = train();
                if (tr == null) return "no train";
                call(tr.runtime, "set", s, true);
                return "entries " + s.entries.size();
            }
            case "train": {
                Train t = train();
                if (t == null) return "none";
                Vec3d v = null;
                for (Object e : (List<?>) call(t.carriages.get(0), "entities")) v = ((Entity) e).getPositionVector();
                return "speed " + t.speed + " derailed " + t.derailed + " station " + (t.station() == null ? null : t.station().name) + " at " + v + " state " + field(t.runtime, "state") + " cars " + t.carriages.size() + " entry " + field(t.runtime, "entry");
            }
            case "graph": { Railways r = Railways.of(w); StringBuilder b = new StringBuilder("graphs " + r.graphs.size()); for (RailGraph g : r.graphs.values()) b.append(" points ").append(g.points.size()); return b.toString(); }
            case "curves": { int n = 0; for (BlockPos q : BlockPos.getAllInBox(p.add(-8, -1, -8), p.add(8, 1, 8))) { TileEntity t = w.getTileEntity(q); if (t instanceof BlockTrack.Tile) for (Curve k : ((BlockTrack.Tile) t).curves.values()) if (k.primary) n++; } return "curves " + n; }
            case "order": { StockLink.Tile t = (StockLink.Tile) w.getTileEntity(p); return "sent " + Logistics.send(t.net, 0, new Box.Order(new ArrayList<>(Collections.singletonList(new Stock.Entry(new ItemStack(item(a[0])), Integer.parseInt(a[1]))))), null, a[2]); }
            case "stock": { StockLink.Tile t = (StockLink.Tile) w.getTileEntity(p); for (Method m : Logistics.class.getDeclaredMethods()) if (m.getReturnType() == Stock.class && m.getParameterCount() >= 1 && m.getParameterTypes()[0] == UUID.class) { m.setAccessible(true); Object[] q = new Object[m.getParameterCount()]; q[0] = t.net; for (int i = 1; i < q.length; i++) q[i] = m.getParameterTypes()[i] == boolean.class ? (Object) false : null; return m.getName() + " " + ((Stock) m.invoke(null, q)).count(new ItemStack(item(a[0]))); } return "?"; }
            case "slot": { IItemHandler h = w.getTileEntity(p).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, a.length > 1 ? EnumFacing.byName(a[1]) : null); ItemStack s = h.getStackInSlot(Integer.parseInt(a[0])); return s + " " + s.getTagCompound(); }
            case "move": { IItemHandler f = w.getTileEntity(p).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null), t = w.getTileEntity(p.add(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]))).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null); ItemStack s = f.extractItem(0, 64, false); return "moved " + s + " rest " + ItemHandlerHelper.insertItem(t, s, false); }
            case "link": { ChainConveyor.Tile x = (ChainConveyor.Tile) w.getTileEntity(p), y = (ChainConveyor.Tile) w.getTileEntity(p.add(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]))); call(x, "connect", y.getPos()); call(y, "connect", x.getPos()); return "ways " + x.ways.size() + " " + y.ways.size(); }
            case "port": { PackagePort.Tile t = (PackagePort.Tile) w.getTileEntity(p); NBTTagCompound g = new NBTTagCompound(); g.setLong("RelativePos", new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2])).toLong()); g.setFloat("ChainPos", Float.parseFloat(a[3])); NBTTagCompound q = new NBTTagCompound(); q.setTag("Target", g); t.tileMessage(me, q); t.tileMessage(me, tag("Address", a[4], "Accepts", true)); return "target " + field(t, "target"); }
            case "capture": { BlockPos q = p.add(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2])); String n = Schematics.save(new File(Schematics.folder(), "uploaded/probe"), "probe", true, w, p, q); Schematic s = (Schematic) call(Schematics.class, "read", new File(Schematics.folder(), "uploaded/probe/" + n)); return n + " blocks " + s.blocks.size() + " size " + s.size; }
            case "cannon": {
                BlockCannon.Tile t = (BlockCannon.Tile) w.getTileEntity(p);
                ItemStack s = (ItemStack) call(Schematics.class, "create", a.length > 5 ? a[5] : "probe.nbt", "probe");
                NBTTagCompound n = s.getTagCompound();
                n.setBoolean("Deployed", true); n.setLong("Anchor", new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2])).toLong()); n.setInteger("Rotation", Integer.parseInt(a[3])); n.setInteger("Mirror", a.length > 4 ? Integer.parseInt(a[4]) : 0);
                t.items.setStackInSlot(0, s); t.items.setStackInSlot(4, new ItemStack(Items.GUNPOWDER, 64)); t.items.setStackInSlot(2, new ItemStack(Items.BOOK));
                return "slots " + t.items.getStackInSlot(0);
            }
            case "tile": return "" + w.getTileEntity(p).writeToNBT(new NBTTagCompound());
            case "map": { // a map of the place, used on a station
                ItemStack m = net.minecraft.item.ItemMap.setupNewMap(w, p.getX(), p.getZ(), (byte) 1, true, false);
                me.setHeldItem(EnumHand.MAIN_HAND, m); StringBuilder b = new StringBuilder();
                for (int i = 0; i < Integer.parseInt(a[0]); i++) { b.append(use(m, p, EnumFacing.UP)).append(" marks"); for (com.electrifiedded.archaiclib.modern.map.MapMarks.Mark k : com.electrifiedded.archaiclib.modern.map.MapMarks.of(m)) b.append(' ').append(k.name).append('@').append(k.target.subtract(p)); b.append("; "); }
                kept = m; for (EntityPlayer d : w.playerEntities) if (d != me && a.length > 1) d.setHeldItem(EnumHand.MAIN_HAND, m);
                return b.toString();
            }
            case "marks": { StringBuilder b = new StringBuilder("marks"); for (com.electrifiedded.archaiclib.modern.map.MapMarks.Mark k : com.electrifiedded.archaiclib.modern.map.MapMarks.of(kept)) b.append(' ').append(k.name); return b.toString(); }
            case "gaugemenu": {
                FactoryGauge.Tile t = (FactoryGauge.Tile) w.getTileEntity(p);
                for (FactoryGauge.Panel q : t.panels) if (q.active) {
                    me.setPosition(p.getX(), p.getY(), p.getZ());
                    me.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); q.valueTapped(me, EnumHand.MAIN_HAND);
                    String n = me.openContainer.getClass().getSimpleName();
                    me.inventory.setItemStack(new ItemStack(item(a[0]), 5)); me.openContainer.slotClick(36, 0, net.minecraft.inventory.ClickType.PICKUP, me); me.inventory.setItemStack(ItemStack.EMPTY);
                    me.closeContainer();
                    return n + " item " + q.item;
                }
                return "no gauge";
            }
            case "ids": { StringBuilder b = new StringBuilder("without a block:"); for (String s : new String(java.nio.file.Files.readAllBytes(new File("newids.txt").toPath())).split("\\s+")) if (com.electrifiedded.archaiclib.modern.world.ModernBlockStates.resolve("create:" + s, null) == null) b.append(' ').append(s); return b.toString(); }
            case "newer": { // a file as Minecraft 1.21 writes it
                NBTTagCompound f = JsonToNBT.getTagFromJson(new String(java.nio.file.Files.readAllBytes(new File("newer.snbt").toPath())));
                File d = new File(Schematics.folder(), "uploaded/probe"); d.mkdirs();
                try (OutputStream o = new FileOutputStream(new File(d, "newer.nbt"))) { CompressedStreamTools.writeCompressed(f, o); }
                Schematic s = (Schematic) call(Schematics.class, "read", new File(d, "newer.nbt"));
                return "blocks " + s.blocks.size();
            }
            case "press": call(w.getTileEntity(p), "set", Integer.parseInt(a[0])); return "ok";
            case "cannonstate": { BlockCannon.Tile t = (BlockCannon.Tile) w.getTileEntity(p); return "state " + t.state + " " + t.status + " " + t.placed + "/" + t.toPlace + " missing " + t.missing + " list " + t.items.getStackInSlot(3); }
            case "same": { // two boxes of blocks are alike
                BlockPos n = new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2])), o = new BlockPos(Integer.parseInt(a[3]), Integer.parseInt(a[4]), Integer.parseInt(a[5]));
                StringBuilder b = new StringBuilder(); int k = 0;
                for (BlockPos q : BlockPos.getAllInBox(BlockPos.ORIGIN, n)) { IBlockState x = w.getBlockState(p.add(q)), y = w.getBlockState(p.add(o).add(q)); if (x != y && !(x.getBlock() == y.getBlock() && x.getBlock() == block("fake_track")) && k++ < 6) b.append(q).append(x).append(" / ").append(y).append("; "); }
                return "different " + k + " " + b;
            }
            case "roller": { com.electrifiedded.archaiclib.modern.filter.FilterSlot f = (com.electrifiedded.archaiclib.modern.filter.FilterSlot) field(w.getTileEntity(p), "filter"); me.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item(a[0]))); f.valueTapped(me, EnumHand.MAIN_HAND); return "set " + f.stack(); }
            case "done": {
                StringBuilder b = new StringBuilder();
                Field f = PlayerAdvancements.class.getDeclaredField("progress");
                f.setAccessible(true);
                for (Map.Entry<?, ?> e : ((Map<?, ?>) f.get(me.getAdvancements())).entrySet()) if (((Advancement) e.getKey()).getId().getNamespace().equals("create") && ((AdvancementProgress) e.getValue()).isDone()) b.append(((Advancement) e.getKey()).getId().getPath()).append(' ');
                return "done: " + b;
            }
            case "awards": { int n = 0; StringBuilder b = new StringBuilder(); for (Advancement x : me.getServer().getAdvancementManager().getAdvancements()) if (x.getId().getNamespace().equals("create")) { n++; if (x.getParent() == null) b.append(" root ").append(x.getId()); if (x.getDisplay() != null && ((ItemStack) field(x.getDisplay(), "icon")).isEmpty()) b.append(" noicon ").append(x.getId()); } return n + b.toString(); }
            case "below": {
                EntityCarriage e = (EntityCarriage) ((List<?>) call(train().carriages.get(0), "entities")).get(0);
                StringBuilder b = new StringBuilder("at " + e.getPositionVector());
                for (com.electrifiedded.archaiclib.modern.contraption.MovedBlock k : e.contraption.blocks.values()) if (k.state.getBlock() == block("mechanical_roller")) {
                    b.append(" roller ").append(k.pos).append(k.state).append(" nbt ").append(k.nbt).append(" below ").append(e.belowRails(k.pos, k.state.getValue(com.electrifiedded.archaiclib.modern.block.ModernProps.FACING4)));
                    for (Class<?> z = e.contraption.getClass(); z != null; z = z.getSuperclass()) for (Field f : z.getDeclaredFields()) if (f.getGenericType().toString().contains("MovingContext")) { f.setAccessible(true); Object v = f.get(e.contraption); for (Object m : v instanceof Map ? ((Map<?, ?>) v).values() : (Iterable<?>) v) { com.electrifiedded.archaiclib.modern.contraption.MovingContext c = (com.electrifiedded.archaiclib.modern.contraption.MovingContext) m; if (c.state() == k.state) b.append(" ACTOR motion ").append(c.motion).append(" rel ").append(c.relativeMotion).append(" pos ").append(c.position).append(" stall ").append(c.stall).append(" off ").append(c.disabled).append(" data ").append(c.data); } }
                }
                return b.toString();
            }
            case "own": com.electrifiedded.archaiclib.modern.advance.Awards.own(w.getTileEntity(p), me); return "own";
            case "sweep": return sweep(p, Integer.parseInt(a[0]), Integer.parseInt(a[1]));
            default: return "?";
        }
    }
    static Train train() { Train r = null; for (Train t : (Iterable<Train>) all()) r = t; return r; }
    static Iterable<Train> all() { try { return (Iterable<Train>) call(Train.class, "all", Railways.of(w)); } catch (Exception e) { throw new RuntimeException(e); } }

    /** every item is used on the ground, every block that comes of it clicked, wrenched, saved, read, broken */
    static String sweep(BlockPos p, int from, int n) {
        List<Item> l = new ArrayList<>();
        for (Item i : ForgeRegistries.ITEMS) if (i.getRegistryName().getNamespace().equals("create")) l.add(i);
        StringBuilder b = new StringBuilder();
        int bad = 0, placed = 0;
        for (int k = from; k < Math.min(l.size(), from + n); k++) {
            Item i = l.get(k);
            String step = "place";
            try {
                for (BlockPos q : BlockPos.getAllInBox(p.add(-3, 0, -3), p.add(3, 6, 3))) w.setBlockToAir(q);
                for (BlockPos q : BlockPos.getAllInBox(p.add(-3, -1, -3), p.add(3, -1, 3))) w.setBlockState(q, Blocks.STONE.getDefaultState());
                look(k * 90 % 360);
                ItemStack s = new ItemStack(i, 2);
                use(s, p.down(), EnumFacing.UP);
                step = "right click"; me.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(i)); i.onItemRightClick(w, me, EnumHand.MAIN_HAND); me.resetActiveHand();
                step = "nbt"; new ItemStack(new ItemStack(i).writeToNBT(new NBTTagCompound()));
                IBlockState st = w.getBlockState(p);
                if (st.getBlock() == Blocks.AIR) { if (i instanceof ItemBlock) b.append(i.getRegistryName().getPath()).append(" not placed; "); continue; }
                placed++;
                step = "empty hand"; use(ItemStack.EMPTY, p, EnumFacing.NORTH); me.closeScreen();
                step = "stone"; use(new ItemStack(Blocks.STONE, 4), p, EnumFacing.UP); me.closeScreen();
                step = "save"; TileEntity t = w.getTileEntity(p);
                if (t != null) { NBTTagCompound c = t.writeToNBT(new NBTTagCompound()); t.readFromNBT(c); t.getUpdateTag(); t.getUpdatePacket(); if (t instanceof ITickable) for (int m = 0; m < 25; m++) ((ITickable) t).update(); step = "again"; TileEntity.create(w, c); }
                step = "wrench"; st = w.getBlockState(p); for (EnumFacing f : EnumFacing.VALUES) use(new ItemStack(item("wrench")), p, f);
                step = "states"; st = w.getBlockState(p); for (IBlockState q : st.getBlock().getBlockState().getValidStates()) { int m = st.getBlock().getMetaFromState(q); if (m < 0 || m > 15) throw new IllegalStateException("meta " + m); }
                step = "turn"; for (Rotation r : Rotation.values()) st.withRotation(r); for (Mirror r : Mirror.values()) st.withMirror(r);
                step = "redstone"; w.setBlockState(p.east(), Blocks.REDSTONE_BLOCK.getDefaultState());
                step = "break"; me.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); me.interactionManager.tryHarvestBlock(p); if (w.getBlockState(p).getBlock() == st.getBlock() && !w.isAirBlock(p)) b.append(i.getRegistryName().getPath()).append(" stays; ");
            } catch (Throwable t) { bad++; b.append("\nBAD ").append(i.getRegistryName()).append(' ').append(step).append(": ").append(trace(t)); }
            finally { me.closeScreen(); }
        }
        for (Entity e : w.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(p).grow(8))) if (e != me) e.setDead();
        return "items " + l.size() + " placed " + placed + " bad " + bad + " " + b;
    }
}
