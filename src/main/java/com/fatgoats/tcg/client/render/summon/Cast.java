package com.fatgoats.tcg.client.render.summon;

import static com.fatgoats.tcg.client.render.summon.Sculpt.*;

/** The names below are save IDs. Each casting has its own head, outfit, motion and stage direction. */
enum Cast {
    donovan(0x319258,GOLD,0x91ff88,0xf3b482,0x74452a,BEARD,Move.SURGE),
    yungdueler(0x4d2880,0xf2be38,0xb858ff,0xf8c69a,0x1f1d26,CURLS|SPECS,Move.DEAL),
    aaron(0xcb2731,0x4571c1,RED,0xebaf83,0x713721,BEARD,Move.PUNCH),
    toaster(0xa82039,WHITE,GOLD,0xf2b381,0x97462b,BEARD|CURLS,Move.DECREE),
    cyrus(0x14726b,0x77be68,SKY,0xefbc90,0x633829,LONG|BEARD,Move.SURGE),
    mikey(0x362539,0x932744,0xff4262,0xebaa81,INK,BEARD,Move.CUT),
    stealth(0x2251ae,WHITE,SKY,0x87442b,INK,SPECS|BEARD,Move.DASH),
    black_mr_beast(0x29bcdb,0xff4c99,0x81ff9b,0x945338,INK,CURLS|SPECS|BEARD,Move.DEAL),
    yungdueler_new_kid(0x5c3c22,0xf2be28,0x44b8ff,0xf8c89c,0x593622,SPECS|CURLS,Move.DEAL),
    toaster_ranger(0xd41c2c,0xf0be32,0xffdf58,0xf0b484,0x3b271c,BEARD,Move.PUNCH),
    mikey_bear(0x9e3933,0x416895,0xffaf55,0xe6ac84,INK,BEARD,Move.SLAM),
    rupert(0x4f6a32,0xc18a34,0x99ed65,0xeeaf78,WOOD,BEARD,Move.THRUST),
    camila(0x393278,0xf573ae,0x85faf5,0xffbf96,0x55273d,LONG,Move.FLUTTER),
    dylan(0x462276,0xc76dff,0xff80fd,0xf5b790,0x271538,BEARD,Move.FLARE),
    syd(0x612e34,0xe99e58,0xffd485,0xf8b786,0x492637,LONG|SPECS,Move.SURGE),
    nkosi(0xe45096,0x52cdd5,0xc2ff71,0x80412d,INK,BEARD,Move.SWING),
    nickolas(0x242539,0x626880,0xffa548,0xf5bd98,0x241827,CURLS|SHADES,Move.BOLT),
    royal_dickhead(0xcf9467,0xffe0ab,0xffc44e,0xffc29d,0x954f35,BEARD,Move.SLAM),
    bdlap(0x373347,0xa64430,GOLD,0xe8a682,0x954326,BEARD,Move.CUT),
    berry_host(0x2852c6,0x46d6ea,0x72edff,0x88452e,INK,BEARD|BALD,Move.DECREE),
    berry_camo(0x65754a,0xbdb687,0x9df780,0x82442f,INK,0,Move.BOLT),
    berry_ninja(0x252139,0xcc2748,0xff5548,0x81412e,INK,0,Move.CUT),
    toaster_sage_toads(0xb0212b,0xee8a3a,0xffb830,0xf2b57f,0x54301c,BEARD,Move.SLAM),
    toaster_tailed_beast(0xffb426,0x1e1b24,0xaa4dff,0xf4b67f,0xffca38,BEARD,Move.DASH),
    toaster_six_paths(0xffb929,INK,0x45c8ff,0xf2b580,0xffcb38,BEARD,Move.DECREE),
    toaster_ninja_hero(0xf46c22,0x242838,0x38d8ff,0xf3ba82,0x5c3622,BEARD,Move.DASH),
    dueler_kame_hero(0xf47439,0x1950af,0x4dedff,0xffc798,0x291d32,CURLS|SPECS,Move.FLARE),
    aaron_faithful_wizard(0x312737,0xcd3b32,0xff9545,0xffc192,0xc3562b,CURLS|BEARD,Move.BOLT),
    toaster_brave_knight(0xb4bece,0xe8eff8,0xff7a1e,0xffc199,WOOD,0,Move.CUT),
    toaster_paper_bag_vigilante(0x24252c,0x4d739e,0xffcf48,0xe0a275,INK,0,Move.DEAL),
    devin_colorado_kid(0x43455f,0x89daf2,0xbefaff,0xba7150,INK,CURLS|BEARD|SPECS,Move.SLAM),
    jacob_block_survivor(0x1caaad,0x394eab,0x77ffe7,0xf9b181,0x4c2620,CURLS|BEARD,Move.SWING),
    jewcob_the_celebrant(0x26273b,WHITE,0x88bfff,0xe6a277,0x4e2920,BEARD|SPECS,Move.DECREE),
    jacob_ark_survivor(0x875134,0x54553e,0x45f1fb,0xe9a378,0x372322,CURLS|BEARD,Move.THRUST),
    mr_lean_party_king(0x321e4f,0xd8d6ff,0xff65de,0x905235,INK,BEARD|SPECS,Move.FLARE),
    lord_toaster_bedroom_vigilante(0x8c2133,WHITE,0xffbd65,0xf6b185,0x71362b,LONG|BEARD,Move.DECREE),
    jacob_ritz_cracker(0x57323b,WHITE,0xffd04b,0xf0af78,0x4b261a,CURLS,Move.PUNCH),
    devin_rat_king(0x513358,0x766679,0x88ff6f,0xa96443,INK,SPECS|BEARD,Move.DECREE),
    king_ritz(0xbd243c,WHITE,0xffdf51,0xefaa79,0x512619,CURLS,Move.SLAM),
    stealth_lee_clan(0x174c51,0xc3dbd5,0x63ffb6,0x905339,INK,SPECS|BEARD,Move.DASH),
    yungdoor(0x7a4822,GOLD,0x6ef03a,0xa86135,0x4a2a14,SPECS,Move.SURGE),
    fatgoats_brotherhood(0x693355,0xeabb69,0xffed90,0xeaab80,0x6e3422,BEARD,Move.FLARE),
    high_on_stealth(0x344159,0x85ab96,0x84ffa1,0x905338,INK,BEARD|SHADES,Move.FLUTTER),
    devin_pregame_boot(0x2d354e,0x98765a,0xffad36,0xa86647,INK,SPECS|BEARD|CURLS,Move.SWING),
    devin_pregame_couch(0x353650,0x956647,0xffbe5b,0xa86647,INK,SPECS|BEARD|CURLS,Move.SLAM),
    devin_over_indulged(0x414256,0x69808b,0x9edd5a,0xa86647,INK,SPECS|BEARD|CURLS,Move.SURGE),
    nick_cameraman_chronicles(0x39506b,0xc64542,0x5bdcff,0xf5bd95,0x602d21,CURLS|SPECS,Move.BOLT),
    jacob_swashbuckler(0xcc6929,0x38243b,0xffc64e,0xf4b183,0x5f3021,BEARD,Move.THRUST),
    darren_holiday_cheerlord(0xb4232c,0xf4efe4,0xffd36a,0xf0b48a,0x6a3a22,BEARD,Move.DECREE),
    darren_dapper_tycoon(0x1c1c22,0xd4b46a,0xf0d48a,0xf0b48a,0x3a2418,BEARD,Move.SWING),
    darren_culinary_master(0x1f5aa8,0xf2f4f8,0xff8a2a,0xf0b48a,0x5a3420,BEARD,Move.SLAM);

    enum Move { CUT, THRUST, SURGE, DEAL, PUNCH, DECREE, DASH, SLAM, FLUTTER, FLARE, SWING, BOLT }
    final int coat,trim,magic,skin,hair,features;
    final Move move;
    Cast(int coat,int trim,int magic,int skin,int hair,int features,Move move) {
        this.coat=coat;this.trim=trim;this.magic=magic;this.skin=skin;
        this.hair=hair;this.features=features;this.move=move;
    }
    boolean has(int feature){return (features&feature)!=0;}
}
