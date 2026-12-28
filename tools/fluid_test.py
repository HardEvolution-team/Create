"""0.11.0: pipes, pump, valve, smart pipe, open ends, tanks, spout, item drain, hose pulley. Uses the helpers and the world of kinetics_test.py; not at the same time with it."""
import ast, os, re, sys, time
__file__ = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'kinetics_test.py')
src = open(__file__, encoding='utf8').read()
exec(src[:src.index('\nbuild(c)\n')])
exec(compile(ast.Module([n for n in ast.parse(src).body[1:] if isinstance(n, ast.FunctionDef) and n.lineno > src[:src.index('\nbuild(c)\n')].count('\n')
                         or isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') in ('DIR',)], []), 'helpers', 'exec'))
X -= 10
machines_end = time.time() + 30
def van(x, z, b, y=0, st='0'): do(c, f'setblock {X+x} {Y+y} {Z+z} {b} {st}')
def tank(x, z, f='', n=0, y=0, kind='fluid_tank'): put(c, x, Y+y, z, kind, 'default', '{Uninitialized:1b,Window:1b' + (f',TankContent:{{FluidName:"{f}",Amount:{n}}}' if f else '') + '}')
def pump(x, z, to='east', rpm=256): put(c, x, Y, z, 'mechanical_pump', f'facing={to}'); put(c, x, Y, z+1, 'cogwheel', 'axis=x'); put(c, x-1, Y, z+1, 'creative_motor', 'facing=east', f'{{ScrollValue:{rpm}}}')
def pipes(z, *xs): [put(c, x, Y, z, 'fluid_pipe') for x in xs]
def amt(x, z, y=0):
    r = data(x, Y+y, z); m = re.search(r'Amount:(\d+)', r); return int(m[1]) if m else 0
def isb(x, z, b, y=0): return 'uccessfully' in c(f'testforblock {X+x} {Y+y} {Z+z} {b}')

build(c)
rows = [i * 4 - 20 for i in range(12)]
P_, S_, V_, I_, O_, C_, G_, N_, D_, H_, F_, T_ = rows
do(c, f'fill {X-3} {Y-5} {Z-24} {X+16} {Y-1} {Z+28} stone')
# tank to tank, and one pump that shares between two
tank(0, P_, 'water', 8000); pipes(P_, 1, 3); pump(2, P_); tank(4, P_)
tank(8, P_, 'lava', 8000); pump(9, P_); pipes(P_, 10); [put(c, 10, Y, P_+d, 'fluid_pipe') for d in (-1, 1)]; tank(11, P_-1); tank(11, P_+1)
# smart pipe: other fluid, own fluid
for x, f in ((0, 'lava'), (8, 'water')): tank(x, S_, 'water', 4000); put(c, x+1, Y, S_, 'smart_fluid_pipe', 'face=floor,facing=east', f'{{Filter:{{id:"minecraft:{f}_bucket",Count:1b,Damage:0s}}}}'); pump(x+2, S_); tank(x+3, S_)
# valve: facing up, shaft along z, pipe along x
for x, v in ((0, -128), (8, 128)): tank(x, V_, 'water', 4000); put(c, x+1, Y, V_, 'fluid_valve', 'facing=up,axis_along_first=false'); put(c, x+1, Y, V_-1, 'creative_motor', 'facing=south', f'{{ScrollValue:{v}}}'); pump(x+2, V_); tank(x+3, V_)
# open ends: out of a source, into the open; two waters come back
van(0, I_, 'lava'); pipes(I_, 1); pump(2, I_); tank(3, I_)
for x, z in ((8, 0), (7, 0), (8, 1), (7, 1)): van(x, I_+z, 'water', -1)
put(c, 8, Y, I_, 'encased_fluid_pipe', 'default', '{Sides:33b}'); pump(9, I_); tank(10, I_)
tank(0, O_, 'water', 3000); pump(1, O_); pipes(O_, 2)
for d in (-1, 1): van(3, O_+d, 'stone')
van(4, O_, 'stone')
# water and lava meet
tank(8, O_, 'water', 4000); pump(9, O_); pipes(O_, 10); pump(11, O_, 'west'); tank(12, O_, 'lava', 4000); tank(10, O_-1)
# tanks that join: 2x2x2 out of 8, 3x3x1, different fluids
for i in range(8): tank(i & 1, C_ + (i >> 1 & 1), 'water', 1000, i >> 2)
for i in range(9): tank(4 + i % 3, C_ - 1 + i // 3, 'water' if i == 4 else '', 5000 if i == 4 else 0)
tank(10, C_, 'water', 1000); tank(10, C_, 'lava', 1000, 1)
# spout: recipe, bottle, bucket, too little, wrong
def spout(x, z, f, n, i, k=1): put(c, x, Y, z, 'depot', 'default', f'{{HeldItem:{{Item:{{id:"minecraft:{i}",Count:{k}b,Damage:0s}},Pos:0.5f,InDirection:0}}}}'); put(c, x, Y+2, z, 'spout', 'default', f'{{ProcessingTicks:-1,Tank:{{FluidName:"{f}",Amount:{n}}}}}')
spout(0, G_, 'water', 1000, 'dirt'); spout(2, G_, 'water', 1000, 'glass_bottle', 3); spout(4, G_, 'lava', 1000, 'bucket'); spout(6, G_, 'water', 200, 'dirt'); spout(8, G_, 'lava', 500, 'dirt'); spout(10, G_, 'milk', 500, 'bread')
# item drain at the end of a belt, another depot behind it; full one waits
for x, n in ((0, 0), (8, 1000)):
    belt(x, Y, N_, 'east', 3, rpm=-64); put(c, x+3, Y, N_, 'item_drain', 'default', f'{{Tank:{{FluidName:"water",Amount:{n}}}}}'); put(c, x+4, Y, N_, 'depot'); item(x, Y+1.1, N_, 'water_bucket', 1)
# hose pulley: empties a pool of 9, fills another
for x in (0, 9): do(c, f'fill {X+x-1} {Y-2} {Z+D_-1} {X+x+1} {Y-2} {Z+D_+1} ' + ('water' if x == 0 else 'air'))
do(c, f'fill {X-1} {Y-1} {Z+D_-1} {X+1} {Y-1} {Z+D_+1} air'); do(c, f'fill {X+8} {Y-1} {Z+D_-1} {X+10} {Y-1} {Z+D_+1} air')
# facing south: pipe to the east, shaft to the west
put(c, 0, Y, D_, 'hose_pulley', 'facing=south', '{Offset:2.0f}'); pump(1, D_); [tank(2, D_, y=i) for i in (0, 1)]
put(c, 9, Y, D_, 'hose_pulley', 'facing=south', '{Offset:2.0f}'); pump(10, D_, 'west'); [tank(11, D_, 'water', 8000, i) for i in (0, 1)]
# hose that comes down by itself: the motor turns it
put(c, 5, Y+2, H_, 'hose_pulley', 'facing=south'); put(c, 4, Y+2, H_, 'creative_motor', 'facing=east', '{ScrollValue:256}'); put(c, 9, Y+2, H_, 'hose_pulley', 'facing=south'); put(c, 8, Y+2, H_, 'creative_motor', 'facing=east', '{ScrollValue:-256}')
# creative tank, a pump that turns the other way, an encased and a glass pipe
tank(0, F_, 'water', 8000, kind='creative_fluid_tank'); put(c, 1, Y, F_, 'glass_fluid_pipe', 'axis=x'); pump(2, F_, rpm=-256); put(c, 3, Y, F_, 'encased_fluid_pipe', 'default', '{Sides:48b}'); tank(4, F_)
# too far: 20 pipes
tank(-2, T_, 'water', 4000); pump(-1, T_); pipes(T_, *range(0, 16)); [put(c, 15, Y, T_-i, 'fluid_pipe') for i in range(1, 5)]; tank(15, T_-5)
built(c)

eventually('pump: all over', lambda: (amt(0, P_), amt(4, P_)), (0, 8000))
eventually('pump: shared', lambda: (amt(8, P_), amt(11, P_-1) + amt(11, P_+1)), (0, 8000)); same('evenly', abs(amt(11, P_-1) - amt(11, P_+1)) < 300, True)
eventually('smart pipe: own fluid', lambda: amt(11, S_), 4000); same('smart pipe: another', (amt(0, S_), amt(3, S_)), (4000, 0))
eventually('valve open', lambda: amt(11, V_), 4000); same('valve closed', (amt(0, V_), amt(3, V_)), (4000, 0))
eventually('out of the world', lambda: (amt(3, I_), isb(0, I_, 'air')), (1000, True))
eventually('endless water', lambda: amt(10, I_) > 4000 and isb(8, I_, 'water', -1), True)
eventually('into the world', lambda: isb(3, O_, 'water') or isb(3, O_, 'flowing_water'), True); time.sleep(.5); same('one bucket', 1000 <= amt(0, O_) <= 2000, True)
eventually('water and lava', lambda: isb(10, O_, 'cobblestone'), True)
eventually('2x2x2', lambda: (amt(0, C_), 'Size:2' in data(0, Y, C_), 'Height:2' in data(0, Y, C_), 'Controller' in data(1, Y+1, C_+1)), (8000, True, True, True))
eventually('3x3', lambda: (amt(4, C_-1), 'Size:3' in data(4, Y, C_-1)), (5000, True))
same('not with another fluid', 'Controller' in data(10, Y+1, C_), False)
do(c, f'setblock {X+1} {Y+1} {Z+C_+1} air'); eventually('a corner less: 2x2x1 below', lambda: ('Height:1' in data(0, Y, C_), 'Size:2' in data(0, Y, C_)), (True, True))
eventually('nothing else lost', lambda: sum(amt(i & 1, C_ + (i >> 1 & 1), i >> 2) for i in range(7)), 8000)
def lies(x, z): m = re.search(r'HeldItem:\{.*?id:"(\w+:\w+)"', data(x, Y, z)); return m and m[1].split(':')[1]
eventually('spout: recipe', lambda: (lies(0, G_), amt(0, G_, 2)), ('grass', 500)); eventually('spout: bottles', lambda: amt(2, G_, 2), 250)
eventually('spout: bucket', lambda: (lies(4, G_), amt(4, G_, 2)), ('lava_bucket', 0)); eventually('spout: sweet roll', lambda: lies(10, G_), 'sweet_roll')
same('spout: too little', (lies(6, G_), amt(6, G_, 2)), ('dirt', 200)); same('spout: wrong fluid', (lies(8, G_), amt(8, G_, 2)), ('dirt', 500))
eventually('drain', lambda: (amt(3, N_), lies(4, N_)), (1000, 'bucket')); same('drain full', (amt(11, N_), lies(11, N_)), (1000, 'water_bucket'))
eventually('hose: pool empty', lambda: [isb(x, D_+z, 'air', -2) for x in (-1, 0, 1) for z in (-1, 0, 1)], [True] * 9); eventually('hose: nine buckets', lambda: amt(2, D_) , 9000)
eventually('hose: other pool full', lambda: all(isb(9+x, D_+z, 'water 0', -2) or isb(9+x, D_+z, 'flowing_water 0', -2) for x in (-1, 0, 1) for z in (-1, 0, 1)), True)
def off(x): return float(re.search(r'Offset:([\d.E-]+)f', data(x, Y+2, H_))[1])
eventually('hose down to the floor', lambda: off(5), 2.0); same('hose up', off(9), 0.0)
eventually('creative, glass, casing', lambda: (amt(4, F_), amt(0, F_)), (8000, 8000))
same('out of reach', amt(15, T_-5), 0)
stop(p, c)
p, c = start(2); time.sleep(1); machines_end = time.time() + 20
same('reload', (amt(4, P_), amt(4, C_-1), 'Size:3' in data(4, Y, C_-1), amt(4, F_)), (8000, 5000, True, 8000))
do(c, f'setblock {X+4} {Y} {Z+F_} air'); tank(4, F_); eventually('flows after a reload', lambda: amt(4, F_), 8000)
stop(p, c)
print('failed:', bad)
