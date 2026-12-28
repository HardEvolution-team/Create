"""Writes the factory of bench4.txt as functions for the test world: tools/functions/bench/*.mcfunction"""
import os
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'functions', 'bench'); os.makedirs(D, exist_ok=True)
def out(n, l): open(os.path.join(D, n + '.mcfunction'), 'w', newline='\n').write('\n'.join(l) + '\n')
ITEMS = ['minecraft:iron_ingot', 'minecraft:cobblestone', 'create:andesite_alloy', 'minecraft:redstone', 'minecraft:gravel', 'create:cogwheel']
# belts, 24 of 20 blocks, a stone at the end: the items stand still, the belt runs
l = []; m = []
for r in range(24):
    z = -3 * r
    l += [f'setblock 0 4 {z} create:belt facing=east,part=start', f'fill 1 4 {z} 18 4 {z} create:belt facing=east,part=middle', f'setblock 19 4 {z} create:belt facing=east,part=end', f'setblock 20 4 {z} stone',
          f'setblock 0 4 {z-1} create:creative_motor facing=south replace {{ScrollValue:-64}}']
    its = ','.join('{Item:{id:"%s",Count:%db,Damage:0s},Pos:%.1ff,PrevPos:%.1ff,Angle:%d,InDirection:1}' % (ITEMS[(i + r) % 6], 16, i + .5, i + .5, i * 40 % 360) for i in range(18, 0, -1))
    m += [f'blockdata 0 4 {z} {{Inventory:{{PositiveOrder:1b,Items:[{its}]}}}}']
    # tunnels and funnels hang over some
    m += [f'setblock {x} 5 {z} create:andesite_tunnel' for x in (5, 10, 15)]
out('belts', l); out('belt_items', m)
# machines
l = []
for i in range(12):
    for j in range(3):
        x, z = 200 + i * 2, -j * 14
        l += [f'setblock {x} 6 {z} create:mechanical_press facing=south', f'setblock {x} 4 {z} create:depot default replace {{HeldItem:{{Item:{{id:"minecraft:iron_ingot",Count:16b,Damage:0s}},Pos:.5f,PrevPos:.5f,InDirection:1}}}}',
              f'setblock {x} 6 {z-2} create:mechanical_mixer', f'setblock {x} 4 {z-2} create:basin',
              f'setblock {x} 4 {z-4} create:mechanical_arm', f'setblock {x} 4 {z-6} create:deployer facing=up,axis_along_first=false', f'setblock {x} 4 {z-8} create:speedometer',
              f'setblock {x} 4 {z-10} create:mechanical_crafter facing=south,pointing=down', f'setblock {x} 4 {z-12} create:analog_lever face=floor,facing=south', f'setblock {x+1} 4 {z-12} create:fluid_valve', f'setblock {x+1} 4 {z-10} create:mechanical_pump', f'setblock {x+1} 4 {z-8} create:gearbox axis=y']
out('machines', l)
# a turning platform with 200 cogs and shafts
l = ['fill 392 6 -8 408 6 8 slime', 'fill 393 7 -7 407 7 7 create:cogwheel axis=y', 'setblock 400 5 0 create:mechanical_bearing facing=up', 'setblock 400 4 0 create:creative_motor facing=up replace {ScrollValue:16}']
out('platform', l)
for x in (0, 200, 400): out('floor%d' % x, [f'fill {x-20} 3 -72 {x+44} 3 30 stone'])
