package com.fatgoats.tcg.block;

/** All 10 animated spectacle blocks introduced in v12.0.0 Grand Spectacle. */
public enum SpectacleBlockType {
    SUMMON_ALTAR("summon_altar", 1.15, false),
    TOURNAMENT_BOARD("tournament_board", 2.05, false),
    DECK_PORTAL("deck_portal", 2.35, true),
    BOUNTY_BOARD("bounty_board", 1.95, false),
    PRESTIGE_SHRINE("prestige_shrine", 1.40, false),
    PACK_CANNON("pack_cannon", 1.15, false),
    SHOWCASE_RING("showcase_ring", 1.68, false),
    WALKOUT_GATE("walkout_gate", 2.40, true),
    STREAK_KIOSK("streak_kiosk", 1.92, false),
    PHOTO_BOOTH("photo_booth", 2.15, false);

    public final String id;
    public final double height;
    public final boolean walkThrough;

    SpectacleBlockType(String id, double height, boolean walkThrough) {
        this.id = id;
        this.height = height;
        this.walkThrough = walkThrough;
    }
}
