package com.fatgoats.tcg;

import com.fatgoats.tcg.client.render.summon.Rift;
import com.fatgoats.tcg.client.render.FlightFrame;
import net.minecraft.world.phys.Vec3;
import com.fatgoats.tcg.data.ModCards;
import static com.fatgoats.tcg.data.FlightSequence.*;

public final class FlightCheck {
    private static void cameras() {
        Vec3 eye=new Vec3(32,71.62,-14);
        for(boolean right:new boolean[]{false,true})for(int yaw=-180;yaw<180;yaw+=15){
            Launch aim=new Launch(yaw,0,right);
            Vec3 forward=Vec3.directionFromRotation(0,yaw);
            Vec3 side=Vec3.directionFromRotation(0,yaw+90);
            Vec3 rear=eye.add(forward.scale(-4)),front=eye.add(forward.scale(4));
            assert steer(yaw,0,0)==yaw;
            assert Math.abs(steer(yaw,-1,0)-yaw)<=9;
            for(boolean back:new boolean[]{false,true})for(int tick=1;tick<END;tick++){
                float progress=lift(back,tick);
                FlightFrame first=FlightFrame.at(aim,progress,eye,eye);
                Vec3 offset=first.card().subtract(eye);
                assert offset.dot(forward)>.55 && offset.dot(side)*aim.side()>.41;
                for(Vec3 camera:new Vec3[]{eye,rear,front,eye.add(side.scale(6))}){
                    var frame=FlightFrame.at(aim,progress,eye,camera);
                    assert frame.card().distanceToSqr(first.card())<1e-8;
                    assert frame.normal().dot(camera.subtract(frame.card()).normalize())>.999;
                    assert frame.right().cross(frame.up()).dot(frame.normal())>.999;
                    if(progress!=1)continue;
                    // Project both card edges into the default 70-degree, 16:9 cameras.
                    for(double edge:new double[]{-.555,.555}){
                        Vec3 ray=frame.local(edge,0,0).subtract(camera);
                        if(camera==rear)assert Math.abs(ray.dot(side))*4/ray.dot(forward)>.30 : "behind head";
                        if(camera==eye || camera==front || camera==rear)
                            assert Math.abs(ray.dot(side))<Math.abs(ray.dot(forward))*1.24 : "outside frame";
                    }
                    Vec3 grip=frame.local(aim.side()*.01*Rift.GRIP_X,-.03,.05+.01*Rift.GRIP_Z);
                    assert grip.distanceToSqr(camera)<frame.card().distanceToSqr(camera);
                    Vec3 ray=grip.subtract(camera);
                    if(camera==front || camera==eye || camera==rear)
                        assert Math.abs(ray.dot(side))+.18<Math.abs(ray.dot(forward))*1.24 : "recall clipped";
                    if(camera==rear)assert Math.abs(ray.dot(side))*4/ray.dot(forward)>.3 : "grip behind head";
                }
            }
        }
        for(int tick=FLY;tick<FLY+360;tick++)assert size(false,tick)==1;
        System.out.println("Verified both casting hands through 24 headings in first person, both F5 views and a side view.");
    }

    public static void main(String[] args) {
        cameras();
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
