package com.fatgoats.tcg.client.render.summon;

import static java.lang.Math.*;

/** Joint-local costume and portrait parts. Head origin is the middle of the face. */
abstract class Figures extends Sculpt {
    final Cast c;
    final int coat,trim,magic,hair,skin;
    final double t,beat,sway,strike,wind,hit,guard,phase;
    Figures(Cast card,Sink sink,boolean small,double time,double attack,double recoil,boolean defense) {
        super(sink,small);
        c=card;coat=c.coat;trim=c.trim;magic=c.magic;hair=c.hair;skin=c.skin;
        phase=c.ordinal()*2.39;
        t=time;beat=time*(2.25+.11*(c.ordinal()%7))+phase;sway=sin(beat);
        wind=sin(PI*min(1,attack/.31));
        strike=ease((attack-.16)/.24)*(1-ease((attack-.49)/.5));
        hit=min(1,recoil);guard=defense?1:0;
    }

    void crown(double y,double r) {
        push(0,y,0);size(r/15);
        disc(GOLD,0,0,0,15,5);ring(LIGHT,0,-2,0,15);
        for(int i=0;i<8;i++) {
            thorn(i%2==0?GOLD:LIGHT,0,1,13,0,9+(i%2)*3,16,5.2);
            jewel(i%2==0?RED:SKY,0,1,15,1.9);
            turn(45);
        }
        pop();
    }
    void brim(int color,int ribbon,double radius,double height) {
        disc(color,0,12,0,radius,2);taper(color,0,12,0,0,12+height,0,16);
        disc(ribbon,0,15,0,16,3);
    }
    void horns(int color) {
        for(int s=-1;s<=1;s+=2){
            taper(color,s*12,8,0,s*22,15,-2,6);
            thorn(color,s*22,15,-2,s*24,27,3,4);
        }
    }
    void head() {
        if(c==Cast.toaster_brave_knight) {
            box(0x79859d,0,0,0,18,17,16);
            box(INK,0,0,15,16,6,2);box(0xff7132,0,0,17,14,2,1);
            box(STEEL,0,-7,16,6,10,2);
            for(int s=-1;s<=1;s+=2) {
                bead(GOLD,16*s,2,11,3);
                line(DARK,s*2,-6,18,s*2,-12,18,1);
                thorn(STEEL,s*14,10,0,s*23,21,-5,4);
            }
            taper(RED,0,16,0,0,24,-13,6);thorn(RED,0,24,-12,0,12,-27,4);
            return;
        }
        if(c==Cast.toaster_paper_bag_vigilante) {
            box(0xcb914c,0,1,0,19,21,16);
            box(0xf4c379,0,18,0,20,3,17);
            disc(INK,0,22,0,14,3);
            for(int i=-1;i<=1;i+=2) {
                box(INK,8*i,3,16,7,5,1.6);
                line(STEEL,i*8,6,18,i*11,3,18,.85);
                line(0x935623,i*15,15,15,i*15,-16,15,1);
            }
            box(INK,0,4,16,4,1,1);box(0x502939,0,-7,16,6,1,1);return;
        }
        if(c==Cast.jacob_ritz_cracker || c==Cast.king_ritz) {
            cracker(0,0,-1,24);
        }
        if(c==Cast.royal_dickhead) {
            ball(0xf0c99b,0,5,-2,23,28,20);
            oval(0xf8d6ab,0,25,0,24,13,20,20);
            oval(0xd39973,0,26,17,20,2,3,19);
            ball(0x7b4a35,0,-1,10,19,19,8);
            push(0,-2,9);size(.92);
        }
        if(c==Cast.donovan){
            ball(coat,0,2,-3,21,21,20);
            for(int s=-1;s<=1;s+=2) {
                bead(0x56b64f,13*s,14,7,8);bead(WHITE,13*s,15,12,5);
                bead(INK,13*s,16,16,3);bead(WHITE,13*s+1,17,18,1.2);
            }
        }
        if(c==Cast.jacob_swashbuckler || c==Cast.devin_rat_king) {
            for(int s=-1;s<=1;s+=2) {
                if(c==Cast.devin_rat_king) {
                    bead(trim,s*17,11,1,9);bead(0xe18e9b,s*18,11,6,6);
                } else {
                    thorn(coat,s*14,9,3,s*17,24,3,7);
                    thorn(0xffc4a4,s*14,9,8,s*17,21,6,4);
                }
            }
        }
        if(c.has(LONG)) {
            ball(hair,0,0,-9,22,21,15);
            for(int s=-1;s<=1;s+=2) {
                oval(hair,s*18,-8,-4,7,23,10,s*(12+4*sway));
                oval(tint(hair,1.32),s*17,-6,4,4,17,6,s*6);
            }
        }
        ball(skin,0,0,0,18,17,16);
        if(!c.has(BALD) && c!=Cast.donovan) {
            ball(hair,0,5,-6,18.5,15,13);
            for(int j=-2;j<=2;j++) {
                oval(tint(hair,j%2==0?1.28:1.06),j*6.4,4,-15+abs(j)*1.55,4,9,3,-13);
            }
        }
        for(int s=-1;s<=1;s+=2) bead(skin,s*17,-2,0,3.4);
        if(c.has(BEARD) && c!=Cast.donovan) {
            ball(hair,0,-8,1,16.5,11.5,14);
            ball(skin,0,-5,4,13,8,12);
            for(int s=-1;s<=1;s+=2) oval(hair,4*s,-6,15,5,2,1.45,-s*19);
        }
        if(c==Cast.donovan)ball(skin,0,-2,9,15,14,10);
        if(c==Cast.donovan)push(0,0,3);
        double blink=(t+phase)%4.6;
        for(int s=-1;s<=1;s+=2) {
            push(s*7,0,14.5);turn(s*18);
            if(c==Cast.camila) oval(INK,0,0,0,10,6,2,s*16);
            if(c.has(SHADES)) {
                box(INK,0,0,1,7.8,5.3,2);
                line(0xb8eefa,-4,3,3,-1,0,3,.9);
            } else {
                double h=blink<.13?.55:hit>.6?1:4.1;
                ball(WHITE,0,0,1.35,4.35,h,1.6);
                ball(INK,-s*.5,0,2.51,2.66,h*.96,1.2);
                if(h>2) bead(WHITE,-s*.5-1,1.3,3.4,1.05);
                oval(hair,0,5.1,1,5,1.25,1.3,s*(10+strike*14));
                if(c.has(SPECS)) badge(INK,0,0,3.25,6.85);
            }
            pop();
        }
        if(c.has(SPECS)||c.has(SHADES)) line(INK,-2,1,17,2,1,17,1.1);
        bead(tint(skin,.86),0,-3,16,2.2);
        ball(INK,0,-9,13.85,5.1,1.7+strike,1.6);
        if(hit<.4) ball(WHITE,0,-8.6,15,4.1,.92,.8);
        if(!c.has(BALD) && c!=Cast.donovan) {
            ball(hair,0,10,-2,19,11,17);
            for(int i=-2;i<=2;i++) {
                double x=i*7,y=13+1.8*sin(i*5+phase);
                oval(i%2==0?hair:tint(hair,1.25),x,y,12-1.8*abs(i),5.8,6,5,-32);
                if(c.has(CURLS)) bead(tint(hair,1.13),x,y+5,5,6.1);
            }
            for(int s=-1;s<=1;s+=2) oval(hair,16*s,5,1,3.5,9,7,s*12);
        }
        if(c==Cast.donovan || c==Cast.royal_dickhead) pop();
        if(c==Cast.berry_ninja || c==Cast.stealth_lee_clan) {
            ball(coat,0,-8,8,16,8,10);
            for(int i=-1;i<=1;i++)line(trim,4*i,-6,18,4*i+2,-10,17,1);
        }
        switch (c) {
            case donovan -> crown(21,11);
            case toaster,king_ritz -> crown(20,16);
            case devin_rat_king -> crown(20,10);
            case aaron,nkosi,high_on_stealth,berry_camo -> {
                int cap=c==Cast.nkosi?0x7849a6:c==Cast.aaron?RED:c==Cast.berry_camo?0x42674e:INK;
                ball(cap,0,14,-1,20,10,19);
                ball(cap,0,11,c==Cast.aaron?-15:15,16,2.3,12);
                box(WHITE,0,16,17,5,3,1);
                box(cap,0,16,18,3,1,.6);
            }
            case toaster_ranger -> {
                line(GOLD,-13,10,14,13,10,14,2);
                jewel(RED,0,10,16,4);
                for(int s=-1;s<=1;s+=2)thorn(GOLD,16*s,6,0,22*s,17,-4,5);
            }
            case aaron_faithful_wizard -> {
                for(int s=-1;s<=1;s+=2) {
                    for(int i=0;i<3;i++)bead(0x9e4a35,s*(7+i*2),-4+i%2,14.6-i*.9,.7);
                }
            }
            case rupert -> {
                ball(0x714323,0,15,0,20,11,18);
                disc(0x985523,0,13,0,20,4);taper(WOOD,0,22,0,5,29,1,3);
                oval(GREEN,7,26,2,7,3,2,29);
            }
            case bdlap -> {
                thorn(0xe3ab58,0,11,0,0,31,0,31);ring(0x8d4e29,0,11,0,30);
                for(int i=0;i<10;i++){line(0xffdb83,0,11,30,0,30,0,.68);turn(36);}
            }
            case yungdueler -> {
                for(int s=-1;s<=1;s+=2) {
                    thorn(0x594997,11*s,16,1,24*s,25,-4,6);
                    thorn(GOLD,10*s,12,3,22*s,15,1,3);
                }
            }
            case dylan -> {
                brim(coat,trim,25,9);taper(coat,0,20,0,-7,32,-1,10);
                thorn(trim,-7,32,-1,-21,29,-4,6);jewel(LIGHT,-21,26,-4,3);
                jewel(SKY,0,15,17,4);
            }
            case jewcob_the_celebrant,jacob_swashbuckler -> {
                brim(INK,c==Cast.jewcob_the_celebrant?STEEL:RED,26,17);
                if(c==Cast.jacob_swashbuckler) {
                    oval(GOLD,19,24,1,5,17,3,-34);oval(WHITE,21,28,3,3,12,2,-37);
                }
            }
            case mikey -> horns(0xe0455a);
            case berry_host -> {badge(STEEL,-16,0,5,4);line(INK,-17,0,6,-10,-7,16,1);}
            case nickolas -> {for(int s=-1;s<=1;s+=2)box(0x574d54,s*18,-2,0,3,6,5);}
            case devin_pregame_boot,devin_pregame_couch -> {
                disc(c==Cast.devin_pregame_boot?0xffa832:0x9f2c3c,0,13,0,19,3);
            }
            case dueler_kame_hero -> {
                for(int i=-2;i<=2;i++) thorn(SKY,6*i,15,-5,11*i,29-abs(i)*2,-8,3.5);
            }
            case toaster_sage_toads,toaster_ninja_hero,stealth_lee_clan,berry_ninja -> {
                disc(INK,0,10,0,19,6);box(STEEL,0,10,18,7,3,1);jewel(coat,0,10,19,1.9);
                for(int i=0;i<2;i++) taper(trim,0,10,-16,-24,9+sway*4-7*i,-24,3);
            }
            case toaster_tailed_beast -> {
                for(int i=-3;i<=3;i++) thorn(i%2==0?GOLD:LIGHT,i*5,14,1,i*7,31-abs(i)*3+sway*2,-4,6);
            }
            case toaster_six_paths -> {horns(GOLD);badge(GOLD,0,7,-18,27);}
            case devin_colorado_kid -> {ball(coat,0,16,0,20,9,18);disc(trim,0,12,0,20,5);bead(WHITE,0,26,0,5);}
            case stealth -> {for(int s=-1;s<=1;s+=2){box(coat,s*18,0,0,4,7,5);jewel(SKY,19*s,0,4,3);}}
            default -> {}
        }
    }

    void cracker(double x,double y,double z,double r) {
        push(x,y,z);size(r/20);ball(0xd9802e,0,0,0,20,20,6);
        ball(0xffca5e,0,0,2,18,18,5);
        for(int i=0;i<14;i++){
            bead(0xffb546,0,19,0,3.8);
            if(i%2==0) bead(0xaa5428,0,11,6,1.6);
            roll(360.0/14);
        }
        pop();
    }

    void cloak(int color,double length) {
        for(int i=-2;i<=2;i++) {
            double y=54-length/2, d=12+2*sin(beat+i*.75)+9*strike;
            push(i*7,y,-d);tilt(16+5*sway+12*strike);roll(i*6);
            ball(i%2==0?color:tint(color,.82),0,0,0,8,length*.55,3);
            oval(GOLD,0,-length*.47,0,5,1.6,2,0);
            if(abs(i)==2)line(trim,0,-length*.48,-2,0,length*.45,-2,1.4);
            if(i==0) {
                badge(GOLD,0,3,-4,9);
                jewel(magic,0,3,-5,5);
                for(int s=-1;s<=1;s+=2)thorn(trim,4*s,4,-4,15*s,12,-4,2.6);
            }
            pop();
        }
    }
    void uniform() {
        taper(coat,0,25,0,0,55,0,16);
        ball(coat,0,45,0,17,13,11);
        ball(trim,0,55,0,16,4.5,12);
        disc(INK,0,31,0,15,4);box(GOLD,0,31,15,4,2.8,1.4);
        for(int s=-1;s<=1;s+=2) {
            line(trim,s*12,54,8,0,42,12,1.4);
            ball(trim,s*15,50,0,6,5,8);
        }
        jewel(magic,0,44,12,3);
        switch(c) {
            case aaron -> {
                ball(0xe1ac4c,0,44,-13,18,18,4);badge(RED,0,44,-16,12);
                ball(0xffcd67,0,44,-18,11,11,4);
                for(int s=-1;s<=1;s+=2)line(GOLD,10*s,55,12,s*7,33,12,1.2);
            }
            case toaster_sage_toads,toaster_ninja_hero -> {
                line(0xb52e38,-21,47,-13,21,47,-13,7);
                for(int s=-1;s<=1;s+=2)line(WHITE,16*s,47,-13,22*s,47,-13,7.4);
                box(GOLD,0,47,-20,5,6,1);
            }
            case jacob_ritz_cracker,devin_pregame_boot,devin_pregame_couch -> {
                badge(trim,0,42,-12,8);jewel(magic,0,42,-13,4);
            }
            case nick_cameraman_chronicles -> {
                box(WOOD,0,41,-13,12,11,6);box(INK,0,41,-18,10,8,2);
                badge(SKY,0,42,-20,5);
            }
            default -> {}
        }
        switch(c) {
            case toaster,king_ritz,donovan,toaster_brave_knight,rupert,mikey,berry_ninja,stealth_lee_clan,
                 nickolas,aaron_faithful_wizard,jacob_swashbuckler,yungdueler,toaster_ranger -> {
                cloak(c==Cast.toaster_brave_knight?RED:c==Cast.donovan?0x732963:coat,44);
                for(int s=-1;s<=1;s+=2){
                    ball(c==Cast.mikey?0x5c485c:c==Cast.toaster_brave_knight?STEEL:GOLD,s*17,52,0,8,5.5,10);
                    bead(magic,s*16,51,9,2.5);
                }
                if(c==Cast.toaster||c==Cast.king_ritz||c==Cast.donovan) {
                    for(int i=-3;i<=3;i++)bead(WHITE,i*5,54-4*cos(i*.52),10-abs(i),4.2);
                }
            }
            case berry_host,jewcob_the_celebrant,black_mr_beast -> {
                thorn(WHITE,0,54,10,0,37,14,6);line(trim,0,54,16,0,39,15,2.4);
                for(int s=-1;s<=1;s+=2) for(int j=0;j<3;j++) bead(GOLD,7*s,36+4*j,12,1.2);
            }
            case mikey_bear,berry_camo,nkosi -> {
                for(int s=-2;s<=2;s++)for(int j=0;j<4;j++)
                    box((s+j)%2==0?tint(coat,.6):trim,s*5,35+j*5,12-.6*abs(s),2.3,2,1);
            }
            case dylan,syd,toaster_six_paths -> {
                cloak(coat,50);taper(coat,0,6,0,0,46,0,20);ring(trim,0,8,0,19);
                line(trim,0,43,13,0,9,19,1.4);
            }
            case mr_lean_party_king -> {
                for(int i=0;i<3;i++)badge(WHITE,0,53,11+i,10+i*3);
                jewel(SKY,0,36,16,4);
            }
            case jacob_ark_survivor,jacob_block_survivor,stealth -> {
                box(WOOD,0,43,-12,13,14,6);line(0x704032,-13,54,8,12,31,13,3);
                for(int i=-1;i<=1;i++)box(STEEL,5*i,42-5*i,14,1.6,3,2);
            }
            case toaster_tailed_beast,dueler_kame_hero,toaster_ninja_hero,toaster_sage_toads -> {
                disc(trim,0,31,0,16,6);line(trim,11,54,9,-10,33,12,2);
                for(int i=-1;i<=1;i++)taper(trim,-11,32,-3,-22,22+4*i+4*sway,-17+4*i,2.8);
            }
            default -> { for(int i=0;i<3;i++)bead(trim,0,39-i*3,13,1.2); }
        }
    }
    abstract void hand(int side);
}
