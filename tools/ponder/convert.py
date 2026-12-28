"""Turns the scenes of Create (MIT) for 1.21.1 into ones for the Ponder of ArchaicLib.
python convert.py <source tree of Create>. What cannot be turned by rules stands in fixes.py.
A file that has HAND in its first lines is left alone."""
import re, sys, glob, os
SRC = sys.argv[1] + '/src/main/java/com/simibubi/create/infrastructure/ponder/'
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/java/com/electrifiedded/create/ponder/')
HEAD = '''/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.ponder.scenes;

import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.create.ponder.*;
import com.electrifiedded.create.ponder.AllRefs.*;
import com.electrifiedded.archaiclib.modern.ponder.ParrotPose.*;
import com.electrifiedded.archaiclib.modern.ponder.SceneBuilder.ParticleEmitter;
import com.electrifiedded.archaiclib.modern.rail.SignalPoint;
import com.electrifiedded.create.arm.TileArm.Phase;
import com.electrifiedded.create.packages.Box;
import com.electrifiedded.create.ponder.CreateSceneBuilder.BeltItemElement;
import com.electrifiedded.create.ponder.Machine.Mode;
import com.electrifiedded.create.ponder.P.*;
import net.minecraft.entity.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.apache.commons.lang3.mutable.MutableObject;

import java.util.*;
import java.util.function.*;

'''
RULES = [
    (r'\bVec3\b', 'Vec3d'), (r'\bDirection\.(Axis|AxisDirection)\b', r'EnumFacing.\1'), (r'\bDirection\b', 'EnumFacing'), (r'\bAABB\b', 'AxisAlignedBB'),
    (r'\bAxis\.(X|Y|Z)\b', r'EnumFacing.Axis.\1'), (r'EnumFacing\.EnumFacing\.', 'EnumFacing.'),
    (r'\bBlockState\b', 'PonderBlock'), (r'\bCompoundTag\b', 'NBTTagCompound'), (r'\bListTag\b', 'NBTTagList'), (r'\bItemEntity\b', 'EntityItem'),
    (r'\.inflate\(', '.grow('), (r'\.deflate\(', '.shrink('), (r'\.above\(', '.up('), (r'\.below\(', '.down('), (r'\.relative\(', '.offset('),
    (r'\s*\.(defaultBlockState|getDefaultState)\(\)', '.block()'),
    (r'\bnew ItemStack\(', 'Refs.stack('), (r'\s*\.asStack\(', '.stack('), (r'\.getCounterClockWise\(\)', '.rotateYCCW()'), (r'\.getClockWise\(\)', '.rotateY()'),
    (r'\b(\w+)BlockEntity\.class\b', r'BE.\1'), (r'\.putInt\(', '.setInteger('), (r'\.putFloat\(', '.setFloat('), (r'\.putBoolean\(', '.setBoolean('), (r'\.putString\(', '.setString('), (r'\.putLong\(', '.setLong('), (r'\.put\("', '.setTag("'),
    (r'\bnbt\.getInt\(', 'nbt.getInteger('), (r'\.getCompound\(', '.getCompoundTag('),
    (r'\.discard\(\)|::discard\b', lambda m: m[0].replace('discard', 'setDead')), (r'\.setDeltaMovement\(', '.setMotion('),
    (r'\bBlockPos\.ZERO\b', 'BlockPos.ORIGIN'), (r'\bBlockStateProperties\.', 'P.'), (r'\bnew Object\(\)', 'new Object()'),
    (r'\bVecHelper\.getCenterOf\(', 'util.vector().centerOf('),
    (r'\bDyeColor\.LIGHT_GRAY\b', 'EnumDyeColor.SILVER'), (r'\bDyeColor\b', 'EnumDyeColor'),
    # the property classes are named after their blocks
    (r'\b([A-Z]\w*Block)\.([A-Z_]+)\b(?!\()', r'P.\2'),
]
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fixes.py'), encoding='utf8').read())
os.makedirs(OUT + 'scenes', exist_ok=True)
names = {'Blocks': set(), 'Items': set(), 'AllBlocks': set(), 'AllItems': set()}
be, props = set(), set()
for f in sorted(glob.glob(SRC + 'scenes/**/*.java', recursive=True)):
    n = os.path.basename(f)[:-5]
    if n in ('TemplateScenes', 'package-info'): continue
    s = open(f, encoding='utf8').read().replace('\r\n', '\n')
    s = re.sub(r'^package.*?;\n|^import .*?;\n', '', s, flags=re.M).strip() + '\n'
    for a, b in FIXES.get(n, []):
        if a not in s: print('NOT FOUND in', n, ':', a[:90].replace('\n', '~')); continue
        s = s.replace(a, b)
    for a, b in RULES + LATE + OF.get(n, []): s = re.sub(a, b, s)
    for k, v in names.items(): v |= set(re.findall(r'\b' + k + r'\.([A-Z][A-Z0-9_]+)', s))
    be |= set(re.findall(r'\bBE\.(\w+)', s)); props |= set(re.findall(r'\bP\.([A-Z_]+)', s))
    p = OUT + 'scenes/' + n + '.java'
    if os.path.exists(p) and 'HAND' in open(p, encoding='utf8').read()[:400]: continue
    open(p, 'w', encoding='utf8', newline='\n').write(HEAD + s.replace('\t', '    '))
if __name__ == '__main__':
    for k, v in names.items(): print(k, ' '.join(sorted(v)))
    print('BE', ' '.join(sorted(be))); print('P', ' '.join(sorted(props)))
