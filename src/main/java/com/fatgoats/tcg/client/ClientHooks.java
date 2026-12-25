package com.fatgoats.tcg.client;

import com.fatgoats.tcg.client.render.BoosterSkyRenderer;
import com.fatgoats.tcg.client.render.CrackerSkyRenderer;
import com.fatgoats.tcg.client.render.DuelExitShowRenderer;
import com.fatgoats.tcg.client.render.DuelTableWorldRenderer;
import com.fatgoats.tcg.client.render.GradingSkyRenderer;
import com.fatgoats.tcg.client.render.QuestUnlockAnimator;
import com.fatgoats.tcg.client.screen.*;
import com.fatgoats.tcg.network.S2CBoosterShowPacket;
import com.fatgoats.tcg.network.S2CCrackerShowPacket;
import com.fatgoats.tcg.network.S2CDuelChallengePacket;
import com.fatgoats.tcg.network.S2CDuelExitShowPacket;
import com.fatgoats.tcg.network.S2CGradingShowPacket;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import com.fatgoats.tcg.network.S2CSpectacleShowPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

public final class ClientHooks {
    public static void syncData(CompoundTag tag) {
        ClientCache.DATA.loadNBT(tag);
        if (Minecraft.getInstance().screen instanceof BinderScreen binder) binder.rebuildList();
    }

    public static void syncAdminConfig(CompoundTag tag, List<String> online, boolean openScreen) {
        ClientCache.ADMIN_CONFIG.loadNBT(tag);
        ClientCache.ONLINE_PLAYERS = online;
        if (openScreen) {
            Minecraft.getInstance().setScreen(new AdminBookScreen());
        }
    }

    public static void syncTrade(CompoundTag tag, boolean open, boolean close) {
        ClientCache.TRADE_STATE = tag;
        Minecraft mc = Minecraft.getInstance();
        if (close && mc.screen instanceof TradeScreen) mc.setScreen(null);
        else if (open) mc.setScreen(new TradeScreen());
    }

    public static void syncPvPDuel(CompoundTag tag, boolean open, boolean close) {
        ClientCache.PVP_STATE = tag;
        Minecraft mc = Minecraft.getInstance();
        if (close && mc.screen instanceof PvPDuelScreen) mc.setScreen(null);
        else if (open) mc.setScreen(new PvPDuelScreen());
    }

    public static void openDuelPrompt(S2CDuelChallengePacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        if (pkt.mode() == S2CDuelChallengePacket.OPEN_LOBBY) {
            mc.setScreen(new DuelLobbyScreen(pkt.arenaPos(), pkt.nearbyPlayers()));
        } else {
            mc.setScreen(new DuelChallengeScreen(pkt.arenaPos(), pkt.challengerName()));
        }
    }

    public static void syncTableDuel(String duelId, CompoundTag state, boolean ended) {
        DuelTableWorldRenderer.triggerUpdate(duelId, state, ended);
    }

    public static void startDuelExitShow(S2CDuelExitShowPacket pkt) {
        DuelExitShowRenderer.trigger(pkt);
    }

    public static void showUnlockCinematic(String cardId, int entityId) {
        QuestUnlockAnimator.trigger(cardId, entityId);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == entityId) {
            ClientCache.triggerToast(cardId);
        }
    }

    public static void startBoosterShow(S2CBoosterShowPacket pkt) {
        BoosterSkyRenderer.trigger(pkt);
    }

    public static void startGradingShow(S2CGradingShowPacket pkt) {
        GradingSkyRenderer.trigger(pkt);
    }

    public static void startCrackerShow(S2CCrackerShowPacket pkt) {
        CrackerSkyRenderer.trigger(pkt);
    }

    public static void startSpectacleShow(S2CSpectacleShowPacket pkt) {
        com.fatgoats.tcg.client.render.SpectacleWorldShowHandler.trigger(pkt);
    }

    public static void openScreen(int kind, CompoundTag payload) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = new BlockPos(payload.getInt("X"),payload.getInt("Y"),payload.getInt("Z"));
        switch (kind) {
            case S2COpenScreenPacket.PRIZE -> {
                if (mc.screen instanceof StationScreen station) station.result(net.minecraft.world.item.ItemStack.of(payload));
            }
            case S2COpenScreenPacket.BINDER -> mc.setScreen(new BinderScreen());
            case S2COpenScreenPacket.INSPECTOR -> mc.setScreen(new CardInspectorScreen(
                    payload.getString("Id"),
                    payload.getBoolean("Foil"),
                    payload.getInt("Grade"),
                    payload.getBoolean("FromBinder"),
                    payload.hasUUID("Receipt") ? payload.getUUID("Receipt") : null,
                    payload.getBoolean("Offhand")
            ));
            case S2COpenScreenPacket.BOOSTER -> mc.setScreen(new BoosterPackScreen(payload));
            case S2COpenScreenPacket.GRADING -> mc.setScreen(new GradingScreen(null, 0, false, payload.getBoolean("Golden")));
            case S2COpenScreenPacket.GRADE_RESULT -> mc.setScreen(new GradingScreen(
                    payload.getString("Id"),
                    payload.getInt("Grade"),
                    payload.getBoolean("Foil"), payload.getBoolean("Golden"),
                    payload.getInt("Finish")
            ));
            case S2COpenScreenPacket.DUEL -> mc.setScreen(new DuelArenaScreen(
                    new BlockPos(payload.getInt("X"), payload.getInt("Y"), payload.getInt("Z"))
            ));
            case S2COpenScreenPacket.MERCHANT -> mc.setScreen(new MerchantScreen(payload.getInt("EntityId")));
            case S2COpenScreenPacket.MULTI_DISPLAY -> mc.setScreen(new MultiDisplayScreen(
                    new BlockPos(payload.getInt("X"), payload.getInt("Y"), payload.getInt("Z"))
            ));
            case S2COpenScreenPacket.CARD_TOOL_PICKER -> mc.setScreen(new CardToolPickerScreen(payload.getInt("ToolKind")));
            case S2COpenScreenPacket.VENDING -> mc.setScreen(new StationScreen(StationScreen.VENDING, pos));
            case S2COpenScreenPacket.FUSION -> mc.setScreen(new StationScreen(StationScreen.FUSION, pos));
            case S2COpenScreenPacket.GACHA -> mc.setScreen(new StationScreen(StationScreen.GACHA, pos));
        }
    }

    private ClientHooks() {}
}
