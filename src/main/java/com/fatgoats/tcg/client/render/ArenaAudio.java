package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.ArenaJumbotronBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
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
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class ArenaAudio {
    private static final Set<ArenaJumbotronBlockEntity> venues = Collections.newSetFromMap(new WeakHashMap<>());
    private static Loop music, crowd;
    private static String lastMatch = "";
    private static long lastCue;
    private static final java.util.Map<net.minecraft.core.BlockPos, Result> results = new java.util.HashMap<>();
    record Result(String text, long until) {}
    static void finale(net.minecraft.core.BlockPos pos, String winner) {
        results.put(pos, new Result(winner, System.currentTimeMillis()+5200));
        var mc = Minecraft.getInstance();
        if (com.fatgoats.tcg.client.DuelArenaAudio.musicEnabled && mc.player != null && pos.closerToCenterThan(mc.player.position(),24))
            mc.getSoundManager().play(new SimpleSoundInstance(sound("cheer"), SoundSource.AMBIENT, 1f, .95f, RandomSource.create(), pos));
    }

    static String winner(net.minecraft.core.BlockPos pos) {
        Result result = results.get(pos);
        return result == null ? null : result.text();
    }

    public static boolean nearby() {
        var mc = Minecraft.getInstance();
        return mc.player != null && venues.stream().anyMatch(v -> v.getLevel()==mc.level && !v.isRemoved()
                && v.getBlockPos().closerToCenterThan(mc.player.position(),24));
    }

    static void visible(ArenaJumbotronBlockEntity core) {
        venues.add(core);
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(new ResourceLocation("fatgoats","arena." + name));
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        float target;
        Loop(String name, SoundSource channel) {
            super(sound(name), channel, RandomSource.create());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = .001f;
        }
        @Override public void tick() {
            volume = Mth.lerp(.09f,volume,target);
            if (volume < .002f && target == 0) stop();
        }
    }

    private static Loop mix(Loop loop, String name, SoundSource channel, float gain) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.getSoundSourceVolume(channel) <= 0 || mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0) gain = 0;
        if (gain > 0 && (loop == null || !mc.getSoundManager().isActive(loop))) {
            loop = new Loop(name, channel);
            mc.getSoundManager().play(loop);
        }
        if (loop != null) loop.target = gain;
        return loop;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused() || mc.player == null || mc.level == null) return;
        if (mc.player.tickCount % 5 != 0) return;
        results.values().removeIf(r -> System.currentTimeMillis() > r.until());
        venues.removeIf(v -> v.isRemoved() || v.getLevel() != mc.level);
        ArenaJumbotronBlockEntity nearest = null;
        double distance = 24;
        for (var venue : venues) {
            double r = Math.sqrt(venue.getBlockPos().distToCenterSqr(mc.player.position()));
            if (r < distance) {
                distance = r;
                nearest = venue;
            }
        }
        float gain = Mth.clamp((24 - (float)distance) / 11, 0, 1);
        var d = nearest == null ? null : DuelTableWorldRenderer.getDuelAtTable(nearest.getBlockPos());
        if (!com.fatgoats.tcg.client.DuelArenaAudio.musicEnabled) gain = 0;
        boolean clutch = d != null && Math.min(d.lpA(),d.lpB()) <= 1000;
        music = mix(music,"score",SoundSource.RECORDS, gain * (d == null ? .12f : clutch ? .63f : .46f));
        crowd = mix(crowd,"stands",SoundSource.AMBIENT, gain * (d == null ? .08f : .16f));
        if (d == null) { lastMatch = ""; return; }
        if (gain > 0 && (!lastMatch.equals(d.duelId()) || (lastCue != d.animStartMs() && d.animKind() >= 3))) {
            mc.getSoundManager().play(new SimpleSoundInstance(sound("cheer"),SoundSource.AMBIENT,
                    d.animKind()==4 ? .95f : .62f, 1, RandomSource.create(), nearest.getBlockPos()));
        }
        lastMatch = d.duelId();
        lastCue = d.animStartMs();
    }

    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        var manager = Minecraft.getInstance().getSoundManager();
        if (music != null) manager.stop(music);
        if (crowd != null) manager.stop(crowd);
        crowd = music = null;
        results.clear();
        venues.clear();
        lastMatch = "";
    }
}
