package com.fatgoats.tcg.item;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.FatGoatsConfig;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CBoosterShowPacket;
import com.fatgoats.tcg.quest.BoosterShowManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

public class BoosterPackItem extends Item {
    private static final Random RNG = new Random();

    public BoosterPackItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            if (!player.isCreative()) pack.shrink(1);

            String[] ids = new String[3];
            boolean[] foils = new boolean[3];
            boolean[] isNew = new boolean[3];

            FatGoatsConfig cfg = FatGoatsConfig.get(sp.server);
            for (int i = 0; i < 3; i++) {
                CardDefinition def = ModCards.randomWeighted(RNG, i==2 ? CardRarity.ULTRA_RARE : CardRarity.RARE);

                double foilChance = switch (def.rarity()) {
                    case SECRET_RARE -> 0.50;
                    case MYTHIC_RARE -> 0.35;
                    case LEGENDARY -> 0.25;
                    default -> 0.20;
                };
                foilChance = Math.min(1.0, foilChance + (cfg.foilChanceBoost / 100.0));
                boolean isFoil = RNG.nextDouble() < foilChance;

                ids[i] = def.id();
                foils[i] = isFoil;

                ItemStack cardStack = CardHelper.createStack(def, isFoil, 0);
                if (!sp.getInventory().add(cardStack)) sp.drop(cardStack, false);

                final int slot = i;
                final CardDefinition pulled = def;
                final boolean pulledFoil = isFoil;
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                    boolean wasNew = !data.isUnlocked(pulled.id());
                    isNew[slot] = wasNew;
                    data.unlock(pulled.id());
                    if (pulledFoil) data.setFoil(pulled.id());
                    if (!wasNew) data.addShards(pulled.rarity().salvageShards / 2);
                });
            }

            int shardGain = 15 * cfg.shardMultiplier;
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(data -> {
                data.addPackOpened();
                data.addShards(shardGain);
            });
            CapabilityEvents.sync(sp);

            // Launch sky showcase anchor directly in front of & above the player (respects Admin toggle!)
            if (cfg.boosterSkyShow) {
                float yaw = sp.getYRot();
                double rad = Math.toRadians(yaw);
                double fwdX = -Math.sin(rad);
                double fwdZ = Math.cos(rad);
                double ax = sp.getX() + fwdX * 4.8;
                double ay = sp.getY() + 2.55;
                double az = sp.getZ() + fwdZ * 4.8;

                BoosterShowManager.start(sl, sp.getX(), sp.getY() + 1.35, sp.getZ(), ax, ay, az, yaw, ids, foils);
                ModNetwork.sendToTrackingAndSelf(sp, new S2CBoosterShowPacket(
                        sp.getId(), sp.getScoreboardName(),
                        ax, ay, az, yaw,
                        ids[0], foils[0], isNew[0],
                        ids[1], foils[1], isNew[1],
                        ids[2], foils[2], isNew[2]
                ));
            } else {
                var payload = new net.minecraft.nbt.CompoundTag();
                var pulls = new net.minecraft.nbt.ListTag();
                for (int i=0;i<3;i++) {
                    var card = new net.minecraft.nbt.CompoundTag();
                    card.putString("Id",ids[i]);
                    card.putBoolean("IsNew",isNew[i]);
                    card.putBoolean("Foil",foils[i]);
                    pulls.add(card);
                }
                payload.put("Pulls",pulls);
                payload.putInt("Shards",shardGain);
                ModNetwork.sendToPlayer(sp,com.fatgoats.tcg.network.S2COpenScreenPacket.booster(payload));
            }
            sp.displayClientMessage(Component.literal("✦ Booster Pack opened! (+" + shardGain + " Shards)").withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResultHolder.sidedSuccess(pack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Contains 3 FatGoats cards + 15 Goat Shards").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Guaranteed Ultra Rare+ in Slot 3!").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Right-click to throw into the sky!").withStyle(ChatFormatting.AQUA));
    }
}
