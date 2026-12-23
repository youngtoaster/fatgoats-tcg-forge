package com.fatgoats.tcg;

import com.fatgoats.tcg.client.render.summon.Sculpt;
import com.fatgoats.tcg.client.render.summon.Summons;
import com.fatgoats.tcg.data.ModCards;
import java.util.HashSet;
import java.util.Set;

/** Exercise the actual vertex stream on both render paths without opening an OpenGL context. */
final class SummonCheck implements Sculpt.Sink {
    private long signature;
    private int count;
    private float top;
    private String current;
    private final float[][] quad=new float[4][6];

    @Override public void vertex(float x,float y,float z,float nx,float ny,float nz,int color) {
        assert Float.isFinite(x+y+z) && Math.abs(x)<6 && Math.abs(y)<6 && Math.abs(z)<6;
        // The summon origin sits 0.05 blocks above the play surface.
        assert y>=-.04f : current+" below table surface at "+y;
        assert Math.abs(nx*nx+ny*ny+nz*nz-1)<.001f;
        assert (color & 0xff000000)==0;
        float[] v=quad[count%4];
        v[0]=x;v[1]=y;v[2]=z;v[3]=nx;v[4]=ny;v[5]=nz;
        if(count%4==3) {
            // Use both diagonals because cone caps have a repeated corner.
            float ax=quad[2][0]-quad[0][0],ay=quad[2][1]-quad[0][1],az=quad[2][2]-quad[0][2];
            float bx=quad[3][0]-quad[1][0],by=quad[3][1]-quad[1][1],bz=quad[3][2]-quad[1][2];
            float d=0;
            for(float[] p:quad)d+=(ay*bz-az*by)*p[3]+(az*bx-ax*bz)*p[4]+(ax*by-ay*bx)*p[5];
            assert d>=-1e-5f : "Face winding disagrees with surface normal";
        }
        top=Math.max(top,y);
        signature=31*signature+Float.floatToIntBits(x);
        signature=31*signature+Float.floatToIntBits(y);
        signature=31*signature+Float.floatToIntBits(z);
        count++;
    }

    private long pose(String id,boolean screen,double t,double entry,double attack,double recoil,boolean defense) {
        signature=0;count=0;top=0;current=id;
        Summons.draw(id,this,screen,t,entry,attack,recoil,defense);
        assert count>1000 && count%4==0 && count<65000 : id+" vertex count "+count;
        if(screen)assert count<48000 : id+" video wall budget "+count;
        if(entry==1 && attack==0 && recoil==0 && !defense)
            assert top>.85 && top<2.2 : id+" height "+top;
        return signature;
    }
    /** Classpath starts with the assembled mod, then tests and Forge dependencies. */
    public static void main(String[] args) {
        for (Class<?> type : new Class<?>[]{Summons.class, Sculpt.class, ModCards.class,
                com.fatgoats.tcg.client.render.summon.Rift.class}) {
            String source=type.getProtectionDomain().getCodeSource().getLocation().getPath();
            assert source.endsWith(".jar") && source.contains("fatgoats-1.20.1-") : source;
        }
        run();
        // Exercise the original release's rift against the updated surface primitives.
        for (int i=0;i<60;i++) {
            com.fatgoats.tcg.client.render.summon.Rift.draw((x,y,z,nx,ny,nz,rgb)->{
                assert Float.isFinite(x+y+z+nx+ny+nz);
            },0xa671ff,true,i);
        }
        System.out.println("Verified packaged roster, figures and original companion rift.");
    }
    static void run() {
        assert Summons.count()==ModCards.ALL.size();
        var check=new SummonCheck();
        for(boolean screen:new boolean[]{false,true}) {
            Set<Long> distinct=new HashSet<>();
            for(var card:ModCards.ALL) {
                String id=card.id();
                long idle=check.pose(id,screen,2,1,0,0,false);
                assert distinct.add(idle) : "Duplicate geometry "+id;
                assert idle==check.pose(id,screen,2,1,0,0,false);
                assert idle!=check.pose(id,screen,3,1,0,0,false) : id+" idle";
                assert idle!=check.pose(id,screen,2,1,0,0,true) : id+" guard";
                assert idle!=check.pose(id,screen,2,1,0,.85,false) : id+" recoil";
                for (int i=0;i<=32;i++) {
                    double f=i/32.;
                    check.pose(id,screen,8*f,1,0,0,false);
                    check.pose(id,screen,8*f,1,f,0,false);
                    check.pose(id,screen,8*f,1,0,f,false);
                    check.pose(id,screen,8*f,1,0,0,true);
                    check.pose(id,screen,8*f,f,0,0,false);
                }
                for(double f:new double[]{0,.25,.65})assert idle!=check.pose(id,screen,2,f,0,0,false) : id+" entry";
                for(double f:new double[]{.1,.4,.75})assert idle!=check.pose(id,screen,2,1,f,0,false) : id+" attack";
            }
        }
        System.out.println("Verified distinct, animated 3D geometry for "+Summons.count()+" cards on the table and screens.");
    }
}
