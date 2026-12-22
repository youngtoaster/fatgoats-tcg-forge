package com.fatgoats.tcg;

import com.fatgoats.tcg.data.SummonSequence;
import static com.fatgoats.tcg.data.SummonSequence.*;
import static java.lang.Math.*;

final class SequenceCheck {
    private static void facing(float yaw,float dx,float dz) {
        double dot=sin(toRadians(yaw))*dx+cos(toRadians(yaw))*dz;
        assert dot/hypot(dx,dz)>.99999 : "wrong facing "+yaw;
    }
    static void run() {
        assert elapsed(-1,0)==READY && elapsed(0,0)==0 && elapsed(0,READY)==READY;
        var track=new Track();
        assert !track.frame(500,0).active();
        track.update(1,0,500);
        track.update(1,0,505);
        assert track.frame(505,.5f).age()==5.5f;
        track.update(2,RISE,600);
        assert track.frame(600,0).visible();
        track.update(1,READY,601);
        assert track.frame(601,0).age()==RISE+1;
        track.update(2,READY,602);
        assert !track.frame(602,0).active();
        var late=new Track();
        late.update(9,READY,10);
        assert !late.frame(10,0).active();
        float previousSlide=0,previousTurn=0;
        for(int frame=0;frame<=READY*10;frame++){
            float tick=frame/10f;
            var f=new SummonSequence(tick);
            assert f.active()==(tick<READY);
            assert f.slide()>=previousSlide && f.turn()>=previousTurn;
            previousSlide=f.slide();previousTurn=f.turn();
            assert f.visible()==(tick>=RISE);
            if(tick<=DISPLAY)assert f.tilt()==0 && !f.visible();
            if(tick>=LANDED)assert f.tilt()==-90 && abs(f.y()-.036f)<.0001;
            if(tick<RISE)assert f.spawn()==0;
            if(tick>=PRESENT)assert f.spawn()==1;
            double bottom=f.y()-f.scale()*(.5*abs(cos(toRadians(f.tilt())))+.014*abs(sin(toRadians(f.tilt()))));
            assert bottom>.01 : "intersected mat "+tick;
            assert f.x(true)==-f.x(false) && f.z(true)==-f.z(false);
            for(boolean a:new boolean[]{true,false}){
                float side=a?-1:1;
                float x=side*SLOT_X,z=side*SLOT_Z;
                if(tick>=LANDED)assert abs(f.x(a)-x)<.0001 && abs(f.z(a)-z)<.0001;
                float target=(float)toDegrees(atan2(-x,-z));
                float yaw=f.yaw(a,target);
                if(tick<=TURN)facing(yaw,-x,side*PAD-z);
                if(tick>=READY)facing(yaw,-x,-z);
            }
        }
        System.out.println("Verified reveal, landing clearance, rise, owner and rival facings, and late tracking.");
    }
}
