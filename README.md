# Larpcraft

**Modern Minecraft behaviour for Beta 1.7.3 on Babric.**

[![License: GPL-3.0-only](https://img.shields.io/badge/license-GPL--3.0--only-315c38.svg)](LICENSE) [![Handbook](https://img.shields.io/badge/handbook-GitHub%20Pages-416b87.svg)](https://firstbober.github.io/larpcraft/) [![CI](https://github.com/Firstbober/larpcraft/actions/workflows/ci.yml/badge.svg)](https://github.com/Firstbober/larpcraft/actions/workflows/ci.yml)

![Generated desert village built from Beta-era blocks](docs/images/hero.png)

Larpcraft brings selected modern Minecraft features to **Minecraft Beta 1.7.3 on Babric**, using Minecraft **26.4.1** as a behavioural reference. The verified source baseline has eight feature jars and the shared core (`larpcraft`). Every feature jar has a restart-only **Feature → Enabled** switch. In multiplayer, use the same Larpcraft version and enabled feature set on both sides.

[GitHub Releases](https://github.com/Firstbober/larpcraft/releases) · [Read the handbook](https://firstbober.github.io/larpcraft/)

This page describes the verified baseline; it does not announce a release build. Any published instance bundle or jars will be distributed through GitHub Releases.

## Verified feature set

### Sprint — `larpcraft-sprint`

![Third-person player view on a forest slope](docs/images/sprint.png)

Hold Left Control, use the forward double-tap, or enable toggle mode. Sprinting changes movement speed and field of view. Food gates and exhaustion costs apply when `larpcraft-hunger` is also installed.

### Hunger — `larpcraft-hunger`

![Player holding bread with the hunger HUD visible](docs/images/hunger.png)

Adds food, saturation, exhaustion, timed eating, natural regeneration, starvation and a food HUD. Standard eating takes 32 ticks; food state is authoritative on the server in multiplayer.

### Creative — `larpcraft-creative`

![Larpcraft creative inventory with category tabs and an item grid](docs/images/creative.png)

Adds survival and creative modes, a searchable creative inventory, flight, pick-block, instant breaking without drops, and `/gamemode` plus `/defaultgamemode`. Adventure and spectator are not supported.

### Blocks — `larpcraft-blocks`

![Stone-brick construction with iron bars and glass panes](docs/images/blocks.png)

Adds the Beta 1.8 building set: four stone-brick forms, stairs and slabs, iron bars, glass panes, an oak fence gate, vines, melon and mushroom blocks.

### Food — `larpcraft-food`

![Melon plants and fruit in a field](docs/images/food.png)

Adds raw and cooked chicken and beef, melon slices and seeds, and rotten flesh. Eating these foods requires `larpcraft-hunger`; stems, recipes and world drops do not.

### Biomes — `larpcraft-biomes`

![Ocean water beside a snowy coastline](docs/images/biomes-ocean.png)

![Mycelium terrain from the biome feature](docs/images/biomes-mushroom.png)

Adds ocean, river, swamp, extreme-hills and mushroom-island biomes, frozen labels over Beta ice sheets, carved rivers, mushroom domes, swamp puddles, mycelium and ravines. New generation affects new chunks; existing chunks keep their blocks apart from documented spread and flowing-water edge cases.

### Mobs — `larpcraft-mobs`

![Enderman standing on mycelium terrain](docs/images/mobs-enderman.png)

![Cave spider on rocky terrain](docs/images/mobs-cavespider.png)

Adds endermen, cave spiders, silverfish, infested blocks and thrown ender pearls. Poison effects and other mechanics that require systems absent from Beta 1.7.3 are not included.

### Structures — `larpcraft-structures`

![Generated desert village built from Beta-era blocks](docs/images/hero.png)

![Abandoned mineshaft tunnel with rails and timber supports](docs/images/structures-mineshaft.png)

Generates abandoned mineshafts and villages without villagers. This jar requires `larpcraft-blocks`; cave-spider spawners and melon-seed loot use `larpcraft-mobs` and `larpcraft-food` when those jars are present.

## Install

The intended package format is a Prism Launcher instance zip; MultiMC can also import the same format. If a matching bundle is published, it will be available from [GitHub Releases](https://github.com/Firstbober/larpcraft/releases).

For a manual fallback, create a Babric instance for Beta 1.7.3, install the pinned loader and runtime dependencies, then put the `larpcraft` core jar and the feature jars you want in the instance's `mods` directory. StationAPI and Glass Config API are runtime dependencies; ModMenu provides the in-game configuration screen. Use the versions listed in the [compatibility handbook](https://firstbober.github.io/larpcraft/handbook/compatibility/) and jars from one matching build. Install the same Larpcraft jars and enabled features on a dedicated server and its clients.

The structures jar requires `larpcraft-blocks`. Food items need `larpcraft-hunger` to be eaten; other cross-feature behavior is described on each [feature page](https://firstbober.github.io/larpcraft/).

## Configuration and worlds

Open a feature's configuration through ModMenu or edit its GCAPI YAML file. Each feature jar exposes the restart-only **Feature → Enabled** switch; restart after changing it. Sprint and hunger have additional settings, documented in the [configuration handbook](https://firstbober.github.io/larpcraft/handbook/config/).

Back up a world before changing its enabled content. If a saved world used a feature that is now missing or disabled, Larpcraft warns and continues loading; it cannot guarantee unknown content survives saving without its jar. Client and server must use matching Larpcraft versions and enabled feature sets.

## Roadmap

| State | Scope |
|---|---|
| Verified baseline | Sprint, hunger, creative, blocks, food, biomes, mobs and structures. |
| Paused; no schedule | Wood types and horses. They are not part of this baseline. |
| Parked | Redstone components. |

## Development

See [CONTRIBUTING.md](CONTRIBUTING.md) for contributor setup and focused checks.

## License and assets

Larpcraft code is licensed under the [GNU General Public License version 3 only](LICENSE) (`GPL-3.0-only`). Tracked Mojang-derived textures and sounds are placeholders belonging to Mojang/Microsoft; they are **not covered by the code license** and are being replaced with original art. Their source and status are recorded in each module's `assets.provenance.json`.

Larpcraft is an unofficial project and is not affiliated with, endorsed by, or associated with Mojang Studios or Microsoft. Minecraft and related names belong to their respective owners.
