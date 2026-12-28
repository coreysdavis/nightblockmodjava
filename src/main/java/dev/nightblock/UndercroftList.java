package dev.nightblock;

/**
 * Written by tools/make_undercroft.py: the Undercroft's props. Rows as PropList's: SMALL is name, light, the box it fills
 * in sixteenths of a block (front to the north); BIG is name, light, the cells it fills besides its own, its collision
 * boxes in model units, the cells holding a piece of its model, and whether they watch.
 */
final class UndercroftList {
    private UndercroftList() {}

    static final Object[][] SMALL = {
            {"wall_sconce", 10, 4F, 0F, 5.5F, 12F, 18.5F, 16F},
            {"cold_sconce", 0, 4F, 0F, 5.5F, 12F, 14F, 16F},
            {"crypt_lantern", 12, 3.5F, 0F, 3.5F, 12.5F, 15.5F, 16F},
            {"carved_panel", 0, 0F, 0F, 10F, 16F, 16F, 16F},
            {"candle_cluster", 10, 2F, 0F, 1.5F, 13F, 10.5F, 14.5F},
            {"terra_baluster", 0, 0F, 0F, 3.5F, 16F, 15F, 12.5F},
            {"drain_arch", 0, 0F, 0F, 9.75F, 16F, 16F, 16F},
    };

    static final Object[][] BIG = {
            {"skull_door", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}, {-1, 2, 0}, {0, 2, 0}, {1, 2, 0}}, new float[][]{{-16F, 0F, 3F, 32F, 48F, 15F}}, new int[][]{{0, 1, 0}}, false},
            {"barred_arch", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}, {-1, 2, 0}, {0, 2, 0}, {1, 2, 0}}, new float[][]{{-16F, 0F, 3F, 32F, 48F, 15F}}, new int[][]{{0, 1, 0}}, false},
            {"held_arch", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}, {-1, 2, 0}, {0, 2, 0}, {1, 2, 0}}, new float[][]{{-16F, 0F, 3F, 32F, 48F, 15F}, {7.5F, 25F, 4F, 10.5F, 28F, 14F}, {7F, 23.5F, 3F, 11F, 27.5F, 7F}, {7.5F, 12F, 3.5F, 10.5F, 24F, 6.5F}, {6.5F, 8F, 3.5F, 11.5F, 12F, 5.5F}, {6.2F, 4F, 3.5F, 7.2F, 8F, 4.5F}, {7.75F, 3F, 3.7F, 8.75F, 8F, 4.7F}, {9.3F, 3F, 3.5F, 10.3F, 8F, 4.5F}, {10.85F, 4F, 3.7F, 11.85F, 8F, 4.7F}, {11.5F, 7F, 3.25F, 12.5F, 11F, 4.25F}, {15.5F, 17F, 7.25F, 20.5F, 19F, 9.25F}, {16F, 19.2F, 7.25F, 21F, 21.2F, 9.25F}, {16F, 21.4F, 7.25F, 21F, 23.4F, 9.25F}, {15.5F, 23.6F, 7.25F, 20.5F, 25.6F, 9.25F}, {19.5F, 17F, 9F, 22.5F, 25F, 12F}, {19.5F, 18F, 12F, 22.5F, 22F, 15F}}, new int[][]{{0, 1, 0}}, false},
            {"face_slab", 0, new int[][]{{-1, 0, -1}, {0, 0, -1}, {1, 0, -1}, {-1, 0, 0}, {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}}, new float[][]{{-16F, 0F, -16F, 32F, 1F, 32F}}, new int[][]{}, false},
            {"shrouded_dead", 0, new int[][]{{1, 0, -1}, {1, 0, 0}}, new float[][]{{0F, 0F, 1F, 32F, 10F, 15F}, {2F, 10F, 3F, 31F, 15F, 13F}}, new int[][]{}, false},
    };
}
