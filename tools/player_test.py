"""0.16.0: what needs a player: trains, packages, schematics, advancements, and every item used once. createprobe.jar from tools/probe/make.sh. Part of it: player_test.py trains|packages|schematics|newer|sweep"""
import ast, os, re, shutil, sys, time
part = sys.argv[1] if len(sys.argv) > 1 else 'trains'
os.environ['LANE'] = {'trains': 'j_', 'packages': 'k_', 'schematics': 'l_', 'newer': 'n_', 'sweep': 'm_'}[part]
__file__ = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'kinetics_test.py')
src = open(__file__, encoding='utf8').read()
head = src[:src.index('\nbuild(c)\n')]
PROBE = os.path.join(os.path.dirname(__file__), 'probe', 'createprobe.jar')
head = head.replace("W = os.path.join(S, 'smoke')", "W = os.path.join(S, 'smoke'); os.makedirs(os.path.join(S, 'mods'), exist_ok=True); shutil.copy(PROBE, os.path.join(S, 'mods'))")
exec(head)
exec(compile(ast.Module([n for n in ast.parse(src).body[1:] if isinstance(n, ast.FunctionDef) and n.lineno > src[:src.index('\nbuild(c)\n')].count('\n')
                         or isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') in ('DIR',)], []), 'helpers', 'exec'))
def probe(what, x=0, y=0, z=0, *a, show=True):
    r = c(' '.join(['probe', what, str(X+x), str(y), str(Z+z), *map(str, a)]))
    if show: print('  ', what, x, y, z, *a, '->', r[:1800])
    return r
def isb(x, y, z, b, st=''): return 'uccessfully' in c(f'testforblock {X+x} {y} {Z+z} {b} {st}'.strip())
def until(name, f, sec=20):
    global bad
    end = time.time() + sec; r = None
    while time.time() < end:
        r = f()
        if r: break
        time.sleep(.4)
    bad += not r; print('ok  ' if r else 'FAIL', name); return r
def floor(x0, z0, x1, z1): do(c, f'fill {X+x0} {Y} {Z+z0} {X+x1} {Y+9} {Z+z1} air'); do(c, f'fill {X+x0} {Y-1} {Z+z0} {X+x1} {Y-1} {Z+z1} stone')
def has(id): return id in probe('done', show=False).split()
c('gamerule doMobSpawning false')

def arm(x, z): return [tuple(map(int, m)) for m in re.findall(r'\[I;(-?\d+),(-?\d+),(-?\d+)\]', probe('tile', x, Y, z, show=False))]
def bracket(x, z): r = probe('tile', x, Y, z, show=False); m = re.search(r'facing:"(\w+)"', r), re.search(r'axis_along_first:"(\w+)"', r); return (m[0][1], m[1][1]) if all(m) else r[:300]
def clear(): do(c, f'kill @e[type=armor_stand,x={X+42},y={Y},z={Z+5},r=14]'); do(c, f'fill {X+30} {Y} {Z-1} {X+50} {Y+5} {Z+14} air'); time.sleep(.5); do(c, f'kill @e[type=item]')
def print_(*a): probe('cannon', 20, Y, -3, *a); probe('press', 20, Y, -3, 6); time.sleep(1); until('printed', lambda: 'finished' in probe('cannonstate', 20, Y, -3, show=False).lower(), 40)

if part == 'trains':
    build(c)
    for x in range(-10, 71, 20): floor(x, -3, min(x+19, 75), 16)
    for x in range(0, 61): put(c, x, Y, 0, 'track', 'shape=xo')
    built(c); time.sleep(1)
    probe('graph')
    probe('use', 20, Y, 0, 'track_station', 'up', 0, -90); probe('again', 20, Y-1, 3, 'up', -90)
    probe('use', 50, Y, 0, 'track_station', 'up', 0, -90); probe('again', 50, Y-1, 3, 'up', -90)
    probe('use', 35, Y, 0, 'track_signal', 'up', 0, -90); probe('again', 35, Y-1, 3, 'up', -90)
    probe('use', 35, Y, 0, 'track_signal', 'up', 0, 90); probe('again', 35, Y-1, -3, 'up', 90)
    probe('use', 40, Y, 0, 'track_observer', 'up', 0, -90); probe('again', 40, Y-1, 3, 'up', -90)
    probe('use', 8, Y, 0, 'track_station', 'up', 0, 90); probe('again', 8, Y-1, -3, 'up', 90)
    until('stations are on the rails', lambda: 'point null' not in probe('station', 20, Y, 3, show=False) and 'point null' not in probe('station', 50, Y, 3, show=False))
    r = probe('map', 50, Y, 3, 3); same('a station goes on a map, off and on again', ('@BlockPos{x=0, y=0, z=-3}' in r.split(';')[0], '@' in r.split(';')[1], '@' in r.split(';')[2]), (True, False, True))
    probe('msg', 20, Y, 3, '{Name:"One"}'); probe('msg', 50, Y, 3, '{Name:"Two"}')
    probe('msg', 8, Y, -3, '{Name:"Back"}'); until('the mark is renamed too', lambda: 'Two' in probe('marks', show=False), 6)
    probe('msg', 20, Y, 3, '{Assembly:1b}')
    r = probe('station', 20, Y, 3); along = re.search(r'along (\w+)', r); d = 1 if along and along[1] == 'east' else -1
    probe('use', 20 + d, Y, 0, 'railway_casing'); probe('use', 20 + 6*d, Y, 0, 'railway_casing')
    same('bogeys', (isb(20+d, Y+1, 0, 'create:small_bogey'), isb(20+6*d, Y+1, 0, 'create:small_bogey')), (True, True))
    build(c)
    for i in range(1, 7): do(c, f'setblock {X+20+i*d} {Y+2} {Z} slime')
    put(c, 20+2*d, Y+3, 0, 'controls', 'facing=' + ('east' if d > 0 else 'west')); put(c, 20+5*d, Y+3, 0, 'controls', 'facing=' + ('west' if d > 0 else 'east'))
    for i in (1, 3, 4, 6): put(c, 20+i*d, Y+3, 0, 'blaze_burner', 'blaze=smouldering')
    do(c, f'setblock {X+20+3*d} {Y+4} {Z} stone')
    do(c, f'setblock {X+20+2*d} {Y+2} {Z+1} chest 0'); put(c, 20+4*d, Y+2, 1, 'white_seat')
    put(c, 20+6*d, Y+2, 1, 'item_vault'); do(c, f'setblock {X+20+7*d} {Y+2} {Z} slime'); put(c, 20+7*d, Y+1, 0, 'mechanical_roller', 'facing=' + ('east' if d > 0 else 'west'))
    put(c, 20+3*d, Y+2, 1, 'creative_crate')
    built(c); time.sleep(.5); probe('roller', 20+7*d, Y+1, 0, 'minecraft:brick_block'); do(c, f'blockdata {X+20+3*d} {Y+2} {Z+1} {{Filter:{{id:"minecraft:brick_block",Count:1b}}}}'); print(data(20+3*d, Y+2, 1)[:300])
    probe('msg', 20, Y, 3, '{Assemble:1b}'); probe('train')
    probe('station', 20, Y, 3)
    if not until('there is a train', lambda: 'cars ' in probe('train', show=False), 4): stop(p, c); sys.exit(1)
    until('at the station', lambda: 'station One' in probe('train', show=False))
    probe('schedule', 0, 0, 0, 'Two', 'Back')
    until('it drives', lambda: abs(float((re.search(r'speed (\S+)', probe('train', show=False)) or [0, 0])[1])) > .05, 15)
    until('it comes to the other station', lambda: 'station Two' in probe('train', show=False), 40)
    probe('train')
    probe('below'); time.sleep(1); probe('below'); time.sleep(3); probe('below')
    until('and back', lambda: 'station Back' in probe('train', show=False), 75)
    print([(x, y) for x in (0, 5, 10, 20, 30, 40) for y in (Y-3, Y-2, Y-1, Y) if isb(x, y, 0, 'minecraft:brick_block')]); same('the roller has paved below the rails', isb(30, Y-1, 0, 'minecraft:brick_block'), True)
    r = probe('train'); same('on its rails', 'derailed false' in r, True)
    for i in ('train', 'track_signal'): until('advancement ' + i, lambda: has(i), 3)
    c('probe use %d %d %d - up' % (X+20, Y, Z+3))
    # bends
    build(c); floor(-10, 20, 9, 45); floor(10, 20, 30, 45); put(c, 0, Y, 25, 'track', 'shape=xo'); put(c, 14, Y, 39, 'track', 'shape=zo'); put(c, -5, Y, 25, 'track', 'shape=xo'); built(c)
    probe('use', 0, Y, 25, 'track', 'up', 0, -90); probe('again', 14, Y, 39, 'up', 0)
    until('a bend', lambda: 'curves 1' in probe('curves', 0, Y, 25, show=False), 4); probe('curves', 0, Y, 25); probe('graph')
    c('save-all'); time.sleep(2)
    stop(p, c); p, c = start(2)
    until('train after a restart', lambda: 'cars 1' in probe('train', show=False)); probe('train'); probe('curves', 0, Y, 25)
    probe('schedule', 0, 0, 0, 'Two', 'Back'); until('drives on', lambda: 'station Two' in probe('train', show=False), 60)
    probe('map', 50, Y, 3, 1); c(f'setblock {X+50} {Y} {Z+3} air'); until('no station, no mark', lambda: probe('marks', show=False).strip() == 'marks', 6)
elif part == 'packages':
    build(c); floor(-5, -5, 14, 14); floor(-5, 15, 14, 34)
    # chest - packager with a link on top
    do(c, f'setblock {X} {Y} {Z} chest 2 replace {{Items:[{{Slot:0b,id:"minecraft:iron_ingot",Count:64b}},{{Slot:1b,id:"minecraft:apple",Count:12b}}]}}')
    put(c, 1, Y, 0, 'packager', 'facing=east'); put(c, 6, Y, 0, 'packager', 'facing=west'); do(c, f'setblock {X+7} {Y} {Z} chest 2')
    # chain conveyors with two frogs
    put(c, 0, Y, 10, 'chain_conveyor'); put(c, 10, Y, 10, 'chain_conveyor'); put(c, 0, Y+1, 10, 'creative_motor', 'facing=down', '{ScrollValue:64}')
    built(c); time.sleep(.5)
    probe('use', 1, Y, 0, 'stock_link', 'up'); time.sleep(1)
    until('the link sees the chest', lambda: ' 64' in probe('stock', 1, Y+1, 0, 'minecraft:iron_ingot', show=False), 5); probe('stock', 1, Y+1, 0, 'minecraft:iron_ingot')
    probe('own', 1, Y, 0); probe('order', 1, Y+1, 0, 'minecraft:iron_ingot', 20, 'home')
    until('a box with the address', lambda: 'home' in probe('slot', 1, Y, 0, 0, show=False), 8); probe('slot', 1, Y, 0, 0); print(data(1, Y, 0)[:700])
    time.sleep(2); probe('move', 1, Y, 0, 5, 0, 0)
    until('unpacked into the other chest', lambda: 'iron_ingot' in data(7, Y, 0), 8); print(data(7, Y, 0)[:200])
    until('advancement packager', lambda: has('packager'), 3)
    do(c, f'setblock {X+3} {Y} {Z+3} stone'); print(probe('tuned', 3, Y, 3, 'factory_gauge', 'up', X+1, Y+1, Z, show=False)); r = probe('gaugemenu', 3, Y+1, 3, 'minecraft:apple'); same('a gauge gets its item by a menu', 'ItemMenu item 1xitem.apple' in r, True)
    probe('link', 0, Y, 10, 10, 0, 0)
    until('the chain drives the other wheel', lambda: speed(c, 10, Y, 10) not in (None, 0), 5)
    probe('use', 3, Y-1, 13, 'package_frogport'); probe('use', 13, Y-1, 13, 'package_frogport')
    probe('port', 3, Y, 13, -3, 0, -3, 45, 'here'); probe('port', 13, Y, 13, -3, 0, -3, 45, 'home')
    probe('order', 1, Y+1, 0, 'minecraft:apple', 3, 'home'); time.sleep(3); probe('move', 1, Y, 0, 2, 0, 13)
    until('from frog to frog', lambda: 'create:' in probe('slot', 13, Y, 13, 0, show=False) or 'cardboard' in data(13, Y, 13), 40); print(data(13, Y, 13)[:400]); print(data(3, Y, 13)[:300])
    until('advancement frogport', lambda: has('frogport'), 3)
elif part == 'schematics':
    build(c); floor(-5, -5, 14, 14); floor(15, -5, 34, 14); floor(35, -5, 50, 14)
    put(c, 0, Y, 0, 'shaft', 'axis=x', '{Bracket:{Name:"create:wooden_bracket",Properties:{type:"shaft",facing:"north",axis_along_first:"true"}}}'); put(c, 1, Y, 0, 'cogwheel', 'axis=x'); put(c, 2, Y, 0, 'gearbox', 'axis=y'); do(c, f'setblock {X} {Y} {Z+1} oak_stairs 2'); do(c, f'setblock {X+1} {Y} {Z+1} chest 3')
    put(c, 2, Y, 1, 'fluid_pipe'); put(c, 3, Y, 1, 'mechanical_arm', 'ceiling=false', '{InteractionPoints:[{Pos:[I;-3,0,0],Mode:"TAKE"},{Pos:[I;0,0,2],Mode:"DEPOSIT"}]}'); put(c, 3, Y, 0, 'andesite_encased_shaft', 'axis=z'); do(c, f'setblock {X+3} {Y+1} {Z} torch 5')
    put(c, 0, Y, 3, 'track', 'shape=xo'); put(c, 9, Y, 12, 'track', 'shape=zo')
    put(c, 20, Y, -3, 'schematicannon'); put(c, 21, Y, -3, 'creative_crate'); do(c, f'summon armor_stand {X+4.5} {Y} {Z+4.5}')
    built(c); time.sleep(1)
    probe('use', 0, Y, 3, 'track', 'up', 0, -90); probe('again', 9, Y, 12, 'up', 0); probe('curves', 0, Y, 3)
    probe('capture', 0, Y, 0, 9, 3, 12)
    probe('cannon', 20, Y, -3, X+20, Y, Z, 0); probe('press', 20, Y, -3, 6)
    end = time.time() + 40; r = ''
    while time.time() < end:
        r = probe('cannonstate', 20, Y, -3, show=False)
        if 'finished' in r.lower(): break
        time.sleep(1)
    print(r); same('the cannon is done', 'finished' in r.lower(), True)
    time.sleep(2); r = probe('same', 0, Y, 0, 9, 3, 12, 20, 0, 0); same('the copy is the same', 'different 0' in r, True)
    same('with the bend', 'curves 1' in probe('curves', 20, Y, 3), True)
    # quarter turned
    probe('cannon', 20, Y, -3, X+48, Y, Z, 1); probe('press', 20, Y, -3, 6); time.sleep(12); print(probe('cannonstate', 20, Y, -3, show=False))
    same('turned: cogwheel', isb(48, Y, 1, 'create:cogwheel', 'axis=z'), True); same('turned: rail', isb(45, Y, 0, 'create:track', 'shape=zo'), True); probe('curves', 45, Y, 0)
    same('turned: targets of the arm', arm(47, 3), [(0, 0, -3), (-2, 0, 0)]); same('turned: bracket', bracket(48, 0), ('east', 'false'))
    # in a mirror
    def ENDS(x0, d): return [(i, j) for i in range(10) for j in range(13) if (i == 0 or j in (3, 12)) and any(isb(x0 + d*i, Y, j, 'create:track_turn', 'shape=' + s) for s in ('xo', 'zo'))]
    clear(); print_(X+48, Y, Z, 0, 2)
    same('mirrored: targets of the arm', arm(45, 1), [(3, 0, 0), (0, 0, 2)]); same('mirrored: bracket', bracket(48, 0), ('north', 'true'))
    same('mirrored: bend', ('curves 1' in probe('curves', 48, Y, 3), ENDS(48, -1)), (True, ENDS(0, 1)))
    clear(); print_(X+48, Y, Z, 1, 2); same('mirrored and turned: targets of the arm', arm(47, -3), [(0, 0, 3), (-2, 0, 0)])
    r = probe('awards'); same('all advancements are there', int(re.match(r'\d+', r)[0]) > 60 and 'noicon' not in r, True); probe('done')
elif part == 'newer':
    build(c); floor(-5, -5, 14, 14); floor(15, -5, 34, 14); floor(35, -5, 50, 14); put(c, 20, Y, -3, 'schematicannon'); put(c, 21, Y, -3, 'creative_crate'); built(c)
    # a file of 1.21
    import zipfile
    J = zipfile.ZipFile(os.path.join(R, '..', '_originals', 'create', 'create-1.21.1-6.0.10.jar')); B = 'assets/create/blockstates/'
    open(os.path.join(S, 'newids.txt'), 'w').write(' '.join(n[len(B):-5] for n in J.namelist() if n.startswith(B) and n.endswith('.json'))); r = probe('ids', show=False); same('every block of the original has something here, but the lectern', r.split(':')[1].strip(), 'lectern_controller')
    V = lambda *v: '{V:[' + ','.join(f'{float(i)}d' for i in v) + ']}'
    def bend(a, b, s, e, x, y, first): return f'{{Girder:0b,Primary:{int(first)}b,Material:"create:andesite",Positions:[{{Pos:[I;{a}]}},{{Pos:[I;{b}]}}],Starts:[{V(*s)},{V(*e)}],Axes:[{V(*x)},{V(*y)}],Normals:[{V(0,1,0)},{V(0,1,0)}]}}'
    P = ['{Name:"minecraft:air"}', '{Name:"minecraft:oak_log",Properties:{axis:"x"}}', '{Name:"minecraft:deepslate_bricks"}', '{Name:"create:cogwheel",Properties:{axis:"x",waterlogged:"false"}}', '{Name:"create:mechanical_arm",Properties:{ceiling:"false",waterlogged:"false"}}', '{Name:"create:track",Properties:{shape:"xo",turn:"true",waterlogged:"false"}}', '{Name:"create:track",Properties:{shape:"zo",turn:"true",waterlogged:"false"}}'] + ['{Name:"create:belt",Properties:{part:"%s",slope:"horizontal",facing:"east",casing:"false",waterlogged:"false"}}' % i for i in ('start', 'middle', 'end')]
    N = {(0,0): (1, ''), (1,0): (2, ''), (2,0): (3, '{id:"create:simple_kinetic",Bracket:{Name:"create:metal_bracket",Properties:{type:"cog",facing:"up",axis_along_first:"true"}}}'), (3,0): (4, '{id:"create:mechanical_arm",ScrollValue:1,InteractionPoints:[{Type:"create:depot",Pos:[I;2,0,0],Mode:"TAKE"}]}'),
         (0,2): (7, '{id:"create:belt",Length:3,Index:0,Casing:"NONE",Dye:"RED"}'), (1,2): (8, '{id:"create:belt",Casing:"ANDESITE",Dye:"RED"}'), (2,2): (9, '{id:"create:belt",Casing:"NONE",Dye:"RED"}'),
         (0,4): (5, '{id:"create:track",Connections:[' + bend('0,0,0', '9,0,9', (1,0,.5), (9.5,0,9), (1,0,0), (0,0,-1), True) + ']}'), (9,13): (6, '{id:"create:track",Connections:[' + bend('0,0,0', '-9,0,-9', (.5,0,0), (-8,0,-8.5), (0,0,-1), (1,0,0), False) + ']}')}
    open(os.path.join(S, 'newer.snbt'), 'w').write('{DataVersion:3955,size:[10,1,14],entities:[],palette:[' + ','.join(P) + '],blocks:[' + ','.join(f'{{pos:[{x},0,{z}],state:{i}{n and ",nbt:" + n}}}' for (x, z), (i, n) in N.items()) + ']}')
    clear(); same('a file of 1.21', probe('newer').strip(), 'blocks 9'); print_(X+38, Y, Z, 0, 0, 'newer.nbt')
    same('its blocks', (isb(38, Y, 0, 'minecraft:log', 'axis=x,variant=oak'), isb(39, Y, 0, 'minecraft:air'), isb(40, Y, 0, 'create:cogwheel', 'axis=x'), isb(39, Y, 2, 'create:belt'), isb(38, Y, 4, 'create:track_turn', 'shape=xo'), isb(47, Y, 13, 'create:track_turn', 'shape=zo')), (True, False, True, True, True, True))
    same('its settings', (arm(41, 0), bracket(40, 0), 'Casing:2b' in probe('tile', 39, Y, 2, show=False), 'Dye:14b' in probe('tile', 38, Y, 2, show=False), 'curves 1' in probe('curves', 38, Y, 4)), ([(2, 0, 0)], ('up', 'true'), True, True, True))
    # a valve handle turns a bearing by its angle
    build(c); put(c, -4, Y+1, 10, 'mechanical_bearing', 'facing=up', '{ScrollValue:2}'); put(c, -4, Y, 10, 'copper_valve_handle', 'facing=down', '{ScrollValue:30}'); do(c, f'setblock {X-4} {Y+2} {Z+10} slime'); do(c, f'setblock {X-3} {Y+2} {Z+10} slime'); built(c)
    print(probe('tile', -4, Y, 10, show=False)); probe('use', -4, Y, 10, '-', 'north'); time.sleep(3); r = probe('tile', -4, Y+1, 10); same('valve handle: 30 degrees', abs(float((re.search(r'Angle:(-?[\d.]+)f', r) or [0, 0])[1])) % 330, 30.0)
else:
    build(c); floor(-8, -8, 8, 8); built(c)
    k = 0
    while True:
        r = probe('sweep', 0, Y, 0, k, 40, show=False); m = re.match(r'items (\d+) placed (\d+) bad (\d+) ?(.*)', r, re.S)
        if not m: print('FAIL sweep', k, r[:600]); bad += 1; break
        bad += int(m[3]); print('FAIL' if int(m[3]) else 'ok  ', k, m[2], 'placed', m[4][:3000]); k += 40
        if k >= int(m[1]): break
if p.poll() is None: stop(p, c)
for n in (1, 2):
    f = os.path.join(R, 'run', f'server{LANE}{n}.log')
    if n == 1 or part == 'trains':
        l = open(f, encoding='utf8', errors='replace').read().splitlines()
        for i, x in enumerate(l):
            if re.search(r'Exception|Cannot|ERROR\]', x) and not re.search(r'reside in a jar|signature|FML\]: (Apache|Full|Trimmed|The binary)', x): print('log:', (l[i-1] + ' ' if x[:1] != '[' else '') + x[:220], *[y.strip()[:110] for y in l[i+1:i+14] if 'electrifiedded' in y][:3], sep='\n     ')
print('failed:', bad)
sys.exit(bool(bad))
