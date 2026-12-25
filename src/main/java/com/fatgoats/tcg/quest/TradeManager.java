package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.C2STradePacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CSyncTradePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public final class TradeManager {
    private static class Session {
        final UUID idA, idB;
        final List<ItemStack> offerA = new ArrayList<>();
        final List<ItemStack> offerB = new ArrayList<>();
        int shardsA = 0, shardsB = 0;
        boolean readyA = false, readyB = false;

        Session(UUID a, UUID b) { this.idA = a; this.idB = b; }
        boolean isA(UUID id) { return idA.equals(id); }
    }

    private static final Map<UUID, Session> BY_PLAYER = new ConcurrentHashMap<>();

    public static void openTrade(ServerPlayer a, ServerPlayer b) {
        if (a.getUUID().equals(b.getUUID())) return;
        cancelFor(a);
        cancelFor(b);
        Session s = new Session(a.getUUID(), b.getUUID());
        BY_PLAYER.put(a.getUUID(), s);
        BY_PLAYER.put(b.getUUID(), s);
        syncBoth(a.server, s, true, false);
        a.level().playSound(null, a.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.15f);
    }

    public static void handleAction(ServerPlayer sp, int action, int arg) {
        Session s = BY_PLAYER.get(sp.getUUID());
        if (s == null) return;
        boolean isA = s.isA(sp.getUUID());
        List<ItemStack> myOffer = isA ? s.offerA : s.offerB;

        switch (action) {
            case C2STradePacket.CANCEL -> { cancelFor(sp); return; }
            case C2STradePacket.ADD_FIRST_CARD, C2STradePacket.ADD_SLOT_CARD -> {
                if (myOffer.size() >= 4) return;
                if (action != C2STradePacket.ADD_SLOT_CARD || arg < 0 || arg >= sp.getInventory().getContainerSize()) return;
                int slot = arg;
                if (!CardHelper.isCard(sp.getInventory().getItem(slot)) || CardHelper.isTrophyPhoto(sp.getInventory().getItem(slot))) return;
                ItemStack st = sp.getInventory().getItem(slot);
                ItemStack one = st.copy();
                one.setCount(1);
                st.shrink(1);
                myOffer.add(one);
                s.readyA = false;
                s.readyB = false;
            }
            case C2STradePacket.REMOVE_OFFER -> {
                if (arg >= 0 && arg < myOffer.size()) {
                    ItemStack back = myOffer.remove(arg);
                    if (!sp.getInventory().add(back)) sp.drop(back, false);
                    s.readyA = false;
                    s.readyB = false;
                }
            }
            case C2STradePacket.ADJUST_SHARDS -> {
                int have = sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).map(d -> d.getShards()).orElse(0);
                int cur = isA ? s.shardsA : s.shardsB;
                int next = Math.max(0, Math.min(have, cur + arg));
                if (isA) s.shardsA = next; else s.shardsB = next;
                s.readyA = false;
                s.readyB = false;
            }
            case C2STradePacket.TOGGLE_READY -> {
                if (isA) s.readyA = !s.readyA; else s.readyB = !s.readyB;
                if (s.readyA && s.readyB) {
                    completeTrade(sp.server, s);
                    return;
                }
            }
        }
        syncBoth(sp.server, s, false, false);
    }

    private static void completeTrade(MinecraftServer server, Session s) {
        ServerPlayer a = server.getPlayerList().getPlayer(s.idA);
        ServerPlayer b = server.getPlayerList().getPlayer(s.idB);
        if (a == null || b == null) {
            if (a != null) cancelFor(a);
            if (b != null) cancelFor(b);
            return;
        }
        if (a.level() != b.level() || !a.isAlive() || !b.isAlive()
                || a.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).map(d -> d.getShards()).orElse(-1) < s.shardsA
                || b.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).map(d -> d.getShards()).orElse(-1) < s.shardsB) {
            cancelFor(a);
            return;
        }
        BY_PLAYER.remove(s.idA);
        BY_PLAYER.remove(s.idB);

        // Swap cards safely
        for (ItemStack st : s.offerA) {
            b.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                var def = CardHelper.getDef(st);
                if (def != null) { d.unlock(def.id()); d.rememberFinish(st); }
            });
            if (!b.getInventory().add(st)) b.drop(st, false);
        }
        for (ItemStack st : s.offerB) {
            a.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                var def = CardHelper.getDef(st);
                if (def != null) { d.unlock(def.id()); d.rememberFinish(st); }
            });
            if (!a.getInventory().add(st)) a.drop(st, false);
        }

        // Swap shards safely
        int sa = Math.min(s.shardsA, a.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).map(d -> d.getShards()).orElse(0));
        int sb = Math.min(s.shardsB, b.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).map(d -> d.getShards()).orElse(0));
        a.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> { d.addShards(-sa + sb); });
        b.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> { d.addShards(-sb + sa); });
        CapabilityEvents.sync(a);
        CapabilityEvents.sync(b);

        a.level().playSound(null, a.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9f, 1.3f);
        b.level().playSound(null, b.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9f, 1.3f);
        a.displayClientMessage(Component.literal("✦ Trade completed with " + b.getScoreboardName() + "!").withStyle(ChatFormatting.GREEN), true);
        b.displayClientMessage(Component.literal("✦ Trade completed with " + a.getScoreboardName() + "!").withStyle(ChatFormatting.GREEN), true);

        ModNetwork.sendToPlayer(a, new S2CSyncTradePacket(new CompoundTag(), false, true));
        ModNetwork.sendToPlayer(b, new S2CSyncTradePacket(new CompoundTag(), false, true));
    }

    public static void cancelFor(ServerPlayer sp) {
        Session s = BY_PLAYER.remove(sp.getUUID());
        if (s == null) return;
        ServerPlayer a = sp.server.getPlayerList().getPlayer(s.idA);
        ServerPlayer b = sp.server.getPlayerList().getPlayer(s.idB);
        BY_PLAYER.remove(s.idA);
        BY_PLAYER.remove(s.idB);

        if (a != null) {
            for (ItemStack st : s.offerA) if (!a.getInventory().add(st)) a.drop(st, false);
            ModNetwork.sendToPlayer(a, new S2CSyncTradePacket(new CompoundTag(), false, true));
            a.displayClientMessage(Component.literal("Trade cancelled — items returned.").withStyle(ChatFormatting.GRAY), true);
        }
        if (b != null) {
            for (ItemStack st : s.offerB) if (!b.getInventory().add(st)) b.drop(st, false);
            ModNetwork.sendToPlayer(b, new S2CSyncTradePacket(new CompoundTag(), false, true));
            b.displayClientMessage(Component.literal("Trade cancelled — items returned.").withStyle(ChatFormatting.GRAY), true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) cancelFor(sp);
    }

    private static void syncBoth(MinecraftServer server, Session s, boolean open, boolean close) {
        ServerPlayer a = server.getPlayerList().getPlayer(s.idA);
        ServerPlayer b = server.getPlayerList().getPlayer(s.idB);
        if (a != null && b != null) {
            ModNetwork.sendToPlayer(a, new S2CSyncTradePacket(toTag(s, true, b.getScoreboardName()), open, close));
            ModNetwork.sendToPlayer(b, new S2CSyncTradePacket(toTag(s, false, a.getScoreboardName()), open, close));
        }
    }

    private static CompoundTag toTag(Session s, boolean forA, String otherName) {
        CompoundTag t = new CompoundTag();
        t.putString("OtherName", otherName);
        t.putInt("MyShards", forA ? s.shardsA : s.shardsB);
        t.putInt("TheirShards", forA ? s.shardsB : s.shardsA);
        t.putBoolean("MyReady", forA ? s.readyA : s.readyB);
        t.putBoolean("TheirReady", forA ? s.readyB : s.readyA);
        ListTag myList = new ListTag();
        for (ItemStack st : (forA ? s.offerA : s.offerB)) myList.add(encodeCard(st));
        t.put("MyOffer", myList);
        ListTag thList = new ListTag();
        for (ItemStack st : (forA ? s.offerB : s.offerA)) thList.add(encodeCard(st));
        t.put("TheirOffer", thList);
        return t;
    }

    private static CompoundTag encodeCard(ItemStack st) {
        CompoundTag c = new CompoundTag();
        var def = CardHelper.getDef(st);
        c.putString("Id", def != null ? def.id() : "");
        c.putBoolean("Foil", CardHelper.isFoil(st));
        c.putInt("Grade", CardHelper.getGrade(st));
        c.putInt("Finish", CardHelper.getFinish(st).id());
        return c;
    }

    private TradeManager() {}
}
