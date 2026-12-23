package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.client.ClientSetup;
import com.fatgoats.tcg.client.DuelArenaAudio;
import com.fatgoats.tcg.client.render.ArenaAudio;
import com.fatgoats.tcg.client.render.DuelTableWorldRenderer;
import com.fatgoats.tcg.client.render.DuelTableWorldRenderer.DuelSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;

/** A camera lens for a tracked match. Never moves a player, changes reach, or sends duel actions. */
@Mod.EventBusSubscriber(modid=FatGoatsMod.MODID, value=Dist.CLIENT)
public final class BroadcastScreen extends VaultScreen {
    private static final String[] SHOTS = {"Director","Orbit","Overhead","Side A","Side B"};
    private final BlockPos table;
    private final String match;
    private int shot;
    private float zoom = 1;

    private BroadcastScreen(DuelSnapshot d) {
        super(Component.literal("Eclipse Live"));
        table=d.arenaPos();
        match=d.duelId();
    }

    public static void watch(Minecraft mc) {
        if (mc.player==null || mc.level==null || DuelTableWorldRenderer.isLocalInAnyDuel(mc.player.getUUID())) return;
        var nearest = DuelTableWorldRenderer.getActiveDuelsNear(mc.player.blockPosition(),20).stream()
                .filter(d -> visible(mc,d.arenaPos()))
                .min(Comparator.comparingDouble(d -> d.arenaPos().distToCenterSqr(mc.player.position())));
        if (nearest.isEmpty()) mc.player.displayClientMessage(Component.literal("Face an unobstructed live match within 20 blocks."),true);
        else mc.setScreen(new BroadcastScreen(nearest.get()));
    }

    private static boolean visible(Minecraft mc,BlockPos pos) {
        if (mc.player==null || mc.level==null || !pos.closerToCenterThan(mc.player.position(),21)) return false;
        return mc.level.clip(new ClipContext(mc.player.getEyePosition(),Vec3.atCenterOf(pos).add(0,1.4,0),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player)).getType()==HitResult.Type.MISS;
    }

    @Override protected void layout() {}
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() {
        var d=DuelTableWorldRenderer.getDuelAtTable(table);
        if (d==null || !match.equals(d.duelId()) || !visible(minecraft,table) || minecraft.player.isDeadOrDying()) onClose();
    }

    @SubscribeEvent public static void hands(RenderHandEvent e) {
        if (Minecraft.getInstance().screen instanceof BroadcastScreen) e.setCanceled(true);
    }

    @SubscribeEvent public static void lens(ViewportEvent.ComputeCameraAngles e) {
        var mc=Minecraft.getInstance();
        if (!(mc.screen instanceof BroadcastScreen screen) || mc.player==null || mc.level==null) return;
        var d=DuelTableWorldRenderer.getDuelAtTable(screen.table);
        if (d==null || !d.duelId().equals(screen.match)) return;
        float time=VaultTheme.seconds();
        float beat=Mth.clamp((System.currentTimeMillis()-d.animStartMs())/1350f,0,1);
        boolean hit=beat<1 && d.animKind()!=0;
        int angle=screen.shot;
        if (angle==0) {
            if (hit) angle=d.animKind()==3 ? 2 : d.animFromA()?3:4;
            else angle=switch ((int)(time/6)%4) { case 1 -> 2; case 3 -> d.turnA()?3:4; default -> 1; };
        }
        Vec3 center=Vec3.atCenterOf(screen.table).add(0,1.06,0);
        Vec3 target=center;
        Vec3 offset;
        if(screen.shot==0 && d.playing()) {
            boolean a=d.featuredA();
            var play=a?d.playA():d.playB();
            // Stay on the owner's side for the complete reveal instead of cutting mid-turn.
            target=center.add(play.x(a),play.aimHeight()-.76f,play.z(a));
            double side=a?-1:1;
            offset=new Vec3(-side*play.slide()*1.65,.35+1.05*play.slide(),side*(2.35+.65*play.turn()));
        } else if (angle==2) offset=new Vec3(.025,6.3,1.35);
        else if (angle>=3) {
            int sign=angle==3 ? -1 : 1;
            offset=new Vec3(-sign*1.36,1.25,sign*4.42);
            target=center.add(sign*.24,.04,0);
        } else offset=new Vec3(5.55*Math.sin(time*.38),2.75+.62*Math.sin(time*.62),5.55*Math.cos(time*.38));
        double zoom=screen.zoom*(screen.shot==0 && hit && !d.playing() ? 1-.17*Mth.sin(beat*Mth.PI) : 1);
        Vec3 wanted=target.add(offset.scale(zoom));
        var obstruction=mc.level.clip(new ClipContext(target,wanted,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,mc.player));
        Vec3 eye=obstruction.getType()==HitResult.Type.MISS ? wanted :
                obstruction.getLocation().subtract(offset.normalize().scale(.25));
        Vec3 dir=target.subtract(eye);
        if (dir.lengthSqr()<.2) return;
        e.getCamera().setPosition(eye.x,eye.y,eye.z);
        e.setYaw((float)Math.toDegrees(Math.atan2(-dir.x,dir.z)));
        e.setPitch((float)Math.toDegrees(Math.atan2(-dir.y,dir.horizontalDistance())));
    }

    @Override protected void paint(GuiGraphics g,int mx,int my,float pt) {
        var d=DuelTableWorldRenderer.getDuelAtTable(table);
        if (d==null) return;
        int x=width/2;
        g.fill(x-243,7,x+243,45,0xe5080c1c);
        g.fill(x-243,7,x-240,45,0xff49edf9);
        g.fill(x+240,7,x+243,45,0xffff487e);
        g.drawCenteredString(font,"LIVE    /    TURN "+d.turn(),x,13,0xffffda86);
        g.drawCenteredString(font,"HYPE "+d.hype()+"%",x,28,0xffe4b2ff);
        g.drawString(font,d.nameA()+"  "+d.lpA(),x-231,13,0xff79f8ff);
        String b=d.lpB()+"  "+d.nameB();
        g.drawString(font,b,x+231-font.width(b),13,0xffff9fc3);
        VaultTheme.drawProgressBar(g,x-231,27,163,5,d.lpA()/4000f,0x49edf9);
        VaultTheme.drawProgressBar(g,x+68,27,163,5,d.lpB()/4000f,0xff487e);
        VaultTheme.drawProgressBar(g,x-231,35,163,3,d.ultA()/100f,0xffcd6d);
        VaultTheme.drawProgressBar(g,x+68,35,163,3,d.ultB()/100f,0xffcd6d);
        g.fill(x-238,height-61,x+238,height-5,0xe5080c1c);
        g.drawCenteredString(font,VaultTheme.truncate(font,d.log(),450),x,height-56,0xfffaf5e5);
        for(int i=0;i<5;i++) {
            int bx=x-226+i*91;
            VaultTheme.drawStyledButton(g,font,bx,height-41,87,17,(i+1)+" "+SHOTS[i],shot==i,
                    mx>=bx && mx<bx+87 && my>=height-41 && my<height-24);
        }
        g.drawCenteredString(font,"Scroll  Zoom   /   M  Sound "+(DuelArenaAudio.musicEnabled?"on":"off")
                +"   /   C  Crowd "+(DuelArenaAudio.crowdEnabled?"on":"off")+"   /   Esc  Leave",x,height-18,0xffb8c6e9);
    }

    @Override protected boolean vaultClicked(double x,double y,int button) {
        int dx=(int)x-width/2+226;
        if (dx<0 || dx>=455 || dx%91>=87 || y<height-41 || y>=height-24) return false;
        shot=dx/91;
        return true;
    }

    @Override protected boolean vaultScrolled(double x,double y,double delta) {
        zoom=Mth.clamp(zoom-(float)delta*.08f,.65f,1.55f);
        return true;
    }

    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (key>=GLFW.GLFW_KEY_1 && key<=GLFW.GLFW_KEY_5) shot=key-GLFW.GLFW_KEY_1;
        else if (key==GLFW.GLFW_KEY_M) ArenaAudio.toggleSound();
        else if (key==GLFW.GLFW_KEY_C) ArenaAudio.toggleCrowd();
        else if (ClientSetup.WATCH.matches(key,scan)) onClose();
        else return super.keyPressed(key,scan,mods);
        return true;
    }
}
