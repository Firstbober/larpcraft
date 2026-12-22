# Hunger — spec
Status: **implemented and verified 2026-12-20** (`tools/lp smoke client hunger`, `tools/lp smoke multiplayer`, unit tests). Manual items remain as listed under acceptance checks.

## Behaviour in 26.4.1
Reference: Minecraft 26.4.1; target: b1.7.3 BIN on Babric + StationAPI; jar `larpest-hunger`, hard-depends on `larpest` core.

1. A player starts at food 20, saturation 5, exhaustion 0, and timer 0 (`FoodData#foodLevel`, `#saturationLevel`, `#exhaustionLevel`, `#tickTimer`, `FoodConstants#START_SATURATION`, `FoodData#DEFAULT_EXHAUSTION_LEVEL`, `#DEFAULT_TICK_TIMER`). `FoodData#addAdditionalSaveData` / `#readAdditionalSaveData` persist all four.
2. Eating adds `FoodProperties#nutrition` to food (clamped to 0–20) and `FoodProperties#saturation` to saturation (clamped to 0–current food); saturation from modifiers is `nutrition × modifier × 2` (`FoodData#add`, `FoodData#eat`, `FoodConstants#saturationByModifier`). Eating does not directly heal. `Player#canEat` blocks ordinary food when full; `FoodProperties#canAlwaysEat` bypasses that gate.
3. Standard food uses `Consumables#DEFAULT_FOOD` / `#defaultFood`: EAT animation, `SoundEvents#GENERIC_EAT`, consume particles, and 1.6 seconds (=32 ticks by `Consumable#consumeTicks`). At completion `Consumable#onConsume` applies food properties, emits the consume sound and player burp (`FoodProperties#onConsume`, `SoundEvents#PLAYER_BURP`), then consumes one item. `LivingEntity#startUsingItem` / `#updateUsingItem` own the use timer. Cake is the exception: `CakeBlock#eat` is an immediate slice interaction, adding 2 food and `2 × 0.1 × 2 = 0.4` saturation, then advances/removes the block.
4. Exhaustion accumulates to a cap of 40 (`FoodData#addExhaustion`). Only when it is strictly above 4 (`FoodConstants#EXHAUSTION_DROP`, `FoodData#tick`) does one 4-point step occur: remove 1 saturation if positive, otherwise remove 1 food unless difficulty is Peaceful. Costs: swim 0.01/m (`FoodConstants#EXHAUSTION_SWIM`), sprint 0.1/m on ground (`#EXHAUSTION_SPRINT`), walk/crouch 0 (`#EXHAUSTION_WALK`, `#EXHAUSTION_CROUCH`), jump 0.05 / sprint-jump 0.2 (`#EXHAUSTION_JUMP`, `#EXHAUSTION_SPRINT_JUMP`), successful mine 0.005 (`#EXHAUSTION_MINE`), attack 0.1 (`#EXHAUSTION_ATTACK`), and damage uses the applied `DamageSource#getFoodExhaustion`. Regeneration adds exhaustion as described below (`FoodConstants#EXHAUSTION_HEAL`). `Player#causeFoodExhaustion` does nothing while `Abilities#invulnerable`.
5. With `GameRules#NATURAL_HEALTH_REGENERATION` enabled, a hurt player at food 20 and positive saturation increments the timer; every 10 ticks it heals `min(saturation, 6) / 6` health and adds that saturation amount as exhaustion (`FoodConstants#HEALTH_TICK_COUNT_SATURATED`, `#EXHAUSTION_HEAL`, `FoodData#tick`). Otherwise, at food ≥18 and healable, every 80 ticks it heals 1 and adds 6 exhaustion (`FoodConstants#HEAL_LEVEL`, `#HEALTH_TICK_COUNT`, `#EXHAUSTION_HEAL`, `LivingEntity#canHealNaturally`).
6. Peaceful has its own server regeneration (`ServerPlayer#tickRegeneration`): while natural regeneration is enabled, heal 1 and add 1 saturation every 20 ticks (saturation capped at 20), and add 1 food every 10 ticks while below 20 (`FoodConstants#MAX_SATURATION`, `#MAX_FOOD`).
7. At food 0 (`FoodConstants#STARVE_LEVEL`), the timer produces 1 starvation damage every 80 ticks (`FoodConstants#HEALTH_TICK_COUNT`, `FoodData#tick`, `DamageTypes#STARVE`): Easy only while health >10, Normal while health >1, Hard at any positive health (`Difficulty#EASY`, `#NORMAL`, `#HARD`). Peaceful prevents food loss and starvation damage. Starvation does not depend on the natural-regeneration gamerule.
8. The food HUD has 10 slots, each representing 2 food, with full/half/empty icons; at zero saturation the icons jitter with a period that shortens as food falls (`Hud#extractFood`, `#FOOD_FULL_SPRITE`, `#FOOD_HALF_SPRITE`, `#FOOD_EMPTY_SPRITE`). It is drawn after hearts and before air bubbles, and omitted when the vehicle has its own health row (`Hud#extractPlayerHealth`); status bars render only when the game mode can hurt the player (`Hud#extractHotbarAndDecorations`). A Hunger effect selects alternate tinted sprites (`Hud#FOOD_FULL_HUNGER_SPRITE`, etc.).
9. The server owns food state and sends health, food, and saturation together (`ServerPlayer#doTick`, `ClientboundSetHealthPacket#getFood`, `#getSaturation`). Starvation damage is a distinct source and uses the `death.attack.starve` message path (`DamageTypes#STARVE`, `DamageSource#getLocalizedDeathMessage`).
10. Modern golden apple is always edible and gives 4 nutrition / 9.6 saturation (`Foods#GOLDEN_APPLE`, `FoodProperties#canAlwaysEat`); it also grants Regeneration II for 100 ticks and Absorption I for 2400 ticks (`Consumables#GOLDEN_APPLE`). These effects are separate from the food update.

## Constants
Food values below are effective nutrition/saturation points (not saturation modifiers). Eat ticks use `Consumables#DEFAULT_FOOD`; the legacy `meat` bit is retained for registry compatibility, not used by modern hunger arithmetic.

| Name | value | source |
|---|---|---|
| Initial food / saturation / exhaustion / timer | 20 / 5 / 0 / 0 | `FoodData#foodLevel`, `#saturationLevel`, `#DEFAULT_EXHAUSTION_LEVEL`, `#DEFAULT_TICK_TIMER`, `FoodConstants#START_SATURATION` |
| Food / saturation maxima | 20 / 20 | `FoodConstants#MAX_FOOD`, `#MAX_SATURATION` |
| Exhaustion cap / step | 40 cap; step when `>4`, subtract 4 | `FoodData#addExhaustion`, `FoodConstants#EXHAUSTION_DROP` |
| Sprint gate / heal gate / starvation level | `>6` / `≥18` / `0` | `FoodData#hasEnoughFood`, `FoodConstants#SPRINT_LEVEL`, `#HEAL_LEVEL`, `#STARVE_LEVEL` |
| Regeneration / starvation intervals | 10 / 80 ticks | `FoodConstants#HEALTH_TICK_COUNT_SATURATED`, `#HEALTH_TICK_COUNT` |
| Standard food use | 1.6 s; 32 ticks; EAT; generic eat sound | `Consumable#DEFAULT_CONSUME_SECONDS`, `#consumeTicks`, `Consumables#defaultFood`, `SoundEvents#GENERIC_EAT` |
| Exhaustion costs | swim .01/m; sprint .1/m; walk/crouch 0; jump .05; sprint-jump .2; mine .005; attack .1; healing 6 | `FoodConstants#EXHAUSTION_SWIM`, `#EXHAUSTION_SPRINT`, `#EXHAUSTION_WALK`, `#EXHAUSTION_CROUCH`, `#EXHAUSTION_JUMP`, `#EXHAUSTION_SPRINT_JUMP`, `#EXHAUSTION_MINE`, `#EXHAUSTION_ATTACK`, `#EXHAUSTION_HEAL` |
| Apple | 4 / 2.4; meat=false; always=false; 32 ticks | `Foods#APPLE`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD` |
| Golden apple | 4 / 9.6; meat=false; always=true; 32 ticks | `Foods#GOLDEN_APPLE`, `Consumables#GOLDEN_APPLE`, `FoodConstants#saturationByModifier` |
| Bread | 5 / 6; meat=false; always=false; 32 ticks | `Foods#BREAD`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD` |
| Raw porkchop | 3 / 1.8; meat=true; always=false; 32 ticks | `Foods#PORKCHOP`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD`, BIN `FoodItem#isMeat` |
| Cooked porkchop | 8 / 12.8; meat=true; always=false; 32 ticks | `Foods#COOKED_PORKCHOP`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD`, BIN `FoodItem#isMeat` |
| Raw fish (cod) | 2 / 0.4; meat=false; always=false; 32 ticks | `Foods#COD`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD` |
| Cooked fish (cod) | 5 / 6; meat=false; always=false; 32 ticks | `Foods#COOKED_COD`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD` |
| Mushroom stew | 6 / 7.2; meat=false; always=false; 32 ticks | `Foods#MUSHROOM_STEW`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD` |
| Cookie | 2 / 0.4; meat=false; always=false; 32 ticks | `Foods#COOKIE`, `FoodConstants#saturationByModifier`, `Consumables#DEFAULT_FOOD` |
| Cake slice | 2 / 0.4; meat=false; always=false; immediate | `CakeBlock#eat`; modifier formula `FoodConstants#saturationByModifier` |
| Peaceful regen intervals | 20 ticks for health/saturation; 10 ticks for food | `ServerPlayer#tickRegeneration` |

## Target hooks in b1.7.3
All target identifiers below are BIN names verified with `javap -p` against the pinned merged jar. StationAPI inspection: `GameTickEvent.End` is global, `PlayerEvent` has no player-tick/use event, and `station-gui-api-v0` supplies screen events rather than a HUD bar hook; use mixins where no matching API exists. `PacketRegisterEvent` and `AfterBlockAndItemRegisterEvent` are available.

| rule # | b1.7.3 class#member (BIN, javap-verified) | mechanism: StationAPI event / core contract / mixin | notes |
|---|---|---|---|
| 1, 4–7 | `PlayerEntity#tick`, `ServerPlayerEntity#playerTick(boolean)`, `World#difficulty`, `GameOptions#DIFFICULTY_KEYS` | mixin; core `PlayerData` | Server tick owns state. Difficulty is an `int` in `World#difficulty`; key order is Peaceful/Easy/Normal/Hard, not a `Difficulty` enum. |
| 1 | `PlayerEntity#readNbt(NbtCompound)`, `#writeNbt(NbtCompound)` | core contract | Store food, saturation, exhaustion, timer in the NBT-backed player attachment; copy on respawn per `PlayerData`. |
| 2–3 | `Item#APPLE`, `#GOLDEN_APPLE`, `#BREAD`, `#RAW_PORKCHOP`, `#COOKED_PORKCHOP`, `#RAW_FISH`, `#COOKED_FISH`, `#MUSHROOM_STEW`, `#COOKIE`, `#CAKE`; `ItemStack#use(World,PlayerEntity)`, `FoodItem#use(ItemStack,World,PlayerEntity)`, `MushroomStewItem#use(ItemStack,World,PlayerEntity)`, `StackableFoodItem#<init>(int,int,boolean,int)` | `AfterBlockAndItemRegisterEvent`; mixin | Seed the core registry for every b1.7.3 food. Replace instant healing; keep stew's bowl remainder. Cookie inherits the food use path; its item is a `StackableFoodItem`. |
| 2 | `CakeBlock#onUse(World,int,int,int,PlayerEntity)`, `#tryEat(World,int,int,int,PlayerEntity)` | mixin | The cake item places a block; slices stay immediate as in 26.4.1 and share the cake food property. |
| 3, 4 | `PlayerEntity#jump()`, `#damage(Entity,int)`, `#updateMovementStats(double,double,double)`, `ServerPlayerInteractionManager#finishMining(int,int,int)` | mixin; core `ServerMovement` and `PlayerAttack` listeners in `HungerDedicated`/`HungerServer` | Apply costs only in the authoritative world: jump and damage through `PlayerEntity` hooks, mining on the server, swimming from local movement (singleplayer) or accepted movement packets (dedicated server, together with the first tick of a non-sprint jump), attacks from `PlayerAttack`. Supply `FoodState.Provider` for food-level reads and exhaustion. Scale all charges once by `exhaustionMultiplier`; sprint reports its own distance and jump costs, so a sprint jump adds nothing here. |
| 1, 4–7 | `PlayerEntity#tickMovement` peaceful heal | `@ModifyArg` | Vanilla heals one point every 20 ticks in Peaceful; the call now heals 0 and the hunger tick owns that regeneration. |
| 3 | `ClientPlayerEntity#tickMovement()` (tail), `HeldItemRenderer#render(float)`, `PlayerEntityRenderer#render(PlayerEntity,double,double,double,float,float)` | client mixins; `PlayerDataTracker` entry 30 | The client watches the use button and cancels on release; the first-person item moves toward the mouth while the local player eats; other players show the raised-arm pose and a head roll while the shared item-use ticks are positive. |
| 5–7 | `LivingEntity#heal(int)`, `#damage(Entity,int)`, `ServerPlayerEntity#heal(int)`, `#onKilledBy(Entity)` | mixin | Feed regen and starvation through server health; target has no typed starvation damage source, so emit a feature-local starvation death message when this damage kills. |
| 8 | `InGameHud#render(float,boolean,int,int)`, `DeathScreen#render(int,int,float)` | client mixins | Draw the food row after the air row, hidden while `Abilities#invulnerable`; show "You starved to death" on the death screen while `HungerState#starved` is set. No StationAPI HUD-layer event was found. |
| 9 | `HealthUpdateS2CPacket#health`, `#read(DataInputStream)`, `#write(DataOutputStream)` | `PacketRegisterEvent` | Existing packet carries health only; never change its vanilla wire format. `larpest-hunger:state` adds food, saturation and the starved flag. |

## Networking
- The server is authoritative for hunger, saturation, exhaustion, timers, eating completion, healing, and starvation; singleplayer's authority is the client's own world. Vanilla's own use packets start eating on a dedicated server: each repeat of a held right click reaches `ItemStack#use` there, and `Eating.begin` is idempotent while the same item is in hand. One custom C2S packet, `larpest-hunger:cancel_eating`, reports that the client released the use button. The client predicts only the hand animation and sounds; it never decrements inventory or changes food or health.
- The server stops eating on its own when the held item changes or the player dies or takes damage. The client stops predicting when the use button is released or a screen opens, and tells the server.
- `larpest-hunger:state` carries food, saturation and the starved flag to the owning client whenever they change; exhaustion and timers stay on the authority, health uses the vanilla update. `PlayerDataTracker` entry 30 carries the remaining item-use ticks to observers; completion and remainders (stew bowl) arrive through vanilla inventory sync. Both packets are StationAPI managed packets on `PacketRegisterEvent`; the S2C packet is applied through `HungerStateListener`, which a client mixin adds to the network handler.
- The config entries below are server-synced GCAPI entries, delivered at login; the client reads `eatTicks` for its prediction.

## Config
One GCAPI root owned by this jar. There is no `enabled` entry: removing the jar is the only switch (plan §3). Every entry is gameplay, so every entry is server-synced (`multiplayerSynced = true`): on a server the server's values apply, in singleplayer the local ones. Defaults reproduce 26.4.1 exactly; server-smoke checks run at defaults, and the entries are verified by unit tests on the tick function.

| category | entry | type | default | range | meaning |
|---|---|---|---:|---|---|
| drain | `exhaustionMultiplier` | float | 1.0 | 0–100 | Multiplies every exhaustion source once, whatever reported it: sprint and sprint-jump (rates from `larpest-sprint`), jump, swim, mine, attack, damage taken, healing. 0 means activity never drains food |
| regeneration | `naturalRegeneration` | boolean | true | | Off disables both healing branches; starvation is unaffected, as with `GameRules#NATURAL_HEALTH_REGENERATION` |
| regeneration | `regenMinFood` | int | 18 | 0–20 | Ordinary branch needs food at or above this (`FoodConstants#HEAL_LEVEL`) |
| regeneration | `regenTicks` | int | 80 | 1–72000 | Ordinary branch interval (`FoodConstants#HEALTH_TICK_COUNT`) |
| regeneration | `fastRegeneration` | boolean | true | | Enables the saturated branch |
| regeneration | `fastRegenMinFood` | int | 20 | 0–20 | Saturated branch needs food at or above this and positive saturation |
| regeneration | `fastRegenTicks` | int | 10 | 1–72000 | Saturated branch interval (`FoodConstants#HEALTH_TICK_COUNT_SATURATED`) |
| starvation | `starvation` | boolean | true | | Off: zero food never damages |
| starvation | `starvationTicks` | int | 80 | 1–72000 | Interval between starvation damages (`FoodConstants#HEALTH_TICK_COUNT`) |
| starvation | `starvationMinHealth` | int | -1 | -1–20 | `-1` keeps the 26.4.1 difficulty rule (Easy stops at 10 health, Normal at 1, Hard never); any other value is a floor on every difficulty |
| eating | `eatTicks` | int | 32 | 1–72000 | Eating duration for every food (`Consumable#consumeTicks`) |

Implementation: the tick is a pure function of state, settings, difficulty and health that returns the drain/heal/starve outcomes; mixins apply the outcomes to the player. Values outside their range are clamped when the file is loaded or saved.

Not configurable, on purpose: starting values, maxima, the 4-point exhaustion step, food values per item (core `FoodProperties` registry), Peaceful regeneration intervals, damage per starvation tick, and the non-sprint exhaustion sources.

Examples, not presets. Forgiving: `exhaustionMultiplier 0.5`, `regenMinFood 14`, `starvationMinHealth 10`. Harsh: `exhaustionMultiplier 2`, `fastRegeneration false`, `starvationTicks 40`.

## Assets
| path | source in 26.4.1 | purpose |
|---|---|---|
| `assets/larpest-hunger/textures/gui/hunger/food.png` | `assets/minecraft/textures/gui/sprites/hud/food_full.png`, `food_half.png`, `food_empty.png`, composed into one 256×256 sheet (full, half, empty at u = 0, 9, 18) | Food row; bound through `StationTextureManager` |
| `assets/larpest-hunger/stationapi/sounds/sound/eat.ogg` | `sounds/random/eat1.ogg` (`entity.generic.eat` in `sounds.json`; asset index 36) | Eat sound, through StationAPI's Audio Loader |
| `assets/larpest-hunger/stationapi/sounds/sound/burp.ogg` | `sounds/random/burp.ogg` (`entity.player.burp`) | Consume sound |

`assets/larpest-hunger/stationapi/lang/en_US.lang` holds `larpest-hunger.death.starved`. b1.7.3 has no item-crumb particle, so eating plays sounds only. Hunger-effect-tinted HUD sprites are omitted with status effects.

## Core contracts
Consumes plan §6: `PlayerData` (this jar registers `HungerState` from its entrypoint), `FoodProperties` (this jar seeds vanilla foods), `FoodState` (this jar supplies the provider), `PlayerDataTracker` entry 30, `ServerMovement` and `PlayerAttack` (listeners registered by `HungerDedicated` and `HungerFeature`), `Abilities` (HUD visibility, no exhaustion while invulnerable), and StationAPI managed packets. Config is the jar's own GCAPI root (plan §8.5).

## Acceptance checks
`[gameplay]` is the hunger scenario of `tools/lp smoke client hunger` (singleplayer authority); `[multiplayer]` is `tools/lp smoke multiplayer`.
1. [gameplay] A fresh player is 20 / 5 / 0 / 0; the four values survive `writeNbt`/`readNbt`, and a real respawn copies them to the new player.
2. [gameplay] Ordinary food is refused at food 20; golden apple, bread, cookie and stew each change nothing before `eatTicks`, land their table value on it, leave the table remainder (stew a bowl), and cake adds 2 once and is refused at full food.
3. [gameplay] Exhaustion of exactly 4 does not step and 4.01 does, spending saturation before food, never food in Peaceful; the cap is 40; the multiplier scales a charge once. [unit] Jump, attack, mining, swimming and damage costs; [multiplayer] the sprint jar's ground cost lands in the same state.
4. [gameplay] Fast and ordinary regeneration heal on their intervals with their exhaustion, also at non-default intervals; [unit] defaults; [gameplay] Peaceful adds one food per 10 ticks, one saturation per 20 and heals one per 20 ticks, and only once.
5. [gameplay] Starvation at food 0 follows the difficulty floors (Peaceful none, Easy above 10, Normal above 1, Hard always) and kills at health 1 on Hard; the death is marked starved. [manual] The death screen shows the starvation line.
6. [multiplayer] The server's food 14 and saturation 3 reach the client through the state packet; a real client's use packets make the server eat the apple (food 18, saturation 5.4) and the client reads the result. The client sends no hunger value.
7. [gameplay] The food row shows the player's level (screenshot at food 7, zero saturation). [manual] Jitter and hiding for an invulnerable player.
8. [manual] Eating animation, eat and burp sounds, remote pose.
9. [unit] Non-default settings: `naturalRegeneration=false`, `regenMinFood=14` with `regenTicks=10`, `fastRegeneration=false`, `exhaustionMultiplier=0` and `0.5`, `starvation=false`, `starvationMinHealth=10`, `starvationTicks=40`. [gameplay] `eatTicks=8` completes on tick 8.
10. [unit] Out-of-range config values use the nearest bound.

## Deviations and open questions
- Golden apple keeps modern always-edible food gain but does not apply Regeneration II or Absorption I in this feature. StationAPI `station-effects-api-v0` offers generic `EntityEffect`/`EntityEffectType` registration, ticking, NBT lifecycle, and `StationEffectsEntity` storage/networking, but no ready-made modern effect definitions or absorption-health pool. Implementing both effects here would smuggle a second system into hunger; defer them to an effects feature (matching plan §7). Hunger-tinted HUD sprites are likewise deferred.
- b1.7.3 has no `Difficulty` enum or mapped `DamageSource` type; use `World#difficulty` integer and feature-local starvation damage/message. `ServerPlayerEntity#onKilledBy(Entity)` handles inventory drops, not a modern cause-specific message.
- b1.7.3 has no `doNaturalRegeneration` gamerule; the toggle is this jar's `naturalRegeneration` config entry (per install, not per world). No shared game-rule contract is added.
- b1.7.3 health is a whole number: saturated regeneration adds `min(saturation, 6) / 6` points to a saved carry and heals each whole point it reaches, where 26.4.1 heals fractions directly.
- The food row sits one row above the hearts, on the right half of the air row: b1.7.3 draws armour where 26.4.1 draws food, and vanilla air stays where it is.
- Sounds and the first-person animation play only for the eating player's own client; other players see the pose and hear nothing.
- Starvation never damages in Peaceful. 26.4.1's condition would damage an above-10-health player there, but its Peaceful food gain keeps food from reaching 0; Larpest states the outcome rather than the accident.
- Loaded saturation is kept even when it exceeds the food level, as in 26.4.1's `readAdditionalSaveData`.
- A client that releases the use button sends `cancel_eating`; a client that disconnects mid-bite lets the server finish that one item.
