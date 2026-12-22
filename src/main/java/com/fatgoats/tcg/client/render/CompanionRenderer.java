package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.client.render.summon.Rift;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.FlightSequence;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.S2CCompanionPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import static com.fatgoats.tcg.client.render.CardRenderUtil.FULL_BRIGHT;
import static com.fatgoats.tcg.data.FlightSequence.*;
import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

/** Client-only projections. Players supply the replicated position, so there are
 * no extra entities, pathfinding, collisions, chunk tickets or motion packets. */
@Mod.EventBusSubscriber(modid=FatGoatsMod.MODID,value=Dist.CLIENT)
public final class CompanionRenderer {
    private static final Map<UUID,Show> shows=new HashMap<>();

    private static final class Show {
        final S2CCompanionPacket state;
        final CardDefinition def;
        Vec3 previous,center;
        float yaw,lastYaw;
        int age,missing;
        double cruising;
        Show(S2CCompanionPacket state){
            this.state=state;
            def=ModCards.get(state.card());
            age=state.age();
        }
        boolean acting(){return age<(state.returning()?END:FLY);}

        void follow(Player p){
            // Ease behind the right shoulder, moving outward when the player stops.
            double t=(p.level().getGameTime()%24000)*.05+def.index();
            Vec3 forward=Vec3.directionFromRotation(0,p.yBodyRot);
            Vec3 right=new Vec3(-forward.z,0,forward.x);
            Vec3 velocity=new Vec3(p.getX()-p.xo,0,p.getZ()-p.zo);
            boolean moving=velocity.lengthSqr()>.002;
            Vec3 origin=p.position().add(0,p.getEyeHeight()-.12,0);
            cruising+=((moving?1:0)-cruising)*.12;
            // Glide into peripheral view during a pause, trail behind on the move.
            double drift=.52+1.47*Math.sin(t*.83);
            Vec3 target=origin.add(right.scale(1.77+.22*Math.sin(t*1.17)))
                    .add(forward.scale(drift*(1-cruising)-1.64*cruising))
                    .add(0,.28+.21*Math.sin(t*2.4),0);
            Vec3 next=center==null||center.distanceToSqr(target)>49?target:center.lerp(target,.2);
            if(next.distanceToSqr(origin)<1.85)next=target;
            var wall=p.level().clip(new ClipContext(origin,next,ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,p));
            if(wall.getType()!=HitResult.Type.MISS) {
                double dist=wall.getLocation().distanceTo(origin);
                next=origin.add(next.subtract(origin).normalize().scale(Math.max(0,dist-.34)));
            }
            Vec3 look=moving?velocity:origin.subtract(next);
            float desired=(float)Math.toDegrees(Math.atan2(look.x,look.z));
            boolean snap=center==null||center.distanceToSqr(next)>36;
            previous=snap?next:center; center=next;
            lastYaw=snap?desired:yaw;
            yaw=lastYaw+Mth.wrapDegrees(desired-lastYaw)*.21f;
        }
    }

    public static void receive(S2CCompanionPacket packet){
        Show before=shows.remove(packet.owner());
        if(packet.card().isEmpty() || ModCards.get(packet.card())==null)return;
        var next=new Show(packet);
        if(before!=null && before.state.link().equals(packet.link())){
            next.center=before.center;next.previous=before.previous;
            next.lastYaw=before.lastYaw;next.yaw=before.yaw;
            if(before.state.returning()==packet.returning())next.age=Math.max(before.age,next.age);
        }
        shows.put(packet.owner(),next);
    }
    public static boolean vacant(ItemStack stack){
        UUID key=CardHelper.flight(stack);
        if(key==null || stack.getCount()!=1)return false;
        for(Show show:shows.values())
            if(show.state.link().equals(key) && show.def==CardHelper.getDef(stack))
                return FlightSequence.vacant(show.state.returning(),show.age);
        return false;
    }
    public static boolean busy(){
        var p=Minecraft.getInstance().player;
        Show show=p==null?null:shows.get(p.getUUID());
        return show!=null && show.acting();
    }
    public static boolean hidingHand(Player p,ItemStack stack){
        Show show=shows.get(p.getUUID());
        return show!=null && show.acting() && show.state.link().equals(CardHelper.flight(stack))
                && lift(show.state.returning(),show.age)>.02f;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){shows.clear();}

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        Minecraft mc=Minecraft.getInstance();
        if(e.phase!=TickEvent.Phase.END || mc.isPaused() || mc.level==null || mc.player==null || shows.isEmpty())return;
        shows.values().removeIf(s->{
            Player p=mc.level.getPlayerByUUID(s.state.owner());
            if(p==null || p.isRemoved())return ++s.missing>60;
            s.missing=0;
            if(s.age<FLY)s.age++;
            if(s.state.returning() && s.age>=END)return true;
            if(p==mc.player || p.distanceToSqr(mc.player)<64*64)s.follow(p);
            return false;
        });
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        Minecraft mc=Minecraft.getInstance();
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES || shows.isEmpty()
                || mc.level==null || mc.player==null)return;
        var buffers=mc.renderBuffers().bufferSource();
        Vec3 camera=e.getCamera().getPosition();
        boolean dirty=false;
        for(var show:shows.values()){
            Player p=mc.level.getPlayerByUUID(show.state.owner());
            if(p==null || p.isRemoved() || !p.isAlive() || p.isSpectator() || p.isInvisible()
                    || p.distanceToSqr(camera)>48*48 || DuelTableWorldRenderer.isLocalInAnyDuel(p.getUUID()))continue;
            if(show.center==null)show.follow(p);
            draw(e.getPoseStack(),buffers,camera,p,show,e.getPartialTick());
            dirty=true;
        }
        if(dirty)buffers.endBatch();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 camera,Player p,Show s,float partial){
        var packet=s.state;
        boolean back=packet.returning();
        float age=s.age+partial;
        float seconds=((p.level().getGameTime()%24000)+partial)/20f;
        float yaw=p.getViewYRot(partial),pitch=p.getViewXRot(partial);
        Vec3 eye=p.getEyePosition(partial);
        Vec3 forward=Vec3.directionFromRotation(pitch,yaw);
        Vec3 right=Vec3.directionFromRotation(0,yaw+90);
        Vec3 up=right.cross(forward);
        float lift=FlightSequence.lift(back,age);
        Vec3 card=eye.add(forward.scale(1.16+1.1*lift)).add(up.scale(-.26+.27*lift))
                .add(right.scale((1-lift)*.53));
        float size=FlightSequence.size(back,age);
        if(lift>.001){
            Vec3 center=card.subtract(camera);
            pose.pushPose();
            pose.translate(center.x,center.y,center.z);
            pose.mulPose(Axis.YP.rotationDegrees(180-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-pitch));
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(24*(1-lift)));
            pose.mulPose(Axis.YP.rotationDegrees(-42*(1-lift)));
            float scale=.51f+.97f*lift;
            pose.scale(scale,scale,scale);
            CardRenderUtil.renderFace(pose,buffers,s.def,false,packet.foil(),packet.grade(),packet.grade()>0?0:-1,
                    FULL_BRIGHT,NO_OVERLAY,seconds,FlightSequence.vacant(back,age));
            if(packet.sleeve()>0 && packet.grade()==0)
                CardRenderUtil.renderSleeveOverlay(pose,buffers,packet.sleeve(),FULL_BRIGHT);
            pose.popPose();
            if(opening(back,age)>0){
                pose.scale(.01f,.01f,.01f);
                var mesh=buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
                var pos=pose.last().pose();
                var n=pose.last().normal();
                Rift.draw((x,y,z,nx,ny,nz,color)->mesh.vertex(pos,x,y,z)
                        .color(color>>16&255,color>>8&255,color&255,255).uv(.5f,.5f)
                        .overlayCoords(NO_OVERLAY).uv2(FULL_BRIGHT).normal(n,nx,ny,nz).endVertex(),
                        s.def.accentRgb(),back,age);
            }
            pose.popPose();
        }
        if(size<=.001)return;
        Vec3 rest=s.previous.lerp(s.center,partial);
        float trail=back?1-ease(age,2,GRAB-2):ease(age,30,FLY);
        double reach=back?(age<GRAB?1:FlightSequence.reach(age)):ease(age,RIP-2,29);
        Vec3 emerging=card.add(right.scale((back?Rift.GRIP_X*.01:.11)*reach))
                .add(forward.scale(-.05-(back?Rift.GRIP_Z*.01:.74)*reach))
                .add(up.scale(-.03+(back?0:.12*Math.sin(Math.PI*reach))));
        double arc=Math.sin(trail*Math.PI);
        Vec3 pos=emerging.lerp(rest,trail).add(right.scale(.84*arc)).add(0,.3*arc,0);
        float scale=(float)((.59-.20*(back?1-trail:0))*size);
        // Never block the view in a narrow corridor or on a very sharp turn.
        if(trail>.9) {
            scale*=ease((float)pos.distanceTo(camera),.76f,1.35f);
            if(p==Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()){
                double alignment=pos.subtract(eye).normalize().dot(forward);
                scale*=1-ease((float)alignment,.82f,.94f);
            }
        }
        if(scale<.01f)return;
        float followYaw=Mth.rotLerp(partial,s.lastYaw,s.yaw);
        float facing=Mth.rotLerp(trail,180-yaw,followYaw);
        Vec3 local=pos.subtract(camera);
        pose.pushPose();
        pose.translate(local.x,local.y,local.z);
        pose.mulPose(Axis.YP.rotationDegrees(facing));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch*(1-trail)));
        pose.mulPose(Axis.ZP.rotationDegrees((float)(arc*(back?-21:18)+3*Math.sin(seconds*2.7)*trail)));
        pose.scale(scale,scale,scale);
        pose.translate(0,-.69,0);
        CardCharacterModels.render(buffers,pose,s.def,seconds,1,0,0,false,pos.distanceToSqr(camera)>100);
        pose.popPose();
    }
    private CompanionRenderer(){}
}
