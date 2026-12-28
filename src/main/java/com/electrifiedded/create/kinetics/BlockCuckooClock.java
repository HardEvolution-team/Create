/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.kinetics;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.kinetics.*;
import com.electrifiedded.create.AllContent;
import net.minecraft.block.Block;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;

import javax.annotation.Nullable;
import java.util.*;

/** Shows the time; a pig comes out at noon, a creeper in the evening. The mysterious one explodes instead. */
public class BlockCuckooClock extends BlockKinetic {
    private final boolean surprise;
    public BlockCuckooClock(ModernSpec s, boolean surprise) { super(s, Tile::new, ModernProps.FACING4); this.surprise = surprise; shape(box(1, 0, 1, 15, 16, 15)); }
    @Override public boolean shaftTowards(IBlockAccess w, BlockPos p, IBlockState s, EnumFacing side) { return side == s.getValue(ModernProps.FACING4).getOpposite(); }
    @Override
    public IBlockState getStateForPlacement(World w, BlockPos p, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e) {
        EnumFacing f = shaftSide(w, p);
        return getDefaultState().withProperty(ModernProps.FACING4, f != null && f.getAxis() != EnumFacing.Axis.Y ? f.getOpposite() : e.getHorizontalFacing().getOpposite());
    }

    public static class Tile extends TileKinetic {
        public static final int NONE = 0, PIG = 1, CREEPER = 2, SURPRISE = 3;
        private int show;
        private float value;
        public float hour, minute, hourBefore, minuteBefore;
        public int showing() { return show; }
        public float progress(float partial) { return show == NONE ? 0 : value + partial; }

        private int[] clock() {
            boolean day = world.provider.isSurfaceWorld();
            int t = (int) (world.getWorldTime() * (day ? 1 : 24) % 24000);
            return new int[]{(t / 1000 + 6) % 24, t % 1000 * 60 / 1000};
        }
        @Override
        protected void kineticTick() {
            super.kineticTick();
            if (speed() == 0 || !world.provider.isSurfaceWorld()) return;
            int[] c = clock();
            if (show == NONE) {
                if (c[0] == 12 && c[1] < 5) begin(PIG);
                else if (c[0] == 18 && c[1] < 36 && c[1] > 31) begin(CREEPER);
                return;
            }
            value++;
            if (show == SURPRISE && value == 50) {
                world.destroyBlock(pos, false);
                world.createExplosion(null, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 3, true);
                return;
            }
            if (value > 101) { show = NONE; sync(); }
        }
        private void begin(int what) {
            Block b = rotorState().getBlock();
            show = b instanceof BlockCuckooClock && ((BlockCuckooClock) b).surprise ? SURPRISE : what;
            value = 0;
            sync();
            com.electrifiedded.create.AllAwards.give(this, "cuckoo_clock");
        }
        private void play(SoundEvent s, float volume, float pitch) { world.playSound(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, s, SoundCategory.BLOCKS, volume, pitch, false); }
        @Override
        protected void clientTick() {
            super.clientTick();
            hourBefore = hour; minuteBefore = minute;
            if (speed() == 0) return;
            int[] c = clock();
            hour += MathHelper.wrapDegrees(30 * (c[0] % 12) - hour) * .2f;
            minute += MathHelper.wrapDegrees(6 * c[1] - minute) * .2f;
            long n = world.getTotalWorldTime();
            int beat = world.provider.isSurfaceWorld() ? 16 : 3;
            if (show == NONE) { if (n % beat == 0) play(SoundEvents.BLOCK_NOTE_HAT, 1 / 16f, n % (2 * beat) == 0 ? 2 : 1.5f); return; }
            value++;
            if (value == 1) play(SoundEvents.BLOCK_NOTE_CHIME, 2, .5f);
            if (value == 21) play(SoundEvents.BLOCK_NOTE_CHIME, 2, .793701f);
            if (show == SURPRISE && value > 30) world.spawnParticle(EnumParticleTypes.SMOKE_LARGE, pos.getX() + world.rand.nextDouble(), pos.getY() + world.rand.nextDouble(), pos.getZ() + world.rand.nextDouble(), 0, 0, 0);
            if (show == SURPRISE && value == 40) play(SoundEvents.ENTITY_TNT_PRIMED, 1, 1);
            int step = show == SURPRISE ? 3 : 15;
            for (int at = 30; at <= 60; at += step) {
                if (value == at - step / 3) play(SoundEvents.BLOCK_CHEST_OPEN, 1 / 16f, 2);
                if (value == at) play(show == PIG ? SoundEvents.ENTITY_PIG_AMBIENT : SoundEvents.ENTITY_CREEPER_HURT, .25f, show == PIG ? 1 : 3);
                if (value == at + step / 3) play(SoundEvents.BLOCK_CHEST_CLOSE, 1 / 16f, 2);
            }
        }
        /** degrees the little doors are open */
        public float doors(float partial) {
            if (show == NONE) return 0;
            float v = progress(partial), a = 0;
            int step = show == SURPRISE ? 3 : 15;
            for (int at = 30; at <= 60; at += step) {
                float l = v - at, third = step / 3;
                if (l < -third) continue;
                a = l < 0 ? 135 * (l + third) / third : l < third ? 135 : l < 2 * third ? 135 * (1 - (l - third) / third) : 0;
            }
            return a;
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound t) { t.setInteger("Animation", show); t.setFloat("Progress", value); return super.writeToNBT(t); }
        @Override public void readFromNBT(NBTTagCompound t) { show = t.getInteger("Animation"); value = t.getFloat("Progress"); super.readFromNBT(t); }
    }
}
