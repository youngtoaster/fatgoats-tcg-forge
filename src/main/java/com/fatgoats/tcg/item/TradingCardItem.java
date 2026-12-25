package com.fatgoats.tcg.item;

import com.fatgoats.tcg.client.render.CardItemRenderer;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.quest.CompanionManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class TradingCardItem extends Item {
    private final CardDefinition cardDef;

    public TradingCardItem(CardDefinition cardDef) {
        super(new Properties().stacksTo(16).rarity(Rarity.EPIC));
        this.cardDef = cardDef;
    }

    public CardDefinition getCardDef() {
        return cardDef;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        boolean foil = CardHelper.isFoil(stack);
        int grade = CardHelper.getGrade(stack);
        int prestige = CardHelper.getPrestige(stack);
        CardHelper.CardFinish finish = CardHelper.getFinish(stack);
        String prefix = (prestige > 0 ? "★".repeat(prestige) + " " : "") + (foil ? "✦ " : "");
        if (finish == CardHelper.CardFinish.GOLD) prefix = "★ " + prefix;
        else if (finish == CardHelper.CardFinish.CHAOS) prefix = "✧ " + prefix;
        String suffix = grade > 0 ? " [" + CardHelper.gradeLabel(grade) + "]" : "";
        int nameRgb = finish == CardHelper.CardFinish.GOLD ? 0xFFD24A
                : finish == CardHelper.CardFinish.CHAOS ? 0xF04AD2
                : (prestige > 0 ? 0xF08CE8 : cardDef.rarity().rgb);
        return Component.literal(prefix + cardDef.name() + suffix)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(nameRgb)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (player.isCrouching()) {
                ModNetwork.sendToPlayer(sp, CompanionManager.inspect(sp,hand));
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.85f, 1.15f);
            } else {
                boolean flipped = !CardHelper.isFlipped(stack);
                CardHelper.setFlipped(stack, flipped);
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.85f, flipped ? 0.9f : 1.1f);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity holder, int slot, boolean selected) {
        if(holder instanceof ServerPlayer sp) CompanionManager.clean(sp,stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        boolean foil = CardHelper.isFoil(stack);
        int grade = CardHelper.getGrade(stack);
        int prestige = CardHelper.getPrestige(stack);
        int sleeve = CardHelper.getSleeve(stack);
        boolean expanded = Boolean.TRUE.equals(
                DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> Screen::hasShiftDown));

        String stars = "★".repeat(Math.min(5, cardDef.rarity().stars));
        tooltip.add(Component.literal(stars + " " + cardDef.rarity().label)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(cardDef.rarity().rgb)).withBold(true))
                .append(Component.literal(" · " + cardDef.element().label)
                        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(cardDef.element().rgb)))));

        if (!expanded) {
            if (CardHelper.isGold(stack)) {
                tooltip.add(Component.literal("★ SOLID GOLD EDITION").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else if (CardHelper.isChaos(stack)) {
                tooltip.add(Component.literal("✧ CHAOS FINISH").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
            if (foil) {
                tooltip.add(Component.literal("Foil").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (prestige > 0) {
                tooltip.add(Component.literal("Prismatic " + "★".repeat(prestige)).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (grade > 0) {
                tooltip.add(Component.literal(CardHelper.gradeLabel(grade))
                        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(CardHelper.gradeColor(grade)))));
            } else if (sleeve > 0) {
                tooltip.add(Component.literal(CardHelper.sleeveName(sleeve))
                        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(CardHelper.sleeveColor(sleeve)))));
            }
            if (stack.hasTag() && stack.getTag().contains("PhotoOwner")) {
                tooltip.add(Component.literal("Trophy Photo").withStyle(ChatFormatting.AQUA));
            }
            tooltip.add(Component.literal("[Shift] details").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        tooltip.add(Component.literal("HP ").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(cardDef.hp() + "  ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("ATK ").withStyle(ChatFormatting.RED))
                .append(Component.literal(String.valueOf(cardDef.atk())).withStyle(ChatFormatting.WHITE)));
        tooltip.add(Component.literal("DEF ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(cardDef.def() + "  ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("SPD ").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(String.valueOf(cardDef.spd())).withStyle(ChatFormatting.WHITE)));

        tooltip.add(Component.literal("Squad: " + cardDef.character()).withStyle(ChatFormatting.GRAY));

        if (CardHelper.isGold(stack)) {
            tooltip.add(Component.literal("★ Solid Gold Edition  •  God Pack exclusive").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else if (CardHelper.isChaos(stack)) {
            tooltip.add(Component.literal("✧ Chaos Finish  •  Chaos Pack exclusive").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
        if (foil) {
            tooltip.add(Component.literal("✦ Foil Edition").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (prestige > 0) {
            tooltip.add(Component.literal("◆ Prismatic " + "★".repeat(prestige) + " (+" + (prestige * 20) + "%)")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (stack.hasTag() && stack.getTag().contains("PhotoOwner")) {
            tooltip.add(Component.literal("Photo: " + stack.getTag().getString("PhotoOwner")
                    + " (" + stack.getTag().getString("PhotoDate") + ")").withStyle(ChatFormatting.AQUA));
        }
        if (grade > 0) {
            tooltip.add(Component.literal("Slab: " + CardHelper.gradeLabel(grade) + " (" + CardHelper.conditionName(grade) + ")")
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(CardHelper.gradeColor(grade)))));
        } else if (sleeve > 0) {
            tooltip.add(Component.literal(CardHelper.sleeveName(sleeve) + " (Min PSA 5)")
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(CardHelper.sleeveColor(sleeve)))));
        }
        if (!cardDef.quote().isEmpty()) {
            tooltip.add(Component.literal("\"" + cardDef.quote() + "\"").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        tooltip.add(Component.literal("Use in Relic Staff for powers").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("[R] Flip · Shift+RMB Inspect").withStyle(ChatFormatting.AQUA));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return CardItemRenderer.INSTANCE;
            }
        });
    }
}
