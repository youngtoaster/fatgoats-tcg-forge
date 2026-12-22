package com.fatgoats.tcg.client.render.summon;

import static java.lang.Math.*;
import com.fatgoats.tcg.data.FlightSequence;
import static com.fatgoats.tcg.data.FlightSequence.*;

/** Card-local space. The tear, hand and fighter use the same grip point in hundredths of a block. */
public final class Rift extends Sculpt {
    private static final int VOID=0x120a26, BLUE=0x7646de, ICE=0x98faff, PALM=0x493292;
    public static final double GRIP_X=51,GRIP_Z=62;
    private Rift(Sink sink){super(sink,false);}

    public static void draw(Sink sink,int color,boolean returning,float age){
        Rift r=new Rift(sink);
        r.tear(color,returning,age);
        if(returning && reach(age)>.001)r.hand(color,reach(age),grasp(age));
        r.balanced();
    }
    private void tear(int color,boolean returning,float t){
        double open=opening(returning,t);
        if(open<=.001)return;
        push(0,-3,5);roll(-16);
        // Zip the cut from top to bottom before the two lips peel apart.
        double cut=FlightSequence.ease(t,9,14);
        double lastX=0,lastY=56,lastW=.15;
        for(int j=1;j<=12;j++){
            double y=56-j*9*cut;
            double x=(j%2==0?-2.5:2.5)*sin(j*.74);
            double w=.15+open*(22+3*sin(j*2+t*.7))*sin(PI*j/12);
            double dx=x-lastX,dy=y-lastY;
            push((x+lastX)/2,(lastY+y)/2,0);
            roll(atan2(dx,-dy)/RAD);
            box(VOID,0,0,0,(lastW+w)*.53,abs(dy)*.68+.4,1.3);
            pop();
            for(int s=-1;s<=1;s+=2){
                line(j%2==0?BLUE:color,lastX+s*lastW,lastY,2,x+s*w,y,2,2.6*open);
                line(ICE,lastX+s*lastW,lastY,4,x+s*w,y,4,1.05*open);
            }
            lastX=x;lastY=y;lastW=w;
        }
        pop();
        for(int j=0;j<18;j++){
            double p=(t*.064+j*.618)%1;
            double a=j*2.4+t*.08;
            double d=(returning?1-p:p)*60+16;
            push(d*cos(a),d*sin(a),9+d*.29);
            roll(a/RAD);size(open*(.25+sin(PI*p)));
            plate(j%3==0?ICE:color,0,0,0,1.9,5,1,90);
            pop();
        }
        if(!returning) {
            double burst=FlightSequence.ease(t,15,27);
            if(burst>0 && burst<1){
                push(0,0,7+burst*38);roll(t*4);
                badge(ICE,0,0,0,9+burst*56);
                for(int j=0;j<11;j++){
                    thorn(j%2==0?color:WHITE,0,burst*48,0,0,burst*48+26*(1-burst),7,2.4*(1-burst));
                    roll(360./11);
                }
                pop();
            }
        }
    }

    private void hand(int color,double extend,double close) {
        // Reach out of the slit, uncurl four fingers behind the model, then
        // close them around its right side as the opposing thumb folds in.
        push(0,-3,5);size(extend);
        taper(VOID,0,0,0,14,-10,22,16);
        taper(PALM,12,-10,21,GRIP_X-6,-7,42,13);
        for(int i=0;i<3;i++)
            line(i==1?GOLD:BLUE,14+7*i,-10+i,23+5*i,17+7*i,-9+i,26+5*i,13-i*.8);
        for(int j=-1;j<=1;j++)line(ICE,5+j*4,3,10,32+j*4,2,35,1.05);
        push(GRIP_X,0,GRIP_Z-5);
        ball(PALM,0,-2,-15,22,19,11);
        oval(BLUE,9,-5,-11,13,17,7,-21);
        // Thumb swings around the bottom edge in front of the miniature.
        push(-12,-9,-13);turn(-44+29*close);
        taper(PALM,0,0,0,0,-7,19,8);
        push(0,-7,18);turn(12+52*close);
        taper(BLUE,0,0,0,0,3,17,7);line(GOLD,0,1,4,0,1.5,7,6.8);
        thorn(ICE,0,3,16,3,6,24,4.6);
        pop();pop();
        for(int j=0;j<4;j++){
            double length=17-abs(1-j)*2;
            push(11,13-j*8,-14);
            turn(55-31*close);tilt((j-1.5)*(13-8*close));
            line(PALM,0,0,0,0,0,length,5.2);
            push(0,0,length);turn(-17-close*32);bead(BLUE,0,0,0,5.45);
            taper(PALM,0,0,0,0,0,length,4.9);
            line(j%2==0?color:GOLD,0,0,3,0,0,5,5.1);
            push(0,0,length);turn(-20-close*45);bead(BLUE,0,0,0,4.2);
            taper(BLUE,0,0,0,0,0,10,4.2);
            thorn(ICE,0,0,8,-4,0,18,3.4);
            pop();pop();pop();
        }
        pop();pop();
    }
}
