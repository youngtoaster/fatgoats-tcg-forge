package com.fatgoats.tcg.item;

import com.fatgoats.tcg.entity.AstralGoatEntity;
import com.fatgoats.tcg.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AstralCrownItem extends Item {
    public AstralCrownItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            AABB box = player.getBoundingBox().inflate(32.0);
            List<AstralGoatEntity> existing = sl.getEntitiesOfClass(AstralGoatEntity.class, box,
                    g -> player.getUUID().equals(g.getOwnerUUID()));
            if (!existing.isEmpty()) {
                for (AstralGoatEntity g : existing) {
                    sl.sendParticles(ParticleTypes.END_ROD, g.getX(), g.getY() + 0.5, g.getZ(), 18, 0.4, 0.4, 0.4, 0.05);
                    g.discard();
                }
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 0.7f);
                player.displayClientMessage(Component.literal("✦ Celestial Goat returned to the astral realm.").withStyle(ChatFormatting.GRAY), true);
            } else {
                AstralGoatEntity goat = ModEntities.ASTRAL_GOAT.get().create(sl);
                if (goat != null) {
                    goat.setOwnerUUID(player.getUUID());
                    goat.moveTo(player.getX() + 1.2, player.getY() + 1.3, player.getZ() + 1.2, player.getYRot(), 0);
                    sl.addFreshEntity(goat);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, goat.getX(), goat.getY() + 0.4, goat.getZ(), 24, 0.4, 0.4, 0.4, 0.08);
                    level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.35f);
                    player.displayClientMessage(Component.literal("✦ Celestial Astral Goat summoned!").withStyle(ChatFormatting.GOLD), true);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Reward of the Master Collector (" + com.fatgoats.tcg.data.ModCards.ALL.size() + "/" + com.fatgoats.tcg.data.ModCards.ALL.size() + ")").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Right-click to summon or dismiss your Astral Goat companion").withStyle(ChatFormatting.GRAY));
    }
}
