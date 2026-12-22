package com.fatgoats.tcg.client;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.client.render.DuelTableWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Epic Yu-Gi-Oh!-inspired Duel Stadium Music & Crowd Reaction Engine!
 *  - Plays a driving 124 BPM heroic duel soundtrack (layered harp, bass, bell, chime & snare)
 *    automatically whenever you're dueling or spectating near a live duel table!
 *  - Triggers roaring stadium crowd cheers & impact chords on Summons, Strikes, Ultimates & KOs!
 *  - One-click mute toggle right inside the Duel HUD.
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class DuelArenaAudio {
    public static boolean musicEnabled = true;
    private static int step = 0;
    private static int tickAccum = 0;

    // Heroic minor-pentatonic Pharaoh's Colosseum motif (pitch multipliers for note block events)
    private static final float[] LEAD = {
            1.00f, 0f, 1.19f, 1.33f, 1.50f, 0f, 1.33f, 1.19f,
            1.00f, 0f, 0.89f, 1.00f, 1.33f, 0f, 1.50f, 1.78f,
            2.00f, 0f, 1.78f, 1.50f, 1.33f, 0f, 1.50f, 1.33f,
            1.19f, 1.00f, 0.89f, 0f, 1.00f, 0f, 1.50f, 0f
    };
    private static final float[] BASS = {
            0.50f, 0.50f, 0f, 0.50f, 0.59f, 0.59f, 0f, 0.59f,
            0.67f, 0.67f, 0f, 0.67f, 0.59f, 0.59f, 0f, 0.50f
    };

    public static void playCrowdCheer(int animKind) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !musicEnabled) return;
        if (animKind == 3) { // Ultimate eruption!
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.RAID_HORN.get(), 1.25f, 0.38f));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.9f, 0.45f));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.35f, 0.30f));
        } else if (animKind == 4) { // KO crowd roar!
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.15f, 0.45f));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 0.95f, 0.36f));
        } else if (animKind == 1) { // Strike impact cheer
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.35f, 0.25f));
        }
    }

    public static void playSummonChime() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !musicEnabled) return;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.25f, 0.28f));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f, 0.22f));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !musicEnabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (com.fatgoats.tcg.client.render.ArenaAudio.nearby() || DuelTableWorldRenderer.getActiveDuelsNear(mc.player.blockPosition(), 28.0).isEmpty()) {
            step = 0;
            tickAccum = 0;
            return;
        }
        tickAccum++;
        if (tickAccum < 5) return; // ~4 steps/sec (~120 BPM 8th notes)
        tickAccum = 0;

        float leadPitch = LEAD[step % LEAD.length];
        if (leadPitch > 0f) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), leadPitch, 0.10f));
        }
        if (step % 2 == 0) {
            float bassPitch = BASS[(step / 2) % BASS.length];
            if (bassPitch > 0f) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), bassPitch, 0.14f));
            }
        }
        if (step % 4 == 2) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_SNARE.value(), 1.1f, 0.06f));
        }
        if (step % 8 == 0) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), leadPitch > 0f ? leadPitch : 1.0f, 0.08f));
        }
        step++;
    }

    private DuelArenaAudio() {}
}
