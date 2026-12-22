# Larpcraft Backport — Plan

Backport modern Minecraft features to **Beta 1.7.3** on **Babric**.
One jar per feature, one thin shared framework jar, one assembled pack.

**0.1.0 release candidate:** eight feature jars under the Larpcraft IDs; wood and horses are deferred. The Prism instance builds, all eight singleplayer scenarios pass, and the structures loopback agrees on the client and server. The README and Pages handbook cover the same feature set. The Pages workflow builds on `main` and deploys the resulting artifact in a separate job. Launcher import remains a manual check.

Status: **M2 content done** (2026-12-22), after M2a blocks (2026-12-21) and M1 player systems (2026-12-20). The five content jars — blocks, food, biomes, mobs and structures — each pass their unit tests, the standalone server, the singleplayer content chain and a dedicated loopback pair, and all 38 jar subsets boot (core alone, each jar, each pair, all together; `smokeMatrix` runs through `tools/lp`). Decisions taken during integration: structure cells are re-asserted in populated neighbours because Beta's lake feature reaches eight blocks past its chunk; the structures loopback compares structure cells by identifier, since StationAPI numbers blocks in entrypoint order and Beta's lake terrain depends on decoration order; living mobs use StationAPI's `MobSpawnDataProvider`. Remaining manual checks: a second client observing mode, flight and sprint state, and a Prism playtest of `:pack:assembleInstance` (now with the content jars).

## 1. Goal

- Target: Minecraft b1.7.3 singleplayer and dedicated multiplayer, Babric loader, StationAPI. Singleplayer runs a local world on the client, not an integrated server.
- Reference: Minecraft **26.4.1** (latest release, 2026-12-17) — first fully un-obfuscated era.
- Reference is **behavioural**: match 26.4.1 mechanics and constants; structure is ours.
- Output: `larpcraft-core.jar` + `larpcraft-<feature>.jar` per feature, assembled into a Prism/MultiMC instance.

## 2. Ground truth (verified 2026-12-19)

| Fact | Evidence |
|---|---|
| Mojang removes obfuscation from the first snapshot after Mounts of Mayhem; EULA unchanged; `LICENSE` file in jar | minecraft.net article, 2025-10-29 |
| 26.4.1 version json has only `client`/`server` downloads — no mappings; Java 25 required | piston-meta `26.4.1.json` |
| 26.4.1 jar: class major 69, `META-INF/LICENSE`, full debug info (LocalVariableTable, LineNumberTable, MethodParameters) | `javap -v`: `FoodData` 14 LVT, `LivingEntity` 413 LVT, `LocalPlayer` 114 LVT |
| Vineflower 1.12.0 on JDK 25 decompiles it in ~20 s: 7537 source files, real names throughout, 3 methods failed | `gradle reference` → `tools/reference/26.4.1/` |
| A mod "doesn't contain a substantial part of our copyrightable code or content" | Minecraft Usage Guidelines, "Extended functionality and modifications" |
| b1.7.3 is `old_beta` in the Mojang manifest → Loom downloads it without a launcher | piston-meta `version_manifest_v2.json` |
| `net.glasslauncher:biny:b1.7.3+e0778a3` are **Yarn-style**, near-complete: 678/679 classes, 2577/2582 methods, 2761/2761 fields named | `mappings.tiny` in the biny jar |
| b1.7.3 names in play: `entity.player.PlayerEntity / ClientPlayerEntity / ServerPlayerEntity / PlayerInventory`, `entity.LivingEntity`, `item.FoodItem` (`healthRestored`, `meat`), `client.input.Input`, `client.option.GameOptions / KeyBinding`, `client.render.GameRenderer#getFov`, `client.gui.hud.InGameHud`, `client.gui.screen.Screen`, `network.packet.s2c.play.HealthUpdateS2CPacket`, `server.PlayerManager / MinecraftServer / command.ServerCommandHandler` | biny `mappings.tiny`, `javap` on the named jar |
| StationAPI `2.0.0-alpha.6.5` (2026-11-11), MIT, ships as one 32 MB fat jar; modules: registry-api, flattening, renderer, worldgen, entities, dimensions, recipes, networking, container, nbt, gui, effects, achievements, player-api, armor, keybindings, localization, datafixer, blockentities, world-events, biome-events, resource-loader, registry-sync, vanilla-fix, … | maven.glass-launcher.net metadata; `develop` tree |
| StationAPI flattening: BlockStates, 2^31-1 blocks/items, custom world height, in-game vanilla-save converter, data-driven blockstates/models/recipes/tags/lang | StationAPI wiki "Flattening"; stationapi.wiki "Project Structure" |
| Toolchain: upstream `fabric-loom` 1.17.20 (needs a **JVM 21+ Gradle daemon**) + `babric:babric-loom-extension` 1.17.5; Gradle 9.7.1 wrapper; mod code compiles and runs on the **Java 17** toolchain | probe build of the template; `gradle/gradle-daemon-jvm.properties` |
| Loom 1.17 remaps mixins without refmaps: annotations are rewritten at `remapJar` (`tick` → `method_2171`, `TitleScreen` → `class_197`) | `javap -v` on the remapped smoke jar |
| Ecosystem: GCAPI 3.2.5, ModMenu 1.1.1, Always More Items 1.10.4 (optional) | maven metadata; StationAPI `gradle.properties` |
| GCAPI 3.2.5 (`gcapi3`): annotation-driven YAML configs — `@ConfigRoot`, `@ConfigCategory`, `@ConfigEntry` with `multiplayerSynced`, `minValue`/`maxValue`, `requiresRestart`; load/save/modify listeners; server sync through its own packets and join mixins; ships a config screen and registers a ModMenu `ConfigScreenFactory` (`custom.modmenu:api`) | `javap` on `GlassConfigAPI-3.2.5.jar`, its `fabric.mod.json` |
| 26.4.1 charges sprint distance at `ServerPlayer#checkMovementStatistics` (on-ground branch, inline `0.1F`) and sprint jumps at `#jumpFromGround` (inline `0.2F`); `FoodConstants#EXHAUSTION_SPRINT` / `#EXHAUSTION_SPRINT_JUMP` are declared but unused; `Player#causeFoodExhaustion` does nothing while `invulnerable` | `tools/reference/26.4.1/`, read 2026-12-19 |
| Prism instance: `babric/prism-instance` release `ebff13d` (loader 0.19.5, LWJGL `2.9.4+legacyfabric.17`) | `mmc-pack.json`, `patches/*.json` |
| Local: JDK 17/21/25 toolchains; Xvfb + Mesa llvmpipe (GL 4.6) runs the dev client | `smokeClient -Plarpcraft.display=:99` |
| Kotlin files cannot be mixins (no official plugin) — moot, Java chosen | Fabric wiki "Using Kotlin with Fabric" |

## 3. Decisions (locked)

| Decision | Choice |
|---|---|
| Language | **Java 17** everywhere. No Lombok. |
| Reference version | **26.4.1** for every feature. Older versions only to explain *why* a mechanic exists, never as spec. |
| Assets | Mojang-derived textures/sounds ship as **placeholders**, each tracked in `assets.provenance.json` for the artist to repaint. Code is always original. |
| First scope | Scaffold + `sprint` + `hunger` + `creative` |
| Config | **One on/off entry per jar, `Feature → Enabled`**: off behaves as if the jar were absent, after a restart. Larpcraft warns instead of blocking a world that used the feature. Back up the world before changing its enabled content. Other entries: 26.4.1's own options, plus hunger and sprint hunger-cost values. No presets or per-world settings. |
| Naming | Project/root and core mod id `larpcraft`; feature mod ids `larpcraft-<theme>` (for example `larpcraft-mobs` and `larpcraft-structures`), never version-prefixed. Asset namespaces match mod ids. Maven group and Gradle convention plugin namespace: `com.firstbober.larpcraft`; Java/Kotlin packages: `com.firstbober.larpcraft.<module>`. |
| Versions | b1.7.3 only. Core stays version-agnostic where it costs nothing. |
| License | First-party mod code is licensed `GPL-3.0-only`. Mod jars carry the license and asset provenance; Mojang-derived placeholders are not covered by the code license. |

## 4. Repository layout

```
larpcraft/
├── settings.gradle.kts, gradle.properties, gradle/libs.versions.toml   # single version catalog
├── gradle/gradle-daemon-jvm.properties                                  # Gradle runs on 21
├── build-logic/                  # precompiled convention plugins (Kotlin DSL)
│   ├── com.firstbober.larpcraft.mod           #   every Babric module: Loom, Java 17 toolchain, deps, provenance check
│   ├── com.firstbober.larpcraft.smoke         #   + smokeServer / smokeClient run configurations
│   ├── com.firstbober.larpcraft.pack          #   assemblePack, zipInstance
│   ├── com.firstbober.larpcraft.tools         #   reference (download + Vineflower), assetWorklist
│   └── com.firstbober.larpcraft.repositories  #   shared repository list
├── core/                         # → larpcraft-0.1.0.jar (mod id "larpcraft")
├── features/{sprint,hunger,creative}/   # → larpcraft-<feature>-0.1.0.jar
├── smoke/                        # dev-only: LARPCRAFT-SMOKE assertions + run configs (never shipped)
├── pack/                         # build/pack: mods/ + Prism instance; build/distributions/*.zip
├── tools/                        # reference/26.4.1 (gitignored Mojang code), asset worklist
└── docs/
    ├── plan.md                   # this file
    ├── names.md                  # Mojang 26.4.1 ↔ BIN b1.7.3 crosswalk
    └── features/<name>.md        # one spec per feature
```

Module anatomy: `build.gradle.kts` (plugin + `larpcraftMod { modId }` + project deps), `assets.provenance.json`,
`src/main/java`, `src/main/resources/{fabric.mod.json, <modId>.mixins.json, assets/<modId>/…, data/<modId>/…}`.

## 5. Layering and rules

```
L0  Babric loader, StationAPI, GCAPI, ModMenu        (external)
L1  larpcraft-core                                     (library: contracts, hooks, helpers)
L2  system features: sprint, hunger, creative        (hard-depend on core)
L3  content features: blocks, items, mobs, biomes    (later; hard-depend on core only)
```

1. **Core is a library, not a game system.** Share data contracts, NBT attachments and hooks only when features need them. Use StationAPI typed packets and per-feature GCAPI roots directly.
2. **A contract lives where both sides can see it.** When jar X must feed system Y, the registry goes in core: X registers, Y consumes. If Y is absent, vanilla b1.7.3 behaviour applies. Content jars never hard-depend on system jars.
3. **Systems that are features stay features.** `GameMode`/`Abilities` *state* is a core contract; creative *behaviour* lives in `larpcraft-creative`.
4. **StationAPI before core, core before mixin.** Inject into vanilla only for behaviour private to one feature.
5. **One jar owns one injection point.** The second jar needing it turns it into a core event.
6. **Both sides.** One jar serves client and server; every feature jar must be present on both.
7. **Behaviour-equivalent, not structure-equivalent.** Port 26.4.1 results and constants without porting subsystems until a second consumer needs them.
8. **Reimplement, never paste.** Reference code is read, not copied. `tools/reference/` is gitignored and never leaves the machine.

Build rules:

- **Use `implementation(project(path = ":core", configuration = "namedElements"))` for sibling modules.** Loom's default variant points at the intermediary production jar, which cannot run on the named dev classpath. Pack assembly uses `remapJar` outputs.
- **StationAPI event listeners are `public static`** unless the class registers a privileged `MethodHandles.lookup()`.
- **`InitEvent` order is not dependency order** (features ran before core in the smoke run): core contracts must be safe as static initializers, never initialized in core's own `InitEvent`.
- **Attachment types belong to the jar that owns the data.** Register them before reading any player data, but after config load for optional features. `LarpcraftCore` registers only core's own (`Abilities`).
- **Core mixins own shared injection points** and dispatch to listeners: `ServerMovement` (accepted movement packets on a dedicated server), `PlayerAttack` (melee hits around the target's damage call), `PlayerDamage` (a player's damage, with a veto). Features listen through core rather than adding another mixin at the same point.
- **Commands are core `Commands` roots.** b1.7.3 has no registry, so core's hook in `ServerCommandHandler#executeCommand` offers each line to the registered roots first; a singleplayer chat line reaches the same roots through a local context.
- **Dedicated-server-only classes load only on the server.** Fabric Loader refuses `ServerPlayerEntity`, `ServerPlayNetworkHandler` and `MinecraftServer` on a client (`Cannot load class … in environment type CLIENT`), and the verifier loads them for a cast, an `instanceof` or an assignability check. Code that names them lives in a class that only the `stationapi:event_bus_server` entrypoint loads (`SprintDedicated`, `HungerDedicated`), and common code reaches it through a hook field.
- **Feature mixins preserve the vanilla path.** Prefer `@Inject`; use an argument modifier when the call needs to remain intact. Avoid `@Overwrite` or `@Redirect`.
- **Non-cube blocks use StationAPI baked JSON models, never a hand-written renderer.** Beta's `BlockRenderManager` is a closed 18-type dispatch whose renderers compute UVs from the fixed `terrain.png` grid, which StationAPI's stitched atlas replaces; a custom renderer would bake in that assumption. A content jar ships original `blockstates/` + `models/block/` JSON under `assets/<id>/stationapi/` (StationAPI's finders keep the identifier's namespace and prefix `stationapi/`) and references the shared parents as `minecraft:block/...`: a parent that cannot be loaded is silently replaced by a vanilla marker. Blocks whose metadata carries properties implement core `MetaBlock`; the bridge is one core injection at `FlattenedChunk#getBlockState`, because every chunk is a `FlattenedChunk` and its override wins over `Chunk`'s. `BooleanProperty` defaults to `true`, so a block declares its real default state. First used by `larpcraft-blocks`.
- Convention plugins that add Loom runs must apply before the module script body runs (`com.firstbober.larpcraft.smoke`), because Loom materializes runs in its afterEvaluate.
- **GCAPI 3.2.5's server config sync is repaired in core** (`GcapiConfigSyncMixin`). `GCCore.loadServerConfig` hands the `@ConfigRoot` annotation where `loadModConfig` expects the config object, and no reload copies the handlers' values into the config object's fields. Core therefore depends on `gcapi3`; feature jars keep reading their config fields.

## 6. Core contract surface (v0, grows only on demand)

| Contract | Consumer | Provider |
|---|---|---|
| `Features` — `isLoaded(id)` (jar present), `isInitialized(id)` (entrypoint ran), `markInitialized(id)` | all modules, smoke | core (done) |
| `PlayerData` — NBT-backed attachments on `PlayerEntity`, copied on respawn; a feature registers its own type from its entrypoint | sprint, hunger, creative | core (done) |
| `GameMode` + `Abilities` state (enum; invulnerable/flying/mayFly/instabuild/mayBuild) | hunger (hide bar), sprint (no exhaustion in flight) | creative |
| `FoodProperties` registry: item → nutrition, saturation, meat, alwaysEdible | hunger | core (done); vanilla foods seeded by hunger, content jars later |
| `FoodState`: read food level and report exhaustion; hunger registers the provider and applies its `exhaustionMultiplier` | sprint, hunger | core; no gate or charge without a provider |
| `PlayerDataTracker` — shared entity data: sprint flag (bit 3), item-use ticks (entry 30) | sprint, hunger, creative | core (done) |
| `PlayerDamage` — a player's damage, with a veto before and the outcome after | hunger (cost), creative (invulnerability) | core (done) |
| `ServerMovement` — one event per accepted movement packet on a dedicated server | sprint, hunger | core (done) |
| `PlayerAttack` — a player's melee hit, with the target's velocity around the damage call | sprint, hunger | core (done) |
| `Commands` — root commands offered to Larpcraft before b1.7.3's fixed chain; a local context serves singleplayer chat | creative (`/gamemode`, `/defaultgamemode`) | core (done) |
| `MetaBlock` — a block's metadata as `BlockState` properties (`appendProperties`, `stateFromMeta`, `metaFromState`); one core hook makes every world lookup return the state the metadata names, so baked models vary by metadata | blocks (fence gate, panes) | core (done) |
| HUD rows: each jar picks its own injection point in `InGameHud#render` (hunger draws after the air row, creative blanks the heart icons) | hunger, creative | per-feature mixins |
| Typed packets on StationAPI `PacketRegisterEvent` | all | StationAPI directly |
| World-generation stages: terrain and carve events around Beta's overworld chunk generator (a jar's own mixin until a second consumer); structure and decoration writes on StationAPI `WorldGenEvent.ChunkDecoration` | biomes; structures | per-feature mixins, moved to core with the second consumer |
| Config | sprint, hunger | each jar: its own GCAPI `@ConfigRoot` (§8.5); core only carries GCAPI's server-sync repair (§5) |

Feature specs in `docs/features/` name the contracts they need; a contract enters core only with two consumers.

## 7. Feature specs

`docs/features/<name>.md` is the source for implementation (§8.1). Each is drafted against 26.4.1 with javap-verified b1.7.3 hooks; `blocks` consumes core `MetaBlock` (§6), the others nothing beyond §6.

- **sprint** (`docs/features/sprint.md`) — Left Control by default, hold or toggle, 7-tick forward double-tap; 1.30× movement acceleration and 1.15× FOV. Config in `config/larpcraft-sprint/config.yml` or ModMenu. With a hunger provider, default food gate is > 6, ground distance costs 0.1/m and a sprint jump costs 0.2. Without one there is no gate or cost.
- **hunger** (`docs/features/hunger.md`) — food 20 / saturation 5 start; `eatTicks` (32) eating that vanilla's use packets drive on a server, with one cancel packet; exhaustion step when > 4 and one multiplier for every source; fast regeneration (10 ticks) and ordinary regeneration (80 ticks, food ≥ 18); starvation cadence per difficulty; Peaceful regeneration replaces vanilla's; a state packet carries food, saturation and starvation death; every b1.7.3 food valued from 26.4.1. Golden apple effects and hunger-tinted sprites are deferred to an effects feature. Config: 11 server-synced entries in drain / regeneration / starvation / eating, all defaulting to 26.4.1.
- **creative** (`docs/features/creative.md`) — SURVIVAL and CREATIVE only (adventure/spectator rejected); flight toggle on double-jump within 7 ticks; invulnerable, no fall damage, instant break without drops, instabuild; reach 5.0 via StationAPI `PlayerEvent.Reach`; own creative `Screen` (no Always More Items dependency); server-resolved pick block; `/gamemode` + `/defaultgamemode` through core Commands; world default through `WorldPropertiesEvent`.
- **blocks** (`docs/features/blocks.md`) — the Beta 1.8 building blocks: stone bricks ×4, stone-brick and brick stairs/slabs, iron bars, glass panes, oak fence gate, vine, melon, red/brown mushroom block and stem, each with its item. Cubes, bars, panes and the gate are baked JSON models; stairs, slabs and the vine keep Beta's renderers; the gate and panes carry their metadata as block-state properties through core `MetaBlock`. Caps drop 0/1/2 small mushrooms at 7/9, 1/9, 1/9; the stem and the pane drop nothing; the melon's slice drop waits for M2b. No config, packet or gameplay system.
- **food** (`docs/features/food.md`) — raw/cooked chicken and beef, melon slice, melon seeds with their stem, rotten flesh: 26.4.1 values through core `FoodProperties`; furnace recipes; the melon's 3–7 slice drop and the zombie's drop wired at runtime. Inert without `larpcraft-hunger` except for eating.
- **biomes** (`docs/features/biomes.md`) — ocean, river, swamp, extreme hills, mushroom island and the frozen labels over Beta's terrain, with carved rivers, mushroom domes, puddles, mycelium and ravines.
- **mobs** (`docs/features/mobs.md`) — enderman with ender pearl, cave spider, silverfish and the infested blocks; models re-created; 26.4.1 sounds and textures as placeholders.
- **structures** (`docs/features/structures.md`) — abandoned mineshafts and villages from M2a blocks, placed by 26.4.1's region rules and written through StationAPI's decoration event.

## 8. Workflow per feature

### 8.1 Spec first — `docs/features/<name>.md`
Behaviour in 26.4.1 (rules with `Class#member` citations) · constants · target hooks in b1.7.3 (javap-verified BIN names; mechanism per hook) · networking · assets · core contracts · acceptance checks · deviations.

### 8.2 Implement
core contract (if two consumers) → mixins (Java, `defaultRequire = 1`) → logic → resources (`assets/<id>/stationapi/{lang,textures,blockstates,models}`, `data/<id>/stationapi/{recipes,tags}`) → smoke assertions.

### 8.3 Asset provenance (artist hand-off)
Each module has `assets.provenance.json`:

```json
{ "schema": 1, "assets": [
  { "path": "assets/larpcraft-hunger/textures/gui/hunger/full.png",
    "origin": "mojang", "source": "26.4.1:assets/minecraft/textures/gui/sprites/hud/food_full_hunger.png",
    "status": "placeholder" },
  { "path": "assets/larpcraft-creative/icon.png", "origin": "original", "status": "final" }
] }
```

- `checkAssetProvenance` (part of `check`) fails when a binary file under `src/main/resources/assets/` is undeclared, a declaration has no file, a non-Mojang asset is a placeholder, a Mojang asset has no `source`, or the schema is not 1. Verified on all seven failure paths.
- `gradle assetWorklist` → `build/reports/asset-worklist.md`: every placeholder by module with source path and pixel size.
- Repainting = overwrite the file, flip `status` to `final`.
- A placeholder is the reference version's own file wherever one exists (byte-identical, verified against the reference jar), so the mod can be compared in game before repainting; a derived placeholder, where 26.4.1 has no file, records in `source` how it was derived.

### 8.4 Commands
Run from the repo root. `tools/lp` requires Python 3.11+ and uses the wrapper; client smokes also need `xvfb-run`. See `.agents/skills/larpcraft-port/SKILL.md` for targeted lookup examples and `.agents/skills/larpcraft-verify/SKILL.md` for check selection and diagnostics.

| Command | Effect |
|---|---|
| `tools/lp brief hunger` | locate spec sections, existing classes and mixin owners for a feature; narrow with `--rules 1,3-4` and `--checks 2` |
| `tools/lp api 'PlayerEntity#*'` | list exact declared JVM members (12 per query); add `--parents` to include superclass declarations |
| `tools/lp prepare` | rebuild the local index of named Beta and mod API classes/sources for lookups; add `--reference` to include the modern reference |
| `tools/lp check` | check manifests, literal declared injection methods/descriptors, and shadow/accessor fields |
| `tools/lp diagnose <run-dir-or-log>` | report the first failure with relevant lines from a smoke run directory or log |
| `tools/lp checkpoint hunger --state ... --evidence ... --next ...` | save local ignored progress notes (each value ≤300 characters); read with `checkpoint hunger` or `brief hunger` |
| `./gradlew build` | compile, remap, provenance check for every module |
| `./gradlew :features:sprint:test` | sprint rule and config tests |
| `tools/lp smoke server` | dedicated boot with all features; append `core` or a comma-separated subset to narrow |
| `./gradlew smokeMatrix` | `smokeServer` for core alone, each single jar, each pair and all jars together (38 boots) |
| `tools/lp smoke client sprint` | actual singleplayer sprint without a food provider |
| `tools/lp smoke food` | singleplayer sprint with a test-only provider for the food gate and exhaustion |
| `tools/lp smoke client hunger` | hunger scenario in a fresh singleplayer world: every food, cake, drain, regeneration, starvation, death, respawn copy, sprint gate; screenshots of the HUD and of eating |
| `tools/lp smoke multiplayer` | loopback pair with every jar: hunger first (server-set food 14 reaches the client, the client's use packets make the server eat an apple), then sprint on the same connection (threshold 13 vs 6, accepted movement, refusal at food 0, local config restored); no manual config edits |
| `gradle reference` | download (sha256-pinned) + Vineflower-decompile 26.4.1 into `tools/reference/26.4.1/` |
| `gradle assetWorklist` | repaint TODO list |
| `gradle assembleInstance` | `build/pack/mods`, Prism/MultiMC instance in `build/pack/instance`, zip in `build/distributions/` |

### 8.5 Config
- **One GCAPI root per jar** (`@ConfigRoot`, YAML), reachable from ModMenu. Core has no configuration screen.
- **One on/off entry per jar: `Feature → Enabled`.** The switch applies only at startup. A disabled jar adds no gameplay content or behavior. Multiplayer requires the same enabled set; Larpcraft rejects mismatches at login before StationAPI syncs registries.
- **Login carries the enabled set.** The client sends its eight feature flags in the login hello packet's dimension byte (`FeatureSync`, fixed append-only bit order: sprint, hunger, creative, blocks, food, biomes, mobs, structures). The server compares before StationAPI's registry sync and disconnects with both sides' differences; a client that sends none counts as having none.
- **Defaults are 26.4.1.** Every entry names the reference member it mirrors; acceptance checks run at defaults.
- **Gameplay entries are server-synced** (`multiplayerSynced = true`): GCAPI delivers the server's values at login, so client-side prediction matches server decisions; local values apply in singleplayer and again after leaving a server. Client-only entries are not synced.
- **When other settings apply.** Singleplayer: live from the config screen. Dedicated server: read from the server's file at start; file edits apply on restart.
- **Numeric limits.** GCAPI rejects malformed values. Sprint clamps valid numeric input to the documented effective ranges at use, without rewriting the player's file.
- **Rule functions are pure and unit-tested** with defaults and at least one non-default value per entry; knob wiring needs no server boot.
- **No presets, no per-world settings.**
- **Scope.** 26.4.1's own options plus the hunger and sprint hunger-cost values. Everything else 26.4.1 holds constant stays constant in Larpcraft.

## 9. Verification (per change, cheapest first)

0. `gradle test` — unit tests on pure rule functions (gates, hunger tick, config entries) at default and non-default settings. No server boot.
1. `gradle build` — compile, mixin remap, provenance.
2. `gradle smokeServer` — prints `LARPCRAFT-SMOKE: OK modules=[…]` and exits 0, or `LARPCRAFT-SMOKE: FAIL […]` and fails the build (verified). ~35 s cold, ~12 s warm.
3. `./gradlew smokeMatrix` — one dedicated-server boot for core alone, each single jar, each pair of jars and all jars together (38 boots for eight jars), derived from `larpcraft.allFeatures`; each asserts the selected jars and no others. A pair is the smallest combination in which two jars can meet at one hook.
4. `gradle smokeClient -Plarpcraft.display=:99` under `Xvfb :99` — `LARPCRAFT-CLIENT-SMOKE: OK … screenshot=…`, or FAIL/TIMEOUT with non-zero exit; screenshot inspected for HUD/GUI changes.
5. Multiplayer smoke (§8.4) — server and client each print `LARPCRAFT-MULTIPLAYER-SMOKE: … OK`: the server saw the accepted start, charged its cost and refused the start at food 0; the client read the server's `minFoodToSprint` after joining and its own after leaving.
6. `gradle assembleInstance`, then play in Prism — final acceptance per feature.

## 10. Roadmap

| Milestone | Deliverable | Exit criteria |
|---|---|---|
| **M0 Skeleton — done** | settings, catalog, five convention plugins, `core`, three feature modules, `smoke`, `pack`, `tools`, specs | `gradle build` green · `smokeServer` OK · `smokeClient` OK with title-screen screenshot · `assembleInstance` yields instance + zip with StationAPI, GCAPI, ModMenu and 4 Larpcraft jars · 26.4.1 decompiled |
| **M1a sprint — done** | core state and food contracts, sprint gameplay, GCAPI settings with working server sync, gameplay and multiplayer smokes, subset smoke matrix | sprint works standalone and on a dedicated server; the smoke-only food provider covers the gate and the costs; all eight subsets boot |
| **M1b hunger — done** | hunger end to end, vanilla food values, hunger config, gameplay and multiplayer smokes | all b1.7.3 foods eatable with duration; regen/starve/peaceful; HUD; multiplayer sync; knob unit tests (13) |
| **M1c creative — done** | gamemode, flight, instabuild, creative inventory, `/gamemode` | survival↔creative switch in singleplayer and on a dedicated server; world default persisted (gameplay, loopback and toggle smokes pass) |
| **M2a blocks — done** | `larpcraft-blocks`: the Beta 1.8 building blocks (stone bricks ×3 + chiseled, stone-brick and brick stairs/slabs, iron bars, glass panes, fence gates, vines, melon and mushroom blocks) with their items | spec against 26.4.1; every block and item registered through StationAPI `Registry.register`; 13 placeholder textures declared in `assets.provenance.json`; baked models plus core's metadata bridge; `tools/lp smoke client blocks`, `creative,blocks` and `multiplayer blocks` pass, and the eight dedicated-server subsets containing the jar boot |
| **M2b food — done** | `larpcraft-food`: raw/cooked chicken and beef, melon slice and seeds, rotten flesh; values feed core `FoodProperties`, so the jar needs `larpcraft-hunger` to do anything but exist | food values match 26.4.1 with hunger installed; inert without it (7 unit tests; gameplay and loopback smokes) |
| **M2c biomes — done** | `larpcraft-biomes`: ocean, river, swamp, extreme hills, mushroom island; ravines | new chunks use the biome set; old chunks unchanged (19 unit tests; seed-1 sites, reload and loopback smokes) |
| **M2d mobs — done** | `larpcraft-mobs`: enderman, cave spider, silverfish | spawn, AI, drops; silverfish needs M2a's infested block (6 unit tests; gameplay and loopback smokes: infested stone by hand in 24 ticks, three mobs and a pearl tracked to a client) |
| **M2e structures — done** | `larpcraft-structures`: abandoned mineshafts and villages (no villagers; strongholds dropped with the End on 2026-12-21) | generates from M2a blocks only; absent without that jar (unit tests; seed-0 presence and absence smokes; loopback structure digest equal on both sides) |
| **M2.1 toggles and naming — done** | content jars renamed to theme ids (`larpcraft-blocks`, `larpcraft-food`, `larpcraft-biomes`, `larpcraft-mobs`, `larpcraft-structures`); every jar has a restart-only `Feature → Enabled`, captured after the config load; core's world feature record warns and loads; the client's eight feature flags travel in the login hello packet and the server rejects a differing set before registry sync | 91 unit tests; `tools/lp smoke toggles` passes (eight single-jar-off boots; the trio off on both sides with a live config flip ignored; clients with structures and with blocks+creative off rejected before admission, both sides named; one saved world reloaded with sprint disabled, missing and restored, each warning checked); food loopback three times, blocks loopback, the sprint/hunger/creative chain, the stand-in and the blocks+food content chain pass |
| M4 — deferred | wood types and horses | Deferred; redstone components are parked. |

## 11. Risks and open items

| Risk | Mitigation |
|---|---|
| StationAPI is `2.0.0-alpha` — API churn | pin exact version; isolate StationAPI touches behind core where cheap; bump deliberately |
| Future content jars may make saves depend on the pack | use the subset matrix for boot compatibility; test affected saves before removing a content jar |
| Mixin conflicts between our jars and other Babric mods | rules 4–5; smoke-run with the full pack, not single jars |
| Flattening changes world format | Larpcraft remembers which features a world was saved with and warns if one is now disabled or missing. It does not block the load or guarantee that unknown content survives saving. |
| Legal: Mojang code/content in jars | code original; assets tracked as placeholders; `tools/reference/` gitignored; mod requires owning the game |
| StationAPI numbers its managed packets in registration order, and that order differed between runs and between the dev client and the dev server (ids 7–17); the client may print `Bad packet id` for StationAPI packets that arrive while it is leaving a server | `larpcraft-sprint:sprint` sat at id 6 on both sides and decoded in every run; every new Larpcraft packet joins the multiplayer smoke before it ships |
| Vanilla's hurt window ignores an equal or smaller damage within 10 ticks of the previous one; Beta health is whole-numbered | gameplay rules assume real intervals; smoke scenarios shorten intervals but read damage after the window, and fractional regeneration goes through a saved carry |
| A client and server with different features may disagree about registered content or gameplay | Use matching Larpcraft versions and enabled features. Login rejects a mismatch before registry sync; gameplay settings still follow the server after joining. |
| Eating animation / item-use state has no b1.7.3 equivalent | solved in core `PlayerDataTracker` entry 30 (item-use ticks), shared by observers |
| Prism instance import not exercised (no Prism Launcher on the dev box) | `assembleInstance` mirrors the official `babric/prism-instance` zip plus `minecraft/mods/`; first import is part of M1 manual acceptance |
| M2a is the first jar with binary assets; every existing module's `assets.provenance.json` is empty, so the manifest path, `source` format and ModMenu/creative icon lookup are untested with real textures | exercised 2026-12-21: the catalog check asserts a stitched icon sprite for every block and captures the catalog's last rows, and `check` covers the manifest; the textures themselves are placeholders awaiting the artist (`gradle assetWorklist`) |
| A content jar removed or turned off may leave unknown blocks, items or entities in saves | Back up the world before changing the enabled set; do not rely on re-enabling a jar to recover content from a save made while it was off. |
| Playing requires a Microsoft account owning Java Edition | build and headless smoke do not |
| Placeholder asset rights | Mojang-derived textures and sounds remain tracked for testing and comparison, are not covered by the code license and are listed for replacement in `assets.provenance.json`. |

## Sources

- Article: https://www.minecraft.net/en-us/article/removing-obfuscation-in-java-edition
- Usage Guidelines: https://www.minecraft.net/en-us/usage-guidelines
- Babric: https://babric.github.io/ · template: https://github.com/calmilamsy/stationapi-example-mod
- StationAPI: https://github.com/ModificationStation/StationAPI · wiki: https://stationapi.wiki/
- Prism instance: https://github.com/babric/prism-instance
- Maven: https://maven.glass-launcher.net/releases · manifest: https://piston-meta.mojang.com/mc/game/version_manifest_v2.json
