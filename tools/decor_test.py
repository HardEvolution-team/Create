"""0.12.0: vaults, seats, sliding doors, block cutting in the saw, copper, deposits. Uses the helpers and the world of kinetics_test.py; not at the same time with it."""
import ast, os, re, sys, time
__file__ = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'kinetics_test.py')
src = open(__file__, encoding='utf8').read()
exec(src[:src.index('\nbuild(c)\n')])
exec(compile(ast.Module([n for n in ast.parse(src).body[1:] if isinstance(n, ast.FunctionDef) and n.lineno > src[:src.index('\nbuild(c)\n')].count('\n')
                         or isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') in ('DIR',)], []), 'helpers', 'exec'))
X -= 50
machines_end = time.time() + 30
def isb(x, z, b, st='', y=0): return 'uccessfully' in c(f'testforblock {X+x} {Y+y} {Z+z} {b} {st}'.strip())
def nbt(x, z, key, y=0):
    m = re.search(r'\b' + key + r':(-?\d+)', data(x, Y+y, z)); return int(m[1]) if m else None
V_, D_, S_, W_ = 0, 6, 10, 14
build(c)
do(c, f'fill {X-3} {Y-1} {Z-3} {X+16} {Y-1} {Z+18} stone')
for x in range(2):
    for y in range(2):
        for z in range(4): put(c, x, Y+y, V_+z, 'item_vault', 'axis=z,large=false', '{Uninitialized:1b}')
put(c, 5, Y, V_, 'item_vault', 'axis=x,large=false', '{Uninitialized:1b}')
chest(5, Y+2, V_, ('coal', 64), ('apple', 5)); put(c, 5, Y+1, V_, 'chute')
for h, k in ((0, 'lower'), (1, 'upper')): put(c, 0, Y+h, D_, 'andesite_door', f'facing=north,half={k},hinge=left,open=false,powered=false')
put(c, 3, Y, S_, 'red_seat'); do(c, f'summon pig {X+3.5} {Y+1.2} {Z+S_+.5} {{NoAI:0b}}')
put(c, 0, Y, W_, 'mechanical_saw', 'facing=up,axis_along_first=true', '{Filter:{id:"create:cut_granite_bricks",Count:1b,Damage:0s}}')
put(c, 1, Y, W_, 'creative_motor', 'facing=west', '{ScrollValue:128}')
built(c)
eventually('vault 2x2x4 is one', lambda: (nbt(0, V_, 'Size'), nbt(0, V_, 'Length')), (2, 4))
eventually('chute fills a vault', lambda: 'coal' in data(5, Y, V_) and 'apple' in data(5, Y, V_), True)
do(c, f'setblock {X+1} {Y} {Z+V_+2} air'); time.sleep(1)
same('a broken vault: the whole half stays', (nbt(0, V_, 'Size'), nbt(0, V_, 'Length')), (2, 2))
do(c, f'setblock {X+1} {Y} {Z+D_} redstone_block')
eventually('a signal opens the door', lambda: isb(0, D_, 'create:andesite_door', 'facing=north,half=lower,hinge=left,open=true,powered=false'), True)
eventually('a pig sits down', lambda: 'archaiclib' in c(f'testfor @e[type=archaiclib:seat,x={X+3},y={Y},z={Z+S_},r=2]'), True)
item(0, Y+1.1, W_, 'stone', 4, 1)
eventually('the saw cuts blocks', lambda: found(c(f'testfor @e[type=item,x={X},y={Y},z={Z+W_},r=5] {{Item:{{id:"create:cut_granite_bricks"}}}}')), True)
stop(p, c)
log = open(os.path.join(R, 'run', f'server{LANE}1.log'), encoding='utf8', errors='replace').read()
print([l[-190:] for l in log.splitlines() if '[create] recipes:' in l or 'cascading' in l.lower() and 'create' in l.lower()][:6])
print('failed:', bad)
sys.exit(bool(bad))
