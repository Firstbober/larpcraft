# b18-structures — spec
## Decisions (2026-12-21)
- Loot entries without a Beta counterpart keep their weight and yield nothing.
- Villages stay out of snow biomes (Beta 1.8 had no snow village style).
- Buildings stand at their own ground height with foundation fill, as in 26.4.1.

Target: b1.7.3 on Babric/StationAPI, `larpest-b18-structures` plus Larpest core. It builds on core only. At runtime it needs `larpest-b18-blocks`: without that jar nothing of this feature exists, not even mineshafts, which by themselves use vanilla blocks only. It uses `larpest-b18-mobs` (cave spider spawner) and `larpest-b18-food` (melon seeds in mineshaft chests) when they are present. Reference: 26.4.1 for placement, mineshaft pieces and loot. The village building set is the Beta 1.8 roster that plan §10 M2e fixes: 26.4.1's jigsaw villages are built from blocks Beta has no counterpart for, so they are placed by 26.4.1's rules and laid out with the wood-and-cobblestone set on grass and sand.

Scope: abandoned mineshafts and villages without villagers. Strongholds are dropped with the End (2026-12-21). No config, packet, asset or mob.

## Behaviour in 26.4.1
**Placement**
1. A structure set spreads its starts over chunk regions: `RandomSpreadStructurePlacement#getPotentialStructureChunk` divides the chunk coordinate by `spacing`, seeds a `WorldgenRandom` with `setLargeFeatureWithSalt(seed, regionX, regionZ, salt)` and offsets the region origin by `nextInt(spacing − separation)` on both axes (`RandomSpreadType#evaluate`, linear). `WorldgenRandom#setLargeFeatureWithSalt` is `regionX * 341873128712 + regionZ * 132897987541 + seed + salt`.
2. Villages: spacing 34, separation 8, salt 10387312 (`worldgen/structure_set/villages.json`). A candidate becomes a village only when the biome at the start position is valid (`Structure#findValidGenerationPoint`, `Structure.GenerationContext#isValidBiome`).
3. Mineshafts: spacing 1, separation 0, salt 0, frequency 0.004, `legacy_type_3` (`worldgen/structure_set/mineshafts.json`). Every chunk is a candidate and passes when a random seeded by `WorldgenRandom#setLargeFeatureSeed(seed, chunkX, chunkZ)` (`setSeed(seed)`, `a = nextLong()`, `b = nextLong()`, `setSeed(chunkX * a ^ chunkZ * b ^ seed)`) gives `nextDouble() < 0.004` (`AbstractSpreadingStructurePlacement.FrequencyReductionMethod#LEGACY_TYPE_3`). The set holds `mineshaft` and `mineshaft_mesa` at weight 1 (`StructureSet#tryGenerateStartInChunk` draws `nextInt(total)` from a random seeded like the test and falls back to the other entry when the biome check fails); the mesa variant needs a badlands biome, which no Beta biome is, so every passed chunk gets a normal mineshaft. `#has_structure/mineshaft` lists every overworld biome.
4. `WorldgenRandom` wraps `LegacyRandomSource`, whose `setSeed` and `next` are the 48-bit LCG of `java.util.Random` with the same constants, so `java.util.Random` reproduces every draw above.

**Abandoned mineshaft** (`MineshaftStructure`, `MineshaftPieces`)
5. Start (`MineshaftStructure#findGenerationPoint`): one `nextDouble()` is discarded, then a `MineShaftRoom` is placed at `(chunkX*16+2, 50, chunkZ*16+2)` (`MAGIC_START_Y`) sized `8 + nextInt(6)` × `5 + nextInt(6)` × `8 + nextInt(6)`. After the whole tree is grown, `StructurePiecesBuilder#moveBelowSeaLevel(seaLevel, minY, random, 10)` moves every piece down by one `nextInt`: the top of the tree lands uniformly between `minY + height + 1` and `seaLevel − 10`. Material is `Type.NORMAL`: oak log, oak planks, oak fence (`MineshaftStructure.Type`).
6. Growth (`MineshaftPieces#generateAndAddPiece`, `#createRandomShaftPiece`): a branch ends at depth 9 or when its foot is more than 80 blocks in x or z from the room's corner. The next piece is `nextInt(100)`: ≥ 80 a crossing, ≥ 70 a staircase, otherwise a corridor. A box that collides with an existing piece ends the branch; a corridor first shortens its length (4, 3, 2 sections) before giving up.
7. Corridor (`MineshaftPieces.MineShaftCorridor`): 3 wide, 3 tall, `nextInt(3) + 2` sections of 5 blocks. `hasRails = nextInt(3) == 0`; `spiderCorridor = !hasRails && nextInt(23) == 0`. At the far end it continues straight (`nextInt(4)` ≤ 1, one level −1, 0 or +1) or turns west (2) or east (3). While depth < 8 every fifth block along both sides starts a side branch at 1 in 5 each, at the same level.
8. Corridor contents (`MineShaftCorridor#postProcess`): the lower two layers are always carved; the ceiling layer at 80 %; a spider corridor fills 60 % of the carved lower layers with cobwebs. At every section boundary (`placeSupport`): when the ceiling above both walls is not air, oak-fence posts on both walls carry a planks beam; 1 in 4 beams are only the two post tops; otherwise a wall torch on each face of the beam's middle block at 5 % (`maybeGenerateBlock`). Cobwebs (`maybePlaceCobWeb`): 10 % at ceiling height beside the beam and 5 % two blocks away it, on both walls, only with at least 2 sturdy neighbours (`hasSturdyNeighbours`). Floor (`setPlanksBlock`): planks under the whole corridor wherever the existing block has no sturdy top. Rails: when `hasRails`, a rail along the corridor (`RailShape.NORTH_SOUTH`) at 70 % per block over a solid floor, 90 % at the ends. The beams at section 0 and at the last section (`placeDoubleLowerOrUpperSupport`) stand on log pillars down to the ground within 20 blocks, or hang from a fence and a chain up to the ceiling within 50 (`fillPillarDownOrChainUp`).
9. Chests (`MineShaftCorridor#createChest`): per section 1 in 100 at `(2, 0, z−1)` and 1 in 100 at `(0, 0, z+1)`, where the cell is air over a non-air block: a rail of either axis (`nextBoolean`) with a chest minecart on it that carries `chests/abandoned_mineshaft`, seeded with `random.nextLong()`.
10. Cave spider spawner (`MineShaftCorridor#postProcess`): once per spider corridor, at `(1, 0, section start − 1 + nextInt(3))`: a spawner whose entity is `EntityTypes.CAVE_SPIDER`.
11. Crossing (`MineShaftCrossing`): 5 × 5 footprint, 3 high or (1 in 4) 7 high, fully carved; a planks pillar at each inner corner when the block above the top is not air; planks floor where the ground has no sturdy top. Exits: three at floor level on the other sides, plus four at one floor up (half each) on a two-floored crossing.
12. Stairs (`MineShaftStairs`): 3 × 8 × 9, descending 5 blocks over 8: a 3 × 2 opening at the top, a 3 × 3 landing at the bottom and five steps; the branch continues from the low end.
13. Room (`MineShaftRoom`): air from y+1 to min(y+3, top) over the whole box, 2-deep entrance boxes where children attach, and the upper half carved as a half sphere. Along each side an entrance is tried at offsets that advance by `nextInt(span)` before and 4 after each attempt, stopping 3 blocks short of the end, one to `height − 4` levels above the floor (at least one).
14. A piece writes nothing into a chunk where any liquid lies in its box expanded by one (`MineShaftPiece#isInInvalidLocation`). Shaft blocks replace anything but planks, log, fence and chain (`MineShaftPiece#canBeReplaced`).
15. Loot `chests/abandoned_mineshaft`: each pool rolls `rolls.value.getInt` times (`LootPool#addRandomItems`); a roll is `nextInt(totalWeight)` over the entries whose condition passes, lessening by each weight (`LootPool#addRandomItem`); `set_count` uniform is `Mth.nextInt` inclusive (`UniformGenerator#getIntUnsafe`). Stacks go into shuffled empty slots and are split while free slots remain (`LootTable#fill`, `#shuffleAndSplitItems`, `Util#shuffle`). The random is `RandomSource.create(lootTableSeed)` (`LootContext.Builder#withOptionalRandomSeed`, `#create`). Entries and chances:

| pool | rolls | entry | weight | count | Beta 1.7.3 stack | chance per roll |
|---|---:|---|---:|---|---|---:|
| 1 | 1 | golden_apple | 20 | 1 | `Item#GOLDEN_APPLE` | 20/71 = 28.2 % |
| 1 | | enchanted_golden_apple | 1 | 1 | none | 1.4 % |
| 1 | | name_tag | 30 | 1 | none | 42.3 % |
| 1 | | book with `enchant_randomly` | 10 | 1 | none | 14.1 % |
| 1 | | iron_pickaxe | 5 | 1 | `Item#IRON_PICKAXE` | 7.0 % |
| 1 | | empty | 5 | 0 | — | 7.0 % |
| 2 | uniform 2–4 | iron_ingot | 10 | 1–5 | `Item#IRON_INGOT` | 10/93 = 10.8 % |
| 2 | | gold_ingot | 5 | 1–3 | `Item#GOLD_INGOT` | 5.4 % |
| 2 | | redstone | 5 | 4–9 | `Item#REDSTONE` | 5.4 % |
| 2 | | lapis_lazuli | 5 | 4–9 | `Item#DYE`, damage 4 | 5.4 % |
| 2 | | diamond | 3 | 1–2 | `Item#DIAMOND` | 3.2 % |
| 2 | | coal | 10 | 3–8 | `Item#COAL` | 10.8 % |
| 2 | | bread | 15 | 1–3 | `Item#BREAD` | 16.1 % |
| 2 | | glow_berries | 15 | 3–6 | none | 16.1 % |
| 2 | | melon_seeds | 10 | 2–4 | `larpest-b18-food` melon seeds when that jar is loaded, else none | 10.8 % |
| 2 | | pumpkin_seeds | 10 | 2–4 | none | 10.8 % |
| 2 | | beetroot_seeds | 10 | 2–4 | none | 10.8 % |
| 3 | 3 | rail | 20 | 4–8 | `Block#RAIL` | 20/45 = 44.4 % |
| 3 | | powered_rail | 5 | 1–4 | `Block#POWERED_RAIL` | 11.1 % |
| 3 | | detector_rail | 5 | 1–4 | `Block#DETECTOR_RAIL` | 11.1 % |
| 3 | | activator_rail | 5 | 1–4 | none | 11.1 % |
| 3 | | torch | 15 | 1–16 | `Block#TORCH` | 33.3 % |
| 3 | | music_disc_bounce, `location_check` on `sulfur_caves` | 10 | 1 | none | excluded (the condition never passes, as outside that biome in 26.4.1) |

"None" keeps the entry's weight and yields nothing, so every item Beta can represent keeps its reference chance; the empty share rises accordingly.

**Village**
16. A village exists in the candidate chunk when the biome at the start position is `Biome#PLAINS`, `#SAVANNA` or `#DESERT` (Beta 1.8's village biomes; plains, savanna and desert are three of 26.4.1's five styles). One style is generated, the wood-and-cobblestone set, on grass and sand alike: Beta 1.7.3 has no sandstone. 26.4.1's snowy and taiga styles have no Beta block set and are not generated.
17. Height and terrain (`JigsawStructure#findGenerationPoint`, `JigsawPlacement#addPieces`, `worldgen/structure/village_plains.json`): the centre piece is projected to `WORLD_SURFACE_WG` at its centre column (`project_start_to_heightmap`); buildings are rigid at that height with `terrain_adaptation: beard_thin` lifting terrain under pieces; streets are `terrain_matching` (`StructureTemplatePool.Projection#TERRAIN_MATCHING` = `GravityProcessor(WORLD_SURFACE_WG, −1)`) and follow the surface.
18. Layout (Beta 1.8 `MapGenVillage.Start`, `StructureVillagePieces`): the village starts with a well at the start chunk's corner + 2, random facing, with a street on each side. Buildings are drawn by weight under per-village limits (table below). A building is rejected beyond 112 blocks in x or z from the well, deeper than 50, when its box meets an existing piece, or when a square of half-size `max(x, z)/2 + 4` around its centre holds a non-village biome (`WorldChunkManager#areBiomesViable`); five failed draws in a row become a lamp post if it fits. Streets are 21, 28 or 35 blocks long (shortened by 7 on collision) and rejected with their floor below y 10. On each side a building is tried after `nextInt(5)` blocks and again every `2 + nextInt(5)` blocks, skipping a placed building's width; 2 in 3 streets continue at each end at right angles (`Path#buildComponent`). The street depth counter never grows from the well, so the 112-block bound is the only limit. A village with two or fewer non-street pieces generates nothing (`MapGenVillage.Start#isSizeableStructure`).
19. Pieces (x × y × z before rotation; weights and limits from `StructureVillagePieces#getStructureVillageWeightedPieceList` with size 0):

| Piece | Size | Weight, limit | Contents |
|---|---|---:|---|
| Well (start) | 6 × 15 × 6 | — | cobblestone shaft 4 × 4 with flowing water 12 deep, open 2 × 2 at ground level; gravel rim at ground − 1; four oak-fence posts to ground + 2; cobblestone roof at ground + 3 |
| Lamp post | 3 × 4 × 2 | fallback | three oak fences, white wool, a torch on each of its four sides |
| Street | 3 × 3 × 21/28/35 | — | per column gravel on the top block and cobblestone under it |
| Hut with garden (`House4Garden`) | 5 × 6 × 5 | 4, 2–4 | cobblestone floor and corner posts, planks walls, log ring with planks roof, 3 glass panes, open doorway; half have an oak-fence railing and a 4-long ladder to the roof; 1 torch |
| Small house (`WoodHut`) | 4 × 6 × 5 | 3, 2–5 | cobblestone floor with a 2 × 3 dirt patch, log posts, planks walls, log parapet at ground + 4 with the log roof plate at ground + 4 or + 5, 2 glass panes, table (2 in 3), wooden door, cobblestone-stairs step |
| Church (`Church`) | 5 × 12 × 9 | 20, 0–1 | cobblestone tower 5 × 5 to ground + 10 with crenellations, cobblestone nave 3 × 5 × 8, 15 glass panes, 9-long ladder, 5 cobblestone-stair pews, 4 torches, wooden door, stairs step |
| Library (`House1`) | 9 × 9 × 6 | 20, 0–2 | cobblestone lower and planks upper walls, stepped cobblestone roof with oak-stairs eaves, 18 glass panes, a 7-long bookshelf row with an oak-stairs reading desk, two tables, crafting table, wooden door, stairs step |
| Butcher's shop (`Hall`) | 9 × 7 × 11 | 15, 0–2 | house 9 × 6 × 6 in cobblestone and planks with oak-stairs roof, 8 glass panes, double-stone-slab counter, table, 2 wooden doors, 2 torches; fenced dirt yard 7 × 5 |
| Blacksmith (`House2`) | 10 × 6 × 7 | 15, 0–1 | cobblestone floor and stone-slab roof, planks walls with log posts, 4 glass panes, cobblestone forge with 2 lava behind 2 iron bars, 2 furnaces, double-stone-slab table, table, chest with 3 + `nextInt(6)` stacks, cobblestone-stairs steps |
| Large house (`House3`) | 9 × 7 × 12 | 8, 0–3 | two-storey house in cobblestone and planks with a ridged oak-stairs roof, 8 glass panes, wooden door, torch, stairs step |
| Large farm (`Field1`) | 13 × 4 × 9 | 3, 1–4 | four 2 × 7 farmland strips with crops, 2 water channels, log border, dirt ground |
| Small farm (`Field2`) | 7 × 4 × 9 | 3, 2–4 | two 2 × 7 farmland strips with crops, 1 water channel, log border, dirt ground |

20. Every building writes its floor, walls, roof and interior air outright, then fills air and liquid below its floor down to the first solid block (cobblestone, dirt for farms). Terrain above a piece stays as it is. Doors are wooden doors; torches sit on walls (`BlockTorch.FACING`); steps outside doorways are cobblestone stairs placed only when the cell is air over solid ground.
21. Crops: each pair of strips in a farm grows one crop type drawn when the farm is built, every block at growth `2 + nextInt(6)`.
22. The blacksmith's chest holds 3–8 draws from `chests/village/village_weaponsmith` with Beta's chest mechanism. Its pool (rolls uniform 3–8, total weight 107): diamond 3 (1–3) `Item#DIAMOND`; iron_ingot 10 (1–5); gold_ingot 5 (1–3); bread 15 (1–3); apple 15 (1–3) `Item#APPLE`; iron_pickaxe, iron_sword, iron_chestplate, iron_helmet, iron_leggings, iron_boots 5 each; obsidian 5 (3–7) `Block#OBSIDIAN`; oak_sapling 5 (3–7) `Block#SAPLING`; saddle 3 `Item#SADDLE`; iron_spear 5, copper_spear 7 and the four horse armours 1 each yield nothing. The second pool (1 roll, total 3) is bundle 1 and empty 2, so it yields nothing.

## Constants
| name | value | source |
|---|---:|---|
| Village spacing / separation / salt | 34 / 8 / 10387312 | `worldgen/structure_set/villages.json`, `RandomSpreadStructurePlacement#getPotentialStructureChunk` |
| Mineshaft spacing / separation / salt / frequency | 1 / 0 / 0 / 0.004, `legacy_type_3` | `worldgen/structure_set/mineshafts.json` |
| Mineshaft start | room at chunk corner + 2, y 50 | `MineshaftStructure#findGenerationPoint`, `MAGIC_START_Y` |
| Mineshaft top | uniform from `height + 1` to sea level − 10 (64 in Beta) | `StructurePiecesBuilder#moveBelowSeaLevel` |
| Mineshaft reach | 80 blocks from the room corner, depth ≤ 9 | `MineshaftPieces#generateAndAddPiece`, `MAX_DEPTH` |
| Corridor | 2–4 sections of 5, rails 1/3, spider corridor 1/23 of rail-less corridors | `MineShaftCorridor#<init>` |
| Corridor carve | ceiling 80 %, spider cobwebs 60 %, cobwebs 10 % / 5 %, torches 5 %, short beam 1/4, rails 70 % / 90 %, chest 1 % per cell and section | `MineShaftCorridor#postProcess`, `#placeSupport` |
| Pillar / chain reach | 20 down / 50 up | `MAX_PILLAR_HEIGHT`, `MAX_CHAIN_HEIGHT` |
| Crossing | 5 × 5, two floors 1/4 | `MineShaftCrossing#findCrossing` |
| Village start | well at chunk corner + 2; street 21/28/35; reach 112 blocks, depth 50; 2 in 3 street continuation; valid with ≥ 3 non-street pieces | `StructureVillagePieces.Start`, `#Path`, `#func_176066_d`, `#func_176069_e`, `MapGenVillage.Start#isSizeableStructure` |
| Sea level (Beta) | 64 | `OverworldChunkGenerator#buildTerrain` fills water below 64 |
| Mineshaft spawner entity | `larpest-b18-mobs:cave_spider` | agreed with the b18-mobs spec owner: `larpest-b18-mobs` registers the class through `EntityRegisterEvent#register(Identifier, Class)`, and StationAPI's `EntityRegistryMixin` keys `EntityRegistry#create(String, World)` by the identifier's string |

## Target hooks in b1.7.3
| rule # | b1.7.3 class#member (BIN, verified with tools/lp) | mechanism | notes |
|---:|---|---|---|
| 1–4, 16, 18 | `net.modificationstation.stationapi.api.event.world.gen.WorldGenEvent$ChunkDecoration`: `WorldGenEvent#worldSource` (`ChunkSource`), `WorldEvent#world`, `#biome`, `#x`, `#z`, `#random`; posted by StationAPI's `ServerChunkCacheMixin`, `client.ChunkCacheMixin` and `server.class_79Mixin` after `ChunkSource#decorate(ChunkSource,int,int)` in `ChunkCache#decorate`, `LegacyChunkCache#decorate` and `ServerChunkCache#decorate` | one `public static` `@EventListener` on the StationAPI event bus, as `B18Blocks` registers its listeners | the only injection point; one event per decorated chunk on the singleplayer client and on the dedicated server; `x` and `z` are block coordinates; fired after vanilla decoration; the listener returns first unless `Features.isLoaded("larpest-b18-blocks")` and `worldSource` is an `OverworldChunkGenerator` (no Nether or Sky) |
| 1–4 | none | `java.util.Random` seeded per `WorldgenRandom#setLargeFeatureSeed` / `#setLargeFeatureWithSalt`; the world seed is `World#getSeed()` | the event's `random` is not consumed, so vanilla's stream is untouched |
| 5, 13, 17 | `OverworldChunkGenerator#getChunk(int,int)` (terrain, surface, `CaveCarver#carve`, `populateHeightMap`), `Chunk#getHeight(int,int)`, `Chunk#getBlockId(int,int,int)` | seed-only terrain preview through `WorldGenEvent#worldSource` | the same call the game makes for the real chunk, with no effect on the world |
| 8, 14, 20 | `World#getBlockId(int,int,int)`, `World#getBlockMeta(int,int,int)`, `World#isAir(int,int,int)`, `World#shouldSuffocate(int,int,int)`, `World#getMaterial(int,int,int)` with `Material#WATER`, `#LAVA`, `Material#isSolid()` | reads, only inside the decorated chunk | `shouldSuffocate` is Beta's "solid face" test, the one `TorchBlock` uses for walls |
| all pieces | `World#setBlockWithoutNotifyingNeighbors(int,int,int,int,int)` for fills; `World#setBlock(int,int,int,int)` and `(int,int,int,int,int)` where the block's own placement reads neighbours | `Chunk#setBlock(int,int,int,int,int)` calls `Block#onBreak` on the replaced block (a `BlockWithEntity` then calls `World#removeBlockEntity`), updates the height map, queues skylight and block light (`World#queueLightUpdate`) and calls `Block#onPlaced` | writes never leave the decorated chunk |
| 8 | `Block#RAIL` with `RailBlock#onPlaced(World,int,int,int)`; `Block#TORCH` with `TorchBlock#onPlaced(World,int,int,int)` (metadata 1–4 wall, 5 floor); `Block#FENCE`, `Block#LOG`, `Block#PLANKS`, `Block#COBWEB` | direct placement | Beta has no wall-torch block: a torch on a wall is `Block#TORCH` with wall metadata |
| 8 | `Block#LOG`, `Block#FENCE` | the hanging support is oak fence | Beta has no iron chain |
| 9 | `MinecartEntity#<init>(World,double,double,double,int)` with type 1, `World#spawnEntity(Entity)`, `MinecartEntity#setStack(int,ItemStack)`, `MinecartEntity#size()` = 27 | chest minecart on the rail, spawned as `MinecartItem` does | opened by `MinecartEntity#interact` → `PlayerEntity#openChestScreen(Inventory)` |
| 10 | `Block#SPAWNER`, `World#getBlockEntity(int,int,int)`, `MobSpawnerBlockEntity#setSpawnedEntityId(String)`; `EntityRegistry#create(String,World)` resolves the name when the spawner ticks | spawner named `larpest-b18-mobs:cave_spider` | placed only when `Features.isLoaded("larpest-b18-mobs")`; `Chunk#getBlockEntity` creates the entity lazily through `BlockWithEntity#onPlaced` for any id in `Block.BLOCKS_WITH_ENTITY` |
| 15, 22 | `ChestBlockEntity#setStack(int,ItemStack)`, `ChestBlockEntity#size()`; `ItemStack#<init>(Item,int,int)`, `ItemStack#<init>(Block,int)` | Beta's own fill is `DungeonFeature#generate`: `World#setBlock(x,y,z, Block.CHEST.id)`, cast of `World#getBlockEntity` to `ChestBlockEntity`, then `setStack(random.nextInt(size()), stack)` | Larpest fills at generation the same way, with the slot rule of `LootTable#fill` |
| 19 | `BlockRegistry.INSTANCE`, `Registry#get(Identifier)`, `Identifier#of(String)` for `larpest-b18-blocks:glass_pane` and `larpest-b18-blocks:iron_bars` | runtime lookup by identifier, cached on first use | M2a registers exactly these names (`B18Blocks`) |
| 19–21 | `Block#PLANKS`, `#LOG`, `#COBBLESTONE`, `#GRAVEL`, `#DIRT`, `#FENCE`, `#DOOR` (`DoorBlock`), `#WOODEN_STAIRS`, `#COBBLESTONE_STAIRS` (`StairsBlock`), `#SLAB`, `#DOUBLE_SLAB`, `#LADDER` (`LadderBlock#onPlaced`), `#TORCH`, `#BOOKSHELF`, `#CRAFTING_TABLE`, `#FURNACE`, `#CHEST`, `#WOODEN_PRESSURE_PLATE`, `#WOOL` (white, metadata 0), `#FARMLAND`, `#WHEAT`, `#WATER`, `#FLOWING_WATER`, `#FLOWING_LAVA`, `#OBSIDIAN`, `#SAPLING` | vanilla blocks | Beta 1.7.3 already has wooden stairs |
| 16, 18 | `World#method_1781()` → `BiomeSource#getBiome(int,int)`, `BiomeSource#getBiomesInArea(int,int,int,int)`; `Biome#PLAINS`, `#SAVANNA`, `#DESERT` | biome tests | pure noise: no chunk is needed |

### Cross-chunk placement
Beta populates one chunk at a time: `ChunkCache#loadChunk` decorates a chunk once its three forward neighbours exist, and the event fires inside that call. A structure therefore cannot be assembled when its start chunk generates, nor may it write into a neighbour. The design keeps every layout decision a pure function of the seed and the start coordinates:

- **Deterministic start per region.** For the decorated chunk `(cx, cz)` the jar tests the regions whose structure could reach it. Mineshafts: the 13 × 13 candidates `cx − 6 … cx + 6` (an 80-block reach plus the longest piece), each by rule 3. Villages: `floorDiv(cx − 8, 34) … floorDiv(cx + 8, 34)` on both axes, at most four candidates, each by rules 1–2 and 16.
- **On-demand assembly.** A candidate that passes is assembled in full, from `java.util.Random` seeded per rules 1–5, with no world access: the piece list with its boxes is the same whichever chunk asked for it. The result is cached per `(seed, structure, region)` in a small LRU (32 entries) and rebuilt identically after eviction. The cache is the only state; nothing is written to the world or its properties.
- **Pieces in a later chunk.** Each decoration writes only the intersection of every piece with the chunk being decorated. A chunk that generates later asks the same regions, gets the same assembly and writes its own part, so a corridor or a street continues across the border without any pending write or saved piece data. Heights that need terrain (rule 17) come from the preview chunk of the piece's own coordinates, cached with the assembly.
- **World reads decide blocks, never layout.** A read of the live chunk (liquid rule, floor and ceiling tests, street surface) changes which blocks a piece writes here, not where pieces are. The listener is re-entrant: a block placed at a chunk border may load and even decorate a neighbouring chunk through `World#setBlock`, which calls into this listener again before the first call returns.
- **Order.** Pieces of one structure write in assembly order; mineshafts write before villages.
- **Absent without the blocks jar.** The listener's first statement returns unless `Features.isLoaded("larpest-b18-blocks")`; the two identifiers of rule 19 are resolved on first use and the feature stays off, logging once, if either is missing. Nothing else in the jar touches a world: no mixin, no registration, no world-property entry. A chunk decorated without the jar is never revisited.

### Rendering in b1.7.3
Every block is drawn by what already exists: Beta's renderers for the vanilla blocks, and M2a's baked models for the glass pane and the iron bars. The minecart and the spawner use their vanilla renderers; the spawner shows a spider only when `larpest-b18-mobs` supplies the entity's renderer.

## Networking
None. Generation runs on the side that owns the world, the singleplayer client or the dedicated server, and both reach the same blocks from the same seed and the same event. Vanilla packets carry the chunk, its block entities and the minecart.

## Assets
None. Every texture is a vanilla Beta sprite or one that `larpest-b18-blocks` already ships; `assets.provenance.json` stays empty.

## Core contracts
No new core contract is needed. The injection points, named so that b18-biomes' proposals can be merged with them:
- **Post-decoration hook:** `WorldGenEvent$ChunkDecoration` (StationAPI, existing). b18-structures subscribes with one listener and writes only inside the decorated chunk. If b18-biomes also writes in this event and the order between the two matters, core should own one dispatcher (`dev.larpest.core.gen.ChunkDecorations`: stages `TERRAIN`, then `STRUCTURES`) registered as the single StationAPI listener; that is the second-consumer case of plan §5 rule 5.
- **Seed-only terrain preview:** `OverworldChunkGenerator#getChunk(int,int)` + `Chunk#getHeight(int,int)` through `WorldGenEvent#worldSource`, existing vanilla members. The wrapper (per-chunk cache, `ground(x, z)`) lives in this jar; if b18-biomes needs surface heights too, it moves to core as `dev.larpest.core.gen.TerrainPreview#height(ChunkSource, int, int)`.
- **Structure framework** (region index, assembly cache, piece writer, loot tables): in this jar, `dev.larpest.b18structures.gen`. It becomes a core contract only when a second jar places cross-chunk pieces; strongholds are out.

## Acceptance checks
1. [unit] Placement rules 1–5 reproduce 26.4.1's draws with `java.util.Random`: seed 0 gives the mineshaft start chunk (−13, −7) with the room (−206, 50, −110) to (−197, 57, −102) moved down by 36, and the village candidate (15, 2) in region (0, 0); 0.4 % of chunks pass the mineshaft test over a 400 × 400 sample (0.38 % measured).
2. [unit] Assembling a start twice, and asking for two different chunks first, yields the same piece list. Loot: over 10⁵ chests each entry of rule 15 appears in the share of its weight, counts stay within their ranges, and an entry marked "none" never yields an item.
3. [server-smoke] A seed-0 world with every jar: chunk (−13, −7) holds oak planks, oak fences, rails, torches and cobwebs below y 54, at least one chest minecart whose 27 slots contain only stacks of rule 15, and a cobweb corridor carries a spawner named `larpest-b18-mobs:cave_spider`; chunk (15, 2), or the first village-biome candidate after it, holds a well on the surface.
4. [gameplay-smoke] Every block in those two chunks is either vanilla terrain and decoration or from the mineshaft and village block sets of the hook table, the villages using `larpest-b18-blocks:glass_pane` and `larpest-b18-blocks:iron_bars`; the chest minecart opens with 27 slots; the blacksmith chest holds 3–8 allowed stacks.
5. [server-smoke] Without `larpest-b18-blocks`, chunks (−13, −7) and (15, 2) are byte-identical to a run without `larpest-b18-structures`: no structure block, no cart, no spawner.
6. [loopback-smoke] A dedicated server and a singleplayer client with the same seed and the same jars generate the structure cells of the fixture mineshaft in chunk (−13, −7) and of the village in its start chunk (17, 59) with equal blocks, metadata and block entities; a registered block counts by identifier, because StationAPI numbers blocks in entrypoint order, which differs between runs. The terrain around them is not compared: Beta's lake feature aborts or generates depending on the order chunks decorate in (2026-12-22).
7. [server-smoke] Chunks generated and saved with the jar absent are loaded unchanged after the jar is added and their neighbours and the candidate structure chunks are decorated.

## Deviations and open questions
- **Village roster and layout are Beta 1.8's** (plan §10): 26.4.1's jigsaw pieces need blocks Beta lacks. The reach is 112 blocks against 26.4.1's 80; one style on grass and sand; no villagers; no snowy or taiga village.
- **Terrain adaptation.** The start height is the terrain surface at the well's centre column (rule 17). 26.4.1's `beard_thin` cannot shape Beta's terrain, so each other building and lamp post takes Beta 1.8's ground level, the integer average surface over its own footprint, computed from the preview instead of the already generated part (which would depend on chunk order). Streets take the preview surface per column. Terrain above a piece is left in place, as in 26.4.1.
- **World height.** `moveBelowSeaLevel` is evaluated with Beta's minimum y 0, so the mineshaft top ranges over 0 + height + 1 … 53 rather than 26.4.1's −58 … 53.
- **Mesa mineshafts never generate** (no badlands). The hanging support is oak fence (Beta 1.8's material) because Beta has no iron chain.
- **Loot.** Items without a Beta counterpart keep their weight as nothing (rule 15); 26.4.1's `random_sequence` is replaced by the same `random.nextLong()` seed rule, giving identical distributions on a different stream. Enchanting does not exist, so the enchanted book and apple yield nothing. Farms grow wheat only: Beta 1.7.3 has no carrots, potatoes or stem blocks.
- **Spawner.** Without `larpest-b18-mobs` no spawner is placed and the cobwebs remain; the corridor layout is the same either way. A spawner whose mob jar is removed later goes inert (`EntityRegistry#create` returns null and `MobSpawnerBlockEntity#tick` returns).
- **Order against vanilla decoration.** Structures are written after it: a tree under a building's footprint is replaced, a tree under a street stays, and a wall torch is skipped when its wall was carved (Beta torches drop). Beta's `LakeFeature` spans `x − 8 … x + 7` around a point in its own chunk, so a lake in a chunk decorated later would carve structure cells already written in a populated neighbour (seen 2026-12-22: the blacksmith's bars, forge lava and floor). After decorating a chunk the listener therefore writes its cells again into every already-populated neighbour. The writes are pure functions of the seed, so the result is the same whatever order chunks decorate in.
- **Open, for the user:** (a) unavailable loot entries keep their weight (default) or should some be substituted? (b) villages stay out of snow biomes (default) or should tundra and taiga get the same style? (c) building heights per piece (default) or every building at the well's height with cobblestone foundations?
