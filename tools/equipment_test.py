"""0.15.0: backtank, diving gear, potato cannon shots, copycats. Same helpers as decor_test.py"""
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
build(c)
do(c, f'fill {X-3} {Y-1} {Z-3} {X+20} {Y-1} {Z+18} stone')
put(c, 0, Y, 0, 'copper_backtank', 'facing=north'); put(c, 0, Y+1, 0, 'creative_motor', 'facing=down', '{ScrollValue:256}')
# a zombie under water, with air
do(c, f'fill {X+3} {Y} {Z-1} {X+5} {Y+3} {Z+1} glass'); do(c, f'fill {X+4} {Y} {Z} {X+4} {Y+2} {Z} water')
do(c, f'summon zombie {X+4.5} {Y+.1} {Z+.5} {{NoAI:1b,CustomName:"diver",PersistenceRequired:1b,ArmorItems:[{{id:"create:copper_diving_boots",Count:1b}},{{}},{{id:"create:copper_backtank",Count:1b,tag:{{Air:500}}}},{{id:"create:copper_diving_helmet",Count:1b}}]}}')
do(c, f'setblock {X+8} {Y} {Z} farmland 7'); do(c, f'summon create:potato_projectile {X+8.5} {Y+3} {Z+.5} {{Item:{{id:"minecraft:potato",Count:1b}},Motion:[0.0,-0.5,0.0]}}')
do(c, f'summon create:potato_projectile {X+11.5} {Y+3} {Z+.5} {{Item:{{id:"minecraft:pumpkin",Count:1b}},Motion:[0.0,-0.5,0.0]}}')
do(c, f'summon cow {X+14.5} {Y} {Z+.5} {{NoAI:1b,CustomName:"target"}}'); do(c, f'summon create:potato_projectile {X+14.5} {Y+4} {Z+.5} {{Item:{{id:"minecraft:cake",Count:1b}},Motion:[0.0,-0.5,0.0]}}')
put(c, 0, Y, 5, 'copycat_panel', 'facing=up'); put(c, 0, Y+2, 5, 'deployer', 'facing=down,axis_along_first=true', '{HeldItem:{id:"minecraft:planks",Count:3b,Damage:2s}}'); put(c, 1, Y+2, 5, 'creative_motor', 'facing=west', '{ScrollValue:64}')
put(c, 4, Y, 5, 'copycat_step', 'facing=east,top=true', '{Material:{Name:"minecraft:glowstone"},Item:{id:"minecraft:glowstone",Count:1b,Damage:0s}}')
built(c)
eventually('air goes into the tank', lambda: (nbt(0, 0, 'Air') or 0) > 5, True)
def cow(): m = re.search(r'Health:([\d.]+)', c('entitydata @e[type=cow,name=target] {}')); return float(m[1]) if m else None
eventually('the cake hits the cow', cow, 2.0)
eventually('a potato is planted', lambda: isb(8, 0, 'minecraft:potatoes', y=1), True)
eventually('the pumpkin lands', lambda: isb(11, 0, 'minecraft:pumpkin'), True)
def tank(): m = re.search(r'Air:(\d+)[^0-9s]', c('entitydata @e[type=zombie,name=diver] {}').split('ArmorItems')[-1]); return int(m[1]) if m else None
eventually('the diver breathes from the tank', lambda: 0 < (tank() or 0) < 499, True)
eventually('the panel is dressed', lambda: 'planks' in data(0, Y, 5), True)
c('gamerule doTileDrops true'); do(c, f'setblock {X+4} {Y} {Z+5} air 0 destroy')
eventually('the dress of the step falls', lambda: found(c(f'testfor @e[type=item,x={X+4},y={Y},z={Z+5},r=4] {{Item:{{id:"minecraft:glowstone"}}}}')), True)
do(c, f'setblock {X} {Y+1} {Z} air'); a = nbt(0, 0, 'Air'); do(c, f'setblock {X} {Y} {Z} air 0 destroy')
eventually('the tank falls with its air', lambda: found(c(f'testfor @e[type=item,x={X},y={Y},z={Z},r=4] {{Item:{{id:"create:copper_backtank",tag:{{Air:{a}}}}}}}')), True)
stop(p, c)
log = open(os.path.join(R, 'run', f'server{LANE}1.log'), encoding='utf8', errors='replace').read()
print([l[-190:] for l in log.splitlines() if '[create] recipes:' in l or 'cascading' in l.lower() and 'create' in l.lower()][:6])
print('failed:', bad)
sys.exit(bool(bad))
