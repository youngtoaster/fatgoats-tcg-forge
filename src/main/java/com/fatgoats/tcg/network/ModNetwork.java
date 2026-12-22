package com.fatgoats.tcg.network;

import com.fatgoats.tcg.FatGoatsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "7";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FatGoatsMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private static int nextId = 0;

    public static void register() {
        CHANNEL.registerMessage(nextId++, C2SCompanionPacket.class, C2SCompanionPacket::encode,
                C2SCompanionPacket::decode, C2SCompanionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CCompanionPacket.class, S2CCompanionPacket::encode,
                S2CCompanionPacket::decode, S2CCompanionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CSyncPlayerDataPacket.class,
                S2CSyncPlayerDataPacket::encode, S2CSyncPlayerDataPacket::decode, S2CSyncPlayerDataPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CUnlockToastPacket.class,
                S2CUnlockToastPacket::encode, S2CUnlockToastPacket::decode, S2CUnlockToastPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2COpenScreenPacket.class,
                S2COpenScreenPacket::encode, S2COpenScreenPacket::decode, S2COpenScreenPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CBoosterShowPacket.class,
                S2CBoosterShowPacket::encode, S2CBoosterShowPacket::decode, S2CBoosterShowPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CGradingShowPacket.class,
                S2CGradingShowPacket::encode, S2CGradingShowPacket::decode, S2CGradingShowPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CSyncAdminConfigPacket.class,
                S2CSyncAdminConfigPacket::encode, S2CSyncAdminConfigPacket::decode, S2CSyncAdminConfigPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, C2SAdminActionPacket.class,
                C2SAdminActionPacket::encode, C2SAdminActionPacket::decode, C2SAdminActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, C2SUseCardToolPacket.class,
                C2SUseCardToolPacket::encode, C2SUseCardToolPacket::decode, C2SUseCardToolPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CSyncTradePacket.class,
                S2CSyncTradePacket::encode, S2CSyncTradePacket::decode, S2CSyncTradePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, C2STradePacket.class,
                C2STradePacket::encode, C2STradePacket::decode, C2STradePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, C2SStationActionPacket.class,
                C2SStationActionPacket::encode, C2SStationActionPacket::decode, C2SStationActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CSyncPvPDuelPacket.class,
                S2CSyncPvPDuelPacket::encode, S2CSyncPvPDuelPacket::decode, S2CSyncPvPDuelPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, C2SPvPDuelPacket.class,
                C2SPvPDuelPacket::encode, C2SPvPDuelPacket::decode, C2SPvPDuelPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CCrackerShowPacket.class,
                S2CCrackerShowPacket::encode, S2CCrackerShowPacket::decode, S2CCrackerShowPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CDuelChallengePacket.class,
                S2CDuelChallengePacket::encode, S2CDuelChallengePacket::decode, S2CDuelChallengePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, C2SDuelLobbyPacket.class,
                C2SDuelLobbyPacket::encode, C2SDuelLobbyPacket::decode, C2SDuelLobbyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CTableDuelPacket.class,
                S2CTableDuelPacket::encode, S2CTableDuelPacket::decode, S2CTableDuelPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CDuelExitShowPacket.class,
                S2CDuelExitShowPacket::encode, S2CDuelExitShowPacket::decode, S2CDuelExitShowPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, C2SBinderActionPacket.class,
                C2SBinderActionPacket::encode, C2SBinderActionPacket::decode, C2SBinderActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, C2SFlipHeldCardPacket.class,
                C2SFlipHeldCardPacket::encode, C2SFlipHeldCardPacket::decode, C2SFlipHeldCardPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, C2SGradeCardPacket.class,
                C2SGradeCardPacket::encode, C2SGradeCardPacket::decode, C2SGradeCardPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, C2SMerchantActionPacket.class,
                C2SMerchantActionPacket::encode, C2SMerchantActionPacket::decode, C2SMerchantActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CSleeveShowPacket.class,
                S2CSleeveShowPacket::encode, S2CSleeveShowPacket::decode, S2CSleeveShowPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, C2SDisplayActionPacket.class,
                C2SDisplayActionPacket::encode, C2SDisplayActionPacket::decode, C2SDisplayActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CSpectacleShowPacket.class,
                S2CSpectacleShowPacket::encode, S2CSpectacleShowPacket::decode, S2CSpectacleShowPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToPlayer(ServerPlayer sp, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), msg);
    }

    public static void sendToTrackingAndSelf(ServerPlayer sp, Object msg) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> sp), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    private ModNetwork() {}
}
