/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.processing;

import com.electrifiedded.create.AllContent;
import net.minecraft.block.SoundType;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

/** Catches a blaze, or one out of its spawner; else places the empty burner. Not an ItemBlock: that would replace the item of the burner. */
public class ItemEmptyBlazeBurner extends Item {
    @Override
    public boolean itemInteractionForEntity(ItemStack st, EntityPlayer p, EntityLivingBase e, EnumHand hand) {
        if (!(e instanceof EntityBlaze) || e.isDead) return false;
        effects(p.world, e.posX, e.posY, e.posZ);
        if (p.world.isRemote) return true;
        e.setDead();
        fill(p, hand);
        return true;
    }

    private static boolean blaze(NBTTagCompound entity) { return new ResourceLocation(entity.getString("id")).equals(new ResourceLocation("blaze")); }

    private static boolean ofBlazes(TileEntity t) {
        if (!(t instanceof TileEntityMobSpawner)) return false;
        NBTTagCompound n = ((TileEntityMobSpawner) t).getSpawnerBaseLogic().writeToNBT(new NBTTagCompound());
        if (blaze(n.getCompoundTag("SpawnData"))) return true;
        for (NBTBase b : n.getTagList("SpawnPotentials", 10)) if (blaze(((NBTTagCompound) b).getCompoundTag("Entity"))) return true;
        return false;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (ofBlazes(w.getTileEntity(pos))) {
            effects(w, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
            if (!w.isRemote) fill(p, hand);
            return EnumActionResult.SUCCESS;
        }
        if (!w.getBlockState(pos).getBlock().isReplaceable(w, pos)) pos = pos.offset(side);
        ItemStack st = p.getHeldItem(hand);
        if (st.isEmpty() || !p.canPlayerEdit(pos, side, st) || !w.mayPlace(AllContent.BLAZE_BURNER, pos, false, side, p)) return EnumActionResult.FAIL;
        if (!w.setBlockState(pos, AllContent.BLAZE_BURNER.getDefaultState(), 11)) return EnumActionResult.FAIL;
        w.playSound(p, pos, SoundType.METAL.getPlaceSound(), SoundCategory.BLOCKS, 1, .8f);
        st.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    private static void fill(EntityPlayer p, EnumHand hand) {
        ItemStack full = new ItemStack(AllContent.BLAZE_BURNER), held = p.getHeldItem(hand);
        if (!p.capabilities.isCreativeMode) held.shrink(1);
        if (held.isEmpty()) p.setHeldItem(hand, full);
        else ItemHandlerHelper.giveItemToPlayer(p, full);
    }

    private static void effects(World w, double x, double y, double z) {
        if (w.isRemote) {
            for (int i = 0; i < 40; i++) w.spawnParticle(EnumParticleTypes.FLAME, x, y, z, (w.rand.nextDouble() - .5) * .25, (w.rand.nextDouble() - .5) * .25, (w.rand.nextDouble() - .5) * .25);
            return;
        }
        w.playSound(null, x, y, z, SoundEvents.ENTITY_BLAZE_HURT, SoundCategory.HOSTILE, .25f, .75f);
        w.playSound(null, x, y, z, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, .5f, .75f);
    }
}
