package com.firstbober.larpcraft.food;

import com.firstbober.larpcraft.core.block.BlockStates;
import com.firstbober.larpcraft.core.block.MetaBlock;
import net.minecraft.block.Block;
import net.minecraft.block.CropBlock;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.block.BlockState;
import net.modificationstation.stationapi.api.state.StateManager;
import net.modificationstation.stationapi.api.state.property.IntProperty;
import net.modificationstation.stationapi.api.state.property.Property;

import java.util.List;
import java.util.Random;

/**
 * The melon stem: a {@link CropBlock} whose metadata is 26.4.1's {@code StemBlock.AGE} 0..7, plus 8 for the
 * stem that has placed its melon (26.4.1's attached stem, which stores no facing here). It plants only on
 * farmland, has no collision, breaks instantly, random-ticks, and is drawn by a baked model per age through
 * core's {@link MetaBlock} bridge.
 */
public class MelonStemBlock extends CropBlock implements MetaBlock {
    public static final IntProperty AGE = IntProperty.of("age", 0, MelonStem.ATTACHED);
    private static final List<IntProperty> PROPERTIES = List.of(AGE);
    /** {@code StemBlock#SHAPES}: a 2-pixel column, {@code 2 + age × 2} pixels tall. */
    private static final float STEM_LOW = 7.0F / 16.0F;
    private static final float STEM_HIGH = 9.0F / 16.0F;

    public MelonStemBlock(int id, int texture) {
        super(id, texture);
    }

    // --- MetaBlock: the metadata is the age -----------------------------------------------------------------

    @Override
    public void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public BlockState stateFromMeta(int meta) {
        return getDefaultState().with(AGE, Math.min(Math.max(meta, 0), MelonStem.ATTACHED));
    }

    @Override
    public int metaFromState(BlockState state) {
        return state.get(AGE);
    }

    @Override
    public Iterable<? extends Property<?>> metaProperties() {
        return PROPERTIES;
    }

    // --- Shape ---------------------------------------------------------------------------------------------

    /**
     * Targets the {@code StemBlock#SHAPES} column whatever the state; collision stays {@link CropBlock}'s
     * (none), and the base {@code raycast} calls this first.
     */
    @Override
    public void updateBoundingBox(BlockView view, int x, int y, int z) {
        int age = Math.min(view.getBlockMeta(x, y, z), MelonStem.MAX_AGE);
        setBoundingBox(STEM_LOW, 0.0F, STEM_LOW, STEM_HIGH, (2 + age * 2) / 16.0F, STEM_HIGH);
    }

    /** The crop renderer's per-age texture offsets do not apply: every age is the one stem sprite, tinted. */
    @Override
    public int getTexture(int side, int meta) {
        return this.textureId;
    }

    // --- Growth --------------------------------------------------------------------------------------------

    /**
     * 26.4.1 {@code StemBlock#randomTick}: under raw light 9 or more at the block above, a stem below age 7
     * grows one age when {@code nextInt((int)(25 / speed) + 1)} is 0; a stem at age 7 instead rolls a
     * horizontal direction and places a melon there when that cell is air above dirt, grass block or farmland,
     * then becomes a fruited stem (metadata 8) that no longer ticks.
     */
    @Override
    public void onTick(World world, int x, int y, int z, Random random) {
        super.onTick(world, x, y, z, random);
        if (world.getBlockId(x, y, z) != this.id) return;
        int age = world.getBlockMeta(x, y, z);
        if (age >= MelonStem.ATTACHED || world.getLightLevel(x, y + 1, z) < 9) return;
        if (random.nextInt(MelonStem.growthDenominator(growthSpeed(world, x, y, z))) != 0) return;
        if (age < MelonStem.MAX_AGE) {
            BlockStates.setMeta(world, x, y, z, this, age + 1);
            return;
        }
        int direction = MelonStem.direction(random);
        int fruitX = x + MelonStem.DX[direction];
        int fruitZ = z + MelonStem.DZ[direction];
        Block melon = FoodFeature.melon;
        if (melon == null || !world.isAir(fruitX, y, fruitZ) || !holdsFruit(world.getBlockId(fruitX, y - 1, fruitZ))) return;
        world.setBlock(fruitX, y, fruitZ, melon.id, 0);
        BlockStates.setMeta(world, x, y, z, this, MelonStem.ATTACHED);
    }

    /** A fruited stem goes back to age 7 once no melon is horizontal to it: 26.4.1 {@code AttachedStemBlock#updateShape}. */
    @Override
    public void neighborUpdate(World world, int x, int y, int z, int id) {
        super.neighborUpdate(world, x, y, z, id);
        if (world.getBlockId(x, y, z) == this.id && world.getBlockMeta(x, y, z) == MelonStem.ATTACHED
            && !hasFruit(world, x, y, z)) {
            BlockStates.setMeta(world, x, y, z, this, MelonStem.MAX_AGE);
        }
    }

    /** {@code CropBlock#getGrowthSpeed} over Beta blocks: farmland 1, moist farmland 3, a quarter off the centre. */
    private float growthSpeed(World world, int x, int y, int z) {
        float[] ground = new float[9];
        int i = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean farmland = world.getBlockId(x + dx, y - 1, z + dz) == Block.FARMLAND.id;
                boolean moist = farmland && world.getBlockMeta(x + dx, y - 1, z + dz) > 0;
                ground[i++] = MelonStem.groundValue(farmland, moist, dx == 0 && dz == 0);
            }
        }
        return MelonStem.growthSpeed(ground,
            isStem(world, x - 1, y, z) || isStem(world, x + 1, y, z),
            isStem(world, x, y, z - 1) || isStem(world, x, y, z + 1),
            isStem(world, x - 1, y, z - 1) || isStem(world, x + 1, y, z - 1)
                || isStem(world, x + 1, y, z + 1) || isStem(world, x - 1, y, z + 1));
    }

    /** A growing stem of this block: a fruited one is 26.4.1's other block and does not count. */
    private boolean isStem(World world, int x, int y, int z) {
        return world.getBlockId(x, y, z) == this.id && world.getBlockMeta(x, y, z) != MelonStem.ATTACHED;
    }

    /** {@code BlockTags#SUPPORTS_MELON_STEM_FRUIT} in Beta terms: dirt, grass block or farmland. */
    private static boolean holdsFruit(int belowId) {
        return belowId == Block.DIRT.id || belowId == Block.GRASS_BLOCK.id || belowId == Block.FARMLAND.id;
    }

    private static boolean hasFruit(World world, int x, int y, int z) {
        Block melon = FoodFeature.melon;
        if (melon == null) return false;
        for (int i = 0; i < MelonStem.DX.length; i++) {
            if (world.getBlockId(x + MelonStem.DX[i], y, z + MelonStem.DZ[i]) == melon.id) return true;
        }
        return false;
    }

    // --- Drops ---------------------------------------------------------------------------------------------

    /** Three binomial trials, as Beta drops one entity per successful roll. */
    @Override
    public int getDroppedItemCount(Random random) {
        return 3;
    }

    /** One seed per successful trial of {@code binomial(3, (age + 1) / 15)}. */
    @Override
    public int getDroppedItemId(int meta, Random random) {
        return MelonStem.dropsSeed(random, meta) ? FoodFeature.melonSeeds.id : -1;
    }
}
