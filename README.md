# Create for 1.12.2 (unofficial)

Unofficial port of [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6.0 (1.21.1) to Minecraft 1.12.2, Cleanroom Loader.
Not affiliated with or endorsed by the Create team; do not report problems of this port to them.

- Needs [ArchaicLib](https://github.com/HardEvolution-team/ArchaicLib/releases) 3.49 or newer.
- Contains no asset of the original. ArchaicLib downloads the original jar into `archaic_originals/` and reads textures, models and translations from it.
- Code: MIT, copyright of the Create team kept in `LICENSE.md`. The assets of Create are All Rights Reserved.

## Download

Both jars go into `mods/`: Create from [Releases](https://github.com/HardEvolution-team/Create/releases), ArchaicLib from [its releases](https://github.com/HardEvolution-team/ArchaicLib/releases). The first start downloads the original jar (19 MB).

## Building

The build takes ArchaicLib from a folder beside this one: build it first as `../ArchaicLib`, then run `./gradlew build` here. Java 25.

Changes: `CHANGELOG.md`. State and plan (in Russian): `PLAN.md`.

- Discord: https://discord.gg/h8Se4W3BFa
- Port by electrifiedded
