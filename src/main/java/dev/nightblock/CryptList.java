package dev.nightblock;

/**
 * Written by tools/make_crypt.py: the Crypt's props. Rows as GardenList's: SMALL is name, light, the box it fills
 * in sixteenths of a block (front to the north); BIG is name, light, the cells it fills besides its own (x, y, z in
 * blocks, front to the north), and its collision boxes in model units.
 */
final class CryptList {
    private CryptList() {}

    static final Object[][] SMALL = {
            {"candle_stand", 12, 3.5F, 0F, 3.5F, 12.5F, 19F, 12.5F},
            {"skull_baluster", 0, 3F, 0F, 3F, 13F, 16F, 13F},
            {"ossuary_niche", 0, 0F, 0F, 7F, 16F, 16F, 16F},
            {"bone_urn", 0, 2.5F, 0F, 2.5F, 13.5F, 16.5F, 13.5F},
            {"offering_dish", 9, 2F, 0F, 2F, 14F, 9F, 14F},
            {"floor_grate", 4, 0F, 0F, 0F, 16F, 2.7F, 16F},
            {"tomb_plaque", 0, 1F, 0F, 3F, 14F, 14F, 11F},
    };

    static final Object[][] BIG = {
            {"knight_effigy", 8, new int[][]{{1, 0, 0}}, new float[][]{{0F, 0F, 1F, 32F, 12F, 15F}, {3F, 12F, 4F, 29F, 16F, 12F}}},
            {"ossuary_wall", 0, new int[][]{{1, 0, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{0F, 0F, 6F, 32F, 32F, 16F}}},
            {"crypt_arch", 6, new int[][]{{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}}, new float[][]{{-16F, 0F, 2F, -10F, 25F, 14F}, {26F, 0F, 2F, 32F, 25F, 14F}, {-16F, 25F, 2F, 32F, 29F, 14F}, {4F, 22F, 1F, 12F, 30F, 15F}}},
            {"candelabrum", 14, new int[][]{{0, 1, 0}}, new float[][]{{3F, 0F, 3F, 13F, 2F, 13F}, {7F, 2F, 7F, 9F, 24F, 9F}, {1F, 22F, 1F, 15F, 27F, 15F}}},
    };
}
