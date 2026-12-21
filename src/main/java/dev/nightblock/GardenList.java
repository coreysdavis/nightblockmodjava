package dev.nightblock;

/**
 * Written by tools/make_garden.py: the Sunken Garden's props. SMALL rows are as PropList's (name, light, the box it fills
 * in sixteenths of a block, front to the north). BIG rows: name, light, the cells it fills besides its own
 * (x, y, z in blocks, front to the north; the master's own cell included), and its collision boxes in model units.
 */
final class GardenList {
    private GardenList() {}

    static final Object[][] SMALL = {
            {"wilted_pot", 0, 3F, 0F, 3F, 13F, 19F, 13F},
            {"drowned_trough", 0, 0F, 0F, 3F, 16F, 12F, 13F},
            {"thorn_trellis", 0, 0F, 0F, 6F, 16F, 16F, 10F},
            {"strangled_pillar", 0, 3F, 0F, 3F, 13F, 31F, 13F},
            {"waiting_bench", 0, 0F, 0F, 2F, 16F, 16F, 13F},
            {"overgrown_topiary", 0, 2.5F, 0F, 3F, 13.5F, 22F, 14F},
            {"weeping_cherub", 0, 2F, 0F, 3F, 14F, 17F, 13F},
            {"corpse_light_lamp", 9, 5F, 0F, 1F, 11F, 22F, 11F},
            {"drowned_basket", 0, 3F, 0F, 0.9F, 13F, 27F, 11F},
            {"abandoned_tools", 0, 2F, 0F, 4.5F, 14F, 16F, 16F},
            {"dead_skep", 0, 2F, 0F, 2F, 14F, 16F, 14F},
    };

    static final Object[][] BIG = {
            {"stagnant_fountain", 0, new int[][]{{-1, 0, -1}, {-1, 0, 0}, {-1, 0, 1}, {0, 0, -1}, {0, 0, 0}, {0, 0, 1}, {1, 0, -1}, {1, 0, 0}, {1, 0, 1}, {0, 1, 0}}, new float[][]{{-16F, 0F, -16F, -13F, 8F, 32F}, {29F, 0F, -16F, 32F, 8F, 32F}, {-16F, 0F, -16F, 32F, 8F, -13F}, {-16F, 0F, 29F, 32F, 8F, 32F}, {-13F, 0F, -13F, 29F, 6F, 29F}, {2F, 0F, 2F, 14F, 15F, 14F}, {5F, 15F, 5F, 11F, 24F, 10F}}},
            {"bramble_arch", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{-15F, 0F, 5F, -12F, 32F, 11F}, {28F, 0F, 5F, 31F, 32F, 11F}, {-16F, 30F, 4F, 32F, 32F, 12F}}},
            {"tide_wall", 0, new int[][]{{-1, 0, 0}, {0, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}}, new float[][]{{-16F, 0F, 4F, 32F, 13F, 12F}, {-16F, 0F, 4F, 0F, 28F, 12F}, {0F, 0F, 4F, 16F, 23F, 12F}, {16F, 0F, 4F, 28F, 18F, 12F}}},
            {"cold_frame", 0, new int[][]{{0, 0, 0}, {1, 0, 0}}, new float[][]{{0F, 0F, 1F, 32F, 8F, 15F}}},
    };
}
