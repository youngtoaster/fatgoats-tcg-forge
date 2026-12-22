package com.fatgoats.tcg;

import com.fatgoats.tcg.client.render.summon.Rift;
import com.fatgoats.tcg.data.ModCards;
import static com.fatgoats.tcg.data.FlightSequence.*;

public final class FlightCheck {
    public static void main(String[] args) {
        for(var c:ModCards.ALL) {
            assert ModCards.ALL.get(c.index())==c;
            assert c.index()/16<3;
        }
        assert !vacant(false,RIP-1) && vacant(false,RIP);
        assert vacant(true,CAPTURE-1) && !vacant(true,CAPTURE);
        assert grasp(GRAB+1)==1 && reach(GRAB)==1 && reach(CAPTURE)==0;
        for(boolean back:new boolean[]{false,true})for(int i=0;i<=FLY*4;i++){
            float age=i*.25f;
            int[] count={0};
            Rift.draw((x,y,z,nx,ny,nz,rgb)->{
                assert Float.isFinite(x+y+z+nx+ny+nz);
                assert Math.abs(nx*nx+ny*ny+nz*nz-1)<.002;
                count[0]++;
            },0x9945ef,back,age);
            assert count[0]%4==0 && count[0]<32000;
            if(age==GRAB)assert count[0]>1000;
            if(age>=END)assert count[0]==0 && lift(back,age)==0;
            if(back && age>=CAPTURE)assert size(true,age)==0;
        }
        System.out.println("Verified summon and recall mesh, pose timing and landscape indices.");
    }
}
