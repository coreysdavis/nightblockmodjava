package dev.nightblock;

/** Written by tools/make_nomans.py: what stands in the no man's land over the Crypt. Rows as PropList.BIG. */
final class NoMansList {
    private NoMansList() {}

    static final Object[][] BIG = {
            {"crucified", 0, new int[][]{{0, 1, 0}, {-1, 2, 0}, {0, 2, 0}, {1, 2, 0}, {-1, 3, 0}, {0, 3, 0}, {1, 3, 0}}, new float[][]{{2F, 0F, 3F, 14F, 3F, 15F}, {6F, 0F, 8F, 10F, 62F, 12F}, {-15F, 46F, 8.5F, 31F, 50F, 11.5F}}, new int[][]{{0, 3, 0}}, false},
            {"crucified_inverted", 0, new int[][]{{-1, 1, 0}, {0, 1, 0}, {1, 1, 0}, {0, 2, 0}, {0, 3, 0}}, new float[][]{{1F, 0F, 3F, 15F, 3F, 15F}, {6F, 0F, 8F, 10F, 60F, 12F}, {-10F, 18F, 8.5F, 26F, 22F, 11.5F}}, new int[][]{{0, 3, 0}}, false},
            {"gibbet_full", 0, new int[][]{{1, 0, -1}, {1, 0, 0}, {1, 1, -1}, {0, 1, 0}, {1, 1, 0}, {0, 2, 0}, {1, 2, 0}, {0, 3, 0}, {1, 3, 0}}, new float[][]{{-1F, 0F, 3F, 9F, 3F, 13F}, {1F, 0F, 5F, 6F, 34F, 11F}, {2F, 34F, 5F, 7F, 60F, 11F}, {2F, 56F, 6F, 31F, 60F, 10F}, {18F, 22F, 2F, 30F, 41F, 14F}}, new int[][]{{0, 3, 0}}, false},
            {"empty_cross", 0, new int[][]{{0, 1, 0}, {-1, 2, 0}, {0, 2, 0}, {1, 2, 0}, {-1, 3, 0}, {0, 3, 0}, {1, 3, 0}}, new float[][]{{2F, 0F, 3F, 14F, 3F, 15F}, {6F, 0F, 8F, 10F, 62F, 12F}, {-15F, 46F, 8.5F, 31F, 50F, 11.5F}}, new int[][]{{0, 3, 0}}, false},
    };
}
