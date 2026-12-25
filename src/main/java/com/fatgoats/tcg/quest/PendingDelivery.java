package com.fatgoats.tcg.quest;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Persistent mailbox for cards, packs and shards owed to offline players. */
public final class PendingDelivery {
    private PendingDelivery() {}

    public static void give(MinecraftServer server, UUID id, ItemStack stack) {
        if (server == null || id == null || stack == null || stack.isEmpty()) return;
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            giveNow(online, stack);
            return;
        }
        data(server).addItem(id, stack);
    }

    public static void shards(MinecraftServer server, UUID id, int amount) {
        if (server == null || id == null || amount <= 0) return;
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            online.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.addShards(amount));
            CapabilityEvents.sync(online);
            online.displayClientMessage(Component.literal("✦ +" + amount + " Goat Shards delivered.").withStyle(ChatFormatting.AQUA), true);
            return;
        }
        data(server).addShards(id, amount);
    }

    public static void giveNow(ServerPlayer sp, ItemStack stack) {
        if (sp == null || stack == null || stack.isEmpty()) return;
        if (!sp.getInventory().add(stack)) sp.drop(stack, false);
    }

    public static void flush(ServerPlayer sp) {
        if (sp == null || sp.server == null) return;
        Mailbox box = data(sp.server);
        int[] shards = {box.takeShards(sp.getUUID())};
        List<ItemStack> items = box.takeItems(sp.getUUID());
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
            shards[0] += data.drainPendingShards();
            for (CompoundTag tag : data.drainPendingItems()) {
                ItemStack stack = ItemStack.of(tag);
                if (!stack.isEmpty()) items.add(stack);
            }
            if (shards[0] > 0) data.addShards(shards[0]);
        });
        for (ItemStack stack : items) giveNow(sp, stack);
        if (shards[0] > 0 || !items.isEmpty()) {
            CapabilityEvents.sync(sp);
            sp.sendSystemMessage(Component.literal("✦ FatGoats deliveries arrived while you were away.")
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    private static Mailbox data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Mailbox::load, Mailbox::new, FatGoatsMod.MODID + "_pending");
    }

    public static final class Mailbox extends SavedData {
        private final Map<UUID, List<ItemStack>> items = new HashMap<>();
        private final Map<UUID, Integer> shards = new HashMap<>();

        public Mailbox() {}

        public static Mailbox load(CompoundTag tag) {
            Mailbox box = new Mailbox();
            CompoundTag shardTag = tag.getCompound("Shards");
            for (String key : shardTag.getAllKeys()) {
                try { box.shards.put(UUID.fromString(key), shardTag.getInt(key)); } catch (IllegalArgumentException ignored) {}
            }
            CompoundTag itemTag = tag.getCompound("Items");
            for (String key : itemTag.getAllKeys()) {
                try {
                    UUID id = UUID.fromString(key);
                    ListTag list = itemTag.getList(key, Tag.TAG_COMPOUND);
                    List<ItemStack> stacks = new ArrayList<>();
                    for (int i = 0; i < list.size(); i++) {
                        ItemStack stack = ItemStack.of(list.getCompound(i));
                        if (!stack.isEmpty()) stacks.add(stack);
                    }
                    if (!stacks.isEmpty()) box.items.put(id, stacks);
                } catch (IllegalArgumentException ignored) {}
            }
            return box;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag shardTag = new CompoundTag();
            shards.forEach((id, n) -> { if (n > 0) shardTag.putInt(id.toString(), n); });
            tag.put("Shards", shardTag);
            CompoundTag itemTag = new CompoundTag();
            items.forEach((id, stacks) -> {
                ListTag list = new ListTag();
                for (ItemStack stack : stacks) if (!stack.isEmpty()) list.add(stack.save(new CompoundTag()));
                if (!list.isEmpty()) itemTag.put(id.toString(), list);
            });
            tag.put("Items", itemTag);
            return tag;
        }

        void addItem(UUID id, ItemStack stack) {
            items.computeIfAbsent(id, k -> new ArrayList<>()).add(stack.copy());
            setDirty();
        }

        void addShards(UUID id, int amount) {
            shards.merge(id, amount, Integer::sum);
            setDirty();
        }

        int takeShards(UUID id) {
            Integer n = shards.remove(id);
            if (n != null) setDirty();
            return n == null ? 0 : Math.max(0, n);
        }

        List<ItemStack> takeItems(UUID id) {
            List<ItemStack> list = items.remove(id);
            if (list != null) setDirty();
            return list == null ? new ArrayList<>() : list;
        }
    }
}
