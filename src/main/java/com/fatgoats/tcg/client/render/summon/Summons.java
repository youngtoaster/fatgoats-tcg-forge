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
        Cast c=Cast.valueOf(id);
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
                case mikey_bear,aaron,jacob_block_survivor,toaster_ninja_hero -> trim;
                case berry_camo,toaster_ranger,dueler_kame_hero,berry_host,jacob_swashbuckler -> coat;
                default -> tint(coat,.61);
            };
            double spread=c.move==Cast.Move.DASH?17:12;
            double kneeZ=sitting?19:6+guard*6+s*3;
            double kneeY=sitting?26:17-.4*squat;
            double ankleZ=sitting?22:4*s;
            double footY=sitting?12:5;
            if(c==Cast.toaster_sage_toads){spread=21;footY=22;ankleZ=16;}
            taper(pants,s*8,hips,0,s*spread,kneeY,kneeZ,7.8);
            bead(pants,s*spread,kneeY,kneeZ,6);
            double ankleX=c==Cast.toaster_sage_toads?-s*6:s*spread;
            taper(pants,s*spread,kneeY,kneeZ,ankleX,footY,ankleZ,6);
            disc(c==Cast.jacob_swashbuckler?GOLD:trim,ankleX,footY+4,ankleZ,5.8,2.3);
            box(INK,ankleX,footY,ankleZ+2,6,4.6,9);
            box(tint(pants,1.4),ankleX,footY-3,ankleZ+2,6.2,1.5,9);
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
            case high_on_stealth,lord_toaster_bedroom_vigilante -> -13;
            case stealth,stealth_lee_clan -> 12;
            default -> 0;
        };
        tilt(lean+guard*9+strike*10-wind*6-hit*16);
        turn(twist);roll(hit*10+1.5*sway);
        push(0,-29,0);
        uniform();
        push(0,72+.7*sway,0);
        turn(-twist*.7+5*sin(beat*.6));tilt(-lean*.52-strike*8+hit*10+2*sway);
        if(c==Cast.devin_colorado_kid||c==Cast.yungdueler_new_kid)size(1.25);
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
        if(c==Cast.nkosi){x=14+s*4+6*wind-24*strike;y=37+18*wind+13*strike;z=19;}
        if(c==Cast.berry_host && right){x=15;y=49+strike*6;z=19;}
        if(c==Cast.aaron && right){x+=3;y+=2;z+=3;}
        if(c==Cast.nickolas && right){x=15;y=39;z=16;}
        if(c==Cast.stealth && right){x+=4;z+=5;}
        if(c==Cast.jacob_ark_survivor && right){x=23;y=48;z=14;}
        if(c==Cast.devin_over_indulged){x=16*s;y=32;z=19;}
        if(guard>0){x=right?24:-8;y=right?35:51;z=right?15:21;}
        double ex=s*23+(x-s*22)*.28,ey=(y+49)*.5-5,ez=z*.45-3;
        taper(coat,s*15,50,0,ex,ey,ez,6.6);bead(coat,ex,ey,ez,5);
        taper(c==Cast.aaron||c==Cast.nkosi?skin:coat,ex,ey,ez,x,y,z,5.6);
        line(trim,ex*.26+x*.74,ey*.26+y*.74,ez*.26+z*.74,x,y,z,4.8);
        push(x,y,z);bead(c==Cast.toaster_brave_knight?STEEL:skin,0,0,0,5);
        if(guard>0)roll(-s*15);
        hand(s);pop();
    }

    private void staff(int color,int gem) {
        roll(-11+14*wind);tilt(9+32*strike);
        line(color,0,-28,0,0,36,0,1.95);
        ring(GOLD,0,32,0,3);
        badge(color,0,42,0,8);
        jewel(gem,0,42+sway,0,5);
        for(int i=-1;i<=1;i+=2) thorn(color,i*6,37,0,i*11,50,0,2.7);
    }
    private void sword(int blade,double length,double breadth) {
        tilt(18-41*wind+79*strike);roll(-18+strike*46);
        line(INK,0,-8,0,0,8,0,2.2);
        line(GOLD,-8,6,0,8,6,0,2.2);bead(RED,0,6,2,2.4);
        push(0,7,0);scale(breadth,1,1);
        taper(blade,0,0,0,0,length*.77,0,1.85);
        thorn(blade,0,length*.75,0,0,length,0,1.25);
        line(WHITE,0,1,1.85,0,length*.77,1.22,.42);pop();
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
                case yungdueler,yungdueler_new_kid -> {
                    roll(20);box(0x595c91,0,4,5,18,5,3);
                    for(int i=-2;i<=2;i++)box(i==0?VIOLET:SKY,i*7,4,8,2.7,3,.8);
                    jewel(GOLD,0,5,10,3);
                }
                case toaster_brave_knight,rupert,berry_camo -> {
                    ball(INK,0,1,5,13,17,4);ball(coat,0,1,7,12,16,4);
                    badge(GOLD,0,1,11,9);jewel(magic,0,1,12,5);
                }
                case black_mr_beast -> {box(RED,0,3,4,10,9,7);box(GOLD,0,3,4,2,10,8);box(GOLD,0,4,4,11,2,8);}
                case mr_lean_party_king -> cup(WHITE);
                case king_ritz,toaster_paper_bag_vigilante -> cracker(0,1,4,11);
                case aaron_faithful_wizard,dylan -> {box(0x852646,0,4,6,9,12,3);box(GOLD,0,4,9,8,11,1);box(coat,0,4,10,7,10,1);jewel(trim,0,4,11,4);}
                case cyrus -> {for(int i=-1;i<=1;i++)line(GOLD,i*5,-2,5,i*5,18,5,1);badge(GOLD,0,10,4,11);}
                case mikey -> sword(RED,20,1.3);
                case jacob_ark_survivor -> {tilt(52);line(WOOD,0,-9,0,0,39,0,1.6);thorn(STEEL,0,39,0,0,51,0,4);}
                case devin_rat_king -> {box(0xffcc44,0,3,5,7,4,4);bead(WOOD,2,4,9,1.6);}
                case jewcob_the_celebrant -> {line(GOLD,0,-5,2,0,12,2,1);ball(GOLD,0,12,2,6,5,6);}
                default -> {}
            }
            return;
        }
        switch(c) {
            case donovan,toaster,rupert,king_ritz,dylan,devin_rat_king -> staff(GOLD,magic);
            case mikey,berry_ninja -> sword(c==Cast.mikey?0xe46070:STEEL,40,1.45);
            case bdlap,jacob_swashbuckler -> sword(WHITE,46,1);
            case toaster_brave_knight -> sword(0xff8627,43,2.8);
            case toaster_ranger -> sword(LIGHT,29,2.2);
            case toaster_six_paths -> staff(INK,LIGHT);
            case yungdueler,yungdueler_new_kid,black_mr_beast -> cards(c==Cast.black_mr_beast?GREEN:coat);
            case aaron -> {
                double r=9+strike*6;bead(0x351524,0,0,2,r);
                for(int i=-1;i<=1;i++)ball(RED,i*r*.55,r*.45,r*.61,r*.28,r*.55,r*.36);
            }
            case stealth,nickolas,berry_camo -> {
                turn(42*(1-strike));tilt(6-15*strike);box(INK,0,5,6,4,4,15);
                line(STEEL,0,6,16,0,6,30,2);box(0x5b6881,0,10,7,2.5,2.5,6);bead(magic,0,10,13,2);
                if(c==Cast.nickolas){oval(WOOD,0,7,20,17,2,3,0);thorn(WHITE,0,6,29,0,6,35,2.6);}
            }
            case cyrus,camila,aaron_faithful_wizard -> {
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
            case toaster_ninja_hero,dueler_kame_hero -> {bead(SKY,0,0,8,7+strike*4);push(0,0,8);roll(beat*60);ring(WHITE,0,0,0,10);pop();}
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
            case toaster_paper_bag_vigilante -> {box(WOOD,0,5,4,8,9,3);box(0xffd07f,0,5,6,7,8,2);ball(0xffcc77,0,12,4,10,5,3);}
            case royal_dickhead -> {
                roll(-28);line(GOLD,0,-7,0,0,18,0,2);bead(0xf3d595,0,21,0,6);crown(29,5);
            }
            case mikey_bear,devin_over_indulged,toaster_tailed_beast,toaster_sage_toads,
                 yungdoor,fatgoats_brotherhood -> {} // Two-handed and scenic poses.
        }
    }

    private void scene() {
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
                    push(s*6,59+4*sway,-7);turn(s*(19+24*sin(t*6)+27*guard));
                    for(int k=0;k<2;k++) {
                        push(s*21,k==0?14:-6,0);roll(s*(k==0?-43:57));
                        ball(INK,0,0,0,15,30,3.5);
                        for(int j=0;j<4;j++) {
                            int color=switch(j){case 0->0xff5e8d;case 1->GOLD;case 2->0x54e5bc;default->0x49a5ff;};
                            for(int f=-1;f<=1;f+=2)ball(color,0,-j*3,f*(1.5+.66*j),13-2*j,27-5*j,1.7);
                        }
                        for(int j=-1;j<=1;j++)bead(WHITE,j*6,22-abs(j)*4,3,1.8);
                        pop();
                    }
                    pop();
                }
            }
            case toaster_tailed_beast -> {
                for(int j=-4;j<=4;j++) {
                    push(0,32,-8);
                    roll(j*21+sway*3);
                    for(int i=0;i<5;i++){
                        tilt(-7+4*sin(beat+i+j));roll(j*.88+2*sin(beat+j-i*.9)+strike*2);
                        oval(i==4?LIGHT:i%2==1?0xffbc21:0xff7921,0,7,0,5+i*.55,11,5,0);
                        push(0,13,0);
                    }
                    thorn(LIGHT,0,0,0,2,16,-7,7);
                    for(int i=0;i<6;i++)pop();
                }
            }
            case toaster_sage_toads -> {
                ball(0x577743,0,15,0,39,16,28);ball(0xdbb070,0,10,13,30,10,18);
                for(int s=-1;s<=1;s+=2) {
                    ball(0x7c9c48,22*s,23,17,14,14,10);
                    bead(GOLD,s*22,24,25,8);
                    ball(INK,s*22,24,32,6,2.5,2);
                    bead(WHITE,s*24,26,33,1.4);
                    oval(0x81a64e,s*31,7,7,12,7,21,s*12);
                }
                line(INK,-18,12,30,18,12,30,1.5);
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
            case toaster_six_paths,dueler_kame_hero -> {
                for(int i=0;i<8;i++){
                    double a=i*PI/4+beat*.18;
                    double x=35*cos(a),y=61+35*sin(a);
                    bead(c==Cast.toaster_six_paths?INK:GOLD,x,y,-15,5);
                    bead(c==Cast.toaster_six_paths?LIGHT:RED,x-1,y+1,-11,1.8);
                }
            }
            case jacob_ark_survivor -> {
                push(-28,9,12);turn(-18+12*sway);
                taper(0x608455,0,0,0,0,25,-8,9);taper(0x608455,0,5,0,0,3,-25,7);
                box(0x78af60,0,27,-2,8,6,12);box(0xe1c58e,0,21-strike*3,0,7,2,10);
                for(int s=-1;s<=1;s+=2){bead(GOLD,7*s,29,2,3);bead(INK,8*s,29,4,1.6);}
                for(int i=0;i<3;i++)thorn(RED,0,29,-4*i,0,38,-4*i-2,3);pop();
            }
            case jacob_block_survivor -> {
                for(int i=0;i<3;i++){
                    push(i*27-27,8+5*i,-13);box(WOOD,0,0,0,11,9+5*i,10);
                    box(GREEN,0,9+5*i,0,11,3,10);pop();
                }
            }
            case stealth,stealth_lee_clan,toaster_ninja_hero -> {
                for(int s=-1;s<=1;s+=2) {
                    taper(coat,13*s,50,-6,33*s,62+sway*4,-20,7);
                    thorn(magic,29*s,60+sway*4,-18,46*s,75+sway*5,-28,5);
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
            case devin_colorado_kid,yungdueler_new_kid -> {
                for(int i=0;i<10;i++)jewel(i%2==0?SKY:WHITE,32*sin(i*2.4+t),91-((t*17+i*19)%90),18*cos(i*2.4+t),1.9);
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
                for(int s=-1;s<=1;s+=2) {
                    thorn(GOLD,16*s,53,0,28*s,60,-7,5);
                    box(WHITE,16*s,16,3*s,5,3,5);
                }
            }
            case mr_lean_party_king -> {
                for(int s=-1;s<=1;s+=2) {
                    box(INK,33*s,27,-13,11,27,9);
                    for(int j=0;j<2;j++){badge(magic,33*s,16+j*23,-4,8);bead(STEEL,33*s,16+j*23,-4,4+sin(t*12));}
                }
            }
            case toaster_paper_bag_vigilante,jacob_ritz_cracker,black_mr_beast,aaron_faithful_wizard -> {
                for(int i=0;i<4;i++){
                    double a=t*1.5+i*PI/2;
                    push(37*sin(a),51+14*sin(2*a+i),19*cos(a));turn(a*49);
                    if(c==Cast.jacob_ritz_cracker)cracker(0,0,0,6);
                    else if(c==Cast.black_mr_beast){box(GREEN,0,0,0,8,4,.6);bead(LIGHT,0,0,1,2);}
                    else if(c==Cast.aaron_faithful_wizard){box(RED,0,0,0,5,7,2);box(GOLD,0,0,2,4,5,1);}
                    else {box(WOOD,0,0,0,5,6,2);box(0xffc476,0,0,2,4,5,1);}pop();
                }
            }
            default -> {}
        }
    }

    private void door() {
        tilt(-hit*14);
        for(int i=-1;i<=1;i+=2){
            line(0x755538,i*32,1,0,i*32,83,0,6);
            disc(GOLD,i*32,6,0,8,7);disc(GOLD,i*32,81,0,8,5);
            jewel(magic,32*i,93,0,6);
        }
        box(DARK,0,47,-5,29,45,4);box(GOLD,0,89,-2,34,4,6);
        push(0,47,1);scale(1,1.45,1);badge(0x288467,0,0,0,24);
        for(int j=0;j<4;j++){badge(j%2==0?magic:VIOLET,0,0,0,4+((t*11+6*j)%22));}
        pop();
        push(-28,0,4);turn(-10-6*sway-strike*92+guard*4);
        for(int i=0;i<7;i++)box(i%2==0?0x94502a:0x76341f,4+i*8,45,0,4,42,3);
        for(int y=12;y<=78;y+=33)box(GOLD,28,y,3,28,2,1);
        push(28,51,5);size(1.17);head();pop();
        bead(GOLD,48,35,6,4);badge(GOLD,28,25,5,7);pop();
        for(int j=0;j<6;j++)oval(GREEN,11*j-28,92+4*sin(j+beat),4,5,11,4,j*35);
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
            mate.uniform();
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
