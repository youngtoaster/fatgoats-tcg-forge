package com.fatgoats.tcg.client.render.summon;

import static java.lang.Math.*;

/** Render poses are derived exclusively from the duel snapshot. No world entities or simulation ticks. */
public final class Summons extends Figures {
    private static final Cast[] TEAM={Cast.berry_host,Cast.mikey,Cast.aaron,Cast.yungdueler,Cast.stealth,Cast.toaster};

    private Summons(Cast cast,Sink sink,boolean small,double t,double attack,double recoil,boolean defense) {
        super(cast,sink,small,t,attack,recoil,defense);
    }
    public static int count(){return Cast.values().length;}
    public static void draw(String id,Sink sink,boolean screen,double t,double spawn,double attack,double recoil,boolean defense) {
        Cast c=Cast.valueOf(id.equals("jacob_the_celebrant")?"jewcob_the_celebrant":id);
        Summons rig=new Summons(c,sink,screen,t,attack,recoil,defense);
        rig.show(ease(spawn),attack);
        rig.balanced();
    }

    private void show(double entry,double attack) {
        double vanish=1-entry, jump=switch(c.move) {
            case SLAM -> wind*16;
            case DASH,FLUTTER -> strike*7;
            case SURGE,DECREE -> 3+2*sway+strike*4;
            default -> 0;
        };
        double height=switch(c) {
            case toaster_sage_toads, toaster_tailed_beast, cyrus, yungdoor, fatgoats_brotherhood -> .0126;
            case dylan,donovan,king_ritz,jacob_swashbuckler,bdlap,toaster_six_paths -> .0135;
            default -> .0144;
        };
        push(0,0,0);size(height);
        if(vanish>0) {
            for(int k=0;k<3;k++) {
                double p=(entry+.28*k)%1;
                ring(k==1?WHITE:magic,0,1+p*45,0,8+24*(1-p));
            }
            for(int i=0;i<9;i++){
                double a=entry*5+i*PI*2/9;
                jewel(i%2==0?magic:WHITE,32*cos(a),5+entry*(42+i*6),32*sin(a),.15+2*vanish);
            }
        }
        push(0,1+jump+sin(PI*entry)*9,0);
        size(.035+.965*entry);
        // The duel scene owns yaw so the miniature emerges facing the player.
        double landing=sin(PI*entry)*vanish;
        scale(1-.22*landing,1+.5*landing,1-.22*landing);
        if(c==Cast.yungdoor) door();
        else if(c==Cast.fatgoats_brotherhood) squad();
        else {
            boolean sitting=switch(c) {
                case mikey_bear,devin_pregame_couch,devin_over_indulged,high_on_stealth,
                     lord_toaster_bedroom_vigilante,devin_rat_king,king_ritz,toaster_sage_toads -> true;
                default -> false;
            };
            scene();
            double y=switch(c) {
                case toaster_sage_toads -> 10;
                case cyrus -> 17;
                case camila -> 10+4*sway+6*strike;
                case mikey_bear,devin_pregame_couch,high_on_stealth,lord_toaster_bedroom_vigilante,devin_rat_king,king_ritz -> -2;
                case devin_over_indulged -> -6;
                default -> 0;
            };
            push(c==Cast.mikey_bear?-15:0,y,0);
            if(c==Cast.mikey_bear || c==Cast.camila || c==Cast.devin_colorado_kid || c==Cast.yungdueler_new_kid) size(.88);
            actor(sitting);
            pop();
        }
        if(attack>0 && attack<1) fx(attack);
        pop();pop();
    }

    private void actor(boolean sitting) {
        double squat=guard*5+wind*4+hit*3;
        double hips=29-squat;
        for(int s=-1;s<=1;s+=2) {
            int pants=switch(c) {
                case mikey_bear,aaron,jacob_block_survivor,toaster_paper_bag_vigilante -> trim;
                case berry_camo,toaster_ranger,dueler_kame_hero,berry_host,jacob_swashbuckler,toaster_ninja_hero -> coat;
                case toaster_tailed_beast -> 0xffb82c;
                case toaster_six_paths -> 0x1b1a22;
                case yungdueler -> 0x1e1d26;
                case yungdueler_new_kid -> 0x262a36;
                case toaster_sage_toads -> 0xee8a3a;
                default -> tint(coat,.61);
            };
            double spread=sitting?12:switch(c.move) {
                case DASH,SWING,PUNCH -> 17;
                case FLUTTER,DECREE,DEAL -> 10;
                default -> 13;
            };
            boolean fly=c==Cast.camila;
            boolean lead=s>0;
            double step=switch(c.move){
                case DASH,THRUST,PUNCH -> 11;
                case CUT,SWING,BOLT -> 8;
                default -> 4;
            };
            double kneeZ=sitting?19:6+guard*6+s*step*.65;
            double kneeY=sitting?26:17-.4*squat;
            double ankleZ=sitting?22:step*s;
            double footY=sitting?12:5;
            if(fly) {
                ankleZ=lead?-16:4;
                footY=lead?16+4*sway:6;
                kneeY=lead?24:19;
                kneeZ=lead?3:10;
            }
            if(c==Cast.toaster_sage_toads){spread=21;footY=22;ankleZ=16;}
            double kneeX=s*(spread-2+guard*2);
            double ankleX=c==Cast.toaster_sage_toads?-s*6:s*(spread+(lead?strike*3:0));
            taper(pants,s*8,hips,0,kneeX,kneeY,kneeZ,8.25);
            bead(pants,kneeX,kneeY,kneeZ,6.4);
            boolean steel=switch(c){
                case toaster_brave_knight,toaster_ranger,mikey,rupert,stealth,stealth_lee_clan -> true;
                default -> false;
            };
            int leather=switch(c){
                case jacob_ark_survivor,cyrus,rupert,donovan,jacob_swashbuckler,aaron,bdlap,yungdueler_new_kid -> 0x6d382b;
                case toaster_brave_knight -> 0x9aa6ba;
                case toaster_ranger -> WHITE;
                case toaster_six_paths,toaster_tailed_beast -> 0xe6a828;
                case toaster_ninja_hero,toaster_sage_toads -> 0x242838;
                case yungdueler -> 0x4d2880;
                default -> 0x30273d;
            };
            if(steel)plate(trim,kneeX,kneeY,kneeZ+5,5,5.8,2.3,-s*8);
            if(c==Cast.toaster_ninja_hero && s==1) box(0x20222a,kneeX+5.5,kneeY+4,kneeZ,3.6,5.2,4.2);
            taper(leather,kneeX,kneeY,kneeZ,ankleX,footY,ankleZ,6);
            push(ankleX,footY,ankleZ);turn(s*16);
            if(fly)tilt(lead?52:24);
            boot(leather);
            box(INK,0,-3.4,2,6.5,1.37,10);
            disc(c==Cast.jacob_swashbuckler?GOLD:trim,0,6,0,6.65,2.7);
            if(steel||fly)plate(steel?trim:magic,0,2,6,4.2,4.8,1.8,0);
            else {
                box(tint(leather,1.4),0,.4,9.3,5,1.7,2.4);
                line(trim,-3,3,6,3,3,6,.9);
            }
            pop();
        }
        push(0,hips+.65*sway+4.2*hit,0);
        double twist=switch(c.move) {
            case SWING,CUT -> 38*wind-48*strike;
            case DASH,THRUST,PUNCH -> 15*wind-23*strike;
            case DEAL -> -18*strike;
            default -> 4*sin(beat*.5);
        };
        double lean=switch(c) {
            case devin_over_indulged -> 23+4*sway;
            case high_on_stealth,lord_toaster_bedroom_vigilante -> -8;
            case stealth,stealth_lee_clan -> 12;
            default -> 0;
        };
        tilt(lean+guard*9+strike*10-wind*6-hit*16);
        if(!sitting)twist+=(1-strike)*switch(c.move){
            case CUT,THRUST,BOLT,DASH -> -17;
            case SWING,PUNCH,FLARE -> 19;
            case DEAL -> -11;
            default -> 0;
        };
        turn(twist);roll(hit*10+1.5*sway+(c==Cast.camila?10:0));
        push(0,-29,0);
        uniform();
        push(0,74+.7*sway,0);
        turn(-twist*.7+5*sin(beat*.6));tilt(-lean*.52-strike*8+hit*10+2*sway);
        if(c==Cast.devin_colorado_kid||c==Cast.yungdueler_new_kid)size(1.25);
        else if(c!=Cast.royal_dickhead && c!=Cast.toaster_paper_bag_vigilante)size(1.07);
        head();pop();
        for(int s=-1;s<=1;s+=2) arm(s);
        pop();pop();
    }

    private void arm(int s) {
        boolean right=s==1;
        double x=s*22,y=31+2*sin(beat+s),z=12;
        if(right) {
            switch(c.move) {
                case PUNCH,THRUST,DASH -> { y+=9+8*strike; z+=24*strike-9*wind;x-=8*strike; }
                case CUT,SWING -> { x+=9*wind-23*strike;y+=6+25*wind+3*strike;z+=19*strike; }
                case SLAM -> {y+=7+34*wind-6*strike;z+=13*strike;}
                case DECREE -> {y+=8+17*strike;z+=6*strike;}
                case FLUTTER -> { x+=8;y+=20+6*sway; }
                case BOLT,FLARE,SURGE,DEAL -> {y+=11+7*strike;z+=17*strike;x-=11*strike;}
            }
        } else if(c.move==Cast.Move.FLARE || c==Cast.nick_cameraman_chronicles) {
            x+=13;z+=8+16*strike;y+=13+6*strike;
        } else if(c.move==Cast.Move.FLUTTER || c.move==Cast.Move.DECREE){
            x-=9;y+=16+3*sway+5*strike;
        } else { y+=6*strike;z-=9*strike; }
        if(c==Cast.devin_pregame_boot && right){y=42+18*wind;z=22;x=19;}
        if(c==Cast.nick_cameraman_chronicles){x=s*12;z=19+4*strike;y=51+6*strike;}
        if(c==Cast.toaster_sage_toads){x=s*5;y=49;z=19;}
        if(c==Cast.toaster_paper_bag_vigilante){x=s*9;y=43+2*sin(beat+s);z=20+4*strike;}
        if(c==Cast.toaster_ninja_hero){x=right?24:-6;y=right?47+4*strike:46;z=right?4+18*strike:20;}
        if(c==Cast.toaster_six_paths){x=right?26:-22;y=right?45+5*strike:41;z=right?18+12*strike:14;}
        if(c==Cast.toaster_tailed_beast){x=right?25:-22;y=right?46+5*strike:45;z=right?14+14*strike:20;}
        if(c==Cast.toaster_ranger){x=right?-22:24;y=right?42:46+5*strike;z=right?4:24+10*strike;}
        if(c==Cast.nkosi){x=14+s*4+6*wind-24*strike;y=37+18*wind+13*strike;z=19;}
        if(c==Cast.berry_host && right){x=15;y=49+strike*6;z=19;}
        if(c==Cast.aaron && right){x+=3;y+=2;z+=3;}
        if(c==Cast.nickolas && right){x=15;y=39;z=16;}
        if(c==Cast.stealth && right){x+=4;z+=5;}
        if(c==Cast.jacob_ark_survivor && right){x=23;y=48;z=14;}
        if(c==Cast.devin_over_indulged){x=16*s;y=32;z=19;}
        if(guard==0){
            double rest=1-max(strike,wind);
            switch(c) {
                case camila -> {x+=s*6*rest;y+=s*12*rest;z+=rest*4;}
                case donovan,toaster,rupert,devin_rat_king,king_ritz,dylan -> {
                    if(right){x+=rest*6;y+=rest*6;}
                    else if(c==Cast.toaster||c==Cast.donovan){x-=rest*4;y+=rest*12;}
                }
                case yungdueler,yungdueler_new_kid -> {x+=s*5*rest;y+=rest*(right?14:4);}
                case aaron -> {y+=rest*(right?10:14);x+=rest*s*4;z+=right?rest*7:0;}
                case mikey,stealth_lee_clan,berry_ninja -> {x+=s*8*rest;y+=rest*(right?7:10);}
                case black_mr_beast -> {x+=s*7*rest;y+=rest*(right?14:10);}
                case mikey_bear -> {if(right){x+=rest*6;y+=rest*21;z-=rest*12;}}
                case devin_pregame_couch,high_on_stealth,lord_toaster_bedroom_vigilante -> {
                    if(!right){x-=rest*10;y+=rest*10;z-=rest*11;}
                }
                case jacob_ritz_cracker -> {if(!right){x-=rest*9;y+=rest*24;}}
                case cyrus -> {if(!right){x-=rest*8;y+=rest*9;}}
                case mr_lean_party_king -> {x+=s*7*rest;y+=rest*(right?9:3);}
                case toaster_tailed_beast -> {x+=s*10*rest;y+=12*rest;}
                case nick_cameraman_chronicles -> {y-=rest*6;}
                default -> {}
            }
        }
        if(guard>0){x=right?24:-8;y=right?35:51;z=right?15:21;}
        double ex=s*23+(x-s*22)*.28,ey=(y+49)*.5-5,ez=z*.45-3;
        boolean bare=switch(c) {
            case aaron,nkosi,bdlap,devin_pregame_boot,devin_pregame_couch,high_on_stealth,jacob_ark_survivor,
                 toaster_paper_bag_vigilante -> true;
            default -> false;
        };
        boolean armor=switch(c){
            case mikey,stealth,toaster_brave_knight,toaster_ranger,rupert,jacob_swashbuckler,berry_camo,berry_ninja -> true;
            default -> false;
        };
        int cuff=armor?tint(coat,.69):bare?skin:coat;
        taper(coat,s*15,50,0,ex,ey,ez,7.5);bead(cuff,ex,ey,ez,5.4);
        taper(cuff,ex,ey,ez,x,y,z,6);
        line(trim,ex*.29+x*.71,ey*.29+y*.71,ez*.29+z*.71,x,y,z,5.45);
        if(armor){
            plate(trim,(ex+x)*.5,(ey+y)*.5,(ez+z)*.5+4,5,7,2,s*16);
            jewel(magic,ex,ey,ez+5,2);
        }
        push(x,y,z);
        int glove=armor?c==Cast.toaster_ranger?WHITE:0x3f3041:skin;
        box(glove,0,0,0,4.85,4.8,4.5);
        oval(tint(glove,1.14),-s*3,2,3,2.3,3.2,2,-s*30);
        for(int k=-1;k<=1;k++)box(k==0?glove:tint(glove,.93),s*.8,2.4*k-.5,3.5,3.4,1.36,1.45);
        if(guard>0)roll(-s*15);
        hand(s);pop();
    }

    private void staff(int color,int gem) {
        roll(-13+14*wind);tilt(9+32*strike);
        int shaft=c==Cast.rupert?WOOD:c==Cast.dylan?0x45257f:c==Cast.devin_rat_king?0x613c32:color;
        line(shaft,0,-29,0,0,36,0,2.25);
        for(int y=-24;y<32;y+=13)disc(color,0,y,0,2.9,2.2);
        jewel(gem,0,-29,0,2.6);
        push(0,40+sway,0);
        switch(c){
            case donovan -> {
                badge(GOLD,0,0,0,10);ball(0x58cc63,0,1,0,8,6,6);
                ball(0xb2ff8d,0,-1,3,7,3.8,4);
                for(int s=-1;s<=1;s+=2){bead(GREEN,s*5,5,1,4);bead(WHITE,s*5,6,4,3);bead(INK,s*5,6,6,1.8);}
                crown(10,4);
            }
            case rupert -> {
                ball(0xca813e,0,1,0,7,10,7);
                disc(WOOD,0,6,0,8,5);lock(GREEN,4,11,0,5,8,3,-45);
                for(int s=-1;s<=1;s+=2)plate(0x93c64c,s*7,-3,0,4,10,2,-s*52);
            }
            case king_ritz -> {cracker(0,1,0,10);crown(11,5);}
            case dylan -> {
                badge(color,0,3,0,12);badge(VIOLET,0,3,0,9);jewel(0x50f6ba,0,3,0,5);
                for(int i=0;i<3;i++){plate(trim,0,14,0,4,8,2,169);roll(120);}
            }
            case devin_rat_king -> {
                ball(STEEL,0,3,0,9,8,7);
                for(int s=-1;s<=1;s+=2){bead(STEEL,s*7,8,0,4);bead(GREEN,s*4,4,6,2);}
                plate(WHITE,0,-2,5,6,6,4,0);bead(INK,0,-2,9,2);
            }
            case toaster -> {
                badge(GOLD,0,0,0,10);plate(LIGHT,0,1,1,7,9,4,0);
                for(int s=-1;s<=1;s+=2){
                    thorn(GOLD,s*4,6,0,s*10,14,-3,3);
                    lock(GOLD,s*8,-3,0,4,8,2,s*47);
                }
                jewel(RED,0,1,5,3);
            }
            default -> {badge(INK,0,1,0,10);jewel(gem,0,1,0,5);}
        }
        pop();
    }
    private void sword(int blade,double length,double breadth) {
        tilt(14-41*wind+79*strike);roll(-24+strike*46);
        line(INK,0,-10,0,0,9,0,2.4);jewel(GOLD,0,-10,0,2.75);
        line(GOLD,-9,6,0,9,6,0,2.2);jewel(magic,0,6,2,3);
        if(c==Cast.jacob_swashbuckler)badge(GOLD,5,1,0,8);
        else if(c==Cast.mikey||c==Cast.toaster_brave_knight||c==Cast.toaster_ranger)
            for(int i=-1;i<=1;i+=2)thorn(GOLD,i*6,6,0,i*13,14,0,2.8);
        push(0,7+length*.49,0);roll(180);
        plate(tint(blade,.63),0,0,0,2.8*breadth,length*.56,2.4,0);
        plate(blade,0,0,1,2.45*breadth,length*.54,2,0);
        plate(WHITE,.63*breadth,0,2.7,.57*breadth,length*.46,1,0);pop();
    }
    private void cards(int color) {
        for(int i=-1;i<=1;i++){
            push(i*5,6,2);roll(-i*18);
            box(GOLD,0,0,0,4.4,6,.8);box(color,0,0,.8,3.7,5.3,.5);jewel(WHITE,0,0,1.4,1.9);
            pop();
        }
    }
    private void cup(int color) {
        taper(color,0,11,0,0,-2,0,6.5);
        disc(0x4b292b,0,11,0,5.6,1);ring(WHITE,0,11.4,0,6.1);
        if(c==Cast.syd) {
            badge(GOLD,6,6,0,3.5);
            for(int i=0;i<5;i++)ball(0xffe1b5,2*sin(beat+i),14+i*3,0,1,2,1);
        }
    }

    @Override void hand(int side) {
        if(side<0){
            switch(c) {
                case yungdueler -> {
                    // Ornate purple-and-gold Yu-Gi-Oh! Duel Disk with glowing crystal hub & cards.
                    roll(18);
                    box(0x2d184d,0,4,5,21,5.5,3.2);
                    line(0xf2be38,-21,4,8.2,21,4,8.2,1.15);
                    box(0x4d2880,9,6,6.6,9,7,3.4);
                    bead(0xc858ff,9,6,10.2,4.4);
                    bead(0xf7caff,9,6.8,12.2,1.8);
                    for(int i=-2;i<=2;i++){
                        box(0xf2be38,i*7-4,4,8.5,3.2,4.4,.9);
                        box(i%2==0?0x763ec8:0x2d4e8c,i*7-4,4,9.3,2.5,3.6,.7);
                    }
                }
                case yungdueler_new_kid -> {
                    // Chunky silver-and-red mechanical Duel Disk with glowing sky-blue cards!
                    roll(18);
                    box(0x9ca6b4,0,4,5,21,6.2,3.6);
                    line(0x636c7a,-21,1,8.2,21,1,8.2,1.1);
                    disc(0xd42c34,9,6,6.8,8.5,4.2);
                    bead(0x42b4ff,9,6,9.5,3.8);
                    for(int i=-2;i<=2;i++){
                        box(WHITE,i*7-4,4,8.8,3.2,4.6,.9);
                        box(0x2c82d4,i*7-4,4,9.6,2.5,3.8,.7);
                    }
                }
                case toaster_brave_knight -> {
                    // Bare clenched chrome gauntlet fist (shield emblem lives on his chest!).
                }
                case toaster_six_paths -> {
                    // Long diagonal black shakujo staff.
                    roll(-28);tilt(18+24*strike);
                    line(0x1f1e26,0,-34,0,0,42,0,2.35);
                    disc(0x3a3846,0,34,0,3.2,2.2);
                    disc(0x3a3846,0,-26,0,3.2,2.2);
                }
                case rupert,berry_camo -> {
                    ball(INK,0,1,5,13,17,4);ball(coat,0,1,7,12,16,4);
                    badge(GOLD,0,1,11,9);jewel(magic,0,1,12,5);
                }
                case black_mr_beast -> {box(RED,0,3,4,10,9,7);box(GOLD,0,3,4,2,10,8);box(GOLD,0,4,4,11,2,8);}
                case mr_lean_party_king -> cup(WHITE);
                case king_ritz -> cracker(0,1,4,11);
                case aaron_faithful_wizard,dylan -> {box(0x852646,0,4,6,9,12,3);box(GOLD,0,4,9,8,11,1);box(coat,0,4,10,7,10,1);jewel(trim,0,4,11,4);}
                case cyrus -> {
                    for(int i=-2;i<=2;i++)line(LIGHT,i*4,0,6,i*4,20,6,.7);
                    for(int i=-1;i<=1;i+=2){
                        oval(GOLD,10*i,7,5,3,12,3,i*18);
                        lock(GOLD,13*i,17,5,4,8,3,i*30);jewel(SKY,i*13,23,5,2.8);
                    }
                    line(GOLD,-12,19,5,12,19,5,1.8);
                    ball(WOOD,0,0,5,11,5,5);jewel(SKY,0,0,10,3);
                }
                case mikey -> sword(RED,20,1.3);
                case jacob_ark_survivor -> {tilt(52);line(WOOD,0,-9,0,0,39,0,1.6);thorn(STEEL,0,39,0,0,51,0,4);}
                case devin_rat_king -> {box(0xffcc44,0,3,5,7,4,4);bead(WOOD,2,4,9,1.6);}
            case jewcob_the_celebrant -> {line(GOLD,0,-5,2,0,12,2,1);ball(GOLD,0,12,2,6,5,6);}
            case darren_dapper_tycoon -> {
                line(0x6a4324,0,-8,2,0,28,2,1.8);
                jewel(GOLD,0,28,2,3.2);
            }
            default -> {}
            }
            return;
        }
        switch(c) {
            case donovan,toaster,rupert,king_ritz,dylan,devin_rat_king -> staff(GOLD,magic);
            case mikey,berry_ninja -> sword(c==Cast.mikey?0xe46070:STEEL,40,1.45);
            case bdlap,jacob_swashbuckler -> sword(WHITE,46,1.4);
            case toaster_brave_knight -> {
                // Iconic blazing molten-orange flame sword!
                tilt(22-34*wind+70*strike);roll(-34+strike*48);
                line(0x5c361c,0,-11,0,0,8,0,2.4);
                jewel(GOLD,0,-11,0,2.9);
                line(0xf0b828,-11,7,0,11,7,0,2.6);
                for(int s=-1;s<=1;s+=2) thorn(0xf0b828,s*6,7,0,s*14,13,0,2.7);
                push(0,8,0);
                thorn(0xff4e06,0,0,0,0,54,0,7.2);
                thorn(0xff8e14,0,2,1.2,0,49,1.2,5.2);
                thorn(0xffdf48,0,4,2.2,0,42,2.2,3.1);
                for(int i=0;i<6;i++) {
                    double fy=9+i*6.5,fl=(i%2==0?1:-1);
                    lock(i%2==0?0xff660c:0xffae1c,fl*(5.0-i*.42),fy,0,3.4,9.2-i*.5,2.6,fl*(-28-10*sin(t*7+i)));
                }
                pop();
            }
            case toaster_ranger -> {}
            case toaster_six_paths -> {
                bead(0x1655c8,0,2,10,7.2+strike*3);
                bead(0xffe066,0,2,11.5,3.8+strike*1.5);
                push(0,2,10);roll(t*130);
                for(int i=0;i<4;i++) {
                    oval(i%2==0?0x5be3ff:WHITE,6.8,0,1.2,3.4,1.3,1.2,25);
                    roll(90);
                }
                pop();
            }
            case toaster_tailed_beast -> {
                bead(0x461c80,0,2,10,7.8+strike*3);
                bead(0xffde66,0,2,11.2,3.6+strike*1.5);
                push(0,2,10);roll(t*140);
                for(int i=0;i<4;i++) {
                    oval(i%2==0?0xaa55ff:0xff9a28,7.4,0,1.2,4.0,1.4,1.2,30);
                    roll(90);
                }
                pop();
            }
            case yungdueler,yungdueler_new_kid -> {
                push(0,6.5,2.5);roll(-14);
                box(0xf2be38,0,0,0,4.6,6.4,.9);
                box(0x523118,0,0,.7,3.9,5.6,.5);
                box(0x28170c,0,0,1.1,2.8,3.8,.4);
                pop();
            }
            case black_mr_beast -> cards(GREEN);
            case aaron -> {
                double r=12+strike*6;bead(0x351524,0,0,2,r);
                for(int i=-1;i<=1;i++){
                    ball(RED,i*r*.55,r*.34,r*.61,r*.32,r*.56,r*.38);
                    ball(0x31162d,i*r*.55,r*.34,r*.7,r*.26,r*.46,r*.35);
                    bead(0xff6c67,i*r*.55,r*.52,r,1.4);
                }
                oval(RED,-r*.63,-r*.2,r*.62,r*.38,r*.48,r*.31,30);
            }
            case stealth,nickolas,berry_camo -> {
                turn(42*(1-strike));tilt(6-15*strike);box(INK,0,5,6,4,4,15);
                line(STEEL,0,6,16,0,6,30,2);box(0x5b6881,0,10,7,2.5,2.5,6);bead(magic,0,10,13,2);
                if(c==Cast.nickolas){oval(WOOD,0,7,20,17,2,3,0);thorn(WHITE,0,6,29,0,6,35,2.6);}
            }
            case camila -> {
                for(int i=0;i<5;i++){jewel(i%2==0?GOLD:WHITE,8+i*2,1+4*i,0,1.35+.42*sin(beat+i));}
            }
            case cyrus,aaron_faithful_wizard -> {
                tilt(15+38*strike);roll(-24);line(c==Cast.cyrus?GOLD:WOOD,0,0,0,0,31,0,1.5);
                jewel(magic,0,32,0,4+strike*2);
                if(c==Cast.cyrus)for(int i=-1;i<=1;i++)thorn(SKY,i*4,27,0,i*6,40,0,2.6);
            }
            case syd,mr_lean_party_king,devin_pregame_couch -> cup(c==Cast.syd?0xf4bb79:WHITE);
            case nkosi -> {
                roll(guard>0?35:28+110*wind-146*strike);tilt(guard>0?88:154-64*wind-87*strike);
                line(STEEL,0,-6,0,0,38,0,1.4);box(INK,-4,38,0,6,3,4);
            }
            case berry_host -> {roll(21);line(INK,0,-6,0,0,12,0,2.5);bead(STEEL,0,14,0,5);ring(SKY,0,12,0,4.8);}
            case toaster_ninja_hero -> {
                bead(0x22b8ff,0,1,9,7.0+strike*3.5);
                bead(0xd4f8ff,0,1,11.2,3.8+strike*1.5);
                push(0,1,9);roll(t*160);
                for(int i=0;i<4;i++) {
                    oval(i%2==0?0x66e6ff:WHITE,6.8,0,1.4,3.8,1.3,1.2,28);
                    roll(90);
                }
                pop();
            }
            case dueler_kame_hero -> {bead(SKY,0,0,8,7+strike*4);push(0,0,8);roll(beat*60);ring(WHITE,0,0,0,10);pop();}
            case jacob_block_survivor -> {
                roll(-23);tilt(25+83*strike-44*wind);
                for(int i=0;i<=8;i++)box(i<3?WOOD:SKY,0,i*4,0,3,2.2,2);
                box(GOLD,0,9,0,8,2,2.6);
            }
            case high_on_stealth,stealth_lee_clan -> {
                push(0,5,6);roll(t*95);
                for(int i=0;i<4;i++){thorn(STEEL,0,3,0,3,13,0,3);roll(90);}badge(INK,0,0,0,3);pop();
            }
            case jacob_ark_survivor -> {tilt(72);line(GOLD,0,-8,0,0,13,0,5);line(INK,0,11,0,0,18,0,6);disc(SKY,0,18,0,5,1);}
            case jacob_ritz_cracker -> cracker(0,4,5,9);
            case lord_toaster_bedroom_vigilante -> {line(WHITE,0,-4,1,0,8,1,1);thorn(0xf58fb7,0,15,1,0,7,1,8);bead(GREEN,4,16,1,2);}
            case devin_pregame_boot -> {
                tilt(-20*wind);box(0xdbc69a,0,5,4,8,16,8);box(0xf6b94e,0,-6,10,9,8,16);
                box(WHITE,0,-13,10,9,2,17);disc(WHITE,0,21,4,9,2);
                for(int i=-1;i<=1;i++)bead(WHITE,i*5,23,4,5);
            }
            case nick_cameraman_chronicles -> {
                box(INK,-12,0,4,15,9,6);box(STEEL,-12,9,4,5,3,4);
                line(0x48567b,-12,0,8,-12,0,19,8);line(INK,-12,0,19,-12,0,21,7);
                bead(0x44caff,-12,0,21,4);bead(WHITE,-14,2,24,1.6);
                box(RED,-2,4,10,2,1,1);
            }
            case jewcob_the_celebrant -> {
                line(GOLD,0,0,2,0,19,2,1.7);
                for(int i=-2;i<=2;i++){line(GOLD,0,9,2,i*5,15,2,1.1);line(GOLD,i*5,15,2,i*5,20,2,1);jewel(LIGHT,i*5,22,2,1.8);}
            }
            case devin_colorado_kid -> {box(INK,-9,3,5,12,5,4);bead(RED,-3,4,9,2);box(WHITE,-15,4,9,3,1,1);box(WHITE,-15,4,9,1,3,1);}
            case toaster_paper_bag_vigilante,mikey_bear,devin_over_indulged,toaster_sage_toads,
                 yungdoor,fatgoats_brotherhood -> {} // Two-handed and scenic poses.
            case darren_holiday_cheerlord -> {
                box(0xd8a03a,0,4,4,6,14,5);
                disc(0xf0d48a,0,12,4,4,2);
                bead(0xffe7a0,0,8,7,2.2);
            }
            case darren_culinary_master -> {
                line(WOOD,0,-6,2,0,22,2,1.7);
                oval(WOOD,0,24,2,5,7,2,0);
            }
            case darren_dapper_tycoon -> {
                disc(GOLD,0,2,4,4,1.4);
                line(GOLD,0,2,4,0,8,4,0.8);
            }
        }
    }

    // Two tiny winged companions from Camila's illustration. Keep their
    // movement in the local frame of the fighter when she turns.
    private void familiar(int s) {
        boolean cat=s<0;
        int fur=cat?0x332640:0xf6ad4a;
        push(s*(38+3*sin(beat+s)),24+5*sin(beat+s*2)+strike*8,14+3*cos(beat));
        turn(-s*21+sin(beat)*8);roll(s*10);
        for(int j=-1;j<=1;j+=2) {
            push(5*j,1,-3);turn(j*(22+26*sin(t*9+s)));
            plate(cat?VIOLET:0xff5587,j*5,5,0,5,10,2,-j*44);
            plate(cat?SKY:GOLD,j*4,4,1,3,8,1.6,-j*44);pop();
            oval(fur,5*j,-6,4,2.7,4,2.4,j*21);
        }
        ball(fur,0,-2,0,7,7,8);
        disc(cat?RED:SKY,0,1,0,7.6,2.7);bead(GOLD,0,1,8,1.9);
        ball(fur,0,7,3,9,8,7.5);
        for(int j=-1;j<=1;j+=2) {
            if(cat)thorn(fur,5*j,11,3,9*j,19,3,4.1);
            else oval(0x934b26,j*8,7,2,4,8,5,j*26);
            bead(cat?GOLD:INK,j*3.6,8,9.5,2.35);
            bead(WHITE,j*3.6-.65,9,11.2,.83);
        }
        ball(cat?0x9e7e9e:0xffddae,0,4,10,4,2.6,2.1);bead(INK,0,5,12,1.5);pop();
    }

    // Scene pieces stay with their card rather than rotating with the torso.
    private void scenery() {
        switch(c) {
            case mikey -> {
                for(int s=-1;s<=1;s+=2){
                    push(s*28,67+3*sway,-18);turn(-18*s);
                    for(int j=-1;j<=1;j+=2){
                        lock(0x48203a,j*9,5,0,5,13,5,j*163);
                        oval(0xff2446,j*5,1,8,3.5,1.3,1,j*20);
                    }
                    plate(0x261827,0,0,0,13,13,8,0);
                    pop();
                }
            }
            case jacob_ark_survivor -> {
                for(int s=-1;s<=1;s+=2) {
                    oval(0x546f4d,-30+s*6,11,9,4.5,8,4,s*18);
                    box(0xcba561,-30+s*6,4,12,4,2,6);
                }
            }
            case devin_over_indulged -> {
                push(0,95+2*sway,0);tilt(9);roll(7);ring(GOLD,0,0,0,23);
                for(int i=0;i<5;i++){jewel(LIGHT,0,0,23,3);turn(72);}pop();
                for(int i=0;i<3;i++){
                    push(31+sin(beat+i*2)*4,8+6*i,-3);roll(-i*13);
                    disc(WHITE,0,0,0,5,12);disc(0x72b3ed,0,0,0,5.2,7);pop();
                }
            }
            case jacob_block_survivor -> {
                for(int i=0;i<5;i++) {
                    push(34,42+i*4,-15);turn(20*beat);
                    box(i==4?0xff8c29:WOOD,0,0,0,2.2,2.2,2.2);pop();
                }
                for(int i=0;i<6;i++)box(i%2==0?GOLD:LIGHT,34+3*sin(beat+i*2),65+(i*3+t*11)%18,-15,1.8,1.8,1.8);
            }
            case toaster_tailed_beast -> {
                // Towering blazing orange Nine-Tailed Fox (Kurama) spirit head & flame cocoon!
                push(21,82,-7);turn(-16+4*sway);
                ball(0xff6b0c,0,0,0,20,18,19);
                ball(0xff9b1c,0,-2,16,10.5,7.8,13);
                ball(0xff6b0c,0,-9,13,8.8,3.6,10.5);
                for(int s=-1;s<=1;s+=2) thorn(WHITE,s*5,-6.5,20,s*5,-11.5,20,1.9);
                for(int s=-1;s<=1;s+=2) {
                    oval(0x1f0a06,s*9.5,4.2,15.5,5.8,2.8,1.9,s*-28);
                    oval(0xffe848,s*9.5,4.2,17.0,4.2,1.8,1.3,s*-28);
                    thorn(0xff6a0c,s*11,10,-4,s*23,37,-10,8.2);
                    thorn(0xffc938,s*11,11,-2,s*21,32,-8,4.8);
                }
                pop();
                for(int i=-5;i<=5;i++) {
                    double fx=i*8.5,h=26+16*cos(i*.34)+6*sin(t*6+i);
                    push(fx,4+h*1.05,-20+abs(i)*1.3);
                    roll(i*-9+3*sway);
                    lock(i%2==0?0xff6a0c:0xffa01a,0,0,0,9.5,h,6,0);
                    lock(0xffe04e,0,-3,3,5.2,h*.62,3.4,0);
                    pop();
                }
            }
            case toaster_sage_toads -> {
                for(int i=0;i<4;i++) {
                    double a=t*1.6+i*PI/2;
                    bead(0xffc838,34*cos(a),54+8*sin(2*a),16*sin(a),1.8);
                }
            }
            case yungdueler -> {
                for(int i=0;i<4;i++) {
                    double a=beat*.9+i*PI/2;
                    jewel(i%2==0?0xb858ff:0xf2be38,36*cos(a),56+10*sin(2*a),14*sin(a),1.5);
                }
            }
            case dylan,syd,aaron_faithful_wizard -> {
                int ink=c==Cast.syd?GOLD:magic;
                push(0,61,-27);tilt(90);turn(beat*8);
                ring(ink,0,0,0,41);
                for(int i=0;i<12;i++){
                    if(i%3==0)jewel(ink,0,0,41,3);
                    else line(i%2==0?LIGHT:ink,0,0,36,0,0,40,.9);
                    turn(30);
                }
                pop();
                if(c==Cast.yungdueler)for(int i=0;i<3;i++){
                    double a=beat*.72+i*PI*2/3;
                    push(39*cos(a),63+25*sin(a),-7);roll(a/RAD);turn(17*sway);
                    box(GOLD,0,0,0,5,7,.9);box(coat,0,0,1,4,6,.5);jewel(VIOLET,0,0,2,2.5);pop();
                }
                if(c==Cast.syd)for(int i=0;i<2;i++){
                    push(5*sin(t*2+i)-34,62+11*i+4*sway,9);roll(-30-i*7);
                    ball(WOOD,0,0,0,4,6,3);line(GOLD,0,-5,2,0,5,2,.7);pop();
                }
            }
            case nick_cameraman_chronicles -> {
                for(int s=-1;s<=1;s+=2)for(int i=-1;i<=1;i+=2){
                    int led=i==1&&s<0?RED:WHITE;
                    line(led,s*36,62+i*23,-16,s*25,62+i*23,-16,1.6);
                    line(led,s*36,62+i*23,-16,s*36,62+i*12,-16,1.6);
                }
                bead(sway>0?RED:0x8c2638,-28,77,-16,3);
            }
            case devin_pregame_boot -> {
                push(-32,17,-4);roll(9);taper(0x428356,0,-12,0,0,8,0,6);
                disc(0x428356,0,10,0,3.2,10);disc(WHITE,0,0,0,5.3,8);jewel(GOLD,0,0,5,2);pop();
            }
            case devin_pregame_couch,mikey_bear,high_on_stealth,lord_toaster_bedroom_vigilante,
                 king_ritz,devin_rat_king -> {
                boolean regal=c==Cast.king_ritz||c==Cast.devin_rat_king;
                for(int s=-1;s<=1;s+=2) {
                    box(WOOD,s*33,5,14,6,4,6);
                    if(regal){
                        for(int i=0;i<3;i++)plate(i%2==0?GOLD:LIGHT,s*(28+6*i),74-i*9,-14,6,22,4,s*(194+7*i));
                        badge(GOLD,s*37,23,21,6);
                        jewel(magic,s*37,23,22,4);
                    } else {
                        for(int j=0;j<3;j++)bead(0xde9348,s*37,15+6*j,21,1.3);
                    }
                }
                if(c==Cast.high_on_stealth||c==Cast.devin_pregame_couch||c==Cast.mikey_bear) {
                    int piping=c==Cast.mikey_bear?0xb3ceec:0xd88b56;
                    for(int s=-1;s<=1;s+=2) {
                        line(piping,s*34,15,-24,s*34,51,-24,1.35);
                        for(int i=0;i<3;i++)bead(GOLD,22*s,20+11*i,-24,1.5);
                    }
                    badge(piping,0,30,-24,11);jewel(magic,0,30,-26,6);
                }
                if(c==Cast.mikey_bear) {
                    for(int s=-1;s<=1;s+=2)oval(RED,21+s*5,42,17,5,3,3,-s*13);
                    bead(GOLD,21,42,19,2.5);
                }
            }
            case jewcob_the_celebrant -> {
                push(0,67,-24);badge(GOLD,0,0,0,36);
                for(int j=0;j<6;j++){line(LIGHT,-28,16,0,28,16,0,1.25);roll(60);}pop();
            }
            case royal_dickhead -> {
                cloak(0x934653,40);
                for(int s=-1;s<=1;s+=2)plate(GOLD,17*s,51,0,8,7,8,s*36);
            }
            case dueler_kame_hero,toaster_ninja_hero -> {
                for(int i=0;i<7;i++){
                    double a=i*PI*2/7+beat;
                    jewel(i%2==0?WHITE:SKY,34*cos(a),44+13*sin(a*2),20*sin(a),1.4+.4*cos(a));
                }
            }
            default -> {}
        }
    }

    private void scene() {
        scenery();
        switch(c) {
            case mikey_bear,devin_pregame_couch,high_on_stealth,lord_toaster_bedroom_vigilante,devin_rat_king,king_ritz -> {
                boolean royal=c==Cast.king_ritz||c==Cast.devin_rat_king;
                int fabric=royal?coat:c==Cast.mikey_bear?0x496787:c==Cast.lord_toaster_bedroom_vigilante?INK:0x964f3c;
                box(tint(fabric,.64),0,9,0,41,8,20);
                box(fabric,0,16,1,38,6,21);
                box(fabric,0,royal?46:32,-15,40,royal?44:26,8);
                for(int k=-2;k<=2;k++) {
                    line(tint(fabric,1.26),k*14,8,-23,k*14,royal?82:53,-23,1.6);
                    if(royal)jewel(GOLD,k*14,73-abs(k)*9,-24,4);
                    else bead(tint(fabric,.64),k*14,36,-23,2);
                }
                if(royal){badge(GOLD,0,36,-24,16);jewel(magic,0,36,-25,9);}
                for(int s=-1;s<=1;s+=2) {
                    box(royal?GOLD:fabric,s*37,22,0,6,11,21);
                    if(royal) {
                        line(GOLD,37*s,8,-12,37*s,92,-12,4);
                        jewel(magic,37*s,94,-12,6);
                    }
                    if(c==Cast.devin_rat_king) {
                        push(s*33,9,21);turn(20*s+12*sway);
                        ball(trim,0,0,0,7,6,10);bead(trim,0,3,8,6);
                        bead(0xf480a5,0,2,14,2);
                        for(int i=-1;i<=1;i+=2){bead(0xeb9baf,i*5,7,8,3);bead(INK,i*2,4,13,1.2);}pop();
                    }
                }
                if(c==Cast.mikey_bear) {
                    push(21,22,5);roll(6*sway);size(.93);
                    int fur=0xb6793e;
                    ball(fur,0,15,0,15,18,12);
                    for(int s=-1;s<=1;s+=2) {
                        bead(fur,12*s,44,0,6);bead(WOOD,12*s,44,3,3);
                        ball(fur,s*11,6,9,7,6,8);
                        oval(fur,s*15,19+strike*6,2,5,12,6,s*(17+strike*90));
                    }
                    ball(0xc78c52,0,34,1,16,14,13);
                    for(int s=-1;s<=1;s+=2)bead(INK,s*6,36,13,2.2);
                    ball(0xffda9e,0,30,14,7,5,4);bead(INK,0,32,17,2.7);pop();
                } else if(c==Cast.lord_toaster_bedroom_vigilante) {
                    box(WHITE,0,20,25,32,10,12);
                    for(int i=-3;i<=3;i++)oval(INK,9*i,20,37,2,11,1,(i%2==0?21:-26));
                    crown(88,14);
                } else if(c==Cast.high_on_stealth) {
                    for(int i=0;i<6;i++)oval(0x8df4af,26+6*sin(beat+i),37+8*i,12,1.5,5,2,42*cos(i+beat));
                } else if(c==Cast.devin_pregame_couch) {
                    box(0xffc667,-30,41,2,12,12,6);box(RED,-30,41,9,9,9,1);
                    jewel(GOLD,-30,41,10,6);
                }
            }
            case camila -> {
                for(int s=-1;s<=1;s+=2) {
                    familiar(s);
                    push(s*6,61+4*sway,-10);turn(s*(19+24*sin(t*6)+27*guard));
                    for(int k=0;k<2;k++) {
                        push(s*(k==0?26:22),k==0?17:-6,0);roll(s*(k==0?-43:57));
                        ball(INK,0,0,0,16,32,3.5);
                        for(int j=0;j<4;j++) {
                            int color=switch(j){case 0->0xff5e8d;case 1->GOLD;case 2->0x54e5bc;default->0x49a5ff;};
                            for(int f=-1;f<=1;f+=2)ball(color,0,-j*3,f*(1.5+.66*j),13-2*j,27-5*j,1.7);
                        }
                        for(int j=-2;j<=2;j++)for(int f=-1;f<=1;f+=2)
                            bead(j%2==0?WHITE:LIGHT,j*5,26-abs(j)*3,2.7*f,1.45);
                        pop();
                    }
                    pop();
                }
            }
            case toaster_tailed_beast -> {
                // Additional sweeping flame aura tails flanking his sides.
                for(int s=-1;s<=1;s+=2)for(int i=0;i<3;i++) {
                    push(s*(25+i*7),24+i*9,-10);
                    roll(s*(-20-i*14)+3*sway);
                    lock(i%2==0?0xff6a0c:0xffa61a,0,0,0,6.8,19+i*3,4.2,0);
                    lock(0xffe35c,0,-2,2,3.6,12+i*2,2.4,0);
                    pop();
                }
            }
            case toaster_sage_toads -> {
                // HUGE grumpy olive-green & tan Giant Toad base!
                ball(0x4d7330,0,16,-2,43,18,32);
                ball(0x668e3f,0,22,2,38,12,26);
                ball(0xc9a85c,0,9,17,32,10,18);
                // Dappled mossy brow spots.
                for(int s=-1;s<=1;s+=2) {
                    oval(0x3a5a24,s*26,22,12,8,5,6,s*18);
                    // HUGE bulging orange eyes with wide dark horizontal slit pupils!
                    ball(0x527a34,s*24,28,15,15,12,12);
                    bead(0xf07a14,s*24,28.5,24.5,9.0);
                    bead(0xffc038,s*23,30.5,29.5,4.2);
                    box(0x161412,s*24,28.5,31.5,6.8,1.8,1.6);
                    bead(WHITE,s*21,31.5,32.5,1.4);
                    // Thick muscular webbed forelegs braced wide on the table!
                    oval(0x4a6e2d,s*34,7.5,11,11,8,20,s*14);
                    for(int toe=-1;toe<=1;toe++)
                        taper(0x3f5e24,s*34,4,25,s*34+toe*7,2.5,36,3.2);
                }
                // Wide grumpy downturned mouth line & chunky brow ridges.
                for(int s=-1;s<=1;s+=2) box(0x3a5a24,s*24,35,19,9.5,2.6,5.5);
                line(0x161412,-27,12,30.5,0,15.5,33.5,2.2);
                line(0x161412,0,15.5,33.5,27,12,30.5,2.2);
            }
            case donovan -> {
                for(int i=0;i<3;i++) {
                    double a=beat*.45+i*2.09;
                    bead(0x93f0c6,36*cos(a),31+11*sin(2*a),24*sin(a),3);
                    bead(WHITE,36*cos(a)-1,32+11*sin(2*a),24*sin(a)+2,1.2);
                }
            }
            case cyrus -> {
                for(int i=-3;i<=3;i++){
                    double h=10+3*sin(beat+i);
                    ball(i%2==0?0x298dce:0x1b6984,i*10,h,0,15,h,20);
                    bead(WHITE,i*10,h+4,17,5);
                    lock(i%2==0?SKY:WHITE,i*10,10,19,8,7,3,60+8*sway);
                }
                for(int j=0;j<10;j++){
                    double a=j*.29;
                    ball(0x1ab8db,-19-22*sin(a),38-29*cos(a),-7,10,11,10);
                    bead(SKY,-18-25*sin(a),38-35*cos(a),1,6);
                    if(j>=6)bead(WHITE,-17-20*sin(a),38-30*cos(a)+2*sway,4,5);
                }
            }
            case devin_over_indulged -> {
                ball(WHITE,0,14,29,22,12,15);box(WHITE,0,7,29,14,7,10);
                push(0,25,29);scale(1,.7,.77);
                disc(0x83d9d9,0,0,0,19,1);ring(WHITE,0,1,0,21);pop();
                box(0xc8e6ef,-23,19,30,6,18,17);box(WHITE,-23,38,30,7,2,18);
                for(int i=0;i<4;i++)jewel(magic,23*sin(beat+i*2),83+4*sin(i+beat),15*cos(beat+i*2),3);
            }
            case toaster_six_paths -> {
                // Iconic 6 glossy dark Truth-Seeking Orbs in a neat semicircular arc!
                for(int i=0;i<6;i++) {
                    double a=PI*(.12+.76*i/5.0);
                    double ox=41*cos(a),oy=58+43*sin(a);
                    bead(0x1b1922,ox,oy,-14,5.8);
                    bead(0x5d5a6e,ox-1.6,oy+2.0,-9.0,1.7);
                }
            }
            case dueler_kame_hero -> {
                for(int i=0;i<8;i++){
                    double a=i*PI/4+beat*.18;
                    double x=35*cos(a),y=61+35*sin(a);
                    bead(GOLD,x,y,-15,5);
                    bead(RED,x-1,y+1,-11,1.8);
                }
            }
            case jacob_ark_survivor -> {
                push(-30,9,12);turn(-18+12*sway);
                taper(0x608455,0,0,0,0,25,-8,9);taper(0x608455,0,5,0,0,3,-25,7);
                box(0x78af60,0,27,-2,8,6,12);box(0xe1c58e,0,21-strike*3,0,7,2,10);
                for(int s=-1;s<=1;s+=2){bead(GOLD,7*s,29,2,3);bead(INK,8*s,29,4,1.6);}
                for(int k=-2;k<=2;k++)thorn(WHITE,k*2.7,22,8,k*2.7,19,8,1.1);
                for(int i=0;i<3;i++)thorn(RED,0,29,-4*i,0,38,-4*i-2,3);pop();
            }
            case jacob_block_survivor -> {
                for(int i=0;i<3;i++){
                    push(i*27-27,8+5*i,-13);box(WOOD,0,0,0,11,9+5*i,10);
                    box(GREEN,0,9+5*i,0,11,3,10);pop();
                }
            }
            case toaster_ninja_hero -> {
                // Sleek sweeping cyan-blue & orange wind-chakra energy trails wrapping wide around him!
                for(int k=0;k<2;k++)for(int j=0;j<12;j++) {
                    double p=j/11.0,a=p*3.6+k*PI+t*1.4;
                    double r=34-p*3+sin(p*PI)*5;
                    double a2=(j+1)/11.0*3.6+k*PI+t*1.4;
                    double r2=34-(j+1)/11.0*3+sin((j+1)/11.0*PI)*5;
                    line(k==0?0x38d8ff:0xff8224,
                            r*cos(a),10+p*64,r*sin(a),
                            r2*cos(a2),10+(j+1)/11.0*64,r2*sin(a2),
                            1.15+sin(p*PI)*1.15);
                }
            }
            case stealth_lee_clan -> {
                for(int s=-1;s<=1;s+=2){
                    push(s*10,51,-8);roll(s*(55+8*sway));tilt(30+strike*22);
                    lock(trim,0,-17,0,5,25,3,0);
                    lock(coat,0,-16,1,3.5,23,2,0);pop();
                }
            }
            case stealth -> {
                for(int s=-1;s<=1;s+=2) {
                    taper(coat,13*s,50,-6,33*s,62+sway*4,-20,7);
                    thorn(magic,29*s,60+sway*4,-18,46*s,75+sway*5,-28,5);
                }
            }
            case bdlap -> {
                for(int j=-1;j<=1;j+=2){
                    line(WOOD,15*j,26,-9,28*j,57,-15,2.3);
                    line(INK,28*j,57,-15,32*j,68,-17,2.5);
                    line(GOLD,23*j,55,-15,32*j,52,-15,1.7);
                }
            }
            case devin_pregame_boot -> {
                for(int i=0;i<4;i++)bead(LIGHT,32+4*sin(beat+i),65+(i*8+9*t)%31,14,1+i*.35);
            }
            case jacob_swashbuckler -> {
                taper(coat,0,23,-5,-30,19,-15,5);taper(coat,-29,19,-15,-38,34,-14,4);
                bead(WHITE,-38,34,-14,4);
            }
            case berry_host -> {
                for(int s=-1;s<=1;s+=2) {
                    box(0x284181,s*36,24,-12,11,22,4);
                    for(int i=0;i<3;i++)box(i==1?GOLD:SKY,36*s,12+i*12,-7,8,4,1);
                }
            }
            case devin_colorado_kid -> {
                for(int i=0;i<10;i++)jewel(i%2==0?SKY:WHITE,32*sin(i*2.4+t),91-((t*17+i*19)%90),18*cos(i*2.4+t),1.9);
            }
            case yungdueler_new_kid -> {
                // Cute sculpted fluffy white snow mounds & clumps around his brown boots!
                for(int i=-2;i<=2;i++) {
                    double sx=i*13,sz=i%2==0?8:-4;
                    ball(0xeaf4ff,sx,3.5,sz,10.5-abs(i),4.2,9.5-abs(i));
                }
                for(int i=0;i<4;i++) bead(WHITE,-26+i*17,2.2,16-(i%2)*4,3.2);
            }
            case nkosi -> {
                bead(WHITE,30,4,28,3);
                line(WOOD,-34,0,-10,-34,59,-10,1.6);
                box(RED,-27,54,-10,8,5,1.3);
            }
            case mikey -> {
                for(int s=-1;s<=1;s+=2) {
                    for(int i=0;i<3;i++)thorn(0x5b203b,s*16,46-6*i,-12,s*(42-4*i),76-16*i+5*sway,-21,7);
                    jewel(0xff4050,s*34,61+4*sway,-18,3);
                }
            }
            case toaster_ranger -> {
                // Sleek floating Red Ranger helmet hovering right above-left of his head!
                push(-30,80+4*sway,3);turn(22+10*sway);roll(16);
                ball(0xdc1e2e,0,0,0,12.5,13.5,11.5);
                box(0x16141a,0,1.2,9.2,11.2,4.4,3.8);
                line(WHITE,-10,3.6,10.5,10,3.6,10.5,.9);
                plate(0xd5dbe4,0,-6.2,9.8,6.8,5.6,3.2,0);
                line(0x16141a,-3.5,-6.2,13.0,3.5,-6.2,13.0,.8);
                oval(WHITE,0,7.2,10.2,4.2,2.2,1.6,0);
                pop();
                // Crisp white diamond cuffs on gloves & boots!
                for(int s=-1;s<=1;s+=2) {
                    box(WHITE,s*15.5,15,4*s,5.2,3.4,5.2);
                }
            }
            case mr_lean_party_king -> {
                for(int s=-1;s<=1;s+=2) {
                    box(INK,33*s,27,-13,11,27,9);
                    for(int j=0;j<2;j++){badge(magic,33*s,16+j*23,-4,8);bead(STEEL,33*s,16+j*23,-4,4+sin(t*12));}
                }
            }
            case toaster_paper_bag_vigilante -> {
                // Sleek sweeping golden wind/crumb aura ribbons orbiting cleanly outside his torso!
                for(int k=0;k<3;k++) {
                    double phaseOff=k*2.1;
                    for(int j=0;j<13;j++) {
                        double p=j/12.0,p2=(j+1)/12.0;
                        double a=p*4.0+t*1.2+phaseOff,a2=p2*4.0+t*1.2+phaseOff;
                        double r=34-p*4+sin(p*PI)*7,r2=34-p2*4+sin(p2*PI)*7;
                        line(k==2?0xfff09a:j%2==0?0xffcf48:0xe09b22,
                                r*cos(a),9+p*68,r*sin(a),
                                r2*cos(a2),9+p2*68,r2*sin(a2),
                                1.2+sin(p*PI)*1.4);
                    }
                }
            }
            case jacob_ritz_cracker,black_mr_beast,aaron_faithful_wizard -> {
                for(int i=0;i<4;i++){
                    double a=t*1.5+i*PI/2;
                    push(37*sin(a),51+14*sin(2*a+i),19*cos(a));turn(a*49);
                    if(c==Cast.jacob_ritz_cracker)cracker(0,0,0,6);
                    else if(c==Cast.black_mr_beast){box(GREEN,0,0,0,8,4,.6);bead(LIGHT,0,0,1,2);}
                    else {box(RED,0,0,0,5,7,2);box(GOLD,0,0,2,4,5,1);}
                    pop();
                }
            }
            default -> {}
        }
    }

    private void door() {
        tilt(-hit*14);
        // Ornate carved oak archway + gnarled spreading roots + leafy crown!
        for(int i=-1;i<=1;i+=2) {
            line(0x633818,i*30,4,0,i*30,80,0,6.5);
            // Spreading wooden tree roots gripping the table!
            taper(0x522e12,i*28,12,0,i*42,3,12,6.2);
            taper(0x633818,i*28,9,2,i*46,2.5,-8,5.2);
            taper(0x522e12,i*28,6,4,i*35,2,18,4.0);
            // Lush draped mossy green vines along sides.
            for(int j=0;j<5;j++)
                oval(j%2==0?0x4c9e30:0x68bf42,i*31+sin(j*2)*3,18+j*14,5,4.6,8.2,3.2,i*(25+j*8));
        }
        // Carved branching oak crown at top with emerald jewel!
        box(0x5c3314,0,84,0,34,4.5,6.5);
        for(int i=-2;i<=2;i++) {
            thorn(0x7a4822,i*12,86,0,i*14,102-(abs(i)*4),0,4.8);
            oval(i%2==0?0x4c9e30:0x68bf42,i*12,92-abs(i)*2,4,6.5,5.2,3.5,i*24);
        }
        jewel(0x52e63c,0,94,5.5,4.5);
        // Deep cosmic purple-blue spiral galaxy portal glowing visibly on the right side!
        box(0x160a38,0,45,-4.5,27,41,3.2);
        push(11,45,2.0);scale(.95,1.42,1);
        bead(0x281066,0,0,0,18);
        bead(0x6d30f0,0,0,1.6,12.5);
        bead(0x28c8ff,0,0,2.8,6.2);
        for(int i=0;i<8;i++) {
            double a=i*PI/4+t*1.1;
            bead(i%2==0?WHITE:0x9ae8ff,10.5*cos(a),10.5*sin(a),3.2,1.5);
        }
        pop();
        // Cracked-open carved oak door panel swung open showing the cosmic galaxy portal!
        push(-28,0,4);turn(-34-5*sway-strike*62+guard*4);
        for(int i=0;i<7;i++) box(i%2==0?0x8a4e24:0x6e3b18,4+i*7.5,44,0,4.2,40,3.2);
        // Carved curved golden belt band & ornate lion-head door knocker!
        box(0xe8b42c,27,26,3.2,26,4.2,1.8);
        bead(0xf2c638,27,26,5.8,6.2);
        bead(0xb57c16,27,26,7.8,4.0);
        push(27,21,7.2);tilt(90);ring(0xffdf58,0,0,0,5.2);pop();
        // Two wooden thumbs-up arms wrapped in dangling metallic key chains!
        for(int s=-1;s<=1;s+=2) {
            line(0x7a4822,27+s*24,39,2,27+s*38,44,6,5.2);
            line(0x7a4822,27+s*38,44,6,27+s*44,53+sway*3,8,4.6);
            bead(0x8c552c,27+s*44,54+sway*3,8.5,5.0);
            taper(0x8c552c,27+s*44,56+sway*3,8.5,27+s*44,66+sway*3,8.5,2.5);
            // Metallic wrist chains & dangling golden keys!
            for(int k=-1;k<=1;k++) {
                line(STEEL,27+s*(40+k*3.2),45,9,27+s*(40+k*3.2),32-abs(k)*3,9,.85);
                bead(0xe8b838,27+s*(40+k*3.2),30-abs(k)*3,9,2.1);
            }
        }
        // Big warm carved smiling wooden face with glasses!
        push(27,54,5.5);size(1.18);head();pop();
        pop();
        // Two cute glowing glossy lime-green slimes sitting at bottom-left!
        for(int k=0;k<2;k++) {
            double sx=k==0?-34:-21,sr=k==0?8.2:4.8;
            ball(0x5ae022,sx,sr*.8,16,sr,sr*.82,sr);
            bead(0xb6ff6a,sx-sr*.3,sr*1.1,16+sr*.45,sr*.28);
            for(int e=-1;e<=1;e+=2) bead(INK,sx+e*sr*.32,sr*.85,16+sr*.86,sr*.14);
        }
    }


    private void squad() {
        for(int i=0;i<TEAM.length;i++) {
            Cast friend=TEAM[i];
            double x=(i%3-1)*(i<3?37:39);
            double y=(i<3?49:0)+sin(beat+i)*1.5+wind*5+strike*(i==4?12:3);
            push(x,y,i<3?-14:4);
            turn(-x*.48);tilt(guard*9-hit*16+strike*8);size(i==4?.68:.54);
            Summons mate=new Summons(friend,sink,true,t+i*.3,0,hit,guard>0);
            mate.inherit(this);
            mate.jacket(friend.coat);
            mate.lapels(friend.trim);
            mate.jewel(friend.magic,0,42,13,3.6);
            mate.push(0,72,0);mate.head();mate.pop();
            for(int s=-1;s<=1;s+=2) {
                double fistX=s*(23-13*guard),fistY=34+guard*17+strike*21,fistZ=9+guard*11+strike*14;
                mate.taper(friend.coat,s*15,49,0,fistX,fistY,fistZ,7);
                mate.bead(friend.skin,fistX,fistY,fistZ,5);
                mate.line(INK,s*9,26,0,s*11,6,0,6);
                mate.box(friend.trim,s*11,6,0,6,5,9);
            }
            pop();
        }
        badge(GOLD,0,57,-26,52);
        badge(0xbf6632,0,57,-26,56);
        for(int i=0;i<6;i++){
            push(0,57,-26);roll(i*60);jewel(TEAM[i].magic,0,54,1,3.3);pop();
        }
        for(int i=-1;i<=1;i++) {
            box(0x312638,i*37,45,-14,16,4,11);
            box(GOLD,i*37,46,-14,17,1,12);
        }
        jewel(LIGHT,0,54,24,5+strike*5);
    }

    private void fx(double p) {
        double progress=ease((p-.16)/.57),z=27+progress*(small?36:154),r=.03+sin(PI*p);
        push(0,46,z);size(r);
        switch(c) {
            case nick_cameraman_chronicles -> {
                for(int i=0;i<8;i++){thorn(WHITE,0,0,0,0,35-i%2*16,0,4);roll(45);}
            }
            case devin_over_indulged -> {
                for(int i=0;i<5;i++){bead(0xa3cd6e,0,14,0,6);roll(72);}
            }
            case nkosi -> {bead(WHITE,0,0,0,6);thorn(0xc2ff88,0,0,-3,0,0,-26,5);}
            case jacob_ritz_cracker,king_ritz,toaster_paper_bag_vigilante -> {roll(p*320);cracker(0,0,0,12);}
            case camila -> {
                for(int s=-1;s<=1;s+=2)oval(trim,11*s,6,0,7,13,2,-45*s);
            }
            case toaster_tailed_beast -> {
                for(int s=-1;s<=1;s+=2)thorn(GOLD,0,0,0,12*s,14,0,6);
            }
            default -> {}
        }
        switch(c.move) {
            case CUT,SWING -> {
                roll(c.move==Cast.Move.SWING?-34:34);
                for(int i=-5;i<=5;i++){
                    double a=i*.19;
                    oval(i%2==0?magic:WHITE,39*sin(a),39*cos(a)-26,0,5,2.4,2,-a/RAD);
                }
            }
            case PUNCH,SLAM -> {
                for(int i=0;i<9;i++){thorn(magic,0,8,0,0,18+progress*19,4,3);roll(40);}
                badge(WHITE,0,0,0,21);
            }
            case DEAL -> {
                for(int i=0;i<5;i++){push(0,16,-3*i);roll(23);cards(magic);pop();roll(72);}
            }
            case DASH,THRUST,BOLT -> {
                for(int j=-1;j<=1;j++)thorn(j==0?WHITE:magic,8*j,0,-26,8*j,0,18,3.7);
            }
            case DECREE,SURGE,FLARE,FLUTTER -> {
                bead(WHITE,0,0,0,8);badge(magic,0,0,0,14);
                roll(500*p);
                for(int i=0;i<6;i++){jewel(magic,0,19,0,4);roll(60);}
            }
        }
        pop();
    }
}
