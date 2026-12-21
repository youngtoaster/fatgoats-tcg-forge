package com.fatgoats.tcg.item;

import com.fatgoats.tcg.data.FatGoatsConfig;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CSyncAdminConfigPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Operator / Admin-only master control tome.
 * Only appears in the Creative tab for players with op permissions,
 * and enforces permission level >= 2 server-side on every use & action packet.
 */
public class AdminBookItem extends Item {
    public AdminBookItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (!sp.hasPermissions(2)) {
                sp.displayClientMessage(Component.literal("✖ Admin permission required to open this book!").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            FatGoatsConfig cfg = FatGoatsConfig.get(sp.server);
            List<String> online = new ArrayList<>();
            for (ServerPlayer p : sp.server.getPlayerList().getPlayers()) online.add(p.getScoreboardName());
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 0.85f);
            ModNetwork.sendToPlayer(sp, new S2CSyncAdminConfigPacket(cfg.toNBT(), online, true));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("ADMIN / OPERATOR ONLY").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        tooltip.add(Component.literal("Controls global drops, foil odds, grading floor,").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("sky shows, player collections, spawns & events!").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Right-click to open Command Tome").withStyle(ChatFormatting.GOLD));
    }
}
