package com.fatgoats.tcg.block;

/** All 10 diegetic 3D animated arcade & collector-hall objects introduced in v11.0.0. */
public enum ArcadeObjectType {
    CLAW_MACHINE("claw_machine", true, 1.94),
    PRIZE_WHEEL("prize_wheel", true, 2.00),
    TRADE_TABLE("trade_table", false, 1.05),
    CARD_VAULT("card_vault", true, 1.88),
    FOIL_CHAMBER("foil_chamber", true, 1.98),
    AUCTION_PODIUM("auction_podium", false, 1.25),
    HOLO_DUMMY("holo_dummy", true, 1.92),
    BOOSTER_RACK("booster_rack", false, 1.18),
    APPRAISAL_DESK("appraisal_desk", false, 1.10),
    PACK_RIPPER("pack_ripper", false, 1.08);

    public final String id;
    public final boolean tall;
    public final double shapeHeight;

    ArcadeObjectType(String id, boolean tall, double shapeHeight) {
        this.id = id;
        this.tall = tall;
        this.shapeHeight = shapeHeight;
    }
}
