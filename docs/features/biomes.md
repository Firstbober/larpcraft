# biomes — spec
## Decisions (2026-12-21)
- Terrain edits are in: new chunks get carved rivers, raised mushroom domes, swamp puddles and gravel ocean floors over Beta's own terrain; the tuned thresholds may change after the first in-game look.
- Frozen ocean and frozen river are added as labels over Beta's ice sheets, with `canSnow()`. Every "five biomes" below therefore reads as seven, and the acceptance checks record coordinates for both frozen labels.
- Deep and cold oceans stay unlabelled (OCEAN).

Target: b1.7.3 on Babric/StationAPI, `larpcraft-biomes` plus Larpcraft core. No other Larpcraft jar is required. Reference: 26.4.1.

Scope: plan §10 M2c — the Beta 1.8 biome set (ocean, river, swamp, extreme hills, mushroom island) laid over Beta 1.7.3's own terrain, plus ravines and the mycelium block. **Out of scope:** the Beta 1.8 terrain generator, the deep / cold / frozen ocean and frozen river variants, per-biome vegetation (swamp oaks, huge mushrooms, lily pads), and every mob including the mooshroom — plan §10 M2d fixes the mob set, so this jar changes no spawn table. Exit criterion (plan §10): new chunks use the biome set; chunks that already exist keep their blocks.

## Behaviour in 26.4.1
1. A biome is chosen per 4-block cell by nearest climate: `MultiNoiseBiomeSource#getNoiseBiome(Climate.TargetPoint)` asks `Climate.ParameterList#findValue` for the parameter point with the smallest `Climate.ParameterPoint#fitness` (squared distance over temperature, humidity, continentalness, erosion, depth, weirdness). The point list is built by `OverworldBiomeBuilder#addBiomes`.
2. Bands for this jar (humidity, depth and offset unconstrained): MUSHROOM_FIELDS continentalness [−1.2, −1.05]; DEEP_OCEAN [−1.05, −0.455] and OCEAN [−0.455, −0.19] (`OverworldBiomeBuilder#addOffCoastBiomes`); RIVER / FROZEN_RIVER where weirdness lies in [−0.05, 0.05] (`VALLEY_SIZE`, `#addValleys`), frozen below temperature −0.45; SWAMP in the four mid weirdness slices with temperature [−0.45, 0.2], continentalness ≥ −0.11 and erosion [0.55, 1.0] (`#addMidSlice`, `#addLowSlice`, `#addHighSlice`); WINDSWEPT_HILLS — Beta 1.8's Extreme Hills (`BiomeFix` extreme_hills → mountains, `CavesAndCliffsRenames` mountains → windswept_hills) — from `SHATTERED_BIOMES` for temperature [−1, 0.2] and humidity [−0.35, 0.1], in the peak bands |weirdness| ∈ [0.5667, 0.7667] (`#addPeaks`) and in the mid / high slices with erosion [0.45, 0.55].
3. Definitions (`OverworldBiomes#ocean`, `#river`, `#swamp`, `#windsweptHills`, `#mushroomFields`; registered in `BiomeData`; shipped `data/minecraft/worldgen/biome/<name>.json`):

| Biome | temperature / downfall | precipitation | water | grass | foliage | sky |
|---|---|---|---|---|---|---|
| ocean | 0.5 / 0.5 | yes | #3f76e4 (4159204, the default of `OverworldBiomes#baseBiome`) | texture colour at (0.5, 0.5) | texture colour | #7ba4ff |
| river | 0.5 / 0.5 | yes | #3f76e4 | texture colour (0.5, 0.5) | texture colour | none set |
| swamp (`#swamp`) | 0.8 / 0.9 | yes | #617b64 (6388580), water fog #232317 | modifier: 0x4c763c or 0x6a7039 | 0x6a7039 fixed | #78a7ff |
| windswept hills | 0.2 / 0.3 | yes | #3f76e4 | texture colour (0.2, 0.3) | texture colour | #7da2ff |
| mushroom fields | 0.9 / 1.0 | yes | #3f76e4 | texture colour (0.9, 1.0) | texture colour | #77a8ff |

None of the five sets a fog colour; all five list `cave`, `cave_extra_underground` and `canyon` as carvers.
4. Surface (`OverworldMaterialRules#bootstrap`): MUSHROOM_FIELDS on the floor and not underwater is MYCELIUM over the default under-surface DIRT; WINDSWEPT_HILLS is STONE where `surfaceNoiseAbove(1.0)` (SURFACE noise > 1.0 / 8.25) and otherwise the default grass over dirt; SWAMP on the floor at y ≤ 62 is WATER where `noiseCondition2d(Noises.SWAMP, 0.0)`; every other underwater floor (ocean, river, swamp puddles) is GRAVEL (`gravelOrStoneIfCeiling`); dry ground keeps the default surface.
5. Colour: `Biome#getGrassColor(x, z)` is `GrassColor.get(temperature, downfall)` passed through the modifier; SWAMP's (`BiomeSpecialEffects.GrassColorModifier#SWAMP#modifyColor`) returns 0x4c763c where `BIOME_INFO_NOISE` at 0.0225 is below −0.1 and 0x6a7039 elsewhere. `Biome#getFoliageColor` is the override or the texture colour; water is `Biome#getWaterColor`.
6. Precipitation: snow and ice need a position temperature below 0.15 (`Biome#getPrecipitationAt`, `#shouldSnow`, `#shouldFreeze`, `#warmEnoughToRain`). At sea level none of the five snows or freezes; only WINDSWEPT_HILLS (0.2, lowered above snow level) can, high up.
7. Ravines: `CanyonWorldCarver`. `NoiseBasedChunkGenerator#generateCarvingMask` visits every source chunk within ±8 chunks, seeds `WorldgenRandom#setLargeFeatureSeed(randomState.seed() + index, x, z)` (setSeed(seed), two `nextLong()` draws, `x·a ^ z·b ^ seed`), asks `#isStartChunk` (`nextFloat() <= probability`) and calls `#carve`. Start: x, z uniform in the source chunk, y uniform 10–67, heading uniform in [0, 2π), pitch uniform ±0.125. Each step advances one block along the heading, widens with `sin(step·π / distance)·thickness`, shrinks vertically towards the ends, turns by accumulated jitter, and every fourth step carves nothing; `WorldCarver#carveEllipsoid` with `#shouldSkip` pinches some layers to half width and limits the reach with `#canReach`.
8. Mycelium (`Blocks#MYCELIUM`): random ticks, hardness 0.6, grass sound. `SpreadingSnowyBlock#randomTick` turns it into its base block DIRT when covered, otherwise in light ≥ 9 makes four attempts to turn neighbouring DIRT into mycelium. It drops DIRT without Silk Touch (`VanillaBlockLoot`), emits particles (`MyceliumBlock#animateTick`), has the item `Items#MYCELIUM`, and its model is `minecraft:block/cube_bottom_top` with `mycelium_top`, `mycelium_side` and `dirt`, with no tint index and no `BlockColors` entry.

## Constants
| name | value | source |
|---|---:|---|
| Ravine start probability per source chunk | 0.01 (source chunks within ±8: 289 per carved chunk) | `Carvers#bootstrap` CANYON, `NoiseBasedChunkGenerator#generateCarvingMask` |
| Ravine start y | uniform 10–67 | `UniformHeight` 10…67 |
| Ravine pitch at start | uniform −0.125…0.125 | `vertical_rotation` |
| Ravine length | `(int)(112 × U(0.75, 1.0))` = 84–111 steps; 112 = (`WorldCarver#getRange()` 4 × 2 − 1) × 16 | `CanyonWorldCarver#carve` |
| Ravine thickness | trapezoid 0…6, plateau 2 | `shape.thickness` |
| Ravine half width | `(1.5 + sin(step·π / distance)·thickness) × U(0.75, 1.0)` ≤ 7.5, halved on pinched layers (`width_smoothness` 3) | `CanyonWorldCarver#doCarve`, `#initWidthFactors`, `#shouldSkip` |
| Ravine half height | half width × 3 (`y_scale`) × U(0.75, 1.0) ≤ 22.5 | `#doCarve`, `#updateVerticalRadius` |
| Mycelium hardness | 0.6, grass sound, random ticks | `Blocks#MYCELIUM` |
| Mycelium drop | DIRT (itself only with Silk Touch) | `VanillaBlockLoot` |
| Swamp grass | 0x4c763c below −0.1, else 0x6a7039; foliage 0x6a7039 | `BiomeSpecialEffects.GrassColorModifier#SWAMP` |
| Beta sea level | water and ice up to y = 63; ice at y = 63 where temperature < 0.5 | `OverworldChunkGenerator#buildTerrain` |
| River band, mushroom cell grid, dome radius, hill and swamp height cuts, puddle and stone-patch noise | decisions of this spec (below), not 26.4.1 constants | — |

The distribution formulas of `UniformHeight#sample`, `UniformFloat#sample` and `TrapezoidFloat#sample` are [INFERENCE] from the class names; the implementer reads them before fixing the draw order.

## Laying the five biomes over Beta 1.7.3's terrain
**What Beta already computes.** `BiomeSource` samples three climate fields per position from world-seeded noise — `temperatureMap` (4 octaves at 0.025, seed × 9871), `downfallMap` (0.05, × 39811) and `weirdnessMap` (2 octaves at 0.25, × 543321) — and squashes and clamps them to [0, 1] in `BiomeSource#getBiomesInArea(Biome[], int, int, int, int)`. The biome of x, z is `BiomeSource#getBiome(int, int)`, the first entry of a 1×1 area; StationAPI's `BiomeSourceMixin#stationapi_getRegionBiome` replaces the lookup with `BiomeAPI#getOverworldProvider()` → `BiomeProvider#getBiome(x, z, temperature, downfall)`. `SimplexNoiseSampler#create` fills every array x-major, so entry i is the column (x + i / depth, z + i % depth). Height is Beta's own: `OverworldChunkGenerator#buildTerrain` writes stone above density 0 and WATER, or ICE at y = 63 where the temperature map is below 0.5, below it up to y = 63; `#buildSurfaces` then adds the biome's top and soil. Beta 1.7.3 has no rivers, ocean biomes or islands: a sea is terrain below y = 64. (Beta's `#buildSurfaces` reads `biomes[x + z·16]`, transposed against the x-major fill — a vanilla quirk this jar leaves alone.)

**Approximation of the selection (rule 1–2):**

| 26.4.1 climate parameter | Beta 1.7.3 signal |
|---|---|
| continentalness (mushroom, ocean) | the pristine terrain column: sea when its block at y = 63 is WATER or ICE, otherwise land; `h` = y of its top non-air block. Mushroom fields, which are rarer than deep ocean, become rare domes raised over any terrain (below) |
| temperature, humidity | `temperatureMap`, `downfallMap`, mapped linearly `climate(T) = (T + 1) / 2`: T ∈ [−0.45, 0.2] ⇔ t ∈ [0.275, 0.6]; T ≤ 0.2 ⇔ t ≤ 0.6; swamp keeps Beta's own wetness cut d > 0.5, which is also what flattens Beta's terrain (`#generateHeightMap`) |
| erosion (flatness) | swamp: low ground only (h ≤ 70), relying on Beta's hot-wet flattening; windswept hills: high ground (h ≥ 78) |
| weirdness (rivers) | a one-octave `OctaveSimplexNoiseSampler(new Random(seed × 427197L), 1)` sampled at 1/512, the base period of `Noises.RIDGE` (first octave −7 at scale 0.25); river where the sample is within ±0.05 (`VALLEY_SIZE`) |

**Classification** — `BiomeOverlay.classify(seed, x, z, t, d)`, a pure function, first match wins; every other column keeps the biome Beta chose:
1. MUSHROOM_FIELDS: inside a mushroom dome (below) whose crest is ≥ 64.
2. OCEAN: a sea column.
3. RIVER: land with |ridge| < 0.05.
4. WINDSWEPT_HILLS: land with h ≥ 78 and t ≤ 0.6.
5. SWAMP: land with h ≤ 70, 0.275 ≤ t ≤ 0.6 and d > 0.5.
6. Otherwise the value StationAPI's provider returned, untouched. Beta's own ice sheets stay where `#buildTerrain` made them; a cold sea is still labelled OCEAN and a cold river RIVER (variant biomes are out of scope).

**Pristine height.** `h` comes from Beta's own generator: a private `new OverworldChunkGenerator(world, world.getSeed())` (the call `Dimension#createChunkGenerator` makes, so every noise is identical) runs `#buildTerrain(cx, cz, scratch, biomes, temperatureMap)` once per chunk into a 256-byte table of column tops, memoised per (seed, chunk). Before the call the live `BiomeSource#getBiomesInArea(cx·16, cz·16, 16, 16)` refreshes the climate maps as `#getChunk` does; the four public buffers `temperatureMap`, `downfallMap`, `weirdnessMap` and `biomes` are saved and restored around it, because StationAPI's `OverworldWorldSourceMixin#stationapi_changeHeight` nulls them. The five biomes keep StationAPI's default `getMinHeight()` 40 / `getMaxHeight()` 128, so `WorldGeneratorImpl#updateNoise` never changes a height and the clone always matches the real chunk.

**Terrain edits in new chunks** (the terrain stage of `OverworldChunkGenerator#getChunk`, after `#buildSurfaces`; all masks are functions of seed and position, so chunk borders agree whatever the generation order; block index `(x·16 + z)·128 + y`):
- River channel (RIVER columns): floor `60 − round(3·(1 − |ridge| / 0.05))`, i.e. 57–60; above it up to y = 63 WATER, ICE at y = 63 where t < 0.5 (Beta's rule), air above 63. Banks: land with 0.05 ≤ |ridge| < 0.11 is cut down to `63 + round((h − 63)·(|ridge| − 0.05) / 0.06)`.
- Mushroom dome: cells of a 512-block grid; `new Random(seed ^ (i·341873128712L + j·132897987541L))`, a mushroom cell when its first `nextFloat() < 1/16`, centre `(i·512 + 64 + nextInt(384), j·512 + 64 + nextInt(384))`, radius 48, crest `63 + round(5·(1 − (dist / 48)²))` (one island per 16 cells, about 74 blocks wide, top at y ≤ 68). Within the radius blocks above the crest become air and the column is filled to the crest: stone up to crest − 4, DIRT at crest − 3…− 1, MYCELIUM at the crest; where the crest is ≤ 63 only stone is added and the water stays.
- OCEAN and RIVER floors: the top solid block at y ≤ 62 becomes GRAVEL.
- Swamp puddles: SWAMP columns with h ≤ 64 are set to y = 62 where a `OctaveSimplexNoiseSampler(new Random(seed × 91537L), 1)` sampled at 1/64 is > 0, else y = 63; above becomes air, the top block WATER or GRASS_BLOCK, the two below DIRT.
- Windswept hills: where `OctaveSimplexNoiseSampler(new Random(seed × 53721L), 3)` sampled at 1/256 with gain 1.0 exceeds 0.25, GRASS_BLOCK and DIRT at y = h, h − 1 and h − 2 become STONE (equal octaves like `NoiseData`'s SURFACE amplitudes 1, 1, 1).
- Ravines, after Beta's caves (below).

**Why not StationAPI's own hooks.** `BiomeProviderRegisterEvent` → `BiomeAPI#addOverworldBiomeProvider` cannot express the overlay: `BiomeRegionsProvider#getBiome` hands each ~100-block Voronoi region to one registered provider, so a second provider would only be consulted inside its own regions, and `BiomeAPI#addOverworldBiome` knows only temperature and downfall. `BiomeByClimateEvent` carries no position. StationAPI `SurfaceRule`s are not used either: `OverworldWorldSourceMixin#stationapi_cancelSurfaceMaking` skips Beta's whole surface loop, bedrock included, for every column of a biome that owns a rule, and the skipped `Random` draws shift the sand and gravel jitter of the columns after it.

## Target hooks in b1.7.3
| rule # | b1.7.3 class#member (BIN, `tools/lp api`-verified) | mechanism | notes |
|---:|---|---|---|
| 1–6 | `BiomeSource#getBiomesInArea([Lnet/minecraft/world/biome/Biome;IIII)[Lnet/minecraft/world/biome/Biome;` | mixin, `@Inject` at RETURN | the only biome injection: copies `temperatureMap` / `downfallMap`, then rewrites entry i with `classify(x + i / depth, z + i % depth, …)`; a re-entrancy flag returns the inner result untouched while the classifier refreshes the climate maps. Overworld only |
| 1–6 | `BiomeSource#getBiome(int, int)`, `#temperatureMap`, `#downfallMap`, `#weirdnessMap`, `#biomes`; `BiomeAPI#getOverworldProvider()`, `BiomeProvider#getBiome(int, int, float, float)` | read | the resolution path that reaches the mixin |
| 1–6 | `OverworldChunkGenerator#<init>(Lnet/minecraft/world/World;J)V`, `#buildTerrain(II[B[Lnet/minecraft/world/biome/Biome;[D)V`; `World#getSeed()`, `#method_1781()`; `Dimension#createChunkGenerator()` | private clone for the pristine heights | `#buildTerrain` reads only the `double[]` temperatures; `#generateHeightMap` is private and stays so |
| 3, 5, 6 | `Biome#<init>()` (protected), `#setName(String)`, `#getSkyColor(F)I`, `#canSnow()Z`, `#canRain()Z`, `#grassColor`, `#foliageColor`, `#topBlockId`, `#soilBlockId`; `StationBiome#setGrassColorProvider(BiomeColorProvider)`, `#setLeavesColor(BiomeColorProvider)`, `#setFogColor(int)`, `#setPrecipitation(boolean)`, `#setSnow(boolean)`; `BiomeColorProvider#getColor(BiomeSource, int, int)`; `BiomeRegisterEvent#builder()` | five instances of one jar-owned `Biome` subclass built in a `public static` `BiomeRegisterEvent` listener | `Biome#<init>()` keeps Beta's default spawn lists and `#getRandomTreeFeature(Random)`, so spawning and Beta's tree roll (0–1 oaks, refused over water by `OakTreeFeature#generate`) are unchanged; `BiomeBuilder` is not used because `TemplateBiome` empties the spawn lists |
| 4, 6 | edits: `OverworldChunkGenerator#getChunk(II)Lnet/minecraft/world/chunk/Chunk;`, `#buildSurfaces(II[B[Lnet/minecraft/world/biome/Biome;)V`; ravines: `Carver#carve(Lnet/minecraft/world/chunk/ChunkSource;Lnet/minecraft/world/World;II[B)V`; `Chunk#populateHeightMap()V` | one mixin on `#getChunk`: `@Inject` after the `#buildSurfaces` INVOKE (surface edits, rivers, domes, puddles) and after the `Carver#carve` INVOKE (ravines), both before `#populateHeightMap` | only new chunks reach this code: `ChunkCache#loadChunk` tries `storage.loadChunk` first. `java.util.Random` with the `#setLargeFeatureSeed` arithmetic and index 2 reproduces the ravine draws [INFERENCE: `LegacyRandomSource` is the same LCG]; the carver replaces only stone-like blocks, never WATER, ICE or BEDROCK, and keeps y ≥ 1 |
| 8 | `Block#<init>(int, Material)`, `#setHardness(float)`, `#setResistance(float)`, `#setSoundGroup(BlockSoundGroup)`, `#setTickRandomly(boolean)`, `#setTranslationKey(String)`; `GrassBlock#<init>(int)`, `#onTick(World, int, int, int, Random)`, `#getDroppedItemId(int, Random)`, `#getColorMultiplier(BlockView, int, int, int)`; `BlockRegistry#INSTANCE`, `ItemRegistry#INSTANCE`, `Registry#register(Registry, Identifier, entry)` | `MyceliumBlock extends GrassBlock` registered like blocks' blocks, with its `Item` | inheriting `GrassBlock` gives 26.4.1's spread and death rules and the DIRT drop; `#getColorMultiplier` returns the untinted value of `Block#getColorMultiplier` |

Verified in Beta's named sources: `BiomeSource`, `Biome`, `OverworldChunkGenerator`, `ChunkCache`, `Carver`, `CaveCarver`, `OakTreeFeature`, `World`'s weather (snow layer and ice only where `Biome#canSnow()`), and the StationAPI 2.0.0-alpha.6.5 classes named above.

### Rendering in b1.7.3
| Effect | Delivered | Mechanism |
|---|---|---|
| Grass tint | yes | `StationBiome#setGrassColorProvider`: `GrassColors#getColor(0.5, 0.5)` (ocean, river), `(0.2, 0.3)` (hills), `(0.9, 1.0)` (mushroom); swamp returns 0x4c763c or 0x6a7039 from `OctaveSimplexNoiseSampler(new Random(seed × 272921L), 2)` at 0.0225 below −0.1. Read by `GrassBlockMixin` → `BiomeColorsImpl#GRASS_INTERPOLATOR`; client classes are named only inside the lambda bodies, as `BiomeColorsImpl#DEFAULT_GRASS_COLOR` does |
| Foliage tint | yes | `StationBiome#setLeavesColor`: `FoliageColors#getColor(T, H)` or 0x6a7039 for swamp |
| Sky colour | yes | `Biome#getSkyColor(float)` overridden to the table value; river keeps Beta's climate formula (26.4.1 sets none). `World` calls it per position |
| Fog colour | nothing to do | none of the five sets one; `StationBiome#setFogColor` is left at Beta's default that `FogRendererImpl#setupFog` reads |
| Water colour | no | StationAPI tints water through the static climate resolver `BiomeColors#WATER_COLOR` (`FluidRendererMixin#stationapi_fluid_modColor`, `VanillaBlockColorProviders`); swamp's #617b64 and its water fog are not deliverable without a second resolver |
| Mycelium | baked model | `stationapi:blockstate` + model with parent `minecraft:block/cube_bottom_top`; the parent must be confirmed to load (an unloadable parent is silently replaced by a vanilla marker). No tint index, as in 26.4.1 |

StationAPI resource layout as in blocks: `assets/larpcraft-biomes/stationapi/{blockstates, models/block, textures/block, lang/en_US.lang}`.

## Networking
None. Biomes are never saved or sent: each side resolves them from the seed its `BiomeSource` already uses for Beta's grass colour, so client and server agree by construction. Mycelium is an ordinary StationAPI-registered block and rides StationAPI's registry and chunk sync.

## Assets
| File | 26.4.1 source | Use |
|---|---|---|
| `textures/block/mycelium_top.png` | `assets/minecraft/textures/block/mycelium_top.png` | model top; item icon |
| `textures/block/mycelium_side.png` | `assets/minecraft/textures/block/mycelium_side.png` | model sides |

Both ship byte for byte as `origin: mojang, status: placeholder` with their source paths in `assets.provenance.json`; the model's bottom is Beta's own `minecraft:block/dirt`. The blockstate and model JSON are written for this jar after 26.4.1's `mycelium.json`. `en_US.lang` names the block. No other block is added.

## Core contracts
Consumes `Features` only to stay inert without core's registries; needs no existing contract. Two world-generation injection points are proposed so the integrator can merge them with structures' proposals (plan §6: they enter core with the second consumer; until then this jar's mixin posts them from the same two sites):
1. `ChunkTerrainEvent` — `OverworldChunkGenerator#getChunk(II)Lnet/minecraft/world/chunk/Chunk;`, after `buildSurfaces(II[B[Lnet/minecraft/world/biome/Biome;)V`, before `Carver#carve(…)`: `World`, chunk x, z, the `byte[] blocks`. Terrain and surface finished, caves and every feature still to come. Consumer here: surface edits, rivers, domes, puddles.
2. `ChunkCarveEvent` — the same method, after `Carver#carve(Lnet/minecraft/world/chunk/ChunkSource;Lnet/minecraft/world/World;II[B)V`, before `Chunk#populateHeightMap()`: same payload. Consumer here: ravines.
StationAPI's `WorldGenEvent.ChunkDecoration` (`biome`, `x`, `z`, `random`, `worldSource`) is posted by `ServerChunkCacheMixin#stationapi_onPopulate` after `ChunkSource#decorate`, so it runs after Beta's features and is not a carving point; this jar does not use it. The biome-resolution mixin stays private to this jar.

## Acceptance checks
1. [unit] `classify` on a fixed seed: repeated calls, and 1×1 versus 16×16 queries, return the same biome for the sample coordinates; each of the five appears at a recorded coordinate; hills and swamp only on land with h ≥ 78 / h ≤ 70; mushroom only inside a dome; a column outside every mask keeps Beta's biome.
2. [unit] Ravine starts over 100 × 100 source chunks: 100 ± 20 starts (0.01 each), each start's first draws equal a `java.util.Random` seeded by the `#setLargeFeatureSeed` arithmetic with the world seed + 2; carved extents stay within half width 7.5, half height 22.5, 84–111 steps; WATER, ICE and BEDROCK are never replaced.
3. [unit] Terrain edits on synthetic chunk arrays: a river column ends with water at 63 and a gravel floor at 57–60, ice at 63 when t < 0.5; a dome column ends with mycelium over three dirt; an ocean floor's dirt becomes gravel; a puddle column holds water at 62; no byte outside the masks changes.
4. [server-smoke] With only `larpcraft-biomes`, `larpcraft-biomes:mycelium` and its item resolve by identifier, and the five biomes resolve through `BiomeSource#getBiome` at the recorded coordinates on a dedicated server.
5. [gameplay-smoke] Fresh singleplayer world with the fixture seed: the recorded coordinates show mycelium, gravel under water, stone patches, puddles and a river at sea level; it rains, never snows, in the swamp and on the hills; a ravine is reachable underground within 256 chunks of the fixture.
6. [loopback-smoke] Client and dedicated server print the same biome at each recorded coordinate.
7. [gameplay-smoke] A region generated without the jar, saved, reloaded with it: every sampled block is identical; its biome labels may differ.
8. [gameplay-smoke] Mycelium drops dirt, spreads onto adjacent dirt in light and turns to dirt when covered.

## Deviations and open questions
- The Beta 1.8 terrain generator is not ported. Oceans are Beta's own seas; rivers, mushroom domes and puddles are carved into new chunks along noise masks whose width, radius and thresholds (river band, 512 / 48 / 1-in-16 dome, swamp 1/64 noise, hill stone threshold 0.25) are tuned decisions of this spec, because 26.4.1 gets them from its noise router and terrain splines. They may change after the first in-game look.
- Deep, cold and frozen oceans and frozen rivers are not separate biomes: Beta's ice sheets remain, labelled OCEAN or RIVER. **Needs the user:** add the frozen variants as labels with `canSnow()`?
- Water colour and water fog (swamp #617b64, #232317) are not delivered; altitude snow on the windswept hills is not delivered (`Biome#canSnow()` has no position).
- No vegetation or mob of the 26.4.1 biomes is generated: mushroom islands carry no mushrooms, swamps no oaks or lily pads (M2d / later content).
- Chunks that already exist keep their blocks with two exceptions shared with vanilla: mycelium can spread onto dirt in a neighbouring old chunk, and water of a new river can flow across a chunk border once updated.
- Removing the jar from a world that used it, or turning it off, leaves unknown blocks (plan §11).
- **Needs the user:** confirm that carving rivers and raising islands in new chunks is wanted, or restrict the jar to labels and surface edits (rivers would then be flat ground only).
