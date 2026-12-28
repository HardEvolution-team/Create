"""0.9.0: filters, brass funnel and tunnel, smart chute. Uses the helpers and the world of kinetics_test.py; not at the same time with it."""
import ast, os, re, sys, time
__file__ = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'kinetics_test.py')
src = open(__file__, encoding='utf8').read()
exec(src[:src.index('\nbuild(c)\n')])
exec(compile(ast.Module([n for n in ast.parse(src).body[1:] if isinstance(n, ast.FunctionDef) and n.lineno > src[:src.index('\nbuild(c)\n')].count('\n')
                         or isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') in ('DIR',)], []), 'helpers', 'exec'))
X -= 40
machines_end = time.time() + 40

def flt(i, n=64, up=True, m=0): return f'Filter:{{id:"{i}",Count:1b,Damage:{m}s}},FilterAmount:{n},UpTo:{int(up)}b'
def lst(*l, deny=False, data=False):
    t = ','.join(f'{{Slot:{i}b,id:"{x}",Count:1b,Damage:0s}}' for i, x in enumerate(l))
    return f'Filter:{{id:"create:filter",Count:1b,Damage:0s,tag:{{Items:[{t}],Blacklist:{int(deny)}b,RespectNBT:{int(data)}b}}}}'
def att(mode, *l):
    t = ','.join(f'{{Kind:"{k}",Value:"{v}",Inverted:{int(i)}b}}' for k, v, i in l)
    return f'Filter:{{id:"create:attribute_filter",Count:1b,Damage:0s,tag:{{Attributes:[{t}],Mode:{mode}b}}}}'
def smart(x, z, f, *l):
    chest(x, Y-1, z); chest(x, Y+1, z, *l); put(c, x, Y, z, 'smart_chute', 'default', '{' + f + '}')
def lane(x, z, n=6, end=True, nbt='', at=3, sides=True, motor=True):
    belt(x, Y, z, 'east', n, rpm=-64, motor=motor)
    for i in range(n): do(c, f'blockdata {X+x+i} {Y} {Z+z} {{Casing:1b}}')
    if end: put(c, x+n, Y, z, 'depot')
    if sides: put(c, x+at, Y, z-1, 'depot'); put(c, x+at, Y, z+1, 'depot')
    put(c, x+at, Y+1, z, 'brass_tunnel', 'default', '{' + nbt + '}')

build(c)
P, Q, S1, T = 0, 8, 16, 26
smart(0, P, flt('minecraft:coal'), ('apple', 5), ('coal', 7))
smart(3, P, lst('minecraft:apple', 'minecraft:bread'), ('apple', 5), ('coal', 7), ('bread', 2))
smart(6, P, lst('minecraft:apple', 'minecraft:bread', deny=True), ('apple', 5), ('coal', 7), ('bread', 2))
smart(9, P, att(0, ('smeltable', '', False), ('consumable', '', False)), ('gold_ore', 5), ('coal', 7), ('bread', 2))
smart(12, P, att(1, ('smeltable', '', False), ('consumable', '', True)), ('gold_ore', 5), ('coal', 7), ('beef', 2))
smart(15, P, att(2, ('in_tag', 'ingotIron', False)), ('iron_ingot', 5), ('gold_ingot', 7))
smart(18, P, flt('minecraft:coal', 4, False), ('coal', 11))
smart(21, P, flt('minecraft:coal'), ('coal', 11)); do(c, f'setblock {X+22} {Y} {Z+P} redstone_block')
smart(24, P, '', ('coal', 11))
# funnels: a chest behind, thrown out in front; onto and off a belt
floor(1, 3, Y-1, Q); chest(0, Y, Q, ('apple', 12), ('bread', 5)); put(c, 1, Y, Q, 'brass_funnel', 'facing=east,extracting=true', '{' + flt('minecraft:bread') + '}')
floor(7, 9, Y-1, Q); chest(6, Y, Q, ('apple', 3)); put(c, 7, Y, Q, 'brass_funnel', 'facing=east,extracting=true', '{' + flt('minecraft:apple', 4, False) + '}')
belt(12, Y, Q, 'east', 6, rpm=-64); put(c, 18, Y, Q, 'depot'); put(c, 14, Y+1, Q, 'brass_belt_funnel', 'facing=south,shape=pulling', '{' + flt('minecraft:flint') + '}'); chest(14, Y+1, Q-1)
item(12, Y+1.1, Q, 'flint', 9); item(13, Y+1.1, Q, 'coal', 6)
belt(22, Y, Q, 'east', 4, rpm=-64); chest(21, Y+1, Q, ('brick', 40)); put(c, 22, Y+1, Q, 'brass_belt_funnel', 'facing=east,shape=retracted', '{FilterAmount:16,UpTo:1b}'); put(c, 26, Y, Q, 'depot')
# tunnels
lane(0, S1, nbt='Filters:{north:{' + flt('minecraft:apple') + '},south:{' + flt('minecraft:coal') + '}}'); item(0, Y+1.1, S1, 'apple', 4); item(1, Y+1.1, S1, 'coal', 6); item(2, Y+1.1, S1, 'brick', 2)
lane(10, S1); item(10, Y+1.1, S1, 'apple', 9)
lane(20, S1, nbt='ScrollValue:2'); item(20, Y+1.1, S1, 'apple', 4); item(21, Y+1.1, S1, 'coal', 4); item(22, Y+1.1, S1, 'brick', 4)
lane(30, S1, nbt='Filters:{west:{' + flt('minecraft:apple') + '}}', sides=False); item(30, Y+1.1, S1, 'coal', 3)
for z in (T, T+1): lane(0, z, sides=False, nbt='ScrollValue:6', motor=z == T)  # one shaft for both
item(1, Y+1.1, T, 'apple', 3)
for z in (T, T+1): lane(10, z, sides=False, motor=z == T)
item(11, Y+1.1, T, 'coal', 8)
# the filter of a basin and of a saw
basin(20, T, AND, NUG) if 'AND' in globals() else basin(20, T, ('stone', 2, 5), ('iron_nugget', 2, 0)); do(c, f'blockdata {X+20} {Y} {Z+T} {{{flt("minecraft:apple")}}}'); mixer(20, T)
basin(24, T, ('stone', 2, 5), ('iron_nugget', 2, 0)); do(c, f'blockdata {X+24} {Y} {Z+T} {{{flt("create:andesite_alloy")}}}'); mixer(24, T)
for x, f in ((30, 'minecraft:apple'), (36, 'minecraft:planks')):
    turn(x, Y, T-1, 'south', 256); put(c, x, Y, T, 'mechanical_saw', 'facing=up,axis_along_first=false', '{' + flt(f) + '}'); put(c, x+1, Y, T, 'depot'); item(x, Y+.8, T, 'log', 1)
built(c)

def two(x, z, a, b): return count(a, x, Y-1, z), count(b, x, Y-1, z)
eventually('smart chute: one item', lambda: two(0, P, 'coal', 'apple'), (7, 0))
eventually('list allows', lambda: (*two(3, P, 'apple', 'coal'), count('bread', 3, Y-1, P)), (5, 0, 2))
eventually('list denies', lambda: (*two(6, P, 'apple', 'coal'), count('bread', 6, Y-1, P)), (0, 7, 0))
eventually('any attribute', lambda: (*two(9, P, 'gold_ore', 'coal'), count('bread', 9, Y-1, P)), (5, 0, 2))
eventually('all attributes', lambda: (*two(12, P, 'gold_ore', 'coal'), count('beef', 12, Y-1, P)), (5, 0, 0))
eventually('no attribute', lambda: two(15, P, 'iron_ingot', 'gold_ingot'), (0, 7))
eventually('exactly four at a time', lambda: (count('coal', 18, Y-1, P), count('coal', 18, Y+1, P)), (8, 3))
same('powered smart chute rests', count('coal', 21, Y+1, P), 11)
eventually('smart chute without a filter', lambda: count('coal', 24, Y-1, P), 11)
eventually('brass funnel: what the filter says', lambda: (count('apple', 0, Y, Q), count('bread', 0, Y, Q)), (12, 0))
same('too few for "exactly"', count('apple', 6, Y, Q), 3)
eventually('brass funnel beside a belt', lambda: (count('flint', 14, Y+1, Q-1), count('coal', 18, Y, Q), count('flint', 18, Y, Q)), (9, 6, 0))
eventually('sixteen at a time', lambda: re.search(r'id:"minecraft:brick",Count:(16|32|40)b', data(26, Y, Q)) is not None)
eventually('tunnel sorts', lambda: (count('apple', 3, Y, S1-1), count('coal', 3, Y, S1+1), count('brick', 6, Y, S1)), (4, 6, 2))
eventually('tunnel splits', lambda: (count('apple', 13, Y, S1-1), count('apple', 13, Y, S1+1), count('apple', 16, Y, S1)), (3, 3, 3))
def spread(): return sorted(''.join(k[0] for k in ('apple', 'coal', 'brick') if count(k, *p) == 4) for p in ((23, Y, S1-1), (23, Y, S1+1), (26, Y, S1)))
eventually('round robin', spread, ['a', 'b', 'c'])
same('a filter at the entrance keeps out', count('coal', 36, Y, S1), 0)
eventually('group of two splits', lambda: (count('coal', 16, Y, T), count('coal', 16, Y, T+1)), (4, 4))
same('synchronized: waits', count('apple', 6, Y, T), 0); item(1, Y+1.1, T+1, 'flint', 2)
eventually('synchronized: together', lambda: (count('apple', 6, Y, T) + count('apple', 6, Y, T+1), count('flint', 6, Y, T) + count('flint', 6, Y, T+1)), (3, 2))
eventually('basin makes what its filter shows', lambda: 'andesite_alloy",Count' in re.sub(r'Filter:\{.*?\}', '', data(24, Y, T)))
same('and nothing else', 'andesite_alloy' in data(20, Y, T), False)
eventually('saw: cut or passed on', lambda: (count('log', 31, Y, T), count('planks', 37, Y, T)), (1, 6))
c(f'setblock {X+3} {Y} {Z+P} air 0 destroy'); eventually('a filter drops with its block', lambda: found(c(f'testfor @e[type=item,x={X+3},y={Y},z={Z+P},r=4] {{Item:{{id:"create:filter"}}}}')))
stop(p, c)
p, c = start(2); time.sleep(1)
same('reload: filters', ['tag:' in data(6, Y, P), 'create:attribute_filter' in data(9, Y, P), re.search(r'FilterAmount:4', data(18, Y, P)) is not None, 'north' in data(3, Y+1, S1)], [True]*4)
stop(p, c)
print('failed:', bad)
