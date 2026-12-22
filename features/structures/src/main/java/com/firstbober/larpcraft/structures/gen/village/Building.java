package com.firstbober.larpcraft.structures.gen.village;

import com.firstbober.larpcraft.structures.gen.Box;
import com.firstbober.larpcraft.structures.gen.Dir;

import java.util.Random;

/**
 * The buildings a street draws by weight under per-village limits (Beta 1.8, size 0).
 */
enum Building {
    HUT(4, 2, 4, 5, 5) {
        @Override
        int height(Random random) {
            return 6;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new Hut(index, facing, box, depth, random.nextBoolean());
        }
    },
    SMALL_HOUSE(3, 2, 5, 4, 5) {
        @Override
        int height(Random random) {
            return 6 + random.nextInt(2);
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new SmallHouse(index, facing, box, depth, random.nextInt(3) != 0);
        }
    },
    CHURCH(20, 0, 1, 5, 9) {
        @Override
        int height(Random random) {
            return 12;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new Church(index, facing, box, depth);
        }
    },
    LIBRARY(20, 0, 2, 9, 6) {
        @Override
        int height(Random random) {
            return 9;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new Library(index, facing, box, depth);
        }
    },
    BUTCHER(15, 0, 2, 9, 11) {
        @Override
        int height(Random random) {
            return 7;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new Butcher(index, facing, box, depth);
        }
    },
    BLACKSMITH(15, 0, 1, 10, 7) {
        @Override
        int height(Random random) {
            return 6;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new Blacksmith(index, facing, box, depth, random);
        }
    },
    LARGE_HOUSE(8, 0, 3, 9, 12) {
        @Override
        int height(Random random) {
            return 7;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new LargeHouse(index, facing, box, depth);
        }
    },
    LARGE_FARM(3, 1, 4, 13, 9) {
        @Override
        int height(Random random) {
            return 4;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new LargeFarm(index, facing, box, depth, random);
        }
    },
    SMALL_FARM(3, 2, 4, 7, 9) {
        @Override
        int height(Random random) {
            return 4;
        }

        @Override
        VillagePiece create(int index, Dir facing, Box box, int depth, Random random) {
            return new SmallFarm(index, facing, box, depth, random);
        }
    };

    /** Weight and inclusive bounds of the cap drawn for each village. */
    final int weight;
    final int min;
    final int max;
    /** Size across the front and from the front in, before rotation. */
    final int width;
    final int depth;

    Building(int weight, int min, int max, int width, int depth) {
        this.weight = weight;
        this.min = min;
        this.max = max;
        this.width = width;
        this.depth = depth;
    }

    /** The piece's height in blocks, drawing whatever the piece decides before it exists. */
    abstract int height(Random random);

    abstract VillagePiece create(int index, Dir facing, Box box, int depth, Random random);
}
