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
            {"held_arch", 0, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}, {-1, 2, 0}, {0, 2, 0}, {1, 2, 0}}, new float[][]{{-16F, 0F, 3F, 32F, 48F, 15F}}, new int[][]{{0, 1, 0}}, false},
            {"face_slab", 0, new int[][]{{-1, 0, -1}, {0, 0, -1}, {1, 0, -1}, {-1, 0, 0}, {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}}, new float[][]{{-16F, 0F, -16F, 32F, 1F, 32F}}, new int[][]{}, false},
            {"shrouded_dead", 0, new int[][]{{1, 0, -1}, {1, 0, 0}}, new float[][]{{0F, 0F, 1F, 32F, 10F, 15F}, {2F, 10F, 3F, 31F, 15F, 13F}}, new int[][]{}, false},
    };
}
