package com.fatgoats.tcg.client.render.summon;

import static java.lang.Math.*;
import static com.fatgoats.tcg.client.render.summon.Cast.*;

/** Full-length poses for the ten reference miniatures. All parts use the same +Z forward frame. */
abstract class Legends extends Figures {
    static final int BLACK=0x211e25, BROWN=0x45251d, FIRE=GLOW|0xff760c, SUN=GLOW|0xffcf28,
            BLUE=GLOW|0x46bbff, ICE=GLOW|0xcaffff, SCARLET=SATIN|0xd81926, VELVET=0x971a24;
    final boolean knight, bag, ranger, sage, beast, paths, ninja, duel, kid, radiant;
    Legends(Cast id,Sink sink,boolean screen,double t,double attack,double recoil,boolean defense) {
        super(id,sink,screen,t,attack,recoil,defense);
        knight=c==toaster_brave_knight;bag=c==toaster_paper_bag_vigilante;ranger=c==toaster_ranger;
        sage=c==toaster_sage_toads;beast=c==toaster_tailed_beast;paths=c==toaster_six_paths;
        ninja=c==toaster_ninja_hero;duel=c==yungdueler;kid=c==yungdueler_new_kid;
        radiant=paths||beast;
    }
    boolean featured(){return knight||bag||ranger||sage||radiant||ninja||duel||kid||c==yungdoor;}

    void sculptFigure(){
        if(c==yungdoor){portal();return;}
        double hip=sage?39:kid?33:knight?38:ranger?43:ninja?37:41;
        double drop=4*guard+3*wind+hit*2;
        hip-=drop;
        if(sage)toad();
        if(beast)fox();
        if(bag||ninja) spiral(bag?SUN:BLUE,bag?35:31,bag?40:37,bag?2:1);
        if(paths)for(int j=0;j<9;j++){
            double u=j*PI/8;
            bead(SATIN|0x19151b,35*cos(u),63+34*sin(u)+1.6*sin(beat+j),-20+5*sin(t+j),3.15);
        }
        if(ranger)helmet();
        if(kid)for(int j=0;j<16;j++)ball(WHITE,(13+6*cos(j*2))*((j&1)*2-1),1,10*sin(j*3.4),4,1.8+cos(j),3);
        int trouser=knight?SILVER:ranger?SCARLET:bag?0x526983:beast?SATIN|0xf89b18:ninja||sage?0xfb7021:BLACK;
        ball(trouser,0,hip,0,11.5,7,8);
        for(int s=-1;s<2;s+=2) leg(s,hip,trouser);
        push(0,hip+.55*sway,0);
        double twist=(knight||bag?18:ranger?-14:duel?-10:6)+wind*21-strike*27;
        turn(twist);tilt((sage?0:4)+guard*9+strike*11-hit*14);roll(hit*10+sway);
        if(kid)scale(1.16,.93,1.1);
        outfit();
        push(0,40+.47*sway,0);turn(-twist*.85+3*sin(beat*.6));tilt(-4+2*sway+hit*9);
        if(knight)visor();
        else if(bag)mask();
        else human();
        pop();
        for(int s=-1;s<2;s+=2) forearm(s);
        pop();
    }

    private void leg(int s,double hip,int pants){
        boolean leap=s<0&&(ranger||radiant);
        double spread=knight||ninja?25:ranger?23:bag?18:14;
        double x=s*spread,y=5,z=s*(knight?-9:6);
        double kx=s*(spread*.67+guard*3),ky=hip*.55,kz=8+z*.6+guard*6;
        if(leap){kx=-23;ky=29;kz=13;x=-10;y=24;z=-6;}
        if(sage){kx=s*25;ky=40;kz=12;x=-s*6;y=35;z=16+s*2;}
        muscle(pants,s*6,hip,0,kx,ky,kz,7.35);
        bead(pants,kx,ky,kz,5.65);
        int shoe=knight?SILVER:ranger?WHITE:radiant?0xffb427:0x211f29;
        int shin=sage||knight||ranger?shoe:pants;
        muscle(shin,kx,ky,kz,x,y,z,5.6);
        bead(shin,x,y,z,4);
        if(knight||ranger){
            plate(knight?SILVER:BRASS,kx,ky,kz+4,5.6,6,2.45,-s*16);
            bead(BRASS,kx+5*s,ky,kz,1.65);
            line(BRASS,kx,ky,kz,kx*.82+.18*x,ky*.82+.18*y,kz*.82+.18*z,5.85);
            if(ranger)for(int j=0;j<2;j++){
                push((kx+x)/2+(j==0?-2:2),(ky+y)/2,(kz+z)/2+4.55);scale(1,1.65,1);roll(45);
                box(SCARLET,0,0,0,1.76,1.76,.77);pop();
            }
        }
        if(ninja&&s<0)for(int j=0;j<3;j++){
            double f=.33+j*.09;
            line(j==1?BLACK:WHITE,-6+(kx+6)*f,hip+(ky-hip)*f,kz*f,
                    -6+(kx+6)*(f+.1),hip+(ky-hip)*(f+.1),kz*(f+.1),7.27);
        }
        push(x,y,z);turn(sage?-s*79:s*16);if(sage||leap)tilt(sage?65:32);
        scale(.81,.81,.82);
        boot(shoe);shell(BLACK,0,-3.9,2,6.5,1,10);
        disc(knight?ALLOY|0x797682:ranger||radiant?BRASS:duel?coat:BLACK,0,3,0,6,2.2);
        if(sage||ninja||radiant)for(int j=-2;j<=2;j++)ball(skin,j*1.9,-1,10,1.12,1.86,2.6);
        else for(int j=0;j<3;j++)line(knight?ALLOY|0x918789:ranger?BRASS:duel?0xa886d4:0x473f44,
                -4,2-j*.65,5+j*1.9,4,2-j*.65,5+j*1.9,.53);
        pop();
    }

    private int fabric(){return knight?SILVER:bag?0x292425:ranger?SCARLET:sage?VELVET:
            ninja?0xec631a:duel?0x432577:kid?0x4b3229:SATIN|0xffac1f;}
    private void outfit(){
        int cloth=fabric();
        disc(knight?0x443b38:skin,0,30,0,5.3,11);
        push(0,-21,0);scale(.87,.92,.76);jacket(cloth);pop();
        ball(cloth,0,17,0,12.8,13.2,8.35);
        if(knight){
            cape();
            for(int j=0;j<4;j++){
                disc(0x463f3b,0,28+j,0,6.25,1.16);
                for(int k=-3;k<=3;k++)bead(ALLOY|0x87786e,k*1.42+.35*(j%2),28+j,6.35-.18*k*k,.49);
            }
            for(int s=-1;s<=1;s+=2){
                line(VELVET,s*9,26,7,s*12,28,-7,2.18);
                plate(SILVER,s*11,0,5,5,6,2.1,s*29);
                for(int j=0;j<5;j++)bead(ALLOY|0x96887c,s*(6+j*1.86),1,7.44-j*.37,.61);
            }
            for(int s=-1;s<2;s+=2){
                oval(SILVER,6*s,21,3,9,8,7,s*14);
                line(ALLOY|0x716970,2*s,5,8,6*s,17,9,.58);
                bead(BRASS,10*s,27,7,1.8);
            }
            plate(BRASS,0,19,10,7.3,8.3,1.3,0);
            plate(0x9f1415,0,19,10.9,6.2,7.1,1,0);
            line(SUN,2,24,12,-1.6,19,12,1.15);line(SUN,-1.6,19,12,1.6,19,12,1);
            thorn(SUN,1.6,20,12,-1.3,13,12,1.55);
        } else if(ranger){
            for(int s=-1;s<=1;s+=2){
                line(WHITE,s*14,26,5,-s*8,12,6,3.3);
                for(int j=0;j<3;j++)oval(BRASS,s*(8+j*3),24+j,5,3.6,11,4,-s*36);
            }
            for(int j=0;j<3;j++){push(0,18,10+j*1.2);roll(45);box(j==0?BRASS:j==1?RED:WHITE,0,0,0,7-j*1.24,7-j*1.24,1.3);pop();}
        } else if(bag){
            for(int j=0;j<6;j++)bead(0x77645b,0,7+4*j,8.4, .65);
            box(WHITE,-8,22,7,3,.86,.4);
        } else {
            int border=sage?0x50141a:radiant||ninja?BLACK:BRASS;
            ball(sage||ninja?0xed6618:BLACK,0,15,5,8.5,15,4.6);
            for(int s=-1;s<=1;s+=2){
                if(!ninja){
                    oval(cloth,9*s,27,-1,6,9,8,-s*28);
                    line(border,s*5,4,8,s*7,22,8.4,.85);
                    line(border,s*7,22,8.4,s*11,31,5,1);
                    if(duel||kid||radiant){
                        // Wide opening at the hem keeps the cards and forward hand clear.
                        push(9*s,8,0);roll(s*(radiant?39:kid?8:16));tilt(192+2*sway);
                        double drop=duel?31:kid?13:21;
                        oval(cloth,0,drop*.35,0,5.9,drop*.65,7,0);
                        line(border,-s*3.7,0,-5,-s*3.7,drop*.81,-4,.79);
                        if(radiant)badge(BLACK,0,drop*.62,-6,2.4);
                        pop();
                    }
                    if(!kid)for(int j=0;j<3;j++){
                        double h=sage?17:duel?39:27;
                        push(s*(7+3*j),5,-3-j*2);turn(-s*14);roll(s*(10+6*j+3*sway));tilt(202+4*j+3*sway);
                        curl(cloth,0,0,0,9,h+4*cos(j+beat),3.6,0);
                        if(j==2)curl(border,7*s,0,-3,1,h+4*cos(j+beat),1,0);
                        pop();
                    }
                }
                if(radiant){
                    badge(BLACK,s*12,24,8,3.6);badge(BLACK,s*12,24,8,2.41);
                    line(BLACK,s*12,19,7,s*8,16,8,1.1);
                    for(int j=0;j<4;j++)curl(j%2==0?FIRE:SUN,s*(13+j*2),3,-9,2.2,9+5*sin(j+beat),2,-s*43);
                }
                if(duel){
                    plate(coat,15*s,23,4,5,5,3,-s*31);
                    line(BRASS,s*13,27,4,s*19,22,5,.54);
                    line(BRASS,s*6,20,9,s*11,23,8,.73);
                }
                if(duel||kid)line(STEEL,s*5,28,7,0,19,10,.35);
            }
            if(kid||duel)box(ALLOY|0xb5a896,0,18,10,1.3,2,.5);
            if(ninja||sage){
                box(BLACK,0,16,9,2,12,1);
                line(STEEL,0,5,10,0,26,10,.4);
                if(sage){
                    line(WOOD,-11,4,8,10,30,8,2.6);
                    line(0xb51e21,-26,7,-9,26,7,-9,6);
                    for(int s=-1;s<=1;s+=2)line(0x293e25,s*19,7,-9,s*22,7,-9,6.3);
                }else for(int j=-5;j<=5;j++)oval(WHITE,j*1.72,26+.12*j*j,9-.15*j*j,1.2,3,1.55,-j*5);
            }
            if(radiant){badge(SUN,0,10,10,4.7);badge(SUN,0,10,10,2.7);
                for(int j=-2;j<=2;j++)bead(BRASS,j*2.3,22+abs(j)*.43,9.45,.78);}
        }
        push(0,2,0);scale(1,1,.76);disc(knight?0x623522:ranger?WHITE:BLACK,0,0,0,12.4,4);pop();
        if(knight||ranger){box(BRASS,0,2,9,3.4,2.15,1);box(knight?BROWN:RED,0,2,9.9,2.64,1.44,.5);}
    }

    private void visor(){
        shell(SILVER,0,0,0,10.6,10,10);
        shell(ALLOY|0x948981,0,-8.5,0,11,1,10.5);
        line(BLACK,0,-8,10,0,1,10,.36);
        for(int s=-1;s<=1;s+=2){
            shell(0x140f0f,s*3.5,9.9,0,1.8,.35,6.9);
            oval(0x1a110e,4.4*s,.7,9.88,3.86,2.42,.65,s*22);
            oval(FIRE,s*4.45,.52,10.35,2.45,1.56,.5,s*22);
            bead(GLOW|0xfff697,4.45*s,.62,10.81,.89);
            line(ALLOY|0x544741,s*.5,1,10.7,s*8,3.94,10,.65);
            for(int j=-1;j<=1;j+=2)bead(ALLOY|0xffe6b9,s*10.47,-6,6*j,.52);
        }
    }
    private void mask(){
        shell(0xb57b46,0,0,0,9.6,12,8.65);
        for(int j=0;j<5;j++)box(j%2==0?0xbb8249:0xd89f64,j*3.82-7.64,-.5,8.32,1.99,11+.44*sin(j*13),.55);
        ball(BLACK,-1,10,-1,10,5.7,10);oval(0x2b2526,2,10,7,10,1.15,8,-6);
        for(int s=-1;s<=1;s+=2){
            shell(BLACK,s*4.5,3,9.4,4.2,2.43,1.12);
            line(0x806f66,6*s,4,10.4,s*3,4,10.4,.29);
            line(BLACK,s*8,4,9,s*9.87,4,-1,.55);
            oval(0x563123,3*s,-4,9.5,3.8,1.4,.66,-s*11);
            line(BROWN,0,-7,9,3*s,-8,9,.47);
        }
        line(BLACK,-2,3,10,2,3,10,.6);bead(BROWN,-4,-1,9,.6);
    }
    private void human(){
        boolean specs=kid||duel;
        int brown=specs?0x291a18:0x653421;
        int locks=radiant?SUN:specs?0x281b1b:0x42231b;
        if(kid)size(1.22);else if(duel)size(1.05);
        push(0,0,0);scale(specs?.49:.445,.55,.5);face(skin);pop();
        ball(locks,0,5,-2,9.7,6.8,9.4);
        for(int s=-1;s<=1;s+=2){
            oval(locks,8.3*s,4,-.6,1.67,5,5,-s*9);
            if(specs||ranger){
                lock(locks,8*s,4,4.6,2,5,2.5,s*22);
                for(int j=0;j<4;j++)lock(tint(locks,1.16+j*.11),s*(1+2*j),8.3+cos(j),7.56-.19*j*j,2.36,4.33,2.32,s*29+13);
            }
        }
        ball(locks,0,1,-5,8,7,5);
        for(int s=-1;s<=1;s+=2){
            ball(skin,8.45*s,-1,0,1.25,2.45,1.5);
            if(!specs){
                oval(brown,s*4.6,-5.7,4.05,1.8,5,2,-s*49);
                oval(brown,2*s,-4,8,2.3,.74,.84,-s*14);
                if(!ranger)for(int j=0;j<3;j++)
                    line(brown,s*5,-1.78-j*.89,7.08,s*7.16,-1.1-j*1.25,5.12,.15);
            }
            push(3.64*s,0,7.78);turn(21*s);
            double h=(specs?1.86:1.07)*(1-.88*max(hit,ease((.12-abs((t+phase)%4.4-.12))/.07)));
            oval(brown,0,.25,.38,2.61,h+.28,.65,s*(specs?4:17));
            oval(WHITE,0,.06,.58,2.4,h,.62,s*(specs?4:17));
            ball(BLACK,-s*.3,0,1.12,1.16,h,.4);
            ball(radiant?FIRE:0x824021,-s*.3,-.2*h,1.4,.87,h*.72,.22);
            ball(BLACK,-s*.3,.09,1.5,.54,h*.64,.14);
            bead(WHITE,-s*.3-.39,h*.41,1.64,.31);
            oval(brown,0,2.37+.28*s*sway,.35,2.95,.7,.55,s*(specs?8:19));
            if(specs){
                for(int j=-1;j<=1;j+=2){
                    line(BLACK,-3,2.53*j,2,3,2.53*j,2,.49);
                    line(BLACK,j*3.1,-2.45,2,j*3.1,2.45,2,.49);
                }
                line(BLACK,s*3,1.5,2,s*5.2,1,-5,.5);
            }
            pop();
        }
        if(specs)line(BLACK,-1.36,1,10.6,1.36,1,10.6,.45);
        else ball(brown,0,-7.2,4.6,5.33,2.74,3.1);
        ball(tint(skin,.94),0,-2,8.55,1.06,1.2,1.1);
        if(kid)for(int s=-1;s<=1;s+=2)oval(0x3e2519,1.65*s,-3.7,8.3,2,.66,.7,-s*19);
        double smile=specs?1.34:ranger?1:.35;
        ball(0x481d1a,0,-5.14,7.94,3.08,smile+strike,.72);
        if(specs||ranger)ball(WHITE,0,-4.85,8.36,2.64,.6,.5);
        boolean band=!specs&&!ranger;
        for(int i=0;i<13;i++){
            push(0,6,0);turn(i*360./13);
            int col=radiant?(i%2==0?SUN:FIRE):tint(locks,1+.18*(i%4));
            if(band){tilt(28+11*sin(i));curl(col,0,0,3,3.5,13+2*cos(i*4),3.3,i%2==0?26:-15);}
            else lock(col,0,3,6.8,3.9,5+sin(i*13),3.65,27+17*sin(i));
            pop();
        }
        if(band){
            push(0,5.6,0);scale(1,1,.91);disc(radiant?0xe89b14:BLACK,0,0,0,10.17,4.4);pop();
            shell(radiant?BRASS:SILVER,0,5.66,8.79,5.66,2.18,.85);
            badge(BROWN,0,5.66,9.7,1.13);line(BROWN,.5,6.5,9.77,2.6,7.16,9.6,.23);
            for(int s=-1;s<=1;s+=2){
                bead(BLACK,s*4.6,5.7,9.62,.32);
                curl(radiant?SUN:BLACK,6,6,-6,1.37,19,1.35,-90+s*14+5*sway);
            }
        }
    }

    private void forearm(int s){
        boolean lead=s<0;
        double x=22*s,y=12,z=13,ex=21*s,ey=14,ez=4;
        if(knight){x=lead?-12:30;y=lead?1:10;z=lead?23:14;}
        if(duel||kid){
            x=lead?-23:12;y=lead?34:10;z=lead?12:16;
            ex=lead?-23:21;ey=lead?17:12;ez=8;
        }
        if(sage||ninja){
            x=lead?(sage?-20:-23):4;y=lead?(sage?4:29):21;z=lead?17:14;
            ey=lead?(sage?13:20):12;ez=9;
        }
        if(bag){x=lead?6:18;ex=lead?-22:27;ey=19;y=lead?16:23;z=lead?24:17;ez=10;}
        if(ranger){x=32*s;y=19;z=lead?7:19;ex=24*s;ey=22;ez=z*.42;}
        if(radiant){x=lead?-24:18;y=lead?21:beast?23:6;z=lead?16:21;}
        y+=1.05*sin(beat+s);
        boolean active=lead?(knight||ninja||duel||kid||radiant):ranger||bag||sage||beast;
        if(active){
            x+=-s*9*guard+(knight?19:-s*6)*strike;
            y+=guard*9+wind*(knight?28:6)+strike*6;
            z+=strike*16+guard*3-wind*6;ey+=wind*8+strike*6;
        }else{y+=guard*13+wind*4;z+=6*guard;x-=s*10*guard;}
        int cloth=fabric(),glove=knight?SILVER:ranger?WHITE:skin;
        int sleeve=bag?skin:knight?ALLOY|0x514842:cloth;
        muscle(sleeve,13*s,23,0,ex,ey,ez,5.6);
        bead(sleeve,ex,ey,ez,4.37);
        muscle(bag?skin:sage?BLACK:ranger?WHITE:cloth,ex,ey,ez,x,y,z,5);
        bead(cloth,14*s,22,0,6.45);
        if(knight){
            oval(ALLOY|0x706662,16*s,21,2,8.65,7.6,7.3,-s*28);
            oval(SILVER,16*s,23,2,8.5,8.45,7.33,-s*28);
            for(int j=0;j<3;j++)line(ALLOY|0x675c53,s*18,20-j*1.3,4,s*22,19-j*1.3,4,.42);
            line(SILVER,s*11,21,7,s*22,17,7,.83);
            plate(SILVER,ex,ey,ez+3,5.2,5,2.4,0);
        }
        if(ranger)oval(SCARLET,(ex+x)/2,(ey+y)/2,(ez+z)/2+4,2.4,4,.9,s*45);
        if(!bag)line(knight?SILVER:ranger||duel||kid?BRASS:BLACK,x+.26*(ex-x),y+.26*(ey-y),z+.26*(ez-z),
                x+.19*(ex-x),y+.19*(ey-y),z+.19*(ez-z),4.39);
        push(x,y,z);
        boolean sign=!lead&&(ninja||sage);
        boolean open=bag||(!lead&&beast)||lead&&(ninja||radiant);
        ball(glove,0,0,0,3.81,4.3,3.56);
        for(int j=0;j<4;j++){
            double a=(j-1.5)*1.46;
            if(open)taper(glove,a,1,2,a*2.36,7.55-abs(a)+s,5.5,1.05);
            else if(sign&&j<2)line(skin,a,2,2,a-1,9,2,.91);
            else ball(glove,a,-.6,2.6,1.05,2.6,1.59);
        }
        oval(glove,-s*3.1,1,2,1.53,2.7,1.6,-s*32);
        if(knight){
            for(int j=-1;j<=1;j++)line(ALLOY|0x706362,j*1.46,-2.3,3.5,j*1.46,.44,4,.17);
            line(ALLOY|0x756765,-3,3,2,3,3,2,.46);
        }
        if(lead){
            if(knight)sword();
            if(ninja||radiant)vortex(paths?BLUE:beast?0x692982:ICE);
            if(duel||kid)duelCard();
        }else{
            if(paths){roll(-52);line(BLACK,0,-37,0,0,38,0,1.7);badge(BLACK,0,43,0,5.5);}
            if(duel||kid)disk();
        }
        pop();
    }


    private void cape(){
        for(int j=-4;j<=4;j++){
            double f=sin(beat+j*.84);
            push(2.7*j,25,-9);turn(3+2*j);tilt(-45+4*f);roll(-75+j*4+9*sway);
            curl(j%2==0?0xe62a2e:0xa2111f,0,0,0,7.1,54+5*f,3.8,0);pop();
        }
    }
    private void sword(){
        turn(-19);roll(-117+wind*67+strike*36+guard*23);
        line(BROWN,0,-14,0,0,7,0,1.58);
        jewel(BRASS,0,-14,0,2.09);
        for(int j=0;j<4;j++)disc(0x91523a,0,-11+j*1.8,0,1.76,.44);
        line(BRASS,-7,5,0,7,5,0,1.6);
        for(int s=-1;s<=1;s+=2)taper(BRASS,6*s,5,0,8*s,8,0,1.68);
        bead(BRASS,0,5,0,3.3);bead(RED,0,5,3,1.59);
        thorn(FIRE,0,7,0,0,48,0,6.2);
        for(int i=0;i<17;i++){
            push(0,7+i*1.36,0);turn(i*137+beat*18);
            curl(i%2==0?FIRE:SUN,3.42,0,0,2.86,15+6*sin(beat*3+i),2.4,16*sin(beat+i));pop();
        }
        thorn(GLOW|0xffef6e,0,7,5.2,0,46,0,2.45);
    }
    private void helmet(){
        push(26,83+2*sway,-5);turn(-29+6*sway);roll(-19);
        ball(SCARLET,0,0,0,8.8,9,8.7);
        shell(SILVER,0,-.2,4,8,3.7,4.62);
        shell(SATIN|0x16121a,0,.46,4.5,8.3,2.73,4.52);
        plate(SILVER,0,-5,6,5,3.18,2.8,0);
        line(BLACK,-2,-5,8.5,2,-5,8.5,.37);
        for(int s=-1;s<=1;s+=2)oval(BLACK,s*5,5,5,2,.67,1.4,31*s);
        pop();
    }
    private void duelCard(){
        push(-1,7,.5);size(1.16);turn(21);roll(19);
        box(BRASS,0,0,0,3.17,4.63,.28);box(0x341a11,0,0,0,2.9,4.33,.36);
        for(int j=0;j<3;j++)oval(j%2==0?0x944210:0x29160f,0,0,.39+j*.1,2.4-.51*j,3.2-.51*j,.12,26);
        pop();
    }
    private void disk(){
        push(7,1,5);size(1.18);turn(-7);roll(9+strike*18);
        int rim=kid?SILVER:BRASS, inset=kid?SCARLET:0x482779;
        bead(rim,0,0,0,5.6);ball(inset,0,0,3,5,5,2);
        jewel(kid?SILVER:GLOW|0xc659ff,0,0,5,2.8);
        for(int s=-1;s<=1;s+=2){
            push(0,-5,0);roll(s<0?5:29);
            box(rim,s*9,0,0,10,3.84,1.4);box(kid?0x757983:BLACK,s*9,0,1.3,9.5,3.3,.52);
            for(int j=0;j<3;j++){
                double a=s*(3+j*5.5);
                box(rim,a,0,2,2.37,3,.32);box(kid?0x244b88:0x633274,a,0,2.24,2,2.46,.29);
                jewel(kid?WHITE:LIGHT,a,0,2.6,.75);
            }pop();
        }pop();
    }
    private void vortex(int color){
        push(-4,4,6);roll(t*156);
        int deep=ninja?0x147bc1:paths?0x23366d:0x32123e;
        ball(deep,0,0,0,8,8,8);
        for(int j=0;j<4;j++)badge(j%2==0?deep:color,0,0,5+j,7-j*1.35);
        ball(ninja?ICE:GLOW|0xfff4c2,0,0,7,3,3,2);
        for(int j=0;j<8;j++){
            curl(j%2==0?(ninja?BLUE:SUN):color,0,-4,7,1.16,14,.89,-34);
            curl(ninja?BLUE:SUN,5,0,1,.87,13+3*cos(j*4),2,25);
            roll(45);
        }pop();
    }
    private void spiral(int color,double radius,double height,int loops){
        for(int j=0;j<loops;j++)for(int k=0;k<2;k++){
            push(0,3+j*height*.51,0);turn(beat*22+180*k+17*j);
            int count=small?18:28;
            for(int i=0;i<count;i++){
                double a=2*PI*i/count,b=2*PI*(i+1.04)/count;
                double r=radius+2.4*sin(2*a),q=radius+2.4*sin(2*b);
                line(k==0?color:bag?GLOW|0xffeba1:ICE,r*cos(a),height*a/(2*PI),r*sin(a),
                        q*cos(b),height*b/(2*PI),q*sin(b),.21+(k==0?1.22:.46)*sin(a*.5));
            }pop();
        }
    }
    private void fox(){
        for(int j=-4;j<=4;j++){
            push(0,4,-17);turn(j*8);roll(-j*10+3*sin(beat+j));
            curl(FIRE,0,0,0,13,108-12*abs(j),10,0);
            curl(SUN,0,0,6,9,98-12*abs(j),7,0);
            for(int i=0;i<4;i++){
                double h=7+i*(18-2*abs(j));
                curl(i%2==0?SUN:FIRE,8,h,8,5,29+6*sin(i+beat*2),3,-19);
            }pop();
        }
        push(27,91+2*sway,-12);turn(34+12*sway);tilt(18);
        ball(FIRE,0,0,0,13,13,12);ball(SUN,0,-3,10,7,5,9);
        ball(0x982910,0,-2,18,3,2,2);
        ball(0x77210e,0,-7,10,5,2+strike,6);
        for(int s=-1;s<=1;s+=2){
            thorn(SUN,s*8,7,0,s*15,24,-3,6.6);thorn(FIRE,s*8,7,4,s*15,22,-2,4);
            oval(BLACK,s*6,2,10,5.3,1.98,1,33*s);
            oval(GLOW|0xffee8c,s*5,2,11,2.4,.74,.7,33*s);
            thorn(WHITE,s*4,-5,14,s*3,-9,14,1.22);
            for(int j=0;j<3;j++)curl(j%2==0?SUN:FIRE,9*s,3-j*5,1,6,17,6,-s*76);
        }pop();
    }
    private void toad(){
        int moss=0x76762c,shade=0x494921;
        ball(shade,0,14,-3,35,15,22);ball(0xad753e,0,12,6,32,11,20);
        ball(moss,0,21,3,34,13,22);
        ball(0x412118,0,15,16,31,3,11);ball(moss,0,19,14,32,5.55,14);
        for(int s=-1;s<=1;s+=2){
            ball(moss,s*22,26,8,10,9,12);
            ball(0xe07719,s*22,25,17,6.32,5,4.6);
            oval(BLACK,s*22,25,21,5.1,1.03,1.2,s*11);
            bead(WHITE,s*20,26,22,.8);
            oval(shade,22*s,30,18,10.9,2.65,5,s*23);
            bead(shade,6*s,21,27,1);
            muscle(shade,27*s,17,0,34*s,4,12,9.6);ball(moss,32*s,5,14,7,5,9);
            for(int j=0;j<4;j++)taper(0x886332,29*s,4,16,(19+j*4)*s,1.88,27-j,2.45);
            for(int i=0;i<10;i++)bead(i%2==0?0x969345:shade,s*(30+2*sin(i)),17+4*cos(i*1.4),i*1.61,1.18);
        }
    }


    private void portal(){
        tilt(-hit*12);
        box(0x251058,0,45,-6,27,43,3);
        push(0,46,-2);scale(.67,1.1,1);roll(t*34);
        for(int j=0;j<6;j++)badge(j%2==0?GLOW|0xb847ff:BLUE,0,0,0,6+j*5+sin(beat+j));pop();
        for(int j=0;j<28;j++)bead(j%3==0?ICE:VIOLET,24*cos(j*11),46+37*sin(j*7),-1,.41+.31*sin(j+t*3));
        for(int s=-1;s<=1;s+=2){
            line(0x562c18,s*28,4,0,s*28,78,0,6.63);
            for(int j=0;j<6;j++){
                line(j%2==0?0x914a23:BROWN,28*s+5*sin(j),4,5*cos(j),28*s+5*sin(j+1),80,5*cos(j+1),1.82);
                taper(WOOD,s*28,14,0,s*(31+10*sin(j*5)),3,17*cos(j),4.6);
            }
            for(int j=0;j<9;j++){
                double u=j*PI/17;
                ball(j%2==0?0x54842b:0x90ae2c,s*27*cos(u),78+12*sin(u),4,6,6,6);
                lock(0x94bb33,s*28*cos(u),75+12*sin(u),8,2,6,2,j*91);
            }
            for(int j=0;j<3;j++){
                double x=s*(2+j*9);
                curl(WOOD,x,85,3,4,18-j*2,4,-s*j*17);
                jewel(BRASS,x,93-j,7,2.8);jewel(GREEN,x,93-j,8,2.1);
            }
            double y=47+2*sway+14*strike+guard*8;
            line(WOOD,s*31,34,0,s*39,y,9,5.62);
            push(39*s,y,9);ball(WOOD,0,0,0,6,7,5);
            for(int j=0;j<4;j++)ball(0xa46836,0,4-j*2.86,3,5.68,1.82,2.34);
            line(WOOD,s*3,2,1,s*4,13,1,2.22);
            for(int j=0;j<4;j++)badge(BRASS,0,-6-3*j,0,2.16);
            line(BRASS,0,-16,0,0,-23,0,.86);box(BRASS,1,-22,0,1.99,1,.65);pop();
        }
        push(-25,0,5);scale(.83,1,1);turn(-29-49*strike+5*guard-2*sway);
        for(int i=0;i<7;i++)box(i%2==0?0x965428:0x79401f,3.5+i*7,43,0,3.5,40,3.2);
        for(int j=0;j<3;j++){
            box(BRASS,24.5,10+j*29,3,25,2.1,1);
            for(int s=-1;s<=1;s+=2)bead(BRASS,24+20*s,10+j*29,4,1.3);
        }
        push(24,59,4);size(1.04);face(0xa86532);
        for(int s=-1;s<2;s+=2){
            oval(BROWN,s*10,7,14,8,2,2,s*12);
            oval(WHITE,s*8,0,16,5,2.36,2,0);bead(0x4b2314,s*8,0,17,2.56);
            bead(WHITE,s*8-1,.67,19,.74);
            for(int j=-1;j<=1;j+=2){
                line(BLACK,s*2,j*5,18,s*15,j*5,16,1.12);
                line(BLACK,s*(8.5+6.5*j),-5,17-j,s*(8.5+6.5*j),5,17-j,1.12);
            }
            for(int j=0;j<5;j++)lock(j%2==0?BROWN:WOOD,s*(4+j*4),16-j*2,10-j,4,9,5,-s*29);
        }
        line(BLACK,-2,2,18,2,2,18,1);
        for(int s=-1;s<=1;s+=2){
            for(int i=0;i<4;i++)curl(i%2==0?0x85451f:0xd08740,s*(10+i*1.5),-12+i,12-i,1.65,6,1.15,-s*26);
            for(int i=0;i<2;i++)badge(0x552918,s*13,-27,0,6-i*3);
        }
        ball(0xba7849,0,-4,17,3,3.7,3);
        ball(BROWN,0,-9,15,9,4,2.2);ball(WHITE,0,-8,16,8,2,2);
        pop();badge(BRASS,24,29,5,6);bead(BRASS,24,35,5,3);pop();
        for(int j=0;j<2;j++){
            double r=5-j*1.8;
            ball(SATIN|0x95d513,-28+10*j,4,21,r,r*(.85+.12*sway),r);
            for(int s=-1;s<=1;s+=2)bead(BLACK,-28+10*j+s*r*.4,4,21+r*.89,r*.14);
        }
    }
}
