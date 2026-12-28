# Changelog

## 0.19.0
### Changed
- Much faster drawing. Items on belts and depots, mechanical arms, deployers, crafters, funnels, tunnels, chutes, pumps, gauges, bearings, package machines, signals and most other moving parts are now drawn together, also on moving contraptions. Frames per second before and after: 24 belts with 430 items 194 -> 790, 432 machines 340 -> 1140, a turning platform with 225 cogwheels 505 -> 1400, 5184 cogwheels 185 -> 560.
- Large contraptions no longer redraw all their blocks at once when they move through light and shadow.
- Less work for the server when a large rotation network is built or changes its speed.
- Needs ArchaicLib 3.49.

## 0.18.0
### Added
- Ponder: hold W over an item of Create to see how it works. All 248 scenes of the original for 161 blocks and items, with the index, the tags and the "identify" mode. `/ponder` opens the index, `/ponder <id>` a block.
- Shafts, cogwheels, belts and most machines are drawn together instead of one by one. A wall of 5184 turning cogwheels went from 26-30 to 190-300 frames per second.
- Needs ArchaicLib 3.48.
### Differences
- ComputerCraft is left out.


## 0.17.0
### Added
- Two cart assemblers with a cart on each carry one contraption together, also over slopes. It is taken off when both carts stand on assemblers that take off.
- Station markers on maps: use a filled map on a station, once more to remove the marker.
- The menu of a factory gauge can set and change its item: click an empty gauge with an empty hand.
- While planning a bend, the rails and the paving it needs are shown, with their number when you carry too few.
- Schematic files made with Create in newer Minecraft versions: rails, belts, mechanical arms, brackets and filters keep their settings. Blocks that 1.12.2 does not have are replaced by similar ones.
- Needs ArchaicLib 3.47.
### Fixed
- Mechanical arms and brackets in turned and mirrored schematics and on turned contraptions point to the right places again.
- Mirrored bends of rails, and stations and signals beside them, are mirrored properly.
- A valve handle turned a bearing one step further than its angle.
### Differences
- Ponder was left out in this version. ComputerCraft is left out.
- A lectern controller in a schematic from a newer version is left out: 1.12.2 has no lecterns.
- Advancements for diving in netherite, armor trims and draining honey are left out: 1.12.2 has none of these.

## 0.16.0
### Added
- Trains: tracks with bends and slopes, bogeys, stations, signals, observers, schedules, train controls, doors that open at stations, travel through portals, station and train displays.
- Packages: packager, re-packager, stock link, stock ticker with its keeper, redstone requester, factory gauge, postbox, package frogport, chain conveyor, table cloths and shops, package filter.
- Schematics: table, schematic and quill, schematicannon. Rails, belts and contraption parts can be printed.
- Display board, display link, clipboard, toolbox, linked controller, wand of symmetry, worldshaper, crafting blueprint, minecart couplings.
- Brackets, copycat bars, mechanical roller, encased chutes, connected textures of casings and brass tunnels, belts between mechanical crafters.
- Potions in the mixer, sounds of running machines, sparks, 99 advancements.
- Screen for the floors of an elevator, doors open when it arrives. The sequenced gearshift limits bearings, pistons and pulleys.
- Needs ArchaicLib 3.46.
### Fixed
- A server did not start because of tooltips, and crashed near rails.
- Breaking blocks on slow contraptions took far too long.
- The models of smart chute, tracks and hidden parts overwrote each other.
### Differences
- Ponder is left out. So are ComputerCraft, station markers on maps, other bogey styles and upside-down bogeys.
- Two cart assemblers cannot carry one contraption together. Levers of other players' controls do not move.
- Schematic files made in new Minecraft versions load blocks that 1.12.2 does not have as air.
- Mechanical arms in a mirrored schematic lose their targets; the bracket does not turn when a schematic is turned.
- The menu of a factory gauge has no page to change its item: remove the gauge and place it again.
- Advancements for diving in netherite, armor trims and draining honey are left out: 1.12.2 has none of these.

## 0.15.0
### Added
- Contraptions: mechanical, windmill and clockwork bearings with sails, mechanical pistons, rope pulley, gantry shafts and carriages, minecart contraptions (cart assembler, controller rail), super glue, chassis, stickers.
- Working on contraptions: drill, saw, harvester, plough, deployer, redstone contact, storage and fluid interfaces, seats, contraption controls.
- Elevator pulley: redstone contacts beside the shaft become its floors. A signal or a click calls it; click the controls inside to go one floor up, sneak to go down. A name tag names a floor.
- Weighted ejector: sneak-click the target first, then place it.
- Copper backtank, diving helmet and boots, extendo grip, potato cannon, cardboard armor and sword, enchantments Capacity and Potato Recovery.
- Copycat panel and step, metal girder, placard, scaffolding, nozzle, cuckoo clocks, peculiar and haunted bell, cardboard and experience blocks, radiant and shadow casing, tree fertilizer, glazed berries.
- Config: sections "contraptions" and "equipment".
- Needs ArchaicLib 3.45.
### Fixed
- Black and purple squares on the mechanical piston, rails under a cart assembler and other models with vanilla pictures.
### Differences
- No screen for the floors of an elevator; doors do not open when it arrives.
- Two carts cannot carry one contraption (no couplings). Limits of the sequenced gearshift do not reach bearings and pistons.
- The bars of the extendo grip do not move. Copycat bars, netherite gear and armor trims are left out. Glazed berries have no recipe: 1.12 has no sweet berries.
### Not there yet
- Trains, packages, schematics, toolboxes, display links, linked controller, wand of symmetry, brackets, chain conveyor, mechanical roller, Ponder, advancements.

## 0.14.0
### Added
- Deployer: uses or hits with the item in its hand on the block two in front of it, on beings and on items that pass on belts and depots. A wrench on the hand switches between using and hitting. Has a filter; a signal stops it. Two that hit at each other bump their fists.
- Sequenced assembly: items that go through several machines a number of times. A bar shows how far they are, the tooltip what comes next. Precision mechanism and sturdy sheet are made this way.
- Deployer recipes: cogwheels, scraping copper tiles with an axe.
- Mechanical arm: click with it on what it shall take from or lay down at, then place it. Works with depots, belts, basins, saws, chutes, crafters, crushing wheels, deployers, funnels, blaze burners, millstones and jukeboxes. Dances to records, wears goggles.
- Sequenced gearshift: up to five instructions that start with a signal.
- Item hatch, creative crate.
- Config: range of the mechanical arm.
- Needs ArchaicLib 3.44.
### Fixed
- The recipe pages were missing in JEI: their icons were made before the items existed.
### Differences
- Deployers do not throw ender pearls.
- "Turn by distance" of the sequenced gearshift counts, but there are no pistons yet that it could move.
### Not there yet
- Weighted ejector, packages.

## 0.13.0
### Added
- Steam engine: sits on a fluid tank with fire below and water coming in, and turns the shaft two blocks away. Hold its field to set the direction. Goggles show size, water and heat of the boiler; gauges on the tank show its level.
- Steam whistle: sounds with a signal while the boiler is hot. Use another whistle on it to make it longer and deeper, a wrench for its size.
- Mechanical crafter with slot covers: grids of any size, the recipes of the crafting table and those of Create (crushing wheels). A wrench on the front turns the arrow, near an edge of the other sides it joins the slots of two crafters. The recipes are in JEI.
- Flywheel, turntable.
- Config: crafting table recipes in mechanical crafters.
- Needs ArchaicLib 3.43.
### Differences
- Only lava, fire and magma blocks heat a boiler passively: 1.12 has no campfires.
- The belts between crafters do not move while they hand on their items.
### Not there yet
- Extendo grip, potato cannon and wand of symmetry, so their recipes are missing.

## 0.12.0
### Added
- Stone palettes: cut, polished, bricks and small bricks of ten stones with slabs, stairs and walls, layered stones and pillars. Asurine, crimsite, limestone, ochrum, scoria, scorchia and veridium lie in layered deposits in new chunks.
- Copper shingles and tiles, also as slabs and stairs. They turn green with time, an axe scrapes that off.
- Windows of six woods, ornate, industrial and weathered iron windows, framed and tiled glass, all with panes.
- Sliding doors (andesite, brass, copper, train, framed glass): two side by side open together. Train and framed glass trapdoor.
- Seats in 16 colours: mobs that walk onto one sit down.
- Item vault: up to 3x3 wide and three times as long.
- Metal ladders and bars, industrial and weathered iron, railway casing, rose quartz block and tiles.
- The mechanical saw cuts blocks as the stonecutter does. Set its filter to choose one result, without it the saw takes them in turn.
- Config: deposits, the palettes as a whole, weathering of copper, monsters on seats.
### Differences
- No cut calcite, dripstone, deepslate and tuff: 1.12 does not have these stones. No windows of woods that came later.
- No waxed copper: 1.12 has no honeycomb. The config turns weathering off.
### Not there yet
- Scaffolding, metal girder, cardboard blocks.

## 0.11.0
### Added
- Fluid pipe: turns to everything that takes fluid. A wrench gives it a window, copper casing a cover. An open end draws from a source block or pours out.
- Mechanical pump: draws at its back, presses at its front, reaches 16 pipes on each side.
- Smart fluid pipe with a filter slot, fluid valve that a shaft opens and closes.
- Fluid tank: 8 buckets per block, up to 3x3 wide and 32 high, windows on and off with a wrench. Creative fluid tank.
- Spout: fills items on a belt or depot below it. Item drain: empties items that roll over it.
- Hose pulley: drains and fills lakes; one of 10000 blocks or more is endless.
- Honey and chocolate (with buckets), milk, tea and potions as fluids; bar of chocolate, sweet roll, honeyed apple, builder's tea.
- Copper casing. Casings side by side look like one.
- Recipes for spout and item drain, also in JEI. Config section "fluids".
- Needs ArchaicLib 3.41.
### Differences
- 1.12 has no kelp: the recipes of spout and hose pulley take leather. The tank takes a chest in place of a barrel.
- No honey bottles and sweet berries in 1.12, so nothing is made of them.
### Not there yet
- Brackets on pipes; encased shafts and cogwheels do not join with the casings beside them.

## 0.10.0
### Added
- Pulse repeater, pulse extender and pulse timer: hold the field on top to set ticks, seconds or minutes, use to invert them.
- Powered latch, powered toggle latch, analog lever, desk bell, redstone contact.
- Rose quartz lamp: of lamps that touch only the last one pulsed shines, a comparator reads how far away it is.
- Redstone link: sends or receives by a pair of items. Sneak and use with an empty hand, or use a wrench, to switch.
- Nixie tubes in 16 colours: the strength of a signal, or the text of a name tag along a row.
- Smart observer: watches a block, inventory, tank, belt or funnel through a filter.
- Threshold switch with its screen: on from one filling, off at another.
- Config: range of redstone links.
- Needs ArchaicLib 3.40.
### Differences
- 1.12 has no amethyst: the recipe of the pulse timer takes quartz.
### Not there yet
- Linked controller, display link; the observer for trains and the contact of elevators.

## 0.9.0
### Added
- List filter and attribute filter with their screens.
- Filter slot: tap it with an item, tap with an empty hand to clear it, hold to set the amount ("up to" or "exactly").
- Brass funnel: with a filter slot, moves up to a stack at once.
- Brass tunnel: a filter on every open side, seven ways to deal items out, joins the tunnels beside it. An empty hand takes back what it holds.
- Smart chute: with a filter slot, redstone stops it.
- The basin has a slot for the recipe filter, the saw one for its results.
- Config: ticks between two attempts of a brass tunnel.
- Needs ArchaicLib 3.39.
### Fixed
- A box stuck out of the mouth of a funnel on a wall.
### Differences
- Tags are ore dictionary names, there is no "compostable" attribute.
### Not there yet
- Tops of brass tunnels side by side do not join into one texture; the package filter.

## 0.8.0
### Added
- Encased fan: blows or sucks depending on the direction of rotation, moves mobs and items and lifts items up a chute. Through water it washes, through fire it smokes, through lava it blasts, through fire on soul sand it haunts, also items on belts and depots.
- Crushing wheels: two of them turning towards each other crush items and hurt mobs.
- Mechanical saw: cuts items (facing up) and fells trees. Mechanical drill: breaks the block in front.
- Sandpaper, plain and red: hold the item in the other hand.
- Recipe pages in JEI: crushing, cutting, washing, haunting, polishing, fan smoking and blasting.
- Config: damage of the wheels, reach and processing time of fans, bulk cutting.
- Needs ArchaicLib 3.38.
### Differences
- 1.12 has no soul fire: haunting uses fire on soul sand.
### Not there yet
- The filter slot of the saw, drills and saws on contraptions.

## 0.7.0
### Added
- Chute: items fall through it from inventory to inventory or out at the bottom; used on the side of another chute it slants. The wrench gives it a window.
- Andesite funnel: takes items out of an inventory or puts them in (sneak while placing, or use the wrench). Above a belt or depot it puts items on or takes them off. Redstone stops it.
- Andesite tunnel: over a belt, opens to belts and depots beside it and gives each of them one item of every stack. The wrench closes its window.
- Config: ticks between two items of a funnel.
- Needs ArchaicLib 3.37.
### Not there yet
- Brass funnel and tunnel and the smart chute (they need the filter slot), fans that move items up a chute, chutes encased in industrial iron.

## 0.6.0
### Added
- Mechanical belt: use the belt item on two shafts, level, at 45 degrees, upright or on its side. Dust shows whether it fits.
- Belts carry items, mobs and players, pass items on to belts, depots and basins, and drop them at an open end.
- Shafts as pulleys in the middle of a belt, andesite and brass casings, 16 colours (water washes them off).
- The wrench shortens a belt at its end and cuts it elsewhere; the belt item makes it longer and joins two.
- The mechanical press works on items on a belt, basins pour onto belts.
- Config: longest belt (20 blocks).
- Needs ArchaicLib 3.36.
### Differences
- 1.12 has no dried kelp: belts are made of leather.
### Not there yet
- Tunnels, funnels and chutes.

## 0.5.0
### Added
- Basin: holds items and fluids, pours its results into a depot (or basin) one block lower beside it; the wrench picks the side.
- Mechanical mixer: mixing recipes and shapeless crafting.
- The mechanical press works on a depot and, over a basin, compacts: compacting recipes and crafting of four or nine equal items.
- Depot.
- Blaze burner: catch a blaze (or use the empty burner on its spawner), feed it furnace fuel or blaze cakes; heats the basin above.
- Blaze cake base, blaze cake, creative blaze cake.
- JEI pages for mixing and compacting, with fluids and the heat needed.
- Config: shapeless crafting in the mixer and square crafting in the press can be turned off.
- Needs ArchaicLib 3.35.
### Not there yet
- The filter slot of the basin, potions in the mixer, filling blaze cakes with lava (needs the spout), recipes with chocolate, honey and tea.

## 0.4.0
### Added
- Recipes of the original jar: crafting, smelting, milling, pressing, casings by using an alloy on a log. Recipes that need an item or block this port does not have yet appear together with it.
- Millstone, mechanical press (items lying below it).
- Materials: andesite alloy, zinc, brass and copper with nuggets, sheets and crushed ores, rose quartz, electron tube, flour and others; experience nugget.
- Zinc ore; copper ore (1.12 has none) as long as no other mod brings one. Both can be turned off in the config, as can pressing a whole stack at once be turned on.
- JEI pages for milling, pressing and item application.
- Needs ArchaicLib 3.34.
### Differences
- 1.12 has one item for ink sac and black dye, lapis and blue dye, bone meal and white dye, cocoa and brown dye: the millstone leaves these alone, it would multiply them.
- 1.12 has no stripped logs: casings are made on ordinary logs.

## 0.3.0
### Added
- Water wheel and large water wheel (3x3 blocks), turned by the flow past the rim; planks used on a wheel change its wood.
- Copper valve handle and the 16 dyed ones: hold "use" on the number to set the angle, a short "use" turns the shaft by it.
- Needs ArchaicLib 3.33.

## 0.2.1
### Fixed
- The speed slider opened on the wrong row and could reverse a motor. Needs ArchaicLib 3.32.

## 0.2.0
### Added
- Wrench: turns parts, takes them away while sneaking, opens and closes the ends of encased cogwheels.
- Engineer's Goggles with information about speed and stress.
- Creative motor and rotation speed controller: hold "use" on the number to set the speed.
- Rotation speed controller, encased chain drive, adjustable chain gearshift, speedometer, stressometer, encased cogwheels.
- Shafts and cogwheels used on each other are placed where they fit, with a preview.
- Config file for speed limits and stress.

## 0.1.0
### Added
- Rotation network: speed, stress, overstress, breaking of parts that are driven against each other or too fast.
- Shaft, cogwheel, large cogwheel, gearbox, vertical gearbox, clutch, gearshift, creative motor, hand crank, andesite and brass casing, encased shafts.
- Textures, models and translations come from the original 1.21.1 jar, which ArchaicLib downloads.
