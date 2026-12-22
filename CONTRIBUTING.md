# Contributing to Larpcraft

Larpcraft targets Minecraft Beta 1.7.3 on Babric. Its behavioural reference is Minecraft 26.4.1. The source has a shared core and separate feature jars; the verified baseline contains sprint, hunger, creative, blocks, food, biomes, mobs and structures.

## Before changing a feature

Read `docs/features/<name>.md` and check the existing behavior, dependencies and known limitations. Keep user-visible documentation accurate when a change affects controls, configuration, world generation, multiplayer or compatibility. Add a new feature to the roadmap only when its scope and status are supported by the source.

## Build and focused checks

Use Java 21 or newer for the Gradle daemon; the project toolchain compiles mod code with Java 17. `tools/lp` requires Python 3.11 or newer. From the repository root:

```sh
./gradlew --console=plain build
./gradlew test
./gradlew :features:sprint:test
./gradlew assembleInstance
```

For focused checks, use the repository's `tools/lp` commands:

```sh
tools/lp check
tools/lp smoke server sprint
tools/lp smoke client sprint
tools/lp smoke multiplayer
tools/lp smoke toggles
```

Client smokes need `xvfb-run`. Choose checks that cover the changed feature and its directly affected callers. In pull requests, list the exact commands run and their outcomes; do not report checks that were not run.

## Assets and licensing

Declare binary resources in the owning module's `assets.provenance.json`. Mojang-derived textures and sounds are tracked placeholders, belong to Mojang/Microsoft and are not covered by the code license. Preserve their provenance, and do not describe them as original art. New original assets should be identified as such.

## Commits

Use the repository's `type(scope): subject` convention, for example `feat(structures): add village generation`, `fix(mobs): preserve pearl ownership`, or `docs: clarify feature switches`. Keep commits focused and summarize user-visible behavior and the checks actually run.
