package com.fatgoats.tcg.client.render.summon;

import static java.lang.Math.*;

/** Joint-local costume and portrait parts. Head origin is the middle of the face. */
abstract class Figures extends Portrait {
    Figures(Cast c,Sink sink,boolean small,double t,double attack,double recoil,boolean defense) {
        super(c,sink,small,t,attack,recoil,defense);
    }

    void crown(double y,double r) {
        push(0,y,0);size(r/15);
        disc(GOLD,0,0,0,16,7);ring(LIGHT,0,-3,0,16);
        ring(0xca5c18,0,2,0,16);
        for(int i=0;i<8;i++) {
            thorn(i%2==0?GOLD:LIGHT,0,1,13,0,12+(i%2)*3,17,5.6);
            jewel(i%2==0?RED:SKY,0,1,16.5,2.4);
            bead(LIGHT,0,12+(i%2)*3,17,1.6);turn(45);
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
            ball(0x5a637c,0,1,-2,20,20,18);
            box(0x8497b6,0,0,2,18,16,15);
            box(INK,0,1,16,17,6,3);
            plate(STEEL,0,-7,17,11,12,4,0);
            for(int s=-1;s<=1;s+=2) {
                oval(0xff5729,s*8,1,19,6,2.5,1.2,s*15);
                oval(LIGHT,s*7,1,20,4,1,1,s*15);
                oval(0xd5e7fa,s*8,6,17,11,3,3,s*16);
                for(int i=1;i<=2;i++)line(INK,s*i*3,-6,21,s*i*2.6,-12,20,.9);
                bead(GOLD,18*s,1,9,3);
                for(int i=0;i<3;i++)plate(i==0?GOLD:STEEL,s*(20+i*2),9-i*4,-2,4,12-i,4,s*(205+i*8));
            }
            jewel(GOLD,0,9,19,4);
            for(int i=0;i<5;i++){
                push(0,20,-3);tilt(34+13*i+5*sway);
                lock(i%2==0?0xcf1d42:0xff5333,0,-6,-10,6,17,5,2*sway);pop();
            }
            return;
        }
        if(c==Cast.toaster_paper_bag_vigilante) {
            box(0xcb914c,0,1,0,19,21,16);
            box(0xf4c379,0,18,0,20,3,17);
            box(INK,0,22,0,17,2,15);
            box(0x542837,0,24,0,16,1.8,14);
            for(int j=-3;j<=3;j++){
                line(0x6d4229,j*3,-10,16,j*3+1,-14+abs(j),16,.8);
                plate(0xdba363,j*5,-18,15,3,4,1,0);
            }
            line(WOOD,-15,15,-16,0,-10,-17,1);line(WOOD,15,15,-16,0,-10,-17,1);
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
        if(c==Cast.donovan){push(0,-1,5);size(.92);}
        portrait();
        if(c==Cast.donovan || c==Cast.royal_dickhead) pop();
        if(c==Cast.berry_ninja || c==Cast.stealth_lee_clan) {
            ball(coat,0,-8,8,16,8,10);
            for(int i=-1;i<=1;i++)line(trim,4*i,-6,18,4*i+2,-10,17,1);
        }
        switch (c) {
            case donovan -> crown(22,11);
            case syd -> {
                push(-12,16,-7);roll(12+5*sway);
                bead(hair,0,0,0,11);ring(GOLD,0,2,0,10);
                lock(0x824033,-6,-5,2,6,15,5,-33);pop();
                for(int s=-1;s<=1;s+=2)jewel(GOLD,s*19,-8,3,2.2);
            }
            case cyrus -> {
                for(int i=-1;i<=1;i+=2)for(int j=0;j<3;j++)
                    plate(j==0?0xa3e060:0x478654,i*(17+j*2),7+j*4,4,3.2,8,2,i*147);
            }
            case nick_cameraman_chronicles -> {
                for(int s=-1;s<=1;s+=2)box(INK,s*19,0,0,3,7,6);
                for(int i=-4;i<=4;i++)line(INK,20*sin(i*.35),21*cos(i*.35),0,20*sin((i+1)*.35),21*cos((i+1)*.35),0,2);
            }
            case toaster,king_ritz -> crown(22,17);
            case devin_rat_king -> {
                crown(20,10);
                for(int s=-1;s<=1;s+=2)for(int i=0;i<3;i++)line(STEEL,s*9,-6-i,15,s*24,-4-i*4,13,.5);
            }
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
                if(c==Cast.toaster_sage_toads||c==Cast.toaster_ninja_hero)for(int i=-3;i<=3;i++)
                    lock(i%2==0?hair:tint(hair,1.36),5*i,17-abs(i),2,5,11-abs(i),6,154+i*9);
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

    // The back is in view for most of a duel. Anchor each panel at the
    // shoulder so that the embroidered hem trails the character's movement.
    void cloak(int color,double length) {
        push(0,54,-8);
        for(int i=-2;i<=2;i++){
            push(i*6,0,-4+abs(i));
            tilt(15+6*sin(beat+i*.5)+strike*17);roll(i*9+3*sway);
            double h=length*.5-abs(i)*1.3;
            plate(abs(i)==1?tint(color,.76):color,0,-h,0,10,h+4,3,0);
            plate(trim,0,2-2*h,-1,5,6,2,0);
            if(abs(i)==2)line(trim,4*signum(i),-5,-1,signum(i)*4,-2*h+5,-2,1.3);
            if(i==0){
                plate(INK,0,-16,-3,10,14,2,0);
                badge(trim,0,-14,-5,7);
                jewel(magic,0,-14,-6,4.4);
                for(int s=-1;s<=1;s+=2)thorn(trim,4*s,-13,-5,14*s,-6,-5,2.3);
            }
            pop();
        }
        pop();
    }
    void mantle(int color,int edge) {
        for(int s=-1;s<=1;s+=2){
            push(s*16,51,0);roll(s*23);
            for(int i=0;i<3;i++) {
                double r=8-i*.7;
                ball(i==1?edge:color,0,4-i*3,0,r,4,10-i*.32);
            }
            plate(edge,0,0,8,5,6,2,0);
            jewel(magic,0,1,10,2.45);
            pop();
        }
    }
    void sash(int color,double height) {
        push(0,height,0);scale(1,.94,.76);
        disc(color,0,0,0,15,5);
        ring(tint(color,1.35),0,2,0,15);
        pop();
        box(tint(color,.57),0,height,12,5,3.5,1);
        box(GOLD,0,height,13,4,2.75,1);
        jewel(coat,0,height,14,1.5);
    }
    void lapels(int edge) {
        for(int s=-1;s<=1;s+=2) {
            plate(edge,s*6,46,10,4,12,2,s*34);
            line(tint(edge,1.35),s*12,54,10,s,37,12,.7);
        }
    }
    void ribbons(int color) {
        for(int s=-1;s<=1;s+=2){
            push(s*10,51,-10);tilt(42+12*sway+22*strike);
            roll(s*49+10*sin(beat+s));
            lock(color,0,-13,0,4,18,2,-s*10);
            plate(magic,0,-26,0,2,9,1.4,-s*12);
            pop();
        }
    }
    // A raised emblem on the rear of the jacket, visible from the owner's pad.
    private void insignia() {
        switch(c) {
            case toaster_tailed_beast,toaster_ninja_hero,dueler_kame_hero -> {
                ball(INK,0,42,-11,10,10,2.6);
                badge(trim,0,42,-14,8);
                for(int i=0;i<4;i++){push(0,42,-15);roll(i*90);lock(magic,0,4,0,2.4,4.4,1.4,42);pop();}
            }
            case camila -> {
                for(int s=-1;s<=1;s+=2){
                    oval(trim,s*5,46,-12,4,7,2,-s*35);oval(SKY,s*4,38,-12,3,5,2,s*35);
                }
            }
            case bdlap,nkosi,berry_host,mr_lean_party_king,jewcob_the_celebrant,royal_dickhead -> {
                plate(INK,0,43,-11,10,12,3,0);
                badge(trim,0,44,-14,6);jewel(magic,0,44,-15,3);
            }
            default -> {}
        }
    }
    void uniform() {
        jacket(coat);
        disc(tint(skin,.86),0,56,0,7,10);
        insignia();
        switch(c) {
            case toaster,king_ritz,donovan,devin_rat_king -> {
                boolean frog=c==Cast.donovan,rat=c==Cast.devin_rat_king;
                int gold=rat?0xbd8650:GOLD;
                cloak(frog?0x632358:rat?0x4d3251:0xa01c30,rat?32:43);
                mantle(gold,rat?INK:LIGHT);sash(WOOD,30);
                for(int i=-3;i<=3;i++){
                    double y=54-5*cos(i*.51);
                    bead(rat?0xc3a5a2:WHITE,i*5.1,y,11-abs(i),4.25);
                    if(i%2!=0)bead(INK,i*5.1,y,15-abs(i),1.25);
                }
                for(int s=-1;s<=1;s+=2){
                    plate(tint(coat,.77),s*9,25,9,7,11,2,s*19);
                    line(gold,s*11,47,10,s*3,36,12,1.3);
                    if(frog)plate(0x64cf65,s*9,40,11,3.5,6,1.4,s*35);
                }
                badge(gold,0,43,13,5);jewel(frog?0x63ff9b:rat?GREEN:RED,0,43,14,3);
            }
            case toaster_brave_knight,toaster_ranger,mikey,rupert,stealth -> {
                boolean iron=c==Cast.toaster_brave_knight,ranger=c==Cast.toaster_ranger,storm=c==Cast.stealth;
                int edge=iron?0xc4d4ea:ranger?GOLD:c==Cast.mikey?0x91344a:storm?SKY:0xc48333;
                int metal=iron?0x546586:ranger?RED:storm?0x224cc9:coat;
                if(!storm)cloak(iron?RED:coat,39);
                else {box(0x173065,0,43,-12,12,11,4);ribbons(SKY);}
                mantle(metal,edge);
                for(int i=0;i<3;i++)plate(i==1?edge:metal,0,37+i*5,10+i,12+i,8,3,0);
                for(int s=-1;s<=1;s+=2) {
                    plate(edge,s*9,48,12,5,9,2,s*58);
                    plate(metal,s*13,27,6,6,9,4,s*24);
                    if(c==Cast.rupert)for(int j=0;j<3;j++)
                        plate(j==1?0x669239:0x9bbe47,s*(15+3*j),55-j*2,5,3.3,8,2,-s*(18+j*19));
                }
                sash(INK,30);
                jewel(INK,0,46,15,6);jewel(ranger?WHITE:magic,0,46,17,4.7);
            }
            case yungdueler,yungdueler_new_kid,dylan,syd,aaron_faithful_wizard,nickolas,
                 berry_ninja,stealth_lee_clan,toaster_six_paths -> {
                boolean dark=c==Cast.berry_ninja||c==Cast.stealth_lee_clan;
                boolean longCoat=c==Cast.dylan||c==Cast.syd||c==Cast.toaster_six_paths;
                int lining=dark?RED:c==Cast.syd?0xa24e23:trim;
                cloak(coat,longCoat?44:40);
                for(int s=-1;s<=1;s+=2) {
                    push(s*11,33,2);roll(s*(longCoat?12:24));tilt(9+5*sway+13*strike);
                    double h=longCoat?12.5:10;
                    plate(lining,0,-h,0,10,h+5,6,0);
                    plate(coat,0,-h+1,1,9,h+4,6,0);pop();
                    plate(lining,s*14,53,0,6,12,7,155*s);
                    if(c==Cast.dylan||c==Cast.yungdueler)
                        thorn(coat,13*s,48,0,28*s,63,-1,7);
                }
                if(longCoat){taper(coat,0,9,0,0,39,0,19);ring(lining,0,10,0,18);line(lining,0,33,15,0,11,19,1.5);}
                plate(INK,0,46,10,9,11,2,0);
                lapels(lining);sash(dark?coat:lining,32);
                if(dark){ribbons(lining);ball(coat,0,54,3,17,6,13);}
                if(c==Cast.berry_ninja)for(int i=-1;i<=1;i++)bead(RED,7+3.4*i,37+2*cos(i*2),12,3);
                else if(c==Cast.toaster_six_paths)for(int i=-2;i<=2;i++)bead(INK,5*i,44+abs(i)*2,14,1.9);
                else {badge(GOLD,0,45,14,4);jewel(magic,0,45,15,2.8);}
            }
            case camila -> {
                for(int i=0;i<14;i++){
                    push(0,34,0);turn(i*360./14);tilt(-22-3*sway-9*strike);
                    int col=switch(i%7){case 0->0xfb4071;case 1->0xff842a;case 2->GOLD;case 3->0x60de86;
                        case 4->SKY;case 5->0x6c6bff;default->0xe655e4;};
                    plate(col,0,-6,10,5.2,9,2.8,0);pop();
                }
                for(int s=-1;s<=1;s+=2){
                    oval(trim,4*s,47,13,3,6,2,-s*47);oval(SKY,4*s,42,13,2.6,4,2,s*54);
                }
                jewel(GOLD,0,45,15,2);sash(trim,34);
            }
            case aaron -> {
                ball(0xe1ac4c,0,44,-13,18,18,4);badge(RED,0,44,-16,12);
                ball(0xffcd67,0,44,-18,11,11,4);
                plate(skin,0,44,10,10,13,3,0);
                for(int s=-1;s<=1;s+=2){
                    oval(skin,s*5,48,12,5,4,2,0);
                    line(GOLD,10*s,55,9,s*7,33,12,1.1);
                    for(int i=0;i<3;i++)bead(GOLD,s*10,37+4*i,11,1.2);
                }
                sash(GOLD,32);ribbons(GOLD);
            }
            case berry_host,jewcob_the_celebrant,black_mr_beast -> {
                boolean show=c==Cast.berry_host;
                plate(WHITE,0,46,11,7,12,2,0);lapels(show?0x187aff:trim);
                plate(show?RED:coat,0,46,14,2.9,8,2,0);
                for(int s=-1;s<=1;s+=2)for(int j=0;j<3;j++)bead(GOLD,7*s,33+4*j,11,1.25);
                if(c==Cast.jewcob_the_celebrant)for(int i=-1;i<=1;i++)line(i==0?STEEL:WHITE,-13+i*2,54,8,-13+i*2,28,8,1);
                if(c==Cast.black_mr_beast){
                    badge(GOLD,0,43,-11,10);jewel(trim,0,43,-13,7);
                    for(int s=-1;s<=1;s+=2)for(int j=0;j<3;j++)plate(GOLD,12*s,37+j*4,8,2,4,1,-s*35);
                }
            }
            case mikey_bear,berry_camo,nkosi -> {
                boolean golf=c==Cast.nkosi;
                for(int j=0;j<5;j++)for(int i=-2;i<=2;i++){
                    int col=golf?switch((i+2*j+5)%4){case 0->GOLD;case 1->SKY;case 2->0x904ad8;default->coat;}
                         :(i+j)%2==0?tint(coat,.53):trim;
                    push(i*5,34+j*4.3,11.7-.52*abs(i)-.2*abs(j-3));
                    if(golf)roll(40);box(col,0,0,0,2.35,2.1,1.05);pop();
                }
                if(c==Cast.berry_camo){
                    box(0x59603e,0,43,-11,14,12,7);
                    for(int i=-1;i<=1;i++){box(0x4f5036,9*i,38,13,4,6,2);box(trim,9*i,41,15,4,1,1);}
                }
                if(c==Cast.mikey_bear)box(0x57525c,0,42,12,5,10,2);
                sash(WOOD,30);
            }
            case toaster_tailed_beast,dueler_kame_hero,toaster_ninja_hero,toaster_sage_toads -> {
                if(c==Cast.toaster_sage_toads) {
                    line(0xb52e38,-21,47,-13,21,47,-13,7);
                    for(int s=-1;s<=1;s+=2)line(WHITE,16*s,47,-13,22*s,47,-13,7.4);
                    box(GOLD,0,47,-20,5,6,1);
                }
                sash(trim,31);plate(trim,0,48,11,9,11,2,0);
                line(trim,11,54,9,-10,33,12,2);
                for(int i=-1;i<=1;i++)lock(trim,-16,25+4*i,-7,3,11,3,-39+7*sway);
                if(c==Cast.toaster_tailed_beast) {
                    badge(INK,0,41,14,6);jewel(INK,0,41,14,2.8);
                    for(int i=-2;i<=2;i++)bead(INK,i*5,49+abs(i)*2,13,1.65);
                }
            }
            case jacob_ark_survivor,jacob_block_survivor,nick_cameraman_chronicles,toaster_paper_bag_vigilante -> {
                box(WOOD,0,43,-12,13,14,6);box(0x582e29,0,46,-18,12,6,2);
                for(int s=-1;s<=1;s+=2)box(GOLD,8*s,40,-20,1.8,3,1);
                line(0x573629,-13,54,8,12,31,13,3);
                for(int i=-1;i<=1;i++)box(STEEL,5*i,42-5*i,14,1.6,3,2);
                sash(WOOD,30);
                if(c==Cast.nick_cameraman_chronicles)badge(SKY,0,46,-21,5);
            }
            case jacob_swashbuckler -> {
                cloak(0x322239,39);lapels(0xffc692);sash(WOOD,32);
                for(int i=0;i<4;i++)line(GOLD,-5,36+i*4,13,5,36+i*4,13,1);
            }
            case cyrus -> {
                for(int i=0;i<5;i++)for(int s=-1;s<=1;s+=2)
                    plate(i%2==0?0x52916d:0x89c458,s*(8+i*2.2),49+i*.9,8,4,10,3,-s*(45-i*6));
                line(WOOD,13,52,8,-10,31,12,2.4);jewel(SKY,0,45,12,4);sash(WOOD,30);
            }
            case mr_lean_party_king -> {
                for(int i=0;i<3;i++)badge(WHITE,0,53,11+i,10+i*3);
                jewel(SKY,0,36,16,5);badge(trim,0,36,15,6);
            }
            case royal_dickhead -> {ball(trim,0,49,0,19,10,13);sash(WOOD,30);jewel(GOLD,0,42,13,4);}
            case lord_toaster_bedroom_vigilante -> {lapels(WHITE);sash(GOLD,31);}
            case jacob_ritz_cracker -> {lapels(WHITE);box(GOLD,0,45,12,7,3,2);sash(INK,30);}
            case devin_colorado_kid,devin_pregame_boot,devin_pregame_couch,devin_over_indulged,high_on_stealth -> {
                ball(tint(coat,.69),0,54,0,15,4,12);
                if(c==Cast.devin_colorado_kid) {
                    line(INK,0,53,12,0,26,11,1);
                    for(int j=0;j<4;j++)bead(INK,2,34+j*5,12,1);
                } else if(c==Cast.high_on_stealth){mantle(coat,trim);}
                else {box(tint(coat,1.35),9,43,10,4,4,1);badge(trim,0,44,-12,9);jewel(magic,0,44,-13,5);}
            }
            case yungdoor,fatgoats_brotherhood -> {} // Rendered as a scene.
        }
    }
    abstract void hand(int side);
}
