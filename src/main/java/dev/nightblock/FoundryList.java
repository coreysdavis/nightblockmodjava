package dev.nightblock;

/**
 * Written by tools/make_foundry.py: the Foundry's props. Rows as GardenList's: SMALL is name, light, the box it fills
 * in sixteenths of a block (front to the north); BIG is name, light, the cells it fills besides its own (x, y, z in
 * blocks, front to the north), and its collision boxes in model units.
 */
final class FoundryList {
    private FoundryList() {}

    static final Object[][] SMALL = {
            {"spilled_crucible", 6, 0F, 0F, 0F, 16F, 13.5F, 12F},
            {"mould_tray", 4, 1F, 0F, 2F, 15F, 4.1F, 15.2F},
            {"struck_anvil", 3, 0F, 0F, 2F, 15F, 13.6F, 13F},
            {"stokers_heap", 0, 0.5F, 0F, 0F, 16F, 23F, 16F},
            {"leaking_drum", 5, 2F, 0F, 0F, 16F, 14F, 14.5F},
            {"pressure_valve", 0, 0F, 0F, 4F, 12F, 17F, 12F},
            {"shift_clock", 0, 1F, 0F, 2F, 15F, 19F, 13F},
            {"empty_pegs", 0, 0F, 0F, 9F, 16F, 22F, 15F},
            {"cage_lamp", 11, 4F, 0F, 1.5F, 12F, 23F, 14F},
    };

    static final Object[][] BIG = {
            {"great_ladle", 12, new int[][]{{-1, 0, -1}, {-1, 0, 0}, {0, 0, -1}, {0, 0, 0}, {1, 0, -1}, {1, 0, 0}, {-1, 1, 0}, {1, 1, 0}}, new float[][]{{-15F, 0F, -16F, 31F, 4F, -1F}, {-15F, 0F, 2F, -10F, 32F, 10F}, {27F, 0F, 2F, 32F, 32F, 10F}, {1F, 0F, -14F, 13F, 7F, -6F}, {-6F, 4F, -8F, 22F, 22F, 12F}}},
            {"ember_furnace", 13, new int[][]{{1, 0, 0}, {0, 0, 1}, {1, 0, 1}, {0, 1, 0}, {1, 1, 0}, {0, 1, 1}, {1, 1, 1}}, new float[][]{{0F, 0F, 1F, 32F, 18F, 31F}, {3F, 18F, 4F, 29F, 21F, 28F}, {17F, 21F, 15F, 25F, 32F, 23F}}},
            {"burst_pipe_run", 6, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{-16F, 14F, 4F, 32F, 22F, 12F}, {-13F, 0F, 3F, -9F, 16F, 13F}, {5F, 0F, 3F, 9F, 16F, 13F}, {23F, 0F, 3F, 27F, 16F, 13F}, {-6F, 22F, 4F, 2F, 27F, 12F}}},
            {"shift_lockers", 0, new int[][]{{1, 0, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{0F, 0F, 5F, 32F, 31F, 16F}}},
            {"breathing_bellows", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{1F, 0F, 2F, 4F, 7F, 5F}, {28F, 0F, 2F, 31F, 7F, 5F}, {1F, 0F, 12F, 4F, 7F, 15F}, {28F, 0F, 12F, 31F, 7F, 15F}, {0F, 7F, 1F, 32F, 9F, 16F}, {4F, 9F, 2F, 30F, 16F, 15F}, {3F, 16F, 1F, 31F, 18F, 16F}, {30F, 17F, 6F, 32F, 19F, 11F}, {31F, 17F, 4F, 32F, 18F, 13F}, {-6F, 10F, 6F, 4F, 14F, 10F}, {-9F, 11F, 7F, -6F, 13F, 9F}, {-12F, 0F, 2F, 0F, 1F, 14F}, {-10F, 1F, 4F, -9F, 2F, 5F}, {-5F, 1F, 9F, -4F, 2F, 10F}, {-8F, 1F, 11F, -7F, 2F, 12F}}, new int[][]{}, false},
            {"derailed_cart", 0, new int[][]{{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {1, 0, 1}}, new float[][]{{2F, 0F, -10F, 3F, 1F, 32F}, {13F, 0F, -10F, 14F, 1F, 32F}, {0F, 0F, -9F, 16F, 1F, -7F}, {0F, 0F, -3F, 16F, 1F, -1F}, {0F, 0F, 3F, 16F, 1F, 5F}, {0F, 0F, 9F, 16F, 1F, 11F}, {0F, 0F, 15F, 16F, 1F, 17F}, {0F, 0F, 21F, 16F, 1F, 23F}, {0F, 0F, 27F, 16F, 1F, 29F}, {0F, 1F, 29F, 16F, 7F, 32F}, {2F, 3F, 3F, 16F, 14F, 23F}, {3F, 13F, 4F, 15F, 14F, 22F}, {1F, 1F, 5F, 2F, 6F, 10F}, {1F, 1F, 17F, 2F, 6F, 22F}, {15F, 6F, 5F, 16F, 11F, 10F}, {16F, 0F, 22F, 21F, 1F, 27F}, {17F, 0F, 12F, 20F, 2F, 15F}, {20F, 0F, 15F, 23F, 2F, 18F}, {18F, 0F, 6F, 21F, 2F, 9F}, {22F, 0F, 9F, 25F, 2F, 12F}, {19F, 0F, 18F, 22F, 2F, 21F}}, new int[][]{}, false},
            {"smokestack_stump", 6, new int[][]{{-1, 0, -1}, {0, 0, -1}, {1, 0, -1}, {-1, 0, 0}, {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}, {-1, 1, -1}, {0, 1, -1}, {1, 1, -1}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}, {-1, 1, 1}, {0, 1, 1}, {1, 1, 1}, {-1, 2, -1}, {0, 2, -1}, {1, 2, -1}, {-1, 2, 0}, {1, 2, 0}, {-1, 2, 1}, {0, 2, 1}, {1, 2, 1}, {-1, 3, -1}, {0, 3, -1}, {1, 3, -1}, {-1, 3, 0}, {0, 3, 0}, {1, 3, 0}, {-1, 3, 1}, {0, 3, 1}, {1, 3, 1}, {-1, 4, -1}, {0, 4, -1}, {1, 4, -1}, {-1, 4, 0}, {0, 4, 0}, {1, 4, 0}, {-1, 4, 1}, {0, 4, 1}, {1, 4, 1}, {-1, 5, -1}, {0, 5, -1}, {1, 5, -1}, {-1, 5, 0}, {-1, 5, 1}, {0, 5, 1}, {1, 5, 1}}, new float[][]{{-10F, 0F, -10F, 26F, 6F, 26F}, {-8F, 6F, -8F, 24F, 94F, -3F}, {-8F, 6F, 19F, 24F, 86F, 24F}, {-8F, 6F, -3F, -3F, 90F, 19F}, {19F, 6F, -3F, 24F, 76F, 19F}, {-2F, 90F, -8F, 8F, 94F, -3F}, {-8F, 88F, -3F, -3F, 94F, 5F}, {-9F, 30F, -9F, 25F, 32F, 25F}, {-9F, 62F, -9F, 25F, 64F, 25F}, {-3F, 6F, -3F, 19F, 8F, 19F}, {2F, 6F, -9F, 14F, 18F, -8F}, {23F, 10F, 4F, 26F, 11F, 12F}, {23F, 18F, 4F, 26F, 19F, 12F}, {23F, 26F, 4F, 26F, 27F, 12F}, {23F, 42F, 4F, 26F, 43F, 12F}, {23F, 50F, 4F, 26F, 51F, 12F}, {23F, 66F, 4F, 26F, 67F, 12F}, {23F, 74F, 4F, 26F, 75F, 12F}, {25F, 8F, 3F, 26F, 80F, 4F}, {25F, 8F, 12F, 26F, 80F, 13F}, {26F, 0F, 12F, 32F, 3F, 24F}}, new int[][]{{0, 1, 0}, {0, 4, 0}}, false},
            {"crane_hook", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {1, 0, 1}, {-1, 1, 0}, {1, 1, 0}, {-1, 2, 0}, {1, 2, 0}, {-1, 3, 0}, {0, 3, 0}, {1, 3, 0}, {-1, 4, 0}, {0, 4, 0}, {1, 4, 0}}, new float[][]{{-14F, 0F, 2F, -2F, 3F, 14F}, {-11F, 3F, 5F, -5F, 75F, 11F}, {-12F, 70F, 6F, 32F, 74F, 10F}, {-8F, 58F, 7F, -5F, 70F, 9F}, {-5F, 62F, 7F, 5F, 65F, 9F}, {-16F, 64F, 4F, -11F, 72F, 12F}, {18F, 0F, 14F, 24F, 3F, 20F}}, new int[][]{{0, 3, 0}}, false},
            {"half_buried_gear", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{-13F, 0F, 5F, 29F, 4F, 11F}, {-13F, 4F, 5F, 29F, 8F, 11F}, {-11F, 8F, 5F, 27F, 12F, 11F}, {-8F, 12F, 5F, 24F, 16F, 11F}, {-4F, 16F, 5F, 20F, 20F, 11F}, {3F, 0F, 3F, 13F, 6F, 13F}, {28F, 7F, 5F, 32F, 11F, 11F}, {23F, 15F, 5F, 27F, 19F, 11F}, {15F, 20F, 5F, 19F, 24F, 11F}, {6F, 22F, 5F, 10F, 26F, 11F}, {-3F, 20F, 5F, 1F, 24F, 11F}, {-11F, 15F, 5F, -7F, 19F, 11F}, {-16F, 7F, 5F, -12F, 11F, 11F}, {-16F, 0F, 1F, 32F, 2F, 5F}, {-16F, 0F, 11F, 32F, 2F, 15F}}, new int[][]{}, false},
    };
}
