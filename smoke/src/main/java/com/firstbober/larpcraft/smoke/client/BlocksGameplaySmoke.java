package com.firstbober.larpcraft.smoke.client;

import com.firstbober.larpcraft.blocks.BlocksFeature;
import com.firstbober.larpcraft.blocks.FenceGateBlock;
import com.firstbober.larpcraft.blocks.PaneBlock;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.core.block.BlockStates;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.api.client.StationRenderAPI;
import net.modificationstation.stationapi.api.client.render.model.BakedModel;
import net.modificationstation.stationapi.api.client.render.RendererAccess;
import net.modificationstation.stationapi.api.client.render.model.BakedModelManager;
import net.modificationstation.stationapi.api.client.render.model.BakedModelRenderer;
import net.modificationstation.stationapi.api.client.render.model.VanillaBakedModel;
import net.modificationstation.stationapi.api.client.render.block.BlockModels;
import net.modificationstation.stationapi.api.client.render.model.BakedQuad;
import net.modificationstation.stationapi.api.client.texture.MissingSprite;
import net.modificationstation.stationapi.api.client.texture.Sprite;
import net.modificationstation.stationapi.api.client.texture.SpriteAtlasTexture;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlas;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.item.BlockItemForm;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.util.math.Direction;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Singleplayer checks for the Beta 1.8 blocks: placement, core's metadata-to-state bridge, model and sprite
 * resolution, the fence gate, drops, and the creative catalog and pick block when that jar is present.
 */
@Environment(EnvType.CLIENT)
public final class BlocksGameplaySmoke {
    private static final String MOD_ID = "larpcraft-blocks";
    private static final String WORLD_DIR = "larpcraft-blocks-smoke";
    private static final long TIMEOUT_MS = 120_000L;
    private static final int RUNWAY_LENGTH = 16;
    private static final int HALF_WIDTH = 10;
    private static final long FRAME_SETTLE_MS = 1200L;
    private static final long CATALOG_SCREEN_SETTLE_MS = 600L;

    private static final List<String> FAILURES = new ArrayList<>();
    private static final Map<String, Object> METRICS = new LinkedHashMap<>();
    /** Where each block was first placed, in placement order. */
    private static final Map<Block, int[]> PLACED = new LinkedHashMap<>();
    private static boolean active;
    private static boolean finished;
    private static boolean prepared;
    private static boolean priorScenarioFailed;
    private static long deadline;
    private static long rowPlacedAt;
    private static long catalogScreenshotAt;
    private static int baseX;
    private static int baseZ;
    private static int floorY;
    /** The second glass pane, placed north of the row's pane to give both a real connection. */
    private static int[] joinedPane;

    private BlocksGameplaySmoke() {
    }

    public static boolean started() {
        return active && !finished;
    }

    public static void started(boolean value) {
        active = value;
    }

    /** Runs last in a gameplay run: {@code priorScenarioFailed} makes its exit status carry an earlier failure. */
    public static void start(Minecraft client, boolean precedingScenarioFailed) {
        FAILURES.clear();
        METRICS.clear();
        PLACED.clear();
        METRICS.put("priorScenarioFailed", precedingScenarioFailed);
        METRICS.put("platformAndTeleport", false);
        METRICS.put("rowPlaced", false);
        METRICS.put("stateBridge", false);
        METRICS.put("paneConnection", false);
        METRICS.put("gateToggleAndCollision", false);
        METRICS.put("modelsAndSprites", false);
        METRICS.put("drops", false);
        METRICS.put("translation", false);
        METRICS.put("creativeCatalogChecked", false);
        METRICS.put("creativeCatalog", false);
        METRICS.put("catalogIcons", false);
        METRICS.put("pickBlock", false);
        priorScenarioFailed = precedingScenarioFailed;
        finished = false;
        prepared = false;
        catalogScreenshotAt = 0L;
        deadline = System.currentTimeMillis() + TIMEOUT_MS;
        started(true);
        // Alone, this scenario opens its own world; after the creative scenario it reuses the open one.
        if (client.world == null) SmokeWorld.startSingleplayer(client, WORLD_DIR, "Larpcraft Blocks Smoke", 20261220L);
    }

    public static void tick(Minecraft client) {
        if (!started()) return;
        if (System.currentTimeMillis() > deadline) {
            fail("timed out while preparing or checking the block row");
            finish(client);
            return;
        }
        if (!Features.isInitialized(MOD_ID)) return;
        ClientPlayerEntity player = client.player;
        World world = client.world;
        if (player == null || world == null) return;
        if (catalogScreenshotAt != 0L) {
            if (System.currentTimeMillis() >= catalogScreenshotAt) {
                METRICS.put("catalogScreenshot", SmokeWorld.screenshot(client));
                client.setScreen(null);
                catalogScreenshotAt = 0L;
                finish(client);
            }
            return;
        }
        if (!prepared) {
            prepare(client, world, player);
            return;
        }
        if (System.currentTimeMillis() - rowPlacedAt < FRAME_SETTLE_MS) return;

        checkStateBridge(world);
        int[] gate = PLACED.get(BlocksFeature.fenceGate);
        boolean gatePassed = toggleGate(world, player, gate, true);
        // The screenshot shows the pane with two arms and the open gate.
        METRICS.put("blocksScreenshot", SmokeWorld.screenshot(client));
        gatePassed &= toggleGate(world, player, gate, false);
        METRICS.put("gateToggleAndCollision", gatePassed);
        if (!gatePassed) fail("the fence gate did not toggle its open bit, state, model and collision shape");
        checkRendering(world);
        checkDrops(world);
        checkCreative(client, player);
        if (catalogScreenshotAt == 0L) finish(client);
    }

    private static void prepare(Minecraft client, World world, ClientPlayerEntity player) {
        prepared = true;
        baseX = world.getSpawnPos().x;
        baseZ = world.getSpawnPos().z;
        floorY = Math.max(world.getTopY(baseX, baseZ) + 3, 100);
        if (floorY < 1 || floorY + 5 >= 128) {
            fail("platform height " + floorY + " is outside the world");
            finish(client);
            return;
        }

        SmokeWorld.buildRunway(world, baseX, baseZ, floorY, RUNWAY_LENGTH, HALF_WIDTH);
        SmokeWorld.placeAt(player, baseX + 0.5, floorY + 1 + player.standingEyeHeight + 0.1, baseZ + 0.5);
        player.setPositionAndAngles(player.x, player.y, player.z, 0.0F, 5.0F);
        boolean platform = SmokeWorld.runwayMatches(world, baseX, baseZ, floorY, RUNWAY_LENGTH, HALF_WIDTH);
        boolean teleported = Math.abs(player.x - (baseX + 0.5)) < 0.01
            && Math.abs(player.z - (baseZ + 0.5)) < 0.01
            && player.boundingBox.minY >= floorY + 1.0 && player.boundingBox.minY < floorY + 1.25;
        boolean platformAndTeleport = platform && teleported;
        METRICS.put("platformAndTeleport", platformAndTeleport);
        if (!platformAndTeleport) fail("the stone runway or player teleport did not match the requested position");

        Block[] blocks = {
            BlocksFeature.stoneBricks, BlocksFeature.mossyStoneBricks, BlocksFeature.crackedStoneBricks,
            BlocksFeature.chiseledStoneBricks, BlocksFeature.stoneBrickStairs, BlocksFeature.brickStairs,
            BlocksFeature.stoneBrickSlab, BlocksFeature.brickSlab, BlocksFeature.ironBars, BlocksFeature.glassPane,
            BlocksFeature.fenceGate, BlocksFeature.vine, BlocksFeature.melon, BlocksFeature.redMushroomBlock,
            BlocksFeature.brownMushroomBlock, BlocksFeature.mushroomStem
        };
        boolean rowPlaced = true;
        int offset = 0;
        int y = floorY + 1;
        int rowZ = baseZ + RUNWAY_LENGTH - 2;
        for (Block block : blocks) {
            if (block == null) {
                rowPlaced = false;
                offset++;
                continue;
            }
            int x = baseX - 8 + offset++;
            // A vine needs a wall: meta 2 hangs on the block at +z, and without one a neighbour change pops it off.
            int meta = block == BlocksFeature.vine ? 2 : 0;
            if (block == BlocksFeature.vine) world.setBlock(x, y, rowZ + 1, Block.STONE.id);
            world.setBlock(x, y, rowZ, block.id, meta);
            PLACED.putIfAbsent(block, new int[]{x, y, rowZ});
            rowPlaced &= isAt(world, x, y, rowZ, block, meta);
            if (block == BlocksFeature.stoneBrickSlab || block == BlocksFeature.brickSlab) {
                int topX = baseX - 8 + offset++;
                world.setBlock(topX, y, rowZ, block.id, 1);
                rowPlaced &= isAt(world, topX, y, rowZ, block, 1);
            }
        }
        METRICS.put("rowPlaced", rowPlaced);
        if (!rowPlaced) fail("the 16 blocks and both slab metadata variants were not all placed");
        rowPlacedAt = System.currentTimeMillis();
    }

    /**
     * Core's bridge: every lookup returns the state the metadata names. A second pane north of the row's pane
     * gives a real connection: placing it runs both panes' neighbour update, which records the connection bits.
     */
    private static void checkStateBridge(World world) {
        List<String> wrong = new ArrayList<>();
        PLACED.forEach((block, pos) -> {
            BlockState state = world.getBlockState(pos[0], pos[1], pos[2]);
            int meta = world.getBlockMeta(pos[0], pos[1], pos[2]);
            if (state.getBlock() != block || state != BlockStates.forMeta(block, meta)) {
                wrong.add(name(block) + " -> " + state + " id=" + world.getBlockId(pos[0], pos[1], pos[2]) + " meta=" + meta);
            }
        });
        int[] pane = PLACED.get(BlocksFeature.glassPane);
        joinedPane = new int[]{pane[0], pane[1], pane[2] - 1};
        world.setBlock(joinedPane[0], joinedPane[1], joinedPane[2], BlocksFeature.glassPane.id, 0);
        BlockState south = world.getBlockState(pane[0], pane[1], pane[2]);
        BlockState north = world.getBlockState(joinedPane[0], joinedPane[1], joinedPane[2]);
        boolean panePassed = south.get(PaneBlock.NORTH) && !south.get(PaneBlock.EAST) && !south.get(PaneBlock.SOUTH)
            && !south.get(PaneBlock.WEST) && north.get(PaneBlock.SOUTH) && BlockStates.metaFor(south) == 1
            && BlockStates.metaFor(north) == 4;
        boolean passed = wrong.isEmpty() && panePassed;
        METRICS.put("stateBridge", passed);
        METRICS.put("paneConnection", panePassed);
        if (!wrong.isEmpty()) fail("block states did not follow metadata: " + wrong);
        if (!panePassed) fail("two adjacent glass panes did not record each other's connection bit in their block states: "
            + south + " / " + north);
    }

    /** Toggles the gate onto the {@code open} side and checks metadata, state, model and collision shape. */
    private static boolean toggleGate(World world, ClientPlayerEntity player, int[] pos, boolean open) {
        if (!(BlocksFeature.fenceGate instanceof FenceGateBlock gate)) return false;
        int x = pos[0];
        int y = pos[1];
        int z = pos[2];
        int before = world.getBlockMeta(x, y, z);
        BlockState stateBefore = world.getBlockState(x, y, z);
        boolean used = gate.onUse(world, x, y, z, player);
        int after = world.getBlockMeta(x, y, z);
        BlockState stateAfter = world.getBlockState(x, y, z);
        BlockModels models = StationRenderAPI.getBakedModelManager().getBlockModels();
        boolean collision = gate.getCollisionShape(world, x, y, z) != null;
        return used && (after ^ before) == 4 && FenceGateBlock.isOpen(after) == open
            && stateBefore.get(FenceGateBlock.OPEN) == !open && stateAfter.get(FenceGateBlock.OPEN) == open
            && models.getModel(stateBefore) != models.getModel(stateAfter) && collision != open;
    }

    /** Modelled blocks bake real quads with stitched sprites; stairs, slabs and the vine resolve their atlas sprite. */
    private static void checkRendering(World world) {
        BakedModelManager manager = StationRenderAPI.getBakedModelManager();
        BlockModels models = manager.getBlockModels();
        BakedModel missing = manager.getMissingModel();
        Set<Block> legacy = Set.of(BlocksFeature.stoneBrickStairs, BlocksFeature.brickStairs,
            BlocksFeature.stoneBrickSlab, BlocksFeature.brickSlab, BlocksFeature.vine);
        List<String> wrong = new ArrayList<>();
        Map<String, String> report = new LinkedHashMap<>();
        PLACED.forEach((block, pos) -> {
            if (legacy.contains(block)) {
                int meta = world.getBlockMeta(pos[0], pos[1], pos[2]);
                for (int side = 0; side < 6; side++) {
                    if (!stitched(block.getAtlas().getTexture(block.getTexture(side, meta)).getSprite())) {
                        wrong.add(name(block) + " face " + side);
                    }
                }
            } else {
                BlockState state = world.getBlockState(pos[0], pos[1], pos[2]);
                BakedModel model = models.getModel(state);
                List<BakedQuad> quads = allQuads(model, state);
                String firstSprite = quads.isEmpty() || quads.get(0).getSprite() == null ? "-" : String.valueOf(quads.get(0).getSprite().getContents().getId());
                report.put(name(block), model.getClass().getSimpleName() + "(" + quads.size() + " quads, " + firstSprite + ", " + state + ")");
                if (model == missing || quads.isEmpty() || !quads.stream().allMatch(quad -> stitched(quad.getSprite()))) {
                    wrong.add(name(block));
                }
            }
        });
        SmokeChecks.LOGGER.info("LARPCRAFT-BLOCKS-MODELS: {}", report);
        int[] pane = PLACED.get(BlocksFeature.glassPane);
        BlockState connected = world.getBlockState(pane[0], pane[1], pane[2]);
        BakedModel paneModel = models.getModel(connected);
        BlockState alone = connected.with(PaneBlock.NORTH, false);
        boolean arms = allQuads(paneModel, connected).size() > allQuads(paneModel, alone).size();
        METRICS.put("modelsAndSprites", wrong.isEmpty());
        METRICS.put("paneArmsVaryByState", arms);
        if (!wrong.isEmpty()) fail("blocks without a baked model or with a missing sprite: " + wrong);
        if (!arms) fail("the glass pane's model did not gain quads for its connected north side");
    }

    /** Every quad a model draws for a state: the unculled ones plus those culled against each of the six faces. */
    private static List<BakedQuad> allQuads(BakedModel model, BlockState state) {
        Random random = new Random(1L);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, random));
        for (Direction face : Direction.values()) quads.addAll(model.getQuads(state, face, random));
        return quads;
    }

    private static boolean stitched(Sprite sprite) {
        return sprite != null && !MissingSprite.getMissingSpriteId().equals(sprite.getContents().getId());
    }

    private static void checkDrops(World world) {
        int capDrops = BlocksFeature.redMushroomBlock.getDroppedItemCount(new Random(81L));
        int paneDrops = BlocksFeature.glassPane.getDroppedItemCount(new Random(82L));
        int melonDrops = BlocksFeature.melon.getDroppedItemCount(new Random(83L));
        int stemDrops = BlocksFeature.mushroomStem.getDroppedItemCount(new Random(84L));
        int y = floorY + 1;
        int z = baseZ + 2;
        boolean capBroken = breakAt(world, baseX - 1, y, z, BlocksFeature.redMushroomBlock);
        boolean paneBroken = breakAt(world, baseX, y, z, BlocksFeature.glassPane);
        boolean melonBroken = breakAt(world, baseX + 1, y, z, BlocksFeature.melon);
        boolean passed = capDrops >= 0 && capDrops <= 2 && paneDrops == 0 && melonDrops == 0
            && stemDrops == 0 && capBroken && paneBroken && melonBroken;
        METRICS.put("redCapDropCount", capDrops);
        METRICS.put("glassPaneDropCount", paneDrops);
        METRICS.put("melonDropCount", melonDrops);
        METRICS.put("mushroomStemDropCount", stemDrops);
        METRICS.put("drops", passed);
        if (!passed) fail("mushroom-cap, glass-pane, melon or stem drop behavior was incorrect");
    }

    private static boolean breakAt(World world, int x, int y, int z, Block block) {
        world.setBlock(x, y, z, block.id, 0);
        boolean placed = world.getBlockId(x, y, z) == block.id;
        world.setBlock(x, y, z, 0);
        return placed && world.getBlockId(x, y, z) == 0;
    }

    /** The translated name always applies; the catalog and pick block need {@code larpcraft-creative}. */
    private static void checkCreative(Minecraft client, ClientPlayerEntity player) {
        String translated = I18n.getTranslation("tile." + MOD_ID + ".stone_bricks");
        boolean translation = "Stone Bricks".equals(translated);
        METRICS.put("translation", translation);
        if (!translation) fail("the stone bricks name did not translate from this jar's language file: " + translated);

        boolean loaded = Features.isEnabled("larpcraft-creative");
        boolean catalog = true;
        boolean catalogIcons = false;
        boolean picked = false;
        if (loaded) {
            for (Block block : BlocksFeature.BLOCKS) catalog &= creativeCatalogContains(block.asItem().id);
            List<String> missingIcons = missingCreativeCatalogIcons();
            catalogIcons = missingIcons.isEmpty();
            if (!catalogIcons) fail("creative catalog item icons used missing sprites: " + missingIcons);
            // Survival pick selects a stack already in the hotbar, so the item must resolve to that stack.
            int stoneBricks = BlocksFeature.stoneBricks.asItem().id;
            player.inventory.main[0] = new ItemStack(stoneBricks, 1, 0);
            picked = pickBlock(player, PLACED.get(BlocksFeature.stoneBricks))
                && player.inventory.selectedSlot == 0 && player.inventory.main[0].itemId == stoneBricks;
            showCatalogAtEnd(client, player);
        }
        METRICS.put("creativeCatalogChecked", loaded);
        METRICS.put("creativeCatalog", catalog);
        METRICS.put("catalogIcons", catalogIcons);
        METRICS.put("pickBlock", picked);
        if (!catalog) fail("the creative block catalog did not contain every registered block item");
        if (loaded && !picked) fail("creative pick block did not select the stone bricks stack for placed stone bricks");
    }

    /** Checks the exact GUI sprite sources: item-model sprites or the vanilla item's atlas texture. */
    private static List<String> missingCreativeCatalogIcons() {
        BakedModelRenderer renderer = RendererAccess.INSTANCE.getRenderer().bakedModelRenderer();
        SpriteAtlasTexture atlas = StationRenderAPI.getBakedModelManager().getAtlas(Atlases.GAME_ATLAS_TEXTURE);
        List<String> missing = new ArrayList<>();
        for (Block block : BlocksFeature.BLOCKS) {
            ItemStack stack = new ItemStack(block.asItem().id, 1, 0);
            BakedModel itemModel = renderer.getItemModels().getModel(stack);
            if (!(itemModel instanceof VanillaBakedModel)) {
                if (!stitched(itemModel.getSprite())) missing.add(name(block));
                continue;
            }

            Item item = stack.getItem();
            if (item instanceof BlockItemForm blockItem
                && BlockRenderManager.isSideLit(blockItem.getBlock().getRenderType())) {
                Block iconBlock = blockItem.getBlock();
                List<Integer> missingFaces = new ArrayList<>();
                for (int side = 0; side < 6; side++) {
                    int texture = iconBlock.getTexture(side, stack.getDamage());
                    if (!stitchedTexture(atlas, iconBlock.getAtlas(), texture)) missingFaces.add(side);
                }
                if (!missingFaces.isEmpty()) missing.add(name(block) + " faces " + missingFaces);
            } else if (!stitchedTexture(atlas, item.getAtlas(), stack.getTextureId())) {
                missing.add(name(block));
            }
        }
        return missing;
    }

    private static boolean stitchedTexture(SpriteAtlasTexture atlas, Atlas source, int textureIndex) {
        if (textureIndex < 0) return false;
        try {
            return stitched(atlas.getSprite(source.getTexture(textureIndex).getId()));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    /** Opens the optional catalog at its final rows; init() resets scrollRows, so assign it after setScreen. */
    private static void showCatalogAtEnd(Minecraft client, PlayerEntity player) {
        try {
            Class<? extends Screen> screenClass = Class.forName("com.firstbober.larpcraft.creative.client.CreativeInventoryScreen")
                .asSubclass(Screen.class);
            Screen screen = screenClass.getConstructor(PlayerEntity.class).newInstance(player);
            client.setScreen(screen);

            Field entriesField = screenClass.getDeclaredField("entries");
            Field rowsField = screenClass.getDeclaredField("ROWS");
            Field columnsField = screenClass.getDeclaredField("COLUMNS");
            Field scrollRowsField = screenClass.getDeclaredField("scrollRows");
            entriesField.setAccessible(true);
            rowsField.setAccessible(true);
            columnsField.setAccessible(true);
            scrollRowsField.setAccessible(true);
            List<?> entries = (List<?>) entriesField.get(screen);
            int rows = rowsField.getInt(null);
            int columns = columnsField.getInt(null);
            int totalRows = (entries.size() + columns - 1) / columns;
            scrollRowsField.setInt(screen, Math.max(0, totalRows - rows));
            catalogScreenshotAt = System.currentTimeMillis() + CATALOG_SCREEN_SETTLE_MS;
        } catch (ReflectiveOperationException exception) {
            fail("could not open the optional creative catalog at its final rows: " + exception);
        }
    }

    private static boolean creativeCatalogContains(int itemId) {
        try {
            Class<?> catalog = Class.forName("com.firstbober.larpcraft.creative.client.CreativeCatalog");
            Method blocks = catalog.getMethod("blocks");
            Object result = blocks.invoke(null);
            if (result instanceof Iterable<?> entries) {
                for (Object entry : entries) {
                    if (entry instanceof ItemStack stack && stack.itemId == itemId) return true;
                }
            }
        } catch (ReflectiveOperationException exception) {
            fail("could not read the optional creative block catalog: " + exception);
        }
        return false;
    }

    private static boolean pickBlock(PlayerEntity player, int[] pos) {
        try {
            Class<?> pickBlock = Class.forName("com.firstbober.larpcraft.creative.PickBlock");
            Method target = pickBlock.getMethod("targetItem", PlayerEntity.class, World.class, int.class, int.class, int.class);
            Method pick = pickBlock.getMethod("pick", PlayerEntity.class, int.class, int.class);
            int itemId = (Integer) target.invoke(null, player, player.world, pos[0], pos[1], pos[2]);
            return (Boolean) pick.invoke(null, player, itemId, 0);
        } catch (ReflectiveOperationException exception) {
            fail("could not drive the optional creative pick block: " + exception);
            return false;
        }
    }

    private static String name(Block block) {
        return String.valueOf(BlockRegistry.INSTANCE.getId(block));
    }

    private static boolean isAt(World world, int x, int y, int z, Block block, int meta) {
        return world.getBlockId(x, y, z) == block.id && world.getBlockMeta(x, y, z) == meta;
    }

    private static void fail(String reason) {
        FAILURES.add(reason);
    }

    private static void finish(Minecraft client) {
        if (finished) return;
        finished = true;
        started(false);
        boolean passed = FAILURES.isEmpty() && !priorScenarioFailed;
        if (passed) {
            SmokeChecks.LOGGER.info("LARPCRAFT-BLOCKS-SMOKE: PASS {}", METRICS);
        } else {
            SmokeChecks.LOGGER.error("LARPCRAFT-BLOCKS-SMOKE: FAIL {} metrics={}", FAILURES, METRICS);
        }
        // The next loaded content scenario runs on the open world; the last verdict carries this run's exit status.
        ScenarioChain.next(client, "larpcraft-blocks", !passed);
    }
}
