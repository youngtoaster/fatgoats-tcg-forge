package com.fatgoats.tcg.network;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.item.AstralCrownItem;
import com.fatgoats.tcg.quest.QuestEvents;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SBinderActionPacket(int action, String cardId, int amount) {
    public static final int DEPOSIT_ALL = 0;
    public static final int DEPOSIT_ONE = 1;
    public static final int WITHDRAW_ONE = 2;
    public static final int INFUSE_FOIL = 3;
    public static final int REMAKE_BOOK = 4;
    public static final int TOGGLE_SQUAD = 5;
    public static final int SALVAGE_ONE = 6;
    public static final int CRAFT_CARD = 7;
    public static final int CRAFT_PACK = 8;
    public static final int CRAFT_SLAB = 9;
    public static final int CLAIM_MILESTONE = 10;
    public static final int PIN_QUEST = 11;
    public static final int RESET_COLLECTION = 12;

    public static void encode(C2SBinderActionPacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.action);
        buf.writeUtf(pkt.cardId, 64);
        buf.writeVarInt(pkt.amount);
    }

    public static C2SBinderActionPacket decode(FriendlyByteBuf buf) {
        return new C2SBinderActionPacket(buf.readVarInt(), buf.readUtf(64), buf.readVarInt());
    }

    public static void handle(C2SBinderActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                switch (pkt.action) {
                    case DEPOSIT_ALL -> {
                        int moved = 0;
                        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                            ItemStack s = sp.getInventory().getItem(i);
                            if (CardHelper.canDeposit(s)) {
                                CardDefinition def = CardHelper.getDef(s);
                                if (def != null) {
                                    int cnt = s.getCount();
                                    data.addStored(def.id(), cnt, CardHelper.isFoil(s));
                                    data.unlock(def.id());
                                    if (CardHelper.isFoil(s)) data.setFoil(def.id());
                                    sp.getInventory().setItem(i, ItemStack.EMPTY);
                                    moved += cnt;
                                }
                            }
                        }
                        if (moved > 0) {
                            sp.level().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 1.15f);
                            sp.displayClientMessage(Component.literal("✦ Stored " + moved + " card(s) in your Vault!").withStyle(ChatFormatting.GOLD), true);
                        } else {
                            sp.displayClientMessage(Component.literal("Only raw, unsleeved, ungraded cards without a pack finish can be stored.").withStyle(ChatFormatting.GRAY), true);
                        }
                    }
                    case DEPOSIT_ONE -> {
                        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                            ItemStack s = sp.getInventory().getItem(i);
                            if (CardHelper.canDeposit(s)) {
                                CardDefinition def = CardHelper.getDef(s);
                                if (def != null && def.id().equals(pkt.cardId)) {
                                    data.addStored(def.id(), 1, CardHelper.isFoil(s));
                                    data.unlock(def.id());
                                    if (CardHelper.isFoil(s)) data.setFoil(def.id());
                                    s.shrink(1);
                                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.PLAYERS, 0.7f, 1.2f);
                                    break;
                                }
                            }
                        }
                    }
                    case WITHDRAW_ONE -> {
                        int kind = data.withdrawStored(pkt.cardId);
                        if (kind >= 0) {
                            ItemStack out = CardHelper.createStack(pkt.cardId, 1, kind == 1, 0);
                            if (!out.isEmpty()) {
                                if (!sp.getInventory().add(out)) sp.drop(out, false);
                                sp.level().playSound(null, sp.blockPosition(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.PLAYERS, 0.7f, 1.1f);
                            }
                        }
                    }
                    case INFUSE_FOIL -> {
                        if (!data.isUnlocked(pkt.cardId)) return;
                        ItemStack target = ItemStack.EMPTY;
                        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                            ItemStack s = sp.getInventory().getItem(i);
                            if (CardHelper.isCard(s) && !CardHelper.isTrophyPhoto(s)
                                    && pkt.cardId.equals(CardHelper.getDef(s).id()) && !CardHelper.isFoil(s)) {
                                target = s;
                                break;
                            }
                        }
                        boolean vaultPlain = data.getStoredPlainCount(pkt.cardId) > 0;
                        if (target.isEmpty() && !vaultPlain) {
                            sp.displayClientMessage(Component.literal("Need a non-foil copy of that card to infuse.").withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        boolean paid = consumeItem(sp, Items.NETHER_STAR, 1);
                        if (!paid && countItem(sp, Items.DIAMOND) >= 4 && countItem(sp, Items.AMETHYST_SHARD) >= 1) {
                            consumeItem(sp, Items.DIAMOND, 4);
                            consumeItem(sp, Items.AMETHYST_SHARD, 1);
                            paid = true;
                        } else if (!paid && data.getShards() >= 150) {
                            data.addShards(-150);
                            paid = true;
                        }
                        if (!paid) {
                            sp.displayClientMessage(Component.literal("Need 1 Nether Star, 4 Diamonds + 1 Amethyst, or 150 Goat Shards.").withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        data.setFoil(pkt.cardId);
                        if (!target.isEmpty()) {
                            if (target.getCount() > 1) {
                                ItemStack foilCopy = CardHelper.takeOne(target);
                                CardHelper.setFoil(foilCopy, true);
                                if (!sp.getInventory().add(foilCopy)) sp.drop(foilCopy, false);
                            } else {
                                CardHelper.setFoil(target, true);
                            }
                        } else {
                            data.addStored(pkt.cardId, -1, false);
                            data.addStored(pkt.cardId, 1, true);
                        }
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.3f);
                        sp.displayClientMessage(Component.literal("✦ Foil Infusion complete! One copy is now holographic.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                    }
                    case REMAKE_BOOK -> {
                        if (countItem(sp, Items.DIRT) >= 5) {
                            consumeItem(sp, Items.DIRT, 5);
                            give(sp, new ItemStack(ModItems.TRADING_CARD_BOOK.get()));
                            sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.3f);
                        } else {
                            sp.displayClientMessage(Component.literal("Requires 5 Dirt to remake a Binder.").withStyle(ChatFormatting.RED), true);
                        }
                    }
                    case TOGGLE_SQUAD -> {
                        if (data.isUnlocked(pkt.cardId)) {
                            boolean added = data.toggleSquad(pkt.cardId);
                            sp.displayClientMessage(Component.literal(added ? "✦ Added to your Duel Squad (" + data.getSquad().size() + "/3)" : "Removed from Duel Squad")
                                    .withStyle(added ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
                        }
                    }
                    case SALVAGE_ONE -> {
                        CardDefinition def = ModCards.get(pkt.cardId);
                        if (def == null) return;
                        boolean took = false;
                        int gain = def.rarity().salvageShards;
                        if (data.getStoredCount(pkt.cardId) > 0) {
                            int kind = data.withdrawStored(pkt.cardId);
                            if (kind == 1) gain *= 2;
                            took = kind >= 0;
                        } else {
                            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                                ItemStack s = sp.getInventory().getItem(i);
                                if (CardHelper.canDeposit(s) && pkt.cardId.equals(CardHelper.getDef(s).id())) {
                                    if (CardHelper.isFoil(s)) gain *= 2;
                                    s.shrink(1);
                                    took = true;
                                    break;
                                }
                            }
                        }
                        if (took) {
                            data.addShards(gain);
                            sp.level().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.3f);
                            sp.displayClientMessage(Component.literal("✦ Salvaged for +" + gain + " Goat Shards!").withStyle(ChatFormatting.AQUA), true);
                        } else {
                            sp.displayClientMessage(Component.literal("No copy available to salvage.").withStyle(ChatFormatting.RED), true);
                        }
                    }
                    case CRAFT_CARD -> {
                        CardDefinition def = ModCards.get(pkt.cardId);
                        if (def == null) return;
                        int cost = def.rarity().craftShards;
                        if (data.getShards() < cost) {
                            sp.displayClientMessage(Component.literal("Need " + cost + " Goat Shards to forge this card!").withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        data.addShards(-cost);
                        if (!data.isUnlocked(def.id())) {
                            QuestEvents.unlockCard(sp, data, def.id());
                        } else {
                            give(sp, CardHelper.createStack(def, false, 0));
                            sp.level().playSound(null, sp.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7f, 1.25f);
                        }
                    }
                    case CRAFT_PACK -> {
                        if (data.getShards() < 80) {
                            sp.displayClientMessage(Component.literal("Need 80 Goat Shards to forge a Booster Pack!").withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        data.addShards(-80);
                        give(sp, new ItemStack(ModItems.BOOSTER_PACK.get()));
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.3f);
                    }
                    case CRAFT_SLAB -> {
                        if (data.getShards() < 60) {
                            sp.displayClientMessage(Component.literal("Need 60 Goat Shards to forge a Grading Slab!").withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        data.addShards(-60);
                        give(sp, new ItemStack(ModItems.CARD_SLAB.get()));
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7f, 1.25f);
                    }
                    case CLAIM_MILESTONE -> {
                        int tier = pkt.amount;
                        int count = data.getUnlocked().size();
                        if (data.isMilestoneClaimed(tier) || count < tier) return;
                        switch (tier) {
                            case 5 -> {
                                data.claimMilestone(5);
                                give(sp, new ItemStack(ModItems.BOOSTER_PACK.get(), 2));
                                data.addShards(100);
                            }
                            case 12 -> {
                                data.claimMilestone(12);
                                give(sp, new ItemStack(ModItems.CARD_SLAB.get(), 2));
                                give(sp, new ItemStack(ModItems.CARD_DISPLAY_STAND.get(), 1));
                                data.addShards(200);
                            }
                            case 24 -> {
                                data.claimMilestone(24);
                                give(sp, new ItemStack(ModItems.BOOSTER_PACK.get(), 3));
                                give(sp, new ItemStack(ModItems.CARD_HOLOGRAM_PROJECTOR.get(), 1));
                                data.addShards(350);
                            }
                            case 36 -> {
                                data.claimMilestone(36);
                                give(sp, new ItemStack(ModItems.CARD_MULTI_CASE.get(), 1));
                                give(sp, new ItemStack(ModItems.DUEL_ARENA.get(), 1));
                                data.addShards(500);
                            }
                            case 48 -> {
                                data.claimMilestone(48);
                                if (!data.isCrownAwarded()) {
                                    data.setCrownAwarded(true);
                                    give(sp, new ItemStack(ModItems.ASTRAL_CROWN.get(), 1));
                                }
                                data.addShards(1000);
                            }
                            default -> { return; }
                        }
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.85f, 1.15f);
                        sp.displayClientMessage(Component.literal("✦ Milestone " + tier + " reward claimed!").withStyle(ChatFormatting.GOLD), true);
                    }
                    case PIN_QUEST -> {
                        if (pkt.cardId.equals(data.getPinnedQuestId())) data.setPinnedQuestId("");
                        else data.setPinnedQuestId(pkt.cardId);
                    }
                    case RESET_COLLECTION -> {
                        boolean holdingBinder = sp.getMainHandItem().is(ModItems.TRADING_CARD_BOOK.get())
                                || sp.getOffhandItem().is(ModItems.TRADING_CARD_BOOK.get());
                        boolean hasBinder = holdingBinder;
                        if (!hasBinder) {
                            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                                if (sp.getInventory().getItem(i).is(ModItems.TRADING_CARD_BOOK.get())) {
                                    hasBinder = true;
                                    break;
                                }
                            }
                        }
                        if (!hasBinder && !sp.isCreative()) {
                            sp.displayClientMessage(Component.literal("Keep your Collector's Vault Binder to reset a collection.").withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        int removedCards = 0;
                        int removedCrowns = 0;
                        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                            ItemStack s = sp.getInventory().getItem(i);
                            if (s.isEmpty()) continue;
                            if (CardHelper.isCard(s)) {
                                removedCards += s.getCount();
                                sp.getInventory().setItem(i, ItemStack.EMPTY);
                            } else if (s.getItem() instanceof AstralCrownItem) {
                                removedCrowns += s.getCount();
                                sp.getInventory().setItem(i, ItemStack.EMPTY);
                            }
                        }
                        int prevUnlocked = data.getUnlocked().size();
                        int prevStored = data.getTotalStored();
                        data.reset();
                        data.setStarterBookGiven(true);
                        QuestEvents.cancelCinematic(sp.getUUID());
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7f, 0.85f);
                        String extra = removedCrowns > 0 ? " & " + removedCrowns + " Astral Crown" : "";
                        sp.sendSystemMessage(Component.literal("✦ Collection reset: wiped " + prevUnlocked + " unlocked, "
                                + prevStored + " vaulted, and removed " + removedCards + " card(s)" + extra + " from inventory.")
                                .withStyle(ChatFormatting.RED));
                    }
                }
                CapabilityEvents.sync(sp);
            });
        });
        ctx.get().setPacketHandled(true);
    }

    private static void give(ServerPlayer sp, ItemStack stack) {
        if (!sp.getInventory().add(stack)) sp.drop(stack, false);
    }

    static int countItem(ServerPlayer sp, Item item) {
        int c = 0;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (s.is(item)) c += s.getCount();
        }
        return c;
    }

    static boolean consumeItem(ServerPlayer sp, Item item, int count) {
        if (countItem(sp, item) < count) return false;
        int rem = count;
        for (int i = 0; i < sp.getInventory().getContainerSize() && rem > 0; i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (s.is(item)) {
                int take = Math.min(rem, s.getCount());
                s.shrink(take);
                rem -= take;
            }
        }
        return true;
    }
}
