# Names — Mojang 26.4.1 ↔ BIN b1.7.3

Left: what you read in `tools/reference/26.4.1/` (Mojang names, un-obfuscated).
Right: what you write against in dev (Babric `biny` mappings, Yarn style). Remapped jars use intermediary names.

Every b1.7.3 cell below was checked with `javap -p` on the dev jar unless marked `[UNVERIFIED]`.
Add rows as features touch new classes; verify before adding.

## Client and engine

| Area | 26.4.1 (Mojang) | b1.7.3 (BIN) | Notes |
|---|---|---|---|
| Client instance | `net.minecraft.client.Minecraft`, `Minecraft.getInstance()` | `net.minecraft.client.Minecraft`, `Minecraft.INSTANCE` (private static) | From a mixin use `(Minecraft) (Object) this` |
| Client tick | `Minecraft#tick` | `Minecraft#tick` (intermediary `method_2137`) | Smoke injects at RETURN |
| Current screen | `Minecraft#screen`, `setScreen` | `Minecraft#currentScreen` (public field), `setScreen(Screen)` | |
| Title screen | `client.gui.screens.TitleScreen` | `net.minecraft.client.gui.screen.TitleScreen` (intermediary `class_197`) | b1.7.3 package is `gui.screen` (singular) |
| Screen base | `client.gui.screens.Screen` | `net.minecraft.client.gui.screen.Screen`: `init()`, `render(int,int,float)`, `tick()`, `removed()` | |
| HUD | `client.gui.Gui`, `Hud#extractFood`, `#extractPlayerHealth` | `net.minecraft.client.gui.hud.InGameHud`: `render(float,boolean,int,int)`, `renderHotbarItem`, `renderPumpkinOverlay`, `renderPortalOverlay`, `renderVignette` | No food bar, no HUD-layer event in StationAPI → core HUD events |
| Camera / FOV | `client.renderer.GameRenderer`, `AbstractClientPlayer#getFieldOfViewModifier` | `net.minecraft.client.render.GameRenderer#getFov(float)` (intermediary `method_1848`) | |
| Screenshot | — | `net.minecraft.client.Screenshot.take(File, int, int)` | Used by the client smoke |
| Server | `net.minecraft.server.MinecraftServer`: `halt(boolean)`, `isRunning()` | `net.minecraft.server.MinecraftServer`: `stop()` (`method_2156`) = request shutdown, `tick()` private (`method_2171`), `running` private; fields `playerManager`, `worlds`, `commandHandler`, `properties` | No static accessor in b1.7.3 |
| Player manager | `PlayerList` | `net.minecraft.server.PlayerManager` | `[UNVERIFIED]` members |
| Dedicated-server properties | `DedicatedServerProperties` | `net.minecraft.server.ServerProperties` | |

## Entities and players

| Area | 26.4.1 (Mojang) | b1.7.3 (BIN) | Notes |
|---|---|---|---|
| Entity / living | `net.minecraft.world.entity.Entity`, `LivingEntity` | `net.minecraft.entity.Entity`, `net.minecraft.entity.LivingEntity` | |
| Entity flags | `Entity#FLAG_SPRINTING`, `setSprinting`, `SynchedEntityData`, `LivingEntity#DATA_LIVING_ENTITY_FLAGS` | `Entity#setFlag(int, boolean)`, `#getFlag(int)` (bits 0–2 = fire, sneaking, vehicle); `net.minecraft.entity.data.DataTracker#getByte(int)`, `#set(int, Object)` | Sprint flag goes in bit 3 |
| Movement | `LivingEntity#travel`, `jumpFromGround`, `move` | `LivingEntity#travel(float,float)`, `PlayerEntity#travel(float,float)`, `PlayerEntity#jump()`, `Entity#move(double,double,double)`, `Entity#horizontalCollision` | No attributes: apply a 1.30× input multiplier here |
| Player | `net.minecraft.world.entity.player.Player` | `net.minecraft.entity.player.PlayerEntity`: `tick`, `inventory`, `currentScreenHandler`, `playerScreenHandler`, `swingHand`, `attack(Entity)`, `damage(Entity,int)`, `canHarvest`, `getBlockBreakingSpeed`, `updateMovementStats(double,double,double)`, `readNbt(NbtCompound)`, `writeNbt(NbtCompound)`, `openFurnaceScreen`, `openChestScreen`, `openCraftingScreen`, `dropItem`, `respawn`, `setSpawnPos`, `score` | |
| Client / server player | `client.player.LocalPlayer` (`canStartSprinting`, `shouldStopRunSprinting`, `isSlowDueToUsingItem`), `server.level.ServerPlayer` (`tickRegeneration`, `causeFoodExhaustion`, `checkMovementStatistics`) | `net.minecraft.entity.player.ClientPlayerEntity`: `tickMovement`, `updateKey(int,boolean)`; `net.minecraft.entity.player.ServerPlayerEntity`: `playerTick(boolean)`, `heal(int)`, `onKilledBy(Entity)` | |
| Inventory | `net.minecraft.world.entity.player.Inventory` | `net.minecraft.entity.player.PlayerInventory`: `writeNbt`, `setHeldItem` | |
| Abilities | `net.minecraft.world.entity.player.Abilities` (`invulnerable`, `flying`, `mayfly`, `instabuild`, `mayBuild`) | none | Larpcraft core contract `Abilities` |
| Game mode | `net.minecraft.world.level.GameType` (SURVIVAL, CREATIVE, ADVENTURE, SPECTATOR) | none | Larpcraft core contract `GameMode` |
| Attributes | `net.minecraft.world.entity.ai.attributes.Attributes`, `AttributeInstance` | none | Port numbers, not the subsystem (plan §5.7) |
| Input | `client.player.KeyboardInput`, `world.entity.player.Input` | `net.minecraft.client.input.Input`: `reset()`, `update(class_54)`, `updateKey(int, boolean)` | |
| Key mappings | `net.minecraft.client.KeyMapping` (`keySprint`, `toggleSprint`, `sprintWindow`), `client.Options` | `net.minecraft.client.option.KeyBinding` (`translationKey`, `code`), `net.minecraft.client.option.GameOptions` (`forwardKey`, `backKey`, `leftKey`, `rightKey`, `jumpKey`, `dropKey`, `chatKey`, `fogKey`, `allKeys`, `difficulty`, `DIFFICULTY_KEYS`, `fancyGraphics`, `ao`, …) | New keys through StationAPI `KeyBindingRegisterEvent` |
| Player rendering | `player.renderer.PlayerRenderer`, `AvatarRenderer` | `net.minecraft.client.render.entity.PlayerEntityRenderer`: `renderHand()`, `renderMore(PlayerEntity,double,double,double,float,float)` | Eating pose hook |
| Server movement / fall | `ServerPlayer#tick`, `Player#causeFallDamage` | `ServerPlayerEntity#updateInput(float,float,boolean,boolean,float,float)`, `#handleFall(double,boolean)`; `PlayerEntity#onLanding(float)`; `net.minecraft.server.network.ServerPlayNetworkHandler#onPlayerMove(PlayerMovePacket)` | Creative flight and fall-damage suppression |
| Inventory screen handler | `InventoryMenu` | `PlayerEntity#playerScreenHandler`; `net.minecraft.screen.ScreenHandler#onSlotClick(int,int,boolean,PlayerEntity)` | Creative screen reuses the real player slots |

## Items, food, damage

| Area | 26.4.1 (Mojang) | b1.7.3 (BIN) | Notes |
|---|---|---|---|
| Hunger state | `net.minecraft.world.food.FoodData` (`foodLevel`, `saturationLevel`, `exhaustionLevel`, `tickTimer`) | none | `larpcraft-hunger` + core `PlayerData` |
| Food definition | `world.food.FoodProperties`, `FoodConstants`, `Foods`; `world.item.component.Consumable`, `Consumables#DEFAULT_FOOD` (32 ticks) | `net.minecraft.item.FoodItem` (`healthRestored`, `meat`, `use(ItemStack,World,PlayerEntity)`), `MushroomStewItem#use`, `StackableFoodItem(int,int,boolean,int)`: instant heal, no duration | Larpcraft core `FoodProperties` registry |
| Food items | `Foods#APPLE`, `GOLDEN_APPLE`, `BREAD`, `PORKCHOP`, `COOKED_PORKCHOP`, `COD`, `COOKED_COD`, `MUSHROOM_STEW`, `COOKIE` | `net.minecraft.item.Item#APPLE`, `GOLDEN_APPLE`, `BREAD`, `RAW_PORKCHOP`, `COOKED_PORKCHOP`, `RAW_FISH`, `COOKED_FISH`, `MUSHROOM_STEW`, `COOKIE`, `CAKE` | |
| Item use | `ItemStack#use`, `LivingEntity#startUsingItem` / `updateUsingItem` / `releaseUsingItem` | `net.minecraft.item.ItemStack#use(World,PlayerEntity)`; no use timer on players | Core `PlayerDataTracker` carries using-item flag + ticks |
| Cake | `world.level.block.CakeBlock#eat` | `net.minecraft.block.CakeBlock#onUse(World,int,int,int,PlayerEntity)`, `#tryEat(...)` | Immediate slice |
| Block breaking | `Block#playerDestroy`, `ServerPlayerGameMode` | `net.minecraft.server.network.ServerPlayerInteractionManager#finishMining(int,int,int)`; `ServerPlayNetworkHandler#handlePlayerAction(PlayerActionC2SPacket)` | Exhaustion on mined block |
| Health | `LivingEntity#heal`, `Player#actuallyHurt` | `LivingEntity#heal(int)`, `#damage(Entity,int)`, `PlayerEntity#damage(Entity,int)` | No typed damage source |
| Starvation | `DamageTypes#STARVE`, `DamageSource#getLocalizedDeathMessage` | none | Feature-local death message |
| Difficulty | `net.minecraft.world.Difficulty` | `World#difficulty` (int: 0 peaceful … 3 hard), `GameOptions#DIFFICULTY_KEYS` | No enum |
| Health sync | `network.protocol.game.ClientboundSetHealthPacket` (health, food, saturation) | `net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket`: `health` only; `read(DataInputStream)`, `write(DataOutputStream)` | Never change the wire format; hunger syncs in a custom packet |
| Sprint input | `ServerboundPlayerCommandPacket` (START/STOP_SPRINTING), `ServerGamePacketListenerImpl#handlePlayerCommand` | no equivalent. `net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket` (`isJumping()`, `isSneaking()`, sideways/forward, rotation) has no sprint bit; `net.minecraft.server.network.ServerPlayNetworkHandler#onPlayerInput` | Custom typed packet via StationAPI `PacketRegisterEvent` |

## World, commands, networking

| Area | 26.4.1 (Mojang) | b1.7.3 (BIN) | Notes |
|---|---|---|---|
| Level data | `PrimaryLevelData` (`getGameType`, `setGameType`), `WorldOptions`, `LevelSettings` | `net.minecraft.world.WorldProperties`: `asNbt()`; `World#saveWorldData()`; `net.minecraft.world.storage.WorldSaveInfo`, `WorldStorage`, `WorldStorageSource` | World default game mode rides on StationAPI `WorldPropertiesEvent.Load` / `Save` |
| Commands | `net.minecraft.commands.Commands`, `CommandSourceStack`, `GameModeCommand`, `DefaultGameModeCommands` | `net.minecraft.server.command.ServerCommandHandler#executeCommand(Command)` | Larpcraft core command API |
| Packet base | `net.minecraft.network.protocol.Packet` | `net.minecraft.network.packet.Packet`; registrations through StationAPI `PacketRegisterEvent`, `PacketType`, `ManagedPacket` | |
| Container packets | `ServerboundContainerClickPacket`, `ClientboundContainerSetSlotPacket`, `ClientboundSetHeldSlotPacket` | `ClickSlotC2SPacket`, `ScreenHandlerSlotUpdateS2CPacket`, `OpenScreenS2CPacket`, `CloseScreenS2CPacket` (`net.minecraft.network.packet.*.play`) | |
| Entity tracking | `ClientboundSetEntityDataPacket` | `net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket#trackedValues` | Carries `DataTracker` entries |
| Slots | `world.inventory.Slot`, `AbstractContainerMenu` | `net.minecraft.screen.slot.Slot`, `net.minecraft.screen.ScreenHandler` | |
| Block interaction | `ServerPlayerGameMode#handleBlockBreakAction`, `#destroyBlock`; `MultiPlayerGameMode` | client: `net.minecraft.client.MultiplayerInteractionManager#getReachDistance()`, `#attackBlock(int,int,int,int)`, `#breakBlock(int,int,int,int)`; server: `net.minecraft.server.network.ServerPlayerInteractionManager#onBlockBreakingAction(int,int,int,int)`, `#tryBreakBlock(int,int,int)`, `#interactBlock(PlayerEntity,World,ItemStack,int,int,int,int)`, `#interactItem(PlayerEntity,World,ItemStack)` | Creative instant break and instabuild |
| Reach | `Player#DEFAULT_BLOCK_INTERACTION_RANGE`, `#DEFAULT_ENTITY_INTERACTION_RANGE`, `ServerPlayer#CREATIVE_*_INTERACTION_RANGE_MODIFIER` | StationAPI `PlayerEvent.Reach` posts at `MultiplayerInteractionManager#getReachDistance` and `ServerPlayNetworkHandler#handlePlayerAction`, `#handleInteractEntity(PlayerInteractEntityC2SPacket)` | Use the event, not a second implementation |
| Pick block | `client.Minecraft#pickBlock`, `ServerGamePacketListenerImpl#handlePickItemFromBlock`, `#tryPickItem` | `net.minecraft.client.Minecraft#handlePickBlock()`, `PlayerInventory#setStack(int,ItemStack)`; request goes through a custom packet into `ServerPlayNetworkHandler#handle(Packet)` | Server resolves the item; client never sends a stack |
| Creative screen | `CreativeModeInventoryScreen`, `CreativeModeTabs` | `Screen#init(Minecraft,int,int)`, `#render`, `#mouseClicked(int,int,int)`, `#keyPressed(char,int)`, `Minecraft#setScreen(Screen)` | Own screen, no Always More Items dependency |
