package createprobe;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.*;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.*;

/** Says which blocks and items have no picture; FML itself lists only the first five. */
public class ProbeClient {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void baked(ModelBakeEvent e) {
        IBakedModel none = e.getModelManager().getMissingModel();
        Object gone = e.getModelRegistry().getObject(new ModelResourceLocation("builtin/missing", "missing"));
        Block tt = Block.getBlockFromName("create:track"), tu = Block.getBlockFromName("create:track_turn");
        for (Block q : new Block[]{tt, tu}) { Map<IBlockState, ModelResourceLocation> m = e.getModelManager().getBlockModelShapes().getBlockStateMapper().getVariants(q); System.out.println("== baked " + e.getModelRegistry().getKeys().size() + " " + q + " " + m.size() + " " + m.get(q.getDefaultState()) + " " + e.getModelRegistry().getObject(m.get(q.getDefaultState())) + " none " + none + " gone " + gone); }
        for (Block b : ForgeRegistries.BLOCKS) {
            if (!b.getRegistryName().getNamespace().equals("create")) continue;
            Map<IBlockState, ModelResourceLocation> m = e.getModelManager().getBlockModelShapes().getBlockStateMapper().getVariants(b);
            Set<String> l = new TreeSet<>();
            for (ModelResourceLocation r : m.values()) { IBakedModel k = e.getModelRegistry().getObject(r); if (k == null || k == none || k == gone || k.getClass().getName().contains("Missing")) l.add(r + (k == null ? " (null)" : "")); }
            if (!l.isEmpty()) System.out.println("== no model: " + b.getRegistryName() + " " + l.size() + "/" + new HashSet<>(m.values()).size() + " " + l.iterator().next());
        }
        for (net.minecraft.item.Item i : ForgeRegistries.ITEMS) {
            if (!i.getRegistryName().getNamespace().equals("create")) continue;
            IBakedModel k = e.getModelRegistry().getObject(new ModelResourceLocation(i.getRegistryName(), "inventory"));
            if (k == null || k == none || k == gone || k.getClass().getName().contains("Missing")) System.out.println("== no item model: " + i.getRegistryName());
        }
    }
}
