package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.block.ColiseumPlan;
import com.fatgoats.tcg.block.ColiseumPartBlock;
import com.fatgoats.tcg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Animated fixtures on top of the physical stadium. Fans share one batch. */
final class EclipseStage {
    static final int ICE = 0x48faff, ROSE = 0xff467e, GOLD = 0xffcc67;
    private static final int NAVY = 0x11132b, SLATE = 0x282a51, LILAC = 0x9b7cff;
    private static final int[] SKIN = {0x9d563b,0xffbd87,0x80462f,0xf1a673,0xb57654,0xffdaa9};
    private static final int[] SHIRTS = {0x2c56ae,0x624393,0x23998c,0xc42c63,0x34425c,0xd68030,0x603995};
    private static final int[] HAIR = {0x251833,0xf1b661,0x352549,0x16162b,0xaf4735,0x6041aa};
    private final PoseStack p;
    private final VertexConsumer v;

    private EclipseStage(PoseStack pose, VertexConsumer buffer) { p = pose; v = buffer; }

    private void box(float x, float y, float z, float w, float h, float d, int color) {
        CardRenderUtil.renderBox(v,p,x-w/2,y-h/2,z-d/2,x+w/2,y+h/2,z+d/2,
                color>>16&255,color>>8&255,color&255,255,CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
    }

    private void gem(float x,float y,float z,float size,float angle,int color) {
        p.pushPose();
        p.translate(x,y,z);
        p.mulPose(Axis.YP.rotationDegrees(angle));
        p.scale(1,1.55f,1);
        p.mulPose(Axis.ZP.rotationDegrees(45));
        box(0,0,0,size,size,size*.74f,color);
        box(0,0,0,size*.35f,size*.35f,size*.8f,0xfff7e0);
        p.popPose();
    }

    private void ring(float radius,float y,float band,int n,float angle,int color,int stride) {
        float length = 2 * radius * (float)Math.tan(Math.PI/n);
        p.pushPose();
        p.mulPose(Axis.YP.rotationDegrees(angle));
        for (int i=0;i<n;i++) {
            if (i%stride==0) box(0,y,radius,length*.96f,band,band,color);
            p.mulPose(Axis.YP.rotationDegrees(360f/n));
        }
        p.popPose();
    }

    static void venue(PoseStack pose, MultiBufferSource buffers, float t, float distance,
                      DuelTableWorldRenderer.DuelSnapshot duel, long now, Level level, BlockPos core) {
        var s = new EclipseStage(pose,buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE)));
        float burst = duel==null || duel.animKind()==0 ? 0 : Mth.clamp(1-(now-duel.animStartMs())/1700f,0,1);
        boolean live = duel!=null;
        int team = !live ? GOLD : duel.turnA() ? ICE : ROSE;
        float phase = t * 128 / 60 * Mth.TWO_PI;
        float pulse = .5f+.5f*Mth.cos(phase);

        // The deck is two pixels thick. Keep the dial and entrance lights just above it.
        s.ring(4.55f,.155f,.043f,48,t*4,team,1);
        s.ring(4.78f,.159f,.054f,48,-t*6,GOLD,2);
        s.ring(7.65f,.16f,.052f,64,t*2,LILAC,1);
        if(distance<52)for(var cell:ColiseumPlan.CROWD){
            var state=level.getBlockState(core.offset(cell.x(),cell.y(),cell.z()));
            if(!state.is(ModBlocks.COLISEUM_PART.get()) ||
                    state.getValue(ColiseumPartBlock.PART)!=ColiseumPlan.Part.FAN)continue;
            int id=(cell.x()+16)*32+cell.z()+16;
            float angle=(float)Math.atan2(cell.x(),cell.z());
            float wave=Mth.sin(phase*.5f-angle*3+cell.y()*.55f);
            float lift=Math.max(0,wave)*.24f+burst*.42f;
            pose.pushPose();
            pose.translate(cell.x(),cell.y(),cell.z());
            pose.mulPose(Axis.YP.rotation(angle));
            int side=cell.x()>0?ICE:ROSE;
            for(int sign=-1;sign<=1;sign+=2)
                s.fan(sign*.246f,0,0,id*2+(sign+1)/2,side,phase,lift,distance<25);
            pose.popPose();
        }
        for(int j=0;j<32;j++) {
            int side = j < 16 ? ICE : ROSE;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(j*11.25f));
            if(j%8==0){
                for(int sign=-1;sign<=1;sign+=2){
                    s.box(sign*1.43f,.148f,10,.055f,.03f,10.8f,side);
                    for(int step=0;step<6;step++)
                        s.box(sign*2,.51f+step*.5f,8.54f+step,.91f,.016f,.07f,step%2==0?GOLD:side);
                }
            }
            // Faceted buttresses, crystal finials and a broken gold cornice.
            s.box(0,6.17f,14.34f,2.86f,.32f,1.06f,NAVY);
            s.box(0,6.36f,14.34f,2.78f,.08f,1.12f,GOLD);
            s.box(0,6.02f,13.78f,2.62f,.11f,.07f,((j+(int)(t*9))%8<2)?0xffffff:side);
            if (j%4==2) {
                s.box(0,11.17f,14.85f,1.03f,.48f,1.13f,NAVY);
                s.box(0,8.67f,14.2f,.23f,5.74f,.17f,side);
                for(int k=0;k<4;k++) s.box(0,10.7f+k*.31f,14.85f,1.74f-.27f*k,.2f,1.74f-.27f*k,GOLD);
                s.gem(0,12.9f+Mth.sin(t*2+j)*.24f,14.85f,.87f,t*38+j,side);
                for(int sign=-1;sign<=1;sign+=2) {
                    pose.pushPose();
                    pose.translate(sign*.66,6.4,14.35);
                    pose.mulPose(Axis.ZP.rotationDegrees(-sign*16));
                    s.box(0,2,0,.22f,4,.24f,GOLD);
                    s.box(0,1.7f,-.156f,.12f,3.39f,.08f,side);
                    pose.popPose();
                }
            }
            pose.popPose();
        }

        // Suspended eclipse crown and eight counter-rotating prism teeth.
        s.ring(6.86f,13.18f,.25f,48,t*3,NAVY,1);
        s.ring(6.81f,13,.095f,48,t*3,GOLD,1);
        s.ring(6.28f,13.42f,.14f,48,-t*8,team,2);
        s.ring(4.63f,14.18f+.2f*pulse,.085f,32,t*12,LILAC,1);
        for (int i=0;i<8;i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i*45+t*3));
            s.gem(0,12.58f,6.84f,.46f,t*80,i%2==0?ROSE:ICE);
            pose.popPose();
        }

    }

    static void beams(PoseStack pose,MultiBufferSource buffers,float t,DuelTableWorldRenderer.DuelSnapshot duel,long now){
        float burst=duel==null || duel.animKind()==0 ? 0 : Mth.clamp(1-(now-duel.animStartMs())/1700f,0,1);
        float pulse=.5f+.5f*Mth.cos(t*128/60*Mth.TWO_PI);
        var beam = buffers.getBuffer(StadiumLight.BEAM);
        for(int i=0;i<8;i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(22.5f+i*45));
            float reach=3+Mth.sin(t*1.3f+i)*3, end=Mth.cos(t*1.65f+i)*3.6f;
            int c=i%2==0?ROSE:ICE;
            for(int k=0;k<2;k++) {
                float w=k==0 ? 1.55f : .38f;
                CardRenderUtil.quad(beam,pose,-.08f,12.8f,14.75f,.08f,12.8f,14.75f,
                        end+w,.145f,reach,end-w,.145f,reach,0,0,1,1,0,1,0,c>>16&255,c>>8&255,c&255,
                        (int)(13+8*k+pulse*5+burst*30),CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
    }

    private void fan(float x,float y,float z,int id,int side,float phase,float lift,boolean close) {
        float bob = Mth.sin(phase+id*3.1f);
        y+=lift*(id%3==1?1:.52f)+bob*.046f;
        int skin=SKIN[(id*17+id/11)%SKIN.length];
        int shirt=id%4==0?side:SHIRTS[(id*5+id/7)%SHIRTS.length];
        box(x,y+.54f,z,.40f,.55f,.28f,shirt);
        box(x,y+1.01f,z,.41f,.41f,.41f,skin);
        box(x,y+1.2f,z,.44f,.14f,.43f,HAIR[(id*7+id/19)%HAIR.length]);
        if(close) {
            box(x,y+.22f,z-.08f,.37f,.44f,.35f,0x1b1c36);
            box(x,y+1.01f,z-.21f,.255f,.057f,.023f,0x211a2c);
            box(x,y+.98f,z-.23f,.105f,.097f,.028f,skin);
            box(x,y+.91f,z-.212f,.093f,.039f,.02f,0x48283b);
            box(x,y+.72f,z-.15f,.4f,.075f,.035f,side);
            box(x-.25f,y+.55f,z,.11f,.43f,.16f,shirt);
        }
        p.pushPose();
        p.translate(x+.234f,y+.72f,z-.065f);
        p.mulPose(Axis.XP.rotationDegrees(-84+lift*121+bob*27+id%3*32));
        box(0,.214f,0,.12f,.455f,.12f,shirt);
        box(0,.48f,0,.133f,.14f,.137f,skin);
        if(id%3!=0) box(0,.69f,0,.059f,.32f,.059f,id%5==0?GOLD:side);
        p.popPose();
    }

    static void table(PoseStack pose,MultiBufferSource buffers,float t,boolean turnA,int lpA,int lpB,int ultA,int ultB) {
        var s=new EclipseStage(pose,buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE)));
        s.box(0,-.78f,0,5.05f,.16f,5.72f,SLATE);
        s.box(0,-.62f,0,4.72f,.12f,5.38f,GOLD);
        s.box(0,-.44f,0,3.9f,.71f,4.64f,NAVY);
        s.box(0,-.69f,0,4.62f,.19f,5.26f,SLATE);
        s.box(0,-.565f,0,4.44f,.045f,5.1f,GOLD);
        s.box(0,-.145f,0,5.22f,.27f,6.02f,NAVY);
        for (int edge=-1; edge<=1; edge+=2) {
            s.box(edge*2.42f,-.28f,0,.08f,.22f,4.6f,edge<0?ICE:ROSE);
            s.box(edge*2.28f,-.22f,0,.05f,.08f,3.8f,GOLD);
        }
        for(int sign=-1;sign<=1;sign+=2) {
            boolean a=sign<0;
            int color=a?ICE:ROSE;
            int ult=a?ultA:ultB;
            s.box(0,-.007f,sign*1.49f,4.94f,.021f,2.89f,a?0x102a40:0x381633);
            s.box(0,-.14f,sign*3.012f,5.19f,.058f,.04f,color);
            s.box(0,.027f,sign*2.94f,4.98f,.055f,.085f,GOLD);
            for(int i=0;i<20;i++) {
                float x=(i-9.5f)*.221f;
                s.box(x,.068f,sign*2.94f,.192f,.04f,.09f,i*200<(a?lpA:lpB)?color:SLATE);
            }
            for(int edge=-1;edge<=1;edge+=2) {
                s.box(edge*2.53f,.034f,sign*1.47f,.113f,.074f,2.92f,a==turnA?color:GOLD);
                s.box(edge*2.617f,-.148f,sign*1.48f,.04f,.055f,2.93f,color);
                s.box(edge*2.46f,.19f,sign*2.81f,.34f,.38f,.34f,SLATE);
                s.box(edge*2.46f,.39f,sign*2.81f,.36f,.066f,.36f,GOLD);
                s.gem(edge*2.46f,.71f+.055f*Mth.sin(t*3),sign*2.81f,.193f,65*t,color);
                for (int i=0;i<10;i++) {
                    s.box(edge*2.405f,.012f,sign*(.35f+i*.21f),.09f,.012f,.137f,ult>i*10?color:SLATE);
                }
            }
            pose.pushPose();
            pose.translate(0,0,sign*2.45);
            s.ring(.48f,.016f,.017f,24,t*16,GOLD,2);
            pose.popPose();
            pose.pushPose();
            pose.translate(sign*1.36f,0,sign*.88f);
            s.ring(.69f,.017f,.024f,24,sign*t*17,color,1);
            s.ring(.765f,.023f,.018f,24,-sign*t*22,GOLD,3);
            pose.popPose();
        }
        s.box(0,.009f,0,4.93f,.016f,.054f,GOLD);
        s.ring(.38f,.028f,.035f,8,t*18,GOLD,1);
        s.ring(.26f,.025f,.024f,8,-t*32,turnA?ICE:ROSE,1);
    }
}
