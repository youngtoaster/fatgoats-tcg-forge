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
        float yaw,lastYaw,heading;
        int age,missing;
        double cruising;
        float avoidance;
        Show(S2CCompanionPacket state){
            this.state=state;
            def=ModCards.get(state.card());
            age=state.age();
            heading=state.launch().yaw();
        }
        boolean acting(){return age<(state.returning()?END:FLY);}

        void follow(Player p){
            // Turn with travel, never with the camera or the idle body rotation.
            double t=(p.level().getGameTime()%24000)*.05+def.index();
            Vec3 velocity=new Vec3(p.getX()-p.xo,0,p.getZ()-p.zo);
            boolean moving=velocity.lengthSqr()>.002;
            heading=steer(heading,velocity.x,velocity.z);
            cruising+=((moving?1:0)-cruising)*.12;
            Vec3 origin=p.position().add(0,p.getEyeHeight()-.12,0);
            float angle=state.launch().orbit(heading,cruising,t);
            double radius=2.2+.16*Math.sin(t*1.17);
            double height=.28+.21*Math.sin(t*2.4);
            Vec3 next=clearPath(p,origin,angle,radius,height);
            // Ease around obstructions. Switching directly to the opposite shoulder
            // would interpolate through the camera for a frame on every wall contact.
            float target=0;
            if(next.distanceToSqr(origin)<1.96){
                float turn=avoidance<0?-85:85;
                Vec3 a=clearPath(p,origin,angle+turn,radius,height);
                Vec3 b=clearPath(p,origin,angle-turn,radius,height);
                target=a.distanceToSqr(origin)+.3>=b.distanceToSqr(origin)?turn:-turn;
            }
            avoidance+=Mth.clamp(target-avoidance,-12f,12f);
            if(avoidance!=0)next=clearPath(p,origin,angle+avoidance,radius,height);
            Vec3 look=moving?velocity:origin.subtract(next);
            float desired=(float)Math.toDegrees(Math.atan2(look.x,look.z));
            boolean snap=center==null||center.distanceToSqr(next)>36;
            previous=snap?next:center; center=next;
            lastYaw=snap?desired:yaw;
            yaw=lastYaw+Mth.wrapDegrees(desired-lastYaw)*.21f;
        }
        private Vec3 clearPath(Player p,Vec3 origin,float angle,double radius,double height){
            Vec3 offset=Vec3.directionFromRotation(0,angle).scale(radius).add(0,height,0);
            Vec3 target=origin.add(offset);
            var wall=p.level().clip(new ClipContext(origin,target,ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,p));
            if(wall.getType()==HitResult.Type.MISS)return target;
            double distance=wall.getLocation().distanceTo(origin);
            return origin.add(offset.normalize().scale(Math.max(0,distance-.34)));
        }
    }

    public static void receive(S2CCompanionPacket packet){
        Show before=shows.remove(packet.owner());
        if(packet.card().isEmpty() || ModCards.get(packet.card())==null)return;
        var next=new Show(packet);
        if(before!=null && before.state.link().equals(packet.link())){
            next.center=before.center;next.previous=before.previous;
            next.lastYaw=before.lastYaw;next.yaw=before.yaw;
            next.heading=before.heading;next.cruising=before.cruising;next.avoidance=before.avoidance;
            if(before.state.returning()==packet.returning())next.age=Math.max(before.age,next.age);
        }
        shows.put(packet.owner(),next);
    }
    private static Show linked(ItemStack stack){
        UUID key=CardHelper.flight(stack);
        if(key==null || stack.getCount()!=1)return null;
        for(Show show:shows.values())
            if(show.state.link().equals(key) && show.def==CardHelper.getDef(stack))
                return show;
        return null;
    }
    public static boolean vacant(ItemStack stack){
        Show show=linked(stack);
        return show!=null && FlightSequence.vacant(show.state.returning(),show.age);
    }
    public static boolean busy(){
        var p=Minecraft.getInstance().player;
        Show show=p==null?null:shows.get(p.getUUID());
        return show!=null && show.acting();
    }
    public static boolean hidingHand(ItemStack stack){
        Show show=linked(stack);
        return show!=null && show.acting() && lift(show.state.returning(),show.age)>.02f;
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
                    || p.distanceToSqr(mc.player)>48*48 || DuelTableWorldRenderer.isLocalInAnyDuel(p.getUUID()))continue;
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
        var launch=packet.launch();
        float lift=FlightSequence.lift(back,age);
        FlightFrame frame=FlightFrame.at(launch,lift,p.getEyePosition(partial),camera);
        float size=FlightSequence.size(back,age);
        if(lift>.001){
            Vec3 center=frame.card().subtract(camera);
            pose.pushPose();
            pose.translate(center.x,center.y,center.z);
            pose.mulPose(Axis.YP.rotationDegrees(frame.yaw()));
            pose.mulPose(Axis.XP.rotationDegrees(-frame.elevation()));
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(launch.side()*24*(1-lift)));
            pose.mulPose(Axis.YP.rotationDegrees(-launch.side()*42*(1-lift)));
            float scale=.51f+.97f*lift;
            pose.scale(scale,scale,scale);
            CardRenderUtil.renderFace(pose,buffers,s.def,false,packet.foil(),packet.grade(),packet.grade()>0?0:-1,
                    FULL_BRIGHT,NO_OVERLAY,seconds,FlightSequence.vacant(back,age),
                    com.fatgoats.tcg.data.CardHelper.CardFinish.fromId(packet.finish()));
            if(packet.sleeve()>0 && packet.grade()==0)
                CardRenderUtil.renderSleeveOverlay(pose,buffers,packet.sleeve(),FULL_BRIGHT);
            boolean glbRift=ExternalRiftModel.render(pose,seconds,back,age,launch.side());
            pose.popPose();
            if(!glbRift && opening(back,age)>0){
                pose.scale(.01f,.01f,.01f*FlightFrame.DEPTH);
                // Mirror the grip for left-hand casts. Reflection reverses the quad winding.
                var mesh=buffers.getBuffer(RenderType.entityCutoutNoCull(CardRenderUtil.WHITE));
                var pos=pose.last().pose();
                var n=pose.last().normal();
                Rift.draw((x,y,z,nx,ny,nz,color)->mesh.vertex(pos,x*launch.side(),y,z)
                        .color(color>>16&255,color>>8&255,color&255,255).uv(.5f,.5f)
                        .overlayCoords(NO_OVERLAY).uv2(FULL_BRIGHT).normal(n,nx*launch.side(),ny,nz).endVertex(),
                        s.def.accentRgb(),back,age);
            }
            pose.popPose();
        }
        if(size<=.001)return;
        Vec3 rest=s.previous.lerp(s.center,partial);
        float trail=back?1-ease(age,2,GRAB-2):ease(age,30,FLY);
        double reach=back?(age<GRAB?1:FlightSequence.reach(age)):ease(age,RIP-2,29);
        Vec3 emerging=frame.local(launch.side()*(back?Rift.GRIP_X*.01:.11)*reach,
                -.03+(back?0:.12*Math.sin(Math.PI*reach)),.05+(back?Rift.GRIP_Z*.01:.74)*reach);
        double arc=Math.sin(trail*Math.PI);
        // A recall from behind or from the opposite shoulder should arc above the player's head.
        double clearance=Math.min(1,emerging.distanceToSqr(rest)/16);
        Vec3 pos=emerging.lerp(rest,trail).add(frame.side().scale(.45*arc)).add(0,(.36+clearance)*arc,0);
        float scale=(float)((.59-.20*(back?1-trail:0))*size);
        float followYaw=Mth.rotLerp(partial,s.lastYaw,s.yaw);
        float facing=Mth.rotLerp(trail,frame.yaw(),followYaw);
        Vec3 local=pos.subtract(camera);
        pose.pushPose();
        pose.translate(local.x,local.y,local.z);
        pose.mulPose(Axis.YP.rotationDegrees(facing));
        pose.mulPose(Axis.XP.rotationDegrees(-frame.elevation()*(1-trail)));
        pose.mulPose(Axis.ZP.rotationDegrees((float)(arc*(back?-21:18)+3*Math.sin(seconds*2.7)*trail)));
        pose.scale(scale,scale,scale);
        pose.translate(0,-.69,0);
        CardCharacterModels.render(buffers,pose,s.def,seconds,1,0,0,false,pos.distanceToSqr(camera)>100);
        pose.popPose();
    }
    private CompanionRenderer(){}
}
