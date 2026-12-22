# Sprint — spec
Target: b1.7.3 on Babric/StationAPI, `larpcraft-sprint` plus Larpcraft core. The hunger and creative jars are optional.

## Behaviour in 26.4.1
1. Reference: Minecraft 26.4.1. Sprint begins from forward movement plus the sprint key, or a forward double-tap inside the configured window. The key is `key.sprint`, default Left Control; hold mode is default and toggle mode is configurable (`Options#keySprint`, `Options#toggleSprint`, `Options#sprintWindow`). Double-tap window defaults to 7 ticks; 0 disables it (`Options#sprintWindow`).
2. Start requires forward input and sprint eligibility. The player needs food level > 6, except `Abilities.mayfly` bypasses the food gate; a use action whose `UseEffects` disallow sprint blocks starting (`FoodData#hasEnoughFood`, `FoodConstants#SPRINT_LEVEL`, `Player#hasEnoughFoodToDoExhaustiveManoeuvres`, `LocalPlayer#canStartSprinting`, `LocalPlayer#isSlowDueToUsingItem`).
3. Sprint adds a total +0.3 movement-speed modifier, i.e. 1.30× base movement speed. The local client predicts it; the server receives the sprint-state transition and applies authoritative state (`LivingEntity#SPEED_MODIFIER_SPRINTING`, `LivingEntity#setSprinting`, `LocalPlayer#sendIsSprintingIfNeeded`, `ServerGamePacketListenerImpl#handlePlayerCommand`). The sprint speed modifier also affects camera FOV: the attribute speed factor is blended halfway with 1.0, yielding 1.15× with only sprint active (`AbstractClientPlayer#getFieldOfViewModifier`, `LivingEntity#SPEED_MODIFIER_SPRINTING`).
4. Sprint movement costs 0.1 exhaustion per metre of on-ground horizontal distance, and a sprint jump costs 0.2 (`ServerPlayer#checkMovementStatistics` and `#jumpFromGround`). Airborne movement incurs no sprint distance cost. Swimming has its own cost. `Player#causeFoodExhaustion` does nothing while `Abilities#invulnerable`.
5. Sprint ends when forward input or sprint eligibility is lost, or on a hard horizontal collision (minor collisions are excluded) (`LocalPlayer#shouldStopRunSprinting`, `LocalPlayer#isSprintingPossible`). The shared sprint flag and speed modifier must be cleared together (`LivingEntity#setSprinting`).
6. A use action that slows movement and disallows sprint prevents starting and clears the double-tap window (`LocalPlayer#isSlowDueToUsingItem`). No general stop-on-damage rule is present; a sprinting attacker stops after a successful attack that causes knockback (`Player#causeExtraKnockback`).
7. The sprint state is shared entity data: sprint is flag bit 3, so other clients see the state and apply sprint presentation (`Entity#FLAG_SPRINTING`, `Entity#setSprinting`, `SynchedEntityData`, `LivingEntity#DATA_LIVING_ENTITY_FLAGS`).
8. With `Abilities.mayfly`, hunger does not block sprint. While flying, sprint doubles flying speed rather than relying only on the walking-speed attribute (`Player#hasEnoughFoodToDoExhaustiveManoeuvres`, `Player#canSprint`). The flying FOV modifier is 1.1 (`AbstractClientPlayer#getFieldOfViewModifier`). No sprint exhaustion is charged while flying, because only the on-ground branch of `ServerPlayer#checkMovementStatistics` has a cost.

## Constants
| name | value | source |
|---|---:|---|
| Sprint speed modifier | +0.30 total (1.30× base) | `LivingEntity#SPEED_MODIFIER_SPRINTING` |
| Sprint FOV multiplier (no other effects) | 1.15× | `AbstractClientPlayer#getFieldOfViewModifier` + `LivingEntity#SPEED_MODIFIER_SPRINTING` |
| Sprint food threshold | food level > 6 | `FoodData#hasEnoughFood`, `FoodConstants#SPRINT_LEVEL` |
| Sprint exhaustion | 0.1 per metre | `ServerPlayer#checkMovementStatistics`, `FoodConstants#EXHAUSTION_SPRINT` |
| Sprint-jump exhaustion | 0.2 | `ServerPlayer#jumpFromGround`, `FoodConstants#EXHAUSTION_SPRINT_JUMP` |
| Sprint-jump horizontal impulse | 0.2 | `LivingEntity#jumpFromGround` |
| Sprint key | `key.sprint`, Left Control | `Options#keySprint` |
| Double-tap window | 7 ticks (0 disables; range 0–10) | `Options#sprintWindow` |
| Toggle sprint | false (hold by default) | `Options#toggleSprint` |
| Flying FOV modifier | 1.1× | `AbstractClientPlayer#getFieldOfViewModifier` |
| Flying sprint speed | 2× flying speed | `Player#canSprint` |

## Target hooks in b1.7.3
| rule # | b1.7.3 class#member (BIN, javap-verified) | mechanism: StationAPI event / core contract / mixin | notes |
|---:|---|---|---|
| 1 | `GameOptions#allKeys`; `KeyBinding#translationKey`, `KeyBinding#code` | StationAPI event | Register `key.sprint` in `KeyBindingRegisterEvent` so it appears in Controls and is saved/remappable; default Left Control (BIN key code 29). Sprint mode and double-tap window come from the jar's config (see Config). |
| 1–2 | `ClientPlayerEntity#updateKey`, `#releaseAllKeys`; `Input#update` in `ClientPlayerEntity#tickMovement` | mixin | Maintain local key state; decide before movement from current forward input. |
| 3 | `LivingEntity#travel(float,float)` | mixin | Multiply the speed argument of `moveNonSolid` by 1.30 for the local sprinter. Scaling raw input would be normalized away; existing velocity stays intact. |
| 4 | `PlayerEntity#jump`, `#updateMovementStats` | mixin | Apply jump impulse locally; charge the local authority in singleplayer. |
| 4 | core `ServerMovement` (fed by core's `ServerPlayNetworkHandler#onPlayerMove` hook) | listener | In multiplayer, charge once for accepted on-foot movement. Infer a jump from a small rise leaving the ground; exclude liquid, ladders and flight from sprint charges. |
| 5 | `Entity#horizontalCollision` | client check | Stop on a hard collision, defined using the angle between intended and achieved movement. |
| 6 | core `PlayerAttack` (fed by core's `PlayerEntity#attack` hook) | listener | Clear sprint after an attack causes knockback; do not stop for arbitrary incoming damage. |
| 7 | `Entity#getFlag(int)`, `Entity#setFlag(int, boolean)`; `DataTracker#getByte(int)`, `DataTracker#set(int, Object)`; `EntityTrackerUpdateS2CPacket#trackedValues` | core contract | `PlayerDataTracker` exposes the sprint flag on remote players. Store it in unused shared flag bit 3 (bits 0–2 are used for fire, sneaking and vehicle); vanilla data-tracker updates carry it to observers. |
| 3, 5, 8 | StationAPI `PacketRegisterEvent` | typed packet | Start/stop travels separately from vanilla movement; update bit 3 on the server. |
| 3 | `GameRenderer#getFov(float)` | mixin | Apply the sprint camera modifier to the local player view, scaled by `fovEffectScale`; flight’s separate 1.1 factor remains intact. |

## Networking
- Singleplayer has no networking or integrated server. The local world is authoritative.
- The client predicts sprint immediately and sends start/stop through a StationAPI managed packet. Dedicated servers validate food, abilities and player state, but vanilla sends no on-foot forward-key state. Motion still uses vanilla position packets.
- The entity tracker distributes the server's transient sprint flag to nearby observers and the owner. Sprint does not persist in saves.
- The `FoodState` provider receives exhaustion in the authoritative world. GCAPI supplies the server's `minFoodToSprint` for prediction when connecting to a matching modded server.

## Config
- ModMenu → Larpcraft Sprint, or `config/larpcraft-sprint/config.yml`. `Feature → Enabled` is the on/off switch (plan §3): off equals the jar being absent and applies at the next start.
- The numeric ranges below are effective bounds; a valid number outside the range uses the nearest bound.

Client entries — local, changeable live in the config screen, not synced:

| entry | type | default | range | meaning |
|---|---|---|---:|---|
| `toggleSprint` | boolean | false | | Off: hold the sprint key. On: the key toggles sprinting (`Options#toggleSprint`) |
| `doubleTapWindow` | int | 7 | 0–10 | Ticks for a forward double-tap; 0 disables it (`Options#sprintWindow`) |
| `fovEffectScale` | float | 1.0 | 0–1 | Scales the 1.15× sprint FOV down to 1.0× at 0; 26.4.1's general FOV-effects option (`Options#fovEffectScale`) |

Gameplay entries use the server's values in multiplayer and local values in singleplayer. They only affect gameplay when a food provider is present.

| entry | type | default | range | meaning |
|---|---|---|---:|---|
| `minFoodToSprint` | int | 6 | 0–20 | Sprint needs food strictly above this value; 0 disables the gate |
| `sprintExhaustion` | float | 0.1 | 0–100 | Exhaustion per metre of on-ground sprint distance (`FoodConstants#EXHAUSTION_SPRINT`); 0 makes sprinting free |
| `sprintJumpExhaustion` | float | 0.2 | 0–100 | Exhaustion per sprint jump (`FoodConstants#EXHAUSTION_SPRINT_JUMP`) |

`larpcraft-hunger` multiplies every exhaustion source, including these two, by its own `exhaustionMultiplier`.

## Assets
| path | source path in the 26.4.1 client jar | purpose |
|---|---|---|
| — | — | None; sprint has no textures or sounds. |

## Core contracts
`PlayerDataTracker` carries the sprint flag, `Abilities` supplies flying state and its food bypass, and `FoodState` exposes the optional hunger provider. Without a provider, food checks and exhaustion charges are inert. Sprint owns its GCAPI root and its StationAPI packet.

## Acceptance checks
Verified 2026-12-20; `[smoke]` is `smokeClient -Plarpcraft.features=sprint`, with `-Plarpcraft.smokeFood=true` wherever a food system is needed.
1. [smoke] `key.sprint` is listed in Controls and defaults to Left Control; the jar's config screen opens from ModMenu; hold mode is the default; toggle mode and the 7-tick double-tap work, and 0 disables it. [manual] Rebinding.
2. [smoke] Forward + sprint key and a valid double-tap start sprint; releasing forward or the sprint key stops it. [manual] Stationary and backward input cannot start it.
3. [smoke] Food 7 passes the default gate and food 6 fails it; `mayFly` bypasses the gate; threshold 0 admits food 0. Without a food system there is no gate, whatever the threshold.
4. [multiplayer-smoke] A dedicated server accepts an eligible start and refuses one at food 0 without charging for it. [smoke] No forward input and a hard collision end the sprint. [unit] A shallow collision does not.
5. [smoke] Forward movement is 1.30× walking; a sprint jump adds the facing impulse; camera FOV widens 1.15×, and `fovEffectScale` 0 removes the widening. [manual] The 1.1× flight factor.
6. [smoke] 10.9 m of on-ground sprinting charge 1.088 exhaustion and a sprint jump 0.2, once. [multiplayer-smoke] A dedicated server charges 0.304 for the 3 m a client sprints, and the client charges nothing. [manual] Swimming and airborne movement.
7. [multiplayer-smoke] The server sees a genuine client's start and stop; with the server at `minFoodToSprint` 13 and the client at 6, the client reads 13 after joining and 6 again after leaving. [manual] Observe sprint metadata on a second client.
8. [unit] Default gate passes at 7 and fails at 6. Threshold 0 has no gate even at food 0; without a provider even threshold 20 is inert. Cost 0.5 charges 5.0 for 10 m; cost 0 charges nothing. Out-of-range config values use the nearest documented bound.

## Deviations and open questions
- Beta food and bows do not have a sustained use action. This jar does not invent a timer or change either item.
- Key-started sprints stop on key release in Hold mode or a second tap in Toggle mode. A forward double-tap starts a separate sprint that ends when forward input or eligibility is lost.
- A client and a server that disagree on eligibility (jar sets that differ, e.g. a food system only on the server) behave as follows: the server refuses the start and charges nothing, while the client keeps its predicted sprint and asks again every tick. Supported packs run the same jars on both sides, where eligibility follows the synced values.
- Server-side costs rely on GCAPI's server sync, which GCAPI 3.2.5 gets wrong; core repairs it (plan §5).
