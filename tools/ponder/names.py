"""Names of things of Create and of 1.21.1, icons, and the lists of scenes and tags -> AllRefs.java, Registrations.java.
python names.py <source tree of Create> <original jar>. Run convert.py first."""
import re, sys, os, json, zipfile, glob
HERE = os.path.dirname(os.path.abspath(__file__))
SRC, JAR = sys.argv[1] + '/src/main/java/com/simibubi/create/', sys.argv[2]
OUT = os.path.join(HERE, '../../src/main/java/com/electrifiedded/create/ponder/')
HEAD = '''/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 * Written by tools/ponder/names.py
 */
package com.electrifiedded.create.ponder;

'''
SPECIAL = {'SAIL': 'white_sail', 'ORANGE_NIXIE_TUBE': 'nixie_tube', 'SMART_OBSERVER': 'content_observer', 'THRESHOLD_SWITCH': 'stockpile_switch',
           'TRAIN_CONTROLS': 'controls', 'CHOCOLATE': 'chocolate', 'EMPTY_BLAZE_BURNER': 'empty_blaze_burner'}
DYED = {'DYED_SAILS': 'sail', 'DYED_VALVE_HANDLES': 'valve_handle', 'NIXIE_TUBES': 'nixie_tube', 'PACKAGE_POSTBOXES': 'postbox', 'TABLE_CLOTHS': 'table_cloth', 'SEATS': 'seat'}
lang = json.load(zipfile.ZipFile(JAR).open('assets/create/lang/en_us.json'))
def cid(n):
    i = SPECIAL.get(n, n.lower())
    if 'block.create.' + i not in lang and 'item.create.' + i not in lang: print('unknown name', n, i)
    return 'create:' + i
text = ''.join(open(f, encoding='utf8').read() for f in glob.glob(OUT + 'scenes/*.java'))
reg = open(SRC + 'infrastructure/ponder/AllCreatePonderScenes.java', encoding='utf8').read()
tags = open(SRC + 'infrastructure/ponder/AllCreatePonderTags.java', encoding='utf8').read()
def used(k): return sorted(set(re.findall(r'\b' + k + r'\.([A-Z][A-Z0-9_x]*)', text)))
o = [HEAD + 'import com.electrifiedded.archaiclib.modern.ponder.PonderBlock;\n\n/** Blocks, items, fluids and icons by the names that the scenes use. */\npublic final class AllRefs {\n    private AllRefs() {}\n']
for k in ('Blocks', 'Items'):
    o.append('    public static final class %s {\n        public static final Ref ' % k + ',\n'.join('                %s = new Ref("minecraft:%s")' % (n, n.lower()) for n in used(k)).lstrip() + ';\n    }\n')
o.append('    public static final class AllItems {\n        public static final Ref ' + ',\n'.join('                %s = new Ref("%s")' % (n, cid(n)) for n in used('AllItems')).lstrip() + ';\n    }\n')
b = [n for n in used('AllBlocks')]
o.append('    public static final class AllBlocks {\n        public static final Ref ' + ',\n'.join('                %s = new Ref("%s")' % (n, cid(n)) for n in b if n not in DYED).lstrip() + ';\n')
o.append('        public static final Ref.Dyed ' + ',\n'.join('                %s = new Ref.Dyed("%s")' % (n, DYED[n]) for n in b if n in DYED).lstrip() + ';\n    }\n')
x = y = -1; ic = {}
for m in re.finditer(r'(\w+) = (newRow|next)\(\)', open(SRC + 'foundation/gui/AllIcons.java', encoding='utf8').read()):
    if m[2] == 'newRow': x, y = 0, y + 1
    else: x += 1
    ic[m[1]] = (x, y)
o.append('    public static final class AllIcons {\n        public static final Icon ' + ',\n'.join('                %s = new Icon(%d, %d)' % ((n,) + ic[n]) for n in used('AllIcons')).lstrip() + ';\n    }\n}\n')
open(OUT + 'AllRefs.java', 'w', encoding='utf8', newline='\n').write(''.join(o))

def subj(s):
    r = []
    for k, n, c in re.findall(r'(AllBlocks|AllItems)\.(\w+?)(\.toArray\(\)|\.get\(DyeColor\.\w+\))?(?=[,\s)]|$)', s):
        if n not in DYED: r.append(cid(n)); continue
        for d in ('white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split() if 'toArray' in c else [re.search(r'\.(\w+)\)', c)[1].lower()]):
            if n == 'NIXIE_TUBES' and d == 'orange': r.append('create:nixie_tube'); continue
            r.append('create:%s_%s' % (d, DYED[n]))
    return r
body = re.sub(r'//.*', '', reg[reg.index('public static void register'):])
r = []
def boards(who, s):
    for path, c, m, t in re.findall(r'"([\w/]+)",\s*(\w+)::(\w+)((?:,\s*AllCreatePonderTags\.\w+)*)', s):
        t = ''.join(', ' + a for a in re.findall(r'AllCreatePonderTags\.(\w+)', t))
        r.append('        scenes("%s", %s::%s%s, %s);' % (path, c, m, '', 'tags(' + t[2:] + ')') if 0 else '        add("%s", %s::%s, tags(%s), %s);' % (path, c, m, t[2:], who))
for st in re.split(r';\s*\n', body):
    m = re.search(r'HELPER\s*\.forComponents\((.*?)\)\s*\.addStoryBoard', st, re.S)
    if m:
        who = 'RAILS' if 'TrackMaterial' in m[1] else ', '.join('"%s"' % i[7:] for i in subj(m[1]))
        boards(who, st[m.end() - 13:])
    else:
        m = re.search(r'HELPER\s*\.addStoryBoard\((\w+\.\w+),(.*)', st, re.S)
        if m: boards(', '.join('"%s"' % i[7:] for i in subj(m[1])), m[2])
t = re.sub(r'//.*', '', tags[tags.index('public static void register'):])
names = re.findall(r'(\w+) = loc\("(\w+)"\)', re.sub(r'//.*', '', tags))
g = []
for m in re.finditer(r'helper\.registerTag\((\w+)\)(.*?)\.register\(\)', t, re.S):
    i = re.search(r'\.item\((AllBlocks|AllItems|Blocks|Items)\.(\w+)(?:\.get\(\))?(, true, false)?\)', m[2])
    g.append('        tag(%s, "%s", %s, %s);' % (m[1], cid(i[2]) if i[1].startswith('All') else 'minecraft:' + i[2].lower(), 'false' if i[3] else 'true', 'true' if 'addToIndex' in m[2] else 'false'))
for m in re.finditer(r'(HELPER|itemHelper)\.addToTag\((\w+)\)(.*?);', t, re.S):
    if 'computer' in m[3]: continue
    l = subj(m[3]) if m[1] == 'HELPER' else ['minecraft:' + n.lower() for n in re.findall(r'\bBlocks\.(\w+)', m[3])]
    g.append('        put(%s, %s);' % (m[2], ', '.join('"%s"' % i for i in l)))
open(OUT + 'Registrations.java', 'w', encoding='utf8', newline='\n').write(HEAD + '''import com.electrifiedded.archaiclib.modern.ponder.*;
import com.electrifiedded.create.Reference;
import com.electrifiedded.create.ponder.scenes.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Which scenes belong to which things. */
final class Registrations {
    private Registrations() {}
    private static ResourceLocation id(String s) { return new ResourceLocation(Reference.MOD_ID, s); }
    private static ResourceLocation[] tags(ResourceLocation... t) { return t; }
    private static void add(String path, PonderIndex.StoryBoard b, ResourceLocation[] tags, String... who) { for (String w : who) PonderIndex.scene(id(w), path, b, tags); }
    private static void tag(ResourceLocation t, String icon, boolean main, boolean listed) { ItemStack s = SceneBuilder.item(icon); PonderIndex.tag(t, null, s, main ? s : ItemStack.EMPTY, listed); }
    private static void put(ResourceLocation t, String... who) { for (String w : who) PonderIndex.addToTag(t, new ResourceLocation(w)); }
    private static final String[] RAILS = {"track"};
    private static final ResourceLocation ''' + ', '.join('%s = id("%s")' % n for n in names) + ''';

    static void run() {
''' + '\n'.join(g) + '\n\n' + '\n'.join(r) + '\n    }\n}\n')
print(len(r), 'scene lines')
