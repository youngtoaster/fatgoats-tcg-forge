package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.block.DuelBoundary;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.SummonSequence;
import com.fatgoats.tcg.client.screen.PvPDuelScreen;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * World-space renderer for Live Shrunk-Down Tabletop PvP Duels!
 *  - Switches both duelists into 3rd-person while lifting & shrinking them (1.0 -> 0.18x) onto the Duel Field Table
 *  - Renders a fleshed-out 3D duel field with 3 glowing card slots per side, corner pylons, and standing pads
 *  - Renders hovering 3D cards with strike/guard/ultimate/KO battle animations + floating damage popups
 *  - Renders flank tabletop scoreboards for tiny duelists AND giant overhead jumbotron holograms
 *    (full card preview, stats, HP, LP, KO count, turn & battle log) for giant outside-world spectators!
 */
@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
public final class DuelTableWorldRenderer {
    private static final float TINY_SCALE = 0.18f;
    private static final long SHRINK_MS = 2400L;
    private static final long ANIM_MS = 1350L;

    private static final class TableDuelClient {
        final String duelId;
        BlockPos arenaPos;
        String dimension;
        boolean isNpc = false;
        int npcDiff = 0;
        UUID idA, idB;
        String nameA = "", nameB = "";
        boolean shrunk = false;
        boolean switchedToFirstPerson = false;
        String cardA = "", cardB = "", defeated = "";
        int slotHpA = 0, slotHpB = 0;
        int lpA = 4000, lpB = 4000;
        int ultA, ultB, turn;
        int koA = 0, koB = 0;
        boolean guardA = false, guardB = false;
        boolean defModeA = false, defModeB = false;
        int hype = 0;
        final SummonSequence.Track playA=new SummonSequence.Track(), playB=new SummonSequence.Track();

        SummonSequence play(boolean a) {
            Minecraft mc=Minecraft.getInstance();
            if(mc.player==null || (a?cardA:cardB).isEmpty()) return SummonSequence.DONE;
            return (a?playA:playB).frame(mc.player.tickCount,mc.getFrameTime());
        }
        boolean turnA = true;
        int animKind = 0;
        boolean animFromA = true;
        int animDmg = 0;
        int animSeq = 0;
        String log = "";
        final long createdMs;
        long animStartMs = 0L;

        TableDuelClient(String duelId, long createdMs) {
            this.duelId = duelId;
            this.createdMs = createdMs;
        }

        void apply(CompoundTag t, long now) {
            this.dimension = t.getString("Dimension");
            this.arenaPos = new BlockPos(t.getInt("X"), t.getInt("Y"), t.getInt("Z"));
            this.isNpc = t.getBoolean("IsNpc");
            this.npcDiff = t.getInt("NpcDiff");
            try { this.idA = UUID.fromString(t.getString("IdA")); } catch (Exception ignored) {}
            try { this.idB = UUID.fromString(t.getString("IdB")); } catch (Exception ignored) {}
            this.nameA = t.getString("NameA");
            this.nameB = t.getString("NameB");
            this.shrunk = t.getBoolean("Shrunk");
            if (t.getInt("AnimSeq") != animSeq) {
                defeated = t.getInt("AnimKind")==4 ? (t.getBoolean("AnimFromA") ? cardB : cardA) : "";
            }
            this.cardA = t.getString("CardA");
            this.cardB = t.getString("CardB");
            this.slotHpA = t.getInt("SlotHpA");
            this.slotHpB = t.getInt("SlotHpB");
            this.ultA = t.getInt("UltA");
            this.ultB = t.getInt("UltB");
            this.turn = t.getInt("Turn");
            this.lpA = t.getInt("LpA");
            this.lpB = t.getInt("LpB");
            this.koA = t.getInt("KoA");
            this.koB = t.getInt("KoB");
            this.guardA = t.getBoolean("GuardA");
            this.guardB = t.getBoolean("GuardB");
            this.defModeA = t.getBoolean("DefModeA");
            this.defModeB = t.getBoolean("DefModeB");
            this.hype = t.getInt("Hype");
            var viewer=Minecraft.getInstance().player;
            if(viewer!=null) {
                playA.update(t.getInt("SummonSeqA"),t.getInt("SummonAgeA"),viewer.tickCount);
                playB.update(t.getInt("SummonSeqB"),t.getInt("SummonAgeB"),viewer.tickCount);
            }
            this.turnA = t.getBoolean("TurnA");
            int nextSeq = t.getInt("AnimSeq");
            if (nextSeq != this.animSeq) {
                if (com.fatgoats.tcg.client.DuelArenaAudio.reaction(animSeq,nextSeq,t.getInt("AnimKind"),lpA,lpB)
                        && inCurrentLevel()) ArenaAudio.react(arenaPos,false);
                this.animSeq = nextSeq;
                this.animKind = t.getInt("AnimKind");
                this.animFromA = t.getBoolean("AnimFromA");
                this.animDmg = t.getInt("AnimDmg");
                this.animStartMs = now;
                if(animKind>=5) animStartMs-=50L*t.getInt(animFromA?"SummonAgeA":"SummonAgeB");
            }
            this.log = t.getString("Log");
        }

        boolean inCurrentLevel() {
            var level=Minecraft.getInstance().level;
            return level!=null && level.dimension().location().toString().equals(dimension);
        }

        boolean involves(UUID uuid) {
            return uuid != null && (uuid.equals(idA) || uuid.equals(idB));
        }
    }

    private static final Map<String, TableDuelClient> DUELS = new ConcurrentHashMap<>();
    private static final ThreadLocal<Deque<Boolean>> SCALE_STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private static CameraType savedCamera = null;
    private static boolean cameraSwitched = false;

    public static void triggerUpdate(String duelId, CompoundTag tag, boolean ended) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (ended) {
            TableDuelClient done = DUELS.remove(duelId);
            if (done != null && done.inCurrentLevel() && (done.lpA <= 0 || done.lpB <= 0)) {
                ArenaAudio.finale(done.arenaPos, done.log);
            }
            if (mc.player != null && done != null && done.involves(mc.player.getUUID())
                    && !isLocalInAnyDuel(mc.player.getUUID())) {
                mc.player.setNoGravity(false);
                mc.player.refreshDimensions();
                restoreCamera();
            }
            return;
        }
        TableDuelClient d = DUELS.computeIfAbsent(duelId, id -> new TableDuelClient(id, now));
        boolean wasShrunk = d.shrunk;
        d.apply(tag, now);
        if (mc.player != null && d.involves(mc.player.getUUID())) {
            if (!d.shrunk) {
                // Intro lift & shrink cinematic plays in 3rd-person!
                switchToThirdPerson(mc);
            } else if (!d.switchedToFirstPerson || !wasShrunk) {
                // Default cleanly to 1st-person AND lower eye height to 0.18x tiny player size!
                d.switchedToFirstPerson = true;
                mc.player.refreshDimensions();
                if (!cameraSwitched) {
                    savedCamera = mc.options.getCameraType();
                    cameraSwitched = true;
                }
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
        }
    }

    /** Read-only snapshot exposed to the Stadium Jumbotron 3-Screen Camera Renderer! */
    public record DuelSnapshot(
            String duelId, BlockPos arenaPos, boolean isNpc, int npcDiff,
            UUID idA, UUID idB, String nameA, String nameB,
            String cardA, String cardB, int slotHpA, int slotHpB,
            int lpA, int lpB, int koA, int koB, int ultA, int ultB, int turn,
            boolean guardA, boolean guardB, boolean defModeA, boolean defModeB, int hype, boolean turnA,
            int animKind, boolean animFromA, int animDmg, long animStartMs,
            String log, SummonSequence playA, SummonSequence playB
    ) {
        public boolean playing(){return playA.active() || playB.active();}
        public boolean featuredA(){return playA.active() && (!playB.active() || playA.age()<=playB.age());}
    }

    /** Linked center tables registered by Stadium Jumbotron renderers so we don't draw duplicate overhead holograms! */
    public static final java.util.Set<BlockPos> LINKED_JUMBOTRON_TABLES = ConcurrentHashMap.newKeySet();

    public static DuelSnapshot getDuelAtTable(BlockPos pos) {
        if (pos == null) return null;
        for (TableDuelClient d : DUELS.values()) {
            if (d.arenaPos != null && d.arenaPos.equals(pos)) {
                return new DuelSnapshot(
                        d.duelId, d.arenaPos, d.isNpc, d.npcDiff,
                        d.idA, d.idB, d.nameA, d.nameB,
                        d.cardA, d.cardB, d.slotHpA, d.slotHpB,
                        d.lpA, d.lpB, d.koA, d.koB, d.ultA, d.ultB, d.turn,
                        d.guardA, d.guardB, d.defModeA, d.defModeB, d.hype, d.turnA,
                        d.animKind, d.animFromA, d.animDmg, d.animStartMs,
                        d.log,d.play(true),d.play(false)
                );
            }
        }
        return null;
    }

    public static List<DuelSnapshot> getActiveDuelsNear(BlockPos center, double maxDist) {
        List<DuelSnapshot> out = new ArrayList<>();
        double maxSq = maxDist * maxDist;
        for (TableDuelClient d : DUELS.values()) {
            if (d.arenaPos == null) continue;
            if (d.inCurrentLevel() && d.arenaPos.distSqr(center) <= maxSq) {
                out.add(new DuelSnapshot(
                        d.duelId, d.arenaPos, d.isNpc, d.npcDiff,
                        d.idA, d.idB, d.nameA, d.nameB,
                        d.cardA, d.cardB, d.slotHpA, d.slotHpB,
                        d.lpA, d.lpB, d.koA, d.koB, d.ultA, d.ultB, d.turn,
                        d.guardA, d.guardB, d.defModeA, d.defModeB, d.hype, d.turnA,
                        d.animKind, d.animFromA, d.animDmg, d.animStartMs,
                        d.log,d.play(true),d.play(false)
                ));
            }
        }
        return out;
    }

    public static boolean isLocalInAnyDuel(UUID uuid) {
        for (TableDuelClient d : DUELS.values()) {
            if (d.involves(uuid)) return true;
        }
        return false;
    }

    public static SummonSequence localPlay(boolean ownOnly) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.player!=null) for(var d:DUELS.values()) {
            if(!d.involves(mc.player.getUUID())) continue;
            boolean a=mc.player.getUUID().equals(d.idA);
            SummonSequence own=d.play(a);
            return own.active() || ownOnly ? own : d.play(!a);
        }
        return SummonSequence.DONE;
    }

    // Track just the local player's card. Only the rendered lens changes, never the player's aim.
    @SubscribeEvent public static void followPlay(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc=Minecraft.getInstance();
        if(!(mc.screen instanceof PvPDuelScreen) || mc.player==null || !mc.options.getCameraType().isFirstPerson()) return;
        for(var d:DUELS.values()) {
            if(!d.involves(mc.player.getUUID())) continue;
            boolean a=mc.player.getUUID().equals(d.idA);
            SummonSequence f=d.play(a);
            if(!f.active()) return;
            Vec3 eye=event.getCamera().getPosition();
            Vec3 dir=Vec3.atBottomCenterOf(d.arenaPos).add(f.x(a),.8+f.aimHeight(),f.z(a)).subtract(eye);
            float yaw=(float)Math.toDegrees(Math.atan2(-dir.x,dir.z));
            float pitch=(float)Math.toDegrees(Math.atan2(-dir.y,dir.horizontalDistance()));
            event.setYaw(event.getYaw()+f.focus()*Mth.wrapDegrees(yaw-event.getYaw()));
            event.setPitch(Mth.lerp(f.focus(),event.getPitch(),pitch));
            return;
        }
    }

    @SubscribeEvent public static void hideHandDuringPlay(RenderHandEvent event) {
        if(Minecraft.getInstance().screen instanceof PvPDuelScreen && localPlay(true).active()) event.setCanceled(true);
    }

    private static void switchToThirdPerson(Minecraft mc) {
        if (!cameraSwitched) {
            savedCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            cameraSwitched = true;
        }
    }

    private static void restoreCamera() {
        if (cameraSwitched) {
            Minecraft mc = Minecraft.getInstance();
            if (savedCamera != null) mc.options.setCameraType(savedCamera);
            savedCamera = null;
            cameraSwitched = false;
        }
    }

    /** Sets the tiny duelists' true hitbox & 1st-person camera EYE HEIGHT to match their 0.18x shrunken body! */
    public static boolean isShrunkPlayer(UUID uuid) {
        for (TableDuelClient d : DUELS.values()) {
            if (d.shrunk && d.involves(uuid)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onEntitySizeClient(EntityEvent.Size event) {
        if (!event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof Player p)) return;
        if (!isShrunkPlayer(p.getUUID())) return;
        event.setNewSize(EntityDimensions.scalable(0.22f, 0.36f));
        event.setNewEyeHeight(0.30f); // Exact tiny player eye height right on the Duel Field!
    }

    /** Keeps the local tiny player rock-solid on their table pad client-side so gravity never drops them! */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || DUELS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        UUID me = mc.player.getUUID();
        for (TableDuelClient d : DUELS.values()) {
            if (d.arenaPos == null) continue;
            if (!d.involves(me)) {
                if (!mc.level.dimension().location().toString().equals(d.dimension)
                        || (mc.level.getPlayerByUUID(d.idA) == null && (d.isNpc || mc.level.getPlayerByUUID(d.idB) == null))) {
                    DUELS.remove(d.duelId);
                    continue;
                }
                DuelBoundary.keepOutside(mc.player, DuelBoundary.field(d.arenaPos));
                continue;
            }
            if (d.shrunk) {
                boolean isA = me.equals(d.idA);
                double tx = d.arenaPos.getX() + 0.5;
                double ty = d.arenaPos.getY() + 0.80;
                double tz = d.arenaPos.getZ() + (isA ? -1.95 : 2.95);
                mc.player.setNoGravity(true);
                mc.player.setDeltaMovement(Vec3.ZERO);
                mc.player.setPos(tx, ty, tz);
                mc.player.setOnGround(true);
                mc.player.fallDistance = 0f;
            }
            return;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DUELS.clear();
        LINKED_JUMBOTRON_TABLES.clear();
        restoreCamera();
    }

    /** Shrinks both duelists smoothly down to tiny tabletop size (0.18x) — visible to spectators & duelists! */
    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (DUELS.isEmpty()) {
            SCALE_STACK.get().push(false);
            return;
        }
        Player p = event.getEntity();
        float scale = getDuelScaleFor(p.getUUID(), System.currentTimeMillis());
        if (scale < 0.999f) {
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.scale(scale, scale, scale);
            SCALE_STACK.get().push(true);
        } else {
            SCALE_STACK.get().push(false);
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        Deque<Boolean> st = SCALE_STACK.get();
        if (!st.isEmpty() && st.pop()) {
            event.getPoseStack().popPose();
        }
    }

    public static float getActiveDuelScale(UUID uuid) {
        return getDuelScaleFor(uuid, System.currentTimeMillis());
    }

    private static float getDuelScaleFor(UUID uuid, long now) {
        for (TableDuelClient d : DUELS.values()) {
            if (!d.involves(uuid)) continue;
            if (d.shrunk) return TINY_SCALE;
            float t = Mth.clamp((now - d.createdMs) / (float) SHRINK_MS, 0f, 1f);
            float ease = t * t * (3f - 2f * t);
            return Mth.lerp(ease, 1.0f, TINY_SCALE);
        }
        return 1.0f;
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        if (DUELS.isEmpty()) {
            if (cameraSwitched) restoreCamera();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (mc.player != null && cameraSwitched && !isLocalInAnyDuel(mc.player.getUUID())) {
            restoreCamera();
        }

        Vec3 camPos = event.getCamera().getPosition();
        float camYaw = event.getCamera().getYRot();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        long now = System.currentTimeMillis();
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        for (TableDuelClient d : DUELS.values()) {
            if (d.arenaPos == null) continue;
            double cx = d.arenaPos.getX() + 0.5;
            double cy = d.arenaPos.getY() + 0.80; // Raised cleanly above the 0.72 DuelArenaBlock top so ZERO clipping!
            double cz = d.arenaPos.getZ() + 0.5;
            if (camPos.distanceToSqr(cx, cy, cz) > 64.0 * 64.0) continue;

            pose.pushPose();
            pose.translate(cx - camPos.x, cy - camPos.y, cz - camPos.z);
            renderSingleDuelTable(pose, buffers, font, d, mc, camYaw, now, timeSec, event.getPartialTick());
            pose.popPose();
        }

        buffers.endBatch();
    }

    private static void renderPlayedCard(PoseStack pose,MultiBufferSource buffers,CardDefinition card,
                                         SummonSequence f,boolean a,boolean defense,float time) {
        pose.pushPose();
        pose.translate(f.x(a),f.y(),f.z(a));
        pose.mulPose(Axis.YP.rotationDegrees(a?180:0));
        pose.mulPose(Axis.XP.rotationDegrees(f.tilt()));
        if(defense)pose.mulPose(Axis.ZP.rotationDegrees(a?90:-90));
        float scale=f.scale();
        pose.scale(scale,scale,scale);
        // Both sides can read the reveal. Once flat, the original front faces up and the back faces the felt.
        if(f.age()<SummonSequence.LANDED) {
            CardRenderUtil.renderCardDoubleSided3D(pose,buffers,card,false,
                    CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,time);
        } else {
            CardRenderUtil.renderCard3D(pose,buffers,card,false,false,0,
                    CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,time);
        }
        pose.popPose();
    }

    private static void renderSingleDuelTable(
            PoseStack pose, MultiBufferSource buffers, Font font,
            TableDuelClient d, Minecraft mc, float camYaw, long now, float timeSec, float partialTick
    ) {
        CardDefinition defA = d.cardA.isEmpty() ? null : ModCards.get(d.cardA);
        CardDefinition defB = d.cardB.isEmpty() ? null : ModCards.get(d.cardB);
        long animElapsed = d.animKind > 0 ? (now - d.animStartMs) : ANIM_MS + 1;
        boolean animActive = animElapsed >= 0 && animElapsed < ANIM_MS;
        float at = animActive ? (animElapsed / (float) ANIM_MS) : 1f;

        // ============================================================
        // PASS 1: ALL SOLID 3D GEOMETRY FIRST (Grand 5.2 x 6.0 Arena Table!)
        // ============================================================
        boolean hasStadiumJumbotron = LINKED_JUMBOTRON_TABLES.contains(d.arenaPos)
                || mc.level.getBlockState(d.arenaPos).getBlock() instanceof com.fatgoats.tcg.block.EclipseArenaBlock;
        EclipseStage.table(pose,buffers,timeSec,d.turnA,d.lpA,d.lpB,d.ultA,d.ultB);
        float[] pxCorners = {-2.46f, 2.46f, -2.46f, 2.46f};
        float[] pzCorners = {-2.81f, -2.81f, 2.81f, 2.81f};
        float slotAX = -SummonSequence.SLOT_X, slotAZ = -SummonSequence.SLOT_Z;
        float slotBX = SummonSequence.SLOT_X, slotBZ = SummonSequence.SLOT_Z;
        float aX = slotAX, aY = 0.05f, aZ = slotAZ;
        float bX = slotBX, bY = 0.05f, bZ = slotBZ;
        float atkProgA = 0f, atkProgB = 0f, recoilA = 0f, recoilB = 0f;

        if (animActive) {
            float progress = Math.min(1f, at * 1.35f);
            float lunge = Mth.sin(progress * (float) Math.PI);
            if (d.animKind == 1) { // Strike: summoned character lunges/fires straight at rival!
                if (d.animFromA) {
                    atkProgA = progress;
                    aX += lunge * 1.55f; aZ += lunge * 1.05f;
                    if (progress > 0.35f) recoilB = (1f - progress) * 1.5f;
                } else {
                    atkProgB = progress;
                    bX -= lunge * 1.55f; bZ -= lunge * 1.05f;
                    if (progress > 0.35f) recoilA = (1f - progress) * 1.5f;
                }
            } else if (d.animKind == 3) { // Ultimate: levitates skyward & blasts full-power attack!
                float lift = Mth.sin(at * (float) Math.PI);
                if (d.animFromA) {
                    atkProgA = progress;
                    aY += lift * 0.65f; aX += lunge * 0.90f; aZ += lunge * 0.62f;
                    if (progress > 0.32f) recoilB = (1f - progress) * 1.8f;
                } else {
                    atkProgB = progress;
                    bY += lift * 0.65f; bX -= lunge * 0.90f; bZ -= lunge * 0.62f;
                    if (progress > 0.32f) recoilA = (1f - progress) * 1.8f;
                }
            } else if (d.animKind == 4) { // KO impact shatter!
                if (d.animFromA) { atkProgA = progress; recoilB = 1.6f * (1f - at); }
                else { atkProgB = progress; recoilA = 1.6f * (1f - at); }
            }
        }

        SummonSequence playA=d.play(true), playB=d.play(false);
        float sumA=playA.spawn(), sumB=playB.spawn();
        if(defA!=null) renderPlayedCard(pose,buffers,defA,playA,true,d.defModeA,timeSec);
        if(defB!=null) renderPlayedCard(pose,buffers,defB,playB,false,d.defModeB,timeSec);

        // Re-acquire fresh solid buffer after card texture switches!
        VertexConsumer whiteSolid = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));

        // Mini glowing 3D Deck Stack & Graveyard (KO) pedestals flanking each side!
        CardRenderUtil.renderBox(whiteSolid, pose, 1.98f, 0.0f, -1.30f, 2.34f, 0.28f, -0.82f, 26, 48, 88, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(whiteSolid, pose, -2.34f, 0.0f, 0.82f, -1.98f, 0.28f, 1.30f, 82, 26, 42, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        if (d.koB > 0) CardRenderUtil.renderBox(whiteSolid, pose, -2.34f, 0.0f, -1.30f, -1.98f, Math.min(0.45f, 0.12f * d.koB), -0.82f, 132, 32, 42, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        if (d.koA > 0) CardRenderUtil.renderBox(whiteSolid, pose, 1.98f, 0.0f, 0.82f, 2.34f, Math.min(0.45f, 0.12f * d.koA), 1.30f, 132, 32, 42, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        // Standalone overhead hologram cards (SKIP inside stadium since the 3-screen Jumbotron displays them!)
        if (!hasStadiumJumbotron) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180f - camYaw));
            if (defA != null) {
                pose.pushPose();
                pose.translate(-1.55f, 2.75f + Mth.sin(timeSec * 1.9f) * 0.06f, 0f);
                pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(timeSec * 1.3f) * 14f));
                pose.scale(0.95f, 0.95f, 0.95f);
                CardRenderUtil.renderCard3D(pose, buffers, defA, false, false, 0,
                        CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
                pose.popPose();
            }
            if (defB != null) {
                pose.pushPose();
                pose.translate(1.55f, 2.75f + Mth.sin(timeSec * 1.9f + 1.5f) * 0.06f, 0f);
                pose.mulPose(Axis.YP.rotationDegrees(-Mth.sin(timeSec * 1.3f) * 14f));
                pose.scale(0.95f, 0.95f, 0.95f);
                CardRenderUtil.renderCard3D(pose, buffers, defB, false, false, 0,
                        CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec);
                pose.popPose();
            }
            pose.popPose();
        }

        // Tiny animated 3D NPC Rival Duelist standing on Side B pad (dz = +2.45)!
        if (d.isNpc) {
            float npcScale = d.shrunk ? TINY_SCALE : Mth.lerp(
                    Mth.clamp((now - d.createdMs) / (float) SHRINK_MS, 0f, 1f), 1.0f, TINY_SCALE);
            float npcLift = d.shrunk ? 0f : (1f - Mth.clamp((now - d.createdMs) / (float) SHRINK_MS, 0f, 1f)) * 1.25f;
            boolean npcAtkAnim = animActive && !d.animFromA && (d.animKind == 1 || d.animKind == 3);
            VertexConsumer npcVc = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
            pose.pushPose();
            pose.translate(0f, 0f, 2.45f);
            pose.mulPose(Axis.YP.rotationDegrees(180f));
            renderNpcRivalAvatar(npcVc, pose, d.npcDiff, npcScale, npcLift, npcAtkAnim, at, timeSec);
            pose.popPose();
        }

        // Preserve the last defeated mesh locally while the authoritative slot is already empty.
        if (animActive && d.animKind==4 && at<.78f && !d.defeated.isEmpty()) {
            float sign=d.animFromA?1:-1;
            float fall=at/.78f;
            float scale=1-fall*fall;
            pose.pushPose();
            pose.translate(sign*(1.36f+.45f*fall),.05f+.48f*Mth.sin(Mth.PI*fall),sign*.88f);
            pose.mulPose(Axis.YP.rotationDegrees(260*fall-sign*90));
            pose.mulPose(Axis.XP.rotationDegrees(-84*fall));
            pose.scale(scale,scale,scale);
            CardCharacterModels.renderCharacter(buffers,pose,ModCards.get(d.defeated),timeSec,1,0,0,false);
            pose.popPose();
        }

        // Project the current pair of fighters from their cards.
        if (defA != null && playA.visible()) {
            float yawToB = (float) Math.toDegrees(Math.atan2(bX - aX, bZ - aZ));
            pose.pushPose();
            pose.translate(aX, aY, aZ);
            pose.mulPose(Axis.YP.rotationDegrees(playA.yaw(true,yawToB)));
            CardCharacterModels.renderCharacter(buffers, pose, defA, timeSec, sumA, atkProgA, recoilA, d.defModeA || d.guardA);
            pose.popPose();
        }
        if (defB != null && playB.visible()) {
            float yawToA = (float) Math.toDegrees(Math.atan2(aX - bX, aZ - bZ));
            pose.pushPose();
            pose.translate(bX, bY, bZ);
            pose.mulPose(Axis.YP.rotationDegrees(playB.yaw(false,yawToA)));
            CardCharacterModels.renderCharacter(buffers, pose, defB, timeSec, sumB, atkProgB, recoilB, d.defModeB || d.guardB);
            pose.popPose();
        }

        // ============================================================
        // PASS 2: TRANSLUCENT VFX (Millennium Compass, 3D Summon Pillars, Spell/Trap Slots!)
        // ============================================================
        VertexConsumer glowVc = buffers.getBuffer(RenderType.entityTranslucent(CardRenderUtil.WHITE));

        // Spinning golden Millennium Compass Ring right in the center of the field!
        pose.pushPose();
        pose.translate(0f, 0.025f, 0f);
        pose.mulPose(Axis.YP.rotationDegrees(timeSec * (d.hype >= 100 ? 85f : 26f)));
        drawRingXZ(glowVc, pose, 0f, 0f, 0f, 0.88f, 0.045f,
                d.hype >= 100 ? 255 : 245, d.hype >= 100 ? 118 : 206, d.hype >= 100 ? 248 : 98, 195);
        drawRingXZ(glowVc, pose, 0f, 0f, 0f, 0.56f, 0.032f, 98, 224, 255, 165);
        pose.popPose();

        // 3D Golden Summoning Portal Pillars when cards materialize onto the field!
        if (playA.visible() && sumA < 1f && defA != null) {
            float saInv = 1f - sumA;
            CardRenderUtil.renderBox(glowVc, pose, aX - 0.42f, 0.0f, aZ - 0.42f, aX + 0.42f, 3.2f, aZ + 0.42f,
                    98, 228, 255, (int) (135 * saInv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            drawRingXZ(glowVc, pose, aX, 0.05f + sumA * 1.4f, aZ, 0.45f + sumA * 0.65f, 0.06f, 255, 224, 98, (int) (220 * saInv));
        }
        if (playB.visible() && sumB < 1f && defB != null) {
            float sbInv = 1f - sumB;
            CardRenderUtil.renderBox(glowVc, pose, bX - 0.42f, 0.0f, bZ - 0.42f, bX + 0.42f, 3.2f, bZ + 0.42f,
                    255, 118, 138, (int) (135 * sbInv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            drawRingXZ(glowVc, pose, bX, 0.05f + sumB * 1.4f, bZ, 0.45f + sumB * 0.65f, 0.06f, 255, 224, 98, (int) (220 * sbInv));
        }

        // Floating DEF Mode translucent cyan energy walls wrapping the summoned character!
        if (d.defModeA && defA != null) {
            drawShieldDome(glowVc, pose, aX, aY + 0.82f, aZ, 0.72f, 0.85f, 0.34f, 98, 224, 255, 65);
        }
        if (d.defModeB && defB != null) {
            drawShieldDome(glowVc, pose, bX, bY + 0.82f, bZ, 0.72f, 0.85f, 0.34f, 98, 224, 255, 65);
        }

        // Extra back-row Spell/Trap glowing holo pads (gives classic Yu-Gi-Oh! 2-row field look!)
        for (float sx : new float[]{-1.36f, 0.0f, 1.36f}) {
            drawFlatSlot(glowVc, pose, sx, -1.78f, 0.36f, 0.26f, 180, 118, 248, 85);
            drawFlatSlot(glowVc, pose, sx, 1.78f, 0.36f, 0.26f, 180, 118, 248, 85);
        }

        // 3 larger glowing card slots per side
        float[] slotXs = {-1.36f, 0.0f, 1.36f};
        for (int i = 0; i < 3; i++) {
            int alphaA = (i == 0 && defA != null) ? 215 : 105;
            drawFlatSlot(glowVc, pose, slotXs[i], -0.88f, 0.48f, 0.62f, 98, 214, 245, alphaA);
            int alphaB = (i == 2 && defB != null) ? 215 : 105;
            drawFlatSlot(glowVc, pose, slotXs[i], 0.88f, 0.48f, 0.62f, 255, 112, 128, alphaB);
        }

        // Tiny player standing pads at dz = -2.45 & +2.45
        drawRingXZ(glowVc, pose, 0f, 0.018f, -2.45f, 0.42f, 0.05f,
                98, 214, 245, d.turnA ? 230 : 110);
        drawRingXZ(glowVc, pose, 0f, 0.018f, 2.45f, 0.42f, 0.05f,
                255, 112, 128, !d.turnA ? 230 : 110);

        // Idle ambient motes, turn pulse, clash burst, low-LP tension, victory celebration.
        for (int i = 0; i < 18; i++) {
            float ang = timeSec * 0.7f + i * 0.35f;
            float rad = 1.1f + 0.35f * Mth.sin(timeSec * 1.4f + i);
            float mx = Mth.cos(ang) * rad;
            float mz = Mth.sin(ang * 1.3f) * rad * 0.8f;
            float my = 0.18f + 0.22f * (0.5f + 0.5f * Mth.sin(timeSec * 2.1f + i));
            CardRenderUtil.renderBox(glowVc, pose, mx - 0.02f, my, mz - 0.02f, mx + 0.02f, my + 0.04f, mz + 0.02f,
                    i % 2 == 0 ? 98 : 255, i % 2 == 0 ? 224 : 176, i % 2 == 0 ? 255 : 72, 140,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        float pulse = 0.55f + 0.45f * Mth.sin(timeSec * 4.2f);
        drawRingXZ(glowVc, pose, 0f, 0.03f, 0f, 1.15f + 0.08f * pulse, 0.03f,
                d.turnA ? 98 : 255, d.turnA ? 224 : 112, d.turnA ? 255 : 128, (int) (90 + 80 * pulse));
        if (animActive && (d.animKind == 1 || d.animKind == 3 || d.animKind == 4)) {
            float burst = 0.35f + at * 1.4f;
            drawRingXZ(glowVc, pose, 0f, 0.12f, 0f, burst, 0.05f, 255, 214, 98, (int) (220 * (1f - at)));
            drawRingXZ(glowVc, pose, 0f, 0.18f, 0f, burst * 0.62f, 0.04f, 255, 255, 255, (int) (180 * (1f - at)));
        }
        if (d.lpA < 1200 || d.lpB < 1200) {
            int tension = (int) (70 + 50 * Mth.sin(timeSec * 9f));
            CardRenderUtil.renderBox(glowVc, pose, -2.5f, 0.0f, -2.9f, 2.5f, 0.04f, 2.9f,
                    255, 64, 72, tension, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        if (d.lpA <= 0 || d.lpB <= 0 || d.koA >= 3 || d.koB >= 3) {
            for (int i = 0; i < 12; i++) {
                float ang = timeSec * 3f + i * 0.52f;
                float rad = 0.4f + (timeSec * 0.8f + i * 0.1f) % 1.6f;
                CardRenderUtil.renderBox(glowVc, pose, Mth.cos(ang) * rad - 0.03f, 0.4f + i * 0.08f, Mth.sin(ang) * rad - 0.03f,
                        Mth.cos(ang) * rad + 0.03f, 0.48f + i * 0.08f, Mth.sin(ang) * rad + 0.03f,
                        255, 214, 98, 180, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }

        // Dramatic light shafts over the active duel table.
        CardRenderUtil.renderBox(glowVc, pose, -0.55f, 0.05f, -0.55f, 0.55f, 4.4f, 0.55f,
                255, 226, 140, 28, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(glowVc, pose, -0.22f, 0.05f, -0.22f, 0.22f, 4.6f, 0.22f,
                186, 252, 255, 36, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        // Corner pylon vertical light beams
        for (int i = 0; i < 4; i++) {
            float px = pxCorners[i], pz = pzCorners[i];
            boolean sideACorner = pz < 0;
            int r = sideACorner ? 98 : 255, g = sideACorner ? 214 : 108, b = sideACorner ? 245 : 122;
            CardRenderUtil.renderBox(glowVc, pose, px - 0.045f, 1.08f, pz - 0.045f, px + 0.045f, 3.60f, pz + 0.045f,
                    r, g, b, 50, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }

        // Active energy guard shields wrapping the summoned characters!
        if (d.guardA && defA != null) {
            drawShieldDome(glowVc, pose, aX, aY + 0.82f, aZ, 0.68f, 0.88f, 0.38f, 98, 224, 255, 95);
        }
        if (d.guardB && defB != null) {
            drawShieldDome(glowVc, pose, bX, bY + 0.82f, bZ, 0.68f, 0.88f, 0.38f, 98, 224, 255, 95);
        }

        // Shrinking magic vortex rings around BOTH players (or NPC pad!) during lift/pull-in!
        if (!d.shrunk) {
            renderShrinkVortex(glowVc, pose, mc, d.idA, d.arenaPos, timeSec, partialTick, 98, 214, 245);
            if (d.isNpc) {
                for (int k = 0; k < 3; k++) {
                    float ry = 0.30f + k * 0.48f + Mth.sin(timeSec * 6f + k) * 0.08f;
                    drawRingXZ(glowVc, pose, 0f, ry, 2.45f, 0.52f + 0.14f * Mth.sin(timeSec * 8f + k), 0.055f, 240, 140, 232, 195);
                }
            } else {
                renderShrinkVortex(glowVc, pose, mc, d.idB, d.arenaPos, timeSec, partialTick, 240, 140, 232);
            }
        }

        // Big Battle Animations across the grand field!
        if (animActive) {
            float defX = d.animFromA ? slotBX : slotAX;
            float defZ = d.animFromA ? 0.88f : -0.88f;
            float atkX = d.animFromA ? slotAX : slotBX;
            float atkZ = d.animFromA ? -0.88f : 0.88f;
            float inv = 1f - at;
            if (d.animKind == 1) {
                drawRingXZ(glowVc, pose, defX, 0.72f, defZ, 0.22f + at * 1.45f, 0.075f, 255, 220, 110, (int) (220 * inv));
                renderBurstShards(glowVc, pose, defX, 0.72f, defZ, at, 18, 255, 210, 105, inv);
            } else if (d.animKind == 2) {
                drawRingXZ(glowVc, pose, atkX, 0.62f, atkZ, 0.36f + at * 1.05f, 0.065f, 105, 232, 255, (int) (220 * inv));
            } else if (d.animKind == 3) {
                // Aim the pulse along the diagonal between the two slots.
                float length=(float)Math.hypot(defX-atkX,defZ-atkZ);
                float bw=.035f+.12f*inv;
                pose.pushPose();
                pose.translate(atkX,.72f,atkZ);
                pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(defX-atkX,defZ-atkZ))));
                float reach=length*Math.min(1,at*4);
                if (reach>0) {
                    CardRenderUtil.renderBox(glowVc,pose,-bw,-bw,0,bw,bw,reach,245,99,255,
                            (int)(138*inv),CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
                    CardRenderUtil.renderBox(glowVc,pose,-bw*.4f,-bw*.4f,0,bw*.4f,bw*.4f,reach,255,244,191,
                            (int)(255*inv),CardRenderUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
                }
                pose.popPose();
                drawRingXZ(glowVc, pose, defX, 0.72f, defZ, 0.30f + at * 2.15f, 0.09f, 255, 120, 240, (int) (230 * inv));
                renderBurstShards(glowVc, pose, defX, 0.76f, defZ, at, 32, 255, 165, 245, inv);
            } else if (d.animKind == 6) {
                for (int i=0; i<3; i++) {
                    float sweep=(at+i/3f)%1;
                    drawRingXZ(glowVc,pose,atkX,.06f+1.9f*sweep,atkZ,.65f-.35f*sweep,.043f,
                            255,195,88,(int)(230*inv));
                }
            } else if (d.animKind == 4) {
                drawRingXZ(glowVc, pose, defX, 0.74f, defZ, 0.34f + at * 2.40f, 0.11f, 255, 92, 92, (int) (240 * inv));
                renderBurstShards(glowVc, pose, defX, 0.76f, defZ, at, 36, 255, 98, 98, inv);
            }
        }

        // Standalone aura frames (skip inside stadium!)
        if (!hasStadiumJumbotron) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180f - camYaw));
            if (defA != null) {
                int rgb = defA.rarity().rgb;
                pose.pushPose();
                pose.translate(-1.55f, 2.75f + Mth.sin(timeSec * 1.9f) * 0.06f, 0f);
                pose.scale(0.95f, 0.95f, 0.95f);
                drawAuraFrame(glowVc, pose, 0.39f, 0.52f, 0.045f, (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 165);
                pose.popPose();
            }
            if (defB != null) {
                int rgb = defB.rarity().rgb;
                pose.pushPose();
                pose.translate(1.55f, 2.75f + Mth.sin(timeSec * 1.9f + 1.5f) * 0.06f, 0f);
                pose.scale(0.95f, 0.95f, 0.95f);
                drawAuraFrame(glowVc, pose, 0.39f, 0.52f, 0.045f, (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 165);
                pose.popPose();
            }
            CardRenderUtil.renderBox(glowVc, pose, -1.8f, 3.38f, -0.02f, 1.8f, 3.42f, 0.02f,
                    245, 210, 122, 95, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        // ============================================================
        // PASS 3: CRISP HIGH-CONTRAST FLOATING TEXT & HOLOGRAMS
        // ============================================================

        // Flank tabletop scoreboards (sized clearly for the bigger stadium deck!)
        renderTableScoreboard(pose, buffers, font, d, -2.42f, 0.92f, 0.0f, 90f);
        renderTableScoreboard(pose, buffers, font, d, 2.42f, 0.92f, 0.0f, -90f);

        // Floating combat popup above center table!
        if (animActive && d.animKind > 0 && d.animKind < 5) {
            String pop = switch (d.animKind) {
                case 2 -> "✦ ENERGY GUARD! ✦";
                case 3 -> "★ ULTIMATE! -" + d.animDmg + " ★";
                case 4 -> "☠ KO! -" + d.animDmg;
                default -> "-" + d.animDmg + " DMG";
            };
            int pCol = switch (d.animKind) {
                case 2 -> 0xFF8CEEFF;
                case 3 -> 0xFFFFB2F8;
                case 4 -> 0xFFFF7878;
                default -> 0xFFFFE57F;
            };
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180f - camYaw));
            drawText(pose, buffers, font, pop, 0f, 1.55f + at * 0.55f, 0.05f, 0.028f, pCol);
            pose.popPose();
        }

        if (d.isNpc) {
            pose.pushPose();
            pose.translate(0f, 0.56f, 2.45f);
            pose.mulPose(Axis.YP.rotationDegrees(180f - camYaw));
            int nCol = d.npcDiff == 2 ? 0xFFFF7878 : (d.npcDiff == 1 ? 0xFF8CEEFF : 0xFF8CFF9B);
            drawText(pose, buffers, font, d.nameB, 0f, 0f, 0f, 0.012f, nCol);
            pose.popPose();
        }

        // Only render standalone overhead holograms if this table is NOT linked to a Stadium Jumbotron!
        if (!hasStadiumJumbotron) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180f - camYaw));
            drawText(pose, buffers, font, "✦ LIVE TABLE DUEL ✦", 0f, 3.94f, 0.05f, 0.024f, 0xFFFFE57F);
            String scoreLine = trim(d.nameA, 12) + " " + d.lpA + " LP [" + d.koA + " KO]   VS   [" + d.koB + " KO] " + d.lpB + " LP " + trim(d.nameB, 12);
            drawText(pose, buffers, font, scoreLine, 0f, 3.66f, 0.05f, 0.020f, 0xFFFFFFFF);
            String turnLine = (d.turnA ? "◀ " + d.nameA + "'s TURN" : d.nameB + "'s TURN ▶") + (d.log.isEmpty() ? "" : "  •  " + trim(d.log, 36));
            drawText(pose, buffers, font, turnLine, 0f, 3.42f, 0.05f, 0.015f, d.turnA ? 0xFF8CEEFF : 0xFFFF9EA6);
            renderHoloCardPlaque(pose, buffers, font, -1.55f, 2.14f, d.nameA, d.lpA, defA, d.slotHpA, d.guardA, 0xFF8CEEFF);
            renderHoloCardPlaque(pose, buffers, font, 1.55f, 2.14f, d.nameB, d.lpB, defB, d.slotHpB, d.guardB, 0xFFFF9EA6);
            pose.popPose();
        }
    }

    private static void renderTableScoreboard(PoseStack pose, MultiBufferSource buffers, Font font,
                                              TableDuelClient d, float x, float y, float z, float yawDeg) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(yawDeg));
        drawText(pose, buffers, font, "SCOREBOARD", 0f, 0.24f, 0f, 0.014f, 0xFFFFE57F);
        drawText(pose, buffers, font, d.nameA + "  " + d.lpA + " LP (" + d.koA + " KO)", 0f, 0.06f, 0f, 0.011f, 0xFF8CEEFF);
        drawText(pose, buffers, font, d.nameB + "  " + d.lpB + " LP (" + d.koB + " KO)", 0f, -0.12f, 0f, 0.011f, 0xFFFF9EA6);
        pose.popPose();
    }

    private static void renderHoloCardPlaque(PoseStack pose, MultiBufferSource buffers, Font font,
                                             float x, float y, String owner, int lp, CardDefinition def,
                                             int slotHp, boolean guarding, int ownerCol) {
        drawText(pose, buffers, font, owner + "  •  " + lp + " LP", x, y + 0.08f, 0.05f, 0.017f, ownerCol);
        if (def == null) {
            drawText(pose, buffers, font, "[ NO CARD PLAYED ]", x, y - 0.14f, 0.05f, 0.015f, 0xFFB8C0D6);
            return;
        }
        drawText(pose, buffers, font, trim(def.name(), 22), x, y - 0.12f, 0.05f, 0.017f, 0xFF000000 | brighten(def.rarity().rgb));
        drawText(pose, buffers, font, def.rarity().shortLabel + " • " + def.element().code + (guarding ? " • GUARDING" : ""),
                x, y - 0.30f, 0.05f, 0.014f, guarding ? 0xFF8CEEFF : 0xFFFFE58A);
        drawText(pose, buffers, font, "HP " + slotHp + "/" + def.hp() + "  |  ATK " + def.atk(),
                x, y - 0.47f, 0.05f, 0.014f, 0xFF8CFF9B);
        drawText(pose, buffers, font, "DEF " + def.def() + "  |  SPD " + def.spd(),
                x, y - 0.63f, 0.05f, 0.013f, 0xFFCFE2FF);
    }

    /**
     * Overhauled Yu-Gi-Oh!-inspired 3D NPC Goat Duelist Rival!
     * Renders BOTH across the Duel Table AND inside CAM 3 of the Millennium Colosseum Jumbotron!
     * 3 distinct tiers:
     *   diff 0 (Rookie):    Emerald jacket, lime visor, teal hair, bronze Duel Disk
     *   diff 1 (Champion):  Royal sapphire trench coat, golden crown, cyan Duel Disk & halo
     *   diff 2 (Master):    Crimson-obsidian Millennium armor, giant spinning Eye Halo & burning ruby horns!
     */
    public static void renderNpcRivalAvatar(VertexConsumer vc, PoseStack pose, int diff, float scale,
                                             float liftY, boolean attacking, float at, float timeSec) {
        int coatR = diff == 2 ? 148 : (diff == 1 ? 30 : 38);
        int coatG = diff == 2 ? 22 : (diff == 1 ? 84 : 138);
        int coatB = diff == 2 ? 42 : (diff == 1 ? 196 : 86);
        int trimR = diff == 2 ? 255 : (diff == 1 ? 255 : 228);
        int trimG = diff == 2 ? 196 : (diff == 1 ? 222 : 186);
        int trimB = diff == 2 ? 82 : (diff == 1 ? 112 : 98);
        int eyeR = diff == 2 ? 255 : (diff == 1 ? 98 : 124);
        int eyeG = diff == 2 ? 68 : (diff == 1 ? 238 : 255);
        int eyeB = diff == 2 ? 86 : (diff == 1 ? 255 : 148);
        int hairR = diff == 2 ? 32 : (diff == 1 ? 28 : 48);
        int hairG = diff == 2 ? 22 : (diff == 1 ? 48 : 88);
        int hairB = diff == 2 ? 44 : (diff == 1 ? 96 : 78);

        float bob = Mth.sin(timeSec * 3.0f) * 0.045f;
        float capeWave = 14f + Mth.sin(timeSec * 3.6f) * 8f + (attacking ? 18f : 0f);
        float rightArmPitch = attacking ? -82f * Mth.sin(Math.min(1f, at * 1.4f) * (float) Math.PI) : (-12f + Mth.sin(timeSec * 2.2f) * 8f);
        int L = CardRenderUtil.FULL_BRIGHT, O = OverlayTexture.NO_OVERLAY;

        pose.pushPose();
        pose.translate(0f, liftY, 0f);
        pose.scale(scale, scale, scale);

        // Heroic planted legs + armored greaves + knee guards!
        for (int side : new int[]{-1, 1}) {
            float lx = side * 0.145f;
            CardRenderUtil.renderBox(vc, pose, lx - 0.105f, 0.24f, -0.12f, lx + 0.105f, 0.74f, 0.12f, 30, 34, 52, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, lx - 0.118f, 0.0f, -0.14f, lx + 0.118f, 0.28f, 0.17f, 22, 24, 36, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, lx - 0.11f, 0.44f, 0.11f, lx + 0.11f, 0.54f, 0.15f, trimR, trimG, trimB, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, lx - 0.12f, 0.04f, 0.155f, lx + 0.12f, 0.10f, 0.18f, eyeR, eyeG, eyeB, 255, L, O);
        }

        // High-collar Yu-Gi-Oh! armored duelist torso + glowing chest crest + belt!
        CardRenderUtil.renderBox(vc, pose, -0.29f, 0.72f + bob, -0.17f, 0.29f, 1.44f + bob, 0.17f, coatR, coatG, coatB, 255, L, O);
        // Sculpted lapels & gilded chest core
        CardRenderUtil.renderBox(vc, pose, -0.18f, 0.86f + bob, 0.168f, -0.10f, 1.44f + bob, 0.195f, trimR, trimG, trimB, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.10f, 0.86f + bob, 0.168f, 0.18f, 1.44f + bob, 0.195f, trimR, trimG, trimB, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.075f, 1.06f + bob, 0.175f, 0.075f, 1.24f + bob, 0.205f, eyeR, eyeG, eyeB, 255, L, O);
        // Wide high duelist collar!
        CardRenderUtil.renderBox(vc, pose, -0.32f, 1.38f + bob, -0.20f, 0.32f, 1.60f + bob, -0.06f, coatR, coatG, coatB, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.33f, 1.56f + bob, -0.21f, 0.33f, 1.62f + bob, -0.05f, trimR, trimG, trimB, 255, L, O);
        // Gilded duelist belt & glowing buckle
        CardRenderUtil.renderBox(vc, pose, -0.30f, 0.70f + bob, -0.185f, 0.30f, 0.82f + bob, 0.185f, trimR, trimG, trimB, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.08f, 0.69f + bob, 0.18f, 0.08f, 0.83f + bob, 0.215f, eyeR, eyeG, eyeB, 255, L, O);

        // Wide pointed armored shoulder pauldrons!
        for (int side : new int[]{-1, 1}) {
            float sx = side < 0 ? -0.46f : 0.26f;
            CardRenderUtil.renderBox(vc, pose, sx, 1.32f + bob, -0.20f, sx + 0.20f, 1.52f + bob, 0.20f, trimR, trimG, trimB, 255, L, O);
            if (diff == 2) {
                CardRenderUtil.renderBox(vc, pose, sx + (side < 0 ? -0.06f : 0.14f), 1.48f + bob, -0.06f,
                        sx + (side < 0 ? 0.06f : 0.26f), 1.72f + bob, 0.06f, 255, 68, 86, 255, L, O);
            }
        }

        // Split billowing Duelist trench coat-tails / cape!
        pose.pushPose();
        pose.translate(0f, 1.36f + bob, -0.18f);
        pose.mulPose(Axis.XP.rotationDegrees(capeWave));
        CardRenderUtil.renderBox(vc, pose, -0.32f, -1.16f, -0.05f, -0.03f, 0.0f, 0.0f, Math.max(18, coatR - 26), Math.max(14, coatG - 22), Math.max(20, coatB - 20), 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.03f, -1.16f, -0.05f, 0.32f, 0.0f, 0.0f, Math.max(18, coatR - 26), Math.max(14, coatG - 22), Math.max(20, coatB - 20), 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.33f, -1.18f, -0.055f, 0.33f, -1.10f, 0.005f, trimR, trimG, trimB, 255, L, O);
        pose.popPose();

        // Right arm — Dramatic Attack Point / Summon Pose!
        pose.pushPose();
        pose.translate(-0.37f, 1.36f + bob, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(rightArmPitch));
        CardRenderUtil.renderBox(vc, pose, -0.105f, -0.64f, -0.105f, 0.105f, 0.04f, 0.105f, coatR, coatG, coatB, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.115f, -0.68f, -0.115f, 0.115f, -0.54f, 0.115f, trimR, trimG, trimB, 255, L, O);
        if (attacking) {
            CardRenderUtil.renderBox(vc, pose, -0.13f, -0.78f, -0.13f, 0.13f, -0.62f, 0.13f, eyeR, eyeG, eyeB, 255, L, O);
        }
        pose.popPose();

        // Left arm — Strapped 3D Yu-Gi-Oh! DUEL DISK with glowing card slots!!
        pose.pushPose();
        pose.translate(0.37f, 1.36f + bob, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(-46f + Mth.sin(timeSec * 2.0f) * 5f));
        CardRenderUtil.renderBox(vc, pose, -0.105f, -0.62f, -0.105f, 0.105f, 0.04f, 0.105f, coatR, coatG, coatB, 255, L, O);
        // Sculpted Duel Disk blade + LED strip + 4 glowing mini card slots!
        CardRenderUtil.renderBox(vc, pose, 0.05f, -0.52f, -0.06f, 0.28f, -0.34f, 0.44f, 200, 212, 232, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, 0.08f, -0.35f, -0.04f, 0.26f, -0.31f, 0.42f, eyeR, eyeG, eyeB, 255, L, O);
        for (int s = 0; s < 4; s++) {
            float sz = -0.02f + s * 0.11f;
            CardRenderUtil.renderBox(vc, pose, 0.11f, -0.33f, sz, 0.23f, -0.26f, sz + 0.08f, 255, 240, 150, 255, L, O);
        }
        pose.popPose();

        // Sculpted Head + Glowing Visor Eyes + Anime Spiky Hair!
        CardRenderUtil.renderBox(vc, pose, -0.23f, 1.44f + bob, -0.21f, 0.23f, 1.90f + bob, 0.21f, 224, 198, 174, 255, L, O);
        // Glowing visor band & sharp brow
        CardRenderUtil.renderBox(vc, pose, -0.255f, 1.65f + bob, 0.18f, 0.255f, 1.78f + bob, 0.245f, 18, 20, 32, 255, L, O);
        CardRenderUtil.renderBox(vc, pose, -0.22f, 1.68f + bob, 0.22f, 0.22f, 1.75f + bob, 0.26f, eyeR, eyeG, eyeB, 255, L, O);
        // Swept spiky anime hair silhouette!
        CardRenderUtil.renderBox(vc, pose, -0.26f, 1.84f + bob, -0.24f, 0.26f, 1.98f + bob, 0.20f, hairR, hairG, hairB, 255, L, O);
        for (int s = -1; s <= 1; s++) {
            pose.pushPose();
            pose.translate(s * 0.16f, 1.96f + bob, -0.04f);
            pose.mulPose(Axis.ZP.rotationDegrees(-s * 24f));
            pose.mulPose(Axis.XP.rotationDegrees(-18f));
            CardRenderUtil.renderBox(vc, pose, -0.08f, 0f, -0.10f, 0.08f, 0.24f, 0.10f,
                    s == 0 ? trimR : hairR, s == 0 ? trimG : hairG, s == 0 ? trimB : hairB, 255, L, O);
            pose.popPose();
        }

        // Multi-segment Curved Golden Goat Horns!
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * 0.22f, 1.90f + bob, 0f);
            pose.mulPose(Axis.ZP.rotationDegrees(-side * 22f));
            CardRenderUtil.renderBox(vc, pose, -0.06f, 0f, -0.06f, 0.06f, 0.20f, 0.06f, trimR, trimG, trimB, 255, L, O);
            pose.translate(0f, 0.19f, 0f);
            pose.mulPose(Axis.ZP.rotationDegrees(-side * 28f));
            CardRenderUtil.renderBox(vc, pose, -0.045f, 0f, -0.045f, 0.045f, 0.18f, 0.045f, 255, 232, 130, 255, L, O);
            pose.popPose();
        }

        // Tier-2 Champion Crown OR Tier-3 Shadow Master Spinning Millennium Eye Halo!
        if (diff == 1) {
            CardRenderUtil.renderBox(vc, pose, -0.18f, 1.94f + bob, -0.16f, 0.18f, 2.08f + bob, 0.16f, 255, 218, 92, 255, L, O);
            CardRenderUtil.renderBox(vc, pose, -0.05f, 2.04f + bob, 0.14f, 0.05f, 2.16f + bob, 0.18f, 99, 243, 225, 255, L, O);
        } else if (diff >= 2) {
            pose.pushPose();
            pose.translate(0f, 1.72f + bob, -0.34f);
            pose.mulPose(Axis.ZP.rotationDegrees(timeSec * 45f));
            for (int k = 0; k < 8; k++) {
                float a = k * (float) (Math.PI * 2.0 / 8.0);
                float hx = Mth.cos(a) * 0.56f, hy = Mth.sin(a) * 0.56f;
                CardRenderUtil.renderBox(vc, pose, hx - 0.045f, hy - 0.045f, -0.03f, hx + 0.045f, hy + 0.045f, 0.03f, 255, 218, 92, 255, L, O);
            }
            CardRenderUtil.renderBox(vc, pose, -0.12f, -0.12f, -0.04f, 0.12f, 0.12f, 0.04f, 255, 68, 86, 255, L, O);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void renderShrinkVortex(VertexConsumer vc, PoseStack pose, Minecraft mc, UUID pid,
                                           BlockPos arenaPos, float timeSec, float pt, int r, int g, int b) {
        if (mc.level == null || pid == null) return;
        Player p = mc.level.getPlayerByUUID(pid);
        if (p == null) return;
        double dx = Mth.lerp(pt, p.xo, p.getX()) - (arenaPos.getX() + 0.5);
        double dy = Mth.lerp(pt, p.yo, p.getY()) - (arenaPos.getY() + 0.80);
        double dz = Mth.lerp(pt, p.zo, p.getZ()) - (arenaPos.getZ() + 0.5);
        for (int k = 0; k < 3; k++) {
            float ry = (float) dy + 0.25f + k * 0.42f + Mth.sin(timeSec * 6f + k) * 0.08f;
            float rad = 0.42f + 0.12f * Mth.sin(timeSec * 8f + k * 1.7f);
            drawRingXZ(vc, pose, (float) dx, ry, (float) dz, rad, 0.045f, r, g, b, 195);
        }
    }

    private static void renderBurstShards(VertexConsumer vc, PoseStack pose, float cx, float cy, float cz,
                                          float at, int count, int r, int g, int b, float inv) {
        for (int k = 0; k < count; k++) {
            float ang = (float) (k * 2.39996);
            float elev = -0.35f + (k % 6) * 0.18f;
            float sp = 0.75f + (k % 4) * 0.35f;
            float sx = cx + Mth.cos(ang) * sp * at;
            float sy = cy + elev * sp * at + 0.22f * at - 0.52f * at * at;
            float sz = cz + Mth.sin(ang) * sp * at;
            float szB = (0.045f + (k % 3) * 0.015f) * inv;
            CardRenderUtil.renderBox(vc, pose, sx - szB, sy - szB, sz - szB, sx + szB, sy + szB, sz + szB,
                    r, g, b, (int) (235 * inv), CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static void drawFlatSlot(VertexConsumer vc, PoseStack pose, float cx, float cz,
                                     float hw, float hd, int r, int g, int b, int a) {
        float y = 0.009f, th = 0.020f;
        CardRenderUtil.renderBox(vc, pose, cx - hw, y, cz - hd, cx + hw, y + 0.005f, cz - hd + th, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, cx - hw, y, cz + hd - th, cx + hw, y + 0.005f, cz + hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, cx - hw, y, cz - hd, cx - hw + th, y + 0.005f, cz + hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, cx + hw - th, y, cz - hd, cx + hw, y + 0.005f, cz + hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static void drawRingXZ(VertexConsumer vc, PoseStack pose, float cx, float y, float cz,
                                   float rad, float thick, int r, int g, int b, int a) {
        int segs = 16;
        for (int i = 0; i < segs; i++) {
            double ang = (i / (double) segs) * Math.PI * 2.0;
            float rx = cx + (float) Math.cos(ang) * rad;
            float rz = cz + (float) Math.sin(ang) * rad;
            float h = thick * 0.65f;
            CardRenderUtil.renderBox(vc, pose, rx - h, y - h * 0.4f, rz - h, rx + h, y + h * 0.4f, rz + h,
                    r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static void drawShieldDome(VertexConsumer vc, PoseStack pose, float x, float y, float z,
                                       float hw, float hh, float hd, int r, int g, int b, int a) {
        CardRenderUtil.renderBox(vc, pose, x - hw, y - hh, z - hd, x + hw, y + hh, z + hd,
                r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static void drawAuraFrame(VertexConsumer vc, PoseStack pose, float hw, float hh, float pad,
                                      int r, int g, int b, int a) {
        float hd = 0.018f;
        CardRenderUtil.renderBox(vc, pose, -hw - pad, hh, -hd, hw + pad, hh + pad, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh - pad, -hd, hw + pad, -hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, -hw - pad, -hh, -hd, -hw, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        CardRenderUtil.renderBox(vc, pose, hw, -hh, -hd, hw + pad, hh, hd, r, g, b, a, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static void drawText(PoseStack pose, MultiBufferSource buffers, Font font,
                                 String text, float x, float y, float z, float scale, int color) {
        pose.pushPose();
        pose.translate(x, y, z);
        float halfW = (font.width(text) * scale) / 2f + scale * 3.5f;
        float topY = scale * 2.2f;
        float botY = -scale * 9.5f;
        // Solid dark backing plaque safely behind text (zero Z-fighting at any angle!)
        VertexConsumer plaque = buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        CardRenderUtil.renderBox(plaque, pose, -halfW, botY, -0.045f, halfW, topY, -0.020f,
                8, 11, 20, 255, CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.scale(scale, -scale, 1.0f);
        // Crisp single-layer text cleanly in front of plaque (dropShadow=false eliminates floating Z ghost!)
        font.drawInBatch(text, -font.width(text) / 2f, 0f, color, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, CardRenderUtil.FULL_BRIGHT);
        pose.popPose();
    }

    private static int brighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 255) + 55);
        int g = Math.min(255, ((rgb >> 8) & 255) + 55);
        int b = Math.min(255, (rgb & 255) + 55);
        return (r << 16) | (g << 8) | b;
    }

    private static String trim(String s, int max) {
        if (s == null || s.length() <= max) return s == null ? "" : s;
        return s.substring(0, max - 1) + "…";
    }

    private DuelTableWorldRenderer() {}
}
