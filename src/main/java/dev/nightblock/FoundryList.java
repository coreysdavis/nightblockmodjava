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
            {"derailed_cart", 0, 0F, 0F, 0F, 15F, 8.5F, 16F},
            {"cage_lamp", 11, 4F, 0F, 1.5F, 12F, 23F, 14F},
            {"breathing_bellows", 0, 1F, 0F, 0F, 15F, 13.5F, 16F},
    };

    static final Object[][] BIG = {
            {"great_ladle", 12, new int[][]{{-1, 0, -1}, {-1, 0, 0}, {0, 0, -1}, {0, 0, 0}, {1, 0, -1}, {1, 0, 0}, {-1, 1, 0}, {1, 1, 0}}, new float[][]{{-15F, 0F, -16F, 31F, 4F, -1F}, {-15F, 0F, 2F, -10F, 32F, 10F}, {27F, 0F, 2F, 32F, 32F, 10F}, {1F, 0F, -14F, 13F, 7F, -6F}, {-6F, 4F, -8F, 22F, 22F, 12F}}},
            {"ember_furnace", 13, new int[][]{{1, 0, 0}, {0, 0, 1}, {1, 0, 1}, {0, 1, 0}, {1, 1, 0}, {0, 1, 1}, {1, 1, 1}}, new float[][]{{0F, 0F, 1F, 32F, 18F, 31F}, {3F, 18F, 4F, 29F, 21F, 28F}, {17F, 21F, 15F, 25F, 32F, 23F}}},
            {"burst_pipe_run", 6, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{-16F, 14F, 4F, 32F, 22F, 12F}, {-13F, 0F, 3F, -9F, 16F, 13F}, {5F, 0F, 3F, 9F, 16F, 13F}, {23F, 0F, 3F, 27F, 16F, 13F}, {-6F, 22F, 4F, 2F, 27F, 12F}}},
            {"shift_lockers", 0, new int[][]{{1, 0, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{0F, 0F, 5F, 32F, 31F, 16F}}},
    };
}
