package dev.nightblock;

/** Written by tools/make_props.py: each prop's name, its light, and the box it fills (in sixteenths of a block, front to the north). */
final class PropList {
    private PropList() {}

    static final Object[][] ALL = {
            {"headstone_round", 0, 3F, 0F, 6F, 13F, 14F, 11F},
            {"headstone_cross", 0, 3F, 0F, 5F, 13F, 18F, 11F},
            {"headstone_broken", 0, 3F, 0F, 1F, 13F, 8F, 11F},
            {"headstone_leaning", 0, 3F, 0F, 5F, 13F, 14F, 12F},
            {"obelisk", 0, 3F, 0F, 3F, 13F, 26F, 13F},
            {"ring_cross", 0, 3F, 0F, 5F, 13F, 23F, 11F},
            {"sarcophagus", 0, 1F, 0F, 4F, 15F, 10F, 12F},
            {"coffin", 0, 1F, 0F, 1F, 15F, 7F, 15F},
            {"urn", 0, 4F, 0F, 4F, 12F, 18F, 12F},
            {"mourner_statue", 0, 3F, 0F, 3F, 13F, 24F, 13F},
            {"gargoyle", 0, 1F, 0F, 0F, 15F, 16F, 13F},
            {"skull_pile", 0, 1F, 0F, 2F, 15F, 10F, 14F},
            {"ribcage", 0, 2F, 0F, 0F, 14F, 9F, 14F},
            {"grave_lantern", 12, 5F, 0F, 3F, 11F, 19F, 12F},
            {"votive_candles", 10, 3F, 0F, 3F, 13F, 10F, 13F},
            {"briar", 0, 2F, 0F, 4F, 13F, 12F, 13F},
            {"grasping_hand", 0, 3F, 0F, 3F, 13F, 16F, 13F},
            {"raven_post", 0, 3F, 0F, 3F, 13F, 18F, 14F},
            {"iron_railing", 0, 0F, 0F, 6F, 16F, 16F, 10F},
    };
}
