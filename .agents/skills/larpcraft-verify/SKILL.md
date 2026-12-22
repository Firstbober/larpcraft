---
name: larpcraft-verify
description: Choose and run narrow Gradle or real-client/server checks for Larpcraft; diagnose failed smokes without dumping full logs or editing dev configs.
---

# Verify the changed surface

Use the smallest applicable rows after integration, not the whole list. Run from the repo root. Substitute the affected module; include callers if a contract changed.

| Change | Evidence |
|---|---|
| Pure rules/config | `./gradlew --console=plain :features:sprint:test --tests '*SprintRulesTest'`. `NO-SOURCE` isn't a pass. Inspect the module's `build/test-results/test` if counts matter. |
| Resources, metadata, remap | `./gradlew :features:sprint:build` (includes provenance). `./gradlew assetWorklist` for the artist handoff. |
| Mixin or optional dependency | `tools/lp smoke server sprint` plus the affected combination, e.g. `tools/lp smoke server sprint,hunger`. Use `core` for no features, omit the selection for all. A boot proves loading, not an exercised hook. |
| Client class loading or visuals | `tools/lp smoke client <jar>` or a comma-separated set reaches the title screen, then plays every selected jar's scenario and prints one verdict per jar; the runner fails until each verdict arrived. Inspect the screenshots a verdict names for visual work. Title alone cannot prove a HUD. |
| Sprint with optional food | `tools/lp smoke food` for the stand-in; compare with standalone sprint. This does not exercise the hunger jar. |
| Dedicated-server packets, sync and commands | `tools/lp smoke multiplayer <features>` runs one loopback pair per scenario, about 90 s each: sprint, hunger and creative share their chain (hunger's state packet and use-driven eating, sprint's threshold 13 on join and 6 after leaving, creative's `/gamemode`, flight, inventory and pick packets plus the forged requests a survival player must not get); every other selected jar gets its own pair with the companion jars it can use (`LOOPBACK_COMPANIONS` in `tools/lp_smoke.py`: blocks alone, food with blocks, mobs with blocks, structures with blocks, mobs and food). Server and client each print `LARPCRAFT-<X>-MULTIPLAYER: SERVER|CLIENT OK`. Not an observer test. |
| Toggles | `tools/lp smoke toggles`: one server boot per jar turned off, a vanilla walk and jump with the sprint/hunger/creative trio off, and mismatched clients (structures; blocks and creative) rejected before sync. Reloads one saved world with sprint disabled, missing, and restored; checks each warning and verifies the server reaches readiness. |

Use `./gradlew smokeMatrix` for subset acceptance (core alone, each single jar, each pair, all together: 38 boots for eight jars, listed by `larpcraft.allFeatures`), not a local iteration. `./gradlew assembleInstance` is packaging, not a Prism playtest.

Run `tools/lp check` before expensive boots; it checks manifests, literal declared injection methods/descriptors, and shadow/accessor fields. Smoke commands preflight selected jars automatically (manifest-only when no snapshot exists), so don't duplicate that step. Keep one integration owner for each change. Never rerun a failed check without a changed hypothesis; diagnose the existing result first.

For sprint and hunger fixture setup, reuse the dev-only `SmokeWorld` helper rather than creating duplicate setup.

## Diagnose once

- Prefer `tools/lp diagnose <run-dir-or-log>` to dumping full logs: it reports the first failure with relevant lines. Don't rerun just to capture output. Distinguish disconnect warnings from failed packet delivery; never infer delivery from a numeric registration ID.
- If a class loads on the wrong side, check `fabric.mod.json`, the mixin list and static field types. For a missed injection compare `tools/lp sig --code Class member` with the exact descriptor, target and call order. For an apparently frozen Xvfb world check focus/pause and the tick driver.
- Extend the existing `smoke/` driver for new behaviour. `SmokeChecks` verifies jar membership; `MinecraftSmokeMixin` dispatches client scenarios, `MinecraftServerSmokeMixin` owns server readiness. Wire the matching Gradle selection and runner verdict together. Assert observable outcomes on each side, keep optional classes off absent-jar paths, and fail on timeout.
- Return the command, decisive metrics, and untested cases. Keep full logs and generated worlds local.
- A block change that the client sees only in some runs: `World#setBlockMeta` picks its update path from the block id's low byte, which aliases other blocks once StationAPI numbers ids past 255, so whether a client is told depends on that run's ids. Change metadata through core `BlockStates.setMeta`, never `World#setBlockMeta`.
- Multiplayer scenarios that place or dig: the dedicated server ignores both within 16 blocks of the world spawn for a non-operator. Build the site 17+ blocks away (`spawn.x + 32`), teleport the client there and wait for x and z only: the teleport lands the client 1.62 above the feet target.
- Survival digging from a smoke client: `InteractionManager#breakBlock` only removes the block locally, and vanilla cancels its own dig progress every frame without a mouse button. Send the start through `InteractionManager#attackBlock`, then `PlayerActionC2SPacket(2, …)` a few ticks later, and wait for the server's block update; the server mines for the block's own break time (stone bricks by hand about 7 s).
- Block scenarios in singleplayer: neighbour updates run there (`isRemote` is false), so give blocks what they need before placing their neighbours: a vine pops off without its wall, and a pane's connection bits are recomputed from real neighbours.
- A loopback server scenario's deadline must outlast its client's (240 s against 120 s): the server's clock starts about a minute earlier, and the client must be the side that reports why a pair failed.
- Startup order is entrypoints, then `InitEvent` and GCAPI's config read in either order (it varies with mod order), then the registries, then packets. Anything that must see a config value belongs in a registry or packet listener; `Features.initialized` already applies each jar's toggle.
- A jar's `Feature → Enabled` is read from `<run>/config/larpcraft-<jar>/config.yml`; the runner writes `feature:\n  enabled: false` and passes the mod ids in `LARPCRAFT_SMOKE_OFF`.
- Fabric's environment stripping removes `@Environment(CLIENT)` members on a dedicated server although the merged jar contains them, so `javap` and `tools/lp api` list methods a server run cannot call (seen with `MobSpawnerBlockEntity#getSpawnedEntityId`). Read such state through NBT or a common accessor.
- The dedicated smoke server boots world seed 0 when `structures` is selected (its fixture) and the seed file's seed (1, the biomes fixture) otherwise; the runner appends `level-seed`.
- Content scenarios chain through `smoke/.../client/ScenarioChain` in the order blocks, food, biomes, mobs, structures: each `finish` hands the open game on and the last verdict carries the exit status. A new jar joins that order, the runner's `GAMEPLAY`, `LOOPBACK` and `LOOPBACK_COMPANIONS` tables, `scenarioJars` in `com.firstbober.larpcraft.smoke.gradle.kts`, and `ContentChecks`.
- While another work package is still writing its smoke package, `LARPCRAFT_SMOKE_WIP=biomes,mobs tools/lp smoke …` leaves those packages out of the run's compilation. Once shared dispatch references those packages, wait for the edit to compile instead.
- Headless boots run fine in parallel (the matrix does); play a loopback pair alone, since its verdicts depend on tick timing and a class in a mixin package (`com.firstbober.larpcraft.smoke.mixin`) must never be referenced from outside: Mixin fails the load, which on a server surfaces only as `Failed to handle packet`.
- The smoke server runs `spawn-monsters=false`, which Beta stores as difficulty 0, and `MonsterEntity#tick` marks every monster dead at 0. A dedicated scenario that spawns monsters sets `world.difficulty = 1` itself (see `MOBSMultiplayerServerSmoke`), with natural spawning still off.
- A smoke scenario that drives digging without a mouse button: vanilla cancels dig progress every tick in `Minecraft#handleMouseDown`; `MinecraftSmokeMixin` keeps it held while `MOBSGameplaySmoke#isMiningInfestedBlock`.
- StationAPI numbers blocks in entrypoint order, and that order differs between JVM runs. Compare generated content by identifier (`StructureSmoke#structureDigest`), never by raw id digests.
- Beta's `LakeFeature` reaches eight blocks past its own chunk and aborts or generates depending on decoration order. Structure cells are re-asserted in populated neighbours; terrain around a structure is not order-independent and is not compared.
- Living mobs must implement `MobSpawnDataProvider` (client `MobHandlerRegistry`); `EntitySpawnDataProvider` delivers the message but the entity never enters a client world.
