package com.fatgoats.tcg;

import com.fatgoats.tcg.client.render.summon.Sculpt;
import com.fatgoats.tcg.client.render.summon.Summons;
import com.fatgoats.tcg.data.ModCards;
import java.awt.*;
import java.awt.image.*;
import java.util.Arrays;
import java.io.File;
import javax.imageio.*;
import static java.lang.Math.*;

/** Headless orthographic review of the same quad stream sent to Minecraft.
 * Run gradle summonGallery to regenerate the catalogue in docs/. */
public final class SummonGallery implements Sculpt.Sink {
    int w=768,h=768;
    BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
    float[] depth=new float[w*h];
    double[] x=new double[4],y=x.clone(),z=x.clone();
    int[] rgb=new int[4];
    int i;
    double yaw,scale=368;
    public void vertex(float a,float b,float c,float nx,float ny,float nz,int color) {
        int j=i%4;
        x[j]=w*.5+(a*cos(yaw)+c*sin(yaw))*scale;
        double d=c*cos(yaw)-a*sin(yaw);
        y[j]=h*.856-(b*.985-d*.174)*scale;
        z[j]=d*.985+b*.174;
        rgb[j]=color;
        if(++i%4==0){tri(0,1,2);tri(0,2,3);}
    }
    void tri(int a,int b,int c) {
        double u=x[b]-x[a],v=y[b]-y[a],s=x[c]-x[a],t=y[c]-y[a];
        double det=u*t-s*v;
        if(det>=-.000001)return;
        int left=max(0,(int)min(x[a],min(x[b],x[c]))),right=min(w-1,(int)ceil(max(x[a],max(x[b],x[c]))));
        int top=max(0,(int)min(y[a],min(y[b],y[c]))),bottom=min(h-1,(int)ceil(max(y[a],max(y[b],y[c]))));
        for(int j=top;j<=bottom;j++)for(int k=left;k<=right;k++){
            double dx=k-x[a],dy=j-y[a],l=(dx*t-dy*s)/det,m=(u*dy-v*dx)/det,n=1-l-m;
            if(l<0||m<0||n<0)continue;
            float dist=(float)(n*z[a]+l*z[b]+m*z[c]);
            if(depth[j*w+k]>dist)continue;
            depth[j*w+k]=dist;
            int out=0;
            for(int ch=0;ch<=16;ch+=8)out|=(int)((rgb[a]>>ch&255)*n+(rgb[b]>>ch&255)*l+(rgb[c]>>ch&255)*m)<<ch;
            im.setRGB(k,j,out);
        }
    }
    void tile(String id,int idx,Graphics2D g,int px,int py,int size) {
        Graphics2D pen=im.createGraphics();
        pen.setPaint(new GradientPaint(0,0,new Color(0x151c34),0,h,new Color(0x343256)));
        pen.fillRect(0,0,w,h);pen.setColor(new Color(0x16172c));pen.fillOval(95,614,w-190,74);
        pen.setColor(new Color(0x8471b4));pen.setStroke(new BasicStroke(3));pen.drawOval(95,614,w-190,74);
        pen.dispose();
        Arrays.fill(depth,-100);
        i=0;
        yaw=toRadians(switch (id) {
            case "nkosi","camila","toaster_tailed_beast","devin_over_indulged","fatgoats_brotherhood" -> 5;
            case "nickolas","berry_camo","stealth","jacob_ark_survivor" -> 22;
            default -> idx%2==0 ? -13 : 13;
        });
        Summons.draw(id,this,false,1.81,1,0,0,false);
        g.drawImage(im,px+2,py+2,size-4,size-4,null);
        g.setColor(new Color(0xc4cae7));
        g.setFont(new Font("SansSerif",Font.BOLD,13));
        String label=String.format("%02d",idx+1);
        g.drawString(label,px+11,py+21);
        String name=id.replace('_',' ').toUpperCase(java.util.Locale.ROOT);
        g.setFont(new Font("SansSerif",Font.BOLD,12));
        while (g.getFontMetrics().stringWidth(name)>size-14)
            g.setFont(g.getFont().deriveFont((float)g.getFont().getSize()-1));
        g.drawString(name,px+(size-g.getFontMetrics().stringWidth(name))/2,py+size-9);
    }
    public static void main(String[] args)throws Exception {
        var p=new SummonGallery();
        int side=248;
        var sheet=new BufferedImage(side*8,side*6,BufferedImage.TYPE_INT_RGB);
        var g=sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for(int k=0;k<ModCards.ALL.size();k++)
            p.tile(ModCards.ALL.get(k).id(),k,g,k%8*side,k/8*side,side);
        g.dispose();
        ImageIO.write(sheet,"png",new File("docs/summons.png"));
    }
}
