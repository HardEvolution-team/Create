"""Rotation network on a dedicated server over RCON: builds small machines, compares the speed of every part. Two server starts."""
import atexit, gzip, os, re, shutil, socket, struct, subprocess, sys, time
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANE = os.environ.get('LANE', '')  # e.g. a_: tests with different lanes can run at the same time, each has its folder, ports and logs; see all_tests.py
S = os.path.join(R, 'run', 'server' + LANE)
PORT = 25597 + (10 * (ord(LANE[0]) - 96) if LANE else 0)
if LANE:
    O = os.path.join(R, 'run', 'server')
    shutil.rmtree(S, ignore_errors=True); shutil.copytree(O, S, ignore=shutil.ignore_patterns('smoke', 'logs', 'crash-reports'))
    pr = open(os.path.join(O, 'server.properties')).read().replace('25597', str(PORT)).replace('25596', str(PORT - 1))
    open(os.path.join(S, 'server.properties'), 'w').write(pr)
    os.environ['LANE_DIR'] = S
W = os.path.join(S, 'smoke')
bad = 0

def listener():
    m = re.search(rf':{PORT}\s+\S+\s+LISTENING\s+(\d+)', subprocess.run(['netstat', '-ano'], capture_output=True, text=True).stdout); return m and m[1]
def start(n):
    if listener(): sys.exit(f'port {PORT} is taken by another test')
    log = open(os.path.join(R, 'run', f'server{LANE}{n}.log'), 'w')
    p = subprocess.Popen([os.path.join(R, 'gradlew.bat'), 'runServer', *(['-I', os.path.join(R, 'tools', 'lane.gradle'), '-x', 'preRunServer', '-x', 'compileJava', '-x', 'processResources'] if LANE else []), '--console=plain', '-PmcpBridge=off', '-Pextra_jvm_args=-Darchaiclib.keepEntitiesTicking=true -Darchaiclib.rconOnServerThread=true'],
                         cwd=R, stdout=log, stderr=subprocess.STDOUT)
    end = time.time() + 150
    while time.time() < end:
        try:
            s = socket.create_connection(('127.0.0.1', PORT), 2); s.settimeout(30); break
        except OSError:
            if p.poll() is not None: sys.exit('server did not start')
            time.sleep(.5)
    else: sys.exit('server start timed out')
    def c(t, k=2):
        b = t.encode(); s.sendall(struct.pack('<iii', len(b) + 10, 1, k) + b + b'\0\0')
        n = struct.unpack('<i', s.recv(4))[0]; d = b''
        while len(d) < n: d += s.recv(n - len(d))
        return d[8:-2].decode('utf8', 'replace')
    c('t', 3); atexit.register(lambda: p.poll() is None and stop(p, c)); return p, c

def stop(p, c):
    try: c('stop')
    except Exception: pass
    try: p.wait(45)
    except subprocess.TimeoutExpired:
        # Cleanroom in the dev environment sometimes dies after saving (field_71316_v) and leaves the process behind
        i = listener(); print('note: server', i, 'did not end after stop, killed'); i and subprocess.run(['taskkill', '/PID', i, '/F'], capture_output=True); p.wait(30)

def speed(c, x, y, z):
    r = c(f'blockdata {X+x} {y} {Z+z} {{}}')
    m = re.search(r'\bSpeed:(-?[\d.E-]+)f', r)
    return float(m[1]) if m else None

def check(c, name, pos, want):
    global bad
    got = speed(c, *pos); ok = got == want
    bad += not ok
    print('ok  ' if ok else 'FAIL', name, 'want', want, 'got', got)

def same(name, got, want):
    global bad
    bad += got != want; print('ok  ' if got == want else 'FAIL', name, 'want', want, 'got', got)

# each RCON command waits for the next tick: whole builds go through a function of the world, all in one tick
queue = None
def build(c):
    """from here on commands are collected, see built()"""
    global queue
    queue = []
def built(c):
    global queue
    d = os.path.join(W, 'data', 'functions', 'test'); os.makedirs(d, exist_ok=True)
    open(os.path.join(d, 'build.mcfunction'), 'w').write('\n'.join(queue) + '\n')
    n = len(queue); queue = None
    c('reload'); r = c('function test:build'); print('built', n, '->', r)
    if 'nknown' in r: sys.exit('nothing built')
def do(c, t): queue.append(t) if queue is not None else c(t)

def put(c, x, y, z, b, st='default', nbt=''):
    if queue is not None: queue.append(f'setblock {X+x} {y} {Z+z} create:{b} {st} {nbt and "replace " + nbt}'.strip()); return
    r = c(f'setblock {X+x} {y} {Z+z} create:{b} {st} {nbt and "replace " + nbt}'.strip())
    if 'placed' not in r.lower(): print('  setblock', b, '->', r)

if os.path.isdir(W): shutil.rmtree(W)  # the test world made by this script
p, c = start(1)
c('save-all'); time.sleep(.5)
d = gzip.open(os.path.join(W, 'level.dat')).read()
X, Z = [struct.unpack('>i', d[d.index(b'\x03\0\x06Spawn' + k) + 9:][:4])[0] for k in (b'X', b'Z')]
Y = 20
def motor(z, x=0): put(c, x, Y, z, 'creative_motor', 'facing=east')
def shaft(x, z): put(c, x, Y, z, 'shaft', 'axis=x')

build(c)
motor(0); shaft(1, 0); shaft(2, 0); shaft(3, 0)
motor(4); put(c, 1, Y, 4, 'cogwheel', 'axis=x'); put(c, 1, Y+1, 4, 'cogwheel', 'axis=x'); put(c, 1, Y-1, 5, 'large_cogwheel', 'axis=x')
motor(12); put(c, 1, Y, 12, 'large_cogwheel', 'axis=x'); put(c, 1, Y+1, 13, 'cogwheel', 'axis=x'); put(c, 2, Y-1, 12, 'large_cogwheel', 'axis=y')
motor(16); shaft(1, 16); put(c, 2, Y, 16, 'gearbox', 'axis=y'); shaft(3, 16); put(c, 2, Y, 17, 'shaft', 'axis=z'); put(c, 2, Y, 15, 'shaft', 'axis=z')
motor(20); put(c, 1, Y, 20, 'clutch', 'axis=x'); shaft(2, 20); shaft(3, 20)
motor(24); put(c, 1, Y, 24, 'gearshift', 'axis=x'); shaft(2, 24); shaft(3, 24)
do(c, f'fill {X+1} {Y} {Z+28} {X+100} {Y} {Z+28} create:shaft axis=x'); motor(28)
motor(32); shaft(1, 32); put(c, 2, Y, 32, 'creative_motor', 'facing=west')
# 0.2.0
motor(36); put(c, 1, Y, 36, 'andesite_encased_cogwheel', 'axis=x,bottom_shaft=true,top_shaft=false'); shaft(2, 36); put(c, 1, Y+1, 36, 'cogwheel', 'axis=x')
motor(40)
for i in (40, 41, 42): put(c, 1, Y, i, 'encased_chain_drive', 'axis=x')
shaft(2, 42)
motor(46); put(c, 1, Y, 46, 'encased_chain_drive', 'axis=x'); put(c, 1, Y, 47, 'adjustable_chain_gearshift', 'axis=x'); shaft(2, 47)
motor(50); put(c, 1, Y, 50, 'rotation_speed_controller', 'axis=x', '{ScrollValue:64}'); put(c, 1, Y+1, 50, 'large_cogwheel', 'axis=z'); shaft(2, 50)
put(c, 1, Y+1, 53, 'creative_motor', 'facing=south'); put(c, 1, Y+1, 54, 'large_cogwheel', 'axis=z'); put(c, 1, Y, 54, 'rotation_speed_controller', 'axis=x', '{ScrollValue:-64}'); shaft(2, 54)
motor(58); put(c, 1, Y, 58, 'speedometer', 'facing=up,axis_along_first=true'); put(c, 2, Y, 58, 'stressometer', 'facing=south,axis_along_first=true'); shaft(3, 58)
# 0.3.0: water falls past one side
def water(x, y, z): do(c, f'setblock {X+x} {y} {Z+z} flowing_water')
put(c, 1, Y, 62, 'water_wheel', 'facing=east'); shaft(2, 62); water(1, Y+1, 63)
put(c, 1, Y, 66, 'water_wheel', 'facing=west'); shaft(2, 66); water(1, Y+1, 65)
put(c, 1, Y, 72, 'large_water_wheel', 'axis=x'); shaft(2, 72); water(1, Y+2, 74)
put(c, 1, Y, 80, 'large_water_wheel', 'axis=x'); put(c, 1, Y, 86, 'water_wheel', 'facing=east')
# 0.4.0: millstones on a cogwheel and on a shaft from below, presses over a stone floor; near the spawn, entities further away stand still
def fast(x, y, z, f): put(c, x, y, z, 'creative_motor', f'facing={f}', '{ScrollValue:256}')
def item(x, y, z, i, n, m=0): do(c, f'summon item {X+x+.5} {y} {Z+z+.5} {{Item:{{id:"{i}",Count:{n}b,Damage:{m}s}},Motion:[0.0,0.0,0.0],PickupDelay:32767}}')
fast(1, Y-1, -12, 'up'); put(c, 1, Y, -12, 'millstone'); fast(3, Y-1, -12, 'up'); put(c, 3, Y, -12, 'cogwheel', 'axis=y'); put(c, 4, Y, -12, 'millstone')
put(c, 7, Y, -12, 'millstone'); fast(7, Y-1, -12, 'up')
item(1, Y+1.1, -12, 'gravel', 3); item(4, Y+1.1, -12, 'wool', 2, 5); item(7, Y+1.1, -12, 'dye', 2, 4)
for z in (-16, -20):
    fast(1, Y, z, 'east'); put(c, 2, Y, z, 'mechanical_press', 'facing=east'); do(c, f'fill {X+1} {Y-2} {Z+z-1} {X+3} {Y-2} {Z+z+1} stone')
do(c, f'setblock {X+4} {Y+1} {Z-16} air')
item(2, Y-.9, -16, 'iron_ingot', 3); item(2, Y-.9, -20, 'reeds', 1)
# 0.5.0: basin at Y, mixer or press two above, burner below
def inv(*l): return '{Size:9,Items:[' + ','.join(f'{{Slot:{i},id:"{n}",Count:{k}b,Damage:{m}s}}' for i, (n, k, m) in enumerate(l)) + ']}'
def basin(x, z, *l, nbt=''): put(c, x, Y, z, 'basin', 'default', '{InputItems:' + inv(*l) + nbt + '}')
def mixer(x, z, rpm=256):
    put(c, x, Y+2, z, 'mechanical_mixer'); put(c, x+1, Y+2, z, 'cogwheel', 'axis=y'); put(c, x+1, Y+3, z, 'creative_motor', 'facing=down', f'{{ScrollValue:{rpm}}}')
def press(x, z): put(c, x, Y+2, z, 'mechanical_press', 'facing=east'); fast(x-1, Y+2, z, 'east')
def burner(x, z, heat, fuel, left): put(c, x, Y-1, z, 'blaze_burner', 'blaze=' + heat, f'{{fuelLevel:{fuel},burnTimeRemaining:{left}}}')
B, A = -28, -34
AND, NUG, CU, ZN = ('stone', 2, 5), ('iron_nugget', 2, 0), ('create:copper_ingot', 1, 0), ('create:zinc_ingot', 1, 0)
basin(0, B, AND); item(0, Y+1.1, B, 'iron_nugget', 2); mixer(0, B)
basin(4, B, CU, ZN); mixer(4, B)
basin(8, B, CU, ZN); burner(8, B, 'kindled', 1, 5000); mixer(8, B)
basin(12, B, ('create:wheat_flour', 1, 0), nbt=',InputTanks:[{FluidName:"water",Amount:1000},{Empty:""}]'); mixer(12, B)
basin(16, B, ('cobblestone', 2, 0)); burner(16, B, 'seething', 2, 3000); mixer(16, B)
basin(20, B, ('gunpowder', 1, 0), ('blaze_powder', 1, 0), ('coal', 1, 0)); mixer(20, B)
basin(24, B, AND, NUG); mixer(24, B, 16)
basin(28, B, ('stone', 1, 5), ('iron_nugget', 1, 0)); put(c, 28, Y-1, B+1, 'depot'); mixer(28, B)
basin(0, A, ('snow', 9, 0)); press(0, A)
basin(4, A, ('sand', 8, 0)); press(4, A)
basin(8, A, ('flint', 2, 0), ('gravel', 1, 0), nbt=',InputTanks:[{FluidName:"lava",Amount:250},{Empty:""}]'); press(8, A)
put(c, 12, Y, A, 'depot'); press(12, A); item(12, Y+1.1, A, 'iron_ingot', 3)
put(c, 16, Y, A, 'depot', 'default', '{HeldItem:{Item:{id:"minecraft:stick",Count:5b,Damage:0s},Pos:0.5f,InDirection:0}}'); press(16, A)
burner(20, A, 'kindled', 1, 20); burner(22, A, 'seething', 2, 20)
# 0.6.0: belts, each driven by a motor beside its first pulley
DIR = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}
def belt(x, y, z, f, n, slope=0, rpm=64, pulleys=(), motor=True):
    """slope: 0 level, 1 up, 2 down, 3 vertical, 4 lying on its side"""
    dx, dz = DIR[f]; dy = {1: 1, 2: -1}.get(slope, 0)
    if slope == 3: dy, dx, dz = dx + dz, 0, 0
    for i in range(n):
        part = 'start' if i == 0 else 'end' if i == n - 1 else 'pulley' if i in pulleys else 'middle'
        put(c, x + dx*i, y + dy*i, z + dz*i, 'belt', f'facing={f},part={part}', f'{{Slope:{slope}b}}')
    if not motor: return
    v = f'{{ScrollValue:{rpm}}}'
    if slope == 4: put(c, x, y-1, z, 'creative_motor', 'facing=up', v)
    elif f in ('east', 'west'): put(c, x, y, z-1, 'creative_motor', 'facing=south', v)
    else: put(c, x+1, y, z, 'creative_motor', 'facing=west', f'{{ScrollValue:{-rpm}}}')
def floor(x0, x1, y, z): do(c, f'fill {X+x0} {y} {Z+z-1} {X+x1} {y} {Z+z+1} stone')
D, E, F = -46, -54, -62
belt(0, Y, D, 'east', 5, rpm=-64, pulleys=(2,)); put(c, 5, Y, D, 'depot'); item(0, Y+1.1, D, 'apple', 5)
put(c, 2, Y, D-1, 'shaft', 'axis=z'); put(c, 4, Y, D-1, 'shaft', 'axis=z'); put(c, 1, Y, D+1, 'shaft', 'axis=z')
belt(12, Y, D, 'east', 4, rpm=64); item(15, Y+1.1, D, 'bread', 3); floor(9, 11, Y-1, D)
belt(20, Y, D, 'east', 3, rpm=-64); belt(23, Y, D, 'south', 4, rpm=64); item(20, Y+1.1, D, 'coal', 7); do(c, f'setblock {X+23} {Y} {Z+D+4} stone')
belt(28, Y, D, 'east', 5, rpm=-64); put(c, 33, Y, D, 'depot'); put(c, 30, Y+2, D, 'mechanical_press', 'facing=east'); fast(29, Y+2, D, 'east'); item(28, Y+1.1, D, 'iron_ingot', 1)
belt(0, Y, E, 'east', 5, 1, rpm=-64); put(c, 5, Y+4, E, 'depot'); item(0, Y+1.1, E, 'egg', 2)
belt(10, Y+4, E, 'east', 5, 2, rpm=-64); put(c, 15, Y, E, 'depot'); item(10, Y+5.1, E, 'sugar', 2)
belt(20, Y, E, 'east', 4, 3, rpm=32); belt(26, Y, E, 'east', 4, 4, rpm=32); belt(33, Y, E, 'south', 3, rpm=32)
def pig(x, y, z, n): do(c, f'summon pig {X+x+.5} {y} {Z+z+.5} {{CustomName:"{n}",Silent:1b}}')
belt(38, Y, E, 'east', 6, 1, rpm=-64); floor(44, 48, Y+5, E); pig(39, Y+2, E, 'climber')
belt(38, Y, F, 'east', 8, rpm=-32); floor(46, 50, Y, F); pig(38, Y+1, F, 'rider')
belt(0, Y, F, 'east', 3, rpm=-16); put(c, 1, Y+1, F-1, 'basin', 'default', '{OutputItems:{Size:9,Items:[{Slot:0,id:"minecraft:brick",Count:4b,Damage:0s}]}}')
belt(10, Y, F, 'east', 3, rpm=-64); put(c, 13, Y, F, 'basin'); item(10, Y+1.1, F, 'flint', 2)
belt(20, Y, F, 'east', 5, pulleys=(2,), motor=False); item(21, Y+1.1, F, 'reeds', 2)
put(c, 28, Y, F, 'belt', 'facing=east,part=start')
# 0.7.0: chutes, funnels, tunnels
G, H, I, J = -70, -78, -86, 8
def chest(x, y, z, *l): do(c, f'setblock {X+x} {y} {Z+z} chest default replace {{Items:[' + ','.join(f'{{Slot:{i}b,id:"{n}",Count:{k}b,Damage:0s}}' for i, (n, k) in enumerate(l)) + ']}')
chest(0, Y-1, G); put(c, 0, Y, G, 'chute'); put(c, 0, Y+1, G, 'chute', 'facing=down,shape=window'); chest(0, Y+2, G, ('apple', 20), ('bread', 3))
chest(4, Y-1, G); put(c, 4, Y, G, 'chute'); put(c, 5, Y+1, G, 'chute', 'facing=east,shape=normal'); chest(5, Y+2, G, ('coal', 9))
floor(8, 8, Y-4, G); put(c, 8, Y, G, 'chute', 'default', '{Item:{id:"minecraft:brick",Count:4b,Damage:0s},ItemPosition:1f}')
floor(12, 14, Y-1, G); chest(12, Y, G, ('apple', 10)); put(c, 13, Y, G, 'andesite_funnel', 'facing=east,extracting=true')
chest(17, Y, G, ('apple', 10)); put(c, 18, Y, G, 'andesite_funnel', 'facing=east,extracting=true'); do(c, f'setblock {X+18} {Y+1} {Z+G} redstone_block')
chest(22, Y-1, G); put(c, 22, Y, G, 'andesite_funnel', 'facing=up,extracting=false'); item(22, Y+1, G, 'flint', 6)
chest(26, Y+1, G, ('apple', 10)); put(c, 26, Y, G, 'andesite_funnel', 'facing=down,extracting=true'); put(c, 26, Y-1, G, 'depot')
put(c, 30, Y, G, 'chute', 'facing=north,shape=encased'); put(c, 32, Y, G, 'chute', 'facing=west,shape=intersection')
belt(1, Y, H, 'east', 6, rpm=-64); chest(0, Y+1, H, ('brick', 7)); put(c, 1, Y+1, H, 'andesite_belt_funnel', 'facing=east,shape=retracted')
put(c, 5, Y+1, H, 'andesite_belt_funnel', 'facing=west,shape=retracted'); chest(6, Y+1, H)
belt(12, Y, H, 'east', 6, rpm=64); chest(11, Y+1, H); put(c, 12, Y+1, H, 'andesite_belt_funnel', 'facing=east,shape=extended'); item(16, Y+1.1, H, 'coal', 12)
belt(20, Y, H, 'east', 5, rpm=-64); put(c, 22, Y+1, H, 'andesite_belt_funnel', 'facing=south,shape=pulling'); chest(22, Y+1, H-1); item(20, Y+1.1, H, 'flint', 9)
belt(28, Y, H, 'east', 4, rpm=-64); put(c, 29, Y+1, H, 'andesite_belt_funnel', 'facing=south,shape=pushing'); chest(29, Y+1, H-1, ('reeds', 3)); put(c, 32, Y, H, 'depot')
chest(36, Y+1, H-1); put(c, 36, Y, H, 'depot', 'default', '{HeldItem:{Item:{id:"minecraft:stick",Count:5b,Damage:0s},Pos:0.5f,InDirection:0}}'); put(c, 36, Y+1, H, 'andesite_belt_funnel', 'facing=south,shape=pulling')
put(c, 40, Y+1, H, 'andesite_funnel', 'facing=south,extracting=true'); put(c, 40, Y, H, 'depot')
def cased(x, z, n, rpm=-64):
    belt(x, Y, z, 'east', n, rpm=rpm)
    for i in range(n): do(c, f'blockdata {X+x+i} {Y} {Z+z} {{Casing:2b}}')
cased(0, I, 6); put(c, 6, Y, I, 'depot'); put(c, 3, Y, I-1, 'depot'); put(c, 3, Y, I+1, 'depot'); put(c, 3, Y+1, I, 'andesite_tunnel'); item(0, Y+1.1, I, 'coal', 5)
cased(12, I, 6); [put(c, 12+i, Y+1, I, 'andesite_tunnel') for i in (1, 2, 3)]; put(c, 14, Y, I, 'belt', 'facing=east,part=middle', '{Casing:2b}'); put(c, 18, Y, I, 'depot'); item(12, Y+1.1, I, 'apple', 8)
belt(22, Y, I, 'east', 4, rpm=-64); put(c, 23, Y+1, I, 'andesite_tunnel')
cased(30, I, 5); put(c, 32, Y+1, I, 'andesite_tunnel'); belt(32, Y, I+1, 'south', 3, rpm=64); put(c, 32, Y, I+4, 'depot'); put(c, 35, Y, I, 'depot'); item(30, Y+1.1, I, 'flint', 4)
# a press works on what lies under a funnel's belt; the funnel takes the sheet
belt(0, Y, J, 'east', 5, rpm=-64); put(c, 1, Y+2, J, 'mechanical_press', 'facing=east'); fast(0, Y+2, J, 'east'); put(c, 3, Y+1, J, 'andesite_belt_funnel', 'facing=west,shape=retracted'); chest(4, Y+1, J); item(0, Y+1.1, J, 'iron_ingot', 2)
# 0.8.0: fans, crushing wheels, saw, drill
# entities move only with 32 loaded blocks around them: to the west, not farther out
K, L, M, N = -44, -84, -74, -64; X -= 78
def turn(x, y, z, f, rpm): put(c, x, y, z, 'creative_motor', f'facing={f}', f'{{ScrollValue:{rpm}}}')
def held(i, n, m=0): return f'{{HeldItem:{{Item:{{id:"{i}",Count:{n}b,Damage:{m}s}},Pos:0.5f,InDirection:0}}}}'
def fan(x, z, f='east'): fast(x, Y, z, f); put(c, x+1, Y, z, 'encased_fan', f'facing={f}')
def through(x, z, b, below, i, n):
    """a fan blows through a block at a depot"""
    fan(x, z); floor(x+2, x+4, Y-1, z)
    for d in (-1, 1): do(c, f'setblock {X+x+2} {Y} {Z+z+d} stone')
    do(c, f'setblock {X+x+2} {Y-1} {Z+z} {below}'); put(c, x+3, Y, z, 'depot', 'default', held(i, n)); do(c, f'setblock {X+x+2} {Y} {Z+z} {b}')
do(c, 'gamerule doFireTick false')
through(0, K, 'water', 'stone', 'create:crushed_raw_iron', 2); through(8, K, 'lava', 'stone', 'minecraft:gold_ore', 3); through(16, K, 'fire', 'netherrack', 'minecraft:beef', 2)
through(24, K, 'fire', 'soul_sand', 'minecraft:sand', 4); through(32, K, 'lava', 'stone', 'minecraft:apple', 1)
fan(40, K); floor(42, 56, Y-1, K); do(c, f'setblock {X+55} {Y} {Z+K} stone'); item(43, Y+.2, K, 'brick', 1)
fast(60, Y-1, K, 'up'); put(c, 60, Y, K, 'encased_fan', 'facing=up'); put(c, 60, Y+1, K, 'chute'); put(c, 60, Y+2, K, 'chute'); chest(60, Y+3, K)
fan(66, K); put(c, 68, Y, K, 'depot', 'default', held('minecraft:apple', 1)); do(c, f'fill {X+70} {Y-1} {Z+K-1} {X+70} {Y+1} {Z+K+1} stone')
def wheels(x, z, a, b):
    for d, v in ((0, a), (2, b)): turn(x+d, Y, z-1, 'south', v); put(c, x+d, Y, z, 'crushing_wheel', 'axis=z')
wheels(0, L, -200, 200); put(c, 1, Y-1, L, 'depot'); item(1, Y+1, L, 'gravel', 4)
wheels(8, L, 200, 200); wheels(16, L, -200, 200); floor(15, 19, Y-3, L); pig(17, Y+1, L, 'victim'); wheels(24, L, 200, -200)
turn(0, Y, M-1, 'south', 256); put(c, 0, Y, M, 'mechanical_saw', 'facing=up,axis_along_first=false'); put(c, 1, Y, M, 'depot'); item(0, Y+.8, M, 'log', 1)
turn(6, Y, M-1, 'south', -256); put(c, 6, Y, M, 'mechanical_saw', 'facing=up,axis_along_first=false', '{Filter:{id:"create:shaft",Count:1b,Damage:0s}}'); put(c, 5, Y, M, 'depot'); item(6, Y+.8, M, 'create:andesite_alloy', 1)
def tree(x, z, h=5):
    do(c, f'fill {X+x-2} {Y+h-2} {Z+z-2} {X+x+2} {Y+h} {Z+z+2} leaves 0'); do(c, f'fill {X+x} {Y} {Z+z} {X+x} {Y+h-1} {Z+z} log'); do(c, f'setblock {X+x} {Y-1} {Z+z} dirt')
tree(14, M); tree(20, M, 6); fast(12, Y, M, 'east'); put(c, 13, Y, M, 'mechanical_saw', 'facing=east')
do(c, f'fill {X+30} {Y-1} {Z+M} {X+30} {Y-1} {Z+M} sand'); do(c, f'fill {X+30} {Y} {Z+M} {X+30} {Y+2} {Z+M} cactus'); fast(28, Y, M, 'east'); put(c, 29, Y, M, 'mechanical_saw', 'facing=east')
fast(0, Y, N, 'east'); put(c, 1, Y, N, 'mechanical_drill', 'facing=east'); do(c, f'setblock {X+2} {Y} {Z+N} stone'); floor(0, 5, Y-1, N)
fast(6, Y, N, 'east'); put(c, 7, Y, N, 'mechanical_drill', 'facing=east'); do(c, f'setblock {X+8} {Y} {Z+N} bedrock')
fast(12, Y, N, 'east'); put(c, 13, Y, N, 'mechanical_saw', 'facing=east'); do(c, f'setblock {X+14} {Y} {Z+N} stone')
X += 78
built(c)
time.sleep(3)
c(f'blockdata {X-18} {Y+1} {Z+K} {{Item:{{id:"minecraft:brick",Count:4b,Damage:0s}},ItemPosition:0f}}')
check(c, 'water wheel', (1, Y, 62), 8); check(c, 'shaft of the water wheel', (2, Y, 62), 8); check(c, 'water on the other side', (2, Y, 66), -8)
check(c, 'large water wheel', (2, Y, 72), 4); check(c, 'wheel without water', (1, Y, 86), 0)
def block(x, y, z, b): return 'successfully found' in c(f'testforblock {X+x} {y} {Z+z} {b}').lower()
same('rim of the large wheel', [block(1, Y+i, 80+j, 'create:water_wheel_structure') for i in (-1, 0, 1) for j in (-1, 0, 1)], [True]*4 + [False] + [True]*4)
c(f'setblock {X+1} {Y+1} {Z+81} air')
check(c, 'encased cog', (1, Y, 36), 16); check(c, 'encased cog, closed end', (2, Y, 36), 0); check(c, 'encased cog drives a cog', (1, Y+1, 36), -16)
for i in (40, 41, 42): check(c, f'chain {i}', (1, Y, i), 16)
check(c, 'shaft behind the chain', (2, Y, 42), 16); check(c, 'chain gearshift idle', (2, Y, 47), 16)
check(c, 'speed controller up', (1, Y+1, 50), 64); check(c, 'speed controller shaft', (2, Y, 50), 16)
check(c, 'speed controller driven by the wheel', (2, Y, 54), -64); check(c, 'through both gauges', (3, Y, 58), 16)
def tag(c, x, y, z, k):
    m = re.search(r'\b' + k + r':(-?[\d.E]+)', c(f'blockdata {X+x} {y} {Z+z} {{}}')); return float(m[1]) if m else None
def found(r): return 'found' in r.lower() and 'nothing' not in r.lower()  # "Selector '...' found nothing"
def entity(sel): return found(c(f'testfor @e[type=item,x={X+2},z={Z-18},y={Y},r=8] {sel}'))
def data(x, y, z): return c(f'blockdata {X+x} {y} {Z+z} {{}}')
def out(x): return re.sub(r'.*OutputInventory:', '', data(x, Y, -12))
check(c, 'millstone on a shaft', (1, Y, -12), 256); check(c, 'millstone on a cogwheel', (4, Y, -12), -256); check(c, 'press', (2, Y, -16), 256)
time.sleep(1.5)
same('gravel -> 3 flint', 'minecraft:flint",Count:3b' in out(1), True); same('any wool -> 2 string', 'minecraft:string",Count:2b' in out(4), True)
same('lapis is left alone', ('minecraft:dye' in data(7, Y, -12)), False)
same('iron -> 3 sheets', entity('{Item:{id:"create:iron_sheet"}}'), True); same('no iron left', entity('{Item:{id:"minecraft:iron_ingot"}}'), False)
same('sugar cane -> paper', entity('{Item:{id:"minecraft:paper"}}'), True)
def has(x, z, kind, i, n, y=0): return re.search(rf'id:"{i}",Count:{n}b', re.sub(rf'.*?\b{kind}:', '', data(x, Y+y, z), count=1).split(']')[0]) is not None
machines_end = time.time() + 15  # for all of them together
def eventually(name, fn, want=True):
    end = max(machines_end, time.time() + .5)
    while fn() != want and time.time() < end: time.sleep(.25)
    same(name, fn(), want)
eventually('andesite + nugget dropped in -> 2 alloy', lambda: has(0, B, 'OutputItems', 'create:andesite_alloy', 2))
eventually('heated: brass', lambda: has(8, B, 'OutputItems', 'create:brass_ingot', 2))
eventually('flour + water -> dough', lambda: has(12, B, 'OutputItems', 'create:dough', 1))
same('water used up', 'FluidName:"water"' in data(12, Y, B), False)
eventually('superheated: cobblestone -> 100 mB lava', lambda: 'FluidName:"lava",Amount:100' in data(16, Y, B))
eventually('shapeless crafting in the mixer', lambda: has(20, B, 'OutputItems', 'minecraft:fire_charge', 3))
eventually('poured onto the depot', lambda: 'create:andesite_alloy' in data(28, Y-1, B+1))
same('basin faces the depot', block(28, Y, B, 'create:basin facing=south'), True)
eventually('9 snow -> ice', lambda: has(0, A, 'OutputItems', 'minecraft:ice', 1))
eventually('2 x 4 sand -> 2 sandstone', lambda: has(4, A, 'OutputItems', 'minecraft:sandstone', 2))
eventually('flint, gravel, lava -> andesite', lambda: 'id:"minecraft:stone",Count:1b,Damage:5s' in data(8, Y, A) and 'Amount:150' in data(8, Y, A))
eventually('depot: 3 sheets', lambda: sum(int(n) for n in re.findall(r'create:iron_sheet",Count:(\d+)b', data(12, Y, A))), 3)
same('depot: no iron left', 'iron_ingot' in data(12, Y, A), False)
eventually('depot: released after the press', lambda: 'Locked' in data(12, Y, A), False)
same('depot: sticks stay', 'minecraft:stick",Count:5b' in data(16, Y, A) and 'Locked' not in data(16, Y, A), True)
same('cold: no brass', has(4, B, 'OutputItems', 'create:brass_ingot', 2), False)
same('too slow: nothing mixed', has(24, B, 'InputItems', 'minecraft:stone', 2), True)
same('burnt out', block(20, Y-1, A, 'create:blaze_burner blaze=smouldering'), True)
same('the cake burns out over an ordinary fire', block(22, Y-1, A, 'create:blaze_burner blaze=kindled'), True)
def on(i, n, *pos): return re.search(rf'id:"minecraft:{i}",Count:{n}b', data(*pos)) is not None
def near(sel, x, y, z, r): return found(c(f'testfor @e[x={X+x},y={y},z={Z+z},r={r}{sel}]'))
def dropped(i, x, y, z, r=4): return found(c(f'testfor @e[type=item,x={X+x},y={y},z={Z+z},r={r}] {{Item:{{id:"minecraft:{i}"}}}}'))
check(c, 'belt', (3, Y, D), -64); check(c, 'shaft on the end of the belt', (4, Y, D-1), -64); check(c, 'shaft on a pulley', (2, Y, D-1), -64); check(c, 'no pulley, no drive', (1, Y, D+1), 0)
check(c, 'belt up a slope', (4, Y+4, E), -64); check(c, 'vertical belt', (20, Y+3, E), 32); check(c, 'belt on its side', (29, Y, E), 32); check(c, 'belt to the south', (33, Y, E+2), 32)
eventually('belt -> depot', lambda: on('apple', 5, 5, Y, D))
eventually('belt backwards: falls off', lambda: dropped('bread', 10, Y, D))
eventually('round a corner, held by the wall', lambda: on('coal', 7, 23, Y, D))
eventually('press over a belt: sheet in the depot', lambda: 'create:iron_sheet' in data(33, Y, D))
eventually('up a slope', lambda: on('egg', 2, 5, Y+4, E)); eventually('down a slope', lambda: on('sugar', 2, 15, Y, E))
eventually('pig up a slope', lambda: near(',name=climber', 46, Y+6, E, 3)); eventually('pig along a belt', lambda: near(',name=rider', 48, Y+1, F, 3))
eventually('basin pours onto a belt', lambda: 'minecraft:brick' in data(1, Y+1, F-1), False)
eventually('belt -> basin', lambda: has(13, F, 'InputItems', 'minecraft:flint', 2))
same('belt at rest keeps the item', on('reeds', 2, 20, Y, F), True); same('half a belt breaks', block(28, Y, F, 'air'), True)
c(f'setblock {X+23} {Y} {Z+F} air')
same('broken belt leaves its shafts', [block(20+i, Y, F, b) for i, b in enumerate(('create:shaft', 'air', 'create:shaft', 'air', 'create:shaft'))], [True]*5)
same('and drops the items', dropped('reeds', 21, Y, F), True)
def count(i, *pos): return sum(int(n) for n in re.findall(rf'id:"(?:minecraft:)?{i}",Count:(\d+)b', data(*pos)))
eventually('two chutes, chest to chest', lambda: (count('apple', 0, Y-1, G), count('bread', 0, Y-1, G)), (20, 3))
eventually('slanting chute', lambda: count('coal', 4, Y-1, G), 9); same('it opens the chute below', block(4, Y, G, 'create:chute facing=down,shape=intersection'), True)
eventually('falls out of a chute', lambda: dropped('brick', 8, Y-3, G))
eventually('funnel throws out one', lambda: count('apple', 12, Y, G), 9); eventually('and it lies there', lambda: dropped('apple', 13, Y, G))
same('powered funnel rests', count('apple', 17, Y, G), 10)
eventually('funnel on its back collects', lambda: count('flint', 22, Y-1, G), 6)
eventually('funnel onto a depot below', lambda: count('apple', 26, Y-1, G) > 0)
eventually('chest - funnel - belt - funnel - chest', lambda: count('brick', 6, Y+1, H), 7); same('chest is empty', count('brick', 0, Y+1, H), 0)
eventually('belt backwards into an extended funnel', lambda: count('coal', 11, Y+1, H), 12)
eventually('funnel beside a belt takes', lambda: count('flint', 22, Y+1, H-1), 9)
eventually('funnel beside a belt puts on', lambda: count('reeds', 29, Y+1, H-1), 0); eventually('it arrives', lambda: count('reeds', 32, Y, H) > 0)
eventually('depot -> funnel', lambda: count('stick', 36, Y+1, H-1), 5)
same('funnel above a new depot', block(40, Y+1, H, 'create:andesite_belt_funnel facing=south,shape=pushing'), True); c(f'setblock {X+40} {Y} {Z+H} air')
same('and without it', block(40, Y+1, H, 'create:andesite_funnel extracting=true,facing=south'), True)
same('tunnel opens to both sides', block(3, Y+1, I, 'create:andesite_tunnel axis=x,shape=cross'), True)
eventually('tunnel: one each, the rest goes on', lambda: (count('coal', 3, Y, I-1), count('coal', 3, Y, I+1), count('coal', 6, Y, I)), (1, 1, 3))
same('row of tunnels', [block(12+i, Y+1, I, f'create:andesite_tunnel axis=x,shape={k}') for i, k in ((1, 'straight'), (2, 'window'), (3, 'straight'))], [True]*3)
eventually('through a row of tunnels', lambda: count('apple', 18, Y, I), 8)
same('no casing, no tunnel', block(23, Y+1, I, 'air'), True)
eventually('tunnel onto a belt beside it', lambda: (count('flint', 32, Y, I+4), count('flint', 35, Y, I)), (1, 3))
eventually('press before a funnel', lambda: 'create:iron_sheet",Count:2b' in data(4, Y+1, J))
if bad: print(data(4, Y+1, J)[-300:], data(0, Y, J)[-900:], c(f'testfor @e[type=item,x={X+2},y={Y},z={Z+J},r=8]'))
c(f'setblock {X+18} {Y+1} {Z+G} air'); floor(17, 19, Y-1, G)
eventually('funnel works again without power', lambda: count('apple', 17, Y, G) < 10)
X -= 78
check(c, 'fan', (1, Y, K), 256); check(c, 'crushing wheel', (0, Y, L), -200); check(c, 'saw', (0, Y, M), 256); check(c, 'saw to the side', (13, Y, M), 256); check(c, 'drill', (1, Y, N), 256)
eventually('fan + water: washed', lambda: count('iron_nugget', 3, Y, K) == 0 and 'create:' not in data(3, Y, K) or count('iron_nugget', 3, Y, K) >= 18)
eventually('and that is 18 nuggets or more', lambda: count('iron_nugget', 3, Y, K) >= 18)
eventually('fan + lava: smelted', lambda: count('gold_ingot', 11, Y, K), 3); eventually('fan + fire: cooked', lambda: count('cooked_beef', 19, Y, K), 2)
eventually('fan + fire on soul sand: haunted', lambda: count('soul_sand', 27, Y, K), 4); eventually('fan + lava: food burns', lambda: count('apple', 35, Y, K), 0)
eventually('fan pushes', lambda: dropped('brick', 54, Y, K, 6)); eventually('chutes lift', lambda: count('brick', 60, Y+3, K), 4)
eventually('plain air changes nothing', lambda: count('apple', 68, Y, K), 1)
same('controller', [block(x, Y, L, f'create:crushing_wheel_controller facing={f},valid={v}') for x, f, v in ((1, 'down', 'true'), (9, 'down', 'false'), (25, 'up', 'true'))], [True]*3)
eventually('crushed into the depot', lambda: count('sand', 1, Y-1, L), 4)
eventually('no mercy for pigs', lambda: near(',name=victim', 17, Y, L, 5), False); eventually('it leaves pork', lambda: dropped('porkchop', 17, Y-2, L, 4))
eventually('log -> 6 planks', lambda: count('planks', 1, Y, M), 6); eventually('alloy -> 6 shafts, backwards', lambda: 'create:shaft",Count:6b' in data(5, Y, M))
eventually('tree felled', lambda: [block(14, Y+i, M, 'air') for i in range(5)], [True]*5); same('its leaves too', block(12, Y+4, M, 'air'), True)
same('the other tree stands', (block(20, Y, M, 'log'), block(21, Y+5, M, 'leaves')), (True, True)); eventually('cactus felled', lambda: block(30, Y+2, M, 'air'))
eventually('drill', lambda: block(2, Y, N, 'air')); eventually('cobblestone', lambda: dropped('cobblestone', 2, Y, N, 8)); same('not bedrock', block(8, Y, N, 'bedrock'), True); same('a saw leaves stone', block(14, Y, N, 'stone'), True)
c(f'setblock {X+2} {Y} {Z+L} air'); same('a wheel gone: no controller', block(1, Y, L, 'air'), True)
X += 78
same('stressometer capacity', tag(c, 2, Y, 58, 'Capacity'), 262144.0)
same('chain parts', [tag(c, 1, Y, i, 'Chain') for i in (40, 41, 42)], [0.0, 2.0, 4.0])
for i in (1, 2, 3): check(c, f'shaft {i}', (i, Y, 0), 16)
check(c, 'small-small cog', (1, Y+1, 4), -16); check(c, 'small-large cog', (1, Y-1, 5), -8)
check(c, 'large-small cog', (1, Y+1, 13), -32); check(c, 'large-large bevel', (2, Y-1, 12), -16)
check(c, 'gearbox in', (2, Y, 16), 16); check(c, 'gearbox opposite', (3, Y, 16), -16)
check(c, 'gearbox south', (2, Y, 17), 16); check(c, 'gearbox north', (2, Y, 15), -16)
check(c, 'clutch open', (3, Y, 20), 16); check(c, 'gearshift idle', (3, Y, 24), 16)
check(c, 'line of 100', (100, Y, 28), 16)
broke = None in (speed(c, 0, Y, 32), speed(c, 1, Y, 32), speed(c, 2, Y, 32)); bad += not broke; print('ok  ' if broke else 'FAIL', 'opposite motors break')
for z in (20, 24): c(f'setblock {X+1} {Y+1} {Z+z} redstone_block')
c(f'setblock {X+2} {Y} {Z} air')
c(f'setblock {X+1} {Y+1} {Z+63} air')
c(f'setblock {X+1} {Y+1} {Z+47} redstone_block'); c(f'setblock {X+1} {Y} {Z+41} air')
time.sleep(1)
same('rim broken: the wheel is gone', [block(1, Y+i, 80+j, 'air') for i in (-1, 0, 1) for j in (-1, 0, 1)], [True]*9)
check(c, 'chain gearshift powered', (2, Y, 47), 8); check(c, 'chain cut', (2, Y, 42), 0)
same('chain parts after the cut', [tag(c, 1, Y, i, 'Chain') for i in (40, 42)], [6.0, 6.0])
check(c, 'clutch powered', (3, Y, 20), 0); check(c, 'gearshift powered', (3, Y, 24), -16)
check(c, 'before the gap', (1, Y, 0), 16); check(c, 'after the gap', (3, Y, 0), 0)
stop(p, c)

p, c = start(2)
time.sleep(1.5)
same('reload: basin', has(24, B, 'InputItems', 'minecraft:stone', 2), True); same('reload: lava', 'FluidName:"lava",Amount:100' in data(16, Y, B), True)
same('reload: chutes', (block(30, Y, G, 'create:chute facing=north,shape=encased'), block(32, Y, G, 'create:chute facing=west,shape=intersection')), (True, True))
same('reload: funnel and tunnel', (block(12, Y+1, H, 'create:andesite_belt_funnel facing=east,shape=extended'), block(3, Y+1, I, 'create:andesite_tunnel axis=x,shape=cross')), (True, True))
X -= 78
same('reload: saw and controller', (block(0, Y, M, 'create:mechanical_saw facing=up,axis_along_first=false'), block(25, Y, L, 'create:crushing_wheel_controller facing=up,valid=true')), (True, True))
X += 78
same('reload: burner', block(8, Y-1, B, 'create:blaze_burner blaze=kindled'), True)
check(c, 'reload: line of 100', (100, Y, 28), 16); check(c, 'reload: bevel', (2, Y-1, 12), -16); check(c, 'reload: gearshift', (3, Y, 24), -16)
check(c, 'reload: large water wheel', (2, Y, 72), 4); check(c, 'water gone', (2, Y, 62), 0)
check(c, 'reload: chain gearshift', (2, Y, 47), 8); check(c, 'reload: speed controller', (1, Y+1, 50), 64)
same('reload: belt keeps the item', on('coal', 7, 23, Y, D), True); check(c, 'reload: belt', (4, Y, D), -64); check(c, 'reload: belt up a slope', (4, Y+4, E), -64)
put(c, 1, Y, 41, 'encased_chain_drive', 'axis=x'); c(f'setblock {X+1} {Y+1} {Z+47} air')
c(f'setblock {X+1} {Y+1} {Z+20} air'); shaft(2, 0); c(f'setblock {X} {Y} {Z+28} air')
time.sleep(1)
check(c, 'chain closed', (2, Y, 42), 16); check(c, 'chain gearshift released', (2, Y, 47), 16)
check(c, 'clutch released', (3, Y, 20), 16); check(c, 'gap closed', (3, Y, 0), 16)
check(c, 'motor removed', (1, Y, 28), 0); check(c, 'motor removed, far end', (100, Y, 28), 0)
stop(p, c)
print('failed:', bad); sys.exit(bad > 0)
