---
name: larpcraft-port
description: Port or change a Larpcraft feature, map a modern mechanic to BIN hooks, or integrate StationAPI, GCAPI and optional jars.
---

# Port one behaviour

## Route and scope

- Route by task cost: main owns orchestration, shared API decisions and integration; `sonic` handles bounded mechanical work; `task` handles substantial implementation. Avoid standalone recon if the implementation owner can map code during implementation. Do not force model settings.
- Start with `tools/lp brief FEATURE` (substitute the feature). It provides scoped behaviour, acceptance/deviations, mapped hooks, live owners and cached descriptors. Narrow it with e.g. `--rules 1,3-4 --checks 2`; read only relevant spec sections/ranges, not the whole spec. Distinguish reference behaviour from what Beta can express.
- Decide shared API contracts before splitting. One integrator owns shared hooks, manifests and final integration. Workers edit only their owned files and do not run verification, builds, tests, linters, formatters or smoke checks; the main/integrator verifies after handoff.

## API-first lookup

1. `tools/lp prepare` snapshots Loom's **named** Beta, StationAPI and GCAPI types into ignored build output. Run once and after build/dependency changes, not per query. Add `--reference` if pinned modern sources are absent (JDK 25). Never rely on `/tmp` paths or cache hashes.
2. Query declarations before browsing source: `tools/lp api [--parents] 'Class#memberGlob' ...`. It returns exact declared JVM members/descriptors, up to 12 per query; `--parents` includes superclass declarations. Use `docs/names.md` to translate ambiguous names. Then inspect only the source range needed to decide behaviour.

   ```sh
   tools/lp api 'FoodData#tick' 'FoodData#addExhaustion'
   tools/lp api --parents 'PlayerEntity#attack'
   tools/lp src --ref FoodData#tick FoodData#addExhaustion
   tools/lp src FoodItem#use PlayerEntity#attack PacketRegisterEvent GCCore#loadServerConfig
   tools/lp sig FoodItem use '<init>'
   tools/lp sig --code PlayerEntity attack
   ```

   `src` returns paths and numbered literal matches. Read a range around the decision, not a whole class. Use bytecode to resolve call order and overloads, not decompiler guesses. Long disassemblies go to a local file.

## Shared decisions and worker handoff

Every feature jar has one restart-only switch, `Feature → Enabled` in its GCAPI config. Mark the entry `requiresRestart = true`; implement `FeatureToggle` to capture it after GCAPI's first load. Register `Features.registerToggle(MOD_ID, XConfig::enabled)` in the entrypoint constructor. Gameplay guards use the captured value, not GCAPI's live field. `InitEvent` can run before capture; put config-dependent registrations (including providers and attachments) in later registry or packet events. Off must equal absent.

Decide state owner, absent-provider behaviour, logical side and one hook per outcome. Example: sprint's local movement hook and dedicated accepted-packet hook are different; never charge both for the same action. Reuse core before adding a mixin: `PlayerData` for persistent attachments, `PlayerDataTracker` for observed state, `FoodState` and `FoodProperties` for food, `Abilities`/`GameMode` for game mode, `ServerMovement`, `PlayerAttack` and `PlayerDamage` listener lists for dedicated-server movement, melee hits and damage (core owns those injection points), `BlockStates.setMeta` for every metadata change a client must see, and `Commands` roots for commands. Plan §6 lists proposals; check live inventory with `tools/lp brief`.

Use this exact worker handoff template; provide relevant numbers and pointers, never attach or paste whole specs:

```text
Task: <one bounded outcome>
Owned files (exclusive): <exact paths; do not edit other files>
Shared API decisions (fixed): <types/signatures, state owner, side/provider behaviour, hook owner; or none>
Spec scope: <docs/features/FEATURE.md sections/ranges>; brief rules: <rule numbers>; brief checks: <check numbers>
Origin pointers: <relevant path:line, Class#member, or tools/lp command>
Acceptance: <observable required outcomes>
Constraints: <applicable technical constraints>
Verification: Do not run checks, builds, tests, linters, formatters or smoke; integrator owns verification.
Report (<=100 words): changed paths; API/contract decisions or none; unresolved gaps; origin pointers to the spec/rules/checks and code/API evidence.
```

Split substantial work only after shared signatures are fixed. Give each worker owned files, required outcomes, scoped rule/check numbers and evidence pointers. Main/integrator handles shared files and final verification. Update the owning spec for new behaviour decisions; report changed contracts and gaps, not logs.

## Sprint example and constraints

- `SprintRules` + `SprintRulesTest`: pure arithmetic, threshold cases and non-default settings. `SprintConfig`: GCAPI `gcapi3` root, boxed fields, clamp at use. Sync gameplay; keep input/render preferences local. Core already repairs GCAPI server sync.
- `SprintFeature` + `SprintC2SPacket`: public entrypoints, public static listeners, typed `PacketRegisterEvent` registration on both sides. Don't depend on `InitEvent` order or numeric packet IDs. Send intent, validate and apply on authority, reconcile prediction.
- A `PacketType` is built by dispatching `PacketRegisterEvent`, so a packet class may first load only inside its registration listener; never touch one from a static initializer.
- Split common/client/server mixin lists (`defaultRequire: 1`). Prefer `@Inject` or argument modification over replacing vanilla methods. Keep side-only references behind side-specific entrypoints.

## Milestones and verification

At each milestone, run `tools/lp checkpoint FEATURE --state ... --evidence ... --next ...`; each value is <=300 chars and the checkpoint is local/ignored. Resume with `tools/lp checkpoint FEATURE` or `tools/lp brief FEATURE`. Prefer a fresh session per work package/milestone over repeatedly rereading context or compacting.

The main/integrator uses `.agents/skills/larpcraft-verify/SKILL.md` for checks and boot debugging after workers finish. Update the owning feature spec for user-visible behaviour or new decisions.
