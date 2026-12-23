package com.fatgoats.tcg.client.render.summon;

import org.joml.Matrix4f;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** A miniature sculpt in local coordinates. +Y up, +Z towards the rival, one unit about 1/70 block.
 * Unit meshes are shared across all fighters. Each segment is emitted as a group of four vertices. */
public class Sculpt {
    static final int BEARD=1, CURLS=2, SPECS=4, LONG=8, SHADES=16, BALD=32;
    public interface Sink {
        void vertex(float x,float y,float z,float nx,float ny,float nz,int color);
    }

    static final int INK=0x19172a, WHITE=0xfff8e9, GOLD=0xffbb38, LIGHT=0xffed89, STEEL=0x98abce,
            SKY=0x46dcff, RED=0xc52a43, DARK=0x372039, WOOD=0x804531, GREEN=0x49af76, VIOLET=0xb378ff;
    static final double RAD=PI/180;
    static int tint(int c,double a) {
        return (int)min(255,((c>>16)&255)*a)<<16 | (int)min(255,((c>>8)&255)*a)<<8 | (int)min(255,(c&255)*a);
    }
    static double ease(double f) { f=max(0,min(1,f)); return f*f*(3-2*f); }

    private static final class Mesh {
        final float[] data;
        int at;
        Mesh(int count){ data=new float[count*24]; }
        void point(double x,double y,double z,double nx,double ny,double nz) {
            data[at++]=(float)x; data[at++]=(float)y; data[at++]=(float)z;
            data[at++]=(float)nx; data[at++]=(float)ny; data[at++]=(float)nz;
        }
        static double signed(double x,double e) {return copySign(pow(abs(x),e),x);}
        // Sweep elliptical cross-sections upward. Each station is y, half width,
        // half depth, lateral offset, depth offset. Tilt normals with the profile.
        static Mesh loft(int sides,double... stations) {
            int last=stations.length-5;
            Mesh m=new Mesh(sides*(last/5));
            for(int i=0;i<sides;i++)for(int j=0;j<last;j+=5)for(int k=0;k<4;k++){
                int p=j+(k==1||k==2?5:0);
                double a=(i+(k>=2?1:0))*2*PI/sides,x=cos(a),z=sin(a);
                int lo=max(0,p-5),hi=min(last,p+5);
                double dx=x*(stations[hi+1]-stations[lo+1])+stations[hi+3]-stations[lo+3];
                double dz=z*(stations[hi+2]-stations[lo+2])+stations[hi+4]-stations[lo+4];
                double nx=x*stations[p+2],nz=z*stations[p+1];
                m.point(x*stations[p+1]+stations[p+3],stations[p],z*stations[p+2]+stations[p+4],
                        nx,-(dx*nx+dz*nz)/(stations[hi]-stations[lo]),nz);
            }
            return m;
        }
        static Mesh orb(int n,int rows,double e) {
            Mesh m=new Mesh(n*rows);
            for(int i=0;i<n;i++) for(int j=0;j<rows;j++) for(int k=0;k<4;k++) {
                double u=(i+(k>=2?1:0))*2*PI/n, v=(j+(k==1||k==2?1:0))*PI/rows-PI/2;
                double x=cos(v)*cos(u),y=sin(v),z=cos(v)*sin(u);
                m.point(signed(x,e),signed(y,e),signed(z,e),signed(x,2-e),signed(y,2-e),signed(z,2-e));
            }
            return m;
        }
        static Mesh tube(int n,double tip) {
            Mesh m=new Mesh(n*3);
            for(int i=0;i<n;i++) {
                double u=i*2*PI/n,v=(i+1)*2*PI/n,x=cos(u),z=sin(u),a=cos(v),b=sin(v);
                m.point(x,0,z,x,1-tip,z);m.point(x*tip,1,z*tip,x,1-tip,z);
                m.point(a*tip,1,b*tip,a,1-tip,b);m.point(a,0,b,a,1-tip,b);
                m.point(0,0,0,0,-1,0);m.point(x,0,z,0,-1,0);m.point(a,0,b,0,-1,0);m.point(0,0,0,0,-1,0);
                m.point(0,1,0,0,1,0);m.point(a*tip,1,b*tip,0,1,0);m.point(x*tip,1,z*tip,0,1,0);m.point(0,1,0,0,1,0);
            }
            return m;
        }
        static Mesh torus(int n,double thickness) {
            Mesh m=new Mesh(n*5);
            for(int i=0;i<n;i++) for(int j=0;j<5;j++) for(int k=0;k<4;k++) {
                double u=(i+(k>=2?1:0))*2*PI/n, v=(j+(k==1||k==2?1:0))*2*PI/5;
                double r=1+cos(v)*thickness;
                m.point(r*cos(u),sin(v)*thickness,r*sin(u),cos(u)*cos(v),sin(v),sin(u)*cos(v));
            }
            return m;
        }
    }
    private static final Mesh BALL=Mesh.orb(12,8,1), SMALL=Mesh.orb(8,5,1), DOT=Mesh.orb(6,4,1), MINI=Mesh.orb(5,3,1),
            CUBE=Mesh.orb(8,4,.22),CYL=Mesh.tube(9,1), POINT=Mesh.tube(7,.01), TAPER=Mesh.tube(10,.62),
            RING=Mesh.torus(20,.077),THIN=Mesh.torus(24,.034), GEM=Mesh.orb(5,2,1);

    // Shared meshes. The smaller profile is also used by the six-member squad.
    private static Mesh portrait(int n) {
        return Mesh.loft(n,-16,.1,.1,0,4, -15,8,9,0,3, -11,15,13,0,2,
                -5,19,16,0,1, 4,19.3,16,0,0, 12,16,14,0,-1, 17,10,9,0,-2, 19,.1,.1,0,-2);
    }
    private static final Mesh FACE=portrait(16), MINI_FACE=portrait(10),
        JACKET=Mesh.loft(12,23,.1,.1,0,0,24,15,10,0,0,32,12,9,0,0,46,17,12,0,0,
                51,18,11,0,-1,55,10,8,0,-1,57,.1,.1,0,0),
        LOCK=Mesh.loft(8,-1,.015,.015,.94,.15,-.45,.56,.62,.12,0,.23,1,1,-.18,0,.74,.79,.77,-.08,0,1,.03,.03,0,0),
        PLATE=Mesh.loft(8,-1,.02,.02,0,0,-.25,.76,.78,0,.36,.45,1,1,0,0,.88,.72,.58,0,-.25,1,.03,.03,0,-.4),
        BOOT=Mesh.loft(10,-4,.1,.1,0,2,-3.8,6.8,10,0,2,1,6.6,10,0,2,4,6,6,0,0,8,6,5,0,0,8.2,.1,.1,0,0);
    void face(int color){ surface(small?MINI_FACE:FACE,color); }
    void jacket(int color){surface(JACKET,color);}
    void boot(int color){surface(BOOT,color);}
    void lock(int color,double x,double y,double z,double a,double b,double d,double angle) {
        push(x,y,z);roll(angle);scale(a,b,d);surface(LOCK,color);pop();
    }
    void plate(int color,double x,double y,double z,double a,double b,double d,double angle) {
        push(x,y,z);roll(angle);scale(a,b,d);surface(PLATE,color);pop();
    }
    // Surface flags stay local. The Minecraft vertex sink always receives 24-bit RGB.
    static final int ALLOY=1<<24, GLOW=2<<24, SATIN=3<<24;
    static final int SILVER=ALLOY|0xbdbec7, BRASS=ALLOY|0xfbb338;
    private static final Mesh LIMB=Mesh.loft(12,0,.04,.04,0,0, .058,.73,.73,0,0, .25,1,.96,0,0,
            .53,.94,.91,0,0, .85,.71,.7,0,0, .965,.59,.59,0,0,1,.02,.02,0,0);
    private static final Mesh ARC=Mesh.loft(8,0,.05,.05,0,0, .12,.8,.75,.37,0,.32,1,1,.66,0,
            .56,.79,.7,.78,0, .82,.42,.4,.58,0,1,.015,.015,0,0);
    private static final Mesh SOFT=Mesh.orb(16,10,.31);
    void shell(int color,double x,double y,double z,double w,double h,double d){
        push(x,y,z);scale(w,h,d);surface(small?CUBE:SOFT,color);pop();
    }
    void muscle(int color,double x,double y,double z,double u,double v,double w,double radius){
        shaft(small?TAPER:LIMB,color,x,y,z,u,v,w,radius);
    }
    void curl(int color,double x,double y,double z,double w,double h,double d,double deg){
        push(x,y,z);roll(deg);scale(w,h,d);surface(ARC,color);pop();
    }

    // Two studio softboxes and a cool grazing reflection, in the miniature's local frame.
    private static int light(int color,double sun,double up,double x,double z) {
        int finish=color>>>24;
        int rgb=color&0xffffff;
        double spec=max(0,.9*z+.33*up-.29*x);
        spec*=spec;spec*=spec;spec*=spec;spec*=spec;
        double edge=1-abs(z);
        double rim=edge*edge*max(0,x+.45*up);
        double shade=.68+.32*sun+.085*max(0,sun);
        double shine=spec*19+rim*39;
        if(finish==1 || rgb==GOLD || rgb==STEEL){
            double stripe=max(0,1-abs(x+.36*up-.44)*3.1);
            shade=.5+.38*sun+.24*max(0,-up)+.24*edge;
            shine=spec*178+stripe*stripe*(40+42*z)+rim*100;
        } else if(finish==2) {
            shade=.94+.09*sun;
            shine=spec*48+rim*30;
        } else if(finish==3) shine+=spec*50;
        int fill=(int)(max(0,.55-sun)*10);
        return min(255,(int)((rgb>>16)*shade+shine)+fill/3)<<16
              |min(255,(int)((rgb>>8&255)*shade+shine)+fill/2)<<8
              |min(255,(int)((rgb&255)*shade+shine)+fill);
    }

    private final Matrix4f[] stack=new Matrix4f[22];
    private final Matrix3f normal=new Matrix3f();
    private final Vector3f pos=new Vector3f(),dir=new Vector3f();
    private int depth;
    private Matrix4f model=stack[0]=new Matrix4f();
    final Sink sink;
    final boolean small;

    Sculpt(Sink sink,boolean small) { this.sink=sink;this.small=small; }
    void push(double x,double y,double z) {
        if(stack[++depth]==null) stack[depth]=new Matrix4f();
        model=stack[depth].set(model).translate((float)x,(float)y,(float)z);
    }
    void pop(){ model=stack[--depth]; }
    void inherit(Sculpt parent){model.set(parent.model);}
    void balanced(){ if(depth!=0) throw new IllegalStateException("Unbalanced summon pose"); }
    void turn(double yaw){ model.rotateY((float)(yaw*RAD)); }
    void tilt(double pitch){ model.rotateX((float)(pitch*RAD)); }
    void roll(double degrees){ model.rotateZ((float)(degrees*RAD)); }
    void size(double a){ scale(a,a,a); }
    void scale(double x,double y,double z){ model.scale((float)x,(float)y,(float)z); }

    private void surface(Mesh mesh,int color) {
        model.normal(normal);
        float[] v=mesh.data;
        for(int i=0;i<v.length;i+=6) {
            model.transformPosition(pos.set(v[i],v[i+1],v[i+2]));
            normal.transform(dir.set(v[i+3],v[i+4],v[i+5])).normalize();
            double sun=dir.y*.73-dir.x*.39+dir.z*.55;

            sink.vertex(pos.x,pos.y,pos.z,dir.x,dir.y,dir.z,light(color,sun,dir.y,dir.x,dir.z));
        }
    }
    void ball(int c,double x,double y,double z,double a,double b,double d) {
        double radius=max(a,max(b,d));
        push(x,y,z); scale(a,b,d);
        surface(small ? (radius<8?MINI:SMALL) : radius<3 ? DOT : radius<10 ? SMALL : BALL,c);
        pop();
    }
    void bead(int c,double x,double y,double z,double r){ball(c,x,y,z,r,r,r);}
    void box(int c,double x,double y,double z,double a,double b,double d) {
        push(x,y,z);scale(a,b,d);surface(CUBE,c);pop();
    }
    void jewel(int c,double x,double y,double z,double r) {
        push(x,y,z);scale(r,1.46*r,r);surface(GEM,c);pop();
    }
    void ring(int c,double x,double y,double z,double r) {
        push(x,y,z);size(r);surface(r>17?THIN:RING,c);pop();
    }
    void disc(int c,double x,double y,double z,double radius,double height) {
        push(x,y-height/2,z);scale(radius,height,radius);surface(CYL,c);pop();
    }
    void line(int c,double x,double y,double z,double a,double b,double d,double r) {
        shaft(CYL,c,x,y,z,a,b,d,r);
    }
    void thorn(int c,double x,double y,double z,double a,double b,double d,double r) {
        shaft(POINT,c,x,y,z,a,b,d,r);
    }
    void taper(int c,double x,double y,double z,double a,double b,double d,double r) {
        shaft(TAPER,c,x,y,z,a,b,d,r);
    }
    private void shaft(Mesh mesh,int c,double x,double y,double z,double a,double b,double d,double r) {
        double dx=a-x,dy=b-y,dz=d-z,len=sqrt(dx*dx+dy*dy+dz*dz);
        if(len<.0001) return;
        push(x,y,z);
        model.rotateTowards((float)(dx/len),(float)(dy/len),(float)(dz/len),0,
                abs(dy/len)>.99?0:1,abs(dy/len)>.99?1:0);
        tilt(90); scale(r,len,r); surface(mesh,c);pop();
    }
    void oval(int c,double x,double y,double z,double a,double b,double d,double deg) {
        push(x,y,z);roll(deg);ball(c,0,0,0,a,b,d);pop();
    }
    void badge(int c,double x,double y,double z,double r) {
        push(x,y,z);tilt(90);ring(c,0,0,0,r);pop();
    }
}
