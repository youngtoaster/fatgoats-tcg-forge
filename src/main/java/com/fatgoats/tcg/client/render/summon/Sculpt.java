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
    private static final Mesh BALL=Mesh.orb(12,8,1), SMALL=Mesh.orb(8,5,1), DOT=Mesh.orb(6,4,1),
            CUBE=Mesh.orb(8,4,.22),CYL=Mesh.tube(9,1), POINT=Mesh.tube(7,.01), TAPER=Mesh.tube(10,.62),
            RING=Mesh.torus(20,.077),THIN=Mesh.torus(24,.034), GEM=Mesh.orb(5,2,1);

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
            double value=.79+.21*sun+(sun>.84?.07:0);
            sink.vertex(pos.x,pos.y,pos.z,dir.x,dir.y,dir.z,tint(color,value));
        }
    }
    void ball(int c,double x,double y,double z,double a,double b,double d) {
        double radius=max(a,max(b,d));
        push(x,y,z); scale(a,b,d);
        surface(radius<3 || small && radius<10 ? DOT : radius<10 || small ? SMALL : BALL,c);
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
