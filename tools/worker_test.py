"""0.14.0: deployer, sequenced assembly, sequenced gearshift, mechanical arm, creative crate. Uses the helpers and the world of kinetics_test.py; not at the same time with it."""
import ast, os, re, sys, time
__file__ = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'kinetics_test.py')
src = open(__file__, encoding='utf8').read()
exec(src[:src.index('\nbuild(c)\n')])
exec(compile(ast.Module([n for n in ast.parse(src).body[1:] if isinstance(n, ast.FunctionDef) and n.lineno > src[:src.index('\nbuild(c)\n')].count('\n')
                         or isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') in ('DIR',)], []), 'helpers', 'exec'))
X -= 80  # not further: 32 blocks around an entity have to be loaded
machines_end = time.time() + 30
def nbt(x, z, key, y=0):
    m = re.search(r'\b' + key + r':(-?[\d.]+)', data(x, Y+y, z)); return float(m[1]) if m else None

def hand(i='', n=1, m=0, extra=''): return '{' + (f'HeldItem:{{id:"{i}",Count:{n}b,Damage:{m}s}}' if i else '') + (',' if i and extra else '') + extra + '}'
def deployer(x, z, nbt, rpm=256):
    """looks south: works on z+2; shaft from the west"""
    put(c, x, Y, z, 'deployer', 'facing=south,axis_along_first=true', nbt); put(c, x-1, Y, z, 'creative_motor', 'facing=east', f'{{ScrollValue:{rpm}}}')
def over(x, z, i, n, h, hn=1, m=0, tag=''):
    """a depot with an item, a deployer above it"""
    put(c, x, Y, z, 'depot', 'default', f'{{HeldItem:{{Item:{{id:"{i}",Count:{n}b,Damage:0s{tag}}},Pos:0.5f,InDirection:0}}}}')
    put(c, x, Y+2, z, 'deployer', 'facing=down,axis_along_first=true', hand(h, hn, m)); put(c, x-1, Y+2, z, 'creative_motor', 'facing=east', '{ScrollValue:256}')
def step(id, n, total): return f',tag:{{SequencedAssembly:{{id:"{id}",step:{n},progress:{n/total}f}}}}'
def arm(x, z, pts, nbt='', rpm=256):
    p = ','.join(f'{{Pos:[I;{a},{b},{d}],Mode:"{m}"}}' for a, b, d, m in pts)
    put(c, x, Y, z, 'mechanical_arm', 'ceiling=false', f'{{InteractionPoints:[{p}]{nbt}}}'); put(c, x, Y, z-1, 'cogwheel', 'axis=y'); put(c, x, Y-1, z-1, 'creative_motor', 'facing=up', f'{{ScrollValue:{rpm}}}')
def on_depot(x, z, i, n): put(c, x, Y, z, 'depot', 'default', f'{{HeldItem:{{Item:{{id:"minecraft:{i}",Count:{n}b,Damage:0s}},Pos:0.5f,InDirection:0}}}}')
D_, O_, S_, A_, B_ = 0, 8, 16, 24, 34
IDS = ('sequenced_assembly/precision_mechanism', 'sequenced_assembly/sturdy_sheet')
build(c)
do(c, f'fill {X-4} {Y-1} {Z-3} {X+48} {Y-1} {Z+44} stone')
do(c, f'fill {X-4} {Y} {Z-3} {X+48} {Y+6} {Z+44} air')
deployer(0, D_, hand('minecraft:brick_block', 8))
deployer(4, D_, hand('minecraft:diamond_pickaxe', extra='Mode:"PUNCH"')); do(c, f'setblock {X+4} {Y} {Z+D_+2} stone')
deployer(8, D_, hand('minecraft:bucket')); do(c, f'fill {X+7} {Y} {Z+D_+1} {X+9} {Y} {Z+D_+3} glass'); do(c, f'setblock {X+8} {Y} {Z+D_+1} air'); do(c, f'setblock {X+8} {Y} {Z+D_+2} lava')
deployer(12, D_, hand('minecraft:shears')); do(c, f'summon sheep {X+12.5} {Y} {Z+D_+2.5} {{NoAI:1b,Color:4b,Silent:1b}}')
deployer(16, D_, hand('minecraft:diamond_sword', extra='Mode:"PUNCH"')); do(c, f'summon cow {X+16.5} {Y} {Z+D_+2.5} {{NoAI:1b,Silent:1b}}')
deployer(20, D_, hand(), 16); do(c, f'setblock {X+20} {Y} {Z+D_+2} lever 5')
deployer(24, D_, hand('minecraft:brick_block', 8)); do(c, f'setblock {X+24} {Y+1} {Z+D_} redstone_block')
deployer(28, D_, hand('minecraft:dye', 9, 15)); do(c, f'setblock {X+28} {Y-1} {Z+D_+2} farmland 7'); do(c, f'setblock {X+28} {Y} {Z+D_+2} wheat 0')
deployer(32, D_, hand('minecraft:iron_ingot', 3)); do(c, f'setblock {X+32} {Y} {Z+D_+2} chest'); 
over(0, O_, 'create:golden_sheet', 3, 'create:cogwheel', 5)
over(4, O_, 'create:incomplete_precision_mechanism', 1, 'minecraft:iron_nugget', 5, tag=step('ID', 14, 15))
over(8, O_, 'create:incomplete_precision_mechanism', 1, 'create:cogwheel', 5, tag=step('ID', 1, 15))
over(12, O_, 'minecraft:log', 2, 'create:andesite_alloy', 5)
put(c, 16, Y, O_, 'depot', 'default', '{HeldItem:{Item:{id:"create:powdered_obsidian",Count:1b,Damage:0s},Pos:0.5f,InDirection:0}}'); put(c, 16, Y+2, O_, 'spout', 'default', '{ProcessingTicks:-1,Tank:{FluidName:"lava",Amount:1000}}')
put(c, 20, Y, O_, 'depot', 'default', '{HeldItem:{Item:{id:"create:unprocessed_obsidian_sheet",Count:1b,Damage:0s' + step('OB', 13, 15) + '},Pos:0.5f,InDirection:0}}'); put(c, 20, Y+2, O_, 'mechanical_press', 'facing=east'); fast(19, Y+2, O_, 'east')
belt(24, Y, O_, 'east', 6, rpm=-64); put(c, 30, Y, O_, 'depot'); put(c, 27, Y+2, O_, 'deployer', 'facing=down,axis_along_first=true', hand('create:cogwheel', 9)); fast(26, Y+2, O_, 'east'); item(24, Y+1.1, O_, 'create:golden_sheet', 3)
def seq(x, z, l, rpm=16):
    put(c, x-1, Y, z, 'creative_motor', 'facing=east', f'{{ScrollValue:{rpm}}}'); shaft(x+1, z)
    put(c, x, Y, z, 'sequenced_gearshift', 'axis=x,vertical=false', '{Instructions:[' + ','.join(f'{{Type:"{t}",Modifier:"{m}",Value:{v}}}' for t, m, v in l) + ']}')
seq(0, S_, [('TURN_ANGLE', 'BACK_FAST', 360), ('AWAIT', 'FORWARD', 0), ('TURN_ANGLE', 'FORWARD', 270), ('DELAY', 'FORWARD', 600), ('END', 'FORWARD', 0)])
seq(6, S_, [('TURN_ANGLE', 'FORWARD', 45), ('END', 'FORWARD', 0)])
put(c, 12, Y+2, S_, 'creative_crate', 'default', '{Filter:{id:"minecraft:apple",Count:1b,Damage:0s}}'); put(c, 12, Y+1, S_, 'chute'); chest(12, Y, S_)
# arms
on_depot(-2, A_, 'apple', 5); put(c, 2, Y, A_, 'depot'); arm(0, A_, [(-2, 0, 0, 'TAKE'), (2, 0, 0, 'DEPOSIT')])
on_depot(8, A_, 'coal', 6); put(c, 12, Y, A_, 'depot'); put(c, 10, Y, A_+2, 'depot'); arm(10, A_, [(-2, 0, 0, 'TAKE'), (2, 0, 0, 'DEPOSIT'), (0, 0, 2, 'DEPOSIT')])
on_depot(18, A_, 'apple', 5); put(c, 22, Y, A_, 'depot'); arm(20, A_, [(-2, 0, 0, 'TAKE'), (2, 0, 0, 'DEPOSIT')]); do(c, f'setblock {X+20} {Y+1} {Z+A_} redstone_block')
on_depot(28, A_, 'coal', 3); put(c, 32, Y, A_, 'blaze_burner', 'blaze=smouldering'); arm(30, A_, [(-2, 0, 0, 'TAKE'), (2, 0, 0, 'DEPOSIT')])
belt(-2, Y, B_, 'east', 6, rpm=-16); item(-2, Y+1.1, B_, 'bread', 1); put(c, 0, Y, B_+4, 'depot'); arm(0, B_+2, [(0, 0, -2, 'TAKE'), (0, 0, 2, 'DEPOSIT')])
on_depot(8, B_, 'cobblestone', 4); put(c, 12, Y, B_, 'millstone'); fast(12, Y-1, B_, 'up'); arm(10, B_, [(-2, 0, 0, 'TAKE'), (2, 0, 0, 'DEPOSIT')])
do(c, f'setblock {X+18} {Y} {Z+B_} jukebox'); on_depot(22, B_, 'record_13', 1); arm(20, B_, [(-2, 0, 0, 'DEPOSIT'), (2, 0, 0, 'TAKE')])
queue = [q.replace('"ID"', '"%s"' % IDS[0]).replace('"OB"', '"%s"' % IDS[1]) for q in queue]
built(c)

def tank(x, z, y=0): m = re.search(r'Amount:(\d+)', data(x, Y+y, z)); return int(m[1]) if m else None
eventually('deployer places a block', lambda: block(0, Y, D_+2, 'brick_block'), True); same('one is gone', count('brick_block', 0, Y, D_), 7)
eventually('mines a stone', lambda: block(4, Y, D_+2, 'air'), True); eventually('keeps the cobblestone', lambda: count('cobblestone', 4, Y, D_), 1)
seen = set(); end = time.time() + 8  # takes it and pours it out again, in turn
while len(seen) < 2 and time.time() < end: seen.add(count('lava_bucket', 8, Y, D_))
same('bucket takes lava and pours it out', seen, {0, 1})
eventually('shears a sheep', lambda: count('wool', 12, Y, D_) > 0, True); same('no wool on the ground', dropped('wool', 12, Y, D_+2, 2), False)
eventually('kills a cow', lambda: count('beef', 16, Y, D_) > 0, True)
seen = set(); end = time.time() + 5
while len(seen) < 2 and time.time() < end: seen.add(block(20, Y, D_+2, 'lever 13'))
same('switches a lever on and off', seen, {True, False})
same('signal locks it', block(24, Y, D_+2, 'air'), True)
eventually('bone meal on wheat', lambda: block(28, Y, D_+2, 'wheat 7'), True)
same('chest opened, nothing lost', count('iron_ingot', 32, Y, D_), 3)
INC = 'create:incomplete_precision_mechanism'
eventually('assembly: first step', lambda: INC in data(0, Y, O_) and 'step:1' in data(0, Y, O_), True)
eventually('all three sheets', lambda: count('create:cogwheel', 0, Y+2, O_), 2)
eventually('assembly: last step', lambda: INC in data(4, Y, O_) or count('iron_nugget', 4, Y+2, O_) == 5, False); print('   made', re.findall(r'id:"([^"]+)"', data(4, Y, O_)))
same('wrong step: left alone', (INC in data(8, Y, O_), count('create:cogwheel', 8, Y+2, O_)), (True, 5))
eventually('casing out of a log', lambda: data(12, Y, O_).count('andesite_casing') > 0, True)
eventually('spout as a step', lambda: ('step:1' in data(16, Y, O_), tank(16, O_, 2)), (True, 500))
eventually('press: two steps', lambda: 'create:sturdy_sheet' in data(20, Y, O_), True)
eventually('deployer over a belt', lambda: count('create:cogwheel', 27, Y+2, O_), 6)
eventually('creative crate', lambda: count('apple', 12, Y, S_) > 64, True)
check(c, 'sequencer idle', (1, Y, S_), 0); same('comparator 0', nbt(0, S_, 'InstructionIndex'), -1)
def pulse(x): c(f'setblock {X+x} {Y+1} {Z+S_} redstone_block'); time.sleep(.2); c(f'setblock {X+x} {Y+1} {Z+S_} air'); time.sleep(.2)
pulse(0); check(c, 'turns back, twice as fast', (1, Y, S_), -32)
eventually('waits for a signal', lambda: (nbt(0, S_, 'InstructionIndex'), speed(c, 1, Y, S_)), (1, 0)); pulse(0); check(c, 'forward', (1, Y, S_), 16)
eventually('then a pause', lambda: (nbt(0, S_, 'InstructionIndex'), speed(c, 1, Y, S_)), (3, 0))
c(f'setblock {X-1} {Y} {Z+S_} air'); eventually('no drive: over', lambda: nbt(0, S_, 'InstructionIndex'), -1)
pulse(6); eventually('45 degrees and done', lambda: (nbt(6, S_, 'InstructionIndex'), speed(c, 7, Y, S_)), (-1, 0))
eventually('arm: depot to depot', lambda: (count('apple', -2, Y, A_), count('apple', 2, Y, A_)), (0, 5))
eventually('arm: nothing lost at two outputs', lambda: count('coal', 12, Y, A_) + count('coal', 10, Y, A_+2), 6)
same('signal stops the arm', count('apple', 18, Y, A_), 5)
eventually('arm feeds the burner', lambda: (nbt(32, A_, 'burnTimeRemaining') or 0) > 0, True)
eventually('arm takes from a belt', lambda: count('bread', 0, Y, B_+4), 1)
eventually('arm fills a millstone', lambda: count('gravel', 12, Y, B_) > 0, True)
eventually('arm puts on a record', lambda: block(18, Y, B_, 'jukebox 1'), True); eventually('and dances', lambda: 'DANCING' in data(20, Y, B_), True)
stop(p, c)
p, c = start(2); time.sleep(1); machines_end = time.time() + 20
eventually('reload: arm dances', lambda: 'DANCING' in data(20, Y, B_), True); same('reload: points', data(10, Y, A_).count('Mode:"'), 3)
same('reload: deployer keeps its hand', count('brick_block', 24, Y, D_), 8)
stop(p, c)
for n in (1, 2):
    log = open(os.path.join(R, 'run', f'server{LANE}{n}.log'), encoding='utf8', errors='replace').read()
    print([l[-300:] for l in log.splitlines() if 'sequenced_assembly' in l or 'Exception' in l][:8])
print('failed:', bad); sys.exit(bad > 0)
