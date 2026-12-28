"""0.13.0: boiler, steam engine, whistle, flywheel, turntable, mechanical crafters. Uses the helpers and the world of kinetics_test.py; not at the same time with it."""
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
def boiler(x, z, h, below, eng, water=True):
    """a tank 2x2, fed by a pump out of an endless tank; engines on the east side push shafts along z"""
    for i in range(4):
        do(c, f'setblock {X+x+(i&1)} {Y} {Z+z+(i>>1)} {below}')
        for y in range(h): put(c, x+(i&1), Y+1+y, z+(i>>1), 'fluid_tank', 'default', '{Uninitialized:1b}')
    if water:
        put(c, x-2, Y+1, z, 'creative_fluid_tank', 'default', '{Uninitialized:1b,TankContent:{FluidName:"water",Amount:8000}}')
        put(c, x-1, Y+1, z, 'mechanical_pump', 'facing=east'); put(c, x-1, Y+1, z+1, 'cogwheel', 'axis=x'); put(c, x-2, Y+1, z+1, 'creative_motor', 'facing=east', '{ScrollValue:256}')
    for i in range(eng):
        ez, ey = z+(i&1), Y+1+(i>>1)
        put(c, x+2, ey, ez, 'steam_engine', 'face=wall,facing=east'); put(c, x+4, ey, ez, 'shaft', 'axis=z')
BURN = 'create:blaze_burner blaze=kindled replace {fuelLevel:1,burnTimeRemaining:100000}'
A_, P_, C_, W_, T_, G_, V_ = 0, 6, 12, 18, 24, 30, 36
build(c)
do(c, f'fill {X-4} {Y-1} {Z-3} {X+20} {Y-1} {Z+44} stone')
boiler(0, A_, 2, BURN, 1); put(c, 4, Y+1, A_-1, 'flywheel', 'axis=z'); put(c, 4, Y+1, A_-2, 'shaft', 'axis=z')
boiler(12, A_, 1, BURN, 2)                        # 4 blocks: level 1, two engines share it
boiler(0, P_, 2, 'magma', 1)
boiler(12, P_, 2, BURN, 1, water=False)
boiler(0, W_, 2, BURN, 0); put(c, 0, Y+3, W_, 'steam_whistle', 'facing=north,wall=false')
put(c, 0, Y+4, W_, 'steam_whistle_extension', 'shape=double,size=medium'); put(c, 0, Y+5, W_, 'steam_whistle_extension', 'shape=single,size=medium')
put(c, 0, Y+1, T_, 'turntable'); put(c, 0, Y, T_, 'creative_motor', 'facing=up', '{ScrollValue:16}')
do(c, f'summon armor_stand {X+.5} {Y+1.6} {Z+T_+.5} {{CustomName:"spin"}}'); item(0, Y+1.6, T_, 'apple', 1)
def crafter(x, y, z, p, i='', m=0): put(c, x, Y+y, z, 'mechanical_crafter', f'facing=south,pointing={p}', f'{{Inventory:{{Size:1,Items:[{{Slot:0,id:"{i}",Count:1b,Damage:{m}s}}]}}}}' if i else '')
def drive(x, y, z, rpm=128): put(c, x, Y+y, z, 'cogwheel', 'axis=z'); put(c, x, Y+y, z-1, 'creative_motor', 'facing=south', f'{{ScrollValue:{rpm}}}')
# torches: coal above a stick; upside down it is no recipe
for x, (a, b) in ((0, ('coal', 'stick')), (4, ('stick', 'coal'))):
    chest(x, Y, G_); crafter(x, 1, G_, 'down', 'minecraft:'+b); crafter(x, 2, G_, 'down', 'minecraft:'+a); drive(x+1, 1, G_)
# a crushing wheel out of 21 crafters
chest(12, Y, G_)
A, P, S = 'create:andesite_alloy', 'minecraft:planks', 'minecraft:stone'
for r, line in enumerate((' AAA ', 'AAPAA', 'APSPA', 'AAPAA', ' AAA ')):
    for k, ch in enumerate(line):
        if ch != ' ': crafter(10+k, 5-r, G_, 'down' if k == 2 else 'right' if k < 2 else 'left', {'A': A, 'P': P, 'S': S}[ch])
drive(15, 3, G_)
# connected slots are filled from one place
for x in (0, 1): crafter(x, 1, V_, 'down')
built(c)

eventually('boiler sees engine and heat', lambda: (nbt(0, A_, 'Engines', 1), nbt(0, A_, 'ActiveHeat', 1)), (1, 4))
eventually('engine at full power: 64 rpm', lambda: abs(speed(c, 4, Y+1, A_) or 0), 64)
eventually('through the flywheel', lambda: abs(speed(c, 4, Y+1, A_-2) or 0), 64)
eventually('stress: 1024 * 16', lambda: nbt(4, A_-2, 'Capacity', 1), 16384)
eventually('two engines on level 1: half power, 48 rpm', lambda: [abs(speed(c, 16, Y+1, A_+i) or 0) for i in (0, 1)], [48, 48])
eventually('magma: passive, 16 rpm', lambda: abs(speed(c, 4, Y+1, P_) or 0), 16)
eventually('and an eighth of the stress', lambda: nbt(4, P_, 'Capacity', 1), 2048)
same('no water, no steam', speed(c, 16, Y+1, P_), 0)
same('the shaft became a powered one', block(4, Y+1, A_, 'create:powered_shaft axis=z'), True)
do(c, f'setblock {X+2} {Y+1} {Z+A_} air'); eventually('without the engine it is a shaft again', lambda: block(4, Y+1, A_, 'create:shaft axis=z'), True)
eventually('and stands still', lambda: speed(c, 4, Y+1, A_), 0)
eventually('whistle: pitch of three steps', lambda: nbt(0, W_, 'Pitch', 3), 3)
same('silent', nbt(0, W_, 'Powered', 3), 0)
do(c, f'setblock {X+1} {Y+3} {Z+W_} redstone_block'); eventually('whistle blows', lambda: nbt(0, W_, 'Powered', 3), 1); same('counted by the boiler', nbt(0, W_, 'Whistles', 1), 1)
def yaw(sel):
    r = c(f'entitydata @e[{sel},x={X},y={Y+1},z={Z+T_},r=3] {{}}'); m = re.search(r'Rotation:\[(-?[\d.]+)f', r)
    if not m: print(sel, r[:200])
    return float(m[1]) if m else None
for sel in ('type=item', 'type=armor_stand'):
    a = yaw(sel); time.sleep(.6); same('turntable turns ' + sel, a is not None and yaw(sel) != a, True)
eventually('crafter: torches', lambda: count('torch', 0, Y, G_), 4)
eventually('upside down: thrown out', lambda: dropped('coal', 4, Y+1, G_), True); same('and nothing made', count('torch', 4, Y, G_), 0)
eventually('crushing wheels out of a 5x5 grid', lambda: 'create:crushing_wheel",Count:2b' in data(12, Y, G_), True)
same('all start over', all('Phase:"IDLE"' in data(10+k, Y+3, G_) for k in range(5)), True)
stop(p, c)
p, c = start(2); time.sleep(1); machines_end = time.time() + 20
eventually('reload: passive engine', lambda: abs(speed(c, 4, Y+1, P_) or 0), 16)
eventually('reload: two engines', lambda: abs(speed(c, 16, Y+1, A_) or 0), 48)
stop(p, c)
log = open(os.path.join(R, 'run', f'server{LANE}1.log'), encoding='utf8', errors='replace').read()
print([l[-150:] for l in log.splitlines() if 'mechanical_crafting ' in l or 'Exception' in l][:6])
print('failed:', bad); sys.exit(bad > 0)
