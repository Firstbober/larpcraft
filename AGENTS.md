# Larpcraft

Java 17 Babric mods for Beta 1.7.3; Gradle wrapper runs on 21. `gradle/libs.versions.toml` pins dependencies and the modern behaviour reference. Reimplement behaviour; never paste or ship reference sources. Record binary assets in the owning module's `assets.provenance.json`.

## Start small

- Route by cost: main owns orchestration, shared API decisions and integration; `sonic` handles bounded mechanical work; `task` handles substantial implementation. Skip standalone recon when the implementation owner can map code while working. Do not force model settings.
- For porting, hooks, configs or packets, read `.agents/skills/larpcraft-port/SKILL.md`. Start with scoped `tools/lp brief FEATURE`; use `--rules`/`--checks` and read only cited spec ranges. Use `tools/lp api` for exact declarations before source browsing.
- For checks or boot debugging, read `.agents/skills/larpcraft-verify/SKILL.md`. Workers do not verify; main/integrator owns checks. `tools/lp --help` needs Python 3.11+. Gradle remains usable independently.
- At each milestone, save `tools/lp checkpoint FEATURE --state ... --evidence ... --next ...` (each value <=300 chars). Resume with `tools/lp checkpoint FEATURE` or `tools/lp brief FEATURE`; prefer a fresh session per work package.
- For milestone handoff, use `docs/plan.md` Status and §10. Use §5 for architecture disputes, §11 for known risks. Don't preload the whole plan, name table, generated sources or old transcripts.

## Commits

- Commit at every verified milestone and after every verified fix: once the integrator's checks pass, save the checkpoint, update `docs/plan.md`, then commit. Never leave verified work uncommitted; never commit unverified work.
- Start of a session: run `git status`. Verified work an earlier session left uncommitted is committed first, under its own message, before new work begins.
- One commit per outcome, `type(scope): subject` (`feat(structures): …`, `fix(mobs): …`, `docs: …`, `build: …`). The body names behaviour decisions and the checks that passed, never logs or session narrative.
- Specs, skills and the plan change in the same commit as the code that makes them true.
- Commit through the session's commit tool with the worktree as it stands; never stage by hand in a shared worktree. Mojang code, downloaded jars, dev runs and `__pycache__` stay ignored.

## Boundaries

- Every feature jar has one restart-only switch, `Feature → Enabled` in its GCAPI config. Off must equal absent: no gameplay registrations, inert listeners and mixins, not counted as initialized. Gate other jars with `Features.isEnabled` during registration and `isInitialized` after. Features depend on `:core` via `namedElements`, never on siblings. Support standalone and combined installs; login requires matching enabled sets before registry sync. Previously used worlds warn and load; don't promise unknown content survives saving.
- Mod ids are `larpcraft-<theme>` (`larpcraft-mobs`, `larpcraft-structures`), never version-prefixed. A new feature joins the theme jar it belongs to; a large feature gets its own theme jar, and jars may merge later.
- Prefer StationAPI. One owner per injection point; a second consumer moves the hook/contract to core, not gameplay. `smoke/` is dev-only.
- Beta has no integrated server. `!world.isRemote` includes local singleplayer and the dedicated server. Keep client/server classes out of opposite-side loading paths. Code naming `ServerPlayerEntity`, `ServerPlayNetworkHandler` or `MinecraftServer` belongs in a `…Dedicated` class behind `stationapi:event_bus_server`: the loader refuses those classes on a client, and a cast or `instanceof` triggers loading.
