# food — spec
Status: spec, not implemented (plan §10 M2b).
## Decisions (2026-12-21)
- No extra rare drop: the zombie drops 0–2 rotten flesh only (26.4.1's rare pool picks among iron, carrots and potatoes, two of which Beta lacks).
- Nothing but eating is gated on `larpcraft-hunger`.
- The seeds identifier question is an implementation check: the stem must not create a second item.

Target: b1.7.3 on Babric/StationAPI, `larpcraft-food` plus Larpcraft core. No other Larpcraft jar is required: `larpcraft-hunger` makes the food edible, `larpcraft-blocks` supplies the melon block the stem fruits into and the slice drops from, `larpcraft-creative` shows the items in its catalog. Reference: 26.4.1.

Scope: the Beta 1.8 foods — raw and cooked chicken, raw and cooked beef (steak), melon slice, melon seeds with their melon stem, rotten flesh — plus the three links that make them obtainable: the melon's slice drop (owned by the slice item), the zombie's drop and the furnace recipes. Cows, chickens, jungles, glistering melon and brewing belong to other jars or later milestones.

"Inert" here means eating only: without `larpcraft-hunger` a food item is never consumed and nothing changes. The melon drop, the stem, the smelting recipes and the zombie drop are world behaviour, not food values, and work without `larpcraft-hunger`.

## Behaviour in 26.4.1
1. Six items carry food values (`Items#CHICKEN`, `#COOKED_CHICKEN`, `#BEEF`, `#COOKED_BEEF`, `#MELON_SLICE`, `#ROTTEN_FLESH`; values in `Foods`). Saturation gained is `nutrition × modifier × 2` (`FoodConstants#saturationByModifier`); none of the six sets the legacy meat bit or `canAlwaysEat`, and all stack to 64 (`Item.Properties` default).
2. Eating takes 1.6 s = 32 ticks with the EAT animation, generic eat sound, consume particles and burp (`Consumables#defaultFood`, `Consumable#consumeTicks`, `FoodProperties#onConsume`, `SoundEvents#PLAYER_BURP`). The complete lifecycle, the full-food gate and the HUD are `larpcraft-hunger`'s (docs/features/hunger.md rules 2–3, 8).
3. Two of the six add a status effect on consume: raw chicken applies Hunger I for 600 ticks with probability 0.3 (`Consumables#CHICKEN`), rotten flesh applies Hunger I for 600 ticks with probability 0.8 (`Consumables#ROTTEN_FLESH`, `ApplyStatusEffectsConsumeEffect`). The other four use plain `Consumables#DEFAULT_FOOD`.
4. Smelting one raw beef in a furnace gives one cooked beef, and one raw chicken one cooked chicken: 200 ticks, 0.35 experience each (`data/minecraft/recipe/cooked_beef.json`, `cooked_chicken.json`, type `minecraft:smelting`). The same outputs also come from smoking and campfire cooking.
5. Melon seeds are the stem's block item, named "Melon Seeds" (`BlockItemIds#MELON_CROP = create("melon_stem", "melon_seeds")`, `Items#MELON_SEEDS` via `createBlockItemWithCustomItemName(Blocks.MELON_STEM)`). They plant a melon stem on top of farmland only: `BlockTags#SUPPORTS_MELON_STEM` → `#supports_stem_crops` → `#supports_crops` = farmland.
6. The melon stem has ages 0–7 (`StemBlock#AGE`, `#MAX_AGE`). On a random tick under raw light ≥ 9 it grows one age with probability `1 / ((int)(25 / speed) + 1)`, where `speed` is `CropBlock#getGrowthSpeed`: 1.0 plus, for each of the nine blocks around and below, 1.0 for farmland (3.0 when its moisture > 0) and 0 otherwise, divided by 4 outside the centre column; then halved when stems stand on both axes, or at a diagonal (`StemBlock#randomTick`, `CropBlock#getGrowthSpeed`). The shape is a 2-pixel column `2 + age × 2` pixels tall (`StemBlock#SHAPES`); the block has no collision, breaks instantly, random-ticks, uses the hard-crop sound and pops when pushed (`Blocks#MELON_STEM`).
7. At age 7 a successful roll picks one random horizontal direction; if that neighbour is air and the block below it holds a stem fruit (`BlockTags#SUPPORTS_MELON_STEM_FRUIT` → `#supports_stem_fruit` → `#supports_vegetation` = `#substrate_overworld` (dirt, mud, moss and grass blocks) plus farmland), a melon is placed there and the stem becomes `Blocks#ATTACHED_MELON_STEM` facing the fruit; otherwise nothing happens (`StemBlock#randomTick`). An attached stem does not grow; it returns to a stem of age 7 when the fruit in front of it is gone (`AttachedStemBlock#updateShape`).
8. A stem drops melon seeds with count `binomial(3, (age + 1) / 15)`; an attached stem drops `binomial(3, 0.53333336)` = `binomial(3, 8/15)` (`BlockLootSubProvider#createStemDrops`, `#createAttachedStemDrops`; loot `blocks/melon_stem`, `attached_melon_stem`). Pick-block and the creative inventory give seeds for a stem (`StemBlock#getCloneItemStack`). Bone meal grows a stem below age 7 by 2–5 ages (`StemBlock#performBonemeal`).
9. Breaking a melon drops 3–7 melon slices, uniformly (`VanillaBlockLoot` `Blocks.MELON`, loot `blocks/melon`): Silk Touch gives the block instead, Fortune adds a uniform 0..2 capped at 9. The rule is docs/features/blocks.md rule 7; the block is that jar's and this jar only supplies the item and the drop.
10. One melon slice crafts one melon seed, and nine slices craft a melon (`data/minecraft/recipe/melon_seeds.json`, `melon.json`, shapeless). A slice is also a low-medium compostable (composter; no Beta equivalent).
11. Zombies drop 0–2 rotten flesh uniformly, +0..1 per Looting level (`VanillaEntityLoot` `EntityTypes.ZOMBIE`, `SetItemCountFunction` `between(0, 2)`, `EnchantedCountIncreaseFunction`). The same table has three more pools: red mushrooms while riding a zombie horse; a 2.5 % (+1 % per Looting, player kills only) choice of iron ingot, carrot or potato; and a music disc for a baby zombie riding a chicken. Rotten flesh is also the drop of husks, drowned, zombie villagers, zombified piglins and zombie horses in 26.4.1.

## Constants
| name | value | source |
|---|---:|---|
| Raw chicken | nutrition 2, saturation modifier 0.3 → 1.2 saturation; meat=false; alwaysEdible=false | `Foods#CHICKEN`, `FoodConstants#saturationByModifier` |
| Cooked chicken | 6, 0.6 → 7.2; meat=false; alwaysEdible=false | `Foods#COOKED_CHICKEN` |
| Raw beef | 3, 0.3 → 1.8; meat=false; alwaysEdible=false | `Foods#BEEF` |
| Cooked beef (Steak) | 8, 0.8 → 12.8; meat=false; alwaysEdible=false | `Foods#COOKED_BEEF` |
| Melon slice | 2, 0.3 → 1.2; meat=false; alwaysEdible=false | `Foods#MELON_SLICE` |
| Rotten flesh | 4, 0.1 → 0.8; meat=false; alwaysEdible=false | `Foods#ROTTEN_FLESH` |
| Eat duration | 1.6 s = 32 ticks, all six | `Consumables#defaultFood`, `Consumable#consumeTicks` |
| Hunger on consume (omitted, see Deviations) | raw chicken 0.3; rotten flesh 0.8; Hunger I 600 ticks | `Consumables#CHICKEN`, `#ROTTEN_FLESH` |
| Stack size | 64 for all six items | `Item.Properties` default |
| Smelting | beef → cooked beef, chicken → cooked chicken; 200 ticks; 0.35 XP (no XP in Beta) | `data/minecraft/recipe/cooked_beef.json`, `cooked_chicken.json` |
| Melon slice drop | uniform 3–7 | loot `blocks/melon`; blocks rule 7 |
| Stem growth | ages 0–7; light ≥ 9; chance `1 / ((int)(25 / speed) + 1)` | `StemBlock#MAX_AGE`, `#randomTick`, `CropBlock#getGrowthSpeed` |
| Stem plantable on / fruit above | farmland / dirt, mud, moss blocks, grass blocks, farmland | tags `supports_crops`, `supports_stem_fruit`, `supports_vegetation`, `substrate_overworld` |
| Stem shape | 2-pixel column, height `2 + age × 2` px | `StemBlock#SHAPES` |
| Stem tint | RGB(age × 32, 255 − age × 8, age × 4); attached stem constant −2046180 | `BlockTintSources#stem`, `BlockColors` (attached stems) |
| Stem seed drop | `binomial(3, (age + 1) / 15)`; attached `binomial(3, 8/15)` | `BlockLootSubProvider#createStemDrops`, `#createAttachedStemDrops` |
| Zombie drop | rotten flesh, uniform 0–2 | `VanillaEntityLoot` zombie pool 1 |
| Names | Raw Chicken, Cooked Chicken, Raw Beef, Steak, Melon Slice, Melon Seeds, Rotten Flesh; block "Melon Stem" | `assets/minecraft/lang/en_us.json` `item.minecraft.*`, `block.minecraft.melon_stem` |

All constants are read from the 26.4.1 sources, data files and lang file in the reference jar.

## Target hooks in b1.7.3
Every b1.7.3 member below was confirmed with `tools/lp api` or `tools/lp src` against the pinned named jar; StationAPI members against the pinned 2.0.0-alpha.6.5 sources under `smoke/build/lookup/sources/`.

| rule # | b1.7.3 class#member (BIN) | mechanism | notes |
|---:|---|---|---|
| 1, 10 | `Item#<init>(int)`, `StackableFoodItem#<init>(int, int, boolean, int)`, `Item#setTranslationKey(String)`, `Item#use(ItemStack, World, PlayerEntity)`; StationAPI `Registry.register(Registry, Identifier, Object)` on `ItemRegistry.INSTANCE` in `ItemRegistryEvent` | registration | identifiers `larpcraft-food:chicken`, `cooked_chicken`, `beef`, `cooked_beef`, `melon_slice`, `rotten_flesh`; each is a `StackableFoodItem(id, 0, false, 64)` subclass: Beta's instant heal is 0 and the stack limit is 64. Melon seeds are rule 5's item |
| 1–3 | `FoodItem#use(ItemStack, World, PlayerEntity)`; core `FoodProperties.register(Item, FoodProperties)` from `AfterBlockAndItemRegisterEvent` | core contract; `larpcraft-hunger`'s `FoodItemMixin` (HEAD of `FoodItem#use`) owns the bite | The subclass overrides `use` to return the stack untouched unless `Features.isLoaded("larpcraft-hunger")`, then calls `super.use`: without hunger nothing is consumed; with it hunger's mixin starts eating and cancels the vanilla decrement. The six values are registered unconditionally: the registry is a no-op without a consumer |
| 4 | `SmeltingRecipeManager#addRecipe(int, ItemStack)`, `#craft(int)`; `FurnaceBlockEntity#craftRecipe()`, `#canAcceptRecipeOutput()` | StationAPI `SmeltingRegistry.addSmeltingRecipe(int, ItemStack)` from `AfterBlockAndItemRegisterEvent` | Beta's furnace cooks one item in 200 ticks and stacks the output to `getMaxCountPerStack`; no XP exists. Nothing is sent to the client: the furnace ticks on the authority |
| 5 | `SeedsItem#<init>(int, int)`, `SeedsItem#useOnBlock(ItemStack, PlayerEntity, World, int, int, int, int)`; `Block.FARMLAND`; StationAPI `BlockItemToggle#disableAutoItemRegistration()` on the stem | vanilla seeds item under `larpcraft-food:melon_seeds` | `SeedsItem` plants on the top face of farmland into air and consumes one seed — exactly rule 5. The stem disables StationAPI's automatic block item so no second "stem item" exists (`BlockFormOnlyHandler` cancels the `BlockItemFactoryEvent`); fallback in Deviations |
| 6–8 | `CropBlock#<init>(int, int)`, `#canPlantOnTop(int)`, `#onTick(World, int, int, int, Random)`, `#getDroppedItemId(int, Random)`, `#getDroppedItemCount(Random)`, `#applyFullGrowth(World, int, int, int)`; `PlantBlock#canPlaceAt`, `#neighborUpdate`, `#breakIfCannotGrow`; `World#getBlockId`, `#isAir`, `#getLightLevel`, `#getBlockMeta`, `#setBlock(int, int, int, int)`, `#setBlockMeta(int, int, int, int)`; StationAPI `Registry.register` on `BlockRegistry.INSTANCE` in `BlockRegistryEvent` | new `MelonStemBlock extends CropBlock`, identifier `larpcraft-food:melon_stem`, implementing core `MetaBlock` with an `age` property 0–8 | Metadata is the age; 8 marks a stem that has fruited (26.4.1's attached stem, see Rendering). `canPlantOnTop` stays `CropBlock`'s farmland check; `PlantBlock` breaks the stem without farmland or light. `onTick` reimplements the growth roll with 26.4.1's `(int)(25 / speed) + 1` and Beta's moisture arithmetic (`CropBlock#getAvailableMoisture` is private; the arithmetic equals `CropBlock#getGrowthSpeed`). Light is `getLightLevel(x, y + 1, z) >= 9` as `CropBlock#onTick`. At age 7 the roll draws `random.nextInt(4)` for the direction, and only when `Features.isLoaded("larpcraft-blocks")` and the melon resolved (rule 7 row) does it place `melon` at the neighbour when that cell is air above dirt, grass block or farmland, then sets its own meta to 8. A meta-8 stem does not tick; `neighborUpdate` sets it back to 7 when none of the four horizontal neighbours is the melon. Drops: `getDroppedItemCount` = 3, `getDroppedItemId(meta, random)` = seeds while `random.nextFloat() < p(meta)` else −1, `p = (min(meta, 7) + 1) / 15`, which is exactly the two binomials |
| 9 | StationAPI `BlockEvent.BeforeDrop` (`block`, `world`, `x`, `y`, `z`, `meta`, `chance`), `BlockRegistry.INSTANCE#get(Identifier)`, `Features.isLoaded(String)`; `ItemEntity#<init>(World, double, double, double, ItemStack)`, `#pickupDelay`, `World#spawnEntity(Entity)` | StationAPI event listener on the common event bus | Runtime lookup, no build dependency: at `AfterBlockAndItemRegisterEvent` the jar resolves `larpcraft-blocks:melon` once when `larpcraft-blocks` is loaded. A `BeforeDrop` whose `block` is that block is cancelled and, on the authority only, spawns `3 + random.nextInt(5)` slice entities with `Block#dropStack`'s scatter (±0.7·0.5 around the centre, pickup delay 10), each surviving with probability `chance` as `BlockDropListImpl` applies explosion decay. The event fires once per break from `BlockMixin#stationapi_beforeDrop`; `MelonBlock`'s own list is the `null` default and its vanilla count is 0, so nothing else drops |
| 10 | StationAPI `CraftingRegistry.addShapelessRecipe(ItemStack, Object...)` from `AfterBlockAndItemRegisterEvent` | recipes | slice → seed always; nine slices → the melon's item only when the melon resolved (rule 9 row) |
| 11 | `ZombieEntity#getDroppedItemId()I` (protected); `LivingEntity#dropItems()` | mixin: `@Inject(method = "getDroppedItemId", at = @At("RETURN"), cancellable = true)` returning the rotten flesh id | Decision: yes, this jar changes the zombie drop to rotten flesh, which is what Beta 1.8 did when it added the item. `dropItems` rolls `random.nextInt(3)` ∈ {0, 1, 2} and drops that many one by one on the authority: the same uniform 0–2 as 26.4.1 without Looting. No feather drops from zombies afterwards; feathers still come from chickens |
| icons | StationAPI `StationRendererItem#setTexture(Identifier)` (mixed into `Item` by `mixin/render/ItemMixin`) on `TextureRegisterEvent` | client entrypoint | one GUI-atlas sprite per item from `stationapi/textures/item/`, as blocks binds block sprites |

No mixin of this jar touches a `Block` method: the melon is reached through StationAPI's drop event and the stem is a vanilla `CropBlock` subclass.

### Rendering in b1.7.3
Item icons are GUI-atlas sprites bound by the client entrypoint. The stem is a non-cube block whose look varies with metadata, so it uses the blocks route: core `MetaBlock` turns the metadata into the `age` property, and a blockstate picks a baked model per age. StationAPI injects the baked-model dispatch at HEAD of `BlockRenderManager#render(Block, int, int, int)` (`BlockRenderManagerMixin#stationapi_onRenderInWorld`) and into the inventory render, so the stem keeps `CropBlock`'s render type 6 without ever reaching the vanilla crop renderer.

| Block | Models |
|---|---|
| Melon stem | `stationapi/blockstates/melon_stem.json`: `age=0..7` → `block/melon_stem_stage<N>`, `age=8` → `block/melon_stem_attached`. Eight original element models with no parent: two planes rotated 45° about y from y = −1 to y = 2·age + 1 using the top 2·age + 2 rows of `larpcraft-food:block/melon_stem`, `"ambientocclusion": false`, `"tintindex": 0`; the attached model is the stage-7 shape. 26.4.1's `stem_growth0..7` parents are not assumed to ship with StationAPI (only `cube_all`, `cube_column` and `block` are verified), and a model written without a parent cannot be downgraded to a marker model |

The stem texture is grey and is tinted in 26.4.1 (`BlockTintSources#stem`). The client entrypoint registers a `BlockColorProvider` for the stem on `BlockColorsRegisterEvent` through `BlockColors#registerColorProvider(BlockColorProvider, Block...)`: RGB(age × 32, 255 − age × 8, age × 4) for ages 0–7 and −2046180 for age 8. StationAPI's baked quads carry `tintindex` (`BakedQuadFactory`) and `BakedModelRendererImpl` reads `BlockColors`.

## Networking
This jar sends no packet. Stem metadata travels through Beta's block-metadata path (`World#setBlockMeta` → chunk meta → vanilla block updates), furnace cooking runs on the authority, the zombie drop and the melon drop run under `!world.isRemote`, and StationAPI syncs the item and block registries themselves. Both sides need matching jars (plan §5 rule 6).

## Config
One entry, the on/off switch `Feature → Enabled` (plan §3). The jar adds no other option: its values are 26.4.1 constants.

## Assets
Every binary asset is declared in this module's `assets.provenance.json` as `origin: mojang`, `status: placeholder` with its source path (plan §8.3). All seven icons are direct 26.4.1 files (`models/item/<name>.json` are `item/generated` with `layer0`); the stem has one file for all eight stages because 26.4.1's `melon_stem_stage0..7` models all point at `block/melon_stem` through the `stem_growth` parents.

| path | source in 26.4.1 | purpose |
|---|---|---|
| `assets/larpcraft-food/stationapi/textures/item/chicken.png` | `assets/minecraft/textures/item/chicken.png` | raw chicken icon |
| `…/textures/item/cooked_chicken.png` | `assets/minecraft/textures/item/cooked_chicken.png` | cooked chicken icon |
| `…/textures/item/beef.png` | `assets/minecraft/textures/item/beef.png` | raw beef icon |
| `…/textures/item/cooked_beef.png` | `assets/minecraft/textures/item/cooked_beef.png` | steak icon |
| `…/textures/item/melon_slice.png` | `assets/minecraft/textures/item/melon_slice.png` | melon slice icon |
| `…/textures/item/melon_seeds.png` | `assets/minecraft/textures/item/melon_seeds.png` | melon seeds icon |
| `…/textures/item/rotten_flesh.png` | `assets/minecraft/textures/item/rotten_flesh.png` | rotten flesh icon |
| `…/textures/block/melon_stem.png` | `assets/minecraft/textures/block/melon_stem.png` | stem stages 0–7 and the attached stem |

Not shipped: `assets/minecraft/textures/block/attached_melon_stem.png` (the bent tip of an attached stem; the minimal stem stores no facing). `assets/larpcraft-food/stationapi/lang/en_US.lang` holds `item.larpcraft-food.<name>` for the seven items (Steak for `cooked_beef`) and `tile.larpcraft-food.melon_stem=Melon Stem`.

## Core contracts
Consumes three that exist already: `FoodProperties` (this jar registers six items; `larpcraft-hunger` consumes them), `Features` (`isLoaded` for `larpcraft-hunger` and `larpcraft-blocks`) and `MetaBlock` (stem age into block state). Proposes none: no new contract is needed beyond `FoodProperties`, and the two cross-jar links are runtime lookups by identifier, never build dependencies.

## Acceptance checks
1. [server-smoke] With only `larpcraft-food` on a dedicated server it boots; the six items and the melon stem resolve by identifier with unique numeric IDs beyond vanilla's range, no item `larpcraft-food:melon_stem` exists, and `FoodProperties.get` returns the six table values. [gameplay-smoke] With `larpcraft-creative`, all seven items are in the catalog and pick-block on a stem gives seeds.
2. [gameplay-smoke] With `larpcraft-hunger`, from food 18 / saturation 5 each of the six foods lands its nutrition and saturation from the table after `eatTicks` (32) and consumes exactly one item; at food 20 each is refused; the client's animation and burp play as for vanilla food.
3. [gameplay-smoke] Raw chicken cooks to cooked chicken and raw beef to steak in a vanilla furnace: 200 ticks per item, output stacks, `cobblestone → stone` unchanged.
4. [gameplay-smoke] With `larpcraft-blocks`, breaking a melon drops 3–7 melon slices and never the block; nine slices craft a melon and one slice crafts a seed. [unit] The count stays in 3..7 for fixed seeds and every value is reachable.
5. [gameplay-smoke] Seeds plant only on the top face of farmland into air. A stem advances 0 → 7 under light ≥ 9, then places exactly one melon on an adjacent air cell above dirt, grass block or farmland and stops; removing the melon lets it fruit again; a stem with a melon beside it but no valid cell stays 7. Breaking a stem drops 0–3 seeds; a stem without farmland or in the dark breaks and drops. [unit] The growth chance bound, the direction draw and the per-age binomial counts (0, 1, 2, 3 all reachable) for fixed seeds.
6. [gameplay-smoke] A zombie killed on a dedicated server drops 0–2 rotten flesh and no feathers; a chicken still drops feathers. [unit] 0, 1 and 2 all occur for fixed seeds.
7. [gameplay-smoke] Without `larpcraft-hunger`, right-clicking each of the six foods changes nothing: the stack, health and inventory are unchanged.
8. [server-smoke] Without `larpcraft-blocks` the dedicated server boots with no errors; [gameplay-smoke] the stem reaches age 7 and never fruits, a melon placed by other means is not affected, the nine-slice recipe is absent, and slice → seed still works.
9. [loopback-smoke] A client and a dedicated server agree on stem growth (metadata), one melon break with its slices and one furnace cook.

## Deviations and open questions
- **No status effects.** Rotten flesh's 80 % Hunger I (30 s) and raw chicken's 30 % Hunger I (30 s) have no Beta equivalent and no effects system exists (hunger's golden apple has the same gap, plan §7; `station-effects-api-v0` has no modern effect definitions). Both are omitted; an effects feature may add them later through `Consumables`-style hooks. The food values themselves are exact.
- **Zombie drop changed.** Beta 1.7.3's `ZombieEntity#getDroppedItemId` returns feathers, the pre-1.8 placeholder; Beta 1.8 replaced it with rotten flesh and this jar does the same through one mixin. Not ported from the 26.4.1 table: the rare iron ingot / carrot / potato pool (carrots and potatoes do not exist in Beta), the zombie-horse mushroom pool and the chicken-rider music disc. Zombified piglins, husks, drowned and zombie villagers are not in scope; the pigman keeps its Beta drop. Open for the user: add the 2.5 % iron ingot rare drop on player kills, which Beta 1.8 zombies also had?
- **Smelting.** 26.4.1's 0.35 XP per cooked item is dropped (Beta furnaces give none); the smoking and campfire variants have no Beta block.
- **Composting** (slice 50 %, seeds 30 %) is dropped: no composter.
- **Stem without facing.** 26.4.1's attached stem is a separate block facing its fruit and reverts through `AttachedStemBlock#updateShape`; here age 8 marks a fruited stem, it is drawn as the full-height stem and reverts on the next neighbour update when no melon is horizontal. `attached_melon_stem.png` is therefore not shipped. Bone meal does not exist in Beta. Pick-block on a stem: with the stem's automatic block item disabled, `Block#asItem` has nothing to hand to `larpcraft-creative`; if its pick-block yields nothing, use the fallback below, which makes the seeds a `BlockItem`.
- **Seeds identifier — verify at implementation.** StationAPI creates a plain `BlockItem` for every registered block (blocks relies on it); the posting site for runtime-registered blocks was not found in the 2.0.0-alpha.6.5 sources, only the `BlockItemToggle` off switch and `BlockFormOnlyHandler`. If a stem item still appears, fall back to `CustomBlockItemFactoryProvider#getBlockItemFactory()` (the hook the blocks slabs use) with a `BlockItem` subclass whose `useOnBlock` is `SeedsItem`'s, named and textured as seeds; its identifier would then be `larpcraft-food:melon_stem`.
- **Fortune and Silk Touch** on the melon do not exist in Beta; survival always gets 3–7 slices.
- The stem's growth roll uses 26.4.1's `(int)(25 / speed) + 1`, four times likelier per tick than Beta's wheat (`CropBlock#onTick`, `100 / moisture`), with the same moisture arithmetic; wheat itself is unchanged.
- The melon link is one-directional: blocks needs no change, and removing this jar returns melons to dropping nothing (blocks acceptance 2).
- "Inert without hunger" covers eating only; the melon drop, stem, smelting and zombie drop work without `larpcraft-hunger`. Open for the user: gate any of them on hunger too?
- Removing the jar from a world that used it, or turning it off, leaves unknown items and blocks (plan §11); placed stems become air with their seeds lost.
