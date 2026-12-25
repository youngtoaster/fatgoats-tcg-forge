package com.fatgoats.tcg.client.render.summon;

import static java.lang.Math.*;

/** Shared expression rig, haircut and face profiles for the full cast. */
abstract class Portrait extends Sculpt {
    final Cast c;
    final int coat,trim,magic,hair,skin;
    final double t,beat,sway,strike,wind,hit,guard,phase;
    Portrait(Cast card,Sink sink,boolean small,double time,double attack,double recoil,boolean defense) {
        super(sink,small);
        c=card;coat=c.coat;trim=c.trim;magic=c.magic;hair=c.hair;skin=c.skin;
        phase=c.ordinal()*2.39;
        t=time;beat=time*(2.25+.11*(c.ordinal()%7))+phase;sway=sin(beat);
        wind=sin(PI*min(1,attack/.31));
        strike=ease((attack-.16)/.24)*(1-ease((attack-.49)/.5));
        hit=min(1,recoil);guard=defense?1:0;
    }


    private void eyes() {
        int iris=switch(c) {
            case camila,syd,rupert -> 0x59bb8d;
            case donovan,cyrus,toaster_brave_knight,aaron_faithful_wizard -> 0x4ca3c1;
            case mikey,berry_ninja -> 0xf14934;
            case toaster_sage_toads,toaster_six_paths,toaster_tailed_beast -> 0xf5a623;
            case dylan -> 0xb688ff;
            case yungdueler,yungdueler_new_kid,yungdoor -> 0x52311f;
            default -> 0x995026;
        };
        double blink=ease((.115-abs((t+phase)%4.6-.115))/.065);
        double h=4.55-3.98*max(blink,hit);
        boolean sweet=c==Cast.camila || c==Cast.syd || c==Cast.mikey_bear;
        double angle=(sweet?-8:c.move==Cast.Move.CUT?19:6)+strike*15+guard*8;
        for(int s=-1;s<=1;s+=2) {
            push(s*7.9,.1,15.25);turn(s*19);
            if(c==Cast.camila)plate(INK,0,0,.1,9.6,8,2.2,-s*44);
            if(c.has(SHADES)) {
                box(INK,0,0,1.5,8,5.6,2);
                box(0x2b385a,0,0,3,7,4.4,1);
                line(0x87d5ef,-5,3,4,-1,-1,4,.8);
                line(STEEL,-2,3,4,0,1,4,.45);
            } else {
                ball(0x211427,0,.22,1.15,5.52,h+.59,2.12);
                if(h>1.1){
                    ball(WHITE,0,-.13,1.6,5.1,h,2.05);
                    double look=-s*.62+sin(beat*.6)*.46;
                    ball(INK,look,.1,3,3.56,h*.98,1.12);
                    ball(iris,look,-.4*h,3.83,2.78,h*.49,.55);
                    ball(0x1e1125,look,.13*h,4,2.38,h*.65,.66);
                    bead(WHITE,look-1.24,h*.38,4.48,1.23);
                    if(!small)bead(0xffefbb,look+1.35,-h*.52,4.44,.55);
                    if(sweet)thorn(INK,4*s,2,2,7*s,4,1,1.3);
                }
                oval(tint(hair,.72),0,6.5+s*(.52+.4*sway),1,5.9,1.46,1.23,s*angle);
                if(c.has(SPECS)){
                    if(c==Cast.yungdueler||c==Cast.yungdueler_new_kid||c==Cast.yungdoor) {
                        double gw=c==Cast.yungdoor?8.2:7.2,gh=c==Cast.yungdoor?5.0:4.6;
                        line(0x16141a,-gw,gh,4.4,gw,gh,4.4,.85);
                        line(0x16141a,-gw,-gh,4.4,gw,-gh,4.4,.75);
                        line(0x16141a,-gw,-gh,4.4,-gw,gh,4.4,.8);
                        line(0x16141a,gw,-gh,4.4,gw,gh,4.4,.8);
                        line(0x16141a,gw*s,1.5,4.2,10.5*s,1.5,-5,.75);
                    } else {
                        badge(0x170f1a,0,0,4.1,7.35);
                        line(INK,6.8*s,1,4,10*s,1,-6,.93);
                    }
                    if(!small)line(0xffe8c9,-5,4.5,4.6,-3.2,5.6,4.8,.5);
                }
            }
            pop();
        }
        if(c.has(SPECS)||c.has(SHADES)) line(INK,-2,1,21,2,1,21,1);
    }

    private void hairStyle() {
        if(c.has(BALD)||c==Cast.donovan)return;
        boolean crop=switch(c) {
            case stealth,stealth_lee_clan,berry_ninja,berry_camo,black_mr_beast,devin_pregame_boot,
                 devin_pregame_couch,devin_over_indulged,devin_rat_king,mr_lean_party_king,mikey,mikey_bear -> true;
            default -> false;
        };
        int lit=tint(hair,1.43),dark=tint(hair,.73);
        ball(dark,0,5,-6,20,16,14);
        if(c!=Cast.bdlap && c!=Cast.jewcob_the_celebrant && c!=Cast.dylan && c!=Cast.jacob_swashbuckler)
            ball(hair,0,crop?11:12,-1,20,crop?9:11,17);
        if(c.has(LONG)) {
            ball(dark,0,0,-12,22,22,15);
            for(int j=-3;j<=3;j++) {
                double fan=c==Cast.cyrus?17:4;
                push(j*5,4,-19+abs(j)*1.8);
                tilt(12+fan+5*sin(beat+j)+strike*13);
                lock(j%2==0?hair:lit,0,-9,0,6,24,7,-j*7-12+4*sway);
                pop();
            }
        }
        for(int s=-1;s<=1;s+=2) {
            oval(dark,s*17,5,4,3.5,9,7,s*14);
            if(c.has(LONG)) {
                lock(hair,s*18,-4,7,5,18,5,s*11-5+4*sway);
                lock(lit,s*19,-2,10,2,13,3,s*11+3*sway);
            }
        }
        boolean covered=switch(c) {
            case aaron,nkosi,berry_camo,high_on_stealth,dylan,jacob_swashbuckler,rupert,devin_colorado_kid,
                 bdlap,jewcob_the_celebrant,stealth_lee_clan,berry_ninja,toaster_ninja_hero,toaster_sage_toads,
                 toaster_six_paths,toaster_tailed_beast,darren_holiday_cheerlord,darren_dapper_tycoon,
                 darren_culinary_master -> true;
            default -> false;
        };
        if(covered)return;
        if(crop) {
            for(int i=-2;i<=2;i++)ball(i%2==0?hair:lit,7*i,14-abs(i),8-abs(i),6,5,6);
            return;
        }
        if(!small)for(int j=-2;j<=2;j++)
            lock(j%2==0?hair:lit,j*6.6,2,-17+abs(j)*1.4,4.5,10,4,-20+j*8);
        if(c.has(CURLS)){
            for(int j=-2;j<=2;j++) {
                double y=16+2.3*sin(j*4+phase);
                bead(j%2==0?hair:lit,j*7,y,9-abs(j),6.9);
                lock(j%2==0?lit:hair,j*6.8,y-2,14-abs(j),4.5,8.2,4,j*18-12);
                if(!small)bead(j%2==0?lit:hair,j*6,y+3,0,6.2);
            }
        } else {
            for(int j=-2;j<=2;j++) {
                double y=15+2*cos(j*1.4+phase);
                lock(j%2==0?hair:lit,j*6.8,y,13-abs(j)*1.9,6.4,9,5,
                        c==Cast.syd?-15:c==Cast.camila?j*19:34);
            }
        }
    }

    void portrait() {
        face(skin);
        boolean beard=c.has(BEARD) && c!=Cast.donovan;
        for(int s=-1;s<=1;s+=2) {
            bead(skin,s*18.4,-2,0,3.9);
            ball(tint(skin,.73),s*19.1,-2,2.6,1.9,2.2,1.2);
            if(!beard)oval(tint(skin,.88),s*12,-5,13,3.1,1.4,1.3,s*8);
        }
        if(beard){
            int dark=tint(hair,.72);
            ball(dark,0,-11,1,16.4,8,13.3);
            for(int s=-1;s<=1;s+=2){
                oval(hair,s*13,-10,7,4.9,9.5,6,s*-42);
                lock(hair,s*9,-13,11,5,6.7,4,s*-20);
                oval(hair,s*5,-6.5,16,6,1.95,1.7,-s*18);
            }
            plate(hair,0,-15,13,8,5.9,3,-2);
            if(!small)lock(tint(hair,1.25),-1,-16,15,1.6,2.7,1.4,14);
        }
        hairStyle();
        eyes();
        ball(tint(skin,.86),0,-3.6,16.6,2.1,1.66,1.88);
        boolean grin=switch(c) {
            case high_on_stealth,black_mr_beast,devin_pregame_boot,devin_pregame_couch,yungdoor,camila,
                 nick_cameraman_chronicles,donovan,king_ritz,berry_host,aaron,yungdueler,yungdueler_new_kid,
                 toaster_ranger -> true;
            default -> false;
        };
        double open=1.52+strike*1.35+(grin?1.15:0);
        push(0,beard?-10.3:-9,beard?15.1:15.7);roll((guard+hit)>0?0:grin?3:8);
        ball(0x40142a,0,0,0,grin?6.8:5.5,open,1.48);
        if(hit<.4 && guard==0)ball(WHITE,0,.49,1,grin?5.64:4.25,grin?1.41:.84,1.02);
        if(strike>.45)ball(0xfa7180,0,1.3-open,1,3,1,.72);
        pop();
    }
}
