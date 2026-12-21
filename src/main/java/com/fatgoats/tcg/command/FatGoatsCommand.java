package com.fatgoats.tcg.command;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.entity.AstralGoatEntity;
import com.fatgoats.tcg.entity.CardMerchantEntity;
import com.fatgoats.tcg.quest.QuestEvents;
import com.fatgoats.tcg.registry.ModEntities;
import com.fatgoats.tcg.registry.ModItems;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID)
public class FatGoatsCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("fatgoats")
                        .then(Commands.literal("status").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d ->
                                    sp.sendSystemMessage(Component.literal("✦ FatGoats TCG: ")
                                            .withStyle(ChatFormatting.GOLD)
                                            .append(Component.literal(d.getUnlocked().size() + "/" + ModCards.ALL.size() + " unlocked, "
                                                    + d.getFoil().size() + " foil, "
                                                    + d.getShards() + " shards, "
                                                    + d.getTotalStored() + " stored, "
                                                    + d.getDuelsWon() + "W/" + d.getDuelsLost() + "L (streak " + d.getWinStreak() + ")")
                                                    .withStyle(ChatFormatting.WHITE)))
                            );
                            return 1;
                        }))
                        .then(Commands.literal("booster")
                                .executes(ctx -> giveBooster(ctx.getSource().getPlayerOrException(), 1))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                        .requires(s -> s.hasPermission(2))
                                        .executes(ctx -> giveBooster(ctx.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(ctx, "count")))))
                        .then(Commands.literal("unlock")
                                .requires(s -> s.hasPermission(2))
                                .then(Commands.argument("card", StringArgumentType.word())
                                        .suggests((c, b) -> {
                                            b.suggest("all");
                                            return SharedSuggestionProvider.suggest(ModCards.BY_ID.keySet(), b);
                                        })
                                        .executes(ctx -> {
                                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                            String id = StringArgumentType.getString(ctx, "card");
                                            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                                                if ("all".equals(id)) {
                                                    for (CardDefinition def : ModCards.ALL) {
                                                        if (!d.isUnlocked(def.id())) QuestEvents.unlockCard(sp, d, def.id());
                                                    }
                                                } else if (ModCards.get(id) != null) {
                                                    QuestEvents.unlockCard(sp, d, id);
                                                } else {
                                                    sp.sendSystemMessage(Component.literal("Unknown card: " + id).withStyle(ChatFormatting.RED));
                                                }
                                            });
                                            return 1;
                                        })))
                        .then(Commands.literal("give")
                                .requires(s -> s.hasPermission(2))
                                .then(Commands.argument("card", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(ModCards.BY_ID.keySet(), b))
                                        .executes(ctx -> giveCard(ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "card"), false, 0))
                                        .then(Commands.argument("foil", BoolArgumentType.bool())
                                                .executes(ctx -> giveCard(ctx.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(ctx, "card"),
                                                        BoolArgumentType.getBool(ctx, "foil"), 0))
                                                .then(Commands.argument("grade", IntegerArgumentType.integer(0, 10))
                                                        .executes(ctx -> giveCard(ctx.getSource().getPlayerOrException(),
                                                                StringArgumentType.getString(ctx, "card"),
                                                                BoolArgumentType.getBool(ctx, "foil"),
                                                                IntegerArgumentType.getInteger(ctx, "grade")))))))
                        .then(Commands.literal("summon")
                                .requires(s -> s.hasPermission(2))
                                .then(Commands.literal("merchant").executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    CardMerchantEntity m = ModEntities.CARD_MERCHANT.get().create(sp.serverLevel());
                                    if (m != null) {
                                        m.moveTo(sp.getX() + 1.5, sp.getY(), sp.getZ() + 1.5, sp.getYRot(), 0);
                                        sp.serverLevel().addFreshEntity(m);
                                    }
                                    return 1;
                                }))
                                .then(Commands.literal("goat").executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    AstralGoatEntity g = ModEntities.ASTRAL_GOAT.get().create(sp.serverLevel());
                                    if (g != null) {
                                        g.setOwnerUUID(sp.getUUID());
                                        g.moveTo(sp.getX() + 1.2, sp.getY() + 1.3, sp.getZ() + 1.2, sp.getYRot(), 0);
                                        sp.serverLevel().addFreshEntity(g);
                                    }
                                    return 1;
                                })))
                        .then(Commands.literal("shards")
                                .requires(s -> s.hasPermission(2))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 50000))
                                        .executes(ctx -> {
                                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                            int amt = IntegerArgumentType.getInteger(ctx, "amount");
                                            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                                                d.addShards(amt);
                                                CapabilityEvents.sync(sp);
                                                sp.sendSystemMessage(Component.literal("✦ Granted +" + amt + " Goat Shards!").withStyle(ChatFormatting.AQUA));
                                            });
                                            return 1;
                                        })))
                        .then(Commands.literal("reset")
                                .requires(s -> s.hasPermission(2))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                                        d.reset();
                                        CapabilityEvents.sync(sp);
                                        sp.sendSystemMessage(Component.literal("Reset FatGoats TCG progress.").withStyle(ChatFormatting.YELLOW));
                                    });
                                    return 1;
                                }))
                        .then(Commands.literal("drop")
                                .requires(s -> s.hasPermission(2))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    com.fatgoats.tcg.quest.MeteorDropManager.spawnNear(sp);
                                    return 1;
                                }))
                        .then(Commands.literal("pvp")
                                .then(Commands.argument("target", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                            String name = StringArgumentType.getString(ctx, "target");
                                            ServerPlayer opp = sp.server.getPlayerList().getPlayerByName(name);
                                            if (opp == null || opp == sp) {
                                                sp.sendSystemMessage(Component.literal("Player not found online: " + name).withStyle(ChatFormatting.RED));
                                            } else {
                                                com.fatgoats.tcg.quest.PvPDuelManager.startDuel(sp, opp);
                                            }
                                            return 1;
                                        })))
        );
    }

    private static int giveBooster(ServerPlayer sp, int count) {
        ItemStack stack = new ItemStack(ModItems.BOOSTER_PACK.get(), count);
        if (!sp.getInventory().add(stack)) sp.drop(stack, false);
        return 1;
    }

    private static int giveCard(ServerPlayer sp, String id, boolean foil, int grade) {
        ItemStack stack = CardHelper.createStack(id, 1, foil, grade);
        if (stack.isEmpty()) {
            sp.sendSystemMessage(Component.literal("Unknown card: " + id).withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!sp.getInventory().add(stack)) sp.drop(stack, false);
        return 1;
    }
}
