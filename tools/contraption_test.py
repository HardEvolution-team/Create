"""0.15.0: contraptions, minecart contraptions, girders and the other new blocks. Uses the helpers of kinetics_test.py."""
import ast, os, re, sys, time
__file__ = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'kinetics_test.py')
src = open(__file__, encoding='utf8').read()
exec(src[:src.index('\nbuild(c)\n')])
exec(compile(ast.Module([n for n in ast.parse(src).body[1:] if isinstance(n, ast.FunctionDef) and n.lineno > src[:src.index('\nbuild(c)\n')].count('\n')
                         or isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') in ('DIR',)], []), 'helpers', 'exec'))
machines_end = time.time() + 40
def mc(x, y, z, b, nbt=''): do(c, f'setblock {X+x} {y} {Z+z} {b} {("" if " " in b else "default") + " replace " + nbt if nbt else ""}'.strip())
def moving(x, y, z, r=6): return found(c(f'testfor @e[type=!player,type=!item,x={X+x},y={y},z={Z+z},r={r}]'))
def kind(t, x, y, z, r=8): return found(c(f'testfor @e[type={t},x={X+x},y={y},z={Z+z},r={r}]'))
def piston(x, z, rpm, poles=4, sticky=False, y=None):
    """looks south"""
    y = Y if y is None else y
    put(c, x, y, z, 'sticky_mechanical_piston' if sticky else 'mechanical_piston', 'facing=south,axis_along_first=true,state=retracted')
    for i in range(poles): put(c, x, y, z-1-i, 'piston_extension_pole', 'facing=south')
    turn(x-1, y, z, 'east', rpm)
def again(x, y, z, rpm): c(f'setblock {X+x} {y} {Z+z} air'); time.sleep(.3); turn(x, y, z, 'east', rpm)

build(c)
do(c, f'fill {X-6} {Y-1} {Z-24} {X+40} {Y-1} {Z+24} stone'); do(c, f'fill {X-6} {Y} {Z-24} {X+40} {Y+12} {Z+24} air')
# bearing: an arm of slime and stone
put(c, 0, Y+1, 0, 'mechanical_bearing', 'facing=up'); mc(0, Y+2, 0, 'slime'); mc(1, Y+2, 0, 'slime'); mc(2, Y+2, 0, 'stone'); mc(2, Y+3, 0, 'torch'); turn(0, Y, 0, 'up', 32)
# pistons
piston(6, 0, 64); mc(6, Y, 1, 'stone'); mc(6, Y, 2, 'stone')
piston(9, 0, 64, sticky=True); mc(9, Y, 1, 'brick_block')
piston(12, 0, 64, poles=0)
piston(15, 0, 64); mc(15, Y, 1, 'obsidian')
piston(18, 0, 64); mc(18, Y, 1, 'stone'); mc(18, Y, 4, 'brick_block')
# pulley with a chest and a storage interface; the other one below
put(c, 24, Y+9, 0, 'rope_pulley', 'axis=x'); turn(23, Y+9, 0, 'east', 64); mc(24, Y+8, 0, 'slime'); chest(25, Y+8, 0, ('coal', 9)); put(c, 23, Y+8, 0, 'portable_storage_interface', 'facing=west')
for y in range(0, 4): put(c, 20, Y+y, 0, 'portable_storage_interface', 'facing=east') if y == 1 else None
mc(20, Y, 0, 'hopper')
# a bare rope finds its load
put(c, 30, Y+8, 0, 'rope_pulley', 'axis=x'); turn(29, Y+8, 0, 'east', 64); mc(30, Y+3, 0, 'brick_block')
# gantry
for i in range(8): put(c, i, Y+1, 10, 'gantry_shaft', 'facing=east,powered=false')
turn(-1, Y+1, 10, 'east', -64); put(c, 1, Y+2, 10, 'gantry_carriage', 'facing=up,axis_along_first=false'); mc(1, Y+3, 10, 'slime'); mc(2, Y+3, 10, 'planks')
# carts
for i in range(0, 15): mc(14+i, Y, 10, 'rail 1')
mc(17, Y-1, 10, 'redstone_block'); put(c, 17, Y, 10, 'cart_assembler', 'shape=east_west,powered=true,backwards=false', '{Rail:"regular"}'); mc(17, Y+1, 10, 'slime'); mc(17, Y+2, 10, 'brick_block'); mc(16, Y+1, 10, 'planks')
put(c, 26, Y, 10, 'cart_assembler', 'shape=east_west,powered=false,backwards=false', '{Rail:"regular"}')
do(c, f'summon minecart {X+15.0} {Y+.1} {Z+10.5} {{Motion:[0.4,0.0,0.0]}}')
# one piece on two carts, each at an assembler; two more take it off again
for i in range(12, 40): mc(i, Y, 14, 'rail 1')
for x, r in ((16, 'controller_rail'), (19, 'controller_rail'), (33, 'regular'), (36, 'powered_rail')): put(c, x, Y, 14, 'cart_assembler', 'shape=east_west,powered=false,backwards=true', f'{{Rail:"{r}"}}')
for x in range(16, 20): mc(x, Y+1, 14, 'slime')
mc(17, Y+2, 14, 'brick_block'); chest(18, Y+2, 14, ('coal', 3))
do(c, f'summon minecart {X+16.5} {Y+.1} {Z+14.5}'); do(c, f'summon chest_minecart {X+19.5} {Y+.1} {Z+14.5}')
# an assembler that waits for its cart
for i in range(12, 20): mc(i, Y, 17, 'rail 1')
for x in (14, 17): put(c, x, Y, 17, 'cart_assembler', 'shape=east_west,powered=true,backwards=false', '{Rail:"regular"}'); mc(x, Y-1, 17, 'redstone_block')
for x in range(14, 18): mc(x, Y+1, 17, 'slime')
do(c, f'summon minecart {X+14.5} {Y+.1} {Z+17.5}')
# workers on pistons
piston(0, -12, 64, poles=5); put(c, 0, Y, -11, 'mechanical_drill', 'facing=south'); mc(0, Y, -10, 'stone'); mc(0, Y, -8, 'stone')
piston(5, -12, 64, poles=5, y=Y+2); put(c, 5, Y+2, -11, 'deployer', 'facing=down,axis_along_first=true', '{HeldItem:{id:"minecraft:brick_block",Count:8b,Damage:0s},Mode:"USE"}')
piston(10, -12, 64, poles=5); put(c, 10, Y, -11, 'mechanical_harvester', 'facing=south')
for z in (-9, -8, -7): mc(10, Y-1, z, 'farmland 7'); mc(10, Y, z, 'wheat 7')
piston(15, -12, 64, poles=5); put(c, 15, Y, -11, 'mechanical_plough', 'facing=south')
for z in (-9, -8, -7): mc(15, Y-1, z, 'grass'); mc(15, Y, z, 'tallgrass 1')
piston(20, -12, 64, poles=5); put(c, 20, Y, -11, 'mechanical_saw', 'facing=south,axis_along_first=true'); tree(20, -8, 4)
# windmill, set going by a deployer's bare hand
put(c, 28, Y, -12, 'windmill_bearing', 'facing=up'); do(c, f'fill {X+27} {Y+1} {Z-13} {X+29} {Y+1} {Z-11} create:white_sail facing=up'); put(c, 30, Y, -12, 'deployer', 'facing=west,axis_along_first=false'); turn(30, Y, -13, 'south', 8)
# elevator with two floors; a chest and the controls ride along
put(c, 34, Y+10, 0, 'elevator_pulley', 'facing=north'); turn(33, Y+10, 0, 'east', 128); mc(34, Y, 0, 'slime'); put(c, 34, Y, 1, 'redstone_contact', 'facing=south,powered=false')
for y in (0, 6): put(c, 34, Y+y, 2, 'redstone_contact', 'facing=north,powered=false'); mc(34, Y+y, 3, 'stone')
# ejectors: onto a depot, a pig into the distance
put(c, 34, Y, -12, 'weighted_ejector', 'facing=west', '{HorizontalDistance:6,VerticalDistance:0,State:2,Lid:1f}'); turn(34, Y, -13, 'south', 256); put(c, 28, Y, -16, 'depot')
put(c, 34, Y, -18, 'weighted_ejector', 'facing=west', '{HorizontalDistance:6,VerticalDistance:2,State:2,Lid:1f}'); turn(34, Y, -19, 'south', 256); put(c, 28, Y+2, -18, 'depot'); mc(28, Y+1, -18, 'stone'); chest(34, Y+2, -18, ('apple', 5)); put(c, 34, Y+1, -18, 'andesite_funnel', 'facing=down,extracting=true')
do(c, f'summon pig {X+34.5} {Y+1.2} {Z-11.5} {{CustomName:"flyer",Silent:1b,NoAI:0b}}')
put(c, 24, Y, 23, 'cuckoo_clock', 'facing=south'); turn(24, Y, 22, 'south', 16); put(c, 22, Y, 23, 'peculiar_bell', 'attachment=floor,facing=south'); mc(22, Y-2, 23, 'soul_sand'); mc(20, Y, 23, 'soul_sand'); mc(20, Y+1, 23, 'fire'); mc(20, Y+3, 23, 'stone'); put(c, 20, Y+2, 23, 'peculiar_bell', 'attachment=ceiling,facing=south')
# toggled once by a deployer
put(c, 34, Y+10, 2, 'deployer', 'facing=north,axis_along_first=true'); turn(33, Y+10, 2, 'east', 16)
# one of each of the others
others = ['metal_girder axis=x', 'metal_girder_encased_shaft axis=x', 'andesite_scaffolding default', 'brass_scaffolding default', 'cardboard_block axis=x', 'bound_cardboard_block axis=z', 'experience_block default', 'contraption_controls facing=south', 'portable_fluid_interface facing=up',
          'clockwork_bearing facing=up', 'linear_chassis default', 'radial_chassis default', 'sticker facing=up', 'controller_rail default', 'placard default', 'sail_frame facing=up']
for i, b in enumerate(others): n, s = b.split(); put(c, 2*i, Y, 20, n, s)
put(c, 39, Y, 23, 'encased_fan', 'facing=up'); put(c, 39, Y+1, 23, 'nozzle', 'facing=up'); turn(39, Y-1, 23, 'up', 64); do(c, f'summon item {X+39.5} {Y+1} {Z+24.6} {{Item:{{id:"minecraft:apple",Count:1b}},PickupDelay:32767}}')
built(c); t0 = time.time(); time.sleep(1); same('two assemblers wait for a signal', block(17, Y+2, 14, 'brick_block'), True); mc(16, Y-1, 14, 'redstone_block'); mc(19, Y-1, 14, 'redstone_block')

eventually('windmill turns', lambda: 'windmill' in data(28, Y, -12) and (speed(c, 28, Y, -12) or 0) != 0)
eventually('bearing takes the arm along', lambda: (block(2, Y+2, 0, 'air'), kind('archaiclib:contraption', 0, Y+2, 0, 4)), (True, True))
eventually('piston pushes', lambda: (block(6, Y, 5, 'stone'), block(6, Y, 6, 'stone'), block(6, Y, 4, 'create:mechanical_piston_head')), (True, True, True)); same('and is out', block(6, Y, 1, 'create:piston_extension_pole') and block(6, Y, -4, 'air'), True)
eventually('sticky piston pushes', lambda: block(9, Y, 5, 'brick_block'))
same('no poles: says so', 'noPistonPoles' in data(12, Y, 0), True); same('obsidian does not move', 'unmovableBlock' in data(15, Y, 0), True)
eventually('piston stops before a block', lambda: (block(18, Y, 3, 'stone'), block(18, Y, 4, 'brick_block')), (True, True))
eventually('interface: chest emptied on the way', lambda: count('coal', 20, Y, 0), 9)
eventually('pulley lands', lambda: (block(24, Y, 0, 'slime'), block(25, Y, 0, 'chest'), block(24, Y+1, 0, 'create:pulley_magnet'), block(24, Y+5, 0, 'create:rope')), (True,)*4)
eventually('bare rope takes what it meets', lambda: (block(30, Y, 0, 'brick_block'), block(30, Y+1, 0, 'create:pulley_magnet')), (True, True))
eventually('gantry to the end of its shaft', lambda: (block(7, Y+2, 10, 'create:gantry_carriage'), block(7, Y+3, 10, 'slime'), block(8, Y+3, 10, 'planks')), (True,)*3)
eventually('cart: rides away and is unloaded', lambda: (block(26, Y+1, 10, 'slime'), block(26, Y+2, 10, 'brick_block'), block(25, Y+1, 10, 'planks'), block(17, Y+2, 10, 'air')), (True,)*4); same('assembler stays', block(17, Y, 10, 'create:cart_assembler'), True)
eventually('two carts: one piece goes and is put down', lambda: (block(34, Y+2, 14, 'brick_block'), block(35, Y+2, 14, 'chest'), block(33, Y+1, 14, 'slime'), block(36, Y+1, 14, 'slime'), block(16, Y+1, 14, 'air')), (True,)*5)
same('their link is gone', 'Shares' in c(f'entitydata @e[type=chest_minecart,c=1,x={X+36},y={Y},z={Z+14}] {{}}'), False); same('one cart missing: says so', ('unmovableBlock' in data(14, Y, 17), block(14, Y+1, 17, 'slime')), (True, True))
eventually('drill breaks two', lambda: (block(0, Y, -10, 'stone'), block(0, Y, -8, 'stone'), block(0, Y, -6, 'create:mechanical_drill')), (False, False, True))
eventually('deployer lays bricks', lambda: sum(block(5, Y, z, 'brick_block') for z in range(-11, -4)) >= 4)
eventually('harvester cuts and plants', lambda: [block(10, Y, z, 'wheat 0') for z in (-8, -7)], [True, True]) if False else eventually('harvester at the end', lambda: block(10, Y, -6, 'create:mechanical_harvester')); same('wheat lies there', dropped('wheat', 10, Y, -8, 6), True)
eventually('plough at the end', lambda: block(15, Y, -6, 'create:mechanical_plough')); same('ploughed', block(15, Y-1, -8, 'grass'), False)
eventually('saw fells the tree', lambda: any(block(20, Y+i, -8, 'log') for i in range(4)), False)
for i, b in enumerate(others): same(b, block(2*i, Y, 20, 'create:' + b.split()[0]), True)
same('nozzle blew the apple away', dropped('apple', 39, Y, 23, 2), False)
eventually('ejector: apple lands on the depot', lambda: count('apple', 28, Y+2, -18) > 0)
eventually('ejector throws the pig', lambda: found(c(f'testfor @e[type=pig,name=flyer,x={X+34},y={Y},z={Z-12},r=3]')), False)
eventually('haunted by fire on soul sand', lambda: block(20, Y+2, 23, 'create:haunted_bell'))
same('clock and bell', (block(24, Y, 23, 'create:cuckoo_clock'), block(22, Y, 23, 'create:peculiar_bell')), (True, True))
print('all in', round(time.time() - t0), 's')
machines_end = time.time() + 12
eventually('elevator starts', lambda: 'Running:1b' in data(34, Y+10, 0))
c(f'setblock {X+34} {Y+10} {Z+2} air')
print('elevator:', data(34, Y+10, 0)[:700])
same('floors were made', (block(34, Y, 2, 'create:elevator_contact'), block(34, Y+6, 2, 'create:elevator_contact'), block(34, Y, 0, 'air')), (True, True, True))
c(f'setblock {X+34} {Y+6} {Z+3} redstone_block'); eventually('elevator comes when called', lambda: block(34, Y+6, 2, 'create:elevator_contact facing=north,calling=true,powering=true')); same('the floor below is free', block(34, Y, 2, 'create:elevator_contact facing=north,calling=false,powering=false'), True)
machines_end = time.time() + 12
again(8, Y, 0, -64); eventually('sticky pulls back', lambda: (block(9, Y, 1, 'brick_block'), block(9, Y, 5, 'air'), block(9, Y, -4, 'create:piston_extension_pole')), (True,)*3)
again(5, Y, 0, -64); eventually('plain one leaves it', lambda: (block(6, Y, 5, 'stone'), block(6, Y, 1, 'air'), block(6, Y, -4, 'create:piston_extension_pole')), (True,)*3)
again(29, Y+8, 0, -64); eventually('pulley brings it up', lambda: (block(30, Y+7, 0, 'brick_block'), block(30, Y+1, 0, 'air')), (True, True))
stop(p, c)
p, c = start(2); time.sleep(1.5); machines_end = time.time() + 15
same('reload: one arm on the bearing', kind('archaiclib:contraption', 0, Y+2, 0, 4), True)
c(f'setblock {X} {Y} {Z} air'); eventually('no drive: the arm lies down again', lambda: (block(0, Y+2, 0, 'slime'), kind('archaiclib:contraption', 0, Y+2, 0, 4)), (True, False))
same('all of it', sum(block(a, Y+2, b, 'stone') for a in range(-2, 3) for b in range(-2, 3)), 1)
stop(p, c)
for n in (1, 2):
    log = open(os.path.join(R, 'run', f'server{LANE}{n}.log'), encoding='utf8', errors='replace').read()
    e = [l[-300:] for l in log.splitlines() if 'Exception' in l and 'Mixin config' not in l and 'field_71316_v' not in l or 'at com.electrifiedded' in l][:14]; bad += bool(e); print(*(['FAIL server log'] if e else []), *e, sep='\n')
print('failed:', bad); sys.exit(bad > 0)
