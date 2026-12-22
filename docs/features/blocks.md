# blocks — spec
Target: b1.7.3 on Babric/StationAPI, `larpcraft-blocks` plus Larpcraft core. No other Larpcraft jar is required; `larpcraft-creative` shows the blocks in its catalog, `larpcraft-hunger` is unrelated. Reference: 26.4.1.

Scope: the Beta 1.8 building blocks. Food, biomes, mobs and structures are separate jars (plan §10 M2b–M2e). This jar registers blocks and their items only; it adds no game system and needs no config, packet or core contract.

## Behaviour in 26.4.1
1. Stone bricks come in plain, mossy, cracked and chiseled forms. All four are full blocks needing a correct tool to drop, hardness 1.5, blast resistance 6.0 (`Blocks#STONE_BRICKS`, `#MOSSY_STONE_BRICKS`, `#CRACKED_STONE_BRICKS`, `#CHISELED_STONE_BRICKS`: `requiresCorrectToolForDrops().strength(1.5F, 6.0F)`). Infested variants are `InfestedBlock` wrappers over them and belong to M2d.
2. Stone-brick stairs and slab derive from stone bricks; brick stairs and slab from bricks. Stairs are `registerLegacyStair(base)` and slabs `registerSlab(base, 2.0F)` (`Blocks#STONE_BRICK_STAIRS`, `#STONE_BRICK_SLAB`, `#BRICK_STAIRS`, `#BRICK_SLABS`).
3. Iron bars are a non-occluding block needing a correct tool, hardness 5.0, blast resistance 6.0, iron sound (`Blocks#IRON_BARS`: `IronBarsBlock::new`, `noOcclusion()`).
4. Glass panes are non-occluding, hardness 0.3, glass sound, and drop nothing without Silk Touch like glass (`Blocks#GLASS_PANE`: `IronBarsBlock::new`, `strength(0.3F)`).
5. Fence gates are opened and closed by right-click, pass players and mobs when open, and connect to fences (`Blocks#OAK_FENCE_GATE`, `FenceGateBlock#useItemOn`). Only oak exists in Beta 1.8.
6. Vines climb like ladders and spread to suitable surfaces; shears collect them (`Blocks#VINE`, `ShearsItem#mineBlock`). Beta 1.7.3 has no shears-collection difference because vines do not exist there.
7. The melon is a full block, hardness 1.0, wood sound, that drops 3–7 melon slices rather than itself (`Blocks#MELON`, `MelonBlock#getDrops`).
8. Red and brown mushroom blocks and the mushroom stem are full blocks (`Blocks#RED_MUSHROOM_BLOCK`, `#BROWN_MUSHROOM_BLOCK`, `#MUSHROOM_STEM`, `HugeMushroomBlock`). A cap drops a uniform count from −6 to 2 clamped at 0: seven of the nine draws give nothing, one gives 1 and one gives 2 (loot tables `blocks/red_mushroom_block`, `brown_mushroom_block`). The stem drops itself only with Silk Touch (`mushroom_stem`).
9. Every block above has an item with the same numeric ID in 26.4.1's `BlockItemIds`; items carry the block's translation key.

## Constants
| name | value | source |
|---|---:|---|
| Stone-brick family hardness / blast resistance | 1.5 / 6.0, requires correct tool | `Blocks#STONE_BRICKS` and the three variants |
| Iron bars hardness / blast resistance | 5.0 / 6.0, requires correct tool, no occlusion | `Blocks#IRON_BARS` |
| Glass pane hardness | 0.3, no occlusion | `Blocks#GLASS_PANE` |
| Melon hardness | 1.0, wood sound | `Blocks#MELON` |
| Melon slice drop | uniform 3–7 (Silk Touch gives the block); Fortune adds up to +2, capped at 9 | loot table `blocks/melon` |
| Mushroom cap drop | uniform −6..2 clamped to ≥ 0: nothing at 7/9, 1 at 1/9, 2 at 1/9 | loot tables `blocks/red_mushroom_block`, `brown_mushroom_block` |
| Mushroom stem, glass pane | themselves only with Silk Touch; nothing otherwise | loot tables `mushroom_stem`, `glass_pane`; Beta has no Silk Touch, so survival gets nothing |
| Stone-brick slab hardness | `registerSlab(base, 2.0F)` | `Blocks#STONE_BRICK_SLAB` |
| Stairs | `registerLegacyStair(base)` inherits the base's properties | `Blocks#STONE_BRICK_STAIRS`, `#BRICK_STAIRS` |
| Mushroom blocks and stem hardness | 0.2, wood sound, ignited by lava | `Blocks#RED_MUSHROOM_BLOCK`, `#BROWN_MUSHROOM_BLOCK`, `#MUSHROOM_STEM` |
| Vine | 0.2, no collision, replaceable, random ticks | `Blocks#VINE` |
| Fence gate hardness / blast resistance | 2.0 / 3.0, solid on top, ignited by lava | `Blocks#OAK_FENCE_GATE` |

All constants above are read from the 26.4.1 source and loot tables. Vines climb but do not spread in this jar; Beta's small mushrooms (ids 39 and 40) serve as the cap drops because Beta has no separate mushroom item.

## Target hooks in b1.7.3
| rule # | b1.7.3 class#member (BIN, javap-verified) | mechanism | notes |
|---:|---|---|---|---|
| 1–9 | `Block#<init>(int, Material)`, `Block#<init>(int, int, Material)`, `Item#<init>(int)`, `Block#BLOCKS`, `Item#ITEMS`; `Block#setHardness(float)`, `#setResistance(float)`, `#setOpacity(int)`, `#setSoundGroup(BlockSoundGroup)`, `#setTranslationKey(String)` | StationAPI `Registry.register(Registry, Identifier, entry)` on `BlockRegistry.INSTANCE` / `ItemRegistry.INSTANCE` | Beta's arrays are fixed at 256 blocks and 1024 items; StationAPI's flattening lifts the limits, so blocks register beyond vanilla IDs |
| 2 | `StairsBlock#<init>(int, Block)` | vanilla stairs with the new base block | Beta's stairs take a base block and take their texture from it; one class serves both stairs |
| 2 | `SlabBlock#<init>(int, boolean)` | vanilla slab, not reusable as-is | Beta's slab keys its texture off a hard-coded `names` array by metadata; the two new slabs are a small `Block` subclass with a half-height box and metadata bit 0 for the top half |
| 3, 4 | `TranslucentBlock#<init>(int, int, Material, boolean)` | new `PaneBlock` with `north`, `east`, `south`, `west` properties over metadata bits 0–3 | drawn by baked models (Rendering); iron bars drop themselves, the glass pane drops nothing |
| 5 | `TrapdoorBlock#onUse`, `#neighborUpdate`, `#onPlaced(World,int,int,int,int)`, `#updateBoundingBox(int)`; 26.4.1 `FenceGateBlock` shapes | new `Block` subclass modelled on `TrapdoorBlock` | Beta 1.7.3 has no fence gate. Closed: a 4-pixel plate 24 pixels tall, the same 1.5-block height as Beta's fence. Open: **no collision at all** (26.4.1 `getCollisionShape` returns empty); only the drawn faces remain. Bit 0 selects the axis, bit 4 opens it; it drops itself when the block below goes |
| 6 | `LivingEntity#isOnLadder()Z` | mixin | Beta's climb check is `blockId == Block.LADDER.id`, so a `Climbable` marker plus one `@Inject` at RETURN lets vines be climbed: the only common-code injection in this jar |
| 6 | `LadderBlock#onPlaced`, `#canPlaceAt`, `#neighborUpdate` as the model | new `Block` subclass | vines have **no collision** (26.4.1 `VineBlock` overrides only `getShape`), so they are not a `LadderBlock` subclass; they borrow its facing metadata (2 = +z, 3 = −z, 4 = +x, 5 = −x) and support check, draw as a one-pixel box on the supported face, and do not spread in this jar |
| 7 | `Block#getDroppedItemId(int, Random)`, `#getDroppedItemCount(Random)` | vanilla drop overrides | mushroom caps use the clamped −6..2 draw onto Beta's small mushrooms; the stem and the glass pane drop nothing without Silk Touch, which Beta lacks |
| 7 | none in this jar | `larpcraft-food` (M2b) registers the melon slice and sets the melon's drop | the melon is a block here but has nothing to drop until the item exists |

Verified in Beta's named sources: stairs, slab, fence, glass, ladder and trapdoor classes and the `Block` property setters and hooks above exist with these signatures.

### Rendering in b1.7.3
`BlockRenderManager#render` is a closed dispatch over 18 hard-coded model types (0 cube, 1 cross, 2 torch, 3 fire, 4 fluid, 5 redstone, 6 crop, 7 door, 8 ladder, 9 rail, 10 stairs, 11 fence, 12 lever, 13 cactus, 14 bed, 15 repeater, 16–17 piston) and returns `false` for any other value, so an unknown render type draws nothing.

| Block | Render type | Basis |
|---|---|---|
| Stone bricks ×4, melon, mushroom blocks ×3 | 0 | full cubes |
| Stone-brick and brick stairs | 10 | vanilla `StairsBlock` |
| Stone-brick and brick slabs | 0 | half-height box through `updateBoundingBox`, like Beta's own slab |
| Vine | 8 | `renderLadder` draws a thin plate on one face: exactly a vine's shape |
| Iron bars, glass pane, fence gate | **no Beta model** | a connected pane and a swinging gate need a custom renderer |

A pane that reused type 0 would be a full invisible-textured cube; a gate that reused type 7 would render a door. Neither is behaviour-equivalent, and a hand-written renderer is the wrong tool: Beta's own renderers compute UVs from the fixed `terrain.png` grid (`(id & 15) << 4 … / 256`), which StationAPI's stitched atlas has replaced.

**Decision: data-driven models plus a metadata bridge in core.** StationAPI 2.0 ships the modern baked-model pipeline (`BakedModelManager`, `JsonUnbakedModel`, `ModelLoader`), so a block whose shape is not a plain cube gets a blockstate and models. No renderer mixin and no hand-written UV math.

**Platform limit, verified in the pinned StationAPI 2.0.0-alpha.6.5:** block properties are not connected to Beta metadata. Every chunk is a `FlattenedChunk`, whose `getBlockState` returns the block's default state whatever the metadata, and `setBlock` writes only `block.id` plus a separate meta int. Two StationAPI details matter here: `BooleanProperty` lists `true` first, so an undeclared default state is "open" and "connected everywhere" (the gate and panes declare closed and unconnected), and a model whose parent cannot be loaded is silently replaced by a vanilla marker, so the shared parents must be spelled `minecraft:block/cube_all`, `minecraft:block/cube_column` and `minecraft:block/block` (StationAPI ships them under `assets/minecraft/stationapi/models`). Core closes the metadata gap with the `MetaBlock` contract (`com.firstbober.larpcraft.core.block`): a block declares the properties its metadata holds (`appendProperties`, `stateFromMeta`, `metaFromState`), and core's single injection `FlattenedChunkMetaStateMixin` at `FlattenedChunk#getBlockState` makes every world, chunk-cache and client lookup return the state the metadata names. Baked models therefore vary by open bit and connection bits. This is option (b) of the former open question; (a) and (c) are dropped.

**Resource layout, verified against StationAPI's own jar and `ResourceFinder`:** `ResourceFinder#toResourcePath` prefixes the identifier's path with the finder's directory and keeps its namespace, so the file for model `larpcraft-blocks:block/stone_bricks` is `assets/larpcraft-blocks/stationapi/models/block/stone_bricks.json`: the mod's namespace directory first, then `stationapi/`. The same holds for `stationapi/blockstates/`, for `stationapi/textures/block/` (the stock atlas `directory` source stitches every file there automatically) and for `stationapi/lang/en_US.lang` (`LanguageManager` reads Java properties, not JSON).

| Block | Drawn by | Models |
|---|---|---|
| Stone bricks ×4, red / brown mushroom block, mushroom stem | `stationapi:block/cube_all` | one cube model each |
| Melon | `stationapi:block/cube_column` | `melon_top` on the ends, `melon_side` around |
| Iron bars, glass pane | multipart: `*_post` always, a 7-pixel `*_arm` towards each connected side (`y` 0 / 90 / 180 / 270); bars add a capped `iron_bars_end` towards a free side | 3 and 2 element models, written for this jar |
| Fence gate | variants: `oak_fence_gate` closed, `oak_fence_gate_open` swung 90° into the cell, each rotated for `axis=z` | 2 element models: two 24-pixel posts and two rails, 4 pixels thick |
| Stairs ×2, slabs ×2, vine | Beta's own renderers (types 10 / 0 / 0), which read metadata directly | none; their sprite comes from `Block#textureId`. The vine is a one-pixel-thick box against its wall |

The models are original: the same silhouette as 26.4.1 (2-pixel centred post, 2-pixel arms, 24-pixel gate) with plain faces, not copied data files. The gate's model uses the vanilla `minecraft:block/oak_planks` sprite and the pane's edges `minecraft:block/glass`.

## Assets
Every binary asset is declared in this module's `assets.provenance.json` (plan §8.3); `check` fails on an undeclared asset or a Mojang asset without a `source`. Beta 1.7.3 needs one flat terrain icon per block face, and 26.4.1 resolves some of these through blockstate models rather than standalone files, so the sources fall into two cases.

| Case | Blocks | 26.4.1 source |
|---|---|---|
| Direct file | stone bricks, mossy / cracked / chiseled stone bricks, iron bars, vine, melon (side and top), red / brown mushroom block, mushroom stem | `assets/minecraft/textures/block/<name>.png` |
| Item is a base texture | glass pane | 26.4.1's pane item model is the plain `block/glass` texture, so the item icon is Beta's own glass sprite; the world model's narrow edges are 26.4.1's `glass_pane_top.png` (shipped) and its faces Beta's glass sprite |
| No standalone file | oak fence gate | 26.4.1 has no gate texture and shows the 3D planks model as its icon; the jar ships a 2D placeholder drawn from `oak_planks.png` pixels in the closed gate's silhouette, and its world model uses Beta's oak planks sprite |

Stairs and slabs need no file: Beta's renderers take the base block's sprite. Each 16×16 source lives under `assets/larpcraft-blocks/stationapi/textures/block/`, where StationAPI's stock atlas `directory` source stitches it as `larpcraft-blocks:block/<name>`; the client only writes that sprite's atlas index into `Block#textureId`, which the vine renderer and the item icons read. Nothing is pasted into Mojang's atlas.

Where 26.4.1 has a file, the shipped texture is that file byte for byte, so the mod can be judged in game next to Beta's own blocks before anything is repainted; only the gate icon is derived. Every shipped texture is `origin: mojang, status: placeholder` in `assets.provenance.json` with its source path, and `gradle assetWorklist` lists them for the artist.

## Core contracts
Consumes core's `MetaBlock` contract, which lives in core because the missing metadata bridge is a platform gap rather than gameplay of this jar. Proposes none; registration goes through StationAPI directly.

## Acceptance checks
1. [server-smoke] With only `larpcraft-blocks`, every registered block and item resolves by identifier and has a unique numeric ID beyond vanilla's range.
2. [gameplay-smoke] Each block places, breaks, and drops itself in survival; the mushroom caps drop one or two small mushrooms at 1/9 each, the glass pane and mushroom stem drop nothing; stone bricks need a pickaxe. The melon drops nothing until `larpcraft-food` supplies the slice (M2b).
3. [gameplay-smoke] A fence gate toggles open and closed by right-click and lets a player through when open.
4. [gameplay-smoke] With `larpcraft-creative`, every new block appears in the catalog and pick-block resolves it.
5. [loopback-smoke] Placement and breaking agree between a client and a dedicated server for one block of each class (stairs, pane, gate, melon).
6. [unit] Drop counts stay within their ranges for fixed seeds, and the cap draw reproduces the 7/9, 1/9, 1/9 split of the reference table.

## Deviations and open questions
- **Resolved: metadata-varying visuals for the gate and panes.** Core's `MetaBlock` bridge (the former option b) makes `world.getBlockState` return the state the metadata names, so the baked model lookup varies by open bit and connection bits. Any later jar with stateful metadata reuses the contract instead of adding an injection.
- Stone-brick stairs/slab, brick stairs/slab, iron bars, glass panes, fence gates, vines, melon and mushroom blocks are the Beta 1.8 set; the infested blocks, silverfish, huge mushrooms and strongholds that use them are M2d/M2e.
- Iron bars and glass panes connect to identical neighbours only, Beta's fence rule; 26.4.1 also connects them to solid blocks. As in 26.4.1, an unconnected bar ends in a capped stub and an unconnected pane is a bare post. Vines do not spread and are not collected differently by shears, because Beta has neither shears nor the spread system.
- Beta's `SlabBlock` cannot host a new material, so the stone-brick and brick slabs are a new class; double slabs are out of scope.
- Removing the jar from a world that used it, or turning it off, leaves unknown blocks (plan §11).
- The melon's 3–7 slice drop needs the melon slice item, which belongs to M2b's food jar; M2a ships the block and M2b wires the drop. No food value is invented here.
