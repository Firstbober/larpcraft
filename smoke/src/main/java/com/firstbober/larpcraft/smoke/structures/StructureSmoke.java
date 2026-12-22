package com.firstbober.larpcraft.smoke.structures;

import com.firstbober.larpcraft.structures.StructureFixture;
import com.firstbober.larpcraft.structures.Structures;
import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Placement;
import com.firstbober.larpcraft.structures.gen.mineshaft.MineshaftCorridor;
import com.firstbober.larpcraft.structures.gen.mineshaft.MineshaftPiece;
import com.firstbober.larpcraft.structures.gen.village.Blacksmith;
import com.firstbober.larpcraft.structures.gen.village.Village;
import com.firstbober.larpcraft.structures.gen.village.Well;
import com.firstbober.larpcraft.core.Features;
import com.firstbober.larpcraft.smoke.SmokeChecks;
import net.minecraft.block.Block;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

/** Common fixture reads. No server or client types, so both sides inspect the same cells. */
final class StructureSmoke {
    private static boolean probed;
    record Site(int x, int z) {
        double centerX() { return x * 16 + 8.5; }
        double centerZ() { return z * 16 + 8.5; }
        @Override public String toString() { return "(" + x + "," + z + ")"; }
    }

    static final Site MINE = new Site(StructureFixture.MINESHAFT_CHUNK_X, StructureFixture.MINESHAFT_CHUNK_Z);
    static final Site VILLAGE = new Site(StructureFixture.VILLAGE_CHUNK_X, StructureFixture.VILLAGE_CHUNK_Z);
    private static final String BLOCKS = "larpcraft-blocks";
    private static final String MOBS = "larpcraft-mobs";
    private static final String FOOD = "larpcraft-food";

    private StructureSmoke() { }

    static Chunk load(World world, int x, int z) {
        return world.getChunkSource().loadChunk(x, z);
    }

    static void loadArea(World world, int minX, int minZ, int maxX, int maxZ) {
        // The server decorates a chunk after its three forward neighbours exist. Load them all first, then
        // revisit the requested chunks so a previously loaded but undecorated chunk gets its decoration.
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int z = minZ - 1; z <= maxZ + 1; z++) load(world, x, z);
        }
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) load(world, x, z);
        }
    }

    static void loadSite(World world, Site site) {
        loadArea(world, site.x, site.z, site.x + 1, site.z + 1);
    }

    static String snapshot(World world, Site site) {
        Chunk chunk = world.getChunk(site.x, site.z);
        if (chunk.empty) throw new IllegalStateException("cannot snapshot unloaded chunk " + site);
        CRC32 crc = new CRC32();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 128; y++) {
            int id = chunk.getBlockId(x, y, z);
            crc.update(id);
            crc.update(id >>> 8);
            crc.update(id >>> 16);
            crc.update(id >>> 24);
            crc.update(chunk.getBlockMeta(x, y, z));
            // Container contents are checked on their owning worlds; Beta doesn't send unopened inventories.
            if (id != 0 && Block.BLOCKS_WITH_ENTITY[id]) {
                var entity = chunk.getBlockEntity(x, y, z);
                if (entity == null) crc.update(0);
                else {
                    String type = entity.getClass().getName();
                    for (int i = 0; i < type.length(); i++) crc.update(type.charAt(i));
                }
            }
        }
        return Long.toHexString(crc.getValue());
    }

    /** Vanilla block kinds a mineshaft or village writes; registered blocks (id 256 and up) always count. */
    private static final java.util.Set<Integer> STRUCTURE_KINDS = java.util.Set.of(5, 17, 20, 30, 43, 44, 47, 50, 52, 53, 54, 58, 59, 60, 61, 64, 65, 66, 67, 72, 85);

    /**
     * The chunk's structure cells: position, block (a registered block by identifier, since StationAPI numbers
     * them in entrypoint order, which differs between runs), metadata and block entity type. Terrain around
     * a structure is left out: Beta's lake feature aborts or generates depending on the order chunks
     * decorate in, on its own and next to any structure.
     */
    static String structureDigest(World world, Site site) {
        Chunk chunk = world.getChunk(site.x, site.z);
        CRC32 crc = new CRC32();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 128; y++) {
            int id = chunk.getBlockId(x, y, z);
            if (id < 256 && !STRUCTURE_KINDS.contains(id)) continue;
            String block = id < 256 ? String.valueOf(id) : String.valueOf(BlockRegistry.INSTANCE.getId(Block.BLOCKS[id]));
            crc.update((x + "," + y + "," + z + "=" + block + ":" + chunk.getBlockMeta(x, y, z)).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            if (Block.BLOCKS_WITH_ENTITY[id]) {
                var entity = chunk.getBlockEntity(x, y, z);
                crc.update((entity == null ? "none" : entity.getClass().getName()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        return Long.toHexString(crc.getValue());
    }

    static Site siteOf(Village village) {
        return new Site(village.startChunkX(), village.startChunkZ());
    }

    static boolean hasMineSupport(World world, Site site) {
        Chunk chunk = world.getChunk(site.x, site.z);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 1; y < 54; y++) {
            int id = chunk.getBlockId(x, y, z);
            if (id == Block.FENCE.id || id == Block.RAIL.id || id == Block.PLANKS.id) return true;
        }
        return false;
    }

    static MinecartEntity checkMine(World world, List<String> failures, Map<String, Object> metrics) {
        List<MineshaftPiece> pieces = Structures.mineshaft(world.getSeed(), MINE.x, MINE.z);
        if (pieces.isEmpty()) {
            failures.add("no mineshaft start at " + MINE);
            return null;
        }
        Box bounds = Box.enclosing(pieces);
        loadArea(world, bounds.minX >> 4, bounds.minZ >> 4, bounds.maxX >> 4, bounds.maxZ >> 4);
        int[] counts = new int[5];
        int[] wanted = {Block.PLANKS.id, Block.FENCE.id, Block.RAIL.id, Block.TORCH.id, Block.COBWEB.id};
        int spawners = 0;
        int spiderCorridors = 0;
        List<String> spawnerCells = new ArrayList<>();
        for (MineshaftPiece piece : pieces) {
            Box b = piece.box;
            boolean spiderCorridor = piece instanceof MineshaftCorridor corridor && corridor.spiderCorridor;
            int spiders = 0;
            for (int x = b.minX; x <= b.maxX; x++) for (int z = b.minZ; z <= b.maxZ; z++) {
                for (int y = Math.max(0, b.minY - 1); y <= Math.min(53, b.maxY); y++) {
                    int id = world.getBlockId(x, y, z);
                    for (int i = 0; i < wanted.length; i++) if (id == wanted[i]) counts[i]++;
                    if (id == Block.SPAWNER.id && world.getBlockEntity(x, y, z) instanceof MobSpawnerBlockEntity spawner) {
                        if (!probed) {
                            probed = true;
                            StringBuilder names = new StringBuilder();
                            for (java.lang.reflect.Method method : spawner.getClass().getMethods()) {
                                if (method.getName().contains("Spawn")) names.append(method.getName()).append(' ');
                            }
                            SmokeChecks.LOGGER.warn("LARPCRAFT-STRUCTURES-PROBE: class={} source={} methods={}", spawner.getClass().getName(),
                                spawner.getClass().getProtectionDomain().getCodeSource(), names);
                        }
                        if (spiderCorridor && MineshaftCorridor.CAVE_SPIDER.equals(spawnedEntityId(spawner))) {
                            spiders++;
                            spawnerCells.add(x + "," + y + "," + z);
                        }
                    }
                }
            }
            if (spiderCorridor) {
                spiderCorridors++;
                spawners += spiders;
            }
        }
        String[] names = {"planks", "fences", "rails", "torches", "cobwebs"};
        for (int i = 0; i < counts.length; i++) {
            metrics.put(names[i], counts[i]);
            if (counts[i] == 0) failures.add("no " + names[i] + " below y54 in mineshaft " + MINE + " " + bounds);
        }
        boolean mobs = Features.isEnabled(MOBS);
        if (spiderCorridors == 0) failures.add("no spider corridor in fixture mineshaft " + MINE);
        if (mobs ? spawners != spiderCorridors : spawners != 0) {
            failures.add("cave spider spawners=" + spawners + "/" + spiderCorridors + " at mineshaft " + MINE + ", mobs=" + mobs);
        }
        metrics.put("spiderCorridors", spiderCorridors);
        metrics.put("spawners", spawners);
        metrics.put("spawnerCells", spawnerCells);
        metrics.put("mobsLoaded", mobs);

        int carts = 0;
        MinecartEntity first = null;
        for (Object entity : world.entities) {
            if (!(entity instanceof MinecartEntity cart) || cart.dead || cart.type != 1) continue;
            if (!bounds.contains(floor(cart.x), floor(cart.y), floor(cart.z))) continue;
            int stacks = loot(cart, false, failures, "cart " + floor(cart.x) + "," + floor(cart.y) + "," + floor(cart.z));
            if (stacks > 0 && first == null) first = cart;
            carts++;
        }
        metrics.put("chestCarts", carts);
        if (first == null) failures.add("no stocked chest cart at mineshaft " + MINE + " " + bounds);
        assertPalette(world, MINE, blockId("glass_pane"), blockId("iron_bars"), failures);
        return first;
    }

    static Village findVillage(World world) {
        var generator = Structures.forWorld(world).orElseThrow(() -> new IllegalStateException("no overworld decoration listener for " + MINE));
        for (int ring = 0; ring <= 6; ring++) {
            for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                int[] candidate = Placement.villageStartChunk(world.getSeed(), x, z);
                Village village = generator.village(candidate[0], candidate[1]).orElse(null);
                if (village != null && village.pieces().stream().anyMatch(Blacksmith.class::isInstance)) return village;
            }
        }
        return null;
    }

    static void checkVillage(World world, Village village, List<String> failures, Map<String, Object> metrics) {
        Site site = new Site(village.startChunkX(), village.startChunkZ());
        loadSite(world, site);
        Well well = village.well();
        int roof = well.box.maxY;
        int roofId = world.getBlockId(well.worldX(2, 2), roof, well.worldZ(2, 2));
        int rim = world.getBlockId(well.worldX(0, 0), roof - 4, well.worldZ(0, 0));
        int post = world.getBlockId(well.worldX(1, 1), roof - 1, well.worldZ(1, 1));
        int water = world.getBlockId(well.worldX(2, 2), roof - 4, well.worldZ(2, 2));
        if (roofId != Block.COBBLESTONE.id || rim != Block.GRAVEL.id || post != Block.FENCE.id
            || water != Block.WATER.id && water != Block.FLOWING_WATER.id) {
            failures.add("missing well roof/rim/post/water at " + well.box);
        }
        Blacksmith smith = village.pieces().stream().filter(Blacksmith.class::isInstance).map(Blacksmith.class::cast).findFirst().orElseThrow();
        loadArea(world, smith.box.minX >> 4, smith.box.minZ >> 4, smith.box.maxX >> 4, smith.box.maxZ >> 4);
        int pane = blockId("glass_pane"), bars = blockId("iron_bars");
        int paneX = smith.worldX(2, 0), paneY = smith.worldY(3), paneZ = smith.worldZ(2, 0);
        int bar1X = smith.worldX(3, 4), barY = smith.worldY(1), bar1Z = smith.worldZ(3, 4);
        int bar2X = smith.worldX(4, 4), bar2Z = smith.worldZ(4, 4);
        int paneCell = world.getBlockId(paneX, paneY, paneZ);
        int bar1Cell = world.getBlockId(bar1X, barY, bar1Z);
        int bar2Cell = world.getBlockId(bar2X, barY, bar2Z);
        metrics.put("smithFacing", smith.facing);
        metrics.put("smithPane", paneX + "," + paneY + "," + paneZ + "=" + paneCell + "/" + pane);
        metrics.put("smithBar1", bar1X + "," + barY + "," + bar1Z + "=" + bar1Cell + "/" + bars);
        metrics.put("smithBar2", bar2X + "," + barY + "," + bar2Z + "=" + bar2Cell + "/" + bars);
        if (paneCell != pane || bar1Cell != bars || bar2Cell != bars) {
            failures.add("missing registered panes or forge bars at " + smith.box + ": pane cell " + paneX + "," + paneY + "," + paneZ
                + " holds " + paneCell + " (want " + pane + "), bar cells " + bar1X + "," + barY + "," + bar1Z + " and "
                + bar2X + "," + barY + "," + bar2Z + " hold " + bar1Cell + " and " + bar2Cell + " (want " + bars + ")");
        }
        int chestX = smith.worldX(8, 6), chestY = smith.worldY(1), chestZ = smith.worldZ(8, 6);
        if (world.getBlockEntity(chestX, chestY, chestZ) instanceof ChestBlockEntity chest) {
            int stacks = loot(chest, true, failures, "blacksmith " + chestX + "," + chestY + "," + chestZ);
            if (stacks == 0 || stacks > 8) failures.add("unexpected " + stacks + " blacksmith stacks at " + smith.box);
            metrics.put("blacksmithStacks", stacks);
        } else failures.add("missing blacksmith chest at " + chestX + "," + chestY + "," + chestZ);
        assertPalette(world, site, pane, bars, failures);
        metrics.put("village", site);
        metrics.put("wellRoofY", roof);
        metrics.put("villageDigest", snapshot(world, site));
    }

    private static void assertPalette(World world, Site site, int pane, int bars, List<String> failures) {
        Chunk chunk = world.getChunk(site.x, site.z);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 128; y++) {
            int id = chunk.getBlockId(x, y, z);
            if (id >= 256 && id != pane && id != bars) {
                failures.add("unlisted block " + id + " at " + (site.x * 16 + x) + "," + y + "," + (site.z * 16 + z));
                return;
            }
        }
    }

    private static int blockId(String path) {
        return BlockRegistry.INSTANCE.get(Identifier.of(BLOCKS + ":" + path)).id;
    }
    private static String spawnedEntityId(MobSpawnerBlockEntity spawner) {
        NbtCompound data = new NbtCompound();
        spawner.writeNbt(data);
        return data.getString("EntityId");
    }


    static int loot(Inventory inventory, boolean smith, List<String> failures, String where) {
        if (inventory.size() != 27) failures.add(where + " contains " + inventory.size() + " slots instead of 27");
        int stacks = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack == null) continue;
            stacks++;
            if (!allowed(stack, smith)) failures.add(where + " unexpected stack in slot " + slot + ": " + stack);
        }
        return stacks;
    }

    private static boolean allowed(ItemStack stack, boolean smith) {
        int id = stack.itemId, damage = stack.getDamage(), max;
        if (id == Item.IRON_INGOT.id) max = 5;
        else if (id == Item.GOLD_INGOT.id || id == Item.BREAD.id) max = 3;
        else if (id == Item.DIAMOND.id) max = smith ? 3 : 2;
        else if (id == Item.IRON_PICKAXE.id) max = 1;
        else if (smith) {
            if (id == Item.APPLE.id) max = 3;
            else if (id == Item.IRON_SWORD.id || id == Item.IRON_CHESTPLATE.id || id == Item.IRON_HELMET.id
                || id == Item.IRON_LEGGINGS.id || id == Item.IRON_BOOTS.id || id == Item.SADDLE.id) max = 1;
            else if (id == Block.OBSIDIAN.asItem().id || id == Block.SAPLING.asItem().id) max = 7;
            else return false;
        } else {
            if (id == Item.GOLDEN_APPLE.id) max = 1;
            else if (id == Item.REDSTONE.id || id == Item.DYE.id) max = 9;
            else if (id == Item.COAL.id || id == Block.RAIL.asItem().id) max = 8;
            else if (id == Block.POWERED_RAIL.asItem().id || id == Block.DETECTOR_RAIL.asItem().id) max = 4;
            else if (id == Block.TORCH.asItem().id) max = 16;
            else if (Features.isEnabled(FOOD)) {
                Item seeds = ItemRegistry.INSTANCE.get(Identifier.of(FOOD + ":melon_seeds"));
                if (seeds == null || id != seeds.id) return false;
                max = 4;
            } else return false;
        }
        return stack.count > 0 && stack.count <= max && damage == (id == Item.DYE.id ? 4 : 0);
    }

    static List<String> checkAbsent(World world, Map<String, Object> metrics) {
        List<String> failures = new ArrayList<>();
        loadSite(world, MINE);
        if (hasMineSupport(world, MINE)) failures.add("structure support generated without blocks jar at " + MINE);
        for (Object entity : world.entities) {
            if (entity instanceof MinecartEntity cart && !cart.dead && cart.type == 1
                && floor(cart.x) >> 4 == MINE.x && floor(cart.z) >> 4 == MINE.z) {
                failures.add("chest cart generated without blocks jar at " + cart.x + "," + cart.y + "," + cart.z);
            }
        }
        Chunk mine = world.getChunk(MINE.x, MINE.z);
        for (Object entity : mine.blockEntities.values()) {
            if (entity instanceof MobSpawnerBlockEntity spawner
                && MineshaftCorridor.CAVE_SPIDER.equals(spawnedEntityId(spawner))) {
                failures.add("cave spider spawner generated without blocks jar at " + spawner.x + "," + spawner.y + "," + spawner.z);
            }
        }
        metrics.put("mine", snapshot(world, MINE));
        loadSite(world, VILLAGE);
        metrics.put("village", snapshot(world, VILLAGE));
        return failures;
    }

    private static int floor(double coordinate) { return (int) Math.floor(coordinate); }
}
