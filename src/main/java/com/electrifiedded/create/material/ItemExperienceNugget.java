package com.electrifiedded.create.material;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Three points of experience; the whole stack at once, sneaking one by one. */
public class ItemExperienceNugget extends Item {
    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        if (w.isRemote) { p.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, .5f, 1); return new ActionResult<>(EnumActionResult.SUCCESS, s); }
        int used = p.isSneaking() ? 1 : s.getCount(), total = 3 * used, orbs = used == 1 ? 1 : 5, each = 1 + total / orbs;
        Vec3d look = p.getLookVec(), at = p.getPositionEyes(1).add(look.scale(.5));
        for (int i = 0; i < orbs; i++) {
            int value = Math.min(each, total - i * each);
            if (value <= 0) break;
            EntityXPOrb o = new EntityXPOrb(w, at.x, at.y, at.z, value);
            o.motionX = look.x * .2 + w.rand.nextGaussian() * .05;
            o.motionY = look.y * .2 + .2 + w.rand.nextGaussian() * .05;
            o.motionZ = look.z * .2 + w.rand.nextGaussian() * .05;
            w.spawnEntity(o);
        }
        s.shrink(used);
        return new ActionResult<>(EnumActionResult.SUCCESS, s);
    }
}
