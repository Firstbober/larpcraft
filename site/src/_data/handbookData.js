const features = [
  {
    name: "Sprint",
    slug: "sprint",
    image: "/docs/images/sprint.png",
    alt: "Third-person player view on a forest slope",
    summary: "Hold Left Control, use the forward double-tap, or enable toggle mode. Sprint changes movement and FOV; hunger gates and costs apply when the hunger jar is present.",
    fact: "1.30× movement speed · 1.15× FOV · optional hunger costs"
  },
  {
    name: "Hunger",
    slug: "hunger",
    image: "/docs/images/hunger.png",
    alt: "Player holding bread with the hunger HUD visible",
    summary: "Adds food, saturation, exhaustion, timed eating, natural regeneration, starvation and a food HUD.",
    fact: "20 food · 5 starting saturation · 32-tick standard eating"
  },
  {
    name: "Creative",
    slug: "creative",
    image: "/docs/images/creative.png",
    alt: "Larpcraft's creative inventory with category tabs and item grid",
    summary: "Adds survival and creative modes, flight, a standalone creative inventory, server-resolved pick-block and game-mode commands.",
    fact: "Creative flight toggles on a double-jump within 7 ticks"
  },
  {
    name: "Blocks",
    slug: "blocks",
    image: "/docs/images/blocks.png",
    alt: "Stone-brick construction with iron bars and glass panes",
    summary: "Adds Beta 1.8 stone-brick variants, stairs and slabs, bars, panes, an oak fence gate, vines, melon and mushroom blocks.",
    fact: "New blocks and their items · no extra gameplay system"
  },
  {
    name: "Food",
    slug: "food",
    image: "/docs/images/food.png",
    alt: "Melon plants and fruit in a field",
    summary: "Adds chicken, beef, melon slices and seeds, rotten flesh, a melon stem, furnace recipes and the related drops.",
    fact: "Eating uses the hunger jar · world drops and recipes do not"
  },
  {
    name: "Biomes",
    slug: "biomes",
    image: "/docs/images/biomes-ocean.png",
    alt: "Ocean water beside a snowy coastline",
    summary: "Adds the Beta 1.8 biome set over Beta terrain, with carved rivers, mushroom domes, swamp puddles, mycelium and ravines.",
    fact: "New chunks only · existing chunk blocks stay in place"
  },
  {
    name: "Mobs",
    slug: "mobs",
    image: "/docs/images/mobs-enderman.png",
    alt: "Enderman standing on mycelium terrain",
    summary: "Adds endermen, cave spiders, silverfish, infested blocks and thrown ender pearls.",
    fact: "Cave-spider spawners are supplied by structures"
  },
  {
    name: "Structures",
    slug: "structures",
    image: "/docs/images/hero.png",
    alt: "Generated desert village built from Beta-era blocks",
    summary: "Generates abandoned mineshafts and villages without villagers. The blocks jar is required for this feature to generate.",
    fact: "Mineshafts · villages · no strongholds or villagers"
  }
];

const handbook = [
  {
    slug: "install",
    title: "Install",
    summary: "Import the assembled Beta 1.7.3 instance or install the jars manually.",
    body: String.raw`<p class="lead">A Prism Launcher instance zip is the preferred format when a matching build is published on GitHub Releases. This page does not announce a release artifact.</p>
<h2>Prism Launcher</h2>
<ol>
  <li>Check <a href="https://github.com/Firstbober/larpcraft/releases">GitHub Releases</a> for a matching instance zip.</li>
  <li>If a matching zip is available, import it in Prism Launcher. MultiMC can also import the same format.</li>
  <li>Launch Beta 1.7.3 and set the restart-only <strong>Feature → Enabled</strong> switches for the features you want.</li>
</ol>
<p>Prism is the intended import path. If no matching zip is listed, use the manual setup below.</p>
<h2>Manual setup</h2>
<p>Create a Babric instance for Minecraft Beta 1.7.3. Install the pinned Babric loader, StationAPI and Glass Config API dependencies. Add the core jar (mod id <code>larpcraft</code>) and the feature jars you want to <code>mods</code>; add ModMenu if you want its in-game configuration screen. Install the same Larpcraft feature jars on a dedicated server and its clients.</p>
<p>Use jars from one matching build and keep its dependency versions aligned. See <a href="../compatibility/">Compatibility</a> for the pinned versions and <a href="../config/">Configuration</a> for the feature switches. Structures requires <code>larpcraft-blocks</code>; food items need <code>larpcraft-hunger</code> to be eaten.</p>
<h2>Before changing a world</h2>
<p>Back up a world before disabling or removing any content jar. Larpcraft warns when a saved world used a feature that is now missing or off, then continues loading; it does not guarantee unknown content survives a save made without that feature.</p>`
  },
  {
    slug: "compatibility",
    title: "Compatibility",
    summary: "Target game, loader, API pins and Java toolchains.",
    body: String.raw`<p class="lead">Larpcraft targets one game version: Minecraft Beta 1.7.3 on Babric. Minecraft 26.4.1 is the behavioural reference, not the game version launched by the pack.</p>
<h2>Pinned versions</h2>
<table><thead><tr><th>Component</th><th>Repository pin</th></tr></thead><tbody>
<tr><td>Minecraft target</td><td><code>b1.7.3</code></td></tr>
<tr><td>Reference behaviour</td><td><code>26.4.1</code></td></tr>
<tr><td>Babric loader</td><td><code>0.19.5</code></td></tr>
<tr><td>StationAPI</td><td><code>2.0.0-alpha.6.5</code></td></tr>
<tr><td>Glass Config API</td><td><code>3.2.5</code></td></tr>
<tr><td>ModMenu</td><td><code>1.1.1</code></td></tr>
<tr><td>Gradle wrapper</td><td><code>9.7.1</code></td></tr>
</tbody></table>
<h2>Java</h2>
<p>The Gradle daemon needs Java 21 or newer. Mod code is compiled with the Java 17 toolchain. A Microsoft account that owns Java Edition is required to play; builds and headless smokes do not require one.</p>
<h2>Multiplayer</h2>
<p>Use matching Larpcraft versions and enabled feature sets on client and server. A mismatch is rejected during login. Supported gameplay settings follow the server's values in multiplayer.</p>
<h2>Limits</h2>
<p>Beta 1.7.3 is the only supported game version. StationAPI is pinned at an alpha release, so API upgrades are deliberate compatibility work. World-format and old-world limitations are described on <a href="../multiplayer/">Multiplayer and worlds</a>.</p>`
  },
  {
    slug: "config",
    title: "Configuration",
    summary: "Restart-only switches and the sprint and hunger settings.",
    body: String.raw`<p class="lead">Each feature jar has one on/off entry, <strong>Feature → Enabled</strong>. It is read at startup; restart after changing it. Off means the jar contributes no feature behavior or content.</p>
<h2>Where settings live</h2>
<p>Open a feature's config from ModMenu or edit its GCAPI YAML file under <code>config/</code>. Core has no configuration screen. There are no presets or per-world settings. On a dedicated server, file edits apply after restart. In singleplayer, feature settings can be changed through the config screen.</p>
<h2>Sprint</h2>
<p>Client-only entries are local and can change live. Gameplay entries use the server's value in multiplayer and local values in singleplayer. Gameplay entries only affect costs or gates when a food provider is present.</p>
<table><thead><tr><th>Entry</th><th>Default</th><th>Range</th><th>Effect</th></tr></thead><tbody>
<tr><td><code>toggleSprint</code></td><td><code>false</code></td><td>boolean</td><td>Hold sprint while pressed; when enabled, the key toggles sprinting.</td></tr>
<tr><td><code>doubleTapWindow</code></td><td><code>7</code></td><td>0–10 ticks</td><td>Forward double-tap window; 0 disables it.</td></tr>
<tr><td><code>fovEffectScale</code></td><td><code>1.0</code></td><td>0–1</td><td>Scales the sprint FOV effect down to 1.0× at zero.</td></tr>
<tr><td><code>minFoodToSprint</code></td><td><code>6</code></td><td>0–20</td><td>Food must be strictly above this value; 0 removes the gate.</td></tr>
<tr><td><code>sprintExhaustion</code></td><td><code>0.1</code></td><td>0–100</td><td>Exhaustion per metre of on-ground sprinting.</td></tr>
<tr><td><code>sprintJumpExhaustion</code></td><td><code>0.2</code></td><td>0–100</td><td>Exhaustion per sprint jump.</td></tr>
</tbody></table>
<p>Numeric inputs outside a documented range use the nearest bound. Hunger's <code>exhaustionMultiplier</code> scales all exhaustion sources once.</p>
<h2>Hunger</h2>
<p>Every entry below is server-synced in multiplayer. Defaults match 26.4.1. Config categories are drain, regeneration, starvation and eating.</p>
<table><thead><tr><th>Entry</th><th>Default</th><th>Range</th><th>Effect</th></tr></thead><tbody>
<tr><td><code>exhaustionMultiplier</code></td><td><code>1.0</code></td><td>0–100</td><td>Scales each exhaustion source once; 0 prevents drain from activity.</td></tr>
<tr><td><code>naturalRegeneration</code></td><td><code>true</code></td><td>boolean</td><td>Enables both healing branches; starvation is unaffected.</td></tr>
<tr><td><code>regenMinFood</code></td><td><code>18</code></td><td>0–20</td><td>Minimum food for ordinary regeneration.</td></tr>
<tr><td><code>regenTicks</code></td><td><code>80</code></td><td>1–72000</td><td>Ordinary regeneration interval.</td></tr>
<tr><td><code>fastRegeneration</code></td><td><code>true</code></td><td>boolean</td><td>Enables saturated regeneration.</td></tr>
<tr><td><code>fastRegenMinFood</code></td><td><code>20</code></td><td>0–20</td><td>Minimum food for saturated regeneration; saturation must also be positive.</td></tr>
<tr><td><code>fastRegenTicks</code></td><td><code>10</code></td><td>1–72000</td><td>Saturated regeneration interval.</td></tr>
<tr><td><code>starvation</code></td><td><code>true</code></td><td>boolean</td><td>Whether zero food can cause starvation damage.</td></tr>
<tr><td><code>starvationTicks</code></td><td><code>80</code></td><td>1–72000</td><td>Interval between starvation damage.</td></tr>
<tr><td><code>starvationMinHealth</code></td><td><code>-1</code></td><td>-1–20</td><td>-1 uses the 26.4.1 difficulty floors; another value sets the floor.</td></tr>
<tr><td><code>eatTicks</code></td><td><code>32</code></td><td>1–72000</td><td>Eating duration for each food.</td></tr>
</tbody></table>
<p>Other feature jars have no gameplay settings beyond <strong>Feature → Enabled</strong>. See each feature page for the configuration scope and deviations.</p>`
  },
  {
    slug: "multiplayer",
    title: "Multiplayer and worlds",
    summary: "Enabled-set checks, server authority and safe world changes.",
    body: String.raw`<p class="lead">Install the same Larpcraft version on client and server, then enable the same feature jars on both sides.</p>
<h2>Login checks</h2>
<p>During login, the server checks the enabled feature sets and rejects a mismatch, naming the differing features. A client with no enabled feature jars is treated as having an empty set.</p>
<h2>Server settings</h2>
<p>Hunger and sprint gameplay settings follow the server's values in multiplayer. Local values apply in singleplayer and again after leaving a server.</p>
<h2>Saved worlds</h2>
<p>Larpcraft records which features a world used. If a recorded feature is now missing or disabled, the warning does not block the load. It cannot guarantee that unknown blocks, items or entities survive saving without the jar.</p>
<aside class="callout"><strong>Before changing a feature set:</strong> back up the world. Do not rely on turning a jar back on to restore content that was lost while the feature was off.</aside>
<h2>Generation</h2>
<p>The biomes feature changes newly generated chunks; old chunks keep their existing blocks, with the documented mycelium-spread and flowing-water edge cases. Structures can generate in new chunks and require the blocks jar. See <a href="../biomes/">Biomes</a> and <a href="../structures/">Structures</a>.</p>`
  },
  {
    slug: "troubleshooting",
    title: "Troubleshooting",
    summary: "Check the release, feature set and world warning before filing an issue.",
    body: String.raw`<h2>The game refuses a multiplayer login</h2>
<p>Compare the client and server Larpcraft versions and the enabled feature jars. The login check intentionally rejects a mismatch before registry synchronization.</p>
<h2>A feature is missing</h2>
<p>Confirm its jar is installed, that <strong>Feature → Enabled</strong> is on, and restart after changing the switch. Structures also require <code>larpcraft-blocks</code>. A food item is not eaten without <code>larpcraft-hunger</code>; see the relevant feature page for other cross-jar behavior.</p>
<h2>A world reports a missing or disabled feature</h2>
<p>The world still loads after the warning. Back up the world and restore a matching feature set before saving if you need to preserve its content. Larpcraft cannot guarantee that unknown content survives a save without its jar.</p>
<h2>A config value seems unchanged</h2>
<p>The enabled switch only takes effect on restart. Dedicated-server config file edits also apply at server start. Multiplayer gameplay settings marked server-synced follow the server's values.</p>
<h2>Where to look next</h2>
<p>If the problem persists, report the Larpcraft version, game and loader versions, enabled feature set and relevant log excerpt.</p>`
  },
  {
    slug: "sprint",
    title: "Sprint",
    summary: "Modern sprint controls, movement, FOV and optional food costs.",
    body: String.raw`<p class="lead">Sprint is a separate jar and can run without hunger. It uses Left Control by default, supports hold or toggle mode, and accepts a forward double-tap within a 7-tick window.</p>
<h2>What it adds</h2>
<ul><li>A 1.30× movement-speed modifier and a 1.15× FOV modifier when sprint is the only effect.</li><li>A shared sprint state visible to nearby players.</li><li>Optional hunger gating and exhaustion when <code>larpcraft-hunger</code> is present: food must be above 6 by default, on-ground distance costs 0.1 exhaustion per metre, and a sprint jump costs 0.2.</li><li>Flying players with the creative ability bypass the food gate and do not pay sprint exhaustion.</li></ul>
<h2>Configuration</h2>
<p>All entries belong to the sprint jar. <code>toggleSprint</code> (false), <code>doubleTapWindow</code> (7, range 0–10 ticks) and <code>fovEffectScale</code> (1.0, range 0–1) are local client settings. Gameplay entries are <code>minFoodToSprint</code> (6, range 0–20), <code>sprintExhaustion</code> (0.1, range 0–100) and <code>sprintJumpExhaustion</code> (0.2, range 0–100); in multiplayer the server's values are used. <strong>Feature → Enabled</strong> is restart-only.</p>
<h2>Known deviations</h2>
<ul><li>Beta food and bows do not have a sustained use action, so this jar adds no timer or changes to those items.</li><li>A forward double-tap sprint ends when forward input or eligibility is lost. No general stop-on-damage rule is added; a successful attack that causes knockback stops the attacker.</li><li>If client and server have different eligibility because the enabled jars differ, the server refuses a start; supported multiplayer packs use the same feature set on both sides.</li></ul>
<p>Full details: <code>docs/features/sprint.md</code>.</p>`
  },
  {
    slug: "hunger",
    title: "Hunger",
    summary: "Food state, timed eating, exhaustion, regeneration and starvation.",
    body: String.raw`<p class="lead">Hunger adds a food and saturation system to Beta 1.7.3. New players start at 20 food and 5 saturation. Standard food takes 32 ticks to eat.</p>
<h2>What it adds</h2>
<ul><li>Food, saturation, exhaustion and a food HUD.</li><li>Modern food values for Beta's existing foods and the 26.4.1 exhaustion, healing and starvation rules.</li><li>Server-authoritative eating and food state in multiplayer; the client predicts the hand animation, not inventory or food changes.</li><li>Peaceful regeneration and the Easy, Normal and Hard starvation health floors.</li></ul>
<h2>Configuration</h2>
<p>The restart-only switch is <strong>Feature → Enabled</strong>. All other entries are server-synced in multiplayer, local in singleplayer: <code>exhaustionMultiplier</code> (1.0, 0–100), <code>naturalRegeneration</code> (true), <code>regenMinFood</code> (18, 0–20), <code>regenTicks</code> (80, 1–72000), <code>fastRegeneration</code> (true), <code>fastRegenMinFood</code> (20, 0–20), <code>fastRegenTicks</code> (10, 1–72000), <code>starvation</code> (true), <code>starvationTicks</code> (80, 1–72000), <code>starvationMinHealth</code> (-1, -1–20) and <code>eatTicks</code> (32, 1–72000).</p>
<h2>Known deviations</h2>
<ul><li>Golden apples use the modern food value but do not grant Regeneration or Absorption. Hunger-tinted food sprites are omitted.</li><li>Beta health is whole-numbered, so fractional fast-regeneration healing is held in a saved carry.</li><li>The food row is placed above the hearts, on the right half of the air row. Eating sounds and the first-person animation play for the eater; other players see the eating pose but do not hear those sounds.</li><li>Beta has no natural-regeneration gamerule; the jar setting is per install, not per world.</li></ul>
<p>Food from <code>larpcraft-food</code> is not consumed unless this jar is installed and enabled.</p>`
  },
  {
    slug: "creative",
    title: "Creative",
    summary: "Survival and creative modes, flight, inventory, pick-block and commands.",
    body: String.raw`<p class="lead">Creative adds the survival and creative game modes. It does not claim to implement adventure or spectator.</p>
<h2>What it adds</h2>
<ul><li>Creative flight toggled by a second jump press within 7 game ticks; jump ascends and sneak descends.</li><li>Creative invulnerability, instant block breaking without drops, item-use without consuming count or durability, and 5-block creative reach.</li><li>A standalone creative inventory with category tabs, name/tag search, a 5 × 9 catalog, the player's inventory and a destroy-item slot.</li><li>Pick-block and the <code>/gamemode</code> and <code>/defaultgamemode</code> commands.</li><li>Per-player mode persistence and a separately saved world default mode.</li></ul>
<h2>Configuration</h2>
<p>The feature has no gameplay tuning entries. Its restart-only switch is <strong>Feature → Enabled</strong>.</p>
<h2>Known deviations</h2>
<ul><li>Adventure and spectator are rejected because Beta 1.7.3 does not provide their block restrictions, noclip, visibility and HUD behaviour.</li><li>Creative death does not add keep-inventory; the target's existing world death-drop policy remains in effect.</li><li>The creative screen is included with this feature and does not depend on the separate Always More Items mod.</li></ul>`
  },
  {
    slug: "blocks",
    title: "Blocks",
    summary: "Beta 1.8 building blocks registered as a separate theme jar.",
    body: String.raw`<p class="lead">Blocks adds the Beta 1.8 building set and its items without changing game rules or adding extra feature settings.</p>
<h2>What it adds</h2>
<ul><li>Plain, mossy, cracked and chiseled stone bricks, plus stone-brick and brick stairs and slabs.</li><li>Iron bars, glass panes, an oak fence gate and vines.</li><li>Melon and red/brown mushroom blocks and stems.</li></ul>
<h2>Configuration</h2>
<p>Only the restart-only <strong>Feature → Enabled</strong> switch is available.</p>
<h2>Known deviations</h2>
<ul><li>Vines climb but do not spread. Beta has no shears, so they do not get a separate shears-collection behavior.</li><li>Iron bars and glass panes connect to matching neighbours only; 26.4.1 also connects them to solid blocks.</li><li>The melon block needs <code>larpcraft-food</code> to drop melon slices.</li><li>Glass panes and mushroom stems do not drop themselves in Beta survival, which has no Silk Touch.</li><li>Turning this jar off after using its blocks can leave unknown content in a save; back up worlds before changing the enabled set.</li></ul>`
  },
  {
    slug: "food",
    title: "Food",
    summary: "Beta 1.8 foods, melon stems, recipes and drops.",
    body: String.raw`<p class="lead">Food adds raw and cooked chicken and beef, melon slices, melon seeds, rotten flesh and a melon stem. The foods can be eaten when the hunger feature is installed.</p>
<h2>What it adds</h2>
<ul><li>Food values for six foods: raw chicken, cooked chicken, raw beef, steak, melon slice and rotten flesh.</li><li>Melon seeds plant a stem on farmland. Stems grow and can fruit when the melon block from <code>larpcraft-blocks</code> is available.</li><li>Furnace recipes for raw chicken to cooked chicken and raw beef to cooked beef.</li><li>Melon slice drops, melon recipes and the zombie's rotten-flesh drop.</li></ul>
<h2>Configuration</h2>
<p>Only the restart-only <strong>Feature → Enabled</strong> switch is available. The feature's other constants follow the 26.4.1 values in its spec.</p>
<h2>Known deviations</h2>
<ul><li>Raw chicken and rotten flesh do not apply Hunger effects because Beta has no status-effect system. The related poisoning effects are not added.</li><li>Beta furnaces have no experience output. Composting, bone meal and Fortune/Silk Touch melon behavior are absent.</li><li>Stems grow and fruit according to their age; a stem returns to its growing form when no melon remains beside it.</li><li>Food items are not consumed without <code>larpcraft-hunger</code>. Melon drops, stems, recipes and the zombie drop are not gated by hunger.</li></ul>`
  },
  {
    slug: "biomes",
    title: "Biomes",
    summary: "A Beta biome overlay and terrain edits for newly generated chunks.",
    body: String.raw`<p class="lead">Biomes adds the Beta 1.8 biome set and terrain features to newly generated Beta 1.7.3 chunks, without replacing Beta's full terrain generation.</p>
<h2>What it adds</h2>
<ul><li>Ocean, river, swamp, extreme hills and mushroom-island labels; frozen ocean and frozen river labels sit over Beta's existing ice sheets.</li><li>Carved rivers, mushroom domes, swamp puddles, ocean gravel floors, hill stone patches, mycelium and ravines.</li><li>Biome regions remain consistent for a given world seed.</li></ul>
<h2>Configuration</h2>
<p>Only the restart-only <strong>Feature → Enabled</strong> switch is available. There are no feature-specific gameplay settings.</p>
<h2>Known deviations</h2>
<ul><li>Rivers, domes, puddles and terrain changes are applied to Beta terrain, not a replacement terrain generator.</li><li>Frozen oceans and rivers use Beta's existing ice sheets; water colour and fog remain unchanged.</li><li>Swamp vegetation, huge mushrooms and biome-specific mob spawning are not added.</li><li>Existing chunks keep their blocks, except mycelium may spread into neighbouring dirt and updated river water may flow across a chunk boundary.</li></ul>`
  },
  {
    slug: "mobs",
    title: "Mobs",
    summary: "Endermen, cave spiders, silverfish, infested blocks and pearls.",
    body: String.raw`<p class="lead">The mobs jar adds three mobs, the ender pearl item and projectile, and infested blocks. It has no feature-specific tuning entries.</p>
<h2>What it adds</h2>
<ul><li>Endermen that react to a direct stare, teleport and can carry Beta blocks; they drop ender pearls.</li><li>Cave spiders with the spider's climbing and AI behaviour.</li><li>Silverfish, including wake-up behavior from nearby infested blocks and merging into compatible stone blocks.</li><li>Infested stone and cobblestone; with the blocks jar, infested stone-brick variants.</li><li>Thrown ender pearls that teleport their owner when they land.</li></ul>
<h2>Configuration</h2>
<p>Only the restart-only <strong>Feature → Enabled</strong> switch is available.</p>
<h2>Known deviations</h2>
<ul><li>Poison effects are omitted because Beta has no status-effect system. Mobs give no experience; cave spiders do not drop spider eyes.</li><li>The cave spider has no natural spawn biome in the included set; abandoned-mineshaft spawners from <code>larpcraft-structures</code> can name it.</li><li>Ender pearls do not spawn endermites. The pearl is drawn as a flat icon, and several modern sounds are not included.</li><li>Some Mojang-derived textures are tracked placeholders, not original final art.</li></ul>`
  },
  {
    slug: "structures",
    title: "Structures",
    summary: "Abandoned mineshafts and villages without villagers.",
    body: String.raw`<p class="lead">The structures jar generates abandoned mineshafts and villages from Beta-era blocks. It requires <code>larpcraft-blocks</code>; without that jar it leaves structure generation inactive.</p>
<h2>What it adds</h2>
<ul><li>Mineshafts with corridors, crossings, stairs, loot, and cave-spider spawners when the mobs jar is present.</li><li>Villages with a well, streets, houses, farms, a church, library, butcher's shop and blacksmith.</li><li>Mineshaft melon-seed loot when the food jar is present.</li></ul>
<h2>Configuration</h2>
<p>Only the restart-only <strong>Feature → Enabled</strong> switch is available.</p>
<h2>Known deviations</h2>
<ul><li>Villages have no villagers. Strongholds are out of scope, and snow/taiga village styles are not generated.</li><li>Village buildings use a Beta-era palette and are placed to fit the local ground.</li><li>Loot entries without a Beta 1.7.3 counterpart keep their weight and yield nothing.</li><li>Structures requires the blocks jar. Removing or disabling it after generating a world can leave unknown content.</li></ul>`
  },
  {
    slug: "roadmap",
    title: "Roadmap",
    summary: "The verified baseline and paused or parked work.",
    body: String.raw`<p class="lead">The current verified source baseline contains eight feature jars. Work outside this list is not part of the baseline.</p>
<table><thead><tr><th>State</th><th>Scope</th></tr></thead><tbody>
<tr><td>Verified baseline</td><td>Sprint, hunger, creative, blocks, food, biomes, mobs and structures.</td></tr>
<tr><td>Paused; no schedule</td><td>Wood types and horses. Neither is included in the baseline.</td></tr>
<tr><td>Parked</td><td>Redstone components.</td></tr>
</tbody></table>`
  },
  {
    slug: "development",
    title: "Development",
    summary: "Contributor setup and focused checks.",
    body: String.raw`<p class="lead">Read the current feature page and note its behavior, dependencies and limitations before changing it. Keep public documentation aligned with the verified behavior.</p>
<h2>Feature workflow</h2>
<ol><li>Review the relevant feature page and confirm the behavior, dependencies and known limitations.</li><li>Update README or handbook wording when a change affects controls, configuration, worlds or multiplayer.</li><li>Run the focused checks described in <a href="https://github.com/Firstbober/larpcraft/blob/main/CONTRIBUTING.md">CONTRIBUTING.md</a> and report the commands you ran.</li><li>Preserve asset provenance when changing binary files.</li></ol>
<h2>Build and tests</h2>
<p>Use Java 21 or newer for the Gradle daemon. The project compiles mod code with its Java 17 toolchain. Build and test commands are listed in <a href="https://github.com/Firstbober/larpcraft/blob/main/CONTRIBUTING.md">CONTRIBUTING.md</a>.</p>
`
  },
  {
    slug: "assets",
    title: "Assets and licensing",
    summary: "Which tracked assets are outside the code license.",
    body: String.raw`<p class="lead">Some tracked textures and sounds are Mojang-derived placeholders. They belong to Mojang/Microsoft and are not covered by Larpcraft's code license; original art is intended to replace them.</p>
<h2>Attribution and scope</h2>
<p>The GPL-3.0-only license applies to Larpcraft code, not Mojang-derived placeholder assets. Their source and status are recorded in the owning module's provenance file.</p>
<h2>Affiliation</h2>
<p>Larpcraft is an unofficial project and is not affiliated with, endorsed by, or associated with Mojang Studios or Microsoft.</p>`
  },
  {
    slug: "license",
    title: "License",
    summary: "Code is GPL-3.0-only; Mojang-derived placeholders are excluded.",
    body: String.raw`<p class="lead">Larpcraft code is licensed under the GNU General Public License version 3 only (<code>GPL-3.0-only</code>). Read the verbatim license text in the <a href="https://github.com/Firstbober/larpcraft/blob/main/LICENSE">repository LICENSE file</a>.</p>
<h2>Placeholder assets</h2>
<p>Tracked Mojang-derived textures and sounds belong to Mojang/Microsoft and are not covered by the code license. They are placeholders for testing and comparison while original art is prepared. Their provenance is recorded in each module's <code>assets.provenance.json</code>.</p>
<h2>Non-affiliation</h2>
<p>Larpcraft is an unofficial project and is not affiliated with, endorsed by, or associated with Mojang Studios or Microsoft. Minecraft and related names belong to their respective owners.</p>`
  }
];

module.exports = { features, handbook };
