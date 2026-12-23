package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.ArenaJumbotronBlockEntity;
import com.fatgoats.tcg.client.DuelArenaAudio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** A single mix per listener, even when several players and screens track the same table. */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class ArenaAudio {
    private static final Set<ArenaJumbotronBlockEntity> venues = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<BlockPos,Result> results = new HashMap<>();
    private static final DuelArenaAudio mix = new DuelArenaAudio();
    private static Track music, crowd, cheer;
    private static BlockPos cheerOrigin;
    private static net.minecraft.client.multiplayer.ClientLevel world;
    private record Result(String text, long until) {}

    static void finale(BlockPos pos, String winner) {
        results.put(pos, new Result(winner, System.currentTimeMillis()+5200));
        react(pos,true);
    }

    static String winner(BlockPos pos) {
        Result result = results.get(pos);
        return result == null ? null : result.text();
    }

    static void visible(ArenaJumbotronBlockEntity core) {
        venues.add(core);
    }

    private static boolean audible(SoundSource channel) {
        var options = Minecraft.getInstance().options;
        return options.getSoundSourceVolume(channel)>0 && options.getSoundSourceVolume(SoundSource.MASTER)>0;
    }

    // Relative playback keeps the audience level stable when the camera jumps to another shot.
    // Distance comes from the actual listener, independent of the spectator camera.
    private static final class Track extends AbstractTickableSoundInstance {
        float target;
        Track(String name, SoundSource channel, float gain, boolean repeat) {
            super(SoundEvent.createVariableRangeEvent(new ResourceLocation("fatgoats","arena."+name)),
                    channel, RandomSource.create());
            looping = repeat;
            relative = true;
            attenuation = Attenuation.NONE;
            target = gain;
            volume = repeat ? .001f : gain;
        }
        @Override public void tick() {
            volume = Mth.lerp(target<volume ? .26f : .09f, volume, target);
            if (volume < .002f && target == 0) stop();
        }
    }

    static void react(BlockPos pos, boolean finale) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !audible(SoundSource.AMBIENT)) return;
        var manager = mc.getSoundManager();
        float gain = mix.cheer(finale, cheer!=null && manager.isActive(cheer),
                Math.sqrt(pos.distToCenterSqr(mc.player.position())));
        if (gain <= 0) return;
        cheerOrigin=pos;
        cheer = new Track("cheer",SoundSource.AMBIENT,gain,false);
        manager.play(cheer);
    }

    private static Track loop(Track track, String name, SoundSource channel, float gain) {
        var manager = Minecraft.getInstance().getSoundManager();
        if (!audible(channel)) gain = 0;
        if (track != null && (track.isStopped() || !manager.isActive(track))) track = null;
        if (track == null && gain>.001f) {
            track = new Track(name,channel,gain,true);
            manager.play(track);
        }
        if (track != null) track.target = gain;
        return track;
    }

    public static void toggleSound() {
        DuelArenaAudio.musicEnabled = !DuelArenaAudio.musicEnabled;
        if (!DuelArenaAudio.musicEnabled) {
            if (music!=null) Minecraft.getInstance().getSoundManager().stop(music);
            music = null;
            silenceCrowd();
        }
    }

    public static void toggleCrowd() {
        DuelArenaAudio.crowdEnabled = !DuelArenaAudio.crowdEnabled;
        if (!DuelArenaAudio.crowdEnabled) silenceCrowd();
    }

    private static void silenceCrowd() {
        var manager = Minecraft.getInstance().getSoundManager();
        if (crowd != null) manager.stop(crowd);
        if (cheer != null) manager.stop(cheer);
        crowd = cheer = null;
        cheerOrigin = null;
        mix.reset();
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        var mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END) return;
        if (world != mc.level) {
            if (world != null) clear();
            world = mc.level;
        }
        if (mc.isPaused() || mc.player == null || mc.level == null) return;
        mix.tick();
        if (mc.player.tickCount % 5 != 0) return;
        results.values().removeIf(r -> System.currentTimeMillis() > r.until());
        venues.removeIf(v -> v.isRemoved() || v.getLevel()!=mc.level);
        // A live match takes priority over an idle venue. Standalone tables share the same
        // score instead of starting a second note-block sequencer at the stadium boundary.
        double distance = 24;
        DuelTableWorldRenderer.DuelSnapshot live = null;
        for (var d : DuelTableWorldRenderer.getActiveDuelsNear(mc.player.blockPosition(),25)) {
            double r = Math.sqrt(d.arenaPos().distToCenterSqr(mc.player.position()));
            if (r < distance) { live = d; distance = r; }
        }
        if (live == null) {
            for (var v : venues)
                distance = Math.min(distance,Math.sqrt(v.getBlockPos().distToCenterSqr(mc.player.position())));
        }
        float gain = DuelArenaAudio.distanceGain(distance);
        boolean clutch = live!=null && Math.min(live.lpA(),live.lpB())<=1000;
        music = loop(music,"score",SoundSource.RECORDS,gain*mix.score(live!=null,clutch));
        crowd = loop(crowd,"stands",SoundSource.AMBIENT,gain*mix.stands(live!=null));
        if (cheer!=null && (!audible(SoundSource.AMBIENT) || !cheerOrigin.closerToCenterThan(mc.player.position(),24))) {
            mc.getSoundManager().stop(cheer);
            cheer=null;
        }
    }

    private static void clear() {
        if (music != null) Minecraft.getInstance().getSoundManager().stop(music);
        music=null;
        silenceCrowd();
        results.clear();
        venues.clear();
        world=null;
    }

    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event) { clear(); }
}
