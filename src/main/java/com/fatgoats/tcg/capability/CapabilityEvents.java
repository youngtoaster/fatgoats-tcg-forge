package com.fatgoats.tcg.capability;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CSyncPlayerDataPacket;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public class CapabilityEvents {
    private static final ResourceLocation CAP_ID = new ResourceLocation(FatGoatsMod.MODID, "player_card_data");

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).isPresent()) {
                event.addCapability(CAP_ID, new PlayerCardDataProvider());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(oldData ->
                event.getEntity().getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(newData ->
                        newData.copyFrom(oldData)
                )
        );
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerCardData.class);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                if (!data.isStarterBookGiven()) {
                    data.setStarterBookGiven(true);
                    ItemStack book = new ItemStack(ModItems.TRADING_CARD_BOOK.get());
                    if (!sp.getInventory().add(book)) {
                        sp.drop(book, false);
                    }
                    sp.sendSystemMessage(Component.literal("✦ ").withStyle(ChatFormatting.GOLD)
                            .append(Component.literal("Welcome to FatGoats TCG! ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                            .append(Component.literal("You received a Collector's Vault Binder. Right-click it (or press B) to begin your quest for all " + com.fatgoats.tcg.data.ModCards.ALL.size() + " cards!").withStyle(ChatFormatting.GRAY)));
                }
                ModNetwork.sendToPlayer(sp, new S2CSyncPlayerDataPacket(data.saveNBT()));
            });
            com.fatgoats.tcg.quest.PendingDelivery.flush(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    @SubscribeEvent
    public static void onPlayerChangeDim(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    public static void sync(ServerPlayer sp) {
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data ->
                ModNetwork.sendToPlayer(sp, new S2CSyncPlayerDataPacket(data.saveNBT()))
        );
    }
}
